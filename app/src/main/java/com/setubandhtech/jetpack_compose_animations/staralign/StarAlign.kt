package com.setubandhtech.jetpack_compose_animations.staralign

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val STARS = 300
private const val BALL = 1.3f
private const val DOT = 0.047f
private const val HALF_TURN = 3.1415927f
private const val FORM_TIME = 1.5f

private val Gold = Color(0xFFFFD166)
private val Frost = Color(0xFFBFD4FF)
private val Night = listOf(Color(0xFF050716), Color(0xFF111440), Color(0xFF2B1B55))
private val Festive = listOf(Color(0xFFFF5D5D), Gold, Color(0xFF5CE08A), Color(0xFF5CC8FF), Color(0xFFFF8AD8))

private val Paints = mapOf(
    'G' to Color(0xFF2FD070),
    'R' to Color(0xFFFF4545),
    'Y' to Gold,
    'W' to Color(0xFFF7FAFF),
    'C' to Color(0xFF5CC8FF),
    'P' to Color(0xFFFF8FA3),
    'S' to Color(0xFFFFC9A3),
    'O' to Color(0xFFFF9838),
    'B' to Color(0xFFB9824F),
    'F' to Color(0xFFD08B52),
    'K' to Color(0xFF4B5BB5),
)

private class Picture(val title: String, vararg val rows: String)

private val Pictures = listOf(
    Picture(
        "Merry Christmas!",
        "........Y........",
        ".......YYY.......",
        "........Y........",
        ".......GGG.......",
        "......GGRGG......",
        ".....GGGGGGG.....",
        "......YGGGG......",
        ".....GGGGGCG.....",
        "....GGRGGGGGG....",
        "...GGGGGGYGGGG...",
        ".....GGCGGGG.....",
        "....GGGGGGRGG....",
        "...GYGGGGGGGGG...",
        "..GGGGGRGGGCGGG..",
        ".GGGGGGGGGGGGGGG.",
        ".......BBB.......",
        ".......BBB.......",
    ),
    Picture(
        "Ho Ho Ho!",
        "......RRRR.....",
        "....RRRRRRR....",
        "...RRRRRRRRR...",
        "..RRRRRRRRRRR..",
        "..RRRRRRRR.RR..",
        ".WWWWWWWWWWWWW.",
        ".WWWWWWWWWWWWW.",
        "..SSSSSSSSS.WW.",
        "..SSKSSSKSS....",
        "..SPSSRSSPS....",
        ".WWWWWWWWWWW...",
        ".WWWWRRRWWWW...",
        ".WWWWWWWWWWW...",
        "..WWWWWWWWW....",
        "...WWWWWWW.....",
        ".....WWW.......",
    ),
    Picture(
        "Hello Rudolph!",
        ".B...B.....B...B.",
        ".B.B.B.....B.B.B.",
        ".BBB.B.....B.BBB.",
        "...BBB.....BBB...",
        ".....BB...BB.....",
        "......FFFFF......",
        ".FFF.FFFFFFF.FFF.",
        "..FFFFFFFFFFFFF..",
        ".....FKFFFKF.....",
        ".....FFFFFFF.....",
        ".....FFFFFFF.....",
        "......FRRRF......",
        ".....SSRRRSS.....",
        ".....SSRRRSS.....",
        "......SSSSS......",
    ),
    Picture(
        "Let It Snow!",
        ".....KKKKK.....",
        ".....KKKKK.....",
        ".....RRRRR.....",
        "...KKKKKKKKK...",
        ".....WWWWW.....",
        "....WKWWWKW....",
        "....WWWOOOO....",
        "....WWWWWWW....",
        "....RRRRRRR....",
        "....WWWWWRR....",
        "...WWWWKWRRW...",
        "..WWWWWWWWWWW..",
        "..WWWWWKWWWWW..",
        "..WWWWWWWWWWW..",
        "...WWWWKWWWW...",
        "....WWWWWWW....",
    ),
    Picture(
        "A Gift For You!",
        "...YYY...YYY...",
        "..Y...Y.Y...Y..",
        "..Y....Y....Y..",
        "...YYYYYYYYY...",
        ".RRRRRYYYRRRRR.",
        ".RRRRRYYYRRRRR.",
        "...............",
        "..RRRRYYYRRRR..",
        "..RRRRYYYRRRR..",
        "..YYYYYYYYYYY..",
        "..YYYYYYYYYYY..",
        "..RRRRYYYRRRR..",
        "..RRRRYYYRRRR..",
        "..RRRRYYYRRRR..",
    ),
)

private enum class Phase { Forming, Searching, Found }

private class Spot(val x: Float, val y: Float, val z: Float, val color: Color)

private fun mix(start: Float, end: Float, amount: Float) = start + (end - start) * amount

private fun scatter(index: Int, salt: Float): Float {
    val value = sin(index * 12.9898f + salt * 78.233f) * 437.585f
    return value - floor(value)
}

private fun spotsOf(picture: Picture, random: Random): List<Spot> {
    val rows = picture.rows
    val cell = 2f / max(rows.size, rows[0].length)
    val pixels = ArrayList<Spot>()
    for (row in rows.indices) for (column in rows[row].indices) {
        val color = Paints[rows[row][column]] ?: continue
        pixels += Spot((column - (rows[row].length - 1) / 2f) * cell, (row - (rows.size - 1) / 2f) * cell, 0f, color)
    }
    pixels.shuffle(random)
    return List(STARS) { index ->
        val pixel = pixels[index % pixels.size]
        val reach = sqrt(max(BALL * BALL - pixel.x * pixel.x - pixel.y * pixel.y, 0.1f))
        Spot(pixel.x, pixel.y, (random.nextFloat() * 2f - 1f) * reach, pixel.color)
    }
}

private class StarGame(seed: Int) {
    private val random = Random(seed)
    private var held = false
    private var movedX = 0f
    private var movedY = 0f
    private var spinX = 0f
    private var spinY = 0f
    private var startYaw = 0f
    private var startPitch = 0f
    private var goalYaw = 0f
    private var goalPitch = 0f
    private var clock = 0f

    var phase by mutableStateOf(Phase.Forming)
    var level by mutableIntStateOf(0)
    var touched by mutableStateOf(false)
    var tenths by mutableIntStateOf(0)
    var earned by mutableIntStateOf(0)
    var warmStep by mutableIntStateOf(0)

    var before = List(STARS) { Spot(0f, 0f, 0f, Frost) }
    var after = spotsOf(Pictures[0], random)
    var time = 0f
    var phaseTime = 0f
    var morph = 0f
    var yaw = 0f
    var pitch = 0f
    var warmth = 0f
    var closeness = 0f

    val picture get() = Pictures[level % Pictures.size]
    val rating get() = if (tenths < 60) 3 else if (tenths < 150) 2 else 1

    init {
        aimAway()
    }

    fun touch() {
        if (phase == Phase.Found && phaseTime > 1.2f) next()
        held = true
    }

    fun turn(x: Float, y: Float) {
        if (!held) return
        movedX += x
        movedY += y
    }

    fun release() {
        held = false
    }

    fun step(dt: Float) {
        time += dt
        phaseTime += dt
        when (phase) {
            Phase.Forming -> form()
            Phase.Searching -> search(dt)
            Phase.Found -> settle(dt)
        }
        val goal = when (phase) {
            Phase.Forming -> 0f
            Phase.Searching -> closeness * closeness * 0.8f
            Phase.Found -> 1f
        }
        warmth += (goal - warmth) * min(dt * 7f, 1f)
        movedX = 0f
        movedY = 0f
    }

    private fun form() {
        val progress = min(phaseTime / FORM_TIME, 1f)
        morph = progress * progress * (3f - 2f * progress)
        yaw = mix(startYaw, goalYaw, morph)
        pitch = mix(startPitch, goalPitch, morph)
        if (progress == 1f) enter(Phase.Searching)
    }

    private fun search(dt: Float) {
        if (held) {
            touched = true
            yaw += movedX
            pitch -= movedY
            spinX = mix(spinX, movedX / max(dt, 0.004f), 0.35f)
            spinY = mix(spinY, -movedY / max(dt, 0.004f), 0.35f)
        } else {
            val slowing = min(dt * 2.5f, 1f)
            spinX += (min(0.15f + level * 0.05f, 0.5f) - spinX) * slowing
            spinY -= spinY * slowing
            yaw += spinX * dt
            pitch += spinY * dt
        }
        pitch = pitch.coerceIn(-1.35f, 1.35f)
        if (touched) clock += dt
        tenths = (clock * 10f).toInt()
        val angle = acos(min(abs(cos(yaw) * cos(pitch)), 1f))
        closeness = (1f - angle / 1.1f).coerceIn(0f, 1f)
        warmStep = (closeness * 6f).toInt()
        if (angle < max(0.12f - level * 0.008f, 0.07f)) win()
    }

    private fun win() {
        earned += rating
        closeness = 1f
        enter(Phase.Found)
    }

    private fun settle(dt: Float) {
        val front = round(yaw / HALF_TURN) * HALF_TURN
        val pull = min(dt * 9f, 1f)
        yaw += (front + sin(time * 1.6f) * 0.025f - yaw) * pull
        pitch += (cos(time * 1.3f) * 0.02f - pitch) * pull
    }

    private fun next() {
        level++
        clock = 0f
        tenths = 0
        closeness = 0f
        warmStep = 0
        spinX = 0f
        spinY = 0f
        before = after
        after = spotsOf(picture, random)
        aimAway()
        enter(Phase.Forming)
    }

    private fun aimAway() {
        startYaw = yaw
        startPitch = pitch
        goalYaw = yaw + 2f + random.nextFloat() * 3f
        goalPitch = (0.65f + random.nextFloat() * 0.5f) * if (random.nextBoolean()) 1f else -1f
        morph = 0f
    }

    private fun enter(next: Phase) {
        phase = next
        phaseTime = 0f
    }
}

private fun DrawScope.drawGame(game: StarGame) {
    val unit = min(size.width / 3f, size.height / 5f)
    val half = Offset(size.width, size.height) / (unit * 2f)
    drawRect(Brush.verticalGradient(Night))
    withTransform({
        translate(size.width / 2f, size.height / 2f)
        scale(unit, unit, Offset.Zero)
    }) {
        drawFarStars(game, half)
        drawAura(game)
        drawRing(game)
        drawStars(game)
        if (game.phase == Phase.Found) drawParty(game, half)
    }
}

private fun DrawScope.drawFarStars(game: StarGame, half: Offset) {
    repeat(110) { index ->
        val depth = 0.05f + scatter(index, 1f) * 0.12f
        val x = (scatter(index, 2f) * half.x * 2f + game.yaw * depth).mod(half.x * 2f) - half.x
        val y = (scatter(index, 3f) * half.y * 2f - game.pitch * depth).mod(half.y * 2f) - half.y
        val twinkle = 0.35f + 0.25f * sin(game.time * (1f + depth * 12f) + index)
        drawCircle(Color.White, 0.003f + depth * 0.05f, Offset(x, y), twinkle)
    }
}

private fun DrawScope.drawAura(game: StarGame) {
    val color = lerp(Color(0xFF5B6CFF), Gold, game.warmth)
    val strength = 0.16f + game.warmth * 0.2f
    val glow = Brush.radialGradient(
        listOf(color.copy(alpha = strength), color.copy(alpha = 0f)), center = Offset.Zero, radius = 1.9f,
    )
    drawCircle(glow, 1.9f, Offset.Zero)
}

private fun DrawScope.drawRing(game: StarGame) {
    val corner = Offset(-1.42f, -1.42f)
    val bounds = Size(2.84f, 2.84f)
    if (game.phase == Phase.Found) {
        val fade = (1f - game.phaseTime / 0.9f).coerceIn(0f, 1f)
        drawCircle(Gold, 1.42f + (1f - fade) * 1.4f, Offset.Zero, fade, Stroke(0.02f + fade * 0.05f))
        return
    }
    drawCircle(Color.White, 1.42f, Offset.Zero, 0.1f, Stroke(0.012f))
    val color = lerp(Color(0xFF5CC8FF), Gold, game.closeness)
    drawArc(color, -90f, game.closeness * 360f, false, corner, bounds, style = Stroke(0.03f, cap = StrokeCap.Round))
}

private fun DrawScope.drawStars(game: StarGame) {
    val cosYaw = cos(game.yaw)
    val sinYaw = sin(game.yaw)
    val cosPitch = cos(game.pitch)
    val sinPitch = sin(game.pitch)
    val spread = 1f + sin(game.morph * HALF_TURN) * 0.6f
    repeat(STARS) { index ->
        val old = game.before[index]
        val new = game.after[index]
        val x = mix(old.x, new.x, game.morph) * spread
        val y = mix(old.y, new.y, game.morph) * spread
        val z = mix(old.z, new.z, game.morph) * spread
        val toward = z * cosYaw - x * sinYaw
        val place = Offset(x * cosYaw + z * sinYaw, y * cosPitch - toward * sinPitch)
        val near = (y * sinPitch + toward * cosPitch) / BALL
        val paint = if (game.morph < 0.5f) old.color else new.color
        drawStar(game, index, place, near, paint)
    }
}

private fun DrawScope.drawStar(game: StarGame, index: Int, place: Offset, near: Float, paint: Color) {
    val twinkle = 1f + 0.12f * sin(game.time * (2f + scatter(index, 4f) * 3f) + index)
    val wave = if (game.phase == Phase.Found) (hypot(place.x, place.y) - game.phaseTime * 2.4f) * 5f else 9f
    val flash = exp(-wave * wave)
    val radius = DOT * twinkle * (mix(0.7f + near * 0.35f, 1f, game.warmth) + flash * 0.8f)
    val shine = mix(0.65f + near * 0.35f, 1f, game.warmth).coerceIn(0.15f, 1f)
    val color = lerp(lerp(Frost, paint, game.warmth), Color.White, flash)
    drawCircle(color, radius * 2.4f, place, shine * 0.16f)
    drawCircle(color, radius, place, shine)
    drawCircle(Color.White, radius * 0.4f, place, shine * 0.55f)
}

private fun DrawScope.drawParty(game: StarGame, half: Offset) {
    val fade = 1f - game.phaseTime / 2f
    if (fade > 0f) repeat(120) { index ->
        val angle = scatter(index, 5f) * HALF_TURN * 2f
        val reach = (0.6f + scatter(index, 6f) * 2.2f) * (1f - exp(-game.phaseTime * 2.5f))
        val place = Offset(cos(angle) * reach, sin(angle) * reach + game.phaseTime * game.phaseTime * 0.35f)
        drawCircle(Festive[index % Festive.size], 0.012f + scatter(index, 7f) * 0.022f, place, fade)
    }
    val snow = min(game.phaseTime / 1.5f, 1f)
    repeat(70) { index ->
        val depth = 0.35f + scatter(index, 8f) * 0.65f
        val sway = sin(game.time + index) * 0.06f
        val x = (scatter(index, 9f) * 2f - 1f) * half.x + sway
        val y = (scatter(index, 10f) * half.y * 2f + game.time * depth * 0.45f).mod(half.y * 2f) - half.y
        drawCircle(Color.White, depth * 0.018f, Offset(x, y), snow * depth * 0.8f)
    }
}

@Composable
fun StarAlign() {
    val game = remember { StarGame(Random.nextInt()) }
    val haptics = LocalHapticFeedback.current
    var frame by remember { mutableLongStateOf(0L) }
    var best by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(game) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            game.step(((now - last) / 1_000_000_000f).coerceAtMost(0.04f))
            last = now
            frame = now
        }
    }
    LaunchedEffect(game.warmStep) {
        if (game.warmStep > 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    LaunchedEffect(game.phase) {
        if (game.phase == Phase.Found) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            best = if (best == 0) game.tenths else min(best, game.tenths)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(game) {
                    awaitEachGesture {
                        val finger = awaitFirstDown()
                        game.touch()
                        drag(finger.id) { change ->
                            val move = change.positionChange() * (2.6f / size.width)
                            game.turn(move.x, move.y)
                            change.consume()
                        }
                        game.release()
                    }
                },
        ) {
            if (frame >= 0L) drawGame(game)
        }
        AnimatedVisibility(!game.touched, enter = fadeIn(), exit = fadeOut(tween(500))) { StartScreen() }
        if (game.touched) ScoreBoard(game, best)
        AnimatedVisibility(
            visible = game.phase == Phase.Found,
            enter = fadeIn(tween(400, 500)) + scaleIn(tween(400, 500), 0.7f),
            exit = ExitTransition.None,
        ) { FoundScreen(game) }
    }
}

@Composable
private fun StartScreen() {
    Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Label("STAR ALIGN", 46.sp, Gold, Modifier.align(Alignment.TopCenter).padding(top = 48.dp))
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 56.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("A picture is hiding here", 24.sp)
            Label("Drag to turn the stars", 18.sp, Frost, Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun ScoreBoard(game: StarGame, best: Int) {
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Label("★ ${game.earned}", 22.sp, Gold, Modifier.align(Alignment.TopStart))
        Label(seconds(game.tenths), 40.sp, modifier = Modifier.align(Alignment.TopCenter))
        if (best > 0) Label("Best ${seconds(best)}", 18.sp, Frost, Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun FoundScreen(game: StarGame) {
    Box(Modifier.fillMaxSize().navigationBarsPadding()) {
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("★".repeat(game.rating) + "☆".repeat(3 - game.rating), 40.sp, Gold)
            Label(game.picture.title, 34.sp)
            Label("Tap for the next picture", 18.sp, Frost, Modifier.padding(top = 10.dp))
        }
    }
}

private fun seconds(tenths: Int) = "${tenths / 10}.${tenths % 10}s"

@Composable
private fun Label(text: String, size: TextUnit, color: Color = Color.White, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        lineHeight = size * 1.15f,
        style = TextStyle(shadow = Shadow(Color(0xAA050716), Offset(0f, 4f), 16f)),
    )
}
