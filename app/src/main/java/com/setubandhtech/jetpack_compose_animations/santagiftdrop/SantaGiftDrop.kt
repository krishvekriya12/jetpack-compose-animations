package com.setubandhtech.jetpack_compose_animations.santagiftdrop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val ACROSS = 10f
private const val MIN_TALL = 18f
private const val DROP_X = 3.1f
private const val REACH = 0.75f
private const val PERFECT = 0.28f
private const val LIVES = 3
private const val START_SPEED = 3.3f
private const val TOP_SPEED = 6.2f

private val Gold = Color(0xFFFFD166)
private val Snow = Color(0xFFF4F7FF)
private val SantaRed = Color(0xFFE5383B)
private val DeepRed = Color(0xFFA4161A)
private val Fur = Color(0xFFA56B3F)
private val DarkFur = Color(0xFF6F4325)
private val WindowOff = Color(0xFF232B57)
private val WindowOn = Color(0xFFFFC857)
private val Festive = listOf(Color(0xFFFF5D5D), Gold, Color(0xFF5CE08A), Color(0xFF5CC8FF), Color(0xFFFF8AD8))
private val Snowy = listOf(Color.White, Snow, Color(0xFFC9D6FF))
private val Walls = listOf(Color(0xFF5B4B8A), Color(0xFF3F5F8F), Color(0xFF7A4866), Color(0xFF3D6B73))

private enum class Phase { Ready, Flying, Over }

private class House(var x: Float, val width: Float, height: Float, side: Float, val ground: Float, val wall: Color) {
    private val chimneyShift = width * 0.24f * side
    val wallTop = ground - height
    val peak = wallTop - width * 0.45f
    val chimneyTop = peak - 0.45f
    var lit = false
    var missed = false
    var perfect = false
    var glow = 0f
    val chimney get() = x + chimneyShift
    val waiting get() = !lit && !missed

    fun surfaceAt(place: Float): Float {
        val away = abs(place - x) / (width * 0.58f)
        return if (away > 1f) ground else peak + (wallTop - peak) * away
    }
}

private class Gift(val x: Float, var y: Float, val paper: Color, val ribbon: Color) {
    var speed = 0f
    var turn = 0f
    var gone = false
}

private class Spark(var x: Float, var y: Float, var speedX: Float, var speedY: Float, val radius: Float, val color: Color) {
    var life = 1f
}

private class SantaGame(val across: Float, val tall: Float, seed: Int, started: Boolean) {
    private val random = Random(seed)
    private val gravity = tall * 1.4f
    private var speed = START_SPEED
    private var delivered = 0
    private var wait = 0f
    private var trail = 0f
    private var hop = 0f
    private var endedAt = 0f

    var phase by mutableStateOf(if (started) Phase.Flying else Phase.Ready)
    var score by mutableIntStateOf(0)
    var lives by mutableIntStateOf(LIVES)
    var combo by mutableIntStateOf(0)

    val ground = tall - 2.4f
    val houses = ArrayList<House>()
    val gifts = ArrayList<Gift>()
    val sparks = ArrayList<Spark>()
    var time = 0f
    var distance = 0f
    var shake = 0f

    val sleighY get() = tall * 0.36f + sin(time * 2.2f) * 0.18f - hop * 0.3f
    val canRestart get() = phase == Phase.Over && time - endedAt > 0.8f

    init {
        buildStreet()
    }

    fun tap() {
        when (phase) {
            Phase.Ready -> start()
            Phase.Flying -> drop()
            Phase.Over -> return
        }
    }

    fun step(dt: Float) {
        time += dt
        wait -= dt
        hop = max(hop - dt * 4f, 0f)
        shake = max(shake - dt * 2.5f, 0f)
        val goal = if (phase == Phase.Flying) min(START_SPEED + delivered * 0.07f, TOP_SPEED) else START_SPEED
        speed += (goal - speed) * min(dt * 2f, 1f)
        distance += speed * dt
        moveHouses(dt)
        moveGifts(dt)
        moveSparks(dt)
        if (phase != Phase.Flying) autopilot()
    }

    private fun start() {
        phase = Phase.Flying
        for (house in houses) if (house.chimney < DROP_X + speed * 1.1f) house.missed = true
    }

    private fun drop() {
        if (wait > 0f) return
        wait = 0.28f
        hop = 1f
        val paper = random.nextInt(Festive.size)
        gifts += Gift(DROP_X, sleighY + 0.4f, Festive[paper], Festive[(paper + 1) % Festive.size])
    }

    private fun autopilot() {
        val next = houses.firstOrNull { it.waiting } ?: return
        val fallTime = sqrt(2f * (next.chimneyTop - sleighY) / gravity)
        if (gifts.isEmpty() && next.chimney - speed * fallTime < DROP_X) drop()
    }

    private fun buildStreet() {
        while (houses.isEmpty() || houses.last().x < across + 4f) {
            val x = if (houses.isEmpty()) across * 0.95f else houses.last().x + 5.3f + random.nextFloat() * 2.2f
            val side = if (random.nextBoolean()) 1f else -1f
            houses += House(x, 3.1f + random.nextFloat() * 0.7f, 1.8f + random.nextFloat() * 1.5f, side, ground, Walls[random.nextInt(Walls.size)])
        }
    }

    private fun moveHouses(dt: Float) {
        for (house in houses) {
            house.x -= speed * dt
            if (house.lit) house.glow = min(house.glow + dt * 3.5f, 1f)
            if (house.waiting && house.chimney < DROP_X - REACH) {
                house.missed = true
                loseLife()
            }
        }
        houses.removeAll { it.x < -it.width }
        buildStreet()
    }

    private fun moveGifts(dt: Float) {
        for (gift in gifts) {
            val before = gift.y
            gift.speed += gravity * dt
            gift.y += gift.speed * dt
            gift.turn += dt * 200f
            val home = houses.firstOrNull { !it.lit && abs(it.chimney - gift.x) < REACH && it.chimneyTop in before..gift.y }
            if (home != null) deliver(gift, home) else if (gift.y > houses.minOf { it.surfaceAt(gift.x) }) waste(gift)
        }
        gifts.removeAll { it.gone }
    }

    private fun deliver(gift: Gift, house: House) {
        gift.gone = true
        house.lit = true
        house.perfect = abs(house.chimney - gift.x) < PERFECT
        burst(house.chimney, house.chimneyTop, if (house.perfect) 44 else 22, 7f, Festive)
        if (phase != Phase.Flying) return
        delivered++
        combo = if (house.perfect) combo + 1 else 0
        score += 1 + min(combo, 5)
    }

    private fun waste(gift: Gift) {
        gift.gone = true
        burst(gift.x, gift.y, 24, 4.5f, Snowy)
        houses.filter { it.waiting }.minByOrNull { abs(it.chimney - gift.x) }?.missed = true
        loseLife()
    }

    private fun loseLife() {
        if (phase != Phase.Flying) return
        combo = 0
        shake = 1f
        lives--
        if (lives == 0) {
            phase = Phase.Over
            endedAt = time
        }
    }

    private fun burst(x: Float, y: Float, count: Int, power: Float, colors: List<Color>) {
        repeat(count) {
            val angle = random.nextFloat() * 6.28f
            val force = power * (0.3f + random.nextFloat() * 0.7f)
            val color = colors[random.nextInt(colors.size)]
            sparks += Spark(x, y, cos(angle) * force, sin(angle) * force - power * 0.5f, 0.05f + random.nextFloat() * 0.09f, color)
        }
    }

    private fun moveSparks(dt: Float) {
        trail += dt * 45f
        while (trail > 1f) {
            trail -= 1f
            val y = sleighY + 0.7f + random.nextFloat() * 0.3f
            sparks += Spark(DROP_X - 0.9f, y, -2f - random.nextFloat() * 3f, random.nextFloat() - 0.8f, 0.03f + random.nextFloat() * 0.06f, Gold)
        }
        for (spark in sparks) {
            spark.speedY += 7f * dt
            spark.x += spark.speedX * dt
            spark.y += spark.speedY * dt
            spark.life -= dt * 1.3f
        }
        sparks.removeAll { it.life <= 0f }
    }
}

private fun scatter(index: Int, salt: Float): Float {
    val value = sin(index * 12.9898f + salt * 78.233f) * 437.585f
    return value - floor(value)
}

private fun DrawScope.drawGame(game: SantaGame) {
    drawSky(game)
    drawMoon(game.across * 0.74f, game.tall * 0.27f)
    drawHills(game, 0.12f, 4.6f, Color(0xFF3B3F86))
    drawHills(game, 0.3f, 3.1f, Color(0xFF2B2E6B))
    translate(sin(game.time * 70f) * game.shake * 0.12f, 0f) {
        for (gift in game.gifts) drawGift(gift)
        for (house in game.houses) drawHouse(house, game.time)
        drawGround(game)
        if (game.phase == Phase.Flying) drawTarget(game)
        for (spark in game.sparks) drawCircle(spark.color, spark.radius, Offset(spark.x, spark.y), spark.life)
        translate(DROP_X, game.sleighY) { drawSleigh(game.time) }
    }
    drawSnowfall(game)
}

private fun DrawScope.drawSky(game: SantaGame) {
    val sky = Brush.verticalGradient(
        0f to Color(0xFF0B1038), 0.45f to Color(0xFF2A2468), 0.75f to Color(0xFF7A4A93), 1f to Color(0xFFE58FA6),
        startY = 0f, endY = game.ground,
    )
    drawRect(sky, Offset(-1f, 0f), Size(game.across + 2f, game.tall))
    repeat(70) { index ->
        val place = Offset(scatter(index, 1f) * game.across, scatter(index, 2f) * game.tall * 0.6f)
        val twinkle = 0.55f + 0.45f * sin(game.time * (1f + scatter(index, 3f) * 2f) + index)
        drawCircle(Color.White, 0.02f + scatter(index, 4f) * 0.035f, place, twinkle)
    }
}

private fun DrawScope.drawMoon(x: Float, y: Float) {
    val middle = Offset(x, y)
    val halo = Brush.radialGradient(listOf(Color(0x88FFF1C9), Color(0x33FFE3B0), Color(0x00FFE3B0)), center = middle, radius = 4.2f)
    drawCircle(halo, 4.2f, middle)
    drawCircle(Color(0xFFFFF3D1), 1.55f, middle)
    drawCircle(Color(0x33D9B98A), 0.36f, middle + Offset(-0.55f, -0.4f))
    drawCircle(Color(0x33D9B98A), 0.24f, middle + Offset(0.5f, 0.25f))
    drawCircle(Color(0x33D9B98A), 0.17f, middle + Offset(-0.15f, 0.75f))
}

private fun DrawScope.drawHills(game: SantaGame, pace: Float, height: Float, color: Color) {
    val shift = game.distance * pace
    fun ridge(x: Float) = game.ground - height + sin((x + shift) * 0.55f + height) * 0.7f + sin((x + shift) * 1.1f) * 0.25f
    val hill = Path().apply {
        moveTo(-1f, game.tall)
        for (index in 0..24) {
            val x = -1f + index * (game.across + 2f) / 24f
            lineTo(x, ridge(x))
        }
        lineTo(game.across + 1f, game.tall)
        close()
    }
    drawPath(hill, color)
    val first = floor(shift / 0.9f).toInt() - 1
    for (index in first..first + (game.across / 0.9f).toInt() + 3) {
        val x = index * 0.9f - shift + scatter(index, height) * 0.5f
        drawPine(x, ridge(x) + 0.15f, 0.8f + scatter(index, height + 1f) * 0.9f, color)
    }
}

private fun DrawScope.drawPine(x: Float, y: Float, height: Float, color: Color) {
    repeat(3) { layer ->
        val top = y - height + layer * height * 0.24f
        val half = height * (0.18f + layer * 0.08f)
        val branch = Path().apply {
            moveTo(x, top)
            lineTo(x + half, top + height * 0.5f)
            lineTo(x - half, top + height * 0.5f)
            close()
        }
        drawPath(branch, color)
    }
}

private fun DrawScope.drawGround(game: SantaGame) {
    val snow = Brush.verticalGradient(listOf(Snow, Color(0xFFA9B4E8)), startY = game.ground, endY = game.tall)
    drawRect(snow, Offset(-1f, game.ground), Size(game.across + 2f, game.tall - game.ground + 1f))
    for (house in game.houses) {
        if (house.lit) {
            val light = Brush.verticalGradient(
                listOf(WindowOn.copy(alpha = 0.75f * house.glow), WindowOn.copy(alpha = 0f)),
                startY = game.ground, endY = game.ground + 1.8f,
            )
            val beam = Path().apply {
                moveTo(house.x - 0.35f, game.ground)
                lineTo(house.x + 0.35f, game.ground)
                lineTo(house.x + 1.3f, game.ground + 1.8f)
                lineTo(house.x - 1.3f, game.ground + 1.8f)
                close()
            }
            drawPath(beam, light)
        }
    }
}

private fun DrawScope.drawHouse(house: House, time: Float) {
    val left = house.x - house.width / 2f
    val glass = lerp(WindowOff, WindowOn, house.glow)
    if (house.lit) {
        val middle = Offset(house.x, house.wallTop)
        val warmth = Brush.radialGradient(
            listOf(WindowOn.copy(alpha = 0.5f * house.glow), WindowOn.copy(alpha = 0f)), center = middle, radius = 4f,
        )
        drawCircle(warmth, 4f, middle)
    }
    drawChimney(house)
    drawRect(lerp(house.wall, Color(0xFFD98C5F), house.glow * 0.35f), Offset(left, house.wallTop - 0.1f), Size(house.width, house.ground - house.wallTop + 0.1f))
    drawRoof(house)
    drawWindow(house.x - house.width * 0.29f, house.wallTop + 0.45f, glass)
    drawWindow(house.x + house.width * 0.29f, house.wallTop + 0.45f, glass)
    drawCircle(glass, 0.24f, Offset(house.x, house.wallTop - house.width * 0.15f))
    drawRoundRect(if (house.lit) SantaRed else DeepRed, Offset(house.x - 0.35f, house.ground - 1.15f), Size(0.7f, 1.25f), CornerRadius(0.3f))
    drawCircle(Color(0xFF3FA66A), 0.17f, Offset(house.x, house.ground - 0.78f), style = Stroke(0.09f))
    drawFairyLights(house, time)
    if (house.perfect && house.glow < 1f) {
        val ring = Stroke(0.16f * (1f - house.glow) + 0.02f)
        drawCircle(Gold, 0.4f + house.glow * 2.8f, Offset(house.chimney, house.chimneyTop), 1f - house.glow, ring)
    }
}

private fun DrawScope.drawChimney(house: House) {
    val left = house.chimney - 0.5f
    drawRect(Color(0xFF9C4A4A), Offset(left, house.chimneyTop), Size(1f, house.wallTop - house.chimneyTop))
    repeat(3) { row ->
        val y = house.chimneyTop + 0.42f + row * 0.3f
        drawLine(Color(0x55401A24), Offset(left, y), Offset(left + 1f, y), 0.04f)
    }
    drawRoundRect(Snow, Offset(left - 0.12f, house.chimneyTop - 0.08f), Size(1.24f, 0.28f), CornerRadius(0.14f))
}

private fun DrawScope.drawRoof(house: House) {
    val half = house.width * 0.56f
    val roof = Path().apply {
        moveTo(house.x, house.peak + 0.15f)
        lineTo(house.x + half, house.wallTop)
        lineTo(house.x - half, house.wallTop)
        close()
    }
    drawPath(roof, Snow)
    drawPath(roof, Snow, style = Stroke(0.32f, join = StrokeJoin.Round))
    repeat(6) { index ->
        val x = house.x - half + (index + 0.5f) * half / 3f
        drawCircle(Snow, 0.17f + scatter(index, house.width) * 0.13f, Offset(x, house.wallTop + 0.1f))
    }
}

private fun DrawScope.drawWindow(x: Float, y: Float, glass: Color) {
    drawRoundRect(Snow, Offset(x - 0.36f, y - 0.06f), Size(0.72f, 0.92f), CornerRadius(0.1f))
    drawRect(glass, Offset(x - 0.28f, y + 0.02f), Size(0.56f, 0.76f))
    drawLine(Snow, Offset(x, y), Offset(x, y + 0.8f), 0.06f)
    drawLine(Snow, Offset(x - 0.3f, y + 0.4f), Offset(x + 0.3f, y + 0.4f), 0.06f)
}

private fun DrawScope.drawFairyLights(house: House, time: Float) {
    val half = house.width * 0.56f
    for (index in -5..5) {
        val along = index / 5f
        val place = Offset(house.x + along * half, house.peak + 0.3f + (house.wallTop - house.peak - 0.15f) * abs(along))
        val color = Festive[(index + 5) % Festive.size]
        val blink = house.glow * (0.6f + 0.4f * sin(time * 7f + index * 2f))
        drawCircle(color, 0.24f, place, blink * 0.4f)
        drawCircle(lerp(Color(0xFF8D97C9), color, house.glow), 0.09f, place)
    }
}

private fun DrawScope.drawTarget(game: SantaGame) {
    val house = game.houses.firstOrNull { it.waiting } ?: return
    val y = house.chimneyTop - 0.75f + sin(game.time * 7f) * 0.16f
    val arrow = Path().apply {
        moveTo(house.chimney - 0.34f, y - 0.3f)
        lineTo(house.chimney, y)
        lineTo(house.chimney + 0.34f, y - 0.3f)
    }
    drawPath(arrow, Gold, style = Stroke(0.17f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawGift(gift: Gift) {
    translate(gift.x, gift.y) {
        rotate(gift.turn, Offset.Zero) { drawBox(0.36f, gift.paper, gift.ribbon) }
    }
}

private fun DrawScope.drawBox(half: Float, paper: Color, ribbon: Color) {
    drawRoundRect(paper, Offset(-half, -half), Size(half * 2f, half * 2f), CornerRadius(half * 0.2f))
    drawRect(ribbon, Offset(-half * 0.18f, -half), Size(half * 0.36f, half * 2f))
    drawRect(ribbon, Offset(-half, -half * 0.18f), Size(half * 2f, half * 0.36f))
    drawCircle(ribbon, half * 0.3f, Offset(-half * 0.3f, -half * 1.15f), style = Stroke(half * 0.2f))
    drawCircle(ribbon, half * 0.3f, Offset(half * 0.3f, -half * 1.15f), style = Stroke(half * 0.2f))
}

private fun DrawScope.drawSleigh(time: Float) {
    rotate(sin(time * 2.2f + 1f) * 3f - 3f, Offset.Zero) {
        val reins = Path().apply {
            moveTo(0.75f, -0.35f)
            quadraticTo(1.7f, 0.25f, 2.9f, -0.15f)
            lineTo(4.7f, -0.15f)
        }
        drawPath(reins, Gold, style = Stroke(0.05f))
        translate(2.6f, 0f) { drawReindeer(time * 10f, false) }
        translate(4.4f, 0f) { drawReindeer(time * 10f + 1.4f, true) }
        drawSack()
        drawSanta(time)
        drawCart()
    }
}

private fun DrawScope.drawSack() {
    translate(-0.95f, -0.75f) { rotate(-14f, Offset.Zero) { drawBox(0.27f, Festive[3], Gold) } }
    translate(-0.45f, -0.95f) { rotate(10f, Offset.Zero) { drawBox(0.25f, Festive[2], SantaRed) } }
    drawCircle(Color(0xFF8A5A34), 0.52f, Offset(-0.65f, -0.25f))
}

private fun DrawScope.drawCart() {
    val body = Path().apply {
        moveTo(-1.35f, -0.65f)
        quadraticTo(-1.35f, 0.55f, -0.6f, 0.55f)
        lineTo(0.6f, 0.55f)
        quadraticTo(1.25f, 0.5f, 1.2f, -0.35f)
        quadraticTo(0.95f, -0.02f, 0.5f, -0.02f)
        lineTo(-0.5f, -0.02f)
        quadraticTo(-1f, -0.05f, -1.35f, -0.65f)
        close()
    }
    val runner = Path().apply {
        moveTo(-1.25f, 0.9f)
        lineTo(0.9f, 0.9f)
        quadraticTo(1.5f, 0.88f, 1.45f, 0.4f)
    }
    drawLine(Gold, Offset(-0.7f, 0.5f), Offset(-0.7f, 0.9f), 0.08f)
    drawLine(Gold, Offset(0.55f, 0.5f), Offset(0.55f, 0.9f), 0.08f)
    drawPath(runner, Gold, style = Stroke(0.1f, cap = StrokeCap.Round))
    drawPath(body, SantaRed)
    drawPath(body, Gold, style = Stroke(0.07f, join = StrokeJoin.Round))
}

private fun DrawScope.drawSanta(time: Float) {
    val wave = sin(time * 9f) * 0.08f
    drawCircle(SantaRed, 0.46f, Offset(0.2f, -0.28f))
    drawLine(SantaRed, Offset(0.25f, -0.45f), Offset(0.68f, -0.36f), 0.22f, StrokeCap.Round)
    drawCircle(Snow, 0.12f, Offset(0.76f, -0.35f))
    drawCircle(Color(0xFFFFCDA8), 0.29f, Offset(0.28f, -0.9f))
    drawCircle(Snow, 0.25f, Offset(0.28f, -0.7f))
    drawCircle(Snow, 0.15f, Offset(0.08f, -0.8f))
    drawCircle(Color(0xFFFF9E80), 0.075f, Offset(0.52f, -0.88f))
    drawCircle(Color(0xFF2B1B17), 0.04f, Offset(0.42f, -0.98f))
    val hat = Path().apply {
        moveTo(0.55f, -1.08f)
        quadraticTo(0.3f, -1.65f, -0.4f, -1.25f + wave)
        quadraticTo(0.02f, -1.25f, 0.02f, -1.02f)
        close()
    }
    drawPath(hat, SantaRed)
    drawLine(Snow, Offset(0.03f, -1.04f), Offset(0.55f, -1.1f), 0.15f, StrokeCap.Round)
    drawCircle(Snow, 0.12f, Offset(-0.42f, -1.23f + wave))
}

private fun DrawScope.drawReindeer(gallop: Float, leader: Boolean) {
    translate(0f, sin(gallop) * 0.06f) {
        repeat(4) { leg ->
            val color = if (leg % 2 == 0) DarkFur else Fur
            val swing = sin(gallop + leg * 1.7f)
            val hip = Offset(if (leg < 2) -0.4f else 0.38f, 0.1f)
            val knee = hip + Offset(swing * 0.24f, 0.34f)
            val hoof = knee + Offset(swing * 0.2f - 0.12f, 0.3f)
            drawLine(color, hip, knee, 0.15f, StrokeCap.Round)
            drawLine(color, knee, hoof, 0.1f, StrokeCap.Round)
        }
        drawCircle(Snow, 0.11f, Offset(-0.64f, -0.16f))
        drawOval(Fur, Offset(-0.64f, -0.3f), Size(1.24f, 0.56f))
        drawLine(Fur, Offset(0.4f, -0.08f), Offset(0.68f, -0.6f), 0.27f, StrokeCap.Round)
        drawLine(SantaRed, Offset(0.36f, -0.35f), Offset(0.68f, -0.2f), 0.11f, StrokeCap.Round)
        drawCircle(Gold, 0.08f, Offset(0.62f, -0.14f))
        drawAntlers()
        drawOval(Fur, Offset(0.52f, -0.88f), Size(0.62f, 0.36f))
        drawCircle(Color(0xFF2B1B17), 0.045f, Offset(0.82f, -0.76f))
        drawNose(leader)
    }
}

private fun DrawScope.drawAntlers() {
    val antlers = Path().apply {
        moveTo(0.66f, -0.84f)
        lineTo(0.5f, -1.3f)
        moveTo(0.58f, -1.06f)
        lineTo(0.36f, -1.14f)
        moveTo(0.72f, -0.84f)
        lineTo(0.78f, -1.3f)
        moveTo(0.75f, -1.06f)
        lineTo(0.96f, -1.16f)
    }
    drawPath(antlers, Color(0xFFE2C290), style = Stroke(0.07f, cap = StrokeCap.Round))
}

private fun DrawScope.drawNose(leader: Boolean) {
    val nose = Offset(1.12f, -0.72f)
    if (leader) {
        val shine = Brush.radialGradient(listOf(Color(0xCCFF4D4D), Color(0x00FF4D4D)), center = nose, radius = 0.6f)
        drawCircle(shine, 0.6f, nose)
    }
    drawCircle(if (leader) Color(0xFFFF3B3B) else DarkFur, if (leader) 0.12f else 0.08f, nose)
}

private fun DrawScope.drawSnowfall(game: SantaGame) {
    repeat(80) { index ->
        val depth = 0.35f + scatter(index, 5f) * 0.65f
        val sway = sin(game.time * 1.3f + index) * 0.25f
        val x = (scatter(index, 6f) * game.across - game.distance * depth * 0.6f + sway).mod(game.across)
        val y = (scatter(index, 7f) * game.tall + game.time * depth * 2f).mod(game.tall)
        drawCircle(Color.White, depth * 0.075f, Offset(x, y), depth * 0.85f)
    }
}

@Composable
fun SantaGiftDrop() {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val unit = min(width / ACROSS, height / MIN_TALL)
        val haptics = LocalHapticFeedback.current
        var round by remember { mutableIntStateOf(0) }
        var best by rememberSaveable { mutableIntStateOf(0) }
        var frame by remember { mutableLongStateOf(0L) }
        val game = remember(round, width, height) {
            SantaGame(width / unit, height / unit, Random.nextInt(), started = round > 0)
        }

        LaunchedEffect(game) {
            var last = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                game.step(((now - last) / 1_000_000_000f).coerceAtMost(0.04f))
                best = max(best, game.score)
                last = now
                frame = now
            }
        }
        LaunchedEffect(game.score) {
            if (game.score > 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        LaunchedEffect(game.lives) {
            if (game.lives < LIVES) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(game) {
                    awaitEachGesture {
                        awaitFirstDown()
                        if (game.canRestart) round++ else game.tap()
                    }
                },
        ) {
            if (frame >= 0L) scale(unit, Offset.Zero) { drawGame(game) }
        }

        when (game.phase) {
            Phase.Ready -> StartScreen(Modifier.offset(y = maxHeight * 0.52f))
            Phase.Flying -> ScoreBoard(game, best)
            Phase.Over -> EndScreen(game.score, best, Modifier.offset(y = maxHeight * 0.5f))
        }
    }
}

@Composable
private fun StartScreen(modifier: Modifier) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("SANTA", 52.sp, Gold)
            Label("GIFT DROP", 30.sp)
        }
        Label("Tap to start", 24.sp, modifier = modifier.fillMaxWidth())
    }
}

@Composable
private fun ScoreBoard(game: SantaGame, best: Int) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(game.score) {
        if (game.score > 0) pop.snapTo(1.5f)
        pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Label("❤️".repeat(game.lives), 18.sp, modifier = Modifier.align(Alignment.TopStart))
        Label("Best $best", 18.sp, modifier = Modifier.align(Alignment.TopEnd))
        Column(Modifier.align(Alignment.TopCenter).padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Label("${game.score}", 64.sp, modifier = Modifier.graphicsLayer(scaleX = pop.value, scaleY = pop.value))
            if (game.combo > 0) Label(if (game.combo > 1) "PERFECT x${game.combo}" else "PERFECT", 22.sp, Gold)
        }
    }
}

@Composable
private fun EndScreen(score: Int, best: Int, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Label("Ho Ho No!", 46.sp, Gold)
        Label("Score $score   Best $best", 24.sp)
        Label("Tap to fly again", 20.sp, modifier = Modifier.padding(top = 18.dp))
    }
}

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
        style = TextStyle(shadow = Shadow(Color(0xAA0B1038), Offset(0f, 4f), 16f)),
    )
}
