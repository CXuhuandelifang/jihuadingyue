package com.jihuadingyue.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jihuadingyue.app.data.model.SubscriptionCategory

/**
 * 方案 C 定制几何服务纹章（第 2 轮精修：提升内部图形占空比至 64%，加入细腻淡色衬底，消除“大框小贴纸”失衡感）。
 */
@Composable
fun ServiceMonogram(
    name: String,
    category: SubscriptionCategory,
    modifier: Modifier = Modifier,
    boxSize: Dp = 46.dp
) {
    val lower = name.lowercase()
    val accent = when {
        "chatgpt" in lower || "openai" in lower -> Color(0xFF0E9F6E)
        "claude" in lower -> Color(0xFFC96442)
        "apple music" in lower || "music" in lower -> Color(0xFFE5484D)
        "spotify" in lower -> Color(0xFF16A34A)
        "icloud" in lower || "cloud" in lower -> Color(0xFF0284C7)
        "youtube" in lower || "netflix" in lower -> Color(0xFFDC2626)
        "bilibili" in lower || "b站" in lower -> Color(0xFF0096C7)
        else -> when (category) {
            SubscriptionCategory.AI_SAAS -> Color(0xFF0E9F6E)
            SubscriptionCategory.ENTERTAINMENT -> Color(0xFFE5484D)
            SubscriptionCategory.CLOUD_SERVER -> Color(0xFF0284C7)
            SubscriptionCategory.GAMING -> Color(0xFF4F46E5)
            SubscriptionCategory.LIFE_SHOPPING -> Color(0xFFB45309)
            SubscriptionCategory.TELECOM_UTILITY -> Color(0xFF0D9488)
            SubscriptionCategory.OTHER -> Color(0xFF475569)
        }
    }

    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.18f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(boxSize * 0.64f)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            when {
                category == SubscriptionCategory.AI_SAAS -> {
                    val r = w * 0.25f
                    val orbit = w * 0.18f
                    for (i in 0 until 6) {
                        rotate(degrees = i * 60f, pivot = center) {
                            drawCircle(
                                color = accent,
                                radius = r,
                                center = Offset(center.x, center.y - orbit),
                                style = stroke
                            )
                        }
                    }
                }

                "music" in lower || "spotify" in lower -> {
                    val heights = listOf(0.38f, 0.76f, 0.96f, 0.64f, 0.42f)
                    val barW = w * 0.115f
                    val gap = (w - barW * heights.size) / (heights.size - 1)
                    heights.forEachIndexed { idx, ratio ->
                        val bh = h * ratio
                        val x = idx * (barW + gap)
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(x, (h - bh) / 2f),
                            size = Size(barW, bh),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }

                category == SubscriptionCategory.ENTERTAINMENT -> {
                    val playPath = Path().apply {
                        moveTo(w * 0.30f, h * 0.20f)
                        lineTo(w * 0.78f, h * 0.50f)
                        lineTo(w * 0.30f, h * 0.80f)
                        close()
                    }
                    drawPath(path = playPath, color = accent)
                }

                category == SubscriptionCategory.CLOUD_SERVER -> {
                    val cloudPath = Path().apply {
                        moveTo(w * 0.20f, h * 0.74f)
                        lineTo(w * 0.80f, h * 0.74f)
                        cubicTo(w * 0.96f, h * 0.74f, w * 0.96f, h * 0.46f, w * 0.78f, h * 0.45f)
                        cubicTo(w * 0.74f, h * 0.20f, w * 0.38f, h * 0.18f, w * 0.32f, h * 0.42f)
                        cubicTo(w * 0.10f, h * 0.43f, w * 0.06f, h * 0.74f, w * 0.20f, h * 0.74f)
                    }
                    drawPath(path = cloudPath, color = accent, style = stroke)
                }

                category == SubscriptionCategory.LIFE_SHOPPING -> {
                    val diamond = Path().apply {
                        moveTo(w * 0.50f, h * 0.10f)
                        lineTo(w * 0.90f, h * 0.50f)
                        lineTo(w * 0.50f, h * 0.90f)
                        lineTo(w * 0.10f, h * 0.50f)
                        close()
                    }
                    drawPath(path = diamond, color = accent, style = stroke)
                    drawCircle(color = accent, radius = w * 0.12f, center = center)
                }

                else -> {
                    drawCircle(color = accent, radius = w * 0.40f, style = stroke)
                    drawCircle(color = accent, radius = w * 0.15f)
                }
            }
        }
    }
}
