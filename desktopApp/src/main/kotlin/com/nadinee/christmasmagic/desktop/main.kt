package com.nadinee.christmasmagic.desktop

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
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
import java.awt.GraphicsEnvironment
import java.awt.Window as AwtWindow
import kotlin.math.roundToInt
import kotlin.math.sin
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

private data class SnowflakeParticle(
    var xDp: Float,
    var yDp: Float,
    val sizeDp: Float,
    val speedDpPerSec: Float,
    val alpha: Float,
    val swayPhase: Float,
    val swaySpeed: Float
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

    var world by remember {
        mutableStateOf(
            ChristmasWorldEngine.createInitialWorld(
                screenWidthDp = screenWidthDp,
                screenHeightDp = screenHeightDp
            )
        )
    }
    var frameIndex by remember { mutableStateOf(0) }
    var totalTimeSec by remember { mutableStateOf(0f) }

    var dockXDp by remember { mutableStateOf((screenWidthDp - 410f).coerceAtLeast(20f)) }
    var dockYDp by remember { mutableStateOf(44f) }
    var dockWidthDp by remember { mutableStateOf(390f) }
    var dockHeightDp by remember { mutableStateOf(270f) }
    var dockCollapsed by remember { mutableStateOf(false) }
    var isDockDragged by remember { mutableStateOf(false) }

    val bitmapCache = remember { mutableMapOf<String, ImageBitmap?>() }
    fun getBitmap(fileName: String): ImageBitmap? {
        return bitmapCache.getOrPut(fileName) { loadResourceBitmap(fileName) }
    }

    val snowBitmap = remember { getBitmap("snowflake_256.png") }
    val giftBitmap = remember { getBitmap("gift_256.png") }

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
            if (world.showSnow) {
                snowflakes.forEach { flake ->
                    flake.yDp += flake.speedDpPerSec * 0.033f
                    if (flake.yDp > screenHeightDp + 20f) {
                        flake.yDp = -20f
                        flake.xDp = Random.nextFloat() * screenWidthDp
                    }
                }
            }
        }
    }

    LaunchedEffect(awtWindow) {
        while (true) {
            delay(30L)
            val cursor = WindowsOverlayHelper.getCursorInWindow(awtWindow)
            if (cursor == null) {
                WindowsOverlayHelper.setClickThrough(awtWindow, true)
                continue
            }
            val cx = cursor.x
            val cy = cursor.y

            val overActor = world.actors.any { actor ->
                if (!actor.visible) return@any false
                val h = actor.baseHeightDp * world.scaleMultiplier
                val w = h * (240f / 280f)
                val left = actor.xDp - 8f
                val right = actor.xDp + w + 8f
                val bottom = screenHeightDp - 4f + actor.yOffsetDp + 8f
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

            val anyDragging = isDockDragged || world.isGiftDragging || world.actors.any { it.isDragging }
            WindowsOverlayHelper.setClickThrough(awtWindow, !(overActor || overGift || overDock || anyDragging))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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

        // Опциональные сосульки и гирлянда по краям экрана (клик сквозь них проходит свободно)
        if (world.showIcicles || world.showGarland) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (world.showIcicles) {
                    drawScreenIcicles(totalTimeSec)
                }
                if (world.showGarland) {
                    drawScreenGarland(totalTimeSec)
                }
            }
        }

        // Подарок
        if (world.giftVisible && giftBitmap != null) {
            val giftSize = (70f * world.scaleMultiplier).coerceIn(44f, 96f)
            Image(
                bitmap = giftBitmap,
                contentDescription = "Подарок",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = world.giftXDp.dp, y = (-16f + world.giftYDp).dp)
                    .size(giftSize.dp)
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

        // Персонажи
        world.actors.filter { it.visible }.forEach { actor ->
            val primarySheet = getBitmap(sheetFileName(actor.id, actor.pose))
                ?: getBitmap(sheetFileName(actor.id, ActorPose.IDLE))
            val scaledHeightDp = actor.baseHeightDp * world.scaleMultiplier
            val widthDp = scaledHeightDp * (240f / 280f)

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = actor.xDp.dp, y = (-4f + actor.yOffsetDp).dp)
                    .width(widthDp.dp)
                    .height((scaledHeightDp + 48f).dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                actor.speech?.let { phrase ->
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
                    }
                }
            }
        }

        StorybookControlDock(
            world = world,
            collapsed = dockCollapsed,
            dockXDp = dockXDp,
            dockYDp = dockYDp,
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
            onToggleGift = { world = ChristmasWorldEngine.toggleGift(world) },
            onScaleChange = { newScale ->
                world = ChristmasWorldEngine.setScaleMultiplier(world, newScale)
            },
            onTriggerScene = { world = ChristmasWorldEngine.triggerScene(world, it) },
            onStopScene = { world = ChristmasWorldEngine.stopScene(world) },
            onToggleAutoScenes = { world = ChristmasWorldEngine.toggleAutoScenes(world) },
            onExit = onExit
        )
    }
}

@Composable
private fun StorybookControlDock(
    world: WorldState,
    collapsed: Boolean,
    dockXDp: Float,
    dockYDp: Float,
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
            .widthIn(min = if (collapsed) 220.dp else 360.dp, max = 410.dp)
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
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SectionCaption("ПЕРСОНАЖИ")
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
                                CharacterPill(
                                    label = actor.id.displayName,
                                    active = actor.visible,
                                    dotColor = dotColor,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onToggleActor(actor.id) }
                                )
                            }
                        }
                    }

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
                        }
                    }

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

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SectionCaption("СЦЕНКИ")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ActionPill(
                                label = "Встреча",
                                active = world.activeScene == ActiveScene.SANTA_SNOWMAN_MEETING,
                                activeBg = StarlightGold,
                                activeFg = DeepInk,
                                onClick = { onTriggerScene(ActiveScene.SANTA_SNOWMAN_MEETING) }
                            )
                            ActionPill(
                                label = "Ёлка и олень",
                                active = world.activeScene == ActiveScene.TREE_DEER_REUNION,
                                activeBg = StarlightGold,
                                activeFg = DeepInk,
                                onClick = { onTriggerScene(ActiveScene.TREE_DEER_REUNION) }
                            )
                            ActionPill(
                                label = "Ура!",
                                active = world.activeScene == ActiveScene.GIFT_DROP,
                                activeBg = CrimsonRibbon,
                                activeFg = Color.White,
                                onClick = { onTriggerScene(ActiveScene.GIFT_DROP) }
                            )
                            ActionPill(
                                label = if (world.autoScenesEnabled) "Авто ✓" else "Авто",
                                active = world.autoScenesEnabled,
                                activeBg = PineLeaf,
                                activeFg = Color.White,
                                onClick = onToggleAutoScenes
                            )
                            if (world.activeScene != ActiveScene.NONE) {
                                ActionPill(
                                    label = "Стоп",
                                    active = true,
                                    activeBg = CrimsonRibbon,
                                    activeFg = Color.White,
                                    onClick = onStopScene
                                )
                            }
                        }
                    }
                }
            }
        }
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
    dotColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) DeepInk else SoftCreamChip,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (active) DeepInk else CardDivider),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) dotColor else CardDivider)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                color = if (active) Color.White else MutedInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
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
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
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

private fun DrawScope.drawScreenIcicles(timeSec: Float) {
    val heights = floatArrayOf(22f, 40f, 16f, 48f, 28f, 20f, 44f, 26f, 34f)
    val stepPx = 28.dp.toPx()
    val topCapPx = 7.dp.toPx()
    val strokePx = 1.2.dp.toPx()

    // Мягкий снежный ободок вдоль самого верха экрана
    drawRect(
        color = Color(0xFFFAF8F4).copy(alpha = 0.85f),
        topLeft = Offset.Zero,
        size = androidx.compose.ui.geometry.Size(size.width, topCapPx)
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

        // Лёгкий блик на некоторых сосульках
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

private fun DrawScope.drawScreenGarland(timeSec: Float) {
    val bulbColors = listOf(CrimsonRibbon, StarlightGold, IceBlue, CozyGinger)
    val swagWidthPx = 128.dp.toPx()
    val sagPx = 22.dp.toPx()
    val cordStroke = 4.2.dp.toPx()
    val outlineStroke = 1.2.dp.toPx()

    // Верхняя гирлянда от левого до правого края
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
    }

    // Боковые свисающие гирлянды (верхние 35% левого и правого краёв)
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
