package com.jihuadingyue.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.domain.AccountBalanceDiagnosis
import com.jihuadingyue.app.domain.AccountHealthStatus
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.DueReminderItem
import com.jihuadingyue.app.domain.DueUrgency
import com.jihuadingyue.app.domain.UpcomingChargeItem
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.components.PresetSubscriptionTemplate
import com.jihuadingyue.app.ui.components.ServiceMonogram
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.CoralSoftBg
import com.jihuadingyue.app.ui.theme.HealthyGreen
import com.jihuadingyue.app.ui.theme.HealthySoftBg
import com.jihuadingyue.app.ui.theme.PocketNavyDeep
import com.jihuadingyue.app.ui.theme.StageAccentBg
import com.jihuadingyue.app.ui.theme.StageAccentFg
import com.jihuadingyue.app.ui.theme.StageAxisLine
import com.jihuadingyue.app.ui.theme.StageDividerSoft
import com.jihuadingyue.app.ui.theme.StageHairline
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StagePureWhite
import com.jihuadingyue.app.ui.theme.StageSubtleFill
import com.jihuadingyue.app.ui.theme.TrialAmberBg
import com.jihuadingyue.app.ui.theme.TrialAmberFg
import com.jihuadingyue.app.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

internal sealed interface SpotlightCardModel {
    data class SubscriptionSpotlight(
        val subscription: SubscriptionEntity,
        val daysUntil: Long,
        val tagLabel: String,
        val isTrial: Boolean,
        val isOverdueOrToday: Boolean,
        val amountCny: Double,
        val account: PaymentAccountEntity?,
        val accountDiagnosis: AccountBalanceDiagnosis?,
        val singleChargeShortfall: Double
    ) : SpotlightCardModel

    data class StandaloneAccountSpotlight(
        val diagnosis: AccountBalanceDiagnosis
    ) : SpotlightCardModel
}

private fun formatCleanMoney(amount: Double, currency: CurrencyCode): String {
    val sign = if (amount < 0) "-" else ""
    val absVal = abs(amount)
    val roundedLong = absVal.toLong()
    val isWhole = abs(absVal - roundedLong.toDouble()) < 0.005
    val numberPart = if (isWhole) {
        String.format(Locale.US, "%,d", roundedLong)
    } else {
        String.format(Locale.US, "%,.2f", absVal)
    }
    return "$sign${currency.symbol}$numberPart"
}

@Composable
fun DashboardScreen(
    uiState: AppUiState,
    onAddWithTemplate: (PresetSubscriptionTemplate?) -> Unit,
    onEditSubscription: (SubscriptionEntity) -> Unit,
    onSettleSubscription: (SubscriptionEntity) -> Unit,
    onCancelSubscription: (SubscriptionEntity) -> Unit = {},
    onTopUpAccount: (PaymentAccountEntity, Double) -> Unit,
    onNavigateToAccounts: () -> Unit,
    onNavigateToForecast: () -> Unit,
    onLoadDemoData: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onTriggerNotificationTest: () -> Unit = {},
    initialPageIndex: Int = 0
) {
    val forecast = uiState.forecast
    val diagByAccountId = remember(uiState.accountDiagnoses) {
        uiState.accountDiagnoses.associateBy { it.account.id }
    }

    val stageCards = remember(
        uiState.dueReminders,
        uiState.accountDiagnoses,
        uiState.rates
    ) {
        val list = mutableListOf<SpotlightCardModel>()
        val coveredAccountIds = mutableSetOf<Long>()

        val urgentReminders = uiState.dueReminders
            .filter { rem ->
                val diag = rem.boundAccount?.id?.let { id -> diagByAccountId[id] }
                val hasAccountIssue = rem.willCauseAccountShortfall ||
                    diag?.healthStatus == AccountHealthStatus.DEFICIT
                hasAccountIssue ||
                    rem.urgency == DueUrgency.TRIAL_ENDING ||
                    rem.daysUntilDue <= 2L
            }
            .sortedWith(
                compareByDescending<DueReminderItem> {
                    val diag = it.boundAccount?.id?.let { id -> diagByAccountId[id] }
                    it.willCauseAccountShortfall || diag?.healthStatus == AccountHealthStatus.DEFICIT
                }
                    .thenBy { it.daysUntilDue }
                    .thenByDescending { it.urgency == DueUrgency.TRIAL_ENDING }
            )

        for (rem in urgentReminders) {
            val sub = rem.subscription
            val acct = rem.boundAccount
            val diag = acct?.id?.let { diagByAccountId[it] }
            if (acct != null) coveredAccountIds.add(acct.id)

            val shortfall = if (
                acct != null &&
                sub.autoRenew &&
                acct.balanceMode == AccountBalanceMode.PREPAID &&
                acct.alertEnabled
            ) {
                val needed = uiState.rates.convert(sub.amount, sub.currency, acct.currency)
                val directGap = CurrencyRates.round2((needed - acct.balance).coerceAtLeast(0.0))
                maxOf(directGap, diag?.shortfallInAccountCurrency ?: 0.0)
            } else 0.0

            val tag = when {
                rem.daysUntilDue < 0 -> "已到期 · 待确认入账"
                rem.urgency == DueUrgency.TRIAL_ENDING -> "免费试用 · 即将转正"
                rem.daysUntilDue == 0L -> "今日到期 · 自动续费"
                else -> "即将续费 · 订阅扣款"
            }

            list.add(
                SpotlightCardModel.SubscriptionSpotlight(
                    subscription = sub,
                    daysUntil = rem.daysUntilDue,
                    tagLabel = tag,
                    isTrial = sub.status == SubscriptionStatus.TRIAL,
                    isOverdueOrToday = rem.daysUntilDue <= 0L,
                    amountCny = rem.amountCny,
                    account = acct,
                    accountDiagnosis = diag,
                    singleChargeShortfall = shortfall
                )
            )
        }

        uiState.accountDiagnoses
            .filter { it.healthStatus == AccountHealthStatus.DEFICIT && it.account.id !in coveredAccountIds }
            .forEach { diag ->
                list.add(SpotlightCardModel.StandaloneAccountSpotlight(diag))
            }

        list
    }

    val hasActiveSubscriptions = remember(uiState.subscriptions) {
        uiState.subscriptions.any { !it.status.isInactive }
    }

    val safeInitialPage = initialPageIndex.coerceIn(0, (stageCards.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(
        initialPage = safeInitialPage,
        pageCount = { stageCards.size.coerceAtLeast(1) }
    )
    val coroutineScope = rememberCoroutineScope()

    val stageSubIds = remember(stageCards) {
        stageCards.mapNotNull { (it as? SpotlightCardModel.SubscriptionSpotlight)?.subscription?.id }.toSet()
    }

    val distinctUpcomingOutsideStage = remember(forecast?.upcomingTimeline, stageSubIds) {
        val seenIds = stageSubIds.toMutableSet()
        forecast?.upcomingTimeline.orEmpty().filter { item ->
            seenIds.add(item.subscription.id)
        }
    }
    val timelineItems = remember(distinctUpcomingOutsideStage) {
        distinctUpcomingOutsideStage.take(3)
    }

    val monthlyAvgInt = forecast?.normalizedMonthlyCny?.toInt() ?: 0
    val overBudget = forecast != null &&
        uiState.settings.monthlyBudgetCapCny > 0 &&
        forecast.projectedFullMonthCny > uiState.settings.monthlyBudgetCapCny

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp)
    ) {
        // 1. 顶部半透轻胶囊栏（无外阴影、无描边噪音，把纯白聚光留给主舞台）
        item {
            TopWhisperBar(
                monthlyAvgInt = monthlyAvgInt,
                overBudget = overBudget,
                onClickMonthlyCapsule = onNavigateToForecast,
                onQuickAdd = { onAddWithTemplate(null) }
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        // 2. 黄金中区：前景聚光舞台与叠层卡夹
        item {
            when {
                stageCards.isNotEmpty() -> {
                    val stagePageSize = remember(stageCards.size) {
                        if (stageCards.size > 1) {
                            object : PageSize {
                                override fun Density.calculateMainAxisPageSize(
                                    availableSpace: Int,
                                    pageSpacing: Int
                                ): Int = availableSpace - 22.dp.roundToPx()
                            }
                        } else {
                            PageSize.Fill
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        // 左右对称 20.dp 基准线：1/2 左齐右露次卡，滑至 2/2 自动右齐左露前卡，彻底解决末卡左塌！
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        pageSize = stagePageSize,
                        pageSpacing = 10.dp,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val model = stageCards[page]
                        val isCurrent = page == pagerState.currentPage
                        val originX = if (page < pagerState.currentPage) 1f else 0f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(originX, 0.5f)
                                    val scale = if (isCurrent) 1f else 0.95f
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .clickable(enabled = !isCurrent) {
                                    coroutineScope.launch { pagerState.animateScrollToPage(page) }
                                }
                        ) {
                            when (model) {
                                is SpotlightCardModel.SubscriptionSpotlight -> {
                                    SubscriptionLayeredStageCard(
                                        model = model,
                                        pageIndex = page,
                                        totalPages = stageCards.size,
                                        contentAlpha = if (isCurrent) 1f else 0f,
                                        privacyMask = uiState.settings.privacyMaskAmounts,
                                        onEditSubscription = { onEditSubscription(model.subscription) },
                                        onSettleCharge = { onSettleSubscription(model.subscription) },
                                        onCancelSubscription = { onCancelSubscription(model.subscription) },
                                        onTopUpAccount = { acc, shortfall ->
                                            onTopUpAccount(acc, shortfall)
                                        },
                                        onBindOrManageAccount = onNavigateToAccounts
                                    )
                                }

                                is SpotlightCardModel.StandaloneAccountSpotlight -> {
                                    StandaloneAccountStageCard(
                                        diagnosis = model.diagnosis,
                                        pageIndex = page,
                                        totalPages = stageCards.size,
                                        contentAlpha = if (isCurrent) 1f else 0f,
                                        onTopUp = {
                                            onTopUpAccount(
                                                model.diagnosis.account,
                                                model.diagnosis.shortfallInAccountCurrency
                                            )
                                        },
                                        onManageAccounts = onNavigateToAccounts
                                    )
                                }
                            }
                        }
                    }
                }

                hasActiveSubscriptions -> {
                    val nearestDays = distinctUpcomingOutsideStage.firstOrNull()?.daysFromToday
                    AllClearCollapsedStageCard(
                        nearestDays = nearestDays,
                        accountCount = uiState.accounts.size,
                        totalBalanceCny = uiState.accountDiagnoses.sumOf { it.balanceInCny },
                        privacyMask = uiState.settings.privacyMaskAmounts,
                        onManageAccounts = onNavigateToAccounts
                    )
                }

                else -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    ZeroSubscriptionOnboardingStage(
                        accountCount = uiState.accounts.size,
                        totalBalanceCny = uiState.accountDiagnoses.sumOf { it.balanceInCny },
                        onAddSubscription = { onAddWithTemplate(null) },
                        onManageAccounts = onNavigateToAccounts,
                        onLoadDemoData = onLoadDemoData
                    )
                }
            }
        }

        // 3. 下层极简左轴时间流
        if (timelineItems.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(34.dp))
                MinimalTimelineStream(
                    items = timelineItems,
                    remainingHiddenCount = (distinctUpcomingOutsideStage.size - timelineItems.size).coerceAtLeast(0),
                    onClickItem = { sub -> onEditSubscription(sub) },
                    onViewAllForecast = onNavigateToForecast
                )
            }
        }
    }
}

@Composable
private fun TopWhisperBar(
    monthlyAvgInt: Int,
    overBudget: Boolean,
    onClickMonthlyCapsule: () -> Unit,
    onQuickAdd: () -> Unit
) {
    val whisperSurface = StagePureWhite.copy(alpha = 0.78f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Surface(
            onClick = onClickMonthlyCapsule,
            shape = CircleShape,
            color = whisperSurface,
            shadowElevation = 0.dp,
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = StageInkMuted,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "计划订阅 · 月均 ¥$monthlyAvgInt",
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StageInkPrimary,
                    letterSpacing = 0.1.sp
                )
                if (overBudget) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(CoralAccent)
                    )
                }
            }
        }

        Surface(
            onClick = onQuickAdd,
            shape = CircleShape,
            color = whisperSurface,
            shadowElevation = 0.dp,
            modifier = Modifier
                .size(36.dp)
                .align(Alignment.CenterEnd)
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

/**
 * 纯净定向光影双层物理叠卡容器：
 * - 上层纯白舞台卡 (`#FFFFFF`) 无灰描边、无外溢顶晕，直接与 `#EFF2F5` 浅雾灰画布利落相接；
 * - 下层深海蓝实体卡夹向上咬合 24.dp 承接白卡底部圆角，内部交界处带短距压叠暗影，外部环境阴影仅落在底沿。
 */
@Composable
private fun PhysicalWalletStackContainer(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") pocketColor: Color = PocketNavyDeep,
    compactPocket: Boolean = false,
    stageContent: @Composable () -> Unit,
    pocketContent: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = StagePureWhite,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            stageContent()
            HorizontalDivider(
                thickness = 1.dp,
                color = StageDividerSoft,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 24.dp,
                        end = 24.dp,
                        top = if (compactPocket) 14.dp else 16.dp,
                        bottom = if (compactPocket) 16.dp else 20.dp
                    )
            ) {
                pocketContent()
            }
        }
    }
}

@Composable
private fun SubscriptionLayeredStageCard(
    model: SpotlightCardModel.SubscriptionSpotlight,
    pageIndex: Int,
    totalPages: Int,
    contentAlpha: Float = 1f,
    privacyMask: Boolean = false,
    onEditSubscription: () -> Unit,
    onSettleCharge: () -> Unit,
    onCancelSubscription: () -> Unit,
    onTopUpAccount: (PaymentAccountEntity, Double) -> Unit,
    onBindOrManageAccount: () -> Unit
) {
    val sub = model.subscription
    val acct = model.account
    val diag = model.accountDiagnosis
    val hasDeficit = model.singleChargeShortfall > 0.0 || diag?.healthStatus == AccountHealthStatus.DEFICIT
    val isLowLine = !hasDeficit && diag?.healthStatus == AccountHealthStatus.BELOW_SAFETY_LINE

    val countdownHeadline = when {
        model.daysUntil < 0 -> "逾期${-model.daysUntil}天"
        model.daysUntil == 0L -> "今日扣款"
        else -> "${model.daysUntil}天后"
    }

    val (pillBg, pillFg) = when {
        model.isOverdueOrToday -> CoralSoftBg to CoralAccent
        model.isTrial -> TrialAmberBg to TrialAmberFg
        else -> StageSubtleFill to StageInkSecondary
    }
    val cardPocketColor = acct?.let { Color(it.colorHex) } ?: PocketNavyDeep
    val pocketFg = if (cardPocketColor.luminance() > 0.52f) StageInkPrimary else Color.White

    PhysicalWalletStackContainer(
        pocketColor = cardPocketColor,
        stageContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha }
                    .clickable(enabled = contentAlpha > 0.5f) { onEditSubscription() }
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pillBg
                    ) {
                        Text(
                            text = model.tagLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = pillFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    if (totalPages > 1) {
                        Text(
                            text = "${pageIndex + 1} / $totalPages",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = countdownHeadline,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 46.sp,
                    lineHeight = 50.sp,
                    fontWeight = FontWeight.Black,
                    color = StageInkPrimary,
                    letterSpacing = (-1.6).sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ServiceMonogram(
                        name = sub.name,
                        category = sub.category,
                        boxSize = 46.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sub.name,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val cycleText = if (sub.billingCycle.name == "CUSTOM_DAYS") {
                            "${sub.customCycleDays}天"
                        } else {
                            sub.billingCycle.shortUnit
                        }
                        val cnyHint = if (sub.currency != CurrencyCode.CNY && model.amountCny > 0) {
                            " · ≈ ¥${model.amountCny.toInt()}"
                        } else ""
                        Text(
                            text = "${formatCleanMoney(sub.amount, sub.currency)} / $cycleText$cnyHint",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 14.sp,
                            color = StageInkMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        pocketContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (acct != null) {
                        val badgeFg = if (cardPocketColor.luminance() > 0.52f) StageInkPrimary else Color.White
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = cardPocketColor
                            ) {
                                Text(
                                    text = acct.displayBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    letterSpacing = 0.5.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = acct.displayTitle,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = StageInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = when {
                                acct.balanceMode == AccountBalanceMode.CREDIT_AUTOPAY -> "免充值代扣"
                                privacyMask -> "余额 ••••"
                                else -> "余额 ${formatCleanMoney(acct.balance, acct.currency)}"
                            },
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkPrimary
                        )
                    } else {
                        Text(
                            text = "未绑定扣款卡 · 点击关联以启用差额预警",
                            fontSize = 12.sp,
                            color = StageInkMuted,
                            modifier = Modifier.clickable { onBindOrManageAccount() }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (acct != null && (hasDeficit || isLowLine)) {
                        val primaryBtnText = if (hasDeficit) {
                            "补齐差额 ${formatCleanMoney(model.singleChargeShortfall, acct.currency)}"
                        } else {
                            "补充至安全线"
                        }
                        Button(
                            onClick = { onTopUpAccount(acct, model.singleChargeShortfall) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAccent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                            modifier = Modifier.weight(1.18f)
                        ) {
                            Text(
                                text = primaryBtnText,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onSettleCharge,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, StageHairline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = StageSubtleFill,
                                contentColor = StageInkPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier.weight(0.82f)
                        ) {
                            Text(
                                text = "确认已扣",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (model.isTrial) {
                        Button(
                            onClick = onCancelSubscription,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAccent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier.weight(1.18f)
                        ) {
                            Text(
                                text = "取消试用订阅",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onSettleCharge,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, StageHairline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = StageSubtleFill,
                                contentColor = StageInkPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier.weight(0.82f)
                        ) {
                            Text(
                                text = "保留转正",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Button(
                            onClick = onSettleCharge,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StageAccentBg,
                                contentColor = StageAccentFg
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "确认已扣",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onEditSubscription,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, StageHairline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = StageSubtleFill,
                                contentColor = StageInkPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 11.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "编辑计划",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun StandaloneAccountStageCard(
    diagnosis: AccountBalanceDiagnosis,
    pageIndex: Int,
    totalPages: Int,
    contentAlpha: Float = 1f,
    onTopUp: () -> Unit,
    onManageAccounts: () -> Unit
) {
    val acct = diagnosis.account
    val cardPocketColor = Color(acct.colorHex)

    PhysicalWalletStackContainer(
        pocketColor = cardPocketColor,
        stageContent = {
            Column(
                modifier = Modifier
                    .graphicsLayer { alpha = contentAlpha }
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CoralSoftBg
                    ) {
                        Text(
                            text = "扣款账户 · 余额缺口",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (totalPages > 1) {
                        Text(
                            text = "${pageIndex + 1} / $totalPages",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = formatCleanMoney(acct.balance, acct.currency),
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    color = StageInkPrimary,
                    letterSpacing = (-1.4).sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "${acct.name} · 待补缺口 ${formatCleanMoney(diagnosis.shortfallInAccountCurrency, acct.currency)}",
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 14.sp,
                    color = StageInkSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        pocketContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = contentAlpha },
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTopUp,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAccent, contentColor = Color.White),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1.18f)
                ) {
                    Text("补充账户余额", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onManageAccounts,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, StageHairline),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = StageSubtleFill,
                        contentColor = StageInkPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(0.82f)
                ) {
                    Text("账户详情", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    )
}

@Composable
private fun AllClearCollapsedStageCard(
    nearestDays: Long?,
    accountCount: Int,
    totalBalanceCny: Double,
    privacyMask: Boolean = false,
    onManageAccounts: () -> Unit
) {
    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
        PhysicalWalletStackContainer(
            compactPocket = true,
            stageContent = {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = HealthySoftBg
                    ) {
                        Text(
                            text = "全局状态平顺",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HealthyGreen,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "近期扣款均已就绪",
                        fontSize = 29.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkPrimary,
                        letterSpacing = (-0.5).sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (nearestDays != null) {
                            "下一笔续费在 ${nearestDays}天后，所有绑定扣款卡余额充裕，无需任何操作。"
                        } else {
                            "所有生效订阅与绑定扣款账户均高于安全水位。"
                        },
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = StageInkMuted
                    )
                }
            },
            pocketContent = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onManageAccounts() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${accountCount}张扣款卡水位充足",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = StageInkSecondary
                    )
                    Surface(
                        onClick = onManageAccounts,
                        shape = CircleShape,
                        color = StageSubtleFill
                    ) {
                        Text(
                            text = if (privacyMask) "总可用 ¥ •••• · 查看 ›" else "总可用 ${formatCleanMoney(totalBalanceCny, CurrencyCode.CNY)} ›",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ZeroSubscriptionOnboardingStage(
    accountCount: Int,
    totalBalanceCny: Double,
    onAddSubscription: () -> Unit,
    onManageAccounts: () -> Unit,
    onLoadDemoData: () -> Unit = {}
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        PhysicalWalletStackContainer(
            stageContent = {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StageSubtleFill
                    ) {
                        Text(
                            text = "开始建立订阅账本",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "录入第一笔周期订阅",
                        fontSize = 29.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkPrimary,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "关联虚拟卡或电子钱包，在扣款前提前捕获外币差额与试用转正。",
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = StageInkMuted
                    )
                }
            },
            pocketContent = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (accountCount > 0) "${accountCount}个账户 · ${formatCleanMoney(totalBalanceCny, CurrencyCode.CNY)}"
                        else "可先录入扣款卡余额",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 13.sp,
                        color = StageInkSecondary,
                        modifier = Modifier.clickable { onManageAccounts() }
                    )
                    Button(
                        onClick = onAddSubscription,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = StageAccentBg, contentColor = StageAccentFg),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text("新增订阅", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        val hints = listOf(
            "到期前" to "自动核算绑定虚拟卡或钱包差额",
            "试用期" to "转正扣费前提前发出防忘退订提醒",
            "纯离线" to "零联网权限，所有卡号与账单仅存本机"
        )
        hints.forEachIndexed { idx, (tag, desc) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val axisLineColor = StageAxisLine
                Box(modifier = Modifier.width(18.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawLine(
                            color = axisLineColor.copy(alpha = 0.7f),
                            start = Offset(cx, if (idx == 0) cy else 0f),
                            end = Offset(cx, if (idx == hints.lastIndex) cy else size.height),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                        drawCircle(color = axisLineColor, radius = 3.2.dp.toPx(), center = Offset(cx, cy))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = tag,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StageInkMuted,
                    modifier = Modifier.width(52.dp).padding(vertical = 11.dp)
                )
                Text(
                    text = desc,
                    fontSize = 13.sp,
                    color = StageInkMuted,
                    modifier = Modifier.padding(vertical = 11.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            onClick = onLoadDemoData,
            shape = RoundedCornerShape(18.dp),
            color = StagePureWhite,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "想先预览差额告警与趋势图表？",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkPrimary
                    )
                    Text(
                        text = "可一键载入示例账本，随时可在设置中清空",
                        fontSize = 11.sp,
                        color = StageInkMuted
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = StageSubtleFill
                ) {
                    Text(
                        text = "载入示例 ›",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = StageInkPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalTimelineStream(
    items: List<UpcomingChargeItem>,
    remainingHiddenCount: Int,
    onClickItem: (SubscriptionEntity) -> Unit,
    onViewAllForecast: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        items.forEachIndexed { index, item ->
            val isFirst = index == 0
            val isLast = index == items.lastIndex

            val dayLabel = when {
                item.daysFromToday <= 0L -> "今日"
                else -> "${item.daysFromToday}天后"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clickable { onClickItem(item.subscription) },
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

                        if (!isFirst) {
                            drawLine(
                                color = axisLineColor,
                                start = Offset(cx, 0f),
                                end = Offset(cx, cy),
                                strokeWidth = strokePx
                            )
                        }
                        if (!isLast) {
                            drawLine(
                                color = axisLineColor,
                                start = Offset(cx, cy),
                                end = Offset(cx, size.height),
                                strokeWidth = strokePx
                            )
                        }

                        drawCircle(
                            color = if (item.isTrialConversion) WarningAmber else Color(0xFF94A3B8),
                            radius = if (item.isTrialConversion) 4.2.dp.toPx() else 3.5.dp.toPx(),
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
                    color = StageInkMuted,
                    modifier = Modifier
                        .width(52.dp)
                        .padding(vertical = 13.dp)
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 13.dp),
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
                                shape = RoundedCornerShape(6.dp),
                                color = TrialAmberBg
                            ) {
                                Text(
                                    text = "试用转正",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TrialAmberFg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = formatCleanMoney(item.subscription.amount, item.subscription.currency),
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StageInkSecondary
                    )
                }
            }
        }

        if (remainingHiddenCount > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "查看其余${remainingHiddenCount}笔远期日程 →",
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = StageInkMuted,
                modifier = Modifier
                    .padding(start = 28.dp, top = 2.dp)
                    .clickable { onViewAllForecast() }
            )
        }
    }
}
