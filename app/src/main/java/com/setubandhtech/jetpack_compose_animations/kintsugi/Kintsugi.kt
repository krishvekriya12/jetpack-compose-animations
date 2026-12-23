package com.setubandhtech.jetpack_compose_animations.kintsugi

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.graphics.Canvas as BitmapCanvas

private const val CRACK_TIME = 0.10f
private const val DRIFT_END = 1.05f
private const val LONGEST_WAIT = 0.24f
private const val HOME_AT = 1.85f
private const val GOLD_START = HOME_AT
private const val GOLD_TIME = 1.90f
private const val GLINT_START = GOLD_START + GOLD_TIME * 0.92f
private const val GLINT_TIME = 0.65f
private const val DONE_AT = GLINT_START + GLINT_TIME

private const val TAU = 6.2831855f
private const val TO_DEGREES = 57.29578f
private const val RIM_POINTS = 120
private const val RIM = -1
private const val PIECE = 0.035f

private val TITLE = Color(0xFFF3DFB0)
private val CLAY = Color(0xFF8D6F57)
private val SHADED_CLAY = Color(0xFF2A1A10)
private val WAVE_LINE = Color(0x80BEDEF0)

private val LIGHT = List(33) { i ->
    val v = (i - 16) / 16f
    val add = if (v > 0f) v * 0.30f else 0f
    val keep = if (v > 0f) 1f - add else 1f + v * 0.45f
    ColorFilter.lighting(Color(keep, keep, keep), Color(add, add, add))
}

private class Corner(val x: Float, val y: Float, val neighbour: Int)

private class Seam(val a: Int, val b: Int, val from: Corner, val to: Corner, val length: Float)

private class Piece(val from: Offset, val to: Offset, val reach: Float)

private class Drop(val center: Offset, val radius: Float, val reach: Float)

private class Speck(val start: Offset, val speed: Offset, val size: Float, val born: Float, val life: Float)

private class Shard(
    val face: Path,        // the real outline, with its bends
    val shape: Path,       // the same outline with straight sides, good enough for a shadow
    val center: Offset,
    val travel: Offset,    // how far it drifts away
    val spin: Float,       // degrees
    val axis: Float,       // degrees, the line it tilts around
    val tilt: Float,       // radians
    val facing: Float,     // how much the tilt turns it to the light
    val lift: Float,       // 0 stays on the table, 1 comes close to the camera
    val wait: Float
)

private class Break(
    val hit: Offset,
    val shards: List<Shard>,
    val lines: FloatArray,   // x1, y1, x2, y2 of every piece of crack, in the order the gold gets there
    val reach: FloatArray,   // how far the gold has run when it gets to each piece
    val length: Float,       // how far it runs in total
    val drops: List<Drop>,
    val sparks: List<Speck>,
    val dust: List<Speck>
)

// ---------------------------------------------------------------------------------------------
// The maths of a break
// ---------------------------------------------------------------------------------------------

private fun hash(x: Int, y: Int): Float {
    var h = x * 374761393 + y * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
}

private fun noise(x: Float, y: Float): Float {
    val ix = floor(x).toInt()
    val iy = floor(y).toInt()
    val fx = x - ix
    val fy = y - iy
    val sx = fx * fx * (3f - 2f * fx)
    val sy = fy * fy * (3f - 2f * fy)
    val top = hash(ix, iy) + (hash(ix + 1, iy) - hash(ix, iy)) * sx
    val bottom = hash(ix, iy + 1) + (hash(ix + 1, iy + 1) - hash(ix, iy + 1)) * sx
    return top + (bottom - top) * sy
}

/** Straight cuts look fake. Moving every point by smooth noise bends them like real cracks. */
private class Bend(random: Random) {
    private val ox = random.nextFloat() * 90f
    private val oy = random.nextFloat() * 90f

    fun at(x: Float, y: Float): Offset {
        val calm = (1f - x * x - y * y).coerceAtLeast(0f)   // no bending at the rim
        val wide = 0.10f * calm
        val fine = 0.03f * calm
        return Offset(
            x + wide * (noise(x * 3f + ox, y * 3f + oy) - 0.5f) +
                    fine * (noise(x * 13f + oy, y * 13f + ox) - 0.5f),
            y + wide * (noise(x * 3f + ox + 40f, y * 3f + oy) - 0.5f) +
                    fine * (noise(x * 13f + oy + 40f, y * 13f + ox) - 0.5f)
        )
    }

    fun between(from: Corner, to: Corner, part: Float) =
        at(from.x + (to.x - from.x) * part, from.y + (to.y - from.y) * part)
}

/** Random points in rings around the finger: many close to it, few far away. */
private fun scatterSeeds(hit: Offset, random: Random): List<Offset> {
    val rings = listOf(0.17f to 5, 0.46f to 7, 0.86f to 9, 1.32f to 10, 1.8f to 10)
    val seeds = ArrayList<Offset>()
    for ((distance, count) in rings) {
        val turn = random.nextFloat() * TAU
        for (i in 0 until count) {
            val angle = turn + (i + (random.nextFloat() - 0.5f) * 0.62f) / count * TAU
            val away = distance * (0.8f + random.nextFloat() * 0.4f)
            val seed = hit + Offset(cos(angle), sin(angle)) * away
            if (seed.getDistanceSquared() < 0.98f) seeds += seed
        }
    }
    return seeds
}

/**
 * Voronoi: a shard is every point that is closer to its own seed than to any other seed.
 * Start with the whole plate and, for each other seed, cut off the part that is closer to it.
 */
private fun cellOf(index: Int, seeds: List<Offset>): List<Corner> {
    val own = seeds[index]
    var cell = List(RIM_POINTS) { i ->
        val angle = i * TAU / RIM_POINTS
        Corner(cos(angle), sin(angle), RIM)
    }
    for (other in seeds.indices) {
        if (other == index) continue
        val normal = seeds[other] - own
        val border = (seeds[other].getDistanceSquared() - own.getDistanceSquared()) / 2f
        val kept = ArrayList<Corner>(cell.size + 2)
        for (k in cell.indices) {
            val a = cell[k]
            val b = cell[(k + 1) % cell.size]
            val da = a.x * normal.x + a.y * normal.y - border
            val db = b.x * normal.x + b.y * normal.y - border
            if (da <= 0f) kept += a
            if ((da < 0f && db > 0f) || (da > 0f && db < 0f)) {
                val part = da / (da - db)
                val neighbour = if (da < 0f) other else a.neighbour
                kept += Corner(a.x + (b.x - a.x) * part, a.y + (b.y - a.y) * part, neighbour)
            }
        }
        cell = kept
        if (cell.isEmpty()) break
    }
    return cell
}

/** Dijkstra's shortest path: how far must the gold run along the cracks to reach each junction? */
private fun goldDistances(junctions: List<Offset>, seams: List<Seam>, hit: Offset): FloatArray {
    val distance = FloatArray(junctions.size) { Float.MAX_VALUE }
    val visited = BooleanArray(junctions.size)
    val start = junctions.indices.minByOrNull { (junctions[it] - hit).getDistance() } ?: return distance
    distance[start] = 0f

    while (true) {
        val here = junctions.indices
            .filter { !visited[it] && distance[it] < Float.MAX_VALUE }
            .minByOrNull { distance[it] } ?: break
        visited[here] = true
        for (seam in seams) {
            if (seam.a == here) distance[seam.b] = min(distance[seam.b], distance[here] + seam.length)
            if (seam.b == here) distance[seam.a] = min(distance[seam.a], distance[here] + seam.length)
        }
    }

    // A crack that cuts off a corner of the rim touches no other crack. Give it the straight distance.
    for (i in junctions.indices) {
        if (!visited[i]) distance[i] = (junctions[i] - hit).getDistance()
    }
    return distance
}

private fun piecesIn(length: Float) = ceil(length / PIECE).toInt().coerceAtLeast(1)

private fun pathOf(points: List<Offset>) = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

private fun breakPlate(hit: Offset, radius: Float, half: Float, random: Random): Break {
    fun pixel(p: Offset) = Offset(p.x * radius + half, p.y * radius + half)

    val seeds = scatterSeeds(hit, random)
    val bend = Bend(random)
    val junctions = ArrayList<Offset>()
    val seams = ArrayList<Seam>()
    val shards = ArrayList<Shard>()

    fun junctionAt(corner: Corner): Int {
        val known = junctions.indexOfFirst { abs(it.x - corner.x) < 0.001f && abs(it.y - corner.y) < 0.001f }
        if (known >= 0) return known
        junctions += Offset(corner.x, corner.y)
        return junctions.lastIndex
    }

    for (i in seeds.indices) {
        val cell = cellOf(i, seeds)
        if (cell.size < 3) continue

        val outline = ArrayList<Offset>()
        for (k in cell.indices) {
            val from = cell[k]
            val to = cell[(k + 1) % cell.size]
            if (from.neighbour == RIM) {
                outline += bend.at(from.x, from.y)
                continue
            }
            val length = hypot(to.x - from.x, to.y - from.y)
            val count = piecesIn(length)
            for (s in 0 until count) outline += bend.between(from, to, s.toFloat() / count)
            // Two shards share this crack. Keep it only once.
            if (i < from.neighbour) seams += Seam(junctionAt(from), junctionAt(to), from, to, length)
        }

        var center = Offset.Zero
        for (p in outline) center += p / outline.size.toFloat()

        val away = center - hit
        val distance = away.getDistance().coerceAtLeast(0.001f)
        val near = exp(-2.2f * distance)
        val push = 0.20f - 0.04f * distance + random.nextFloat() * 0.06f + (0.12f * near + 0.015f) / distance
        val jitter = Offset(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f) * 0.04f
        val axis = random.nextFloat() * TAU / 2f
        val tilt = (0.35f + random.nextFloat() * 0.75f) * if (random.nextBoolean()) 1f else -1f

        shards += Shard(
            face = pathOf(outline.map { pixel(it) }),
            shape = pathOf(cell.map { pixel(Offset(it.x, it.y)) }),
            center = pixel(center),
            travel = (away * push + jitter) * radius,
            spin = (random.nextFloat() - 0.5f) * 2f * (0.25f + 0.75f * near) * TO_DEGREES,
            axis = axis * TO_DEGREES,
            tilt = tilt,
            facing = cos(axis - 0.9f),
            lift = 0.25f + 0.75f * near * (0.6f + random.nextFloat() * 0.4f) + random.nextFloat() * 0.12f,
            wait = LONGEST_WAIT * (1f - min(1f, distance / 1.5f))
        )
    }
    shards.sortBy { it.lift }

    // Stop just inside the rim, so that the round line ends do not stick out of the plate
    fun insideRim(p: Offset): Offset {
        val d = p.getDistance()
        return if (d > 0.985f) p * (0.985f / d) else p
    }

    val distances = goldDistances(junctions, seams, hit)
    val pieces = ArrayList<Piece>()
    for (seam in seams) {
        val count = piecesIn(seam.length)
        var from = insideRim(bend.between(seam.from, seam.to, 0f))
        for (s in 1..count) {
            val to = insideRim(bend.between(seam.from, seam.to, s.toFloat() / count))
            val along = (s - 0.5f) / count * seam.length
            // The gold can come from either end of a crack. The shorter way wins.
            val reach = min(distances[seam.a] + along, distances[seam.b] + seam.length - along)
            pieces += Piece(pixel(from), pixel(to), reach)
            from = to
        }
    }
    pieces.sortBy { it.reach }
    val length = pieces.last().reach + 0.14f   // a bit more, so the last drops can grow to full size

    val lines = FloatArray(pieces.size * 4)
    pieces.forEachIndexed { i, piece ->
        lines[i * 4] = piece.from.x
        lines[i * 4 + 1] = piece.from.y
        lines[i * 4 + 2] = piece.to.x
        lines[i * 4 + 3] = piece.to.y
    }

    // Real gold is not even: it collects where cracks meet and in a few random places
    val drops = ArrayList<Drop>()
    junctions.forEachIndexed { i, p ->
        if (p.getDistance() < 0.98f) {
            drops += Drop(pixel(bend.at(p.x, p.y)), radius * (0.010f + random.nextFloat() * 0.010f), distances[i])
        }
    }
    for (piece in pieces) {
        if (random.nextFloat() < 0.10f) {
            drops += Drop(piece.from, radius * (0.007f + random.nextFloat() * 0.007f), piece.reach)
        }
    }

    val sparks = List(70) {
        val piece = pieces[random.nextInt(pieces.size * 3 / 4)]
        Speck(
            start = piece.from,
            speed = Offset((random.nextFloat() - 0.5f) * 0.28f, -0.12f - random.nextFloat() * 0.34f) * radius,
            size = radius * (0.003f + random.nextFloat() * 0.006f),
            born = timeOfGold(piece.reach / length),
            life = 0.5f + random.nextFloat() * 0.7f
        )
    }
    val dust = List(110) {
        val piece = pieces[(random.nextFloat().pow(1.7f) * pieces.lastIndex).toInt()]
        val angle = random.nextFloat() * TAU
        Speck(
            start = piece.from,
            speed = Offset(cos(angle), sin(angle)) * (0.15f + random.nextFloat() * 0.75f) * radius,
            size = radius * (0.002f + random.nextFloat() * 0.006f),
            born = 0f,
            life = 0.5f + random.nextFloat() * 0.9f
        )
    }

    return Break(
        hit = pixel(hit),
        shards = shards,
        lines = lines,
        reach = FloatArray(pieces.size) { pieces[it].reach },
        length = length,
        drops = drops,
        sparks = sparks,
        dust = dust
    )
}

// Every movement is a formula of time, not a step per frame.
// So the speed is the same on a 60 Hz and on a 120 Hz screen.

/** 0 = the shard is in its place, 1 = it is far out. Fast burst, slow drift, smooth way home. */
private fun openness(t: Float, wait: Float): Float {
    val burst = 1f - exp(-9f * t) + 0.13f * t
    val back = ((t - DRIFT_END - wait) / (HOME_AT - DRIFT_END - LONGEST_WAIT)).coerceIn(0f, 1f)
    return burst * (1f - back * back * (3f - 2f * back))
}

/** How much of the way the gold has run at time [t], from 0 to 1. It starts fast and slows down. */
private fun goldAt(t: Float): Float {
    val part = ((t - GOLD_START) / GOLD_TIME).coerceIn(0f, 1f)
    return 1f - (1f - part).pow(1.7f)
}

/** The other way round: when has the gold run this much of the way? */
private fun timeOfGold(way: Float): Float =
    GOLD_START + GOLD_TIME * (1f - (1f - way.coerceIn(0f, 1f)).pow(1f / 1.7f))

/** The pieces are sorted by reach, so a binary search tells how many of them the gold has passed. */
private fun Break.piecesUpTo(distance: Float): Int {
    val found = reach.binarySearch(distance)
    return if (found >= 0) found + 1 else -(found + 1)
}

// ---------------------------------------------------------------------------------------------
// Drawing
// ---------------------------------------------------------------------------------------------

private fun linePaint(width: Float, color: Long, cap: Paint.Cap = Paint.Cap.ROUND) =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = width
        strokeCap = cap
        this.color = color.toInt()
    }

private class GoldPaints(private val radius: Float, private val side: Float) {
    val crack = linePaint(radius * 0.008f, 0xFF070A14)

    val shadow = linePaint(radius * 0.026f, 0x73000000, Paint.Cap.BUTT)
    val edge = linePaint(radius * 0.024f, 0xFF7A4A0C)
    val metal = linePaint(radius * 0.018f, 0xFFFFFFFF).apply {
        shader = LinearGradient(
            0f, 0f, side, side,
            longArrayOf(0xFFFBE08A, 0xFFD79A26, 0xFFFFE9A6, 0xFFC4831B, 0xFFF7CF69, 0xFFB87514, 0xFFFFE59A)
                .map { it.toInt() }.toIntArray(),
            null,
            Shader.TileMode.CLAMP
        )
    }
    val shine = linePaint(radius * 0.0045f, 0xFFFFF6DC)

    // The front of the gold is still hot: wide and faint at first, then thin and bright
    val heat = listOf(
        linePaint(radius * 0.105f, 0xFFFF7814, Paint.Cap.BUTT) to 0.10f,
        linePaint(radius * 0.058f, 0xFFFFAA32, Paint.Cap.BUTT) to 0.20f,
        linePaint(radius * 0.026f, 0xFFFFE28C, Paint.Cap.BUTT) to 0.65f
    ).onEach { (paint, _) -> paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD) }

    private val glintMove = Matrix()
    private val glintLight = LinearGradient(
        -radius * 0.28f, -radius * 0.14f, radius * 0.28f, radius * 0.14f,
        intArrayOf(0x00FFFFFF, 0xF2FFFFFF.toInt(), 0x00FFFFFF), null, Shader.TileMode.CLAMP
    )
    private val glint = linePaint(radius * 0.016f, 0xFFFFFFFF)

    /** A band of light that crosses the plate while [part] goes from 0 to 1. */
    fun glintAt(part: Float): Paint {
        val way = (-1.6f + 3.2f * part) * radius
        glintMove.setTranslate(side / 2f + way, side / 2f + way * 0.5f)
        glintLight.setLocalMatrix(glintMove)
        glint.shader = glintLight
        return glint
    }
}

/** Raised gold in the first [count] pieces. One call per layer, however many cracks there are. */
private fun android.graphics.Canvas.drawGold(b: Break, count: Int, distance: Float, gold: GoldPaints, radius: Float) {
    save()
    translate(radius * 0.006f, radius * 0.009f)
    drawLines(b.lines, 0, count * 4, gold.shadow)
    restore()

    drawLines(b.lines, 0, count * 4, gold.edge)
    drawLines(b.lines, 0, count * 4, gold.metal)
    for (drop in b.drops) {
        val grown = ((distance - drop.reach) / 0.12f).coerceIn(0f, 1f)
        if (grown > 0f) drawCircle(drop.center.x, drop.center.y, drop.radius * grown, gold.metal)
    }

    save()
    translate(-radius * 0.0025f, -radius * 0.0035f)
    drawLines(b.lines, 0, count * 4, gold.shine)
    restore()
}

/** The plate is painted once by code. No image file is used. */
private fun paintPlate(radius: Float, half: Float): ImageBitmap {
    val side = (half * 2f).toInt()
    val image = ImageBitmap(side, side)
    val middle = Offset(half, half)
    fun at(x: Float, y: Float) = Offset(half + x * radius, half + y * radius)
    fun light(alpha: Float) = Color.White.copy(alpha = alpha)

    CanvasDrawScope().draw(
        Density(1f), LayoutDirection.Ltr, BitmapCanvas(image), Size(half * 2f, half * 2f)
    ) {
        // Blue glaze, lit from the top left
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color(0xFF3D6F9E),
                0.38f to Color(0xFF1F4675),
                0.75f to Color(0xFF122B50),
                1f to Color(0xFF0A1730),
                center = at(-0.30f, -0.36f),
                radius = radius * 1.42f
            ),
            radius = radius,
            center = middle
        )

        // Seigaiha, the Japanese wave pattern: every row of circles covers half of the row above it
        val band = Path().apply {
            addOval(Rect(middle, radius * 0.93f))
            addOval(Rect(middle, radius * 0.60f))
            fillType = PathFillType.EvenOdd
        }
        clipPath(band) {
            val wave = radius * 0.115f
            val line = Stroke(radius * 0.0075f)
            for (row in -18..18) {
                val shift = if (row % 2 == 0) 0f else 0.5f
                for (column in -5..5) {
                    val center = middle + Offset((column + shift) * wave * 2f, row * wave * 0.5f)
                    if ((center - middle).getDistance() > radius * 1.1f) continue
                    drawCircle(Color(0xFF163660), wave, center)
                    drawCircle(WAVE_LINE, wave, center, style = line)
                    drawCircle(WAVE_LINE, wave * 0.7f, center, style = line)
                    drawCircle(WAVE_LINE, wave * 0.4f, center, style = line)
                }
            }
        }
        drawCircle(
            brush = Brush.radialGradient(
                0f to light(0.20f),
                0.45f to Color(0x1A0A142D),
                1f to Color(0xB8030714),
                center = at(-0.35f, -0.42f),
                radius = radius * 1.5f
            ),
            radius = radius,
            center = middle
        )

        // The deeper middle
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color(0xFF2C5C8D),
                0.7f to Color(0xFF173A68),
                1f to Color(0xFF0E2446),
                center = at(0.14f, 0.18f),
                radius = radius * 0.8f
            ),
            radius = radius * 0.60f,
            center = middle
        )
        drawCircle(Color(0x8CCDE6F5), radius * 0.605f, middle, style = Stroke(radius * 0.010f))
        drawCircle(Color(0x8CCDE6F5), radius * 0.93f, middle, style = Stroke(radius * 0.010f))
        drawCircle(Color(0x73020816), radius * 0.587f, middle, style = Stroke(radius * 0.016f))
        for (i in 1..11) {
            val faint = Color(0xFFC8E1F5).copy(alpha = 0.035f + (i % 3) * 0.018f)
            drawCircle(faint, radius * 0.58f * i / 12f, middle, style = Stroke(radius * 0.003f))
        }

        // Tiny marks in the glaze
        val random = Random(7)
        repeat(420) {
            val angle = random.nextFloat() * TAU
            val distance = random.nextFloat().pow(0.5f)
            val color = if (random.nextFloat() < 0.75f) {
                Color(0xFFD7E8F5).copy(alpha = 0.10f + random.nextFloat() * 0.25f)
            } else {
                Color(0x59040A19)
            }
            val size = radius * (0.0015f + random.nextFloat() * 0.004f)
            drawCircle(color, size, at(cos(angle) * distance, sin(angle) * distance))
        }

        // Iron rim and gloss
        drawCircle(Color(0xFF5A3A22), radius * 0.985f, middle, style = Stroke(radius * 0.030f))
        drawCircle(Color(0x66FFD6A0), radius * 0.972f, middle, style = Stroke(radius * 0.008f))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(light(0.34f), light(0f)),
                center = at(-0.42f, -0.50f),
                radius = radius * 0.42f
            ),
            radius = radius,
            center = middle
        )
    }
    return image
}

/** Paints the finished gold into a copy of the plate, so the next break also breaks the old gold. */
private fun ImageBitmap.withGold(b: Break, radius: Float): ImageBitmap {
    val plate = this
    val copy = ImageBitmap(width, height)
    val size = Size(width.toFloat(), height.toFloat())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, BitmapCanvas(copy), size) {
        drawImage(plate)
        drawIntoCanvas {
            it.nativeCanvas.drawGold(b, b.reach.size, Float.MAX_VALUE, GoldPaints(radius, size.width), radius)
        }
    }
    return copy
}

private fun DrawScope.drawPlateShadow(radius: Float, half: Float, strength: Float) {
    val middle = Offset(half, half)
    drawCircle(Color.Black, radius * 1.025f, middle + Offset(0.070f, 0.140f) * radius, alpha = 0.16f * strength)
    drawCircle(Color.Black, radius * 1.018f, middle + Offset(0.049f, 0.098f) * radius, alpha = 0.20f * strength)
    drawCircle(Color.Black, radius * 1.010f, middle + Offset(0.028f, 0.056f) * radius, alpha = 0.26f * strength)
}

private fun DrawScope.drawWholePlate(plate: ImageBitmap, radius: Float, half: Float) {
    val middle = Offset(half, half)
    drawPlateShadow(radius, half, 1f)
    drawCircle(SHADED_CLAY, radius, middle + Offset(0f, 0.006f) * radius)
    drawImage(plate)
}

/** Moves, spins and tilts one shard. The tilt is only a squeeze along one line, but it looks 3D. */
private inline fun DrawScope.onShard(shard: Shard, open: Float, shift: Offset, block: DrawScope.() -> Unit) {
    val zoom = 1f + 0.26f * shard.lift * open
    val squeeze = cos(shard.tilt * min(1f, open))
    withTransform({
        translate(shard.travel.x * open + shift.x, shard.travel.y * open + shift.y)
        rotate(shard.spin * open, shard.center)
        rotate(shard.axis, shard.center)
        scale(zoom * squeeze, zoom, shard.center)
        rotate(-shard.axis, shard.center)
    }, block)
}

private fun DrawScope.drawShards(b: Break, t: Float, radius: Float, half: Float, glaze: Brush) {
    // 1 = the plate lies on the table, 0 = the shards are in the air. The two kinds of shadow cross-fade.
    val rest = (1f - 3f * openness(t, LONGEST_WAIT)).coerceIn(0f, 1f)
    if (rest > 0f) drawPlateShadow(radius, half, rest)
    for (shard in b.shards) {
        val open = openness(t, shard.wait)
        val height = radius * (0.035f + 0.16f * shard.lift * open)
        onShard(shard, open, Offset(height * 0.55f, height)) {
            drawPath(shard.shape, Color.Black, alpha = 0.20f * (1f - rest))
        }
        onShard(shard, open, Offset(height * 0.40f, height * 0.72f)) {
            drawPath(shard.shape, Color.Black, alpha = 0.22f * (1f - rest))
        }
    }
    for (shard in b.shards) {
        val open = openness(t, shard.wait)
        // The broken edge gets thin and dark on the way home, so the last frame matches the whole plate
        val visible = min(1f, open * 3f)
        val thickness = radius * (0.006f + 0.024f * visible)
        val light = sin(shard.tilt * min(1f, open)) * shard.facing
        onShard(shard, open, Offset(0f, thickness)) {
            drawPath(shard.face, lerp(SHADED_CLAY, CLAY, visible))
        }
        onShard(shard, open, Offset.Zero) {
            drawPath(shard.face, glaze, colorFilter = LIGHT[((light + 1f) * 16f).roundToInt().coerceIn(0, 32)])
        }
    }
}

/** The cracks race out from the finger, then show again as thin lines when the shards are nearly home. */
private fun DrawScope.drawCracks(b: Break, t: Float, gold: GoldPaints) {
    val racing = t < CRACK_TIME
    val count = if (racing) b.piecesUpTo(b.length * t / CRACK_TIME) else b.reach.size
    val strength = (if (racing) 2f - 2f * t / CRACK_TIME else 1f + (t - HOME_AT) / 0.2f).coerceIn(0f, 1f)
    if (strength == 0f) return
    gold.crack.alpha = (255f * strength).toInt()
    drawIntoCanvas { it.nativeCanvas.drawLines(b.lines, 0, count * 4, gold.crack) }
}

private fun DrawScope.drawRepair(b: Break, t: Float, radius: Float, gold: GoldPaints) = drawIntoCanvas {
    val canvas = it.nativeCanvas
    val distance = goldAt(t) * b.length
    val filled = if (t < GOLD_START) 0 else b.piecesUpTo(distance)
    gold.crack.alpha = 255
    canvas.drawLines(b.lines, filled * 4, (b.reach.size - filled) * 4, gold.crack)
    if (filled == 0) return@drawIntoCanvas

    canvas.drawGold(b, filled, distance, gold, radius)

    val warmth = ((b.length - distance) / 0.25f).coerceIn(0f, 1f)
    if (warmth > 0f) {
        val cold = b.piecesUpTo(distance - 0.20f)
        for ((paint, strength) in gold.heat) {
            paint.alpha = (255f * strength * warmth).toInt()
            canvas.drawLines(b.lines, cold * 4, (filled - cold) * 4, paint)
        }
    }

    val glint = (t - GLINT_START) / GLINT_TIME
    if (glint > 0f && glint < 1f) canvas.drawLines(b.lines, 0, filled * 4, gold.glintAt(glint))
}

private fun DrawScope.drawSpecks(b: Break, t: Float, radius: Float) {
    if (t < 0.22f) {
        val part = t / 0.22f
        val glow = Color(0xFFFFFAEB).copy(alpha = 0.75f * (1f - part))
        val size = radius * (0.25f + 0.6f * part)
        drawCircle(Brush.radialGradient(listOf(glow, glow.copy(alpha = 0f)), b.hit, size), size, b.hit)
    }
    for (grain in b.dust) {
        if (t >= grain.life) continue
        val way = (1f - exp(-4f * t)) * 0.55f
        val fall = Offset(0f, 0.10f * t * t * radius)
        drawCircle(Color(0xFFD6C4B0), grain.size, grain.start + grain.speed * way + fall, alpha = 0.8f * (1f - t / grain.life))
    }
    for (spark in b.sparks) {
        val age = t - spark.born
        if (age < 0f || age > spark.life) continue
        val part = age / spark.life
        drawCircle(
            Color(0xFFFFCD6E), spark.size * (1f - part * 0.5f), spark.start + spark.speed * age,
            alpha = 0.95f * (1f - part), blendMode = BlendMode.Plus
        )
    }
}

// ---------------------------------------------------------------------------------------------
// The screen
// ---------------------------------------------------------------------------------------------

@Composable
fun Kintsugi() {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var area by remember { mutableStateOf(IntSize.Zero) }
    val radius = min(area.width * 0.37f, area.height * 0.30f).coerceAtLeast(1f)
    val half = ceil(radius) + 4f
    // Whole pixels keep the painted plate sharp
    val origin = Offset(round(area.width / 2f - half), round(area.height * 0.47f - half))

    var newPlate by remember { mutableStateOf<ImageBitmap?>(null) }
    var plate by remember { mutableStateOf<ImageBitmap?>(null) }
    var damage by remember { mutableStateOf<Break?>(null) }
    var breaks by remember { mutableIntStateOf(0) }
    var time by remember { mutableFloatStateOf(0f) }
    var job by remember { mutableStateOf<Job?>(null) }

    val glaze = remember(plate) { plate?.let { ShaderBrush(ImageShader(it)) } }
    val gold = remember(radius) { GoldPaints(radius, half * 2f) }
    val table = remember(area) {
        Brush.radialGradient(
            0f to Color(0xFF4A3B30),
            0.45f to Color(0xFF241B16),
            1f to Color(0xFF0B0807),
            center = Offset(area.width / 2f, area.height * 0.47f),
            radius = (area.height * 0.62f).coerceAtLeast(1f)
        )
    }

    LaunchedEffect(area) {
        if (area == IntSize.Zero) return@LaunchedEffect
        job?.cancel()
        damage = null
        breaks = 0
        newPlate = withContext(Dispatchers.Default) { paintPlate(radius, half) }
        plate = newPlate
    }

    fun touch(position: Offset) {
        val old = plate ?: return
        if (job?.isActive == true) return
        val hit = (position - origin - Offset(half, half)) / radius
        if (hit.getDistance() > 1f) return

        // One coroutine is one break, from the touch to the last bit of gold
        job = scope.launch {
            val b = withContext(Dispatchers.Default) { breakPlate(hit, radius, half, Random.Default) }
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            time = 0f
            damage = b
            breaks++
            val repaired = async(Dispatchers.Default) { old.withGold(b, radius) }
            val start = withFrameNanos { it }
            while (time < DONE_AT) {
                withFrameNanos { time = (it - start) / 1_000_000_000f }
            }
            plate = repaired.await()
            damage = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { area = it }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(area) {
                    awaitEachGesture { touch(awaitFirstDown().position) }
                }
        ) {
            drawRect(table)
            val whole = plate ?: return@Canvas
            val b = damage
            if (b == null) {
                translate(origin.x, origin.y) { drawWholePlate(whole, radius, half) }
                return@Canvas
            }

            val t = time
            val shake = exp(-13f * t) * radius * 0.022f
            translate(origin.x + sin(t * 95f) * shake, origin.y + cos(t * 78f) * shake) {
                if (t < HOME_AT && glaze != null) {
                    drawShards(b, t, radius, half, glaze)
                    drawCracks(b, t, gold)
                } else {
                    drawWholePlate(whole, radius, half)
                    drawRepair(b, t, radius, gold)
                }
                drawSpecks(b, t, radius)
            }
        }

        Text(
            text = "KINTSUGI",
            fontSize = 24.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp,
            color = TITLE,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding()
                .padding(top = 56.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .systemBarsPadding()
                .padding(bottom = 48.dp)
        ) {
            Text(
                text = when (breaks) {
                    0 -> "Touch the plate to break it"
                    1 -> "Broken 1 time. More beautiful for it."
                    else -> "Broken $breaks times. More beautiful for it."
                },
                fontSize = 14.sp,
                color = TITLE.copy(alpha = 0.7f)
            )
            Text(
                text = "New plate",
                fontSize = 12.sp,
                color = TITLE.copy(alpha = 0.45f),
                modifier = Modifier
                    .alpha(if (breaks > 0 && damage == null) 1f else 0f)
                    .clickable(enabled = breaks > 0 && damage == null) {
                        plate = newPlate
                        breaks = 0
                    }
                    .padding(12.dp)
            )
        }
    }
}
