package com.jihuadingyue.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.domain.AccountBalanceDiagnosis
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.SubscriptionEngine
import com.jihuadingyue.app.domain.formatCleanMoney
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.components.ServiceMonogram
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.CoralSoftBg
import com.jihuadingyue.app.ui.theme.StageAccentBg
import com.jihuadingyue.app.ui.theme.StageAccentFg
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StagePureWhite
import com.jihuadingyue.app.ui.theme.StageSubtleFill
import com.jihuadingyue.app.ui.theme.TrialAmberBg
import com.jihuadingyue.app.ui.theme.TrialAmberFg
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun SubscriptionsScreen(
    uiState: AppUiState,
    onAddSubscription: () -> Unit = {},
    onEditSubscription: (SubscriptionEntity) -> Unit,
    @Suppress("UNUSED_PARAMETER") onTogglePause: (SubscriptionEntity) -> Unit,
    onSettleCharge: (SubscriptionEntity) -> Unit,
    onTopUpAccount: (PaymentAccountEntity, Double) -> Unit = { _, _ -> }
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<SubscriptionStatus?>(null) }
    var sortByMonthlyCost by remember { mutableIntStateOf(0) }

    val today = remember { LocalDate.now() }
    val accountDiagMap = remember(uiState.accountDiagnoses) {
        uiState.accountDiagnoses.associateBy { it.account.id }
    }

    val filtered = remember(uiState.subscriptions, searchQuery, statusFilter, sortByMonthlyCost, uiState.rates) {
        uiState.subscriptions
            .filter { sub ->
                val matchesQuery = searchQuery.isBlank() ||
                    sub.name.contains(searchQuery, ignoreCase = true) ||
                    sub.notes.contains(searchQuery, ignoreCase = true) ||
                    sub.category.labelCn.contains(searchQuery, ignoreCase = true)
                val matchesStatus = statusFilter == null || sub.status == statusFilter
                matchesQuery && matchesStatus
            }
            .let { list ->
                if (sortByMonthlyCost == 1) {
                    list.sortedByDescending { SubscriptionEngine.monthlyEquivalentCny(it, uiState.rates) }
                } else {
                    list.sortedWith(
                        compareBy<SubscriptionEntity> { it.status.isInactive }
                            .thenBy { it.nextBillingEpochDay }
                    )
                }
            }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "订阅清单",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = StageInkPrimary,
                    letterSpacing = (-0.4).sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { sortByMonthlyCost = if (sortByMonthlyCost == 0) 1 else 0 },
                        shape = CircleShape,
                        color = StagePureWhite.copy(alpha = 0.78f),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Sort,
                                contentDescription = null,
                                tint = StageInkSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (sortByMonthlyCost == 0) "最近到期" else "月均成本",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StageInkSecondary
                            )
                        }
                    }

                    Surface(
                        onClick = onAddSubscription,
                        shape = CircleShape,
                        color = StagePureWhite.copy(alpha = 0.85f),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "新增订阅",
                                tint = StageInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = StagePureWhite.copy(alpha = 0.80f),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = StageInkMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "搜索订阅名称、分类或备注",
                                    fontSize = 13.sp,
                                    color = StageInkMuted
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = 13.sp,
                                    color = StageInkPrimary
                                ),
                                cursorBrush = SolidColor(StageInkPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SegmentPill(
                        label = "全部 ${uiState.subscriptions.size}",
                        selected = statusFilter == null,
                        onClick = { statusFilter = null }
                    )
                    SubscriptionStatus.entries.forEach { st ->
                        val count = uiState.subscriptions.count { it.status == st }
                        if (count > 0 || statusFilter == st) {
                            SegmentPill(
                                label = "${st.labelCn} $count",
                                selected = statusFilter == st,
                                onClick = { statusFilter = if (statusFilter == st) null else st }
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        if (filtered.isEmpty()) {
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
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "暂无匹配的订阅计划",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkPrimary
                        )
                        Text(
                            text = "点击右上角「+」录入周期会员并关联专属扣款卡",
                            fontSize = 13.sp,
                            color = StageInkMuted
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { sub ->
                val dueDate = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
                val daysUntil = ChronoUnit.DAYS.between(today, dueDate)
                val monthlyEq = SubscriptionEngine.monthlyEquivalentCny(sub, uiState.rates)
                val accountDiag = sub.paymentAccountId?.let { accountDiagMap[it] }

                val shortfallAmount = accountDiag?.account?.let { acct ->
                    if (sub.autoRenew &&
                        acct.balanceMode == AccountBalanceMode.PREPAID &&
                        acct.alertEnabled &&
                        daysUntil <= accountDiag.lookaheadDays
                    ) {
                        val needed = uiState.rates.convert(sub.amount, sub.currency, acct.currency)
                        CurrencyRates.round2((needed - acct.balance).coerceAtLeast(0.0))
                    } else 0.0
                } ?: 0.0

                LightSubscriptionDirectoryCard(
                    subscription = sub,
                    daysUntil = daysUntil,
                    monthlyEquivalentCny = monthlyEq,
                    accountDiagnosis = accountDiag,
                    shortfallInAccountCurrency = shortfallAmount,
                    onClickEdit = { onEditSubscription(sub) },
                    onSettleCharge = { onSettleCharge(sub) },
                    onTopUpShortfall = {
                        accountDiag?.account?.let { acct ->
                            onTopUpAccount(acct, shortfallAmount)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) StageAccentBg else StagePureWhite.copy(alpha = 0.75f),
        shadowElevation = 0.dp
    ) {
        Text(
            text = label,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) StageAccentFg else StageInkSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

/**
 * 轻巧精制目录卡：
 * - 价格列与标题严格顶对齐 (Alignment.Top)；
 * - 左侧仅用纤巧 18dp 高的定制卡色微缩芯片呈现卡标（如 `VISA` / `ALIPAY` / `MASTER`），右侧自然排布 `美区虚拟卡 •• 4092`；
 * - 命中余额缺口时，右侧直接提供唯一珊瑚红行动按钮「补齐差额 $3.50」，消除“缺钱却让点确认已扣”的逻辑错配！
 */
@Composable
private fun LightSubscriptionDirectoryCard(
    subscription: SubscriptionEntity,
    daysUntil: Long,
    monthlyEquivalentCny: Double,
    accountDiagnosis: AccountBalanceDiagnosis?,
    shortfallInAccountCurrency: Double,
    onClickEdit: () -> Unit,
    onSettleCharge: () -> Unit,
    onTopUpShortfall: () -> Unit
) {
    val acct = accountDiagnosis?.account
    val cycleUnit = if (subscription.billingCycle == BillingCycle.CUSTOM_DAYS) {
        "${subscription.customCycleDays}天"
    } else {
        subscription.billingCycle.shortUnit
    }

    val dueText = when {
        subscription.status == SubscriptionStatus.CANCELLED -> "已取消订阅"
        subscription.status == SubscriptionStatus.PAUSED -> "已暂停"
        daysUntil < 0 -> "逾期${-daysUntil}天"
        daysUntil == 0L -> "今日扣款"
        subscription.status == SubscriptionStatus.TRIAL -> "${daysUntil}天后转正"
        else -> "${daysUntil}天后"
    }

    Surface(
        onClick = onClickEdit,
        shape = RoundedCornerShape(22.dp),
        color = StagePureWhite,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ServiceMonogram(
                        name = subscription.name,
                        category = subscription.category,
                        boxSize = 42.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = subscription.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = StageInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (subscription.status == SubscriptionStatus.TRIAL) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = TrialAmberBg
                                ) {
                                    Text(
                                        text = "免费试用",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TrialAmberFg,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (subscription.status == SubscriptionStatus.CANCELLED) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = CoralSoftBg
                                ) {
                                    Text(
                                        text = "已取消",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CoralAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (subscription.status == SubscriptionStatus.PAUSED) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = StageSubtleFill
                                ) {
                                    Text(
                                        text = "已暂停",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StageInkMuted,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = "$dueText · ${subscription.category.labelCn}${if (!subscription.autoRenew) " · 到期不续" else ""}",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            color = if (daysUntil <= 0L && !subscription.status.isInactive) {
                                CoralAccent
                            } else {
                                StageInkMuted
                            },
                            fontWeight = if (daysUntil <= 2L) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // 与标题严格顶对齐
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${formatCleanMoney(subscription.amount, subscription.currency)} / $cycleUnit",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = StageInkPrimary
                    )
                    if (!subscription.status.isInactive &&
                        (subscription.currency != CurrencyCode.CNY || subscription.billingCycle != BillingCycle.MONTHLY)
                    ) {
                        Text(
                            text = "≈ ${formatCleanMoney(monthlyEquivalentCny, CurrencyCode.CNY)} / 月",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 11.sp,
                            color = StageInkMuted
                        )
                    }
                }
            }

            // 纤巧定制卡色徽章 + 统一双圆点账户名 + 精准行动号召
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (acct != null) {
                        val badgeColor = Color(acct.colorHex)
                        val badgeFg = if (badgeColor.luminance() > 0.52f) StageInkPrimary else Color.White

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = badgeColor
                        ) {
                            Text(
                                text = acct.displayBadge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                letterSpacing = 0.6.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Text(
                            text = acct.displayTitle,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StageInkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    } else {
                        Text(
                            text = "未关联扣款卡",
                            fontSize = 12.sp,
                            color = StageInkMuted
                        )
                    }
                }

                when {
                    acct != null && shortfallInAccountCurrency > 0.0 -> {
                        Surface(
                            onClick = onTopUpShortfall,
                            shape = CircleShape,
                            color = CoralAccent
                        ) {
                            Text(
                                text = "补齐差额 ${formatCleanMoney(shortfallInAccountCurrency, acct.currency)}",
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    !subscription.status.isInactive && daysUntil <= 2L -> {
                        Surface(
                            onClick = onSettleCharge,
                            shape = CircleShape,
                            color = StageSubtleFill
                        ) {
                            Text(
                                text = "确认已扣",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StageInkPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
