package com.jihuadingyue.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.domain.formatCleanMoney
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.components.CategoryProportionSection
import com.jihuadingyue.app.ui.components.MonthlyForecastBarChart
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.CoralSoftBg
import com.jihuadingyue.app.ui.theme.StageAxisLine
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StagePureWhite
import com.jihuadingyue.app.ui.theme.StageSubtleFill
import com.jihuadingyue.app.ui.theme.TrialAmberBg
import com.jihuadingyue.app.ui.theme.TrialAmberFg
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ForecastScreen(
    uiState: AppUiState,
    onOpenCurrencyConverter: () -> Unit = {}
) {
    val forecast = uiState.forecast ?: return
    val budgetCap = uiState.settings.monthlyBudgetCapCny
    val overBudget = budgetCap > 0 && forecast.projectedFullMonthCny > budgetCap

    val accountDiagMap = remember(uiState.accountDiagnoses) {
        uiState.accountDiagnoses.associateBy { it.account.id }
    }

    val peakReason = remember(forecast.monthlyPoints, uiState.subscriptions) {
        val peakPt = forecast.monthlyPoints.maxByOrNull { it.totalAmountCny }
        val minVal = forecast.monthlyPoints.minOfOrNull { it.totalAmountCny } ?: 0.0
        if (peakPt != null && peakPt.totalAmountCny - minVal >= 5.0) {
            val nonMonthlySub = uiState.subscriptions.firstOrNull { sub ->
                !sub.status.isInactive &&
                    sub.autoRenew &&
                    sub.billingCycle != BillingCycle.MONTHLY &&
                    YearMonth.from(LocalDate.ofEpochDay(sub.nextBillingEpochDay)) == peakPt.yearMonth
            }
            nonMonthlySub?.let { "峰值含 ${it.name}" }
        } else null
    }

    val distinctTimeline = remember(forecast.upcomingTimeline) {
        val seen = mutableSetOf<Long>()
        forecast.upcomingTimeline.filter { seen.add(it.subscription.id) }.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "花费预测",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = StageInkPrimary,
                    letterSpacing = (-0.4).sp
                )
                Surface(
                    onClick = onOpenCurrencyConverter,
                    shape = RoundedCornerShape(50),
                    color = StagePureWhite.copy(alpha = 0.78f),
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = "汇率换算 · CNY ›",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 1. 单层纯净前景预测主舞台
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = StagePureWhite,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (overBudget) CoralSoftBg else StageSubtleFill
                    ) {
                        Text(
                            text = if (overBudget) "未来 30 天现金流 · 超预算参考线" else "未来 30 天预计现金流",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (overBudget) CoralAccent else StageInkSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = formatCleanMoney(forecast.next30DaysCny, CurrencyCode.CNY),
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 44.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Black,
                        color = StageInkPrimary,
                        letterSpacing = (-1.5).sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "折算月均 ${formatCleanMoney(forecast.normalizedMonthlyCny, CurrencyCode.CNY)} · 全年约 ${formatCleanMoney(forecast.normalizedYearlyCny, CurrencyCode.CNY)}",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 13.sp,
                        color = StageInkMuted,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    MonthlyForecastBarChart(
                        points = forecast.monthlyPoints,
                        peakReasonLabel = peakReason
                    )
                }
            }
        }

        // 2. 无框极简左轴时间流（统一以人民币 CNY 为主读数免心算对账，并以珊瑚红圆点贯通差额预警！）
        if (distinctTimeline.isNotEmpty()) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "近期扣款日程",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkMuted,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )

                    distinctTimeline.forEachIndexed { index, item ->
                        val isFirst = index == 0
                        val isLast = index == distinctTimeline.lastIndex
                        val dayLabel = if (item.daysFromToday <= 0L) "今日" else "${item.daysFromToday}天后"

                        val boundDiag = item.subscription.paymentAccountId?.let { accountDiagMap[it] }
                        val hasDeficitRisk = boundDiag?.account?.let { acct ->
                            acct.balanceMode == AccountBalanceMode.PREPAID &&
                                acct.alertEnabled &&
                                acct.balance < uiState.rates.convert(item.subscription.amount, item.subscription.currency, acct.currency) &&
                                item.daysFromToday <= boundDiag.lookaheadDays
                        } ?: false

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val axisLineColor = StageAxisLine
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val strokePx = 1.5.dp.toPx()
                                    if (!isFirst) drawLine(axisLineColor, Offset(cx, 0f), Offset(cx, cy), strokePx)
                                    if (!isLast) drawLine(axisLineColor, Offset(cx, cy), Offset(cx, size.height), strokePx)
                                    drawCircle(
                                        color = if (hasDeficitRisk) CoralAccent else Color(0xFF94A3B8),
                                        radius = if (hasDeficitRisk) 4.2.dp.toPx() else 3.5.dp.toPx(),
                                        center = Offset(cx, cy)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = dayLabel,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (hasDeficitRisk) CoralAccent else StageInkMuted,
                                modifier = Modifier
                                    .width(52.dp)
                                    .padding(vertical = 11.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.subscription.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StageInkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (item.isTrialConversion) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(5.dp),
                                            color = TrialAmberBg
                                        ) {
                                            Text(
                                                text = "试用转正",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TrialAmberFg,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // 统一本币 CNY 为主数值，外币附原币浅灰对照，145 + 11 + 21 = ¥177 免心算严丝合缝！
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (item.subscription.currency != CurrencyCode.CNY) {
                                        Text(
                                            text = formatCleanMoney(item.subscription.amount, item.subscription.currency),
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            fontSize = 12.sp,
                                            color = StageInkMuted
                                        )
                                    }
                                    Text(
                                        text = formatCleanMoney(item.amountCny, CurrencyCode.CNY),
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StageInkSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. 冷岩灰单色阶结构卡片
        if (forecast.categorySlices.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = StagePureWhite,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "分类月均占比",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary
                        )
                        CategoryProportionSection(slices = forecast.categorySlices)
                    }
                }
            }
        }
    }
}
