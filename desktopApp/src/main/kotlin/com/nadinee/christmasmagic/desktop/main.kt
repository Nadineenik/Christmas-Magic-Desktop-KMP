package com.nadinee.christmasmagic.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.delay
import org.jetbrains.skia.Image as SkiaImage
import java.awt.Cursor
import java.awt.GraphicsEnvironment
import java.awt.Point
import java.awt.Toolkit
import java.awt.Window as AwtWindow
import java.awt.image.BufferedImage
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private val DeepInk = Color(0xFF3A261E)
private val MutedInk = Color(0xFF7B5E4B)
private val CrimsonRibbon = Color(0xFFA82A2A)
private val WarmParchment = Color(0xFFF3E3C3)
private val SoftCreamChip = Color(0xFFFBF6EC)
private val CreamyCard = Color(0xFFFFFDF8)
private val CardDivider = Color(0xFFE6D8C3)
private val PineLeaf = Color(0xFF5D823A)
private val StarlightGold = Color(0xFFF5B841)
private val CozyGinger = Color(0xFFB67845)
private val IceBlue = Color(0xFF7CC6E8)
private val FrostTint = Color(0xFFEAF6FC)
private val AbyssDark = Color(0xFF150A14)
private val AbyssViolet = Color(0xFF4A1842)
private val KrampusFur = Color(0xFF2B1917)
private val GrinchGreen = Color(0xFF5FA33E)
private val GrinchLightGreen = Color(0xFF88C85B)

private data class SnowflakeParticle(
    var xDp: Float,
    var yDp: Float,
    val sizeDp: Float,
    val speedDpPerSec: Float,
    val alpha: Float,
    val swayPhase: Float,
    val swaySpeed: Float
)

private data class DecorativeEffectParticle(
    val xDp: Float,
    val yDp: Float,
    val vxDp: Float,
    val vyDp: Float,
    val sizeDp: Float,
    val ageSec: Float,
    val maxAgeSec: Float,
    val isFrost: Boolean
)

private data class SnowballProjectile(
    val xDp: Float,
    val yDp: Float,
    val vxDp: Float,
    val vyDp: Float,
    val radiusDp: Float = 13f
)

private data class ScreenSnowSplat(
    val targetXDp: Float,
    val targetYDp: Float,
    val startXDp: Float,
    val startYDp: Float,
    val ageSec: Float = 0f,
    val flyDurationSec: Float = 0.44f,
    val totalDurationSec: Float = 3.8f,
    val sizeDp: Float = 72f,
    val seed: Int = 1,
    val fromKind: CharacterKind? = null,
    val resolvedHitCheck: Boolean = false,
    val hitCursor: Boolean = false
)

private enum class CharacterThrowPhase {
    HIT_STUN,
    SCOOPING,
    WINDUP,
    FOLLOW_THROUGH
}

private data class SnowballReaction(
    val kind: CharacterKind?, // null = Гринч
    val phase: CharacterThrowPhase = CharacterThrowPhase.HIT_STUN,
    val ageSec: Float = 0f,
    val hitOffsetXRatio: Float = 0.5f,
    val hitOffsetYRatio: Float = 0.45f,
    val hasScooped: Boolean = false,
    val hasThrown: Boolean = false,
    val facingRight: Boolean = true,
    val speech: String? = null
)

private data class SnowballShout(
    val text: String,
    val xDp: Float,
    val yDp: Float,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 1.9f,
    val isHit: Boolean = true
)

private data class MiniSnowman(
    val xDp: Float,
    val scale: Float = 1f
)

fun main() = application {
    val workArea = remember {
        GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
    }

    val windowState = rememberWindowState(
        position = WindowPosition(workArea.x.dp, workArea.y.dp),
        size = DpSize(workArea.width.dp, workArea.height.dp)
    )

    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Christmas Magic Desktop",
        undecorated = true,
        transparent = true,
        alwaysOnTop = true,
        focusable = false,
        resizable = false
    ) {
        DesktopOverlayContent(
            awtWindow = window,
            screenWidthDp = workArea.width.toFloat(),
            screenHeightDp = workArea.height.toFloat(),
            onExit = ::exitApplication
        )
    }
}

@Composable
private fun DesktopOverlayContent(
    awtWindow: AwtWindow,
    screenWidthDp: Float,
    screenHeightDp: Float,
    onExit: () -> Unit
) {
    val density = LocalDensity.current.density
    val initialSettings = remember { AppSettingsStorage.load() }

    var world by remember {
        mutableStateOf(
            ChristmasWorldEngine.createInitialWorld(
                screenWidthDp = screenWidthDp,
                screenHeightDp = screenHeightDp
            ).let { init ->
                init.copy(
                    scaleMultiplier = initialSettings.scaleMultiplier,
                    showSnow = initialSettings.showSnow,
                    showGarland = initialSettings.showGarland,
                    showIcicles = initialSettings.showIcicles,
                    showCountdown = initialSettings.showCountdown,
                    autoScenesEnabled = initialSettings.autoScenesEnabled,
                    actors = init.actors.map { a ->
                        val vis = when (a.id) {
                            CharacterKind.SANTA -> initialSettings.visibleSanta
                            CharacterKind.SNOWMAN -> initialSettings.visibleSnowman
                            CharacterKind.TREE -> initialSettings.visibleTree
                            CharacterKind.REINDEER -> initialSettings.visibleReindeer
                        }
                        a.copy(visible = vis)
                    }
                )
            }
        )
    }

    var frameIndex by remember { mutableStateOf(0) }
    var totalTimeSec by remember { mutableStateOf(0f) }

    var dockXDp by remember {
        mutableStateOf((initialSettings.dockXDp ?: (screenWidthDp - 410f)).coerceIn(8f, (screenWidthDp - 400f).coerceAtLeast(8f)))
    }
    var dockYDp by remember {
        mutableStateOf((initialSettings.dockYDp ?: 44f).coerceIn(8f, (screenHeightDp - 120f).coerceAtLeast(8f)))
    }
    var dockWidthDp by remember { mutableStateOf(390f) }
    var dockHeightDp by remember { mutableStateOf(380f) }
    var dockCollapsed by remember { mutableStateOf(false) }
    var isDockDragged by remember { mutableStateOf(false) }

    var countdownXDp by remember { mutableStateOf(initialSettings.countdownXDp.coerceIn(8f, (screenWidthDp - 270f).coerceAtLeast(8f))) }
    var countdownYDp by remember { mutableStateOf(initialSettings.countdownYDp.coerceIn(8f, (screenHeightDp - 110f).coerceAtLeast(8f))) }
    var countdownWidthDp by remember { mutableStateOf(270f) }
    var countdownHeightDp by remember { mutableStateOf(102f) }
    var isCountdownDragged by remember { mutableStateOf(false) }
    var isOverAppWindow by remember { mutableStateOf(false) }
    var countdownText by remember { mutableStateOf("") }
    var countdownDays by remember { mutableStateOf(0L) }
    var isNewYearNow by remember { mutableStateOf(false) }

    val bitmapCache = remember { mutableMapOf<String, ImageBitmap?>() }
    fun getBitmap(fileName: String): ImageBitmap? {
        return bitmapCache.getOrPut(fileName) { loadResourceBitmap(fileName) }
    }

    val snowBitmap = remember { getBitmap("snowflake_256.png") }
    val giftBitmap = remember { getBitmap("gift_256.png") }
    val sparklesBitmap = remember { getBitmap("sparkles_256.png") }
    val glowOrbBitmap = remember { getBitmap("gloworb_256.png") }
    val frostPuffBitmap = remember { getBitmap("frostpuff_256.png") }
    val bellBitmap = remember { getBitmap("bell_256.png") }
    val pineconeBitmap = remember { getBitmap("pinecone_256.png") }
    val ornamentBitmap = remember { getBitmap("ornament_256.png") }
    val candyCaneBitmap = remember { getBitmap("candycane_256.png") }

    val driftHeights = remember { FloatArray(48) }
    var driftVersion by remember { mutableStateOf(0) }
    var snowplowXDp by remember { mutableStateOf<Float?>(null) }
    var snowplowCollected by remember { mutableStateOf(0f) }

    var effects by remember { mutableStateOf(emptyList<DecorativeEffectParticle>()) }

    val blankCursor = remember {
        val img = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
        Toolkit.getDefaultToolkit().createCustomCursor(img, Point(0, 0), "blank_glove")
    }
    var cursorXDp by remember { mutableStateOf(-100f) }
    var cursorYDp by remember { mutableStateOf(-100f) }
    var showGloveCursor by remember { mutableStateOf(false) }

    var holdingSnowball by remember { mutableStateOf(false) }
    var holdingSnowballRadius by remember { mutableStateOf(14f) }
    var isScoopDragging by remember { mutableStateOf(false) }
    var dragVelX by remember { mutableStateOf(0f) }
    var dragVelY by remember { mutableStateOf(0f) }
    var snowballs by remember { mutableStateOf(emptyList<SnowballProjectile>()) }
    var screenSplats by remember { mutableStateOf(emptyList<ScreenSnowSplat>()) }

    var snowReactions by remember { mutableStateOf(emptyList<SnowballReaction>()) }
    var snowShouts by remember { mutableStateOf(emptyList<SnowballShout>()) }
    var gloveShakeSec by remember { mutableStateOf(0f) }

    var weatherMode by remember { mutableStateOf(initialSettings.weatherMode) }
    var soundEnabled by remember { mutableStateOf(initialSettings.soundEnabled) }
    var nightModeEnabled by remember { mutableStateOf(initialSettings.nightModeEnabled) }
    var walkOnWindows by remember { mutableStateOf(initialSettings.walkOnWindows) }
    var overlayHidden by remember { mutableStateOf(false) }

    var playerScore by remember { mutableStateOf(initialSettings.playerScore) }
    var charsScore by remember { mutableStateOf(initialSettings.charsScore) }
    var currentStreak by remember { mutableStateOf(0) }
    var bestStreak by remember { mutableStateOf(initialSettings.bestStreak) }

    var miniSnowmen by remember { mutableStateOf(emptyList<MiniSnowman>()) }

    var rockets by remember { mutableStateOf(emptyList<FireworkRocket>()) }
    var sparks by remember { mutableStateOf(emptyList<FireworkSpark>()) }
    var confetti by remember { mutableStateOf(emptyList<ConfettiPiece>()) }
    var wishCard by remember { mutableStateOf<GiftWishCard?>(null) }

    var fgWindowTop by remember { mutableStateOf<ForegroundWindowTop?>(null) }
    val windowOffsetById = remember { mutableStateMapOf<CharacterKind, Float>() }

    var lastPetKind by remember { mutableStateOf<CharacterKind?>(null) }
    var lastPetX by remember { mutableStateOf(0f) }
    var lastPetDir by remember { mutableStateOf(0) }
    var petFlipCount by remember { mutableStateOf(0) }
    var petResetTimer by remember { mutableStateOf(0f) }
    var petCooldownSec by remember { mutableStateOf(0f) }
    var autoSleepApplied by remember { mutableStateOf(false) }

    fun triggerSnowBurst(centerXDp: Float, centerYDp: Float, count: Int = 10) {
        val burst = List(count) {
            DecorativeEffectParticle(
                xDp = centerXDp + (Random.nextFloat() - 0.5f) * 20f,
                yDp = centerYDp + (Random.nextFloat() - 0.5f) * 20f,
                vxDp = (Random.nextFloat() - 0.5f) * 165f,
                vyDp = -45f - Random.nextFloat() * 110f,
                sizeDp = 16f + Random.nextFloat() * 12f,
                ageSec = 0f,
                maxAgeSec = 0.55f,
                isFrost = true
            )
        }
        effects = (effects + burst).takeLast(56)
    }

    fun spawnSparkles(centerXDp: Float, centerYDp: Float, count: Int = 7) {
        val burst = List(count) {
            DecorativeEffectParticle(
                xDp = centerXDp + (Random.nextFloat() - 0.5f) * 44f,
                yDp = centerYDp + (Random.nextFloat() - 0.5f) * 32f,
                vxDp = (Random.nextFloat() - 0.5f) * 95f,
                vyDp = -35f - Random.nextFloat() * 75f,
                sizeDp = 18f + Random.nextFloat() * 14f,
                ageSec = 0f,
                maxAgeSec = 0.65f + Random.nextFloat() * 0.25f,
                isFrost = false
            )
        }
        effects = (effects + burst).takeLast(48)
    }

    fun launchFireworkSalvo(count: Int = 3) {
        val newRockets = List(count) {
            FireworkRocket(
                xDp = screenWidthDp * (0.16f + Random.nextFloat() * 0.68f),
                yDp = screenHeightDp + Random.nextFloat() * 60f,
                vyDp = -(440f + Random.nextFloat() * 140f),
                targetYDp = screenHeightDp * (0.14f + Random.nextFloat() * 0.28f),
                color = FIREWORK_COLORS.random()
            )
        }
        rockets = (rockets + newRockets).takeLast(12)
    }

    fun summonSnowplow() {
        if (snowplowXDp == null) {
            snowplowXDp = -180f
            snowplowCollected = 0f
            SoundEffects.playPlowHorn()
        }
    }

    fun addMiniSnowman(xDp: Float, scale: Float = 1f) {
        val clampedX = xDp.coerceIn(36f, screenWidthDp - 36f)
        miniSnowmen = (miniSnowmen + MiniSnowman(xDp = clampedX, scale = scale.coerceIn(0.8f, 1.35f))).takeLast(4)
        SoundEffects.playScoop()
        triggerSnowBurst(clampedX, screenHeightDp - 24f, count = 10)
    }

    fun openGiftSurprise() {
        val gx = world.giftXDp + 35f
        val gy = screenHeightDp - 48f + world.giftYDp
        val colors = listOf(CrimsonRibbon, StarlightGold, IceBlue, PineLeaf, Color(0xFFD698FF))
        val burst = List(28) {
            ConfettiPiece(
                xDp = gx,
                yDp = gy,
                vxDp = (Random.nextFloat() - 0.5f) * 260f,
                vyDp = -170f - Random.nextFloat() * 200f,
                angle = Random.nextFloat() * 6.28f,
                spin = (Random.nextFloat() - 0.5f) * 11f,
                color = colors[it % colors.size],
                ageSec = 0f
            )
        }
        confetti = (confetti + burst).takeLast(64)
        SoundEffects.playGiftOpen()
        holdingSnowball = true
        holdingSnowballRadius = 23f
        wishCard = GiftWishCard(
            text = HOLIDAY_WISHES.random(),
            bonusText = "Бонус: гигантский снежок в руке!"
        )
    }

    fun reactionSpeech(kind: CharacterKind?, phase: CharacterThrowPhase): String = when (phase) {
        CharacterThrowPhase.HIT_STUN -> when (kind) {
            CharacterKind.SANTA -> "Ой, в бороду!"
            CharacterKind.SNOWMAN -> "Эй, я из снега!"
            CharacterKind.TREE -> "Ой, игрушки!"
            CharacterKind.REINDEER -> "Фрр! Холодно!"
            null -> "Эй! В шубу!"
        }
        CharacterThrowPhase.SCOOPING -> when (kind) {
            CharacterKind.SANTA -> "Щас наберу..."
            CharacterKind.SNOWMAN -> "Леплю снежок!"
            CharacterKind.TREE -> "Щас отвечу!"
            CharacterKind.REINDEER -> "Загребаю снег!"
            null -> "Ну щас получишь!"
        }
        CharacterThrowPhase.WINDUP -> when (kind) {
            CharacterKind.SANTA -> "Держи, хо-хо!"
            CharacterKind.SNOWMAN -> "Лови в руку!"
            CharacterKind.TREE -> "Пли!"
            CharacterKind.REINDEER -> "Целюсь!"
            null -> "Лови, хе-хе!"
        }
        CharacterThrowPhase.FOLLOW_THROUGH -> "На!"
    }

    fun cursorHitShout(kind: CharacterKind?): String = when (kind) {
        CharacterKind.SANTA -> "УРАА! ХО-ХО, ПОПАЛ!"
        CharacterKind.SNOWMAN -> "ЕСТЬ! В ПЕРЧАТКУ!"
        CharacterKind.TREE -> "УРАА! В ЯБЛОЧКО!"
        CharacterKind.REINDEER -> "ЙУХУ! ПОЙМАЛ!"
        null -> "ХА-ХА! СНАЙПЕР!"
    }

    fun cursorMissShout(kind: CharacterKind?): String = when (kind) {
        CharacterKind.SANTA -> "Ого, увернулся!"
        CharacterKind.SNOWMAN -> "Шустрая рука!"
        CharacterKind.TREE -> "Мимо! Ну держись!"
        CharacterKind.REINDEER -> "Эх, промазал!"
        null -> "Ускользнул, хитрец!"
    }

    fun scoopSnowAt(xDp: Float) {
        val colW = screenWidthDp / driftHeights.size
        val col = (xDp / colW).toInt().coerceIn(0, driftHeights.lastIndex)
        driftHeights[col] = (driftHeights[col] - 10f).coerceAtLeast(0f)
        if (col > 0) driftHeights[col - 1] = (driftHeights[col - 1] - 4f).coerceAtLeast(0f)
        if (col < driftHeights.lastIndex) driftHeights[col + 1] = (driftHeights[col + 1] - 4f).coerceAtLeast(0f)
        driftVersion++
        holdingSnowball = true
        holdingSnowballRadius = 14f
        triggerSnowBurst(xDp, screenHeightDp - 18f, count = 5)
        SoundEffects.playScoop()
    }

    fun hitCharacterAndReturnFire(
        hitX: Float,
        hitY: Float,
        kind: CharacterKind?,
        charLeftX: Float,
        charTopY: Float,
        charW: Float,
        charH: Float,
        burstCount: Int = 14
    ) {
        SoundEffects.playSplat()
        playerScore++
        currentStreak++
        if (currentStreak > bestStreak) bestStreak = currentStreak
        triggerSnowBurst(hitX, hitY, count = burstCount)
        val relX = ((hitX - charLeftX) / charW.coerceAtLeast(1f)).coerceIn(0.2f, 0.8f)
        val relY = ((hitY - charTopY) / charH.coerceAtLeast(1f)).coerceIn(0.18f, 0.8f)
        val faceRight = cursorXDp >= (charLeftX + charW / 2f)

        snowReactions = snowReactions.filterNot { it.kind == kind } + SnowballReaction(
            kind = kind,
            phase = CharacterThrowPhase.HIT_STUN,
            ageSec = 0f,
            hitOffsetXRatio = relX,
            hitOffsetYRatio = relY,
            facingRight = faceRight,
            speech = reactionSpeech(kind, CharacterThrowPhase.HIT_STUN)
        )
    }

    // Синхронизация звука и автосохранение настроек
    LaunchedEffect(soundEnabled) { SoundEffects.enabled = soundEnabled }

    LaunchedEffect(
        world.scaleMultiplier, world.showSnow, weatherMode,
        world.showGarland, world.showIcicles, world.showCountdown,
        world.autoScenesEnabled, soundEnabled, nightModeEnabled, walkOnWindows,
        playerScore, charsScore, bestStreak,
        dockXDp, dockYDp, countdownXDp, countdownYDp,
        world.actors.map { it.visible }
    ) {
        delay(350L)
        val byId = world.actors.associateBy { it.id }
        AppSettingsStorage.save(
            OverlaySettings(
                scaleMultiplier = world.scaleMultiplier,
                showSnow = world.showSnow,
                weatherMode = weatherMode,
                showGarland = world.showGarland,
                showIcicles = world.showIcicles,
                showCountdown = world.showCountdown,
                soundEnabled = soundEnabled,
                nightModeEnabled = nightModeEnabled,
                walkOnWindows = walkOnWindows,
                autoScenesEnabled = world.autoScenesEnabled,
                playerScore = playerScore,
                charsScore = charsScore,
                bestStreak = bestStreak,
                dockXDp = dockXDp,
                dockYDp = dockYDp,
                countdownXDp = countdownXDp,
                countdownYDp = countdownYDp,
                visibleSanta = byId[CharacterKind.SANTA]?.visible ?: true,
                visibleSnowman = byId[CharacterKind.SNOWMAN]?.visible ?: true,
                visibleTree = byId[CharacterKind.TREE]?.visible ?: true,
                visibleReindeer = byId[CharacterKind.REINDEER]?.visible ?: true
            )
        )
    }

    // Иконка-ёлочка в системном трее Windows
    val trayHandle = remember { mutableStateOf<DesktopTrayHandle?>(null) }
    DisposableEffect(Unit) {
        val handle = DesktopTrayHelper.install(
            initialHidden = overlayHidden,
            initialSoundEnabled = soundEnabled,
            onToggleDock = {
                overlayHidden = false
                dockCollapsed = !dockCollapsed
            },
            onToggleHidden = { hide -> overlayHidden = hide },
            onLaunchFireworks = {
                overlayHidden = false
                launchFireworkSalvo(4)
            },
            onSummonPlow = {
                overlayHidden = false
                summonSnowplow()
            },
            onToggleSound = { on -> soundEnabled = on },
            onExit = onExit
        )
        trayHandle.value = handle
        onDispose { handle?.remove() }
    }
    LaunchedEffect(overlayHidden, soundEnabled) {
        trayHandle.value?.updateState(overlayHidden, soundEnabled)
    }

    val snowflakes = remember {
        List(30) {
            SnowflakeParticle(
                xDp = Random.nextFloat() * screenWidthDp,
                yDp = Random.nextFloat() * screenHeightDp,
                sizeDp = 12f + Random.nextFloat() * 14f,
                speedDpPerSec = 30f + Random.nextFloat() * 42f,
                alpha = 0.45f + Random.nextFloat() * 0.4f,
                swayPhase = Random.nextFloat() * 6.28f,
                swaySpeed = 1.1f + Random.nextFloat() * 1.4f
            )
        }
    }

    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            delay(33L)
            tick++
            totalTimeSec += 0.033f
            world = ChristmasWorldEngine.step(world, deltaSec = 0.033f)
            if (tick % 6 == 0) {
                frameIndex = (frameIndex + 1) % 4
            }

            if (tick % 7 == 0 && !world.isPaused && !world.isSleeping) {
                val puffs = world.actors
                    .filter {
                        it.visible && !it.eliminatedByKrampus &&
                                (it.pose == ActorPose.RUN || it.pose == ActorPose.JUMP)
                    }
                    .map { actor ->
                        val h = actor.baseHeightDp * world.scaleMultiplier
                        val w = h * (240f / 280f)
                        val winY = windowOffsetById[actor.id] ?: 0f
                        val footX = if (actor.facingRight) actor.xDp + w * 0.24f else actor.xDp + w * 0.76f
                        val footY = screenHeightDp - 14f + actor.yOffsetDp + actor.dodgeYDp + winY
                        DecorativeEffectParticle(
                            xDp = footX,
                            yDp = footY,
                            vxDp = if (actor.facingRight) -28f else 28f,
                            vyDp = -18f - Random.nextFloat() * 14f,
                            sizeDp = 24f * world.scaleMultiplier,
                            ageSec = 0f,
                            maxAgeSec = 0.55f,
                            isFrost = true
                        )
                    }
                if (puffs.isNotEmpty()) {
                    effects = (effects + puffs).takeLast(48)
                }
            }

            if (effects.isNotEmpty()) {
                effects = effects.mapNotNull { e ->
                    val nextAge = e.ageSec + 0.033f
                    if (nextAge >= e.maxAgeSec) null
                    else e.copy(
                        xDp = e.xDp + e.vxDp * 0.033f,
                        yDp = e.yDp + e.vyDp * 0.033f,
                        ageSec = nextAge
                    )
                }
            }

            if (world.showSnow) {
                val wind = if (weatherMode == WeatherMode.BLIZZARD) 115f else 0f
                val speedMult = if (weatherMode == WeatherMode.BLIZZARD) 1.85f else 1f
                val driftMult = if (weatherMode == WeatherMode.BLIZZARD) 2.2f else 1f
                val colW = screenWidthDp / driftHeights.size
                snowflakes.forEach { flake ->
                    flake.xDp += wind * 0.033f
                    if (flake.xDp > screenWidthDp + 24f) flake.xDp = -20f
                    flake.yDp += flake.speedDpPerSec * speedMult * 0.033f
                    if (flake.yDp > screenHeightDp - 6f) {
                        val col = (flake.xDp / colW).toInt().coerceIn(0, driftHeights.lastIndex)
                        driftHeights[col] = (driftHeights[col] + 1.2f * driftMult).coerceAtMost(48f)
                        if (col > 0) driftHeights[col - 1] = (driftHeights[col - 1] + 0.55f * driftMult).coerceAtMost(48f)
                        if (col < driftHeights.lastIndex) driftHeights[col + 1] = (driftHeights[col + 1] + 0.55f * driftMult).coerceAtMost(48f)
                        flake.yDp = -20f
                        flake.xDp = Random.nextFloat() * screenWidthDp
                    }
                }
                for (i in driftHeights.indices) {
                    val wave = 0.7f + 0.3f * sin(i * 0.45f)
                    driftHeights[i] = (driftHeights[i] + 0.22f * wave * driftMult * 0.033f * 3f).coerceAtMost(48f)
                }
                driftVersion++
            } else {
                var changed = false
                for (i in driftHeights.indices) {
                    if (driftHeights[i] > 0f) {
                        driftHeights[i] = (driftHeights[i] - 3.2f * 0.033f).coerceAtLeast(0f)
                        changed = true
                    }
                }
                if (changed) driftVersion++
                if (miniSnowmen.isNotEmpty() && driftHeights.all { it <= 0.5f }) {
                    miniSnowmen = emptyList()
                }
            }

            // Выезд новогодней снегоуборочной машинки, когда сугробы выросли
            val currentPlowX = snowplowXDp
            if (currentPlowX == null) {
                var sum = 0f
                for (h in driftHeights) sum += h
                val avgDrift = sum / driftHeights.size
                if (avgDrift >= 20f) {
                    snowplowXDp = -180f
                    snowplowCollected = 0f
                    SoundEffects.playPlowHorn()
                }
            } else {
                val plowScale = world.scaleMultiplier.coerceIn(0.75f, 1.15f)
                val nextX = currentPlowX + 165f * 0.033f
                val bladeX = nextX + 148f * plowScale
                val colW = screenWidthDp / driftHeights.size
                var clearedThisTick = 0f

                for (i in driftHeights.indices) {
                    val colCenterX = (i + 0.5f) * colW
                    if (colCenterX in (nextX + 10f)..bladeX && driftHeights[i] > 0f) {
                        clearedThisTick += driftHeights[i]
                        driftHeights[i] = 0f
                    }
                }

                if (clearedThisTick > 0.2f) {
                    snowplowCollected = (snowplowCollected + clearedThisTick * 0.015f).coerceAtMost(1f)
                    driftVersion++
                    if (tick % 2 == 0) {
                        val spray = DecorativeEffectParticle(
                            xDp = bladeX - 4f,
                            yDp = screenHeightDp - 22f * plowScale,
                            vxDp = 45f + Random.nextFloat() * 55f,
                            vyDp = -65f - Random.nextFloat() * 55f,
                            sizeDp = (18f + Random.nextFloat() * 10f) * plowScale,
                            ageSec = 0f,
                            maxAgeSec = 0.5f,
                            isFrost = true
                        )
                        effects = (effects + spray).takeLast(48)
                    }
                }

                snowplowXDp = if (nextX > screenWidthDp + 90f) null else nextX
            }

            // Полёт и попадания снежков
            if (snowballs.isNotEmpty()) {
                val activeGrinchNow = world.grinch
                val nextBalls = mutableListOf<SnowballProjectile>()
                for (b in snowballs) {
                    val nx = b.xDp + b.vxDp * 0.033f
                    val ny = b.yDp + b.vyDp * 0.033f
                    val nvy = b.vyDp + 620f * 0.033f

                    if (nx < -60f || nx > screenWidthDp + 60f) continue

                    var hit = false
                    for (actor in world.actors) {
                        val hiddenByGrinch = activeGrinchNow != null && (
                                (actor.id == CharacterKind.TREE && activeGrinchNow.stolenTree) ||
                                        (actor.id == CharacterKind.SANTA && activeGrinchNow.santaLeftScreen)
                                )
                        if (!actor.visible || actor.eliminatedByKrampus || hiddenByGrinch) continue
                        val h = actor.baseHeightDp * world.scaleMultiplier
                        val w = h * (240f / 280f)
                        val winY = windowOffsetById[actor.id] ?: 0f
                        val bottom = screenHeightDp - 4f + actor.yOffsetDp + actor.dodgeYDp + winY
                        if (nx in actor.xDp..(actor.xDp + w) && ny in (bottom - h)..bottom) {
                            hitCharacterAndReturnFire(
                                hitX = nx,
                                hitY = ny,
                                kind = actor.id,
                                charLeftX = actor.xDp,
                                charTopY = bottom - h,
                                charW = w,
                                charH = h,
                                burstCount = if (b.radiusDp >= 20f) 24 else 14
                            )
                            hit = true
                            break
                        }
                    }
                    if (hit) continue

                    if (activeGrinchNow != null) {
                        val gh = 195f * world.scaleMultiplier
                        val gw = gh * (240f / 280f)
                        val gBottom = screenHeightDp - 4f
                        if (nx in activeGrinchNow.xDp..(activeGrinchNow.xDp + gw) && ny in (gBottom - gh)..gBottom) {
                            hitCharacterAndReturnFire(
                                hitX = nx,
                                hitY = ny,
                                kind = null,
                                charLeftX = activeGrinchNow.xDp,
                                charTopY = gBottom - gh,
                                charW = gw,
                                charH = gh,
                                burstCount = if (b.radiusDp >= 20f) 24 else 14
                            )
                            continue
                        }
                    }

                    if (ny >= screenHeightDp - 6f) {
                        val colW = screenWidthDp / driftHeights.size
                        val col = (nx / colW).toInt().coerceIn(0, driftHeights.lastIndex)
                        driftHeights[col] = (driftHeights[col] + if (b.radiusDp >= 20f) 5f else 2f).coerceAtMost(48f)
                        driftVersion++
                        triggerSnowBurst(nx, screenHeightDp - 10f, count = if (b.radiusDp >= 20f) 12 else 6)
                        continue
                    }

                    nextBalls.add(b.copy(xDp = nx, yDp = ny, vyDp = nvy))
                }
                snowballs = nextBalls
            }

            // Анимация реакции персонажей: попадание -> забор снега -> замах -> бросок в курсор
            if (snowReactions.isNotEmpty()) {
                val activeGrinchNow = world.grinch
                val nextReactions = mutableListOf<SnowballReaction>()
                for (r in snowReactions) {
                    val age = r.ageSec + 0.033f
                    if (age >= 1.85f) continue

                    val phase = when {
                        age < 0.42f -> CharacterThrowPhase.HIT_STUN
                        age < 1.08f -> CharacterThrowPhase.SCOOPING
                        age < 1.48f -> CharacterThrowPhase.WINDUP
                        else -> CharacterThrowPhase.FOLLOW_THROUGH
                    }

                    val actorPos = if (r.kind != null) {
                        val a = world.actors.firstOrNull { it.id == r.kind }
                        if (a != null && a.visible && !a.eliminatedByKrampus) {
                            val h = a.baseHeightDp * world.scaleMultiplier
                            val w = h * (240f / 280f)
                            val winY = windowOffsetById[a.id] ?: 0f
                            val bottom = screenHeightDp - 4f + a.yOffsetDp + a.dodgeYDp + winY
                            Triple(a.xDp + w / 2f, bottom, h)
                        } else null
                    } else if (activeGrinchNow != null) {
                        val h = 195f * world.scaleMultiplier
                        val w = h * (240f / 280f)
                        Triple(activeGrinchNow.xDp + w / 2f, screenHeightDp - 4f, h)
                    } else null

                    var scooped = r.hasScooped
                    var thrown = r.hasThrown
                    val facing = if (actorPos != null && cursorXDp in 0f..screenWidthDp) {
                        cursorXDp >= actorPos.first
                    } else r.facingRight

                    if (phase == CharacterThrowPhase.SCOOPING && !scooped && age >= 0.68f && actorPos != null) {
                        scooped = true
                        val colW = screenWidthDp / driftHeights.size
                        val col = (actorPos.first / colW).toInt().coerceIn(0, driftHeights.lastIndex)
                        if (driftHeights[col] > 2f) {
                            driftHeights[col] = (driftHeights[col] - 5f).coerceAtLeast(0f)
                            driftVersion++
                        }
                        triggerSnowBurst(
                            centerXDp = actorPos.first + (if (facing) 24f else -24f),
                            centerYDp = actorPos.second - 12f,
                            count = 8
                        )
                    }

                    if (phase == CharacterThrowPhase.FOLLOW_THROUGH && !thrown && actorPos != null) {
                        thrown = true
                        val hasCursor = cursorXDp in 16f..(screenWidthDp - 16f) && cursorYDp in 16f..(screenHeightDp - 16f)
                        val aimX = if (hasCursor) {
                            (cursorXDp + (Random.nextFloat() - 0.5f) * 34f).coerceIn(36f, screenWidthDp - 36f)
                        } else {
                            screenWidthDp * (0.28f + Random.nextFloat() * 0.44f)
                        }
                        val aimY = if (hasCursor) {
                            (cursorYDp + (Random.nextFloat() - 0.5f) * 34f).coerceIn(36f, screenHeightDp - 36f)
                        } else {
                            screenHeightDp * (0.22f + Random.nextFloat() * 0.42f)
                        }
                        val startX = actorPos.first + (if (facing) actorPos.third * 0.28f else -actorPos.third * 0.28f)
                        val startY = actorPos.second - actorPos.third * 0.56f

                        val splat = ScreenSnowSplat(
                            startXDp = startX,
                            startYDp = startY,
                            targetXDp = aimX,
                            targetYDp = aimY,
                            sizeDp = 64f + Random.nextFloat() * 24f,
                            seed = Random.nextInt(1, 999),
                            fromKind = r.kind
                        )
                        screenSplats = (screenSplats + splat).takeLast(6)
                    }

                    nextReactions.add(
                        r.copy(
                            phase = phase,
                            ageSec = age,
                            hasScooped = scooped,
                            hasThrown = thrown,
                            facingRight = facing,
                            speech = if (phase == CharacterThrowPhase.FOLLOW_THROUGH) null else reactionSpeech(r.kind, phase)
                        )
                    )
                }
                snowReactions = nextReactions
            }

            // Анимация ответных снежков + проверка попадания в курсор
            if (screenSplats.isNotEmpty()) {
                screenSplats = screenSplats.mapNotNull { s ->
                    val na = s.ageSec + 0.033f
                    if (na >= s.totalDurationSec) return@mapNotNull null

                    var resolved = s.resolvedHitCheck
                    var hit = s.hitCursor
                    if (!resolved && na >= s.flyDurationSec) {
                        resolved = true
                        val dx = s.targetXDp - cursorXDp
                        val dy = s.targetYDp - cursorYDp
                        val dist = sqrt(dx * dx + dy * dy)
                        hit = dist <= 82f

                        if (hit) {
                            gloveShakeSec = 0.45f
                            spawnSparkles(s.targetXDp, s.targetYDp, count = 11)
                            triggerSnowBurst(s.targetXDp, s.targetYDp, count = 12)
                            snowShouts = (snowShouts + SnowballShout(
                                text = cursorHitShout(s.fromKind),
                                xDp = s.targetXDp.coerceIn(90f, screenWidthDp - 90f),
                                yDp = (s.targetYDp - 48f).coerceAtLeast(36f),
                                isHit = true
                            )).takeLast(5)
                            charsScore++
                            currentStreak = 0
                            SoundEffects.playHitCheer()
                        } else {
                            triggerSnowBurst(s.targetXDp, s.targetYDp, count = 8)
                            snowShouts = (snowShouts + SnowballShout(
                                text = cursorMissShout(s.fromKind),
                                xDp = s.startXDp.coerceIn(90f, screenWidthDp - 90f),
                                yDp = (s.startYDp - 64f).coerceAtLeast(48f),
                                isHit = false
                            )).takeLast(5)
                            SoundEffects.playSplat()
                        }
                    }
                    s.copy(ageSec = na, resolvedHitCheck = resolved, hitCursor = hit)
                }
            }

            if (snowShouts.isNotEmpty()) {
                snowShouts = snowShouts.mapNotNull { sh ->
                    val na = sh.ageSec + 0.033f
                    if (na >= sh.maxAgeSec) null else sh.copy(ageSec = na, yDp = sh.yDp - 24f * 0.033f)
                }
            }

            if (gloveShakeSec > 0f) {
                gloveShakeSec = (gloveShakeSec - 0.033f).coerceAtLeast(0f)
            }

            // Хождение героев по верхней кромке активного окна
            val edge = fgWindowTop
            val canWalkEdge = walkOnWindows && !overlayHidden && world.activeScene == ActiveScene.NONE &&
                    edge != null && edge.topDp in 110f..(screenHeightDp - 125f) && (edge.rightDp - edge.leftDp) >= 260f
            world.actors.forEach { a ->
                val h = a.baseHeightDp * world.scaleMultiplier
                val w = h * (240f / 280f)
                val cx = a.xDp + w / 2f
                val targetY = if (canWalkEdge && edge != null && a.visible && !a.isDragging &&
                    cx in (edge.leftDp + 24f)..(edge.rightDp - 24f)
                ) {
                    -(screenHeightDp - 4f - edge.topDp)
                } else 0f
                val cur = windowOffsetById[a.id] ?: 0f
                val diff = targetY - cur
                val step = 220f * 0.033f
                windowOffsetById[a.id] = if (abs(diff) <= step) targetY else cur + if (diff > 0f) step else -step
            }

            // Салюты (плюс редкий автосалют 1 января!)
            val nowDate = LocalDateTime.now()
            if (!overlayHidden && !world.isSleeping && nowDate.monthValue == 1 && nowDate.dayOfMonth == 1 && tick % 240 == 0) {
                launchFireworkSalvo(2)
            }
            if (rockets.isNotEmpty()) {
                val nextRockets = mutableListOf<FireworkRocket>()
                for (r in rockets) {
                    val ny = r.yDp + r.vyDp * 0.033f
                    if (ny <= r.targetYDp) {
                        sparks = (sparks + createFireworkBurst(r.xDp, r.yDp, r.color)).takeLast(180)
                        SoundEffects.playFirework()
                    } else {
                        nextRockets.add(r.copy(yDp = ny))
                    }
                }
                rockets = nextRockets
            }
            if (sparks.isNotEmpty()) {
                sparks = sparks.mapNotNull { s ->
                    val na = s.ageSec + 0.033f
                    if (na >= s.maxAgeSec) null
                    else s.copy(
                        xDp = s.xDp + s.vxDp * 0.033f,
                        yDp = s.yDp + s.vyDp * 0.033f,
                        vyDp = s.vyDp + 180f * 0.033f,
                        ageSec = na
                    )
                }
            }

            // Конфетти и карточка пожелания
            if (confetti.isNotEmpty()) {
                confetti = confetti.mapNotNull { c ->
                    val na = c.ageSec + 0.033f
                    if (na >= c.maxAgeSec) null
                    else c.copy(
                        xDp = c.xDp + c.vxDp * 0.033f,
                        yDp = c.yDp + c.vyDp * 0.033f,
                        vyDp = c.vyDp + 340f * 0.033f,
                        angle = c.angle + c.spin * 0.033f,
                        ageSec = na
                    )
                }
            }
            wishCard?.let { card ->
                val na = card.ageSec + 0.033f
                wishCard = if (na >= card.maxAgeSec) null else card.copy(ageSec = na)
            }

            // Таймеры поглаживания
            if (petCooldownSec > 0f) petCooldownSec = (petCooldownSec - 0.033f).coerceAtLeast(0f)
            if (petResetTimer > 0f) {
                petResetTimer = (petResetTimer - 0.033f).coerceAtLeast(0f)
                if (petResetTimer == 0f) petFlipCount = 0
            }

            // Автоматический ночной режим (23:00 — 07:00)
            if (nightModeEnabled && tick % 150 == 0) {
                val hour = nowDate.hour
                val isNight = hour >= 23 || hour < 7
                if (isNight && !world.isSleeping && !autoSleepApplied) {
                    world = ChristmasWorldEngine.toggleSleep(world)
                    autoSleepApplied = true
                } else if (!isNight && autoSleepApplied) {
                    if (world.isSleeping) world = ChristmasWorldEngine.toggleSleep(world)
                    autoSleepApplied = false
                }
            }
        }
    }

    LaunchedEffect(world.showCountdown, awtWindow) {
        if (!world.showCountdown) {
            isOverAppWindow = false
            return@LaunchedEffect
        }
        while (true) {
            val now = LocalDateTime.now()
            if (now.monthValue == 1 && now.dayOfMonth == 1) {
                isNewYearNow = true
                countdownDays = 0L
                countdownText = "С Новым годом!"
            } else {
                isNewYearNow = false
                val target = LocalDateTime.of(now.year + 1, 1, 1, 0, 0, 0)
                val diff = Duration.between(now, target)
                val totalSec = diff.seconds.coerceAtLeast(0L)
                val days = totalSec / 86_400L
                val hours = (totalSec % 86_400L) / 3_600L
                val mins = (totalSec % 3_600L) / 60L
                val secs = totalSec % 60L
                countdownDays = days
                countdownText = String.format("%02d:%02d:%02d", hours, mins, secs)
            }
            isOverAppWindow = WindowsOverlayHelper.isForegroundAppWindow(awtWindow)
            delay(350L)
        }
    }

    LaunchedEffect(awtWindow) {
        while (true) {
            delay(30L)
            if (WindowsOverlayHelper.pollHideHotkeyPressed()) {
                overlayHidden = !overlayHidden
            }
            if (overlayHidden) {
                WindowsOverlayHelper.setClickThrough(awtWindow, true)
                showGloveCursor = false
                awtWindow.cursor = Cursor.getDefaultCursor()
                continue
            }
            fgWindowTop = WindowsOverlayHelper.getForegroundWindowTop(awtWindow, density)

            val cursor = WindowsOverlayHelper.getCursorInWindow(awtWindow)
            if (cursor == null) {
                WindowsOverlayHelper.setClickThrough(awtWindow, true)
                continue
            }
            val cx = cursor.x
            val cy = cursor.y
            cursorXDp = cx
            cursorYDp = cy
            val colW = screenWidthDp / driftHeights.size
            val colIdx = (cx / colW).toInt().coerceIn(0, driftHeights.lastIndex)
            val driftAtCursor = driftHeights[colIdx]
            val overDrift = driftAtCursor > 4f && cy >= (screenHeightDp - driftAtCursor - 18f)

            val currentGrinch = world.grinch
            val overActor = world.actors.any { actor ->
                val hiddenByGrinch = currentGrinch != null && (
                        (actor.id == CharacterKind.TREE && currentGrinch.stolenTree) ||
                                (actor.id == CharacterKind.SANTA && currentGrinch.santaLeftScreen)
                        )
                if (!actor.visible || actor.eliminatedByKrampus || hiddenByGrinch) return@any false
                val h = actor.baseHeightDp * world.scaleMultiplier
                val w = h * (240f / 280f)
                val left = actor.xDp - 8f
                val right = actor.xDp + w + 8f
                val winY = windowOffsetById[actor.id] ?: 0f
                val bottom = screenHeightDp - 4f + actor.yOffsetDp + actor.dodgeYDp + winY + 8f
                val top = bottom - h - 48f
                cx in left..right && cy in top..bottom
            }

            val overGrinch = currentGrinch != null && run {
                val h = 195f * world.scaleMultiplier
                val w = h * (240f / 280f)
                val left = currentGrinch.xDp - 8f
                val right = currentGrinch.xDp + w + 8f
                val bottom = screenHeightDp - 4f + 8f
                val top = bottom - h - 48f
                cx in left..right && cy in top..bottom
            }

            val giftSize = (70f * world.scaleMultiplier).coerceIn(44f, 96f)
            val overGift = world.giftVisible && run {
                val left = world.giftXDp - 8f
                val right = world.giftXDp + giftSize + 8f
                val bottom = screenHeightDp - 16f + world.giftYDp + 8f
                val top = bottom - giftSize - 8f
                cx in left..right && cy in top..bottom
            }

            val overDock = cx in (dockXDp - 6f)..(dockXDp + dockWidthDp + 6f) &&
                    cy in (dockYDp - 6f)..(dockYDp + dockHeightDp + 6f)

            val overCountdown = world.showCountdown &&
                    cx in (countdownXDp - 6f)..(countdownXDp + countdownWidthDp + 6f) &&
                    cy in (countdownYDp - 6f)..(countdownYDp + countdownHeightDp + 6f)

            val anyDragging = isDockDragged || isCountdownDragged || isScoopDragging ||
                    world.isGiftDragging || world.actors.any { it.isDragging }

            if (!holdingSnowball && !isScoopDragging && petCooldownSec <= 0f) {
                val hoveredActor = world.actors.firstOrNull { actor ->
                    if (!actor.visible || actor.eliminatedByKrampus || actor.isDragging) return@firstOrNull false
                    val h = actor.baseHeightDp * world.scaleMultiplier
                    val w = h * (240f / 280f)
                    val winY = windowOffsetById[actor.id] ?: 0f
                    val bottom = screenHeightDp - 4f + actor.yOffsetDp + actor.dodgeYDp + winY
                    cx in actor.xDp..(actor.xDp + w) && cy in (bottom - h)..bottom
                }
                if (hoveredActor != null) {
                    val dx = cx - lastPetX
                    if (lastPetKind == hoveredActor.id && abs(dx) >= 7f) {
                        val dir = if (dx > 0f) 1 else -1
                        if (lastPetDir != 0 && dir != lastPetDir) {
                            petFlipCount++
                            petResetTimer = 0.75f
                            if (petFlipCount >= 4) {
                                petFlipCount = 0
                                petCooldownSec = 2.6f
                                val h = hoveredActor.baseHeightDp * world.scaleMultiplier
                                val w = h * (240f / 280f)
                                val winY = windowOffsetById[hoveredActor.id] ?: 0f
                                val py = screenHeightDp - 4f + hoveredActor.yOffsetDp + hoveredActor.dodgeYDp + winY - h * 0.68f
                                spawnSparkles(hoveredActor.xDp + w / 2f, py, count = 10)
                                SoundEffects.playPetHappy()
                                snowShouts = (snowShouts + SnowballShout(
                                    text = listOf("Мур-мур!", "Щекотно!", "Спасибо!", "Уии, ещё!").random(),
                                    xDp = (hoveredActor.xDp + w / 2f).coerceIn(90f, screenWidthDp - 90f),
                                    yDp = (py - 32f).coerceAtLeast(36f),
                                    isHit = true
                                )).takeLast(5)
                            }
                        }
                        lastPetDir = dir
                        lastPetX = cx
                    } else if (lastPetKind != hoveredActor.id) {
                        lastPetKind = hoveredActor.id
                        lastPetX = cx
                        lastPetDir = 0
                        petFlipCount = 0
                    }
                }
            }

            val clickThrough = !(overActor || overGrinch || overGift || overDock ||
                    overCountdown || overDrift || holdingSnowball || anyDragging)
            WindowsOverlayHelper.setClickThrough(awtWindow, clickThrough)

            val wantGlove = !clickThrough && !overDock && !overCountdown &&
                    (overDrift || overActor || overGrinch || overGift || holdingSnowball || isScoopDragging)
            showGloveCursor = wantGlove
            awtWindow.cursor = if (wantGlove) blankCursor else Cursor.getDefaultCursor()
        }
    }

    if (!overlayHidden) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Северное сияние (в режиме погоды "Сияние")
            if (weatherMode == WeatherMode.AURORA) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawAuroraSky(totalTimeSec)
                }
            }

            // Снег
            if (world.showSnow && snowBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    snowflakes.forEach { flake ->
                        val swayX = sin(totalTimeSec * flake.swaySpeed + flake.swayPhase) * 14f
                        val xPx = ((flake.xDp + swayX) * density).roundToInt()
                        val yPx = (flake.yDp * density).roundToInt()
                        val sizePx = (flake.sizeDp * density).roundToInt().coerceAtLeast(8)
                        drawImage(
                            image = snowBitmap,
                            dstOffset = IntOffset(xPx, yPx),
                            dstSize = IntSize(sizePx, sizePx),
                            alpha = flake.alpha
                        )
                    }
                }
            }

            // Сосульки и гирлянда
            if (world.showIcicles || world.showGarland) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (world.showIcicles) drawScreenIcicles(totalTimeSec)
                    if (world.showGarland) {
                        drawScreenGarland(
                            timeSec = totalTimeSec,
                            pineconeBitmap = pineconeBitmap,
                            ornamentBitmap = ornamentBitmap,
                            candyCaneBitmap = candyCaneBitmap
                        )
                    }
                }
            }

            // Разлом Крампуса
            world.krampusEvent?.let { event ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawAbyssRift(
                        event = event,
                        screenHeightDp = screenHeightDp,
                        scaleMultiplier = world.scaleMultiplier
                    )
                }
            }

            // Подарок (клик — сюрприз с конфетти и пожеланием, перетаскивание — двигает)
            if (world.giftVisible && giftBitmap != null) {
                val giftSize = (70f * world.scaleMultiplier).coerceIn(44f, 96f)
                Image(
                    bitmap = giftBitmap,
                    contentDescription = "Подарок",
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = world.giftXDp.dp, y = (-16f + world.giftYDp).dp)
                        .size(giftSize.dp)
                        .pointerInput("giftTap") {
                            detectTapGestures(onTap = { openGiftSurprise() })
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = { world = ChristmasWorldEngine.endGiftDrag(world) },
                                onDragCancel = { world = ChristmasWorldEngine.endGiftDrag(world) },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    world = ChristmasWorldEngine.dragGiftBy(
                                        world = world,
                                        deltaX = dragAmount.x / density,
                                        deltaY = dragAmount.y / density
                                    )
                                }
                            )
                        }
                )
            }

            // Мягкое сияние вокруг ёлочки, подарка и доброго Гринча
            if (glowOrbBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val g = world.grinch
                    val treeActor = world.actors.firstOrNull {
                        it.id == CharacterKind.TREE && it.visible && !it.eliminatedByKrampus &&
                                !(g != null && g.stolenTree)
                    }
                    if (treeActor != null) {
                        val h = treeActor.baseHeightDp * world.scaleMultiplier
                        val w = h * (240f / 280f)
                        val winY = windowOffsetById[treeActor.id] ?: 0f
                        val cx = treeActor.xDp + w / 2f
                        val cy = screenHeightDp - 4f + treeActor.yOffsetDp + treeActor.dodgeYDp + winY - h * 0.55f
                        drawGlowOrbsAround(glowOrbBitmap, cx, cy, h * 0.48f, totalTimeSec, density)
                    }
                    if (world.giftVisible) {
                        val giftSize = (70f * world.scaleMultiplier).coerceIn(44f, 96f)
                        drawGlowOrbsAround(
                            glowOrbBitmap,
                            world.giftXDp + giftSize / 2f,
                            screenHeightDp - 16f + world.giftYDp - giftSize / 2f,
                            giftSize * 0.65f,
                            totalTimeSec + 1.5f,
                            density
                        )
                    }
                    if (g != null && (g.phase == GrinchPhase.RETURNING || g.calledFriends)) {
                        val gh = 195f * world.scaleMultiplier
                        val gw = gh * (240f / 280f)
                        drawGlowOrbsAround(
                            glowOrbBitmap,
                            g.xDp + gw / 2f,
                            screenHeightDp - 4f - gh * 0.55f,
                            gh * 0.45f,
                            totalTimeSec + 2.2f,
                            density
                        )
                    }
                }
            }

            // Сугробы внизу экрана
            Canvas(modifier = Modifier.fillMaxSize()) {
                val v = driftVersion
                if (v >= 0) {
                    drawSnowdrifts(driftHeights)
                }
            }

            // Мини-снеговики на сугробах
            if (miniSnowmen.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    miniSnowmen.forEach { sm ->
                        drawMiniSnowman(sm.xDp, sm.scale)
                    }
                }
            }

            // Персонажи
            val activeKrampus = world.krampusEvent
            val activeGrinch = world.grinch
            val visibleOrderedActors = world.actors
                .filter { actor ->
                    val hiddenByGrinch = activeGrinch != null && (
                            (actor.id == CharacterKind.TREE && activeGrinch.stolenTree) ||
                                    (actor.id == CharacterKind.SANTA && activeGrinch.santaLeftScreen)
                            )
                    actor.visible && !actor.eliminatedByKrampus && !hiddenByGrinch
                }
                .sortedBy { it.yOffsetDp + it.dodgeYDp + (windowOffsetById[it.id] ?: 0f) }

            visibleOrderedActors.forEach { actor ->
                val winY = windowOffsetById[actor.id] ?: 0f
                val primarySheet = getBitmap(sheetFileName(actor.id, actor.pose))
                    ?: getBitmap(sheetFileName(actor.id, ActorPose.IDLE))
                val scaledHeightDp = actor.baseHeightDp * world.scaleMultiplier
                val widthDp = scaledHeightDp * (240f / 280f)

                val isBeingCaptured = activeKrampus != null && actor.id in activeKrampus.victimIds
                val captureShrink = if (isBeingCaptured && activeKrampus != null) {
                    val p = ((activeKrampus.elapsedSec - 0.8f) / (activeKrampus.durationSec - 1.0f)).coerceIn(0f, 1f)
                    1f - 0.82f * p
                } else 1f
                val captureAlpha = if (isBeingCaptured && activeKrampus != null) {
                    val p = ((activeKrampus.elapsedSec - 1.2f) / (activeKrampus.durationSec - 1.4f)).coerceIn(0f, 1f)
                    1f - p
                } else 1f

                val snowReact = snowReactions.firstOrNull { it.kind == actor.id }
                val rDir = if (snowReact?.facingRight == true) 1f else -1f
                val shakeOffsetPx = if (snowReact?.phase == CharacterThrowPhase.HIT_STUN) {
                    sin(snowReact.ageSec * 58f) * 9f * density
                } else 0f
                val scoopP = if (snowReact?.phase == CharacterThrowPhase.SCOOPING) {
                    sin(((snowReact.ageSec - 0.42f) / 0.66f).coerceIn(0f, 1f) * PI.toFloat())
                } else 0f
                val windP = if (snowReact?.phase == CharacterThrowPhase.WINDUP) {
                    ((snowReact.ageSec - 1.08f) / 0.40f).coerceIn(0f, 1f)
                } else 0f
                val reactScaleX = when (snowReact?.phase) {
                    CharacterThrowPhase.HIT_STUN -> 1.08f
                    CharacterThrowPhase.SCOOPING -> 1f + 0.12f * scoopP
                    else -> 1f
                }
                val reactScaleY = when (snowReact?.phase) {
                    CharacterThrowPhase.HIT_STUN -> 0.92f
                    CharacterThrowPhase.SCOOPING -> 1f - 0.24f * scoopP
                    else -> 1f
                }
                val reactRotZ = when (snowReact?.phase) {
                    CharacterThrowPhase.SCOOPING -> rDir * 15f * scoopP
                    CharacterThrowPhase.WINDUP -> -rDir * 13f * windP
                    CharacterThrowPhase.FOLLOW_THROUGH -> rDir * 10f
                    else -> 0f
                }
                val reactTransY = when (snowReact?.phase) {
                    CharacterThrowPhase.SCOOPING -> 22f * density * scoopP
                    CharacterThrowPhase.WINDUP -> -8f * density * windP
                    else -> 0f
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(
                            x = actor.xDp.dp,
                            y = (-4f + actor.yOffsetDp + actor.dodgeYDp + winY).dp
                        )
                        .width(widthDp.dp)
                        .height((scaledHeightDp + 48f).dp)
                        .graphicsLayer(
                            scaleX = captureShrink * reactScaleX,
                            scaleY = captureShrink * reactScaleY,
                            alpha = captureAlpha,
                            translationX = shakeOffsetPx,
                            translationY = reactTransY,
                            rotationZ = reactRotZ
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    (snowReact?.speech ?: actor.speech)?.let { phrase ->
                        Surface(
                            color = CreamyCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, DeepInk),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = phrase,
                                color = DeepInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (primarySheet != null) {
                        Canvas(
                            modifier = Modifier
                                .width(widthDp.dp)
                                .height(scaledHeightDp.dp)
                                .pointerInput(actor.id) {
                                    detectTapGestures(
                                        onTap = {
                                            world = ChristmasWorldEngine.onCharacterTapped(world, actor.id)
                                            if (actor.id == CharacterKind.REINDEER) SoundEffects.playBell()
                                            spawnSparkles(
                                                centerXDp = actor.xDp + widthDp / 2f,
                                                centerYDp = screenHeightDp - 4f + actor.yOffsetDp + actor.dodgeYDp + winY - scaledHeightDp * 0.55f
                                            )
                                        }
                                    )
                                }
                                .pointerInput(actor.id) {
                                    detectDragGestures(
                                        onDragEnd = {
                                            world = ChristmasWorldEngine.endDrag(world, actor.id)
                                        },
                                        onDragCancel = {
                                            world = ChristmasWorldEngine.endDrag(world, actor.id)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            world = ChristmasWorldEngine.dragBy(
                                                world = world,
                                                kind = actor.id,
                                                deltaX = dragAmount.x / density,
                                                deltaY = dragAmount.y / density
                                            )
                                        }
                                    )
                                }
                        ) {
                            drawSpriteFrame(
                                bitmap = primarySheet,
                                frameIndex = frameIndex,
                                flipHorizontal = if (actor.id == CharacterKind.SANTA) actor.facingRight else !actor.facingRight
                            )
                            snowReact?.let { sr ->
                                drawCharacterSnowballEffect(
                                    reaction = sr,
                                    spriteW = size.width,
                                    spriteH = size.height
                                )
                            }
                        }
                    }
                }
            }

            // Отрисовка Гринча
            activeGrinch?.let { grinch ->
                val grinchHeightDp = 195f * world.scaleMultiplier
                val grinchWidthDp = grinchHeightDp * (240f / 280f)
                val grinchReact = snowReactions.firstOrNull { it.kind == null }
                val grDir = if (grinchReact?.facingRight == true) 1f else -1f
                val grShake = if (grinchReact?.phase == CharacterThrowPhase.HIT_STUN) sin(grinchReact.ageSec * 58f) * 9f * density else 0f
                val grScoopP = if (grinchReact?.phase == CharacterThrowPhase.SCOOPING) {
                    sin(((grinchReact.ageSec - 0.42f) / 0.66f).coerceIn(0f, 1f) * PI.toFloat())
                } else 0f
                val grWindP = if (grinchReact?.phase == CharacterThrowPhase.WINDUP) {
                    ((grinchReact.ageSec - 1.08f) / 0.40f).coerceIn(0f, 1f)
                } else 0f

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = grinch.xDp.dp, y = (-4f).dp)
                        .width(grinchWidthDp.dp)
                        .height((grinchHeightDp + 56f).dp)
                        .graphicsLayer(
                            scaleX = if (grinchReact?.phase == CharacterThrowPhase.SCOOPING) 1f + 0.1f * grScoopP else 1f,
                            scaleY = if (grinchReact?.phase == CharacterThrowPhase.SCOOPING) 1f - 0.22f * grScoopP else 1f,
                            translationX = grShake,
                            translationY = 20f * density * grScoopP,
                            rotationZ = when (grinchReact?.phase) {
                                CharacterThrowPhase.SCOOPING -> grDir * 14f * grScoopP
                                CharacterThrowPhase.WINDUP -> -grDir * 12f * grWindP
                                else -> 0f
                            }
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    (grinchReact?.speech ?: grinch.speech)?.let { phrase ->
                        Surface(
                            color = CreamyCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, DeepInk),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = phrase,
                                color = DeepInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .width(grinchWidthDp.dp)
                            .height(grinchHeightDp.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        world = ChristmasWorldEngine.callGrinchFriends(world)
                                        world.grinch?.let { g ->
                                            val gh = 195f * world.scaleMultiplier
                                            spawnSparkles(g.xDp + gh * (240f / 280f) / 2f, screenHeightDp - gh * 0.55f, count = 10)
                                        }
                                    }
                                )
                            }
                    ) {
                        drawGrinchVisual(
                            facingRight = grinch.facingRight,
                            hasLoot = grinch.stolenTree || grinch.stolenGift || grinch.stolenGarland,
                            isHappy = grinch.phase == GrinchPhase.RETURNING || grinch.calledFriends,
                            frameIndex = frameIndex,
                            timeSec = totalTimeSec,
                            getBitmap = ::getBitmap
                        )
                        grinchReact?.let { sr ->
                            drawCharacterSnowballEffect(
                                reaction = sr,
                                spriteW = size.width,
                                spriteH = size.height
                            )
                        }
                    }
                }
            }

            // Крампус поверх жертв
            world.krampusEvent?.let { event ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawKrampusHandsAndFigure(
                        event = event,
                        screenHeightDp = screenHeightDp,
                        scaleMultiplier = world.scaleMultiplier,
                        getBitmap = ::getBitmap
                    )
                }
            }

            // Искры, морозный пар и колокольчик оленя
            if (effects.isNotEmpty() || bellBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    effects.forEach { e ->
                        val bmp = if (e.isFrost) frostPuffBitmap else sparklesBitmap
                        if (bmp != null) {
                            val life = (1f - e.ageSec / e.maxAgeSec).coerceIn(0f, 1f)
                            val pxSize = (e.sizeDp * (0.7f + 0.4f * (1f - life)) * density).roundToInt().coerceAtLeast(8)
                            drawImage(
                                image = bmp,
                                dstOffset = IntOffset(
                                    (e.xDp * density).roundToInt() - pxSize / 2,
                                    (e.yDp * density).roundToInt() - pxSize / 2
                                ),
                                dstSize = IntSize(pxSize, pxSize),
                                alpha = life
                            )
                        }
                    }

                    if (bellBitmap != null) {
                        val deer = world.actors.firstOrNull {
                            it.id == CharacterKind.REINDEER && it.visible && !it.eliminatedByKrampus &&
                                    (it.speech != null || world.activeScene == ActiveScene.TREE_DEER_REUNION)
                        }
                        if (deer != null) {
                            val h = deer.baseHeightDp * world.scaleMultiplier
                            val w = h * (240f / 280f)
                            val winY = windowOffsetById[deer.id] ?: 0f
                            val jingleX = sin(totalTimeSec * 9f) * 4.dp.toPx()
                            val bellPx = (28f * world.scaleMultiplier * density).roundToInt().coerceAtLeast(16)
                            val bx = ((deer.xDp + w * 0.5f) * density + jingleX).roundToInt() - bellPx / 2
                            val by = ((screenHeightDp - 4f + deer.yOffsetDp + deer.dodgeYDp + winY - h - 18f) * density).roundToInt()
                            drawImage(
                                image = bellBitmap,
                                dstOffset = IntOffset(bx, by),
                                dstSize = IntSize(bellPx, bellPx),
                                alpha = 0.95f
                            )
                        }
                    }
                }
            }

            // Новогодняя снегоуборочная машинка
            snowplowXDp?.let { plowX ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawFestiveSnowplow(
                        xDp = plowX,
                        scaleMultiplier = world.scaleMultiplier.coerceIn(0.75f, 1.15f),
                        collectedRatio = snowplowCollected,
                        timeSec = totalTimeSec
                    )
                }
            }

            if (world.showCountdown && countdownText.isNotEmpty()) {
                NewYearCountdownWidget(
                    days = countdownDays,
                    timeText = countdownText,
                    isNewYear = isNewYearNow,
                    overWindow = isOverAppWindow,
                    timeSec = totalTimeSec,
                    xDp = countdownXDp,
                    yDp = countdownYDp,
                    onDrag = { dxPx, dyPx ->
                        countdownXDp = (countdownXDp + dxPx / density)
                            .coerceIn(8f, (screenWidthDp - countdownWidthDp - 8f).coerceAtLeast(8f))
                        countdownYDp = (countdownYDp + dyPx / density)
                            .coerceIn(8f, (screenHeightDp - countdownHeightDp - 8f).coerceAtLeast(8f))
                    },
                    onDragStateChange = { isCountdownDragged = it },
                    onSizeMeasured = { wPx, hPx ->
                        countdownWidthDp = wPx / density
                        countdownHeightDp = hPx / density
                        countdownXDp = countdownXDp.coerceIn(8f, (screenWidthDp - countdownWidthDp - 8f).coerceAtLeast(8f))
                        countdownYDp = countdownYDp.coerceIn(8f, (screenHeightDp - countdownHeightDp - 8f).coerceAtLeast(8f))
                    }
                )
            }

            // Зона захвата сугробов рукой (клик — взять снежок или поставить снеговика, потянуть — скатать и кинуть!)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(64.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { pos ->
                                val xDp = pos.x / density
                                if (holdingSnowball && holdingSnowballRadius >= 22f) {
                                    addMiniSnowman(xDp, 1.05f)
                                    holdingSnowball = false
                                    holdingSnowballRadius = 14f
                                } else {
                                    val colW = screenWidthDp / driftHeights.size
                                    val col = (xDp / colW).toInt().coerceIn(0, driftHeights.lastIndex)
                                    if (driftHeights[col] > 4f) {
                                        scoopSnowAt(xDp)
                                    }
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val xDp = start.x / density
                                val colW = screenWidthDp / driftHeights.size
                                val col = (xDp / colW).toInt().coerceIn(0, driftHeights.lastIndex)
                                if (driftHeights[col] > 4f) {
                                    isScoopDragging = true
                                    dragVelX = 0f
                                    dragVelY = -360f
                                    holdingSnowballRadius = 14f
                                    scoopSnowAt(xDp)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                if (isScoopDragging) {
                                    change.consume()
                                    val vx = (dragAmount.x / density) * 28f
                                    val vy = (dragAmount.y / density) * 28f
                                    dragVelX = dragVelX * 0.6f + vx * 0.4f
                                    dragVelY = dragVelY * 0.6f + vy * 0.4f
                                    if (cursorYDp >= screenHeightDp - 90f) {
                                        holdingSnowballRadius = (holdingSnowballRadius + abs(dragAmount.x / density) * 0.045f).coerceAtMost(28f)
                                    }
                                }
                            },
                            onDragEnd = {
                                if (isScoopDragging) {
                                    isScoopDragging = false
                                    holdingSnowball = false
                                    val launchVx = dragVelX.coerceIn(-760f, 760f)
                                    val launchVy = dragVelY.coerceIn(-860f, -220f)
                                    snowballs = (snowballs + SnowballProjectile(
                                        xDp = cursorXDp,
                                        yDp = cursorYDp,
                                        vxDp = launchVx,
                                        vyDp = launchVy,
                                        radiusDp = holdingSnowballRadius
                                    )).takeLast(12)
                                    holdingSnowballRadius = 14f
                                }
                            },
                            onDragCancel = {
                                isScoopDragging = false
                                holdingSnowball = false
                                holdingSnowballRadius = 14f
                            }
                        )
                    }
            )

            // Если в руке снежок — клик запускает видимый снежок по дуге в точку клика!
            if (holdingSnowball && !isScoopDragging) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { pos ->
                                    val tx = pos.x / density
                                    val ty = pos.y / density
                                    val throwRadius = holdingSnowballRadius
                                    holdingSnowball = false
                                    holdingSnowballRadius = 14f

                                    val sx = (screenWidthDp * 0.5f).coerceIn(tx - 190f, tx + 190f)
                                    val sy = screenHeightDp - 24f
                                    val dx = tx - sx
                                    val dy = ty - sy
                                    val dist = sqrt(dx * dx + dy * dy)
                                    val flightTime = (dist / 980f).coerceIn(0.24f, 0.42f)
                                    val vx = dx / flightTime
                                    val vy = (dy - 0.5f * 620f * flightTime * flightTime) / flightTime

                                    snowballs = (snowballs + SnowballProjectile(
                                        xDp = sx,
                                        yDp = sy,
                                        vxDp = vx,
                                        vyDp = vy,
                                        radiusDp = throwRadius
                                    )).takeLast(12)
                                }
                            )
                        }
                )
            }

            // Летящие снежки + ответные кляксы на стекле экрана
            if (snowballs.isNotEmpty() || screenSplats.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    snowballs.forEach { b ->
                        val cx = b.xDp.dp.toPx()
                        val cy = b.yDp.dp.toPx()
                        val r = b.radiusDp.dp.toPx()
                        drawCircle(color = Color(0xFFFAF8F4), radius = r, center = Offset(cx, cy))
                        drawCircle(color = DeepInk.copy(alpha = 0.72f), radius = r, center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                        drawCircle(color = Color(0xFFDCEEF8), radius = r * 0.45f, center = Offset(cx + r * 0.25f, cy + r * 0.25f))
                    }
                    screenSplats.forEach { s ->
                        drawScreenSnowSplat(s)
                    }
                }
            }

            // Салюты, конфетти и карточка пожелания
            if (rockets.isNotEmpty() || sparks.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawFireworksOverlay(rockets, sparks)
                }
            }
            if (confetti.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawConfettiOverlay(confetti)
                }
            }

            wishCard?.let { card ->
                val life = (1f - card.ageSec / card.maxAgeSec).coerceIn(0f, 1f)
                Surface(
                    color = CreamyCard,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(2.dp, StarlightGold),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 74.dp)
                        .graphicsLayer(alpha = (life * 1.6f).coerceIn(0f, 1f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = card.text,
                            color = DeepInk,
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        card.bonusText?.let { bonus ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = bonus,
                                color = CrimsonRibbon,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Восторженные (или шутливые) крики при ответном броске и поглаживании
            snowShouts.forEach { sh ->
                val life = (1f - sh.ageSec / sh.maxAgeSec).coerceIn(0f, 1f)
                val pop = (1f + 0.14f * sin((sh.ageSec / 0.22f).coerceIn(0f, 1f) * PI.toFloat()))
                Surface(
                    color = if (sh.isHit) StarlightGold else CreamyCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, if (sh.isHit) CrimsonRibbon else DeepInk),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (sh.xDp - 78f).dp, y = sh.yDp.dp)
                        .graphicsLayer(
                            scaleX = pop,
                            scaleY = pop,
                            alpha = (life * 1.4f).coerceIn(0f, 1f)
                        )
                ) {
                    Text(
                        text = sh.text,
                        color = DeepInk,
                        fontSize = if (sh.isHit) 13.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            // Белая перчатка-курсор поверх всего
            if (showGloveCursor && cursorXDp >= 0f && cursorYDp >= 0f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gloveShakeX = if (gloveShakeSec > 0f) sin(totalTimeSec * 72f) * 8f else 0f
                    drawCartoonGloveCursor(
                        tipXDp = cursorXDp + gloveShakeX,
                        tipYDp = cursorYDp,
                        holdingSnowball = holdingSnowball,
                        snowballRadiusDp = holdingSnowballRadius
                    )
                }
            }

            StorybookControlDock(
                world = world,
                collapsed = dockCollapsed,
                dockXDp = dockXDp,
                dockYDp = dockYDp,
                weatherMode = weatherMode,
                soundEnabled = soundEnabled,
                nightModeEnabled = nightModeEnabled,
                walkOnWindows = walkOnWindows,
                playerScore = playerScore,
                charsScore = charsScore,
                bestStreak = bestStreak,
                onDragDock = { dxPx, dyPx ->
                    dockXDp = (dockXDp + dxPx / density)
                        .coerceIn(8f, (screenWidthDp - dockWidthDp - 8f).coerceAtLeast(8f))
                    dockYDp = (dockYDp + dyPx / density)
                        .coerceIn(8f, (screenHeightDp - dockHeightDp - 8f).coerceAtLeast(8f))
                },
                onDockDragStateChange = { isDockDragged = it },
                onSizeMeasured = { wPx, hPx ->
                    dockWidthDp = wPx / density
                    dockHeightDp = hPx / density
                    dockXDp = dockXDp.coerceIn(8f, (screenWidthDp - dockWidthDp - 8f).coerceAtLeast(8f))
                    dockYDp = dockYDp.coerceIn(8f, (screenHeightDp - dockHeightDp - 8f).coerceAtLeast(8f))
                },
                onToggleCollapse = { dockCollapsed = !dockCollapsed },
                onToggleActor = { world = ChristmasWorldEngine.toggleActorVisibility(world, it) },
                onTogglePause = { world = ChristmasWorldEngine.togglePause(world) },
                onToggleSleep = { world = ChristmasWorldEngine.toggleSleep(world) },
                onToggleSnow = { world = ChristmasWorldEngine.toggleSnow(world) },
                onToggleGarland = { world = ChristmasWorldEngine.toggleGarland(world) },
                onToggleIcicles = { world = ChristmasWorldEngine.toggleIcicles(world) },
                onToggleGift = {
                    val willShow = !world.giftVisible
                    world = ChristmasWorldEngine.toggleGift(world)
                    if (willShow) {
                        spawnSparkles(world.giftXDp + 35f, screenHeightDp - 48f + world.giftYDp, count = 9)
                    }
                },
                onScaleChange = { newScale ->
                    world = ChristmasWorldEngine.setScaleMultiplier(world, newScale)
                },
                onTriggerScene = { world = ChristmasWorldEngine.triggerScene(world, it) },
                onStopScene = { world = ChristmasWorldEngine.stopScene(world) },
                onToggleAutoScenes = { world = ChristmasWorldEngine.toggleAutoScenes(world) },
                onCallGrinch = {
                    world = ChristmasWorldEngine.callGrinchFriends(world)
                    world.grinch?.let { g ->
                        val gh = 195f * world.scaleMultiplier
                        spawnSparkles(g.xDp + gh * (240f / 280f) / 2f, screenHeightDp - gh * 0.55f, count = 10)
                    }
                },
                onSendSantaAway = { world = ChristmasWorldEngine.sendSantaAwayForGrinch(world) },
                onToggleCountdown = { world = ChristmasWorldEngine.toggleCountdown(world) },
                onCycleWeather = {
                    val all = WeatherMode.values()
                    weatherMode = all[(all.indexOf(weatherMode) + 1) % all.size]
                },
                onLaunchFireworks = { launchFireworkSalvo(4) },
                onSummonPlow = { summonSnowplow() },
                onToggleSound = { soundEnabled = !soundEnabled },
                onToggleNightMode = { nightModeEnabled = !nightModeEnabled },
                onToggleWalkOnWindows = { walkOnWindows = !walkOnWindows },
                onBuildMiniSnowman = {
                    val x = (world.giftXDp + 90f).coerceIn(60f, screenWidthDp - 60f)
                    addMiniSnowman(x, 1f)
                },
                onHideOverlay = { overlayHidden = true },
                onExit = onExit
            )
        }
    }
}

@Composable
private fun StorybookControlDock(
    world: WorldState,
    collapsed: Boolean,
    dockXDp: Float,
    dockYDp: Float,
    weatherMode: WeatherMode,
    soundEnabled: Boolean,
    nightModeEnabled: Boolean,
    walkOnWindows: Boolean,
    playerScore: Int,
    charsScore: Int,
    bestStreak: Int,
    onDragDock: (Float, Float) -> Unit,
    onDockDragStateChange: (Boolean) -> Unit,
    onSizeMeasured: (Int, Int) -> Unit,
    onToggleCollapse: () -> Unit,
    onToggleActor: (CharacterKind) -> Unit,
    onTogglePause: () -> Unit,
    onToggleSleep: () -> Unit,
    onToggleSnow: () -> Unit,
    onToggleGarland: () -> Unit,
    onToggleIcicles: () -> Unit,
    onToggleGift: () -> Unit,
    onScaleChange: (Float) -> Unit,
    onTriggerScene: (ActiveScene) -> Unit,
    onStopScene: () -> Unit,
    onToggleAutoScenes: () -> Unit,
    onCallGrinch: () -> Unit,
    onSendSantaAway: () -> Unit,
    onToggleCountdown: () -> Unit,
    onCycleWeather: () -> Unit,
    onLaunchFireworks: () -> Unit,
    onSummonPlow: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleWalkOnWindows: () -> Unit,
    onBuildMiniSnowman: () -> Unit,
    onHideOverlay: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        color = CreamyCard,
        shape = RoundedCornerShape(if (collapsed) 22.dp else 18.dp),
        border = BorderStroke(1.5.dp, DeepInk),
        shadowElevation = 10.dp,
        modifier = Modifier
            .offset(x = dockXDp.dp, y = dockYDp.dp)
            .onSizeChanged { onSizeMeasured(it.width, it.height) }
            .widthIn(min = if (collapsed) 220.dp else 365.dp, max = 425.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WarmParchment)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { onDockDragStateChange(true) },
                            onDragEnd = { onDockDragStateChange(false) },
                            onDragCancel = { onDockDragStateChange(false) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDragDock(dragAmount.x, dragAmount.y)
                            }
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(CrimsonRibbon)
                    )
                    Text(
                        text = "Christmas Magic",
                        color = DeepInk,
                        fontFamily = FontFamily.Serif,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderButton(
                        label = if (collapsed) "Открыть" else "Свернуть",
                        bg = CreamyCard,
                        fg = DeepInk,
                        borderColor = DeepInk.copy(alpha = 0.35f),
                        onClick = onToggleCollapse
                    )
                    HeaderButton(
                        label = "×",
                        bg = CrimsonRibbon,
                        fg = Color.White,
                        borderColor = CrimsonRibbon,
                        onClick = onExit
                    )
                }
            }

            if (!collapsed) {
                HorizontalDivider(thickness = 1.dp, color = CardDivider)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Блок 1: Персонажи
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        val aliveCount = world.actors.count { it.visible && !it.eliminatedByKrampus }
                        val winner = world.krampusWinner
                        val grinch = world.grinch
                        val caption = when {
                            world.activeScene == ActiveScene.KRAMPUS_ABYSS && winner != null ->
                                "ПЕРСОНАЖИ · ПОБЕДИТЕЛЬ: ${winner.displayName.uppercase()}"
                            world.activeScene == ActiveScene.KRAMPUS_ABYSS ->
                                "ПЕРСОНАЖИ · ОСТАЛОСЬ В ИГРЕ: $aliveCount"
                            world.activeScene == ActiveScene.GRINCH_THEFT && grinch != null ->
                                "ПЕРСОНАЖИ · СЦЕНА С ГРИНЧЕМ"
                            else -> "ПЕРСОНАЖИ"
                        }
                        SectionCaption(caption)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            world.actors.forEach { actor ->
                                val dotColor = when (actor.id) {
                                    CharacterKind.SANTA -> CrimsonRibbon
                                    CharacterKind.SNOWMAN -> StarlightGold
                                    CharacterKind.TREE -> PineLeaf
                                    CharacterKind.REINDEER -> CozyGinger
                                }
                                val statusText = when {
                                    actor.eliminatedByKrampus -> "выбыл"
                                    grinch != null && actor.id == CharacterKind.TREE && grinch.stolenTree -> "у Гринча"
                                    grinch != null && actor.id == CharacterKind.SANTA && grinch.santaLeftScreen -> "ушёл"
                                    else -> null
                                }
                                val unavailable = statusText != null
                                CharacterPill(
                                    label = actor.id.displayName,
                                    active = actor.visible && !unavailable,
                                    statusText = statusText,
                                    dotColor = dotColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (!unavailable) {
                                            onToggleActor(actor.id)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Если активен Гринч — показываем 2 условия возврата
                    val grinchState = world.grinch
                    if (world.activeScene == ActiveScene.GRINCH_THEFT && grinchState != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarmParchment.copy(alpha = 0.7f))
                                .padding(9.dp)
                        ) {
                            SectionCaption("ВОЗВРАТ ВЕЩЕЙ (ДОСТАТОЧНО ОДНОГО)")
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ActionPill(
                                    label = if (grinchState.calledFriends) "1. Дружат ✓" else "1. Позвать Гринча",
                                    active = grinchState.calledFriends,
                                    activeBg = PineLeaf,
                                    activeFg = Color.White,
                                    modifier = Modifier.weight(1f),
                                    onClick = onCallGrinch
                                )
                                ActionPill(
                                    label = when {
                                        grinchState.santaLeftScreen -> "2. Санта ушёл ✓"
                                        grinchState.santaWalkingOut -> "2. Уходит..."
                                        else -> "2. Увести Санту"
                                    },
                                    active = grinchState.santaLeftScreen || grinchState.santaWalkingOut,
                                    activeBg = PineLeaf,
                                    activeFg = Color.White,
                                    modifier = Modifier.weight(1f),
                                    onClick = onSendSantaAway
                                )
                            }
                        }
                    }

                    // Блок 2: Поведение
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SectionCaption("ПОВЕДЕНИЕ")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = if (world.isPaused) "На месте" else "Гуляют",
                                active = !world.isPaused,
                                activeBg = WarmParchment,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(1f),
                                onClick = onTogglePause
                            )
                            ActionPill(
                                label = if (world.isSleeping) "Разбудить" else "Спать",
                                active = world.isSleeping,
                                activeBg = DeepInk,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleSleep
                            )
                            ActionPill(
                                label = "Подарок",
                                active = world.giftVisible,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleGift
                            )
                        }
                    }

                    // Блок 3: Украшения экрана
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SectionCaption("УКРАШЕНИЯ ЭКРАНА")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = "Снег",
                                active = world.showSnow,
                                activeBg = StarlightGold,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleSnow
                            )
                            ActionPill(
                                label = "Гирлянда",
                                active = world.showGarland,
                                activeBg = CrimsonRibbon,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleGarland
                            )
                            ActionPill(
                                label = "Сосульки",
                                active = world.showIcicles,
                                activeBg = IceBlue,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleIcicles
                            )
                            ActionPill(
                                label = "До НГ",
                                active = world.showCountdown,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = onToggleCountdown
                            )
                        }
                    }

                    // Размер
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoftCreamChip)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Размер",
                            color = MutedInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = world.scaleMultiplier,
                            onValueChange = onScaleChange,
                            valueRange = 0.6f..1.3f,
                            colors = SliderDefaults.colors(
                                thumbColor = CrimsonRibbon,
                                activeTrackColor = CrimsonRibbon,
                                inactiveTrackColor = CardDivider
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                        )
                        Text(
                            text = "${(world.scaleMultiplier * 100).roundToInt()}%",
                            color = DeepInk,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Блок 4: Сценки
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SectionCaption("СЦЕНКИ")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = "Встреча",
                                active = world.activeScene == ActiveScene.SANTA_SNOWMAN_MEETING,
                                activeBg = StarlightGold,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerScene(ActiveScene.SANTA_SNOWMAN_MEETING) }
                            )
                            ActionPill(
                                label = "Ёлка и олень",
                                active = world.activeScene == ActiveScene.TREE_DEER_REUNION,
                                activeBg = StarlightGold,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(1.1f),
                                onClick = { onTriggerScene(ActiveScene.TREE_DEER_REUNION) }
                            )
                            ActionPill(
                                label = "Ура!",
                                active = world.activeScene == ActiveScene.GIFT_DROP,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                modifier = Modifier.weight(0.75f),
                                onClick = { onTriggerScene(ActiveScene.GIFT_DROP) }
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = if (world.activeScene == ActiveScene.KRAMPUS_ABYSS) "Крампус! ✓" else "Крампус!",
                                active = world.activeScene == ActiveScene.KRAMPUS_ABYSS,
                                activeBg = AbyssViolet,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerScene(ActiveScene.KRAMPUS_ABYSS) }
                            )
                            ActionPill(
                                label = if (world.activeScene == ActiveScene.GRINCH_THEFT) "Гринч! ✓" else "Гринч!",
                                active = world.activeScene == ActiveScene.GRINCH_THEFT,
                                activeBg = GrinchGreen,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1f),
                                onClick = { onTriggerScene(ActiveScene.GRINCH_THEFT) }
                            )
                            ActionPill(
                                label = if (world.autoScenesEnabled) "Авто ✓" else "Авто",
                                active = world.autoScenesEnabled,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                modifier = Modifier.weight(0.75f),
                                onClick = onToggleAutoScenes
                            )
                            if (world.activeScene != ActiveScene.NONE) {
                                ActionPill(
                                    label = "Стоп",
                                    active = true,
                                    activeBg = CrimsonRibbon,
                                    activeFg = Color.White,
                                    modifier = Modifier.weight(0.7f),
                                    onClick = onStopScene
                                )
                            }
                        }
                    }

                    // Блок 5: Праздник и удобства
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SectionCaption("СНЕЖКИ · ТЫ: $playerScore · ГЕРОИ: $charsScore · РЕКОРД: $bestStreak")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = weatherMode.label,
                                active = weatherMode != WeatherMode.CALM,
                                activeBg = if (weatherMode == WeatherMode.AURORA) PineLeaf else IceBlue,
                                activeFg = if (weatherMode == WeatherMode.AURORA) Color.White else DeepInk,
                                modifier = Modifier.weight(1.25f),
                                onClick = onCycleWeather
                            )
                            ActionPill(
                                label = "Салют!",
                                active = true,
                                activeBg = StarlightGold,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(0.9f),
                                onClick = onLaunchFireworks
                            )
                            ActionPill(
                                label = "Машинка",
                                active = false,
                                activeBg = WarmParchment,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(0.95f),
                                onClick = onSummonPlow
                            )
                            ActionPill(
                                label = if (soundEnabled) "Звук ✓" else "Без звука",
                                active = soundEnabled,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                modifier = Modifier.weight(0.95f),
                                onClick = onToggleSound
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = if (walkOnWindows) "По окнам ✓" else "По окнам",
                                active = walkOnWindows,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                modifier = Modifier.weight(1.1f),
                                onClick = onToggleWalkOnWindows
                            )
                            ActionPill(
                                label = if (nightModeEnabled) "Ночь ✓" else "Ночь",
                                active = nightModeEnabled,
                                activeBg = DeepInk,
                                activeFg = Color.White,
                                modifier = Modifier.weight(0.85f),
                                onClick = onToggleNightMode
                            )
                            ActionPill(
                                label = "Снеговик",
                                active = false,
                                activeBg = WarmParchment,
                                activeFg = DeepInk,
                                modifier = Modifier.weight(0.95f),
                                onClick = onBuildMiniSnowman
                            )
                            ActionPill(
                                label = "Скрыть",
                                active = false,
                                activeBg = CrimsonRibbon,
                                activeFg = Color.White,
                                modifier = Modifier.weight(0.8f),
                                onClick = onHideOverlay
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NewYearCountdownWidget(
    days: Long,
    timeText: String,
    isNewYear: Boolean,
    overWindow: Boolean,
    timeSec: Float,
    xDp: Float,
    yDp: Float,
    onDrag: (Float, Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    onSizeMeasured: (Int, Int) -> Unit
) {
    val overlayBlend by animateFloatAsState(targetValue = if (overWindow) 1f else 0f)
    val frameAlpha = 1f - overlayBlend

    Box(
        modifier = Modifier
            .offset(x = xDp.dp, y = yDp.dp)
            .onSizeChanged { onSizeMeasured(it.width, it.height) }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStateChange(true) },
                    onDragEnd = { onDragStateChange(false) },
                    onDragCancel = { onDragStateChange(false) },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                )
            }
    ) {
        Surface(
            color = if (overWindow) {
                Color(0xFF1D2C1B).copy(alpha = 0.24f)
            } else {
                Color(0xFF2B4D26).copy(alpha = 0.94f)
            },
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                width = if (overWindow) 1.dp else 2.dp,
                color = StarlightGold.copy(alpha = if (overWindow) 0.28f else 0.92f)
            ),
            shadowElevation = if (overWindow) 0.dp else 8.dp
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(
                    horizontal = if (overWindow) 12.dp else 14.dp,
                    vertical = if (overWindow) 8.dp else 10.dp
                )
            ) {
                if (frameAlpha > 0.35f) {
                    Canvas(
                        modifier = Modifier
                            .size(width = 42.dp, height = 54.dp)
                            .graphicsLayer(alpha = frameAlpha)
                    ) {
                        drawMiniCountdownTree(timeSec)
                    }
                } else {
                    Canvas(modifier = Modifier.size(34.dp)) {
                        drawMiniFirework(timeSec, phaseOffset = 0f)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!isNewYear && frameAlpha > 0.35f) {
                        Text(
                            text = "ДО НОВОГО ГОДА",
                            color = WarmParchment.copy(alpha = frameAlpha),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!isNewYear) {
                            Text(
                                text = "$days дн.",
                                color = StarlightGold.copy(alpha = if (overWindow) 0.80f else 1f),
                                fontFamily = FontFamily.Serif,
                                fontSize = if (overWindow) 20.sp else 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = timeText,
                            color = if (overWindow) {
                                Color.White.copy(alpha = 0.82f)
                            } else {
                                CreamyCard
                            },
                            fontFamily = if (isNewYear) FontFamily.Serif else FontFamily.Monospace,
                            fontSize = if (overWindow) 20.sp else 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (overWindow || isNewYear) {
                    Canvas(modifier = Modifier.size(34.dp)) {
                        drawMiniFirework(timeSec, phaseOffset = 1.7f)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMiniCountdownTree(timeSec: Float) {
    val cx = size.width / 2f
    val bottom = size.height - 4.dp.toPx()

    drawRect(
        color = CozyGinger,
        topLeft = Offset(cx - 4.dp.toPx(), bottom - 9.dp.toPx()),
        size = Size(8.dp.toPx(), 9.dp.toPx())
    )

    val layers = listOf(
        Triple(bottom - 7.dp.toPx(), bottom - 24.dp.toPx(), 19.dp.toPx()),
        Triple(bottom - 18.dp.toPx(), bottom - 34.dp.toPx(), 15.dp.toPx()),
        Triple(bottom - 28.dp.toPx(), bottom - 44.dp.toPx(), 11.dp.toPx())
    )
    layers.forEach { (baseY, topY, halfW) ->
        val path = Path().apply {
            moveTo(cx, topY)
            lineTo(cx - halfW, baseY)
            lineTo(cx + halfW, baseY)
            close()
        }
        drawPath(path, color = PineLeaf)
        drawPath(path, color = DeepInk, style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round))
    }

    val twinkle = 0.55f + 0.45f * sin(timeSec * 3.2f)
    drawCircle(color = StarlightGold.copy(alpha = 0.4f * twinkle), radius = 6.dp.toPx(), center = Offset(cx, bottom - 46.dp.toPx()))
    drawCircle(color = StarlightGold, radius = 3.2.dp.toPx(), center = Offset(cx, bottom - 46.dp.toPx()))
    drawCircle(color = CrimsonRibbon.copy(alpha = 0.9f), radius = 2.dp.toPx(), center = Offset(cx - 6.dp.toPx(), bottom - 15.dp.toPx()))
    drawCircle(color = IceBlue.copy(alpha = 0.9f), radius = 2.dp.toPx(), center = Offset(cx + 5.dp.toPx(), bottom - 24.dp.toPx()))
    drawCircle(color = StarlightGold.copy(alpha = twinkle), radius = 1.8.dp.toPx(), center = Offset(cx - 3.dp.toPx(), bottom - 32.dp.toPx()))
}

private fun DrawScope.drawMiniFirework(timeSec: Float, phaseOffset: Float) {
    val cycle = ((timeSec * 0.85f + phaseOffset) % 1.4f)
    val p = (cycle / 1.4f).coerceIn(0f, 1f)
    val fade = (1f - p).coerceIn(0f, 1f)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val maxR = size.minDimension * 0.46f
    val colors = listOf(StarlightGold, CrimsonRibbon, IceBlue, CreamyCard)

    for (i in 0 until 8) {
        val angle = (i * 2.0 * PI / 8.0)
        val rStart = maxR * p * 0.35f
        val rEnd = maxR * (0.2f + p * 0.8f)
        val sx = cx + cos(angle).toFloat() * rStart
        val sy = cy + sin(angle).toFloat() * rStart
        val ex = cx + cos(angle).toFloat() * rEnd
        val ey = cy + sin(angle).toFloat() * rEnd
        val col = colors[i % colors.size].copy(alpha = 0.85f * fade)
        drawLine(
            color = col,
            start = Offset(sx, sy),
            end = Offset(ex, ey),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = CreamyCard.copy(alpha = 0.75f * fade),
            radius = 1.4.dp.toPx(),
            center = Offset(ex, ey)
        )
    }
}

@Composable
private fun SectionCaption(title: String) {
    Text(
        text = title,
        color = MutedInk,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun HeaderButton(
    label: String,
    bg: Color,
    fg: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun CharacterPill(
    label: String,
    active: Boolean,
    statusText: String?,
    dotColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isMarked = statusText != null
    Surface(
        color = when {
            isMarked -> Color(0xFFF6E4E4)
            active -> DeepInk
            else -> SoftCreamChip
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            when {
                isMarked -> CrimsonRibbon.copy(alpha = 0.65f)
                active -> DeepInk
                else -> CardDivider
            }
        ),
        modifier = modifier.clickable(enabled = !isMarked, onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isMarked -> CrimsonRibbon
                                active -> dotColor
                                else -> CardDivider
                            }
                        )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    color = when {
                        isMarked -> CrimsonRibbon
                        active -> Color.White
                        else -> MutedInk
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            if (statusText != null) {
                Text(
                    text = statusText,
                    color = CrimsonRibbon,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    active: Boolean,
    activeBg: Color,
    activeFg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) activeBg else SoftCreamChip,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) DeepInk.copy(alpha = 0.7f) else CardDivider),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                color = if (active) activeFg else MutedInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun DrawScope.drawStripOrPortrait(
    bitmap: ImageBitmap,
    frameIndex: Int,
    topLeftX: Float,
    topLeftY: Float,
    drawWidthPx: Float,
    drawHeightPx: Float,
    flipHorizontal: Boolean = false,
    alpha: Float = 1f
) {
    val frameCount = if (bitmap.width >= 720) 4 else 1
    val frameW = (bitmap.width / frameCount).coerceAtLeast(1)
    val frameH = bitmap.height.coerceAtLeast(1)
    val safeFrame = ((frameIndex % frameCount) + frameCount) % frameCount

    val drawBlock: DrawScope.() -> Unit = {
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(safeFrame * frameW, 0),
            srcSize = IntSize(frameW, frameH),
            dstOffset = IntOffset(topLeftX.roundToInt(), topLeftY.roundToInt()),
            dstSize = IntSize(
                drawWidthPx.roundToInt().coerceAtLeast(1),
                drawHeightPx.roundToInt().coerceAtLeast(1)
            ),
            alpha = alpha
        )
    }

    if (flipHorizontal) {
        scale(
            scaleX = -1f,
            scaleY = 1f,
            pivot = Offset(topLeftX + drawWidthPx / 2f, topLeftY + drawHeightPx / 2f)
        ) {
            drawBlock()
        }
    } else {
        drawBlock()
    }
}

private fun DrawScope.drawGrinchVisual(
    facingRight: Boolean,
    hasLoot: Boolean,
    isHappy: Boolean,
    frameIndex: Int,
    timeSec: Float,
    getBitmap: (String) -> ImageBitmap?
) {
    val sprite = if (isHappy) {
        getBitmap("grinch_celebrate_4x.png") ?: getBitmap("grinch_512.png")
    } else {
        getBitmap("grinch_walk_4x.png") ?: getBitmap("grinch_512.png")
    }

    if (sprite != null) {
        drawStripOrPortrait(
            bitmap = sprite,
            frameIndex = frameIndex,
            topLeftX = 0f,
            topLeftY = 0f,
            drawWidthPx = size.width,
            drawHeightPx = size.height,
            flipHorizontal = !isHappy && !facingRight
        )
        return
    }

    val s = size.height / 280f
    val bob = when (frameIndex % 4) {
        1 -> -4f * s
        2 -> -6f * s
        3 -> -2f * s
        else -> 0f
    }

    val drawBody: DrawScope.() -> Unit = {
        val cx = size.width / 2f
        val baseY = size.height - 14f * s + bob

        if (hasLoot) {
            drawOval(
                color = CozyGinger,
                topLeft = Offset(cx - 72f * s, baseY - 122f * s),
                size = Size(58f * s, 72f * s)
            )
            drawOval(
                color = DeepInk,
                topLeft = Offset(cx - 72f * s, baseY - 122f * s),
                size = Size(58f * s, 72f * s),
                style = Stroke(width = 2.6f * s)
            )
            val peekTree = Path().apply {
                moveTo(cx - 46f * s, baseY - 142f * s)
                lineTo(cx - 60f * s, baseY - 116f * s)
                lineTo(cx - 32f * s, baseY - 116f * s)
                close()
            }
            drawPath(peekTree, color = PineLeaf)
            drawPath(peekTree, color = DeepInk, style = Stroke(width = 2f * s, join = StrokeJoin.Round))
        }

        drawOval(
            color = GrinchGreen,
            topLeft = Offset(cx - 26f * s, baseY - 20f * s),
            size = Size(22f * s, 14f * s)
        )
        drawOval(
            color = GrinchGreen,
            topLeft = Offset(cx + 4f * s, baseY - 20f * s),
            size = Size(22f * s, 14f * s)
        )

        drawOval(
            color = GrinchGreen,
            topLeft = Offset(cx - 36f * s, baseY - 118f * s),
            size = Size(72f * s, 102f * s)
        )
        drawOval(
            color = DeepInk,
            topLeft = Offset(cx - 36f * s, baseY - 118f * s),
            size = Size(72f * s, 102f * s),
            style = Stroke(width = 2.8f * s)
        )
        drawOval(
            color = GrinchLightGreen,
            topLeft = Offset(cx - 22f * s, baseY - 96f * s),
            size = Size(44f * s, 64f * s)
        )

        if (isHappy) {
            val pulse = 1f + 0.14f * sin(timeSec * 5f)
            val hx = cx
            val hy = baseY - 72f * s
            val hr = 9f * s * pulse
            drawCircle(color = CrimsonRibbon, radius = hr * 0.65f, center = Offset(hx - hr * 0.45f, hy - hr * 0.2f))
            drawCircle(color = CrimsonRibbon, radius = hr * 0.65f, center = Offset(hx + hr * 0.45f, hy - hr * 0.2f))
            val heartTip = Path().apply {
                moveTo(hx - hr * 1.05f, hy)
                lineTo(hx, hy + hr * 1.15f)
                lineTo(hx + hr * 1.05f, hy)
                close()
            }
            drawPath(heartTip, color = CrimsonRibbon)
        }

        drawOval(
            color = CrimsonRibbon,
            topLeft = Offset(cx - 26f * s, baseY - 122f * s),
            size = Size(52f * s, 14f * s)
        )
        drawOval(
            color = DeepInk,
            topLeft = Offset(cx - 26f * s, baseY - 122f * s),
            size = Size(52f * s, 14f * s),
            style = Stroke(width = 2.2f * s)
        )

        val headCy = baseY - 154f * s
        drawOval(
            color = GrinchGreen,
            topLeft = Offset(cx - 30f * s, headCy - 34f * s),
            size = Size(60f * s, 68f * s)
        )
        drawOval(
            color = DeepInk,
            topLeft = Offset(cx - 30f * s, headCy - 34f * s),
            size = Size(60f * s, 68f * s),
            style = Stroke(width = 2.8f * s)
        )

        val hat = Path().apply {
            moveTo(cx - 24f * s, headCy - 26f * s)
            lineTo(cx + 8f * s, headCy - 66f * s)
            lineTo(cx + 28f * s, headCy - 26f * s)
            close()
        }
        drawPath(hat, color = CrimsonRibbon)
        drawPath(hat, color = DeepInk, style = Stroke(width = 2.4f * s, join = StrokeJoin.Round))
        drawOval(
            color = CreamyCard,
            topLeft = Offset(cx - 28f * s, headCy - 32f * s),
            size = Size(56f * s, 12f * s)
        )
        drawCircle(color = CreamyCard, radius = 7f * s, center = Offset(cx + 10f * s, headCy - 66f * s))

        drawCircle(color = StarlightGold, radius = 5.5f * s, center = Offset(cx - 11f * s, headCy - 6f * s))
        drawCircle(color = StarlightGold, radius = 5.5f * s, center = Offset(cx + 11f * s, headCy - 6f * s))
        drawCircle(color = DeepInk, radius = 2.4f * s, center = Offset(cx - 11f * s, headCy - 6f * s))
        drawCircle(color = DeepInk, radius = 2.4f * s, center = Offset(cx + 11f * s, headCy - 6f * s))

        val browShift = if (isHappy) -3f * s else 2f * s
        drawLine(
            color = DeepInk,
            start = Offset(cx - 18f * s, headCy - 14f * s),
            end = Offset(cx - 4f * s, headCy - 14f * s + browShift),
            strokeWidth = 2.6f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = DeepInk,
            start = Offset(cx + 18f * s, headCy - 14f * s),
            end = Offset(cx + 4f * s, headCy - 14f * s + browShift),
            strokeWidth = 2.6f * s,
            cap = StrokeCap.Round
        )

        val smile = Path().apply {
            moveTo(cx - 14f * s, headCy + 10f * s)
            lineTo(cx, headCy + if (isHappy) 18f * s else 14f * s)
            lineTo(cx + 14f * s, headCy + 10f * s)
        }
        drawPath(smile, color = DeepInk, style = Stroke(width = 2.4f * s, cap = StrokeCap.Round))
    }

    if (!facingRight) {
        scale(scaleX = -1f, scaleY = 1f, pivot = center) {
            drawBody()
        }
    } else {
        drawBody()
    }
}

private fun DrawScope.drawAbyssRift(
    event: KrampusEvent,
    screenHeightDp: Float,
    scaleMultiplier: Float
) {
    val openFactor = when {
        event.elapsedSec < 0.45f -> (event.elapsedSec / 0.45f).coerceIn(0f, 1f)
        event.elapsedSec > event.durationSec - 0.45f -> ((event.durationSec - event.elapsedSec) / 0.45f).coerceIn(0f, 1f)
        else -> 1f
    }

    val halfActorW = 90.dp.toPx() * scaleMultiplier
    val cx = (event.riftXDp.dp.toPx() + halfActorW).coerceIn(60.dp.toPx(), size.width - 60.dp.toPx())
    val collisionBottomY = (screenHeightDp + event.riftTopYOffsetDp - 35f).dp.toPx()
        .coerceIn(80.dp.toPx(), size.height - 90.dp.toPx())
    val bottomY = size.height
    val maxHalfWidth = 52.dp.toPx() * openFactor

    val steps = 12
    val leftPoints = mutableListOf<Offset>()
    val rightPoints = mutableListOf<Offset>()

    for (i in 0..steps) {
        val p = i / steps.toFloat()
        val y = collisionBottomY + (bottomY - collisionBottomY) * p
        val zig = if (i % 2 == 0) 10.dp.toPx() else -12.dp.toPx()
        val widthAtP = maxHalfWidth * (0.25f + 0.85f * p)
        leftPoints.add(Offset(cx - widthAtP + zig * 0.4f, y))
        rightPoints.add(Offset(cx + widthAtP + zig * 0.4f, y))
    }

    val riftPath = Path().apply {
        moveTo(cx, collisionBottomY - 12.dp.toPx() * openFactor)
        leftPoints.forEach { lineTo(it.x, it.y) }
        rightPoints.reversed().forEach { lineTo(it.x, it.y) }
        close()
    }

    drawPath(
        path = riftPath,
        color = CrimsonRibbon.copy(alpha = 0.55f * openFactor),
        style = Stroke(width = 14.dp.toPx(), join = StrokeJoin.Round)
    )
    drawPath(path = riftPath, color = AbyssDark.copy(alpha = 0.94f * openFactor))
    drawPath(
        path = riftPath,
        color = AbyssViolet.copy(alpha = 0.7f * openFactor),
        style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawKrampusHandsAndFigure(
    event: KrampusEvent,
    screenHeightDp: Float,
    scaleMultiplier: Float,
    getBitmap: (String) -> ImageBitmap?
) {
    val t = event.elapsedSec
    if (t < 0.25f || t > event.durationSec - 0.2f) return

    val emerge = when {
        t < 0.85f -> ((t - 0.25f) / 0.6f).coerceIn(0f, 1f)
        t > event.durationSec - 0.9f -> ((event.durationSec - 0.2f - t) / 0.7f).coerceIn(0f, 1f)
        else -> 1f
    }

    val halfActorW = 90.dp.toPx() * scaleMultiplier
    val cx = (event.riftXDp.dp.toPx() + halfActorW).coerceIn(60.dp.toPx(), size.width - 60.dp.toPx())
    val collisionY = (screenHeightDp + event.riftTopYOffsetDp - 20f).dp.toPx()
        .coerceIn(90.dp.toPx(), size.height - 90.dp.toPx())

    val pullOffset = if (t > 0.9f) {
        val pullP = ((t - 0.9f) / (event.durationSec - 1.1f)).coerceIn(0f, 1f)
        pullP * (size.height - collisionY) * 0.55f
    } else 0f

    val ky = collisionY + 54.dp.toPx() * (1f - emerge) + pullOffset

    val sprite = getBitmap("krampus_grab_4x.png") ?: getBitmap("krampus_512.png")
    if (sprite != null) {
        val hPx = 185.dp.toPx() * scaleMultiplier * (0.72f + 0.28f * emerge)
        val wPx = hPx * (240f / 280f)
        val animFrame = (t * 7f).toInt() % 4
        drawStripOrPortrait(
            bitmap = sprite,
            frameIndex = animFrame,
            topLeftX = cx - wPx / 2f,
            topLeftY = ky - hPx * 0.58f,
            drawWidthPx = wPx,
            drawHeightPx = hPx,
            alpha = emerge.coerceIn(0.25f, 1f)
        )
        return
    }

    val s = 1.dp.toPx() * (0.75f + 0.25f * emerge)

    val leftHorn = Path().apply {
        moveTo(cx - 14 * s, ky - 28 * s)
        lineTo(cx - 32 * s, ky - 62 * s)
        lineTo(cx - 18 * s, ky - 68 * s)
        lineTo(cx - 6 * s, ky - 34 * s)
        close()
    }
    val rightHorn = Path().apply {
        moveTo(cx + 14 * s, ky - 28 * s)
        lineTo(cx + 32 * s, ky - 62 * s)
        lineTo(cx + 18 * s, ky - 68 * s)
        lineTo(cx + 6 * s, ky - 34 * s)
        close()
    }
    drawPath(leftHorn, color = DeepInk)
    drawPath(rightHorn, color = DeepInk)

    drawOval(
        color = KrampusFur,
        topLeft = Offset(cx - 36 * s, ky - 8 * s),
        size = Size(72 * s, 50 * s)
    )
    drawCircle(
        color = KrampusFur,
        radius = 25 * s,
        center = Offset(cx, ky - 16 * s)
    )
    drawCircle(
        color = DeepInk,
        radius = 25 * s,
        center = Offset(cx, ky - 16 * s),
        style = Stroke(width = 2.5f * s)
    )

    drawCircle(color = StarlightGold, radius = 4.2f * s, center = Offset(cx - 9 * s, ky - 20 * s))
    drawCircle(color = StarlightGold, radius = 4.2f * s, center = Offset(cx + 9 * s, ky - 20 * s))
    drawCircle(color = DeepInk, radius = 1.6f * s, center = Offset(cx - 9 * s, ky - 20 * s))
    drawCircle(color = DeepInk, radius = 1.6f * s, center = Offset(cx + 9 * s, ky - 20 * s))

    val grin = Path().apply {
        moveTo(cx - 11 * s, ky - 8 * s)
        lineTo(cx, ky - 2 * s)
        lineTo(cx + 11 * s, ky - 8 * s)
    }
    drawPath(grin, color = CrimsonRibbon, style = Stroke(width = 2.4f * s, cap = StrokeCap.Round))

    val reachY = ky - 58 * s * emerge
    drawLine(
        color = KrampusFur,
        start = Offset(cx - 28 * s, ky + 6 * s),
        end = Offset(cx - 40 * s, reachY),
        strokeWidth = 9 * s,
        cap = StrokeCap.Round
    )
    drawLine(
        color = KrampusFur,
        start = Offset(cx + 28 * s, ky + 6 * s),
        end = Offset(cx + 40 * s, reachY),
        strokeWidth = 9 * s,
        cap = StrokeCap.Round
    )
    for (c in -1..1) {
        drawLine(
            color = CreamyCard,
            start = Offset(cx - 40 * s + c * 4 * s, reachY),
            end = Offset(cx - 42 * s + c * 5 * s, reachY - 9 * s),
            strokeWidth = 2 * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = CreamyCard,
            start = Offset(cx + 40 * s + c * 4 * s, reachY),
            end = Offset(cx + 42 * s + c * 5 * s, reachY - 9 * s),
            strokeWidth = 2 * s,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawScreenIcicles(timeSec: Float) {
    val heights = floatArrayOf(22f, 40f, 16f, 48f, 28f, 20f, 44f, 26f, 34f)
    val stepPx = 28.dp.toPx()
    val topCapPx = 7.dp.toPx()
    val strokePx = 1.2.dp.toPx()

    drawRect(
        color = Color(0xFFFAF8F4).copy(alpha = 0.85f),
        topLeft = Offset.Zero,
        size = Size(size.width, topCapPx)
    )

    var x = 14.dp.toPx()
    var idx = 0
    while (x < size.width) {
        val hPx = heights[idx % heights.size].dp.toPx()
        val halfW = (6.5f + (idx % 3) * 1.8f).dp.toPx()
        val path = Path().apply {
            moveTo(x - halfW, 0f)
            lineTo(x - halfW * 0.34f, hPx * 0.72f)
            lineTo(x, hPx)
            lineTo(x + halfW * 0.34f, hPx * 0.72f)
            lineTo(x + halfW, 0f)
            close()
        }
        drawPath(path = path, color = FrostTint.copy(alpha = 0.82f))
        drawPath(
            path = path,
            color = DeepInk.copy(alpha = 0.28f),
            style = Stroke(width = strokePx, join = StrokeJoin.Round)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.78f),
            start = Offset(x - halfW * 0.28f, 3.dp.toPx()),
            end = Offset(x - halfW * 0.08f, hPx * 0.65f),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )

        if (idx % 4 == 1) {
            val glint = 0.4f + 0.6f * sin(timeSec * 2.2f + idx).coerceIn(0f, 1f)
            drawCircle(
                color = Color.White.copy(alpha = 0.7f * glint),
                radius = 2.dp.toPx(),
                center = Offset(x, hPx * 0.85f)
            )
        }

        x += stepPx
        idx++
    }
}

private fun DrawScope.drawGlowOrbsAround(
    bitmap: ImageBitmap,
    centerXDp: Float,
    centerYDp: Float,
    radiusDp: Float,
    timeSec: Float,
    density: Float
) {
    for (i in 0 until 3) {
        val phase = timeSec * 1.9f + i * 2.1f
        val ox = (centerXDp + sin(phase) * radiusDp * 0.65f) * density
        val oy = (centerYDp + sin(phase * 1.3f + 1f) * radiusDp * 0.45f) * density
        val sizePx = ((22f + i * 4f) * density).roundToInt().coerceAtLeast(12)
        val alpha = 0.35f + 0.4f * (0.5f + 0.5f * sin(timeSec * 2.8f + i * 1.7f))
        drawImage(
            image = bitmap,
            dstOffset = IntOffset(ox.roundToInt() - sizePx / 2, oy.roundToInt() - sizePx / 2),
            dstSize = IntSize(sizePx, sizePx),
            alpha = alpha
        )
    }
}

private fun DrawScope.drawScreenGarland(
    timeSec: Float,
    pineconeBitmap: ImageBitmap? = null,
    ornamentBitmap: ImageBitmap? = null,
    candyCaneBitmap: ImageBitmap? = null
) {
    val bulbColors = listOf(CrimsonRibbon, StarlightGold, IceBlue, CozyGinger)
    val swagWidthPx = 128.dp.toPx()
    val sagPx = 22.dp.toPx()
    val cordStroke = 4.2.dp.toPx()
    val outlineStroke = 1.2.dp.toPx()

    val swagCount = (size.width / swagWidthPx).roundToInt().coerceAtLeast(4)
    val actualSwagW = size.width / swagCount
    var bulbIdx = 0

    for (s in 0 until swagCount) {
        val x0 = s * actualSwagW
        val x1 = x0 + actualSwagW
        val cordPath = Path()
        for (step in 0..10) {
            val p = step / 10f
            val px = x0 + (x1 - x0) * p
            val py = 4.dp.toPx() + sagPx * 4f * p * (1f - p)
            if (step == 0) cordPath.moveTo(px, py) else cordPath.lineTo(px, py)
        }
        drawPath(
            path = cordPath,
            color = PineLeaf,
            style = Stroke(width = cordStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        for (b in 1..4) {
            val p = b / 5f
            val bx = x0 + (x1 - x0) * p
            val by = 4.dp.toPx() + sagPx * 4f * p * (1f - p) + 4.dp.toPx()
            drawTwinklingBulb(
                center = Offset(bx, by),
                color = bulbColors[bulbIdx % bulbColors.size],
                pulse = 0.55f + 0.45f * sin(timeSec * 3.1f + bulbIdx * 1.4f),
                outlineWidth = outlineStroke
            )
            bulbIdx++
        }

        val toyBmp = if (s % 2 == 0) ornamentBitmap else candyCaneBitmap
        if (toyBmp != null) {
            val sway = sin(timeSec * 2.1f + s * 1.3f) * 3.dp.toPx()
            val toyPx = 28.dp.toPx().roundToInt().coerceAtLeast(16)
            val tx = (x0 + actualSwagW * 0.5f + sway).roundToInt() - toyPx / 2
            val ty = (4.dp.toPx() + sagPx + 6.dp.toPx()).roundToInt()
            drawImage(
                image = toyBmp,
                dstOffset = IntOffset(tx, ty),
                dstSize = IntSize(toyPx, toyPx)
            )
        }
    }

    val sideHeight = (size.height * 0.34f).coerceAtLeast(180.dp.toPx())
    val sideSwags = 2
    val eachSideH = sideHeight / sideSwags

    listOf(true, false).forEach { isLeft ->
        for (s in 0 until sideSwags) {
            val y0 = s * eachSideH
            val y1 = y0 + eachSideH
            val path = Path()
            for (step in 0..10) {
                val p = step / 10f
                val inset = 5.dp.toPx() + 14.dp.toPx() * 4f * p * (1f - p)
                val px = if (isLeft) inset else size.width - inset
                val py = y0 + (y1 - y0) * p
                if (step == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(
                path = path,
                color = PineLeaf,
                style = Stroke(width = cordStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            for (b in 1..3) {
                val p = b / 4f
                val inset = 8.dp.toPx() + 14.dp.toPx() * 4f * p * (1f - p)
                val bx = if (isLeft) inset else size.width - inset
                val by = y0 + (y1 - y0) * p
                drawTwinklingBulb(
                    center = Offset(bx, by),
                    color = bulbColors[bulbIdx % bulbColors.size],
                    pulse = 0.55f + 0.45f * sin(timeSec * 3.1f + bulbIdx * 1.4f),
                    outlineWidth = outlineStroke
                )
                bulbIdx++
            }
        }
    }

    if (pineconeBitmap != null) {
        val cornerPx = 74.dp.toPx().roundToInt().coerceAtLeast(36)
        drawImage(
            image = pineconeBitmap,
            dstOffset = IntOffset(4.dp.toPx().roundToInt(), 2.dp.toPx().roundToInt()),
            dstSize = IntSize(cornerPx, cornerPx)
        )
        val rightX = (size.width - cornerPx - 4.dp.toPx()).roundToInt()
        val rightY = 2.dp.toPx().roundToInt()
        scale(
            scaleX = -1f,
            scaleY = 1f,
            pivot = Offset(rightX + cornerPx / 2f, rightY + cornerPx / 2f)
        ) {
            drawImage(
                image = pineconeBitmap,
                dstOffset = IntOffset(rightX, rightY),
                dstSize = IntSize(cornerPx, cornerPx)
            )
        }
    }
}

private fun DrawScope.drawTwinklingBulb(
    center: Offset,
    color: Color,
    pulse: Float,
    outlineWidth: Float
) {
    drawCircle(
        color = color.copy(alpha = 0.28f * pulse),
        radius = 10.dp.toPx(),
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.72f + 0.28f * pulse),
        radius = 4.6.dp.toPx(),
        center = center
    )
    drawCircle(
        color = DeepInk.copy(alpha = 0.7f),
        radius = 4.6.dp.toPx(),
        center = center,
        style = Stroke(width = outlineWidth)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = 1.4.dp.toPx(),
        center = Offset(center.x - 1.4.dp.toPx(), center.y - 1.4.dp.toPx())
    )
}

private fun DrawScope.drawSpriteFrame(
    bitmap: ImageBitmap,
    frameIndex: Int,
    flipHorizontal: Boolean
) {
    val frameCount = 4
    val frameWidth = bitmap.width / frameCount
    val frameHeight = bitmap.height
    val srcX = (frameIndex.coerceIn(0, 3)) * frameWidth

    val dstWidth = size.width.roundToInt().coerceAtLeast(1)
    val dstHeight = size.height.roundToInt().coerceAtLeast(1)

    if (flipHorizontal) {
        scale(scaleX = -1f, scaleY = 1f, pivot = center) {
            drawImage(
                image = bitmap,
                srcOffset = IntOffset(srcX, 0),
                srcSize = IntSize(frameWidth, frameHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(dstWidth, dstHeight)
            )
        }
    } else {
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(srcX, 0),
            srcSize = IntSize(frameWidth, frameHeight),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstWidth, dstHeight)
        )
    }
}

private fun sheetFileName(kind: CharacterKind, pose: ActorPose): String {
    return "${kind.id}_${pose.suffix}_4x.png"
}

private fun loadResourceBitmap(fileName: String): ImageBitmap? {
    val stream = Thread.currentThread().contextClassLoader.getResourceAsStream(fileName)
        ?: return null
    return stream.use { input ->
        val bytes = input.readBytes()
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }
}

private fun DrawScope.drawSnowdrifts(heightsDp: FloatArray) {
    val count = heightsDp.size
    if (count < 2) return
    var maxH = 0f
    for (h in heightsDp) if (h > maxH) maxH = h
    if (maxH <= 0.4f) return

    val colW = size.width / (count - 1)
    val baseY = size.height

    val snowPath = Path().apply {
        moveTo(0f, baseY)
        for (i in 0 until count) {
            val x = i * colW
            val y = baseY - heightsDp[i].dp.toPx()
            if (i == 0) {
                lineTo(x, y)
            } else {
                val prevX = (i - 1) * colW
                val prevY = baseY - heightsDp[i - 1].dp.toPx()
                val midX = (prevX + x) / 2f
                val midY = (prevY + y) / 2f
                quadraticTo(prevX, prevY, midX, midY)
            }
        }
        lineTo(size.width, baseY - heightsDp[count - 1].dp.toPx())
        lineTo(size.width, baseY)
        close()
    }

    drawPath(path = snowPath, color = Color(0xFFDCEEF8).copy(alpha = 0.90f))

    val crestPath = Path().apply {
        for (i in 0 until count) {
            val x = i * colW
            val y = baseY - heightsDp[i].dp.toPx()
            if (i == 0) {
                moveTo(x, y)
            } else {
                val prevX = (i - 1) * colW
                val prevY = baseY - heightsDp[i - 1].dp.toPx()
                val midX = (prevX + x) / 2f
                val midY = (prevY + y) / 2f
                quadraticTo(prevX, prevY, midX, midY)
            }
        }
    }
    drawPath(
        path = crestPath,
        color = Color(0xFFFAF8F4),
        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = crestPath,
        color = DeepInk.copy(alpha = 0.20f),
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawFestiveSnowplow(
    xDp: Float,
    scaleMultiplier: Float,
    collectedRatio: Float,
    timeSec: Float
) {
    val s = 1.dp.toPx() * scaleMultiplier
    val left = xDp.dp.toPx()
    val groundY = size.height - 2.dp.toPx()
    val bounce = sin(timeSec * 14f) * 1.6f * s
    val bodyBaseY = groundY - 14f * s + bounce

    val beam = Path().apply {
        moveTo(left + 122f * s, bodyBaseY - 14f * s)
        lineTo(left + 215f * s, groundY - 38f * s)
        lineTo(left + 215f * s, groundY)
        lineTo(left + 122f * s, bodyBaseY + 2f * s)
        close()
    }
    drawPath(beam, color = StarlightGold.copy(alpha = 0.22f))

    if (collectedRatio > 0.04f) {
        val heapH = 34f * s * (0.3f + 0.7f * collectedRatio)
        val heapPath = Path().apply {
            moveTo(left + 8f * s, bodyBaseY - 26f * s)
            quadraticTo(
                left + 38f * s,
                bodyBaseY - 26f * s - heapH,
                left + 68f * s,
                bodyBaseY - 26f * s
            )
            close()
        }
        drawPath(heapPath, color = Color(0xFFFAF8F4))
        drawPath(heapPath, color = DeepInk.copy(alpha = 0.35f), style = Stroke(width = 1.8f * s))
    }

    val bed = Path().apply {
        moveTo(left + 4f * s, bodyBaseY - 26f * s)
        lineTo(left + 72f * s, bodyBaseY - 26f * s)
        lineTo(left + 72f * s, bodyBaseY + 2f * s)
        lineTo(left + 4f * s, bodyBaseY + 2f * s)
        close()
    }
    drawPath(bed, color = CozyGinger)
    drawPath(bed, color = DeepInk, style = Stroke(width = 2.4f * s, join = StrokeJoin.Round))

    val bulbColors = listOf(StarlightGold, PineLeaf, IceBlue, CrimsonRibbon)
    drawLine(
        color = PineLeaf,
        start = Offset(left + 10f * s, bodyBaseY - 18f * s),
        end = Offset(left + 66f * s, bodyBaseY - 18f * s),
        strokeWidth = 2.2f * s,
        cap = StrokeCap.Round
    )
    for (i in 0..4) {
        val bx = left + (14f + i * 12f) * s
        val by = bodyBaseY - (14f + if (i % 2 == 0) 0f else 2.5f) * s
        val pulse = 0.6f + 0.4f * sin(timeSec * 5f + i * 1.4f)
        drawCircle(color = bulbColors[i % bulbColors.size].copy(alpha = pulse), radius = 3.2f * s, center = Offset(bx, by))
    }

    val cab = Path().apply {
        moveTo(left + 72f * s, bodyBaseY + 2f * s)
        lineTo(left + 72f * s, bodyBaseY - 56f * s)
        lineTo(left + 104f * s, bodyBaseY - 56f * s)
        lineTo(left + 114f * s, bodyBaseY - 32f * s)
        lineTo(left + 126f * s, bodyBaseY - 26f * s)
        lineTo(left + 126f * s, bodyBaseY + 2f * s)
        close()
    }
    drawPath(cab, color = CrimsonRibbon)
    drawPath(cab, color = DeepInk, style = Stroke(width = 2.6f * s, join = StrokeJoin.Round))

    drawOval(
        color = Color(0xFFFAF8F4),
        topLeft = Offset(left + 70f * s, bodyBaseY - 61f * s),
        size = Size(36f * s, 9f * s)
    )

    val window = Path().apply {
        moveTo(left + 80f * s, bodyBaseY - 32f * s)
        lineTo(left + 80f * s, bodyBaseY - 49f * s)
        lineTo(left + 99f * s, bodyBaseY - 49f * s)
        lineTo(left + 106f * s, bodyBaseY - 32f * s)
        close()
    }
    drawPath(window, color = FrostTint)
    drawPath(window, color = DeepInk, style = Stroke(width = 2f * s, join = StrokeJoin.Round))

    val hat = Path().apply {
        moveTo(left + 86f * s, bodyBaseY - 36f * s)
        lineTo(left + 93f * s, bodyBaseY - 46f * s)
        lineTo(left + 98f * s, bodyBaseY - 36f * s)
        close()
    }
    drawPath(hat, color = CrimsonRibbon)
    drawCircle(color = CreamyCard, radius = 2.2f * s, center = Offset(left + 93f * s, bodyBaseY - 46f * s))

    val beaconPulse = 0.5f + 0.5f * sin(timeSec * 9f)
    drawCircle(
        color = StarlightGold.copy(alpha = 0.35f * beaconPulse),
        radius = 12f * s,
        center = Offset(left + 88f * s, bodyBaseY - 64f * s)
    )
    drawCircle(
        color = StarlightGold,
        radius = 4.6f * s,
        center = Offset(left + 88f * s, bodyBaseY - 64f * s)
    )

    drawCircle(color = StarlightGold, radius = 4.5f * s, center = Offset(left + 124f * s, bodyBaseY - 12f * s))
    drawCircle(color = DeepInk, radius = 4.5f * s, center = Offset(left + 124f * s, bodyBaseY - 12f * s), style = Stroke(width = 1.5f * s))

    val blade = Path().apply {
        moveTo(left + 128f * s, bodyBaseY - 18f * s)
        quadraticTo(
            left + 148f * s,
            groundY - 12f * s,
            left + 150f * s,
            groundY
        )
        lineTo(left + 136f * s, groundY)
        quadraticTo(
            left + 134f * s,
            groundY - 12f * s,
            left + 122f * s,
            bodyBaseY - 10f * s
        )
        close()
    }
    drawPath(blade, color = WarmParchment)
    drawPath(blade, color = DeepInk, style = Stroke(width = 2.4f * s, join = StrokeJoin.Round))
    drawLine(
        color = CrimsonRibbon,
        start = Offset(left + 128f * s, bodyBaseY - 8f * s),
        end = Offset(left + 143f * s, groundY - 4f * s),
        strokeWidth = 3f * s,
        cap = StrokeCap.Round
    )

    listOf(left + 32f * s, left + 98f * s).forEach { wx ->
        val wy = groundY - 12f * s
        drawCircle(color = DeepInk, radius = 12f * s, center = Offset(wx, wy))
        drawCircle(color = CreamyCard, radius = 5.5f * s, center = Offset(wx, wy))
        val angle = timeSec * 10f
        drawLine(
            color = DeepInk,
            start = Offset(wx - cos(angle) * 4.5f * s, wy - sin(angle) * 4.5f * s),
            end = Offset(wx + cos(angle) * 4.5f * s, wy + sin(angle) * 4.5f * s),
            strokeWidth = 1.6f * s,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawScreenSnowSplat(splat: ScreenSnowSplat) {
    if (splat.ageSec < splat.flyDurationSec) {
        val p = (splat.ageSec / splat.flyDurationSec).coerceIn(0f, 1f)
        val arcY = -sin(p * PI).toFloat() * 48.dp.toPx()
        val x = (splat.startXDp + (splat.targetXDp - splat.startXDp) * p).dp.toPx()
        val y = (splat.startYDp + (splat.targetYDp - splat.startYDp) * p).dp.toPx() + arcY
        val r = (12f + (splat.sizeDp * 0.45f) * p * p).dp.toPx()
        drawCircle(color = Color(0xFFFAF8F4), radius = r, center = Offset(x, y))
        drawCircle(color = DeepInk.copy(alpha = 0.65f), radius = r, center = Offset(x, y), style = Stroke(width = 2.dp.toPx()))
        return
    }

    val splatAge = splat.ageSec - splat.flyDurationSec
    val stickLen = (splat.totalDurationSec - splat.flyDurationSec).coerceAtLeast(0.5f)
    val fadeP = (splatAge / stickLen).coerceIn(0f, 1f)
    val alpha = if (fadeP < 0.65f) 0.94f else (1f - (fadeP - 0.65f) / 0.35f).coerceIn(0f, 1f) * 0.94f
    val slideY = (fadeP * fadeP) * 44.dp.toPx()
    val cx = splat.targetXDp.dp.toPx()
    val cy = splat.targetYDp.dp.toPx() + slideY
    val r = (splat.sizeDp * 0.5f).dp.toPx()

    val blobs = listOf(
        Triple(0f, 0f, 0.85f),
        Triple(-0.55f, -0.35f, 0.44f),
        Triple(0.52f, -0.28f, 0.48f),
        Triple(-0.42f, 0.48f, 0.42f),
        Triple(0.45f, 0.42f, 0.40f),
        Triple(0.04f, -0.62f, 0.36f),
        Triple(-0.08f, 0.66f, 0.34f)
    )
    blobs.forEach { (ox, oy, rs) ->
        drawCircle(
            color = Color(0xFFDCEEF8).copy(alpha = alpha * 0.85f),
            radius = r * rs + 2.dp.toPx(),
            center = Offset(cx + ox * r, cy + oy * r + 2.dp.toPx())
        )
    }
    blobs.forEach { (ox, oy, rs) ->
        drawCircle(
            color = Color(0xFFFAF8F4).copy(alpha = alpha),
            radius = r * rs,
            center = Offset(cx + ox * r, cy + oy * r)
        )
    }
    for (i in 0 until 6) {
        val ang = i * (PI / 3.0) + (splat.seed % 10) * 0.3
        val dist = r * (1.05f + (i % 2) * 0.25f)
        drawCircle(
            color = Color(0xFFFAF8F4).copy(alpha = alpha * 0.9f),
            radius = (3.5f + (i % 3) * 1.6f).dp.toPx(),
            center = Offset(cx + cos(ang).toFloat() * dist, cy + sin(ang).toFloat() * dist)
        )
    }
}

private fun DrawScope.drawCartoonGloveCursor(
    tipXDp: Float,
    tipYDp: Float,
    holdingSnowball: Boolean,
    snowballRadiusDp: Float = 14f
) {
    val s = 1.dp.toPx()
    val x = tipXDp.dp.toPx()
    val y = tipYDp.dp.toPx()

    if (holdingSnowball) {
        val br = snowballRadiusDp.dp.toPx()
        drawCircle(
            color = Color(0xFFFAF8F4),
            radius = br,
            center = Offset(x + 2f * s, y + 6f * s)
        )
        drawCircle(
            color = Color(0xFFDCEEF8),
            radius = br * 0.45f,
            center = Offset(x + 2f * s + br * 0.22f, y + 6f * s + br * 0.22f)
        )
        drawCircle(
            color = DeepInk.copy(alpha = 0.78f),
            radius = br,
            center = Offset(x + 2f * s, y + 6f * s),
            style = Stroke(width = 2.2f * s)
        )
    }

    val palmCx = x + 10f * s
    val palmCy = y + 20f * s

    val fingers = if (holdingSnowball) {
        listOf(
            Triple(-8f, -11f, 5.5f),
            Triple(0f, -14f, 5.6f),
            Triple(8f, -12f, 5.3f),
            Triple(14f, -7f, 4.8f)
        )
    } else {
        listOf(
            Triple(-9f, -15f, 5.4f),
            Triple(-1f, -17f, 5.6f),
            Triple(7f, -14f, 5.4f),
            Triple(14f, -9f, 4.8f)
        )
    }

    drawOval(
        color = DeepInk.copy(alpha = 0.16f),
        topLeft = Offset(palmCx - 16f * s, palmCy - 10f * s),
        size = Size(34f * s, 28f * s)
    )

    drawOval(
        color = Color(0xFFFFFFFF),
        topLeft = Offset(palmCx - 11f * s, palmCy + 10f * s),
        size = Size(25f * s, 11f * s)
    )
    drawOval(
        color = DeepInk,
        topLeft = Offset(palmCx - 11f * s, palmCy + 10f * s),
        size = Size(25f * s, 11f * s),
        style = Stroke(width = 2.2f * s)
    )

    drawOval(
        color = Color(0xFFFFFFFF),
        topLeft = Offset(palmCx - 22f * s, palmCy - 4f * s),
        size = Size(16f * s, 11f * s)
    )
    drawOval(
        color = DeepInk,
        topLeft = Offset(palmCx - 22f * s, palmCy - 4f * s),
        size = Size(16f * s, 11f * s),
        style = Stroke(width = 2.2f * s)
    )

    fingers.forEach { (ox, oy, r) ->
        drawCircle(color = Color(0xFFFFFFFF), radius = r * s, center = Offset(palmCx + ox * s, palmCy + oy * s))
        drawCircle(color = DeepInk, radius = r * s, center = Offset(palmCx + ox * s, palmCy + oy * s), style = Stroke(width = 2.2f * s))
    }

    drawOval(
        color = Color(0xFFFFFFFF),
        topLeft = Offset(palmCx - 15f * s, palmCy - 11f * s),
        size = Size(32f * s, 25f * s)
    )
    drawOval(
        color = DeepInk,
        topLeft = Offset(palmCx - 15f * s, palmCy - 11f * s),
        size = Size(32f * s, 25f * s),
        style = Stroke(width = 2.2f * s)
    )

    for (i in -1..1) {
        drawLine(
            color = DeepInk,
            start = Offset(palmCx + (i * 5.5f) * s, palmCy - 4f * s),
            end = Offset(palmCx + (i * 6.5f) * s, palmCy + 6f * s),
            strokeWidth = 2f * s,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCharacterSnowballEffect(
    reaction: SnowballReaction,
    spriteW: Float,
    spriteH: Float
) {
    if (reaction.phase == CharacterThrowPhase.HIT_STUN || reaction.phase == CharacterThrowPhase.SCOOPING) {
        val fade = if (reaction.phase == CharacterThrowPhase.HIT_STUN) 1f
        else (1f - (reaction.ageSec - 0.42f) / 0.66f).coerceIn(0f, 1f)
        val cx = spriteW * reaction.hitOffsetXRatio
        val cy = spriteH * reaction.hitOffsetYRatio
        val baseR = spriteW * 0.14f

        drawCircle(
            color = Color(0xFFFAF8F4).copy(alpha = fade),
            radius = baseR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = DeepInk.copy(alpha = 0.55f * fade),
            radius = baseR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f.dp.toPx())
        )
        listOf(
            Offset(-baseR * 0.9f, -baseR * 0.5f) to baseR * 0.42f,
            Offset(baseR * 0.85f, -baseR * 0.4f) to baseR * 0.36f,
            Offset(baseR * 0.3f, baseR * 0.95f) to baseR * 0.32f,
            Offset(-baseR * 0.5f, baseR * 0.78f) to baseR * 0.28f
        ).forEach { (off, r) ->
            drawCircle(
                color = Color(0xFFF2F7FB).copy(alpha = fade),
                radius = r,
                center = Offset(cx + off.x, cy + off.y)
            )
        }
    }

    if (reaction.phase == CharacterThrowPhase.SCOOPING && reaction.ageSec >= 0.72f ||
        reaction.phase == CharacterThrowPhase.WINDUP
    ) {
        val dir = if (reaction.facingRight) 1f else -1f
        val windProgress = if (reaction.phase == CharacterThrowPhase.WINDUP) {
            ((reaction.ageSec - 1.08f) / 0.40f).coerceIn(0f, 1f)
        } else 0f

        val ballX = if (reaction.phase == CharacterThrowPhase.SCOOPING) {
            spriteW * (0.5f + dir * 0.24f)
        } else {
            spriteW * (0.5f + dir * (0.24f - 0.14f * windProgress))
        }
        val ballY = if (reaction.phase == CharacterThrowPhase.SCOOPING) {
            spriteH * 0.76f
        } else {
            spriteH * (0.72f - 0.30f * windProgress)
        }
        val r = (spriteW * 0.105f).coerceIn(8f.dp.toPx(), 18f.dp.toPx())

        drawCircle(color = Color(0xFFFAF8F4), radius = r, center = Offset(ballX, ballY))
        drawCircle(
            color = Color(0xFFDCEEF8),
            radius = r * 0.48f,
            center = Offset(ballX + r * 0.22f, ballY + r * 0.22f)
        )
        drawCircle(
            color = DeepInk.copy(alpha = 0.85f),
            radius = r,
            center = Offset(ballX, ballY),
            style = Stroke(width = 2f.dp.toPx())
        )
    }
}

private fun DrawScope.drawMiniSnowman(xDp: Float, scale: Float) {
    val s = 1.dp.toPx() * scale
    val cx = xDp.dp.toPx()
    val baseY = size.height - 6.dp.toPx()

    // Нижний ком
    drawCircle(color = Color(0xFFFAF8F4), radius = 17f * s, center = Offset(cx, baseY - 15f * s))
    drawCircle(color = DeepInk.copy(alpha = 0.72f), radius = 17f * s, center = Offset(cx, baseY - 15f * s), style = Stroke(width = 1.8f * s))
    // Средний ком
    drawCircle(color = Color(0xFFFAF8F4), radius = 12.5f * s, center = Offset(cx, baseY - 38f * s))
    drawCircle(color = DeepInk.copy(alpha = 0.72f), radius = 12.5f * s, center = Offset(cx, baseY - 38f * s), style = Stroke(width = 1.8f * s))
    // Пуговки
    drawCircle(color = DeepInk, radius = 1.8f * s, center = Offset(cx, baseY - 41f * s))
    drawCircle(color = DeepInk, radius = 1.8f * s, center = Offset(cx, baseY - 34f * s))
    // Шарфик
    drawLine(color = CrimsonRibbon, start = Offset(cx - 10f * s, baseY - 49f * s), end = Offset(cx + 10f * s, baseY - 49f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
    drawLine(color = CrimsonRibbon, start = Offset(cx + 5f * s, baseY - 49f * s), end = Offset(cx + 8f * s, baseY - 37f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
    // Голова
    drawCircle(color = Color(0xFFFAF8F4), radius = 9.5f * s, center = Offset(cx, baseY - 58f * s))
    drawCircle(color = DeepInk.copy(alpha = 0.72f), radius = 9.5f * s, center = Offset(cx, baseY - 58f * s), style = Stroke(width = 1.8f * s))
    // Глазки и морковка
    drawCircle(color = DeepInk, radius = 1.5f * s, center = Offset(cx - 3.2f * s, baseY - 60f * s))
    drawCircle(color = DeepInk, radius = 1.5f * s, center = Offset(cx + 3.2f * s, baseY - 60f * s))
    val nose = Path().apply {
        moveTo(cx, baseY - 58f * s)
        lineTo(cx + 8f * s, baseY - 56f * s)
        lineTo(cx, baseY - 54.5f * s)
        close()
    }
    drawPath(nose, color = CozyGinger)
    // Ведёрко-шапочка
    val hat = Path().apply {
        moveTo(cx - 7.5f * s, baseY - 65f * s)
        lineTo(cx - 5f * s, baseY - 76f * s)
        lineTo(cx + 5f * s, baseY - 76f * s)
        lineTo(cx + 7.5f * s, baseY - 65f * s)
        close()
    }
    drawPath(hat, color = CrimsonRibbon)
    drawPath(hat, color = DeepInk, style = Stroke(width = 1.6f * s, join = StrokeJoin.Round))
}
