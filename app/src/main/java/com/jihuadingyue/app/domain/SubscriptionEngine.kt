package com.jihuadingyue.app.domain

import com.jihuadingyue.app.data.local.BillingRecordEntity
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionCategory
import com.jihuadingyue.app.data.model.SubscriptionStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class CurrencyRates(
    val customRatesToCny: Map<CurrencyCode, Double> = emptyMap(),
    val fxMarkupPercent: Double = 0.0
) {
    fun rateToCny(currency: CurrencyCode): Double {
        if (currency == CurrencyCode.CNY) return 1.0
        val custom = customRatesToCny[currency]
        return if (custom != null && custom > 0.0) custom else currency.defaultRateToCny
    }

    fun toCny(amount: Double, from: CurrencyCode, includeMarkup: Boolean = true): Double {
        if (from == CurrencyCode.CNY) return round2(amount)
        val factor = if (includeMarkup && fxMarkupPercent > 0.0) 1.0 + fxMarkupPercent / 100.0 else 1.0
        return round2(amount * rateToCny(from) * factor)
    }

    fun convert(amount: Double, from: CurrencyCode, to: CurrencyCode, includeMarkup: Boolean = true): Double {
        if (from == to) return round2(amount)
        val cny = amount * rateToCny(from)
        val targetRate = rateToCny(to).coerceAtLeast(0.000001)
        val factor = if (includeMarkup && fxMarkupPercent > 0.0) 1.0 + fxMarkupPercent / 100.0 else 1.0
        return round2((cny / targetRate) * factor)
    }

    /**
     * 纯基准汇率换算（不叠加刷卡手续费损耗，用于汇率看板直接展示牌价）
     */
    fun rawConvert(amount: Double, from: CurrencyCode, to: CurrencyCode): Double =
        convert(amount, from, to, includeMarkup = false)

    companion object {
        fun round2(value: Double): Double =
            BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()
    }
}

data class ConvertedCycleBreakdown(
    val singleChargeInTarget: Double,
    val singleChargeWithMarkup: Double,
    val dailyCostInTarget: Double,
    val monthlyEquivalentInTarget: Double,
    val yearlyTotalInTarget: Double,
    val unitExchangeRate: Double
)

fun formatMoney(amount: Double, currency: CurrencyCode, showPlusSign: Boolean = false): String {
    val prefix = when {
        amount < 0 -> "-"
        showPlusSign && amount > 0 -> "+"
        else -> ""
    }
    val absVal = abs(amount)
    val formatted = if (currency == CurrencyCode.JPY && absVal == absVal.toLong().toDouble()) {
        String.format(Locale.US, "%,d", absVal.toLong())
    } else {
        String.format(Locale.US, "%,.2f", absVal)
    }
    return "$prefix${currency.symbol}$formatted"
}

/**
 * 方案 C 全局统一轻盈金额格式化：整数省略冗余 `.00`（如 ¥21、HK$78），有角分时精确保留两位小数（如 $16.50、$3.50）。
 */
fun formatCleanMoney(amount: Double, currency: CurrencyCode, showPlusSign: Boolean = false): String {
    val prefix = when {
        amount < 0 -> "-"
        showPlusSign && amount > 0 -> "+"
        else -> ""
    }
    val absVal = abs(amount)
    val roundedLong = absVal.toLong()
    val isWhole = abs(absVal - roundedLong.toDouble()) < 0.005
    val formatted = if (isWhole) {
        String.format(Locale.US, "%,d", roundedLong)
    } else {
        String.format(Locale.US, "%,.2f", absVal)
    }
    return "$prefix${currency.symbol}$formatted"
}

enum class DueUrgency {
    OVERDUE,          // 已到期未确认入账
    TRIAL_ENDING,     // 免费试用即将转正扣费（高优告警）
    DUE_TODAY,        // 今日扣款
    DUE_SOON          // 提醒窗口内即将扣款
}

data class DueReminderItem(
    val subscription: SubscriptionEntity,
    val dueDate: LocalDate,
    val daysUntilDue: Long,
    val urgency: DueUrgency,
    val amountCny: Double,
    val boundAccount: PaymentAccountEntity?,
    val willCauseAccountShortfall: Boolean
)

enum class AccountHealthStatus {
    DEFICIT,            // 余额不足以支付近期应扣订阅（严重告警）
    BELOW_SAFETY_LINE,  // 当前余额或扣款后预计余额低于安全水位线（预警）
    HEALTHY             // 余额充足
}

data class AccountChargePreview(
    val subscription: SubscriptionEntity,
    val chargeDate: LocalDate,
    val daysFromToday: Long,
    val amountInAccountCurrency: Double,
    val originalLabel: String
)

data class AccountBalanceDiagnosis(
    val account: PaymentAccountEntity,
    val lookaheadDays: Int,
    val boundActiveCount: Int,
    val upcomingChargesInAccountCurrency: Double,
    val projectedBalanceAfterWindow: Double,
    val shortfallInAccountCurrency: Double,
    val healthStatus: AccountHealthStatus,
    val upcomingCharges: List<AccountChargePreview>,
    val balanceInCny: Double
)

data class MonthlyForecastPoint(
    val yearMonth: YearMonth,
    val regularAmountCny: Double,
    val trialConversionAmountCny: Double,
    val chargeCount: Int
) {
    val totalAmountCny: Double get() = CurrencyRates.round2(regularAmountCny + trialConversionAmountCny)
}

data class CategorySpendSlice(
    val category: SubscriptionCategory,
    val monthlyEquivalentCny: Double,
    val yearlyEquivalentCny: Double,
    val activeCount: Int,
    val ratio: Float
)

data class UpcomingChargeItem(
    val subscription: SubscriptionEntity,
    val chargeDate: LocalDate,
    val daysFromToday: Long,
    val amountCny: Double,
    val accountName: String?,
    val isTrialConversion: Boolean
)

data class SpendingForecastSummary(
    val activeCount: Int,
    val trialCount: Int,
    val pausedCount: Int,
    val normalizedMonthlyCny: Double,
    val normalizedYearlyCny: Double,
    val next7DaysCny: Double,
    val next30DaysCny: Double,
    val paidThisMonthCny: Double,
    val remainingThisMonthCny: Double,
    val projectedFullMonthCny: Double,
    val monthlyPoints: List<MonthlyForecastPoint>,
    val categorySlices: List<CategorySpendSlice>,
    val upcomingTimeline: List<UpcomingChargeItem>
)

object SubscriptionEngine {

    /**
     * 计算下一次计费日期（推进一个周期）
     */
    fun advanceOneCycle(
        date: LocalDate,
        cycle: BillingCycle,
        customCycleDays: Int = 30
    ): LocalDate {
        return when (cycle) {
            BillingCycle.WEEKLY -> date.plusWeeks(1)
            BillingCycle.MONTHLY -> date.plusMonths(1)
            BillingCycle.QUARTERLY -> date.plusMonths(3)
            BillingCycle.SEMI_ANNUAL -> date.plusMonths(6)
            BillingCycle.YEARLY -> date.plusYears(1)
            BillingCycle.CUSTOM_DAYS -> date.plusDays(customCycleDays.coerceAtLeast(1).toLong())
        }
    }

    /**
     * 计算单个订阅折算后的月均人民币成本
     */
    fun monthlyEquivalentCny(sub: SubscriptionEntity, rates: CurrencyRates): Double {
        if (sub.status.isInactive) return 0.0
        if (sub.status == SubscriptionStatus.TRIAL && !sub.autoRenew) return 0.0
        val cycleCny = rates.toCny(sub.amount, sub.currency)
        val monthly = when (sub.billingCycle) {
            BillingCycle.WEEKLY -> cycleCny * 52.1429 / 12.0
            BillingCycle.MONTHLY -> cycleCny
            BillingCycle.QUARTERLY -> cycleCny / 3.0
            BillingCycle.SEMI_ANNUAL -> cycleCny / 6.0
            BillingCycle.YEARLY -> cycleCny / 12.0
            BillingCycle.CUSTOM_DAYS -> {
                val days = sub.customCycleDays.coerceAtLeast(1)
                cycleCny * (365.25 / 12.0) / days.toDouble()
            }
        }
        return CurrencyRates.round2(monthly)
    }

    /**
     * 计算单个订阅折算后的年均人民币成本
     */
    fun yearlyEquivalentCny(sub: SubscriptionEntity, rates: CurrencyRates): Double {
        if (sub.status.isInactive) return 0.0
        if (sub.status == SubscriptionStatus.TRIAL && !sub.autoRenew) return 0.0
        val cycleCny = rates.toCny(sub.amount, sub.currency)
        val yearly = when (sub.billingCycle) {
            BillingCycle.WEEKLY -> cycleCny * 52.1429
            BillingCycle.MONTHLY -> cycleCny * 12.0
            BillingCycle.QUARTERLY -> cycleCny * 4.0
            BillingCycle.SEMI_ANNUAL -> cycleCny * 2.0
            BillingCycle.YEARLY -> cycleCny
            BillingCycle.CUSTOM_DAYS -> {
                val days = sub.customCycleDays.coerceAtLeast(1)
                cycleCny * 365.25 / days.toDouble()
            }
        }
        return CurrencyRates.round2(yearly)
    }

    /**
     * 推算某个订阅在 [startInclusive, endInclusive] 闭区间内的所有预计扣款日期
     * - PAUSED：不会产生扣款
     * - TRIAL 且关闭 autoRenew：免费试用到期自动结束，不产生转正扣款
     * - ACTIVE 且关闭 autoRenew：nextBillingEpochDay 代表当前已付周期的截止日，不再续扣；但若用于提醒到期，请见 scanDueReminders
     */
    fun occurrencesBetween(
        sub: SubscriptionEntity,
        startInclusive: LocalDate,
        endInclusive: LocalDate
    ): List<LocalDate> {
        if (endInclusive.isBefore(startInclusive)) return emptyList()
        if (sub.status.isInactive) return emptyList()
        if (!sub.autoRenew) return emptyList()

        val result = mutableListOf<LocalDate>()
        var cursor = LocalDate.ofEpochDay(sub.nextBillingEpochDay)

        // 若存在尚未确认的历史逾期扣款日且仍在 startInclusive 之前，先推进到首个 >= startInclusive 的周期点
        var safetyCounter = 0
        while (cursor.isBefore(startInclusive) && safetyCounter < 1000) {
            cursor = advanceOneCycle(cursor, sub.billingCycle, sub.customCycleDays)
            safetyCounter++
        }

        while (!cursor.isAfter(endInclusive) && safetyCounter < 2000) {
            result.add(cursor)
            cursor = advanceOneCycle(cursor, sub.billingCycle, sub.customCycleDays)
            safetyCounter++
        }
        return result
    }

    /**
     * 诊断所有支付账户在未来 [lookaheadDays] 天内的余额健康度与告警状态
     */
    fun diagnoseAccounts(
        accounts: List<PaymentAccountEntity>,
        subscriptions: List<SubscriptionEntity>,
        rates: CurrencyRates,
        today: LocalDate = LocalDate.now(),
        lookaheadDays: Int = 14
    ): List<AccountBalanceDiagnosis> {
        return accounts.map { account ->
            val effectiveWindowDays = if (account.customLookaheadDays > 0) {
                account.customLookaheadDays.coerceIn(1, 365)
            } else {
                lookaheadDays.coerceAtLeast(1)
            }
            val windowEnd = today.plusDays(effectiveWindowDays.toLong())
            val boundSubs = subscriptions.filter {
                it.paymentAccountId == account.id && !it.status.isInactive
            }

            val previews = mutableListOf<AccountChargePreview>()
            for (sub in boundSubs) {
                if (!sub.autoRenew) continue
                val firstDue = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
                if (firstDue.isBefore(today)) {
                    val amtInAcct = rates.convert(sub.amount, sub.currency, account.currency)
                    previews.add(
                        AccountChargePreview(
                            subscription = sub,
                            chargeDate = firstDue,
                            daysFromToday = ChronoUnit.DAYS.between(today, firstDue),
                            amountInAccountCurrency = amtInAcct,
                            originalLabel = formatMoney(sub.amount, sub.currency)
                        )
                    )
                }
                val futureDates = occurrencesBetween(sub, today, windowEnd)
                for (d in futureDates) {
                    val amtInAcct = rates.convert(sub.amount, sub.currency, account.currency)
                    previews.add(
                        AccountChargePreview(
                            subscription = sub,
                            chargeDate = d,
                            daysFromToday = ChronoUnit.DAYS.between(today, d),
                            amountInAccountCurrency = amtInAcct,
                            originalLabel = formatMoney(sub.amount, sub.currency)
                        )
                    )
                }
            }

            val sortedPreviews = previews.sortedBy { it.chargeDate }
            val totalUpcoming = CurrencyRates.round2(sortedPreviews.sumOf { it.amountInAccountCurrency })
            val isCreditOrMuted = account.balanceMode == AccountBalanceMode.CREDIT_AUTOPAY || !account.alertEnabled
            val projectedBalance = CurrencyRates.round2(account.balance - totalUpcoming)
            val shortfall = if (!isCreditOrMuted && projectedBalance < 0.0) {
                CurrencyRates.round2(-projectedBalance)
            } else {
                0.0
            }

            val healthStatus = when {
                isCreditOrMuted -> AccountHealthStatus.HEALTHY
                shortfall > 0.0 -> AccountHealthStatus.DEFICIT
                account.balance < account.lowBalanceThreshold ||
                    (totalUpcoming > 0.0 && projectedBalance < account.lowBalanceThreshold) ->
                    AccountHealthStatus.BELOW_SAFETY_LINE
                else -> AccountHealthStatus.HEALTHY
            }

            val balanceInCny = if (account.balanceMode == AccountBalanceMode.CREDIT_AUTOPAY) {
                0.0
            } else {
                rates.toCny(account.balance, account.currency)
            }

            AccountBalanceDiagnosis(
                account = account,
                lookaheadDays = effectiveWindowDays,
                boundActiveCount = boundSubs.size,
                upcomingChargesInAccountCurrency = totalUpcoming,
                projectedBalanceAfterWindow = projectedBalance,
                shortfallInAccountCurrency = shortfall,
                healthStatus = healthStatus,
                upcomingCharges = sortedPreviews,
                balanceInCny = balanceInCny
            )
        }
    }

    /**
     * 扫描所有处于到期提醒窗口内（或逾期未入账、免费试用即将转正）的订阅
     */
    fun scanDueReminders(
        subscriptions: List<SubscriptionEntity>,
        accounts: List<PaymentAccountEntity>,
        rates: CurrencyRates,
        today: LocalDate = LocalDate.now(),
        trialExtraGuard: Boolean = true
    ): List<DueReminderItem> {
        val accountMap = accounts.associateBy { it.id }
        val items = mutableListOf<DueReminderItem>()

        for (sub in subscriptions) {
            if (sub.status.isInactive) continue
            val dueDate = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
            val daysUntil = ChronoUnit.DAYS.between(today, dueDate)
            val effectiveRemindDays = if (sub.status == SubscriptionStatus.TRIAL && trialExtraGuard) {
                maxOf(sub.remindDaysBefore, 3)
            } else {
                sub.remindDaysBefore
            }

            if (daysUntil <= effectiveRemindDays) {
                val urgency = when {
                    daysUntil < 0 -> DueUrgency.OVERDUE
                    sub.status == SubscriptionStatus.TRIAL && sub.autoRenew -> DueUrgency.TRIAL_ENDING
                    daysUntil == 0L -> DueUrgency.DUE_TODAY
                    else -> DueUrgency.DUE_SOON
                }
                val account = sub.paymentAccountId?.let { accountMap[it] }
                val willShortfall = if (
                    account != null &&
                    sub.autoRenew &&
                    account.balanceMode == AccountBalanceMode.PREPAID &&
                    account.alertEnabled
                ) {
                    val requiredInAcct = rates.convert(sub.amount, sub.currency, account.currency)
                    account.balance < requiredInAcct
                } else {
                    false
                }

                items.add(
                    DueReminderItem(
                        subscription = sub,
                        dueDate = dueDate,
                        daysUntilDue = daysUntil,
                        urgency = urgency,
                        amountCny = if (sub.autoRenew) rates.toCny(sub.amount, sub.currency) else 0.0,
                        boundAccount = account,
                        willCauseAccountShortfall = willShortfall
                    )
                )
            }
        }

        return items.sortedWith(
            compareBy<DueReminderItem> { it.daysUntilDue }
                .thenByDescending { it.urgency == DueUrgency.TRIAL_ENDING }
                .thenByDescending { it.amountCny }
        )
    }

    /**
     * 生成全局花费预测报表（月均/年均折算、7天/30天现金流、当月预计总支出、未来6个月逐月趋势、分类占比、未来60天日程）
     */
    fun buildForecastSummary(
        subscriptions: List<SubscriptionEntity>,
        billingRecords: List<BillingRecordEntity>,
        accounts: List<PaymentAccountEntity>,
        rates: CurrencyRates,
        today: LocalDate = LocalDate.now(),
        forecastMonths: Int = 6
    ): SpendingForecastSummary {
        val accountMap = accounts.associateBy { it.id }

        val activeCount = subscriptions.count { it.status == SubscriptionStatus.ACTIVE }
        val trialCount = subscriptions.count { it.status == SubscriptionStatus.TRIAL }
        val pausedCount = subscriptions.count { it.status.isInactive }

        val normalizedMonthly = CurrencyRates.round2(
            subscriptions.sumOf { monthlyEquivalentCny(it, rates) }
        )
        val normalizedYearly = CurrencyRates.round2(
            subscriptions.sumOf { yearlyEquivalentCny(it, rates) }
        )

        val end7 = today.plusDays(7)
        val end30 = today.plusDays(30)
        val end60 = today.plusDays(60)

        var next7Cny = 0.0
        var next30Cny = 0.0
        val timelineItems = mutableListOf<UpcomingChargeItem>()

        for (sub in subscriptions) {
            if (sub.status.isInactive || !sub.autoRenew) continue
            val cnyPerCharge = rates.toCny(sub.amount, sub.currency)

            val dates7 = occurrencesBetween(sub, today, end7)
            next7Cny += dates7.size * cnyPerCharge

            val dates30 = occurrencesBetween(sub, today, end30)
            next30Cny += dates30.size * cnyPerCharge

            val dates60 = occurrencesBetween(sub, today, end60)
            val firstDue = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
            for (d in dates60) {
                timelineItems.add(
                    UpcomingChargeItem(
                        subscription = sub,
                        chargeDate = d,
                        daysFromToday = ChronoUnit.DAYS.between(today, d),
                        amountCny = cnyPerCharge,
                        accountName = sub.paymentAccountId?.let { accountMap[it]?.displayTitle },
                        isTrialConversion = sub.status == SubscriptionStatus.TRIAL && d == firstDue
                    )
                )
            }
        }

        val currentYm = YearMonth.from(today)
        val monthStartEpoch = currentYm.atDay(1).toEpochDay()
        val monthEndEpoch = currentYm.atEndOfMonth().toEpochDay()
        val paidThisMonthCny = CurrencyRates.round2(
            billingRecords
                .filter { it.billingEpochDay in monthStartEpoch..monthEndEpoch }
                .sumOf { it.amountCny }
        )

        var remainingThisMonthCny = 0.0
        val monthEnd = currentYm.atEndOfMonth()
        for (sub in subscriptions) {
            if (sub.status.isInactive || !sub.autoRenew) continue
            val datesRestOfMonth = occurrencesBetween(sub, today, monthEnd)
            remainingThisMonthCny += datesRestOfMonth.size * rates.toCny(sub.amount, sub.currency)
        }
        remainingThisMonthCny = CurrencyRates.round2(remainingThisMonthCny)

        // 未来 N 个自然月逐月预测（当月 = 已付账单 + 本月剩余预计待扣；未来月 = 完整自然月预计扣款）
        val monthlyPoints = (0 until forecastMonths).map { offset ->
            val ym = currentYm.plusMonths(offset.toLong())
            val start = if (offset == 0) today else ym.atDay(1)
            val end = ym.atEndOfMonth()

            var regular = if (offset == 0) paidThisMonthCny else 0.0
            var trialConv = 0.0
            var count = if (offset == 0) {
                billingRecords.count { it.billingEpochDay in monthStartEpoch..monthEndEpoch }
            } else {
                0
            }

            for (sub in subscriptions) {
                if (sub.status == SubscriptionStatus.PAUSED || !sub.autoRenew) continue
                val occ = occurrencesBetween(sub, start, end)
                if (occ.isNotEmpty()) {
                    val unitCny = rates.toCny(sub.amount, sub.currency)
                    val firstDue = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
                    for (d in occ) {
                        count++
                        if (sub.status == SubscriptionStatus.TRIAL && d == firstDue) {
                            trialConv += unitCny
                        } else {
                            regular += unitCny
                        }
                    }
                }
            }

            MonthlyForecastPoint(
                yearMonth = ym,
                regularAmountCny = CurrencyRates.round2(regular),
                trialConversionAmountCny = CurrencyRates.round2(trialConv),
                chargeCount = count
            )
        }

        // 分类占比
        val groupedByCategory = subscriptions
            .filter { !it.status.isInactive && (it.status != SubscriptionStatus.TRIAL || it.autoRenew) }
            .groupBy { it.category }

        val rawSlices = groupedByCategory.map { (cat, subs) ->
            val mCny = CurrencyRates.round2(subs.sumOf { monthlyEquivalentCny(it, rates) })
            val yCny = CurrencyRates.round2(subs.sumOf { yearlyEquivalentCny(it, rates) })
            Triple(cat, Pair(mCny, yCny), subs.size)
        }.filter { it.second.first > 0.0 }
            .sortedByDescending { it.second.first }

        val totalSliceMonthly = rawSlices.sumOf { it.second.first }.coerceAtLeast(0.01)
        val categorySlices = rawSlices.map { (cat, pair, count) ->
            CategorySpendSlice(
                category = cat,
                monthlyEquivalentCny = pair.first,
                yearlyEquivalentCny = pair.second,
                activeCount = count,
                ratio = (pair.first / totalSliceMonthly).toFloat().coerceIn(0f, 1f)
            )
        }

        return SpendingForecastSummary(
            activeCount = activeCount,
            trialCount = trialCount,
            pausedCount = pausedCount,
            normalizedMonthlyCny = normalizedMonthly,
            normalizedYearlyCny = normalizedYearly,
            next7DaysCny = CurrencyRates.round2(next7Cny),
            next30DaysCny = CurrencyRates.round2(next30Cny),
            paidThisMonthCny = paidThisMonthCny,
            remainingThisMonthCny = remainingThisMonthCny,
            projectedFullMonthCny = CurrencyRates.round2(paidThisMonthCny + remainingThisMonthCny),
            monthlyPoints = monthlyPoints,
            categorySlices = categorySlices,
            upcomingTimeline = timelineItems.sortedWith(
                compareBy<UpcomingChargeItem> { it.chargeDate }.thenByDescending { it.amountCny }
            )
        )
    }

    /**
     * 独立汇率换算器专用：计算任意外币订阅金额在目标币种下的单次基准价、含货转费实付价、日均、月均与全年总计
     */
    fun calculateConvertedBreakdown(
        amount: Double,
        from: CurrencyCode,
        to: CurrencyCode,
        cycle: BillingCycle,
        rates: CurrencyRates,
        customCycleDays: Int = 30
    ): ConvertedCycleBreakdown {
        val safeAmt = amount.coerceAtLeast(0.0)
        val unitRate = if (from == to) {
            1.0
        } else {
            rates.rateToCny(from) / rates.rateToCny(to).coerceAtLeast(0.000001)
        }
        val rawTarget = rates.rawConvert(safeAmt, from, to)
        val withMarkup = rates.convert(safeAmt, from, to, includeMarkup = true)

        val yearlyInTarget = when (cycle) {
            BillingCycle.WEEKLY -> withMarkup * 52.1429
            BillingCycle.MONTHLY -> withMarkup * 12.0
            BillingCycle.QUARTERLY -> withMarkup * 4.0
            BillingCycle.SEMI_ANNUAL -> withMarkup * 2.0
            BillingCycle.YEARLY -> withMarkup
            BillingCycle.CUSTOM_DAYS -> withMarkup * (365.25 / customCycleDays.coerceAtLeast(1).toDouble())
        }
        val monthlyInTarget = yearlyInTarget / 12.0
        val dailyInTarget = yearlyInTarget / 365.25

        return ConvertedCycleBreakdown(
            singleChargeInTarget = rawTarget,
            singleChargeWithMarkup = withMarkup,
            dailyCostInTarget = CurrencyRates.round2(dailyInTarget),
            monthlyEquivalentInTarget = CurrencyRates.round2(monthlyInTarget),
            yearlyTotalInTarget = CurrencyRates.round2(yearlyInTarget),
            unitExchangeRate = (unitRate * 10000.0).roundToLong() / 10000.0
        )
    }
}
