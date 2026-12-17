package com.nadinee.christmasmagic.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
private val CrimsonRibbon = Color(0xFFA82A2A)
private val WarmParchment = Color(0xFFF3E3C3)
private val CreamyCard = Color(0xFFFFFDF8)
private val PineLeaf = Color(0xFF5D823A)
private val StarlightGold = Color(0xFFF5B841)
private val CozyGinger = Color(0xFFB67845)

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

    var dockXDp by remember { mutableStateOf((screenWidthDp - 450f).coerceAtLeast(20f)) }
    var dockYDp by remember { mutableStateOf(20f) }
    var dockWidthDp by remember { mutableStateOf(420f) }
    var dockHeightDp by remember { mutableStateOf(165f) }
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
            world = ChristmasWorldEngine.step(world, deltaSec = 0.033f, randomValue = Random.nextFloat())
            if (tick % 4 == 0) {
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

            val overDock = cx in (dockXDp - 6f)..(dockXDp + dockWidthDp + 6f) &&
                    cy in (dockYDp - 6f)..(dockYDp + dockHeightDp + 6f)

            val anyDragging = isDockDragged || world.actors.any { it.isDragging }
            WindowsOverlayHelper.setClickThrough(awtWindow, !(overActor || overDock || anyDragging))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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

        if (world.giftVisible && giftBitmap != null) {
            Image(
                bitmap = giftBitmap,
                contentDescription = "Подарок",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = world.giftXDp.dp, y = (-16).dp)
                    .size((68f * world.scaleMultiplier).coerceIn(42f, 96f).dp)
            )
        }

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
                        shape = RoundedCornerShape(14.dp),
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
                    val activeFrame = if (actor.pose == ActorPose.IDLE) 0 else frameIndex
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
                            frameIndex = activeFrame,
                            flipHorizontal = !actor.facingRight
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
            onScaleDelta = { delta ->
                world = ChristmasWorldEngine.setScaleMultiplier(world, world.scaleMultiplier + delta)
            },
            onTriggerScene = { world = ChristmasWorldEngine.triggerScene(world, it) },
            onStopScene = { world = ChristmasWorldEngine.stopScene(world) },
            onToggleAutoScenes = { world = ChristmasWorldEngine.toggleAutoScenes(world) },
            onHideGift = { world = ChristmasWorldEngine.hideGift(world) },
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
    onScaleDelta: (Float) -> Unit,
    onTriggerScene: (ActiveScene) -> Unit,
    onStopScene: () -> Unit,
    onToggleAutoScenes: () -> Unit,
    onHideGift: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        color = CreamyCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, DeepInk),
        shadowElevation = 8.dp,
        modifier = Modifier
            .offset(x = dockXDp.dp, y = dockYDp.dp)
            .onSizeChanged { onSizeMeasured(it.width, it.height) }
            .widthIn(min = if (collapsed) 210.dp else 380.dp, max = 460.dp)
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
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "≡  Christmas Magic",
                    color = DeepInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockMiniBadge(
                        label = if (collapsed) "Развернуть ▸" else "Свернуть ▾",
                        bg = CreamyCard,
                        fg = DeepInk,
                        onClick = onToggleCollapse
                    )
                    DockMiniBadge(
                        label = "×",
                        bg = CrimsonRibbon,
                        fg = Color.White,
                        onClick = onExit
                    )
                }
            }

            if (!collapsed) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        world.actors.forEach { actor ->
                            DockChip(
                                label = actor.id.displayName,
                                active = actor.visible,
                                activeBg = PineLeaf,
                                onClick = { onToggleActor(actor.id) }
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockChip(
                            label = if (world.isPaused) "Гулять" else "Пауза",
                            active = !world.isPaused,
                            activeBg = CozyGinger,
                            onClick = onTogglePause
                        )
                        DockChip(
                            label = if (world.isSleeping) "Разбудить" else "Спать",
                            active = world.isSleeping,
                            activeBg = DeepInk,
                            onClick = onToggleSleep
                        )
                        DockChip(
                            label = if (world.showSnow) "Снег ✓" else "Снег",
                            active = world.showSnow,
                            activeBg = PineLeaf,
                            onClick = onToggleSnow
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(WarmParchment)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "−",
                                color = DeepInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .clickable { onScaleDelta(-0.1f) }
                                    .padding(horizontal = 4.dp)
                            )
                            Text(
                                text = "${(world.scaleMultiplier * 100).roundToInt()}%",
                                color = DeepInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "+",
                                color = DeepInk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .clickable { onScaleDelta(0.1f) }
                                    .padding(horizontal = 4.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockChip(
                            label = "Встреча",
                            active = world.activeScene == ActiveScene.SANTA_SNOWMAN_MEETING,
                            activeBg = StarlightGold,
                            activeFg = DeepInk,
                            onClick = { onTriggerScene(ActiveScene.SANTA_SNOWMAN_MEETING) }
                        )
                        DockChip(
                            label = "Ёлка и олень",
                            active = world.activeScene == ActiveScene.TREE_DEER_REUNION,
                            activeBg = StarlightGold,
                            activeFg = DeepInk,
                            onClick = { onTriggerScene(ActiveScene.TREE_DEER_REUNION) }
                        )
                        DockChip(
                            label = "Подарок!",
                            active = false,
                            activeBg = CrimsonRibbon,
                            onClick = { onTriggerScene(ActiveScene.GIFT_DROP) }
                        )
                        DockChip(
                            label = if (world.autoScenesEnabled) "Авто ✓" else "Авто",
                            active = world.autoScenesEnabled,
                            activeBg = PineLeaf,
                            onClick = onToggleAutoScenes
                        )
                        if (world.activeScene != ActiveScene.NONE) {
                            DockChip(
                                label = "Стоп",
                                active = true,
                                activeBg = CrimsonRibbon,
                                onClick = onStopScene
                            )
                        }
                        if (world.giftVisible) {
                            DockChip(
                                label = "Убрать дар",
                                active = true,
                                activeBg = CrimsonRibbon,
                                onClick = onHideGift
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockMiniBadge(
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, DeepInk),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DockChip(
    label: String,
    active: Boolean,
    activeBg: Color,
    activeFg: Color = Color.White,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) activeBg else WarmParchment,
        shape = RoundedCornerShape(9.dp),
        border = BorderStroke(1.dp, DeepInk.copy(alpha = 0.65f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (active) activeFg else DeepInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpriteFrame(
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
