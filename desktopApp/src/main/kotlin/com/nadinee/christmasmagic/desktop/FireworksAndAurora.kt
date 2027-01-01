package com.nadinee.christmasmagic.desktop

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class FireworkRocket(
    val xDp: Float,
    val yDp: Float,
    val vyDp: Float,
    val targetYDp: Float,
    val color: Color
)

data class FireworkSpark(
    val xDp: Float,
    val yDp: Float,
    val vxDp: Float,
    val vyDp: Float,
    val ageSec: Float,
    val maxAgeSec: Float,
    val color: Color,
    val sizeDp: Float
)

data class ConfettiPiece(
    val xDp: Float,
    val yDp: Float,
    val vxDp: Float,
    val vyDp: Float,
    val angle: Float,
    val spin: Float,
    val color: Color,
    val ageSec: Float,
    val maxAgeSec: Float = 2.6f
)

data class GiftWishCard(
    val text: String,
    val bonusText: String?,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 4.6f
)

val HOLIDAY_WISHES = listOf(
    "Пусть этот год принесёт лёгкость и тепло!",
    "Пусть сбудутся самые уютные мечты!",
    "Побольше смеха, встреч и вкусного какао!",
    "Пусть каждый день радует маленьким чудом!",
    "Счастья, вдохновения и ярких путешествий!",
    "Пусть рядом всегда будут любимые люди!",
    "Пусть все дела складываются играючи!",
    "Уюта дома, света в душе и чудес вокруг!",
    "Здоровья, гармонии и солнечных дней!",
    "Пусть задуманное получится лучше, чем ждали!"
)

val FIREWORK_COLORS = listOf(
    Color(0xFFF5B841),
    Color(0xFFE95B5B),
    Color(0xFF7CC6E8),
    Color(0xFF8CD96A),
    Color(0xFFD698FF),
    Color(0xFFFFF3C4)
)

fun createFireworkBurst(xDp: Float, yDp: Float, color: Color): List<FireworkSpark> {
    val count = 26
    return List(count) { i ->
        val angle = (i.toFloat() / count) * 2f * PI.toFloat() + (Random.nextFloat() - 0.5f) * 0.18f
        val speed = 75f + Random.nextFloat() * 145f
        FireworkSpark(
            xDp = xDp,
            yDp = yDp,
            vxDp = cos(angle) * speed,
            vyDp = sin(angle) * speed,
            ageSec = 0f,
            maxAgeSec = 0.85f + Random.nextFloat() * 0.55f,
            color = if (i % 4 == 0) Color(0xFFFFF9E6) else color,
            sizeDp = 3f + Random.nextFloat() * 3.5f
        )
    }
}

fun DrawScope.drawAuroraSky(timeSec: Float, alphaMultiplier: Float = 1f) {
    val w = size.width
    val bandHeight = (size.height * 0.28f).coerceAtMost(260.dp.toPx())
    val ribbons = listOf(
        Triple(Color(0xFF5AE2B8), 0.19f, 0.0f),
        Triple(Color(0xFF69BCEB), 0.15f, 2.1f),
        Triple(Color(0xFFB47CEE), 0.13f, 4.0f)
    )

    ribbons.forEachIndexed { idx, (color, baseAlpha, phase) ->
        val path = Path()
        val steps = 28
        val topOffset = idx * 14.dp.toPx()
        path.moveTo(0f, 0f)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * w
            val wave = sin(t * 5.2f + timeSec * (0.45f + idx * 0.1f) + phase) * 26.dp.toPx()
            val y = bandHeight * (0.58f + idx * 0.1f) + topOffset + wave
            path.lineTo(x, y)
        }
        path.lineTo(w, 0f)
        path.close()

        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = 0f),
                    color.copy(alpha = baseAlpha * alphaMultiplier),
                    color.copy(alpha = 0f)
                ),
                startY = 0f,
                endY = bandHeight + topOffset + 32.dp.toPx()
            )
        )
    }
}

fun DrawScope.drawFireworksOverlay(
    rockets: List<FireworkRocket>,
    sparks: List<FireworkSpark>
) {
    rockets.forEach { r ->
        val cx = r.xDp.dp.toPx()
        val cy = r.yDp.dp.toPx()
        drawLine(
            color = r.color.copy(alpha = 0.65f),
            start = Offset(cx, cy),
            end = Offset(cx, cy + 26.dp.toPx()),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = Color(0xFFFFF8E1), radius = 3.8.dp.toPx(), center = Offset(cx, cy))
    }

    sparks.forEach { s ->
        val life = (1f - s.ageSec / s.maxAgeSec).coerceIn(0f, 1f)
        val cx = s.xDp.dp.toPx()
        val cy = s.yDp.dp.toPx()
        val radius = s.sizeDp.dp.toPx() * (0.45f + 0.55f * life)
        val tailX = cx - s.vxDp * 0.03f * density
        val tailY = cy - s.vyDp * 0.03f * density

        drawLine(
            color = s.color.copy(alpha = life * 0.55f),
            start = Offset(tailX, tailY),
            end = Offset(cx, cy),
            strokeWidth = (radius * 0.9f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )
        drawCircle(color = s.color.copy(alpha = life), radius = radius, center = Offset(cx, cy))
    }
}

fun DrawScope.drawConfettiOverlay(pieces: List<ConfettiPiece>) {
    pieces.forEach { c ->
        val life = (1f - c.ageSec / c.maxAgeSec).coerceIn(0f, 1f)
        val cx = c.xDp.dp.toPx()
        val cy = c.yDp.dp.toPx()
        val hw = 5.dp.toPx()
        val hh = 2.8.dp.toPx()
        val cs = cos(c.angle)
        val sn = sin(c.angle)

        val path = Path().apply {
            moveTo(cx + (-hw * cs - -hh * sn), cy + (-hw * sn + -hh * cs))
            lineTo(cx + (hw * cs - -hh * sn), cy + (hw * sn + -hh * cs))
            lineTo(cx + (hw * cs - hh * sn), cy + (hw * sn + hh * cs))
            lineTo(cx + (-hw * cs - hh * sn), cy + (-hw * sn + hh * cs))
            close()
        }
        drawPath(path, color = c.color.copy(alpha = life))
        drawPath(path, color = Color(0xFF3A261E).copy(alpha = life * 0.35f), style = Stroke(width = 1f))
    }
}
