package com.jihuadingyue.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.domain.CategorySpendSlice
import com.jihuadingyue.app.domain.MonthlyForecastPoint
import com.jihuadingyue.app.domain.formatCleanMoney
import com.jihuadingyue.app.ui.theme.LocalIsDarkTheme
import com.jihuadingyue.app.ui.theme.PocketNavyDeep
import com.jihuadingyue.app.ui.theme.StageAccentBg
import com.jihuadingyue.app.ui.theme.StageHairline
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary

private val MonochromeSlatePaletteLight = listOf(
    Color(0xFF0F2342),
    Color(0xFF334E68),
    Color(0xFF64748B),
    Color(0xFF94A3B8),
    Color(0xFFCBD5E1)
)

private val MonochromeSlatePaletteDark = listOf(
    Color(0xFFE2E8F0),
    Color(0xFF93C5FD),
    Color(0xFF60A5FA),
    Color(0xFF64748B),
    Color(0xFF334155)
)

/**
 * 6 个月现金流柱状图（精确修复柱顶数值锚点：每个数值标签紧贴对应柱顶上方 5dp，绝不悬空错位）
 */
@Composable
fun MonthlyForecastBarChart(
    points: List<MonthlyForecastPoint>,
    peakReasonLabel: String? = null,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val peakIndex = remember(points) {
        val max = points.maxOf { it.totalAmountCny }
        val min = points.minOf { it.totalAmountCny }
        if (max - min >= 5.0) points.indexOfFirst { it.totalAmountCny == max } else -1
    }

    var selectedIndex by remember { mutableIntStateOf(if (peakIndex >= 0) peakIndex else 0) }
    val safeSelected = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[safeSelected]
    val maxVal = points.maxOf { it.totalAmountCny }.coerceAtLeast(10.0)
    val maxBarHeightDp = 84f

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selectedPoint.yearMonth.monthValue}月预计 ${formatCleanMoney(selectedPoint.totalAmountCny, CurrencyCode.CNY)} · ${selectedPoint.chargeCount}笔",
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = StageInkSecondary
            )

            if (safeSelected == peakIndex && !peakReasonLabel.isNullOrBlank()) {
                Text(
                    text = peakReasonLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = StageInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 柱体 + 紧贴柱顶的数值标签
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            points.forEachIndexed { idx, point ->
                val isSelected = idx == safeSelected
                val isPeak = idx == peakIndex
                val showTopLabel = isSelected || isPeak || idx == 0
                val totalRatio = (point.totalAmountCny / maxVal).toFloat().coerceIn(0.10f, 1f)
                val barDp = (maxBarHeightDp * totalRatio).dp

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { selectedIndex = idx },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (showTopLabel) {
                        Text(
                            text = "¥${point.totalAmountCny.toInt()}",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 11.sp,
                            color = if (isSelected) StageInkPrimary else StageInkMuted,
                            fontWeight = if (isSelected || isPeak) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                    }
                    val isDark = LocalIsDarkTheme.current
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(barDp)
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                            .background(
                                when {
                                    isSelected -> StageAccentBg
                                    isPeak -> if (isDark) Color(0xFF64748B) else Color(0xFF475569)
                                    else -> if (isDark) Color(0xFF283852) else Color(0xFFD5DDE7)
                                }
                            )
                    )
                }
            }
        }

        // 底部极淡基准横线增强图表秩序感
        HorizontalDivider(thickness = 1.dp, color = StageHairline)
        Spacer(modifier = Modifier.height(6.dp))

        // 月份刻度行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            points.forEachIndexed { idx, point ->
                val isSelected = idx == safeSelected
                Text(
                    text = if (idx == 0) "本月" else "${point.yearMonth.monthValue}月",
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) StageInkPrimary else StageInkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedIndex = idx }
                )
            }
        }
    }
}

@Composable
fun CategoryProportionSection(
    slices: List<CategorySpendSlice>,
    modifier: Modifier = Modifier
) {
    if (slices.isEmpty()) return

    val palette = if (LocalIsDarkTheme.current) MonochromeSlatePaletteDark else MonochromeSlatePaletteLight

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            slices.forEachIndexed { index, slice ->
                val barColor = palette[index % palette.size]
                Box(
                    modifier = Modifier
                        .weight(slice.ratio.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .background(barColor)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            slices.forEachIndexed { index, slice ->
                val dotColor = palette[index % palette.size]
                val pct = (slice.ratio * 100).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = slice.category.labelCn,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = StageInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${slice.activeCount}项",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            color = StageInkMuted
                        )
                    }

                    Text(
                        text = "$pct%",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        color = StageInkMuted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(42.dp)
                    )

                    Text(
                        text = "${formatCleanMoney(slice.monthlyEquivalentCny, CurrencyCode.CNY)} / 月",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkPrimary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(96.dp)
                    )
                }
            }
        }
    }
}
