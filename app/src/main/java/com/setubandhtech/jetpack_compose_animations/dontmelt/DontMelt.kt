package com.setubandhtech.jetpack_compose_animations.dontmelt

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

private const val WIDE = 12f
private const val MIDDLE = WIDE / 2f
private const val LEAST_TALL = 16f
private const val SIDE = 8f
private const val DAY = 34f
private const val NIGHT = 8f
private const val SUNRISE = DAY * 0.03f
private const val REWIND = 0.7f
private const val LONGEST_SHADOW = 4f
private const val WALK = 3.5f
private const val BODY = 0.36f
private const val SUN_MELT = 0.13f
private const val AIR_MELT = 0.041f
private const val HOTTER = 0.16f
private const val GIFT_SNOW = 0.35f
private const val NIGHT_SNOW = 0.16f
private const val LEAN_X = 0.030f
private const val LEAN_Y = 0.0175f
private const val EYE = 13f
private const val HALF_TURN = PI.toFloat()
private const val TURN = HALF_TURN * 2f
private const val TO_DEGREES = 180f / HALF_TURN

private val SNOW = Color(0xFFFAFCFF)
private val SUNNY_GROUND = Color(0xFFFCDBAD)
private val SHADED_GROUND = Color(0xFFF2F0F2)
private val DARKNESS = Color(0xFF2B3875)
private val MOONLIGHT = Color(0xFF9EB3F5)
private val INK = Color(0xFF26222F)
private val HAT = Color(0xFF2B2838)
private val RED = Color(0xFFE2464B)
private val CARROT = Color(0xFFFF8A2A)
private val STICK = Color(0xFF6B4632)
private val RIBBON = Color(0xFFFFF6E0)
private val GOLD = Color(0xFFFFD54A)
private val WALLS = listOf(
    Color(0xFFED7366), Color(0xFFFABD5C), Color(0xFF66B3B8), Color(0xFFF5E0C2),
    Color(0xFFA88FCC), Color(0xFF85B885), Color(0xFFE6949E),
)
private val GIFTS = listOf(Color(0xFFEB3D47), Color(0xFF339E6B), Color(0xFFFAB833), Color(0xFF5C7AE6))
private val BULBS = listOf(
    Color(0xFFFF5A5F), Color(0xFFFFD166), Color(0xFF4ADE9A), Color(0xFF5AB8FF), Color(0xFFFF9FF3),
)
private val SPARKS = listOf(GOLD, Color(0xFFFF6B6B), Color(0xFF7CE0FF))

private class Hour(val share: Float, val sunlight: Color, val shade: Color)

private val HOURS = listOf(
    Hour(0.00f, Color(1.00f, 0.70f, 0.56f), Color(0.60f, 0.55f, 0.80f)),
    Hour(0.14f, Color(1.00f, 0.88f, 0.70f), Color(0.56f, 0.62f, 0.88f)),
    Hour(0.50f, Color(1.00f, 0.97f, 0.84f), Color(0.54f, 0.66f, 0.92f)),
    Hour(0.82f, Color(1.00f, 0.80f, 0.52f), Color(0.54f, 0.52f, 0.84f)),
    Hour(1.00f, Color(0.98f, 0.52f, 0.44f), Color(0.42f, 0.36f, 0.66f)),
)

private enum class Phase { Ready, Walking, Melted }

private enum class Banner { None, Night, Morning }

private enum class Roof { Flat, Across, Along, Tower }

private fun mix(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun mix(a: Color, b: Color, t: Float): Color = Color(
    mix(a.red, b.red, t).coerceIn(0f, 1f),
    mix(a.green, b.green, t).coerceIn(0f, 1f),
    mix(a.blue, b.blue, t).coerceIn(0f, 1f),
)

private operator fun Color.times(other: Color): Color = Color(red * other.red, green * other.green, blue * other.blue)

private fun ramp(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun scatter(n: Int): Float {
    val s = sin(n * 127.1f) * 43758.547f
    return s - floor(s)
}

private class Outline(most: Int) {
    val x = FloatArray(most * 2 + 2)
    val y = FloatArray(most * 2 + 2)
    var size = 0
        private set
    var left = 0f
        private set
    var right = 0f
        private set
    var top = 0f
        private set
    var bottom = 0f
        private set

    fun wrap(px: FloatArray, py: FloatArray, count: Int) {
        for (i in 1 until count) {
            val ax = px[i]
            val ay = py[i]
            var j = i - 1
            while (j >= 0 && (px[j] > ax || (px[j] == ax && py[j] > ay))) {
                px[j + 1] = px[j]
                py[j + 1] = py[j]
                j--
            }
            px[j + 1] = ax
            py[j + 1] = ay
        }
        left = px[0]
        right = px[count - 1]
        var n = 0
        for (i in 0 until count) {
            while (n > 1 && bendsIn(n, px[i], py[i])) n--
            x[n] = px[i]
            y[n++] = py[i]
        }
        val first = n + 1
        for (i in count - 2 downTo 0) {
            while (n >= first && bendsIn(n, px[i], py[i])) n--
            x[n] = px[i]
            y[n++] = py[i]
        }
        size = n - 1
        top = y[0]
        bottom = y[0]
        for (i in 1 until size) {
            top = min(top, y[i])
            bottom = max(bottom, y[i])
        }
    }

    private fun bendsIn(n: Int, px: Float, py: Float): Boolean {
        val ox = x[n - 2]
        val oy = y[n - 2]
        return (x[n - 1] - ox) * (py - oy) - (y[n - 1] - oy) * (px - ox) <= 0f
    }

    fun contains(px: Float, py: Float): Boolean {
        if (size < 3 || px < left || px > right || py < top || py > bottom) return false
        var j = size - 1
        for (i in 0 until size) {
            if ((x[i] - x[j]) * (py - y[j]) - (y[i] - y[j]) * (px - x[j]) < 0f) return false
            j = i
        }
        return true
    }
}

private open class Solid(val corners: FloatArray) {
    val shade = Outline(corners.size / 3)
    val softEdge = Outline(corners.size / 3 * 2)
}

private class House(
    val x0: Float, val y0: Float, val x1: Float, val y1: Float,
    val height: Float, val roof: Roof, val ridge: Float, random: Random,
) : Solid(cornersOf(x0, y0, x1, y1, height, roof, ridge)) {
    val middle = (x0 + x1) / 2f
    val wall = WALLS[random.nextInt(WALLS.size)]
    val lamps = random.nextInt()
    val chimney = if (roof != Roof.Tower && random.nextFloat() < 0.55f) 0.25f + random.nextFloat() * 0.5f else 0f
    val icing = FloatArray(9) { 0.10f + random.nextFloat() * 0.14f }
}

private fun cornersOf(
    x0: Float, y0: Float, x1: Float, y1: Float, height: Float, roof: Roof, ridge: Float,
): FloatArray {
    val box = floatArrayOf(
        x0, y0, 0f, x1, y0, 0f, x1, y1, 0f, x0, y1, 0f,
        x0, y0, height, x1, y0, height, x1, y1, height, x0, y1, height,
    )
    val mx = (x0 + x1) / 2f
    val my = (y0 + y1) / 2f
    val top = height + ridge
    return when (roof) {
        Roof.Flat -> box
        Roof.Across -> box + floatArrayOf(x0, my, top, x1, my, top)
        Roof.Along -> box + floatArrayOf(mx, y0, top, mx, y1, top)
        Roof.Tower -> box + floatArrayOf(mx, my, top)
    }
}

private interface Thing {
    val x: Float
    val y: Float
}

private class Tree(override val x: Float, override val y: Float, val size: Float, val turn: Float) :
    Thing, Solid(FloatArray(27) { i ->
        val corner = i / 3 - 1
        when {
            corner < 0 -> floatArrayOf(x, y, 2.3f * size)[i]
            i % 3 == 0 -> x + cos(corner * TURN / 8f) * 0.74f * size
            i % 3 == 1 -> y + sin(corner * TURN / 8f) * 0.74f * size
            else -> 0.35f * size
        }
    })

private class Gift(override val x: Float, override val y: Float, val color: Color, val beat: Float) : Thing

private class Wire(val x0: Float, val x1: Float, val y: Float)

private class Drift(val x: Float, val y: Float, val width: Float, val height: Float)

private class Street(
    val top: Float, val bottom: Float, val gap: Float,
    val houses: List<House>, val things: MutableList<Thing>, val wires: List<Wire>, val drifts: List<Drift>,
)

private enum class Bit { Steam, Sweat, Spark }

private class Speck(
    val kind: Bit, var x: Float, val y: Float, var z: Float,
    val vx: Float, var vz: Float, val fall: Float, val life: Float, val size: Float, val color: Color,
) {
    var age = 0f
}

private class Mark(val x: Float, val y: Float, val size: Float) {
    var age = 0f
}

private class Stick(val reach: Float) {
    var held = false
        private set
    var from = Offset.Zero
        private set
    var at = Offset.Zero
        private set

    val pull: Offset
        get() {
            val way = at - from
            val length = way.getDistance()
            return if (!held || length < reach * 0.12f) Offset.Zero else way / max(length, reach)
        }

    fun press(position: Offset) {
        from = position
        at = position
        held = true
    }

    fun drag(position: Offset) {
        at = position
        val way = at - from
        val length = way.getDistance()
        if (length > reach) from = at - way * (reach / length)
    }

    fun release() {
        held = false
    }
}

private class Town(val tall: Float, val across: Float, seed: Int, started: Boolean) {
    private val random = Random(seed)
    val streets = ArrayList<Street>()
    val specks = ArrayList<Speck>()
    val puddles = ArrayList<Mark>()
    val trail = ArrayList<Mark>()

    var phase by mutableStateOf(if (started) Phase.Walking else Phase.Ready)
        private set
    var banner by mutableStateOf(Banner.None)
        private set
    var gifts by mutableIntStateOf(0)
        private set
    var metres by mutableIntStateOf(0)
        private set
    var minutes by mutableIntStateOf(0)
        private set
    var day by mutableIntStateOf(1)
        private set

    var x = MIDDLE
        private set
    var y = 0f
        private set
    var vx = 0f
        private set
    var vy = 0f
        private set
    var lookX = 0f
        private set
    var lookY = 1f
        private set
    var hop = 0f
        private set
    var camera = 0f
        private set
    var mass = 1f
        private set
    var bulk = 1f
        private set
    var heat = 0f
        private set
    var melted = 0f
        private set

    var share = 0f
        private set
    var light = 0f
        private set
    var night = 0f
        private set
    var hour = 6f
        private set
    var sunAngle = 0f
        private set
    var sunHeight = 0f
        private set
    var sunlight = Color.White
        private set
    var shade = Color.White
        private set
    var slideX = 0f
        private set
    var slideY = 0f
        private set
    private var earlyX = 0f
    private var earlyY = 0f
    private var lateX = 0f
    private var lateY = 0f

    var santaFlies = false
        private set
    var santaX = 0f
        private set
    var santaY = 0f
        private set

    private var clock = SUNRISE
    private var time = 0f
    private var rewind = 0f
    private var rewindFrom = 0f
    private var santaDay = 0
    private var drip = 0f
    private var nextY = 12.5f
    private var gapAbove = 3.2f
    private var built = 0
    private val startY: Float
    private val px = FloatArray(24)
    private val py = FloatArray(24)

    init {
        buildStreet()
        buildStreet()
        y = nextY + gapAbove * 0.52f
        startY = y
        camera = y - tall * 0.62f
        fillTown()
        moveSun()
        castShadows()
    }

    fun start() {
        if (phase != Phase.Ready) return
        phase = Phase.Walking
        rewindFrom = clock
        rewind = REWIND
    }

    private fun between(a: Float, b: Float) = a + random.nextFloat() * (b - a)

    private fun buildStreet() {
        val bottom = nextY
        val top = bottom - between(2.2f, 3.0f)
        val gap = gapAbove
        val left = MIDDLE - across / 2f
        val houses = ArrayList<House>()
        val wires = ArrayList<Wire>()
        var at = left - SIDE - between(-0.5f, 1f)
        while (at < left + across + SIDE) {
            val tower = random.nextFloat() < 0.08f
            val roof = if (tower) Roof.Tower else Roof.entries[random.nextInt(3)]
            val width = if (tower) 1.9f else between(2.2f, 3.9f)
            val height = if (tower) between(3.3f, 3.8f) else 1.5f + random.nextFloat().pow(1.3f) * 2.1f
            val ridge = when (roof) {
                Roof.Flat -> 0f
                Roof.Tower -> 1.7f
                else -> between(0.55f, 0.95f)
            }
            val front = bottom - between(0f, 0.3f)
            val back = if (tower) front - 1.9f else top + between(0f, 0.3f)
            houses += House(at, back, at + width, front, height, roof, ridge, random)
            val alley = between(1.5f, 2.3f)
            if (random.nextFloat() < 0.6f) wires += Wire(at + width, at + width + alley, bottom - 0.4f)
            at += width + alley
        }
        houses.sortByDescending { abs(it.middle - MIDDLE) }

        val things = ArrayList<Thing>()
        at = left - 7f
        while (at < left + across + 7f) {
            val treeX = at + between(0f, 2f)
            val treeY = bottom + between(0.9f, gap - 0.8f)
            val atStart = built == 2 && abs(treeX - MIDDLE) < 2f
            if (random.nextFloat() < 0.42f && !atStart) {
                things += Tree(treeX, treeY, between(0.85f, 1.15f), between(0f, 360f))
            }
            at += 3f
        }
        if (built > 2) repeat(2) { i ->
            val giftX = between(1f, WIDE - 1f)
            val giftY = bottom + gap * between(0.38f, 0.58f)
            val free = things.none { hypot(it.x - giftX, it.y - giftY) < 1.25f }
            if (free && random.nextFloat() < (if (i == 0) 0.95f else 0.7f)) {
                things += Gift(giftX, giftY, GIFTS[random.nextInt(GIFTS.size)], between(0f, TURN))
            }
        }
        things.sortBy { it.y }

        val drifts = List((across * 0.6f).toInt()) {
            Drift(left + between(-0.5f, across + 0.5f), bottom + between(0f, gap), between(0.35f, 1.15f), between(0.10f, 0.26f))
        }
        streets += Street(top, bottom, gap, houses, things, wires, drifts)
        gapAbove = between(3.0f, 3.7f)
        nextY = top - gapAbove
        built++
    }

    private fun fillTown() {
        while (nextY > camera - 7f) buildStreet()
        while (streets.isNotEmpty() && streets[0].top > camera + tall + 5f) streets.removeAt(0)
    }

    private fun highestSun() = (58f + 5f * min(3, day - 1)) / TO_DEGREES

    private fun heightAt(angle: Float) = highestSun() * sin(angle)

    private fun reachAt(angle: Float) = min(LONGEST_SHADOW, 1f / tan(max(heightAt(angle), 0.03f)))

    private fun moveSun() {
        val dark = clock > DAY
        share = if (clock > DAY + NIGHT / 2f) 0f else (clock / DAY).coerceIn(0f, 1f)
        night = if (dark) ramp((clock - DAY) / 1.6f) * ramp((DAY + NIGHT - clock) / 1.4f) else 0f
        light = if (dark) 0f else ramp(share / 0.05f) * ramp((1f - share) / 0.05f)
        hour = if (dark) 18f + 12f * (clock - DAY) / NIGHT else 6f + 12f * share
        sunAngle = HALF_TURN * share
        sunHeight = heightAt(sunAngle)
        slideX = cos(sunAngle) * reachAt(sunAngle)
        slideY = sin(sunAngle) * reachAt(sunAngle)
        val early = HALF_TURN * (share - 0.013f).coerceAtLeast(0f)
        earlyX = cos(early) * reachAt(early)
        earlyY = sin(early) * reachAt(early)
        val late = HALF_TURN * (share + 0.013f).coerceAtMost(1f)
        lateX = cos(late) * reachAt(late)
        lateY = sin(late) * reachAt(late)

        var i = 0
        while (i < HOURS.size - 2 && share > HOURS[i + 1].share) i++
        val from = HOURS[i]
        val to = HOURS[i + 1]
        val part = ((share - from.share) / (to.share - from.share)).coerceIn(0f, 1f)
        sunlight = mix(from.sunlight, to.sunlight, part)
        shade = mix(from.shade, to.shade, part)
        if (dark) {
            val towardsMorning = ramp(clock - DAY - NIGHT / 2f)
            shade = mix(mix(HOURS.last().shade, HOURS.first().shade, towardsMorning), DARKNESS, night)
            sunlight = shade
        }
        val clockMinutes = if (dark) 18 * 60 else 6 * 60 + (share * 72f).toInt() * 10
        if (minutes != clockMinutes) minutes = clockMinutes
    }

    private fun castShadows() {
        for (street in streets) {
            for (house in street.houses) cast(house)
            for (thing in street.things) if (thing is Tree) cast(thing)
        }
    }

    private fun cast(solid: Solid) {
        val c = solid.corners
        var n = 0
        for (i in 0 until c.size / 3) {
            px[n] = c[i * 3] + c[i * 3 + 2] * slideX
            py[n++] = c[i * 3 + 1] + c[i * 3 + 2] * slideY
        }
        solid.shade.wrap(px, py, n)
        n = 0
        for (i in 0 until c.size / 3) {
            px[n] = c[i * 3] + c[i * 3 + 2] * earlyX
            py[n++] = c[i * 3 + 1] + c[i * 3 + 2] * earlyY
            px[n] = c[i * 3] + c[i * 3 + 2] * lateX
            py[n++] = c[i * 3 + 1] + c[i * 3 + 2] * lateY
        }
        solid.softEdge.wrap(px, py, n)
    }

    private fun inShade(px: Float, py: Float): Boolean {
        if (santaFlies && px > santaX - 1.5f && px < santaX + 6.6f && py > santaY - 1.2f && py < santaY + 0.8f) return true
        for (street in streets) {
            if (street.top > py + 0.1f || street.bottom + street.gap + 6f < py) continue
            for (house in street.houses) if (house.shade.contains(px, py)) return true
            for (thing in street.things) if (thing is Tree && thing.shade.contains(px, py)) return true
        }
        return false
    }

    fun step(dt: Float, pull: Offset) {
        time += dt
        ageMarks(dt)
        if (phase == Phase.Melted) {
            melted += dt
            if (santaFlies) flySanta(dt)
            return
        }
        when {
            phase == Phase.Ready -> clock = DAY * (0.5f - 0.44f * cos(time * 0.5f))
            rewind > 0f -> {
                rewind = max(0f, rewind - dt)
                clock = mix(SUNRISE, rewindFrom, ramp(rewind / REWIND))
            }
            else -> clock += dt
        }
        if (clock >= DAY + NIGHT) {
            clock -= DAY + NIGHT
            day++
        }
        moveSun()
        val playing = phase == Phase.Walking && rewind == 0f
        walk(dt, if (phase == Phase.Walking) pull else Offset.Zero)
        if (playing) flySanta(dt)
        castShadows()
        if (playing) meltOrFreeze(dt)
        bulk += (mass - bulk) * (1f - exp(-9f * dt))
        val news = when {
            phase != Phase.Walking -> Banner.None
            clock > DAY + 0.8f && clock < DAY + NIGHT - 1.4f -> Banner.Night
            day > 1 && clock < 2.6f -> Banner.Morning
            else -> Banner.None
        }
        if (banner != news) banner = news
    }

    private fun walk(dt: Float, pull: Offset) {
        val ease = 1f - exp(-14f * dt)
        vx += (pull.x * WALK - vx) * ease
        vy += (pull.y * WALK - vy) * ease
        x += vx * dt
        y += vy * dt
        val speed = hypot(vx, vy)
        hop += dt * if (speed > 0.3f) 9f else 2.4f
        if (speed > 0.3f) {
            val turn = 1f - exp(-10f * dt)
            lookX += (vx / speed - lookX) * turn
            lookY += (vy / speed - lookY) * turn
        }
        for (street in streets) {
            if (street.top > y + 2f || street.bottom + street.gap < y - 2f) continue
            for (house in street.houses) keepOut(x.coerceIn(house.x0, house.x1), y.coerceIn(house.y0, house.y1), BODY)
            for (i in street.things.indices.reversed()) {
                val thing = street.things[i]
                if (thing is Tree) {
                    keepOut(thing.x, thing.y, BODY + 0.16f)
                } else if (thing is Gift && hypot(x - thing.x, y - thing.y) < 0.75f) {
                    street.things.removeAt(i)
                    unwrap(thing)
                }
            }
        }
        x = x.coerceIn(0.5f, WIDE - 0.5f)
        y = min(y, camera + tall - 1.6f)
        val last = trail.lastOrNull()
        if (last == null || hypot(last.x - x, last.y - y) > 0.24f) trail += Mark(x, y, 0.60f + 0.40f * bulk)
        val wanted = y - tall * 0.62f
        if (wanted < camera) camera += (wanted - camera) * (1f - exp(-5f * dt))
        fillTown()
        val walked = ((startY - y) * 2f).roundToInt()
        if (walked > metres) metres = walked
    }

    private fun keepOut(fromX: Float, fromY: Float, near: Float) {
        val dx = x - fromX
        val dy = y - fromY
        val distance = hypot(dx, dy)
        if (distance >= near || distance < 0.0001f) return
        x = fromX + dx / distance * near
        y = fromY + dy / distance * near
    }

    private fun unwrap(gift: Gift) {
        gifts++
        mass = min(1f, mass + GIFT_SNOW)
        repeat(12) { i ->
            val angle = between(0f, TURN)
            specks += Speck(Bit.Spark, gift.x, gift.y, 0.4f, cos(angle) * 1.6f, between(2f, 3.6f), 7f, 0.8f, 0.13f, SPARKS[i % 3])
        }
    }

    private fun flySanta(dt: Float) {
        if (santaDay < day && share > 0.44f && share < 1f) {
            santaDay = day
            santaFlies = true
            santaX = MIDDLE - across / 2f - 7.5f
            santaY = y
        }
        if (!santaFlies) return
        santaX += 3.9f * dt
        santaY += (y - santaY) * (1f - exp(-1.6f * dt))
        if (santaX > MIDDLE + across / 2f + 2f) santaFlies = false
    }

    private fun meltOrFreeze(dt: Float) {
        var sunny = 0f
        if (light > 0f) {
            if (!inShade(x, y)) sunny += 0.2f
            if (!inShade(x + 0.24f, y)) sunny += 0.2f
            if (!inShade(x - 0.24f, y)) sunny += 0.2f
            if (!inShade(x, y + 0.2f)) sunny += 0.2f
            if (!inShade(x, y - 0.2f)) sunny += 0.2f
        }
        heat = sunny * light
        val warmth = light * (0.45f + 0.55f * sin(sunAngle)) * (1f + HOTTER * (day - 1))
        val cold = if (clock > DAY) NIGHT_SNOW else 0f
        mass = min(1f, mass + (cold - warmth * (AIR_MELT + SUN_MELT * sunny)) * dt)
        drip += warmth * sunny * dt * 9f
        while (drip > 1f) {
            drip--
            drop()
        }
        if (mass <= 0f) {
            mass = 0f
            phase = Phase.Melted
        }
    }

    private fun drop() {
        val angle = between(0f, TURN)
        puddles += Mark(x + cos(angle) * 0.25f, y + sin(angle) * 0.16f + 0.1f, between(0.07f, 0.20f))
        specks += if (random.nextBoolean()) {
            Speck(Bit.Steam, x + cos(angle) * 0.2f, y, 0.9f, cos(angle) * 0.2f, 1.1f, 0f, 0.9f, 0.12f, Color.White)
        } else {
            Speck(Bit.Sweat, x, y, 1.5f * (0.60f + 0.40f * bulk), sign(cos(angle)) * between(0.7f, 1.2f), 1.5f, 7f, 0.6f, 0.055f, Color(0xFF46AAFF))
        }
    }

    private fun ageMarks(dt: Float) {
        for (speck in specks) {
            speck.age += dt
            speck.x += speck.vx * dt
            speck.z += speck.vz * dt
            speck.vz -= speck.fall * dt
        }
        specks.removeAll { it.age >= it.life || it.z < -0.05f }
        for (puddle in puddles) puddle.age += dt
        puddles.removeAll { it.age >= 6f }
        for (mark in trail) mark.age += dt
        trail.removeAll { it.age >= 7f }
    }
}

private fun starPath(points: Int, inner: Float) = Path().apply {
    for (i in 0 until points * 2) {
        val angle = (i.toFloat() / points - 0.5f) * HALF_TURN
        val radius = if (i % 2 == 0) 100f else 100f * inner
        if (i == 0) moveTo(cos(angle) * radius, sin(angle) * radius) else lineTo(cos(angle) * radius, sin(angle) * radius)
    }
    close()
}

private fun glowOf(color: Color) =
    Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = Offset.Zero, radius = 100f)

private class Painter(private val town: Town, private val unit: Float) {
    private val path = Path()
    private val pine = starPath(11, 0.76f)
    private val star = starPath(5, 0.45f)
    private val lampGlow = glowOf(Color(0xFFFFBE5A))
    private val goldGlow = glowOf(Color(0xFFFFD966))
    private val sunGlow = glowOf(Color(0xFFFFE68C))
    private val moonGlow = glowOf(Color(0xFFCCE0FF))
    private val haze = Brush.radialGradient(
        0.33f to Color(0x00FF601E), 1f to Color(0xFFFF601E),
        center = Offset(town.across / 2f, town.tall * 0.55f) * unit, radius = max(town.tall, town.across) * 0.62f * unit,
    )
    private val thread = Stroke(0.025f * unit)
    private val rim = Stroke(0.05f * unit)
    private val band = Stroke(0.09f * unit, cap = StrokeCap.Round)
    private val seeThrough = Paint().apply { alpha = 0.5f }
    private val ghost = Paint().apply { alpha = 0.45f }

    private var time = 0f
    private var midX = 0f
    private var camera = 0f
    private var eye = 0f
    private var light = 0f
    private var night = 0f
    private var toSunX = 0f
    private var toSunY = 0f
    private var toSunZ = 0f

    private fun sx(x: Float, z: Float = 0f) = midX + (x - MIDDLE) * (1f + LEAN_X * z) * unit

    private fun sy(y: Float, z: Float = 0f) = (eye + (y - eye) * (1f + LEAN_Y * z) - camera) * unit

    private fun facing(x: Float, y: Float, z: Float) =
        light * min(1f, 0.18f + 0.95f * max(0f, x * toSunX + y * toSunY + z * toSunZ))

    private fun tint(base: Color, sun: Float) = base * mix(town.shade, town.sunlight, sun.coerceIn(0f, 1f))

    private fun ground(sun: Float) = mix(SHADED_GROUND * town.shade, SUNNY_GROUND * town.sunlight, sun)

    private fun snow(sun: Float): Color {
        val lit = (sun + 0.12f * light).coerceIn(0f, 1f)
        val day = mix(mix(SNOW * town.shade, Color.White, 0.16f), SNOW * mix(town.sunlight, Color.White, 0.55f), lit)
        return mix(day, MOONLIGHT, 0.30f * night)
    }

    private fun moveTo(x: Float, y: Float, z: Float) {
        path.rewind()
        path.moveTo(sx(x, z), sy(y, z))
    }

    private fun lineTo(x: Float, y: Float, z: Float) = path.lineTo(sx(x, z), sy(y, z))

    private fun DrawScope.fill(color: Color) {
        path.close()
        drawPath(path, color)
    }

    private fun DrawScope.oval(x: Float, y: Float, rx: Float, ry: Float, color: Color) =
        drawOval(color, Offset(x - rx, y - ry), Size(rx * 2f, ry * 2f))

    private fun DrawScope.line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, color: Color) =
        drawLine(color, Offset(x0, y0), Offset(x1, y1), width, StrokeCap.Round)

    private fun DrawScope.frontRect(x0: Float, x1: Float, y: Float, z0: Float, z1: Float, color: Color) {
        val z = (z0 + z1) / 2f
        val left = sx(x0, z)
        val top = sy(y, z1)
        drawRect(color, Offset(left, top), Size(sx(x1, z) - left, sy(y, z0) - top))
    }

    private fun DrawScope.shape(shape: Path, x: Float, y: Float, rx: Float, ry: Float, degrees: Float, color: Color) =
        withTransform({
            translate(x, y)
            scale(rx / 100f, ry / 100f, Offset.Zero)
            rotate(degrees, Offset.Zero)
        }) { drawPath(shape, color) }

    private fun DrawScope.glow(brush: Brush, x: Float, y: Float, rx: Float, ry: Float, alpha: Float) =
        withTransform({
            translate(x, y)
            scale(rx / 100f, ry / 100f, Offset.Zero)
        }) { drawCircle(brush, 100f, Offset.Zero, alpha.coerceIn(0f, 1f)) }

    fun DrawScope.paint(now: Float, stick: Stick) {
        time = now
        midX = size.width / 2f
        camera = town.camera
        eye = camera + town.tall + EYE
        light = town.light
        night = town.night
        toSunX = -cos(town.sunAngle) * cos(town.sunHeight)
        toSunY = -sin(town.sunAngle) * cos(town.sunHeight)
        toSunZ = sin(town.sunHeight)

        drawRect(ground(light))
        if (light > 0f) shadows()
        groundMarks()
        if (night > 0f) lampLight()
        townAndSnowman()
        if (town.santaFlies) santaShadow()
        specks()
        if (night > 0f) snowfall()
        if (town.phase == Phase.Walking && town.heat > 0f) heatHaze()
        sky()
        if (town.phase == Phase.Walking) snowLeft()
        if (stick.held && town.phase == Phase.Walking) joystick(stick)
    }

    private fun DrawScope.outline(outline: Outline, color: Color) {
        if (outline.size < 3 || sx(outline.right) < 0f || sx(outline.left) > size.width) return
        if (sy(outline.bottom) < 0f || sy(outline.top) > size.height) return
        path.rewind()
        path.moveTo(sx(outline.x[0]), sy(outline.y[0]))
        for (i in 1 until outline.size) path.lineTo(sx(outline.x[i]), sy(outline.y[i]))
        fill(color)
    }

    private fun DrawScope.shadows() {
        val soft = ground(light * 0.55f)
        val dark = ground(0f)
        for (street in town.streets) {
            for (house in street.houses) outline(house.softEdge, soft)
            for (thing in street.things) {
                if (thing is Tree) {
                    outline(thing.softEdge, soft)
                } else {
                    line(sx(thing.x), sy(thing.y), sx(thing.x + town.slideX * 0.45f), sy(thing.y + town.slideY * 0.45f), 0.4f * unit, soft)
                }
            }
        }
        if (town.phase != Phase.Melted) {
            val scale = 0.60f + 0.40f * town.bulk
            val long = 1.15f * scale
            line(sx(town.x), sy(town.y), sx(town.x + town.slideX * long), sy(town.y + town.slideY * long), 0.62f * scale * unit, dark)
        }
        for (street in town.streets) {
            for (house in street.houses) outline(house.shade, dark)
            for (thing in street.things) if (thing is Tree) outline(thing.shade, dark)
        }
    }

    private fun DrawScope.groundMarks() {
        val pavement = Color(0x0D28325A)
        val drift = Color.White.copy(alpha = 0.34f - 0.20f * night)
        val bank = Color.White.copy(alpha = 0.60f - 0.40f * night)
        for (street in town.streets) {
            val top = sy(street.top - 0.45f)
            drawRect(pavement, Offset(0f, top), Size(size.width, sy(street.bottom + 0.45f) - top))
            for (d in street.drifts) oval(sx(d.x), sy(d.y), d.width * unit, d.height * unit, drift)
            for (house in street.houses) if (seen(house)) {
                oval(sx(house.middle), sy(house.y1 + 0.02f), ((house.x1 - house.x0) / 2f + 0.16f) * unit, 0.2f * unit, bank)
            }
        }
        for (mark in town.trail) {
            val fresh = 1f - mark.age / 7f
            oval(sx(mark.x), sy(mark.y + 0.03f), 0.26f * mark.size * unit, 0.17f * mark.size * unit, Color(0xFF323C82).copy(alpha = 0.055f * fresh))
        }
        for (mark in town.puddles) {
            val wet = 1f - mark.age / 6f
            oval(sx(mark.x), sy(mark.y), mark.size * 1.5f * unit, mark.size * unit, Color(0xFF4678C8).copy(alpha = 0.30f * wet))
        }
    }

    private fun DrawScope.seen(house: House) =
        sx(house.x1, house.height) > -unit && sx(house.x0, house.height) < size.width + unit &&
            house.y1 > camera - 0.2f && house.y0 < camera + town.tall + 2.5f

    private fun DrawScope.lampLight() {
        for (street in town.streets) for (house in street.houses) if (seen(house)) {
            glow(lampGlow, sx(house.middle), sy(house.y1 + 0.1f), (house.x1 - house.x0) * 0.75f * unit, 1.9f * unit, 0.55f * night)
        }
    }

    private fun DrawScope.townAndSnowman() {
        var drawn = false
        for (i in town.streets.indices.reversed()) {
            val street = town.streets[i]
            if (!drawn && town.y < street.bottom - 0.3f) {
                snowman()
                drawn = true
            }
            for (house in street.houses) if (seen(house)) drawHouse(house)
            for (wire in street.wires) drawWire(wire)
            for (thing in street.things) {
                if (!drawn && town.y < thing.y) {
                    snowman()
                    drawn = true
                }
                if (thing.y < camera - 0.8f || thing.y > camera + town.tall + 2f || abs(thing.x - MIDDLE) > town.across / 2f + 1f) continue
                if (thing is Tree) drawTree(thing) else if (thing is Gift) drawGift(thing)
            }
        }
        if (!drawn) snowman()
        if (town.phase == Phase.Walking && hidden()) {
            drawIntoCanvas { it.saveLayer(aroundSnowman(), ghost) }
            snowman()
            drawIntoCanvas { it.restore() }
        }
    }

    private fun aroundSnowman(): Rect {
        val x = sx(town.x)
        val y = sy(town.y)
        return Rect(x - 1.2f * unit, y - 2.4f * unit, x + 1.2f * unit, y + 0.8f * unit)
    }

    private fun hidden(): Boolean {
        for (street in town.streets) for (house in street.houses) {
            if (town.y >= house.y0 || town.x < house.x0 - 0.2f || town.x > house.x1 + 0.2f) continue
            val lean = (house.height + house.ridge * 0.6f) * LEAN_Y * (eye - house.y0)
            if (town.y - 0.5f > house.y0 - lean - 0.4f) return true
        }
        return false
    }

    private fun DrawScope.drawHouse(h: House) {
        val x0 = h.x0
        val x1 = h.x1
        val y0 = h.y0
        val y1 = h.y1
        val my = (y0 + y1) / 2f
        val mx = h.middle
        val height = h.height
        val top = height + h.ridge
        val eaves = 0.12f

        if (x0 > MIDDLE || x1 < MIDDLE) {
            val side = if (x0 > MIDDLE) x0 else x1
            moveTo(side, y0, 0f)
            lineTo(side, y1, 0f)
            lineTo(side, y1, height)
            if (h.roof == Roof.Across) lineTo(side, my, top)
            lineTo(side, y0, height)
            fill(tint(h.wall, max(0.2f * light, facing(if (x0 > MIDDLE) -1f else 1f, 0f, 0f))))
        }
        moveTo(x0, y1, 0f)
        lineTo(x1, y1, 0f)
        lineTo(x1, y1, height)
        if (h.roof == Roof.Along) lineTo(mx, y1, top)
        lineTo(x0, y1, height)
        fill(tint(h.wall, 0.34f * light))
        frontRect(x0, x1, y1, 0f, 0.16f, tint(h.wall * Color(0xFFCCCCD9), 0.3f * light))
        windows(h)
        if (h.roof != Roof.Along) icing(h, x0 - eaves, x1 + eaves, y1 + eaves)

        when (h.roof) {
            Roof.Flat -> {
                val sun = facing(0f, 0f, 1f)
                roof(x0 - eaves, y0 - eaves, x1 + eaves, y1 + eaves, height, snow(sun) * Color(0xFFDBE6F5))
                roof(x0 + 0.1f, y0 + 0.1f, x1 - 0.1f, y1 - 0.12f, height, snow(sun))
            }
            Roof.Across -> {
                val half = (y1 - y0) / 2f
                val slope = hypot(half, h.ridge)
                moveTo(x0 - eaves, y0 - eaves, height)
                lineTo(x1 + eaves, y0 - eaves, height)
                lineTo(x1 + eaves, my, top)
                lineTo(x0 - eaves, my, top)
                fill(snow(facing(0f, -h.ridge / slope, half / slope)))
                moveTo(x0 - eaves, y1 + eaves, height - 0.06f)
                lineTo(x1 + eaves, y1 + eaves, height - 0.06f)
                lineTo(x1 + eaves, my, top)
                lineTo(x0 - eaves, my, top)
                fill(snow(facing(0f, h.ridge / slope, half / slope) * 0.8f))
            }
            Roof.Along -> {
                val half = (x1 - x0) / 2f
                val slope = hypot(half, h.ridge)
                moveTo(x0 - eaves, y0 - eaves, height - 0.05f)
                lineTo(x0 - eaves, y1 + eaves, height - 0.05f)
                lineTo(mx, y1 + eaves, top)
                lineTo(mx, y0 - eaves, top)
                fill(snow(facing(-h.ridge / slope, 0f, half / slope)))
                moveTo(x1 + eaves, y0 - eaves, height - 0.05f)
                lineTo(x1 + eaves, y1 + eaves, height - 0.05f)
                lineTo(mx, y1 + eaves, top)
                lineTo(mx, y0 - eaves, top)
                fill(snow(facing(h.ridge / slope, 0f, half / slope)))
            }
            Roof.Tower -> {
                val half = (x1 - x0) / 2f
                val slope = hypot(half, h.ridge)
                val up = half / slope
                val out = h.ridge / slope
                spire(x0 - eaves, y0 - eaves, x1 + eaves, y0 - eaves, mx, my, height, top, snow(facing(0f, -out, up)))
                spire(x0 - eaves, y0 - eaves, x0 - eaves, y1 + eaves, mx, my, height, top, snow(facing(-out, 0f, up)))
                spire(x1 + eaves, y0 - eaves, x1 + eaves, y1 + eaves, mx, my, height, top, snow(facing(out, 0f, up)))
                spire(x0 - eaves, y1 + eaves, x1 + eaves, y1 + eaves, mx, my, height, top, snow(facing(0f, out, up) * 0.8f))
                clockFace(sx(mx, 2.55f), sy(y1, 2.55f), 0.42f * unit)
            }
        }
        if (h.chimney > 0f) chimney(h)
    }

    private fun DrawScope.roof(x0: Float, y0: Float, x1: Float, y1: Float, z: Float, color: Color) {
        moveTo(x0, y0, z)
        lineTo(x1, y0, z)
        lineTo(x1, y1, z)
        lineTo(x0, y1, z)
        fill(color)
    }

    private fun DrawScope.spire(
        ax: Float, ay: Float, bx: Float, by: Float, topX: Float, topY: Float, z: Float, top: Float, color: Color,
    ) {
        moveTo(ax, ay, z)
        lineTo(bx, by, z)
        lineTo(topX, topY, top)
        fill(color)
    }

    private fun DrawScope.icing(h: House, x0: Float, x1: Float, y: Float) {
        val color = snow(0.42f * light)
        val count = h.icing.size
        val half = (x1 - x0) / count / 2f
        for (i in 0 until count) {
            val x = x0 + half * (2 * i + 1)
            oval(sx(x, h.height), sy(y, h.height), half * 1.06f * unit, h.icing[i] * unit, color)
        }
    }

    private fun DrawScope.windows(h: House) {
        val columns = max(2, ((h.x1 - h.x0) / 0.72f).toInt())
        val floors = if (h.roof == Roof.Tower) 2 else max(1, ((h.height - 0.45f) / 0.95f).toInt())
        val door = columns / 2
        val glass = mix(Color(0xFF3D4D80), Color(0xFF212957), night)
        val lamp = mix(Color(0xFF334275), Color(0xFFFFCC6B), night)
        val halo = Color(0xFFFFBE5A).copy(alpha = 0.28f * night)
        for (floor in 0 until floors) for (column in 0 until columns) {
            val x = h.x0 + (column + 0.5f) * (h.x1 - h.x0) / columns
            val z = 0.42f + floor * 0.95f
            if (floor == 0 && column == door) {
                frontRect(x - 0.22f, x + 0.22f, h.y1, 0f, 0.88f, tint(Color(0xFF6B3D33), 0.4f * light))
                val at = Offset(sx(x, 0.62f), sy(h.y1, 0.62f))
                drawCircle(tint(Color(0xFF2E8557), 0.6f * light), 0.095f * unit, at, style = rim)
                drawCircle(RED, 0.035f * unit, at + Offset(0f, 0.095f * unit))
                continue
            }
            val on = night > 0f && ((h.lamps shr ((floor * columns + column) % 31)) and 1) == 1
            if (on) frontRect(x - 0.23f, x + 0.23f, h.y1, z - 0.09f, z + 0.55f, halo)
            frontRect(x - 0.15f, x + 0.15f, h.y1, z, z + 0.46f, if (on) lamp else glass)
        }
    }

    private fun DrawScope.clockFace(x: Float, y: Float, radius: Float) {
        drawCircle(mix(Color(0xFFFAF5E6), Color(0xFFFFDB8C), night), radius, Offset(x, y))
        drawCircle(Color(0xFF4A3A3A), radius, Offset(x, y), style = rim)
        val short = town.hour / 12f * TURN
        val long = town.hour * TURN
        line(x, y, x + sin(short) * radius * 0.5f, y - cos(short) * radius * 0.5f, 0.06f * unit, INK)
        line(x, y, x + sin(long) * radius * 0.76f, y - cos(long) * radius * 0.76f, 0.04f * unit, INK)
    }

    private fun DrawScope.chimney(h: House) {
        val x = mix(h.x0, h.x1, h.chimney)
        val y = mix(h.y0, h.y1, 0.42f)
        val bottom = h.height + h.ridge * 0.4f
        val top = h.height + h.ridge + 0.42f
        val half = 0.17f
        moveTo(x - half, y + half, bottom)
        lineTo(x + half, y + half, bottom)
        lineTo(x + half, y + half, top)
        lineTo(x - half, y + half, top)
        fill(tint(Color(0xFFB8705F), 0.25f * light))
        roof(x - half, y - half, x + half, y + half, top, tint(Color(0xFFD9927E), max(0.35f * light, facing(0f, 0f, 1f))))
        roof(x - half * 0.55f, y - half * 0.55f, x + half * 0.55f, y + half * 0.55f, top, Color(0xFF3A2A35))
        val smoke = mix(town.shade, Color.White, 0.55f)
        for (i in 0 until 3) {
            val age = (time * 0.28f + i / 3f + h.chimney) % 1f
            val rise = top + 0.1f + age * 1.8f
            drawCircle(smoke.copy(alpha = 0.38f * (1f - age)), (0.10f + 0.24f * age) * unit, Offset(sx(x + age * 0.7f, rise), sy(y, rise)))
        }
    }

    private fun DrawScope.drawWire(w: Wire) {
        if (sx(w.x1, 2f) < 0f || sx(w.x0, 2f) > size.width || w.y < camera || w.y > camera + town.tall + 2f) return
        path.rewind()
        path.moveTo(sx(w.x0, 1.85f), sy(w.y, 1.85f))
        path.quadraticTo(sx((w.x0 + w.x1) / 2f, 1.175f), sy(w.y, 1.175f), sx(w.x1, 1.85f), sy(w.y, 1.85f))
        drawPath(path, Color(0xB328283C), style = thread)
        val bulbs = max(4, ((w.x1 - w.x0) / 0.3f).roundToInt())
        for (i in 1 until bulbs) {
            val t = i.toFloat() / bulbs
            val z = 1.79f - 1.35f * t * (1f - t)
            bulb(sx(mix(w.x0, w.x1, t), z), sy(w.y, z), 0.062f, BULBS[i % BULBS.size])
        }
    }

    private fun DrawScope.bulb(x: Float, y: Float, radius: Float, color: Color) {
        val at = Offset(x, y)
        if (night > 0f) {
            drawCircle(color.copy(alpha = 0.18f * night), radius * 3.8f * unit, at)
            drawCircle(color.copy(alpha = 0.35f * night), radius * 2.1f * unit, at)
        }
        drawCircle(color, radius * unit, at)
    }

    private fun DrawScope.drawTree(t: Tree) {
        val size = t.size
        line(sx(t.x), sy(t.y), sx(t.x, 0.4f * size), sy(t.y, 0.4f * size), 0.16f * unit, tint(Color(0xFF735240), 0.4f * light))
        for (layer in 0 until 4) {
            val z = (0.35f + layer * 0.5f) * size
            val radius = (0.76f - layer * 0.17f) * size
            val degrees = t.turn + layer * 29f
            val wide = radius * (1f + LEAN_X * z) * unit
            val green = tint(mix(Color(0xFF296B57), Color(0xFF4D9970), layer / 3f), 0.5f * light)
            val frost = tint(mix(Color(0xFF4D8F75), SNOW, 0.35f + layer * 0.18f), 0.75f * light)
            shape(pine, sx(t.x, z), sy(t.y, z), wide, wide * 0.82f, degrees, green)
            shape(pine, sx(t.x, z), sy(t.y - 0.08f * size, z + 0.12f * size), wide * 0.72f, wide * 0.58f, degrees, frost)
            for (i in 0 until 4) {
                val angle = degrees / TO_DEGREES + i * TURN / 4f
                bulb(sx(t.x + cos(angle) * radius * 0.78f, z), sy(t.y + sin(angle) * radius * 0.62f, z), 0.046f, BULBS[(i + layer) % BULBS.size])
            }
        }
        val x = sx(t.x, 2.35f * size)
        val y = sy(t.y, 2.35f * size)
        if (night > 0f) glow(goldGlow, x, y, 0.9f * unit, 0.9f * unit, 0.7f * night)
        shape(star, x, y, 0.17f * size * unit, 0.17f * size * unit, 0f, GOLD)
    }

    private fun DrawScope.drawGift(g: Gift) {
        val z = 0.06f + 0.07f * sin(time * 3f + g.beat)
        val half = 0.23f
        val front = g.y + half * 0.7f
        frontRect(g.x - half, g.x + half, front, z, z + 0.40f, g.color * mix(Color.White, town.shade, 0.35f))
        frontRect(g.x - 0.05f, g.x + 0.05f, front, z, z + 0.40f, RIBBON)
        roof(g.x - half, g.y - half * 0.7f, g.x + half, front, z + 0.40f, mix(g.color, Color.White, 0.22f))
        val x = sx(g.x, z + 0.40f)
        val y = sy(g.y, z + 0.40f)
        line(x, y - 0.13f * unit, x, y + 0.13f * unit, 0.09f * unit, RIBBON)
        line(x - 0.18f * unit, y, x + 0.18f * unit, y, 0.08f * unit, RIBBON)
        oval(x - 0.09f * unit, y - 0.05f * unit, 0.09f * unit, 0.055f * unit, RIBBON)
        oval(x + 0.09f * unit, y - 0.05f * unit, 0.09f * unit, 0.055f * unit, RIBBON)
        val twinkle = 0.12f * unit * sin((time * 0.7f + g.beat) % 1f * HALF_TURN)
        shape(star, x + 0.28f * unit, y - 0.18f * unit, twinkle, twinkle, 0f, Color.White)
    }

    private fun DrawScope.snowman() {
        if (town.phase == Phase.Melted) {
            puddle()
            return
        }
        val moving = hypot(town.vx, town.vy) > 0.3f
        val scale = (0.60f + 0.40f * town.bulk) * unit * 1.16f
        val x = sx(town.x)
        val y = sy(town.y)
        val hop = abs(sin(town.hop)) * if (moving) 0.13f else 0.02f
        val tilt = town.vx * 0.022f
        val lookX = town.lookX
        val lookY = town.lookY
        val belly = y - (0.74f + hop) * scale
        val headX = x + tilt * 2f * scale
        val headY = y - (1.13f + hop * 1.4f) * scale

        oval(x, y + 0.03f * unit, 0.47f * scale, 0.26f * scale, Color(0x471E2D64))
        ball(x, y - (0.27f + hop * 0.4f) * scale, 0.42f * scale)

        val swing = sin(town.hop) * 0.12f
        arm(x, belly, 1f, tilt, swing, scale)
        arm(x, belly, -1f, -tilt, -swing, scale)
        ball(x + tilt * scale, belly, 0.32f * scale)
        val buttonX = x + (tilt + lookX * 0.1f) * scale
        drawCircle(INK, 0.032f * scale, Offset(buttonX, belly - (0.06f - lookY * 0.05f) * scale))
        drawCircle(INK, 0.032f * scale, Offset(buttonX, belly + (0.10f + lookY * 0.05f) * scale))

        val neckX = x + tilt * 1.5f * scale
        val neckY = headY + 0.23f * scale
        val flap = sin(time * 9f) * 0.06f
        line(neckX + 0.12f * scale, neckY + 0.02f * scale, neckX + (0.30f - town.vx * 0.07f) * scale, neckY + (0.22f + flap) * scale, 0.12f * scale, Color(0xFFC93743))
        line(neckX - 0.19f * scale, neckY, neckX + 0.19f * scale, neckY, 0.15f * scale, RED)
        ball(headX, headY, 0.245f * scale)

        val eyeX = headX + lookX * 0.09f * scale
        val eyeY = headY + (lookY * 0.05f - 0.02f) * scale
        drawCircle(INK, 0.034f * scale, Offset(eyeX - 0.085f * scale, eyeY))
        drawCircle(INK, 0.034f * scale, Offset(eyeX + 0.085f * scale, eyeY))
        val worried = town.heat > 0.5f
        val mouthX = headX + lookX * 0.07f * scale
        val mouthY = headY + ((if (worried) 0.21f else 0.10f) + lookY * 0.03f) * scale
        val mouth = (if (worried) 0.05f else 0.085f) * scale
        drawArc(
            INK, if (worried) 198f else 27f, if (worried) 144f else 126f, false,
            Offset(mouthX - mouth, mouthY - mouth), Size(mouth * 2f, mouth * 2f), style = Stroke(0.028f * scale, cap = StrokeCap.Round),
        )
        path.rewind()
        path.moveTo(eyeX - 0.012f * scale, eyeY + 0.035f * scale)
        path.lineTo(eyeX + (0.012f + lookX * 0.04f) * scale, eyeY + 0.12f * scale)
        path.lineTo(eyeX + ((if (lookX >= 0f) 0.05f else -0.05f) + 0.20f * lookX) * scale, eyeY + (0.095f + lookY * 0.05f) * scale)
        fill(CARROT)
        hat(headX, headY - 0.17f * scale, scale, tilt * 2.2f * TO_DEGREES)
    }

    private fun DrawScope.ball(x: Float, y: Float, radius: Float) {
        val hot = town.heat
        val cold = SNOW * town.shade
        val bright = mix(cold, Color.White, 0.80f)
        drawCircle(Color(0x8C465FA0), radius + 0.02f * unit, Offset(x, y))
        drawCircle(mix(cold, Color.White, 0.42f + 0.2f * hot), radius, Offset(x, y))
        val towards = Offset(-cos(town.sunAngle) * 0.12f * (1f - night), -0.12f) * radius
        drawCircle(mix(bright, town.sunlight, hot * 0.55f), radius * 0.82f, Offset(x, y) + towards)
    }

    private fun DrawScope.arm(x: Float, y: Float, side: Float, tilt: Float, swing: Float, scale: Float) {
        val hand = y - (0.16f + swing) * scale
        val end = x + side * (0.58f + tilt) * scale
        line(x + side * 0.24f * scale, y, end, hand, 0.055f * scale, STICK)
        line(end - side * 0.08f * scale, hand + 0.03f * scale, end + side * 0.02f * scale, hand + 0.14f * scale, 0.04f * scale, STICK)
    }

    private fun DrawScope.hat(x: Float, y: Float, scale: Float, degrees: Float) = withTransform({
        translate(x, y)
        rotate(degrees, Offset.Zero)
    }) {
        drawRect(HAT, Offset(-0.17f, -0.30f) * scale, Size(0.34f, 0.32f) * scale)
        oval(0f, -0.30f * scale, 0.17f * scale, 0.05f * scale, Color(0xFF3D3950))
        drawRect(RED, Offset(-0.172f, -0.075f) * scale, Size(0.344f, 0.07f) * scale)
        oval(0f, 0.01f * scale, 0.28f * scale, 0.065f * scale, HAT)
    }

    private fun DrawScope.puddle() {
        val t = ramp(town.melted / 0.9f)
        val u = unit * 0.72f
        val x = sx(town.x)
        val y = sy(town.y)
        oval(x, y + 0.05f * u, (0.5f + 0.75f * t) * u, (0.28f + 0.42f * t) * u, Color(0xBF5A96E1))
        oval(x - 0.2f * u, y - 0.05f * u, (0.3f + 0.4f * t) * u, (0.12f + 0.16f * t) * u, Color(0x8CFFFFFF))
        if (t < 1f) drawCircle(Color.White, 0.5f * (1f - t) * u, Offset(x, y - 0.3f * (1f - t) * u))
        line(x - 0.75f * u, y + 0.20f * u, x - 0.30f * u, y + 0.32f * u, 0.07f * u, STICK)
        line(x + 0.55f * u, y - 0.18f * u, x + 0.95f * u, y + 0.02f * u, 0.07f * u, STICK)
        path.rewind()
        path.moveTo(x + 0.15f * u, y + 0.24f * u)
        path.lineTo(x + 0.20f * u, y + 0.36f * u)
        path.lineTo(x + 0.55f * u, y + 0.34f * u)
        fill(CARROT)
        line(x - 0.35f * u, y + 0.10f * u, x + 0.05f * u, y + 0.20f * u, 0.14f * u, RED)
        hat(x, y - (1.4f * (1f - t) + 0.02f) * u, u * 1.3f, -9f * t)
    }

    private fun DrawScope.santaShadow() {
        val u = unit * 1.12f
        val x = sx(town.santaX)
        val y = sy(town.santaY)
        val ink = Color(0xFF1C1E54)
        fun limb(x0: Float, y0: Float, x1: Float, y1: Float, width: Float) =
            line(x + x0 * u, y + y0 * u, x + x1 * u, y + y1 * u, width * u, ink)
        fun blob(cx: Float, cy: Float, rx: Float, ry: Float) = oval(x + cx * u, y + cy * u, rx * u, ry * u, ink)

        drawIntoCanvas { it.saveLayer(Rect(x - 1.6f * u, y - 1.7f * u, x + 6.4f * u, y + 1.1f * u), seeThrough) }
        path.rewind()
        path.moveTo(x - 1.25f * u, y - 0.62f * u)
        path.quadraticTo(x - 1.15f * u, y + 0.36f * u, x - 0.70f * u, y + 0.36f * u)
        path.lineTo(x + 0.55f * u, y + 0.36f * u)
        path.quadraticTo(x + 1.10f * u, y + 0.30f * u, x + 1.02f * u, y - 0.42f * u)
        path.quadraticTo(x + 0.70f * u, y - 0.02f * u, x + 0.30f * u, y - 0.10f * u)
        path.lineTo(x - 0.90f * u, y - 0.10f * u)
        fill(ink)
        limb(-1.15f, 0.64f, 1.05f, 0.64f, 0.09f)
        limb(1.05f, 0.64f, 1.38f, 0.34f, 0.09f)
        limb(-0.7f, 0.34f, -0.7f, 0.64f, 0.07f)
        limb(0.5f, 0.34f, 0.5f, 0.64f, 0.07f)
        blob(-0.72f, -0.52f, 0.50f, 0.50f)
        blob(-0.62f, -1.02f, 0.14f, 0.12f)
        blob(0.16f, -0.42f, 0.36f, 0.42f)
        blob(0.24f, -0.92f, 0.22f, 0.22f)
        limb(0.18f, -1.08f, -0.12f, -1.26f, 0.17f)
        blob(-0.18f, -1.24f, 0.08f, 0.08f)
        limb(0.36f, -0.62f, 0.74f, -0.98f - 0.06f * sin(time * 6f), 0.15f)
        limb(0.55f, -0.45f, 5.35f, -0.42f, 0.035f)
        for (i in 0 until 3) {
            val beat = sin(time * 9f + i * 1.3f)
            val dx = 2.15f + i * 1.42f
            val dy = -0.05f - 0.07f * beat
            val kick = 0.16f * beat
            blob(dx, dy, 0.48f, 0.225f)
            limb(dx + 0.34f, dy - 0.10f, dx + 0.60f, dy - 0.50f, 0.19f)
            limb(dx + 0.62f, dy - 0.58f, dx + 0.84f, dy - 0.51f, 0.17f)
            limb(dx - 0.46f, dy - 0.10f, dx - 0.60f, dy - 0.20f, 0.09f)
            limb(dx + 0.60f, dy - 0.62f, dx + 0.44f, dy - 1.08f, 0.055f)
            limb(dx + 0.50f, dy - 0.90f, dx + 0.28f, dy - 0.98f, 0.045f)
            limb(dx + 0.55f, dy - 0.78f, dx + 0.76f, dy - 1.04f, 0.045f)
            limb(dx + 0.36f, dy + 0.06f, dx + 0.64f + kick, dy + 0.38f, 0.085f)
            limb(dx + 0.64f + kick, dy + 0.38f, dx + 0.52f + kick, dy + 0.62f, 0.065f)
            limb(dx + 0.22f, dy + 0.10f, dx + 0.40f + kick, dy + 0.46f, 0.085f)
            limb(dx - 0.34f, dy + 0.06f, dx - 0.62f - kick, dy + 0.36f, 0.09f)
            limb(dx - 0.62f - kick, dy + 0.36f, dx - 0.80f - kick, dy + 0.60f, 0.065f)
            limb(dx - 0.22f, dy + 0.10f, dx - 0.40f - kick, dy + 0.48f, 0.085f)
        }
        drawIntoCanvas { it.restore() }
    }

    private fun DrawScope.specks() {
        for (s in town.specks) {
            val left = 1f - s.age / s.life
            val x = sx(s.x, s.z)
            val y = sy(s.y, s.z)
            when (s.kind) {
                Bit.Steam -> drawCircle(s.color.copy(alpha = 0.45f * left), s.size * (1.6f - left) * unit, Offset(x, y))
                Bit.Sweat -> oval(x, y, s.size * unit, s.size * 1.5f * unit, s.color.copy(alpha = min(1f, left * 2f)))
                Bit.Spark -> shape(star, x, y, s.size * left * unit, s.size * left * unit, 0f, s.color)
            }
        }
    }

    private fun DrawScope.snowfall() {
        val flake = Color.White.copy(alpha = 0.85f * night)
        for (i in 0 until 110) {
            val speed = 0.5f + scatter(i + 3) * 0.8f
            val x = (scatter(i) + sin(time * 0.7f + i) * 0.03f) * size.width
            val fallen = scatter(i + 50) * town.tall + time * speed * 2.6f - camera * 0.6f
            drawCircle(flake, (0.035f + 0.05f * scatter(i + 9)) * unit, Offset(x, fallen.mod(town.tall) * unit))
        }
    }

    private fun DrawScope.heatHaze() {
        drawRect(haze, alpha = town.heat * (0.18f + 0.50f * (1f - town.mass)))
    }

    private fun DrawScope.sky() {
        val noon = sin(town.sunAngle)
        val height = size.height * 0.27f
        val evening = ramp((town.share - 0.80f) / 0.2f) * (1f - night)
        val day = mix(Color(0xFFFFA880), Color(0xFF8FCCFA), ramp(noon * 1.5f - 0.35f))
        val air = mix(mix(day, Color(0xFFFA806B), evening), Color(0xFF121745), night)
        drawRect(
            Brush.verticalGradient(0f to air, 0.55f to air.copy(alpha = 0.86f), 1f to air.copy(alpha = 0f), endY = height),
            size = Size(size.width, height),
        )
        if (night > 0f) {
            for (i in 0 until 26) {
                val twinkle = 0.5f + 0.5f * sin(time * 2f + i)
                drawCircle(Color.White.copy(alpha = night * twinkle), (0.02f + 0.03f * scatter(i + 60)) * unit, Offset(scatter(i + 200) * size.width, scatter(i + 230) * size.height * 0.17f))
            }
            val at = Offset(size.width * 0.80f, size.height * 0.105f)
            glow(moonGlow, at.x, at.y, 3f * unit, 3f * unit, 0.5f * night)
            drawCircle(Color(0xFFF4F6FF).copy(alpha = night), 0.55f * unit, at)
            drawCircle(air.copy(alpha = night), 0.47f * unit, at + Offset(0.2f, -0.1f) * unit)
        }
        if (light > 0f) sun(noon)
    }

    private fun DrawScope.sun(noon: Float) {
        val at = Offset(size.width * (0.5f - 0.40f * cos(town.sunAngle)), size.height * (0.165f - 0.095f * noon))
        val color = mix(Color(0xFFFF6B3D), Color(0xFFFFDB59), noon)
        glow(sunGlow, at.x, at.y, 3.4f * unit, 3.4f * unit, 0.85f * light)
        for (i in 0 until 12) {
            val angle = i * TURN / 12f + time * 0.25f
            val way = Offset(cos(angle), sin(angle)) * unit
            val far = 0.98f + 0.06f * sin(time * 4f + i)
            drawLine(color.copy(alpha = light), at + way * 0.80f, at + way * far, 0.075f * unit, StrokeCap.Round)
        }
        drawCircle(color, 0.62f * unit * light, at)
        drawCircle(mix(color, Color.White, 0.35f), 0.50f * unit * light, at)
    }

    private fun DrawScope.snowLeft() {
        if (town.bulk > 0.995f || night > 0.5f) return
        val rx = 0.80f * unit
        val ry = 0.50f * unit
        val corner = Offset(sx(town.x) - rx, sy(town.y) + 0.02f * unit - ry)
        val color = when {
            town.bulk > 0.5f -> Color(0xFF6FD3FF)
            town.bulk > 0.25f -> Color(0xFFFFC24A)
            else -> Color(0xFFFF5A4A)
        }
        drawArc(Color(0x2E141E46), 22f, 136f, false, corner, Size(rx * 2f, ry * 2f), style = band)
        drawArc(color, 158f - 136f * town.bulk, 136f * town.bulk, false, corner, Size(rx * 2f, ry * 2f), style = band)
    }

    private fun DrawScope.joystick(stick: Stick) {
        drawCircle(Color.White.copy(alpha = 0.22f), stick.reach, stick.from, style = rim)
        drawCircle(Color.White.copy(alpha = 0.38f), stick.reach * 0.40f, stick.at)
    }
}

@Composable
fun DontMelt() {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(Color(0xFF8C9AD8))) {
        val unit = min(constraints.maxWidth / WIDE, constraints.maxHeight / LEAST_TALL).coerceAtLeast(1f)
        val tall = constraints.maxHeight / unit
        val across = constraints.maxWidth / unit
        val reach = with(LocalDensity.current) { 52.dp.toPx() }
        val haptics = LocalHapticFeedback.current

        var round by remember { mutableIntStateOf(0) }
        val town = remember(round, tall, across) { Town(tall, across, Random.nextInt(), started = round > 0) }
        val painter = remember(town, unit) { Painter(town, unit) }
        val stick = remember(town, reach) { Stick(reach) }
        var seconds by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(town, stick) {
            var last = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                val gifts = town.gifts
                val wasWalking = town.phase == Phase.Walking
                town.step(dt, stick.pull)
                if (town.gifts > gifts) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (wasWalking && town.phase == Phase.Melted) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                seconds += dt
            }
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(town, stick) {
                    awaitEachGesture {
                        val finger = awaitFirstDown()
                        if (town.phase == Phase.Melted) {
                            if (town.melted > 0.9f) round++
                            return@awaitEachGesture
                        }
                        town.start()
                        stick.press(finger.position)
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == finger.id } ?: break
                                if (!change.pressed) break
                                stick.drag(change.position)
                                change.consume()
                            }
                        } finally {
                            stick.release()
                        }
                    }
                },
        ) {
            with(painter) { paint(seconds, stick) }
        }

        Score(town, Modifier.padding(top = maxHeight * 0.185f, start = 20.dp, end = 20.dp))
        key(town) { Messages(town) }
    }
}

@Composable
private fun Score(town: Town, modifier: Modifier) {
    if (town.phase == Phase.Ready) return
    val noon = town.minutes in 690..810
    Row(modifier.fillMaxWidth()) {
        Words("🎁 ${town.gifts}", 22.sp, FontWeight.Bold, Modifier.weight(1f), align = TextAlign.Start)
        Words(clockText(town.minutes), 22.sp, FontWeight.Bold, Modifier.weight(1.3f), if (noon) Color(0xFFFF6A3D) else Color.White)
        Words("${town.metres} m", 22.sp, FontWeight.Bold, Modifier.weight(1f), align = TextAlign.End)
    }
}

@Composable
private fun Messages(town: Town) {
    Message(town.phase == Phase.Ready, shade = 0.55f) {
        Words("DON'T MELT", 46.sp, FontWeight.Black)
        Spacer(Modifier.height(10.dp))
        Words("It is 24 December and the sun is out.\nHide in the shadows, grab gifts\nfor new snow and reach Christmas.", 17.sp)
        Spacer(Modifier.height(26.dp))
        Words("Drag to walk", 20.sp, FontWeight.Bold)
    }
    Message(town.banner == Banner.Night, shade = 0.25f) {
        Words(if (town.day == 1) "Merry\nChristmas!" else "Night ${town.day}", 46.sp, FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Words("You made it. The cold night heals you.", 17.sp)
    }
    Message(town.banner == Banner.Morning, shade = 0.40f) {
        Words("Day ${town.day}", 46.sp, FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Words("The sun is stronger today.", 17.sp)
    }
    Message(town.phase == Phase.Melted, shade = 0.60f, wait = 700) {
        Words("You melted", 46.sp, FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Words("Day ${town.day}, ${clockText(town.minutes)}", 19.sp)
        Spacer(Modifier.height(26.dp))
        Words("Tap for a new snowman", 20.sp, FontWeight.Bold)
    }
}

private fun clockText(minutes: Int): String {
    if (minutes >= 18 * 60) return "Night"
    val hour = minutes / 60
    val twelve = if (hour > 12) hour - 12 else hour
    return "$twelve:${(minutes % 60).toString().padStart(2, '0')} ${if (hour < 12) "AM" else "PM"}"
}

@Composable
private fun Message(
    visible: Boolean, shade: Float, wait: Int = 0, content: @Composable () -> Unit,
) {
    val dark = Color(0xFF141A45).copy(alpha = shade)
    val clear = dark.copy(alpha = 0f)
    AnimatedVisibility(visible, enter = fadeIn(tween(350, wait)), exit = fadeOut(tween(300))) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.16f to clear, 0.34f to dark, 0.52f to dark, 0.72f to clear))
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
            Spacer(Modifier.height(150.dp))
        }
    }
}

@Composable
private fun Words(
    text: String, size: TextUnit, weight: FontWeight = FontWeight.Medium, modifier: Modifier = Modifier,
    color: Color = Color.White, align: TextAlign = TextAlign.Center,
) {
    Text(
        text, modifier, color = color, fontSize = size, fontWeight = weight, textAlign = align,
        style = TextStyle(shadow = Shadow(Color(0x99141A45), Offset(0f, 3f), 14f)), lineHeight = size * 1.3f,
    )
}
