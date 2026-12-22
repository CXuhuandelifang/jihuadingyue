package com.jihuadingyue.app.domain

import com.jihuadingyue.app.data.local.BillingRecordEntity
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.AccountType
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionCategory
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.data.preferences.AppSettings
import com.jihuadingyue.app.data.preferences.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SubscriptionEngineTest {

    @Test
    fun `currency conversion uses custom rate override and cross currency math`() {
        val rates = CurrencyRates(
            customRatesToCny = mapOf(
                CurrencyCode.USD to 7.20,
                CurrencyCode.HKD to 0.90
            )
        )
        // $20 -> ¥144.00
        assertEquals(144.0, rates.toCny(20.0, CurrencyCode.USD), 0.001)
        // HK$80 (= ¥72) -> $10.00 USD
        assertEquals(10.0, rates.convert(80.0, CurrencyCode.HKD, CurrencyCode.USD), 0.001)
    }

    @Test
    fun `account diagnosis detects deficit and safety line breaches accurately`() {
        val today = LocalDate.of(2026, 12, 20)
        val rates = CurrencyRates(mapOf(CurrencyCode.USD to 7.20, CurrencyCode.HKD to 0.90))

        val usdCard = PaymentAccountEntity(
            id = 1L,
            name = "美区虚拟卡",
            type = AccountType.VIRTUAL_CARD,
            currency = CurrencyCode.USD,
            balance = 16.50,
            lowBalanceThreshold = 25.0
        )

        val cnyWallet = PaymentAccountEntity(
            id = 2L,
            name = "订阅小荷包",
            type = AccountType.DIGITAL_WALLET,
            currency = CurrencyCode.CNY,
            balance = 100.0,
            lowBalanceThreshold = 80.0
        )

        val subs = listOf(
            SubscriptionEntity(
                id = 10L,
                name = "ChatGPT Plus",
                amount = 20.0,
                currency = CurrencyCode.USD,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingEpochDay = today.plusDays(2).toEpochDay(),
                paymentAccountId = 1L
            ),
            SubscriptionEntity(
                id = 11L,
                name = "B站大会员",
                amount = 25.0,
                currency = CurrencyCode.CNY,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingEpochDay = today.plusDays(5).toEpochDay(),
                paymentAccountId = 2L
            )
        )

        val results = SubscriptionEngine.diagnoseAccounts(
            accounts = listOf(usdCard, cnyWallet),
            subscriptions = subs,
            rates = rates,
            today = today,
            lookaheadDays = 14
        )

        val usdDiag = results.first { it.account.id == 1L }
        assertEquals(AccountHealthStatus.DEFICIT, usdDiag.healthStatus)
        assertEquals(20.0, usdDiag.upcomingChargesInAccountCurrency, 0.01)
        assertEquals(3.50, usdDiag.shortfallInAccountCurrency, 0.01)

        // 100 - 25 = 75 < safety line 80 => BELOW_SAFETY_LINE
        val cnyDiag = results.first { it.account.id == 2L }
        assertEquals(AccountHealthStatus.BELOW_SAFETY_LINE, cnyDiag.healthStatus)
        assertEquals(75.0, cnyDiag.projectedBalanceAfterWindow, 0.01)
    }

    @Test
    fun `trial subscription triggers high priority TRIAL_ENDING reminder and respects autoRenew`() {
        val today = LocalDate.of(2026, 12, 20)
        val rates = CurrencyRates()

        val trialAutoRenew = SubscriptionEntity(
            id = 1L,
            name = "Apple Music 试用",
            amount = 11.0,
            currency = CurrencyCode.CNY,
            billingCycle = BillingCycle.MONTHLY,
            nextBillingEpochDay = today.plusDays(3).toEpochDay(),
            status = SubscriptionStatus.TRIAL,
            autoRenew = true,
            remindDaysBefore = 3
        )

        val trialCancelled = trialAutoRenew.copy(
            id = 2L,
            name = "已退订的试用",
            autoRenew = false
        )

        val reminders = SubscriptionEngine.scanDueReminders(
            subscriptions = listOf(trialAutoRenew, trialCancelled),
            accounts = emptyList(),
            rates = rates,
            today = today
        )

        val first = reminders.first { it.subscription.id == 1L }
        assertEquals(DueUrgency.TRIAL_ENDING, first.urgency)
        assertEquals(11.0, first.amountCny, 0.01)

        // 关闭自动续订的试用不计入转正扣款金额
        val second = reminders.first { it.subscription.id == 2L }
        assertEquals(0.0, second.amountCny, 0.01)
        assertEquals(0.0, SubscriptionEngine.monthlyEquivalentCny(trialCancelled, rates), 0.01)
    }

    @Test
    fun `forecast summary computes 6 month projection and category slices accurately`() {
        val today = LocalDate.of(2026, 12, 20)
        val rates = CurrencyRates(mapOf(CurrencyCode.USD to 7.0))

        val subs = listOf(
            SubscriptionEntity(
                id = 1L,
                name = "Claude Pro",
                category = SubscriptionCategory.AI_SAAS,
                amount = 20.0,
                currency = CurrencyCode.USD,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingEpochDay = today.plusDays(4).toEpochDay(), // Dec 24 -> ¥140
                status = SubscriptionStatus.ACTIVE,
                autoRenew = true
            ),
            SubscriptionEntity(
                id = 2L,
                name = "京东 PLUS",
                category = SubscriptionCategory.LIFE_SHOPPING,
                amount = 120.0,
                currency = CurrencyCode.CNY,
                billingCycle = BillingCycle.YEARLY,
                nextBillingEpochDay = LocalDate.of(2027, 2, 10).toEpochDay(),
                status = SubscriptionStatus.ACTIVE,
                autoRenew = true
            )
        )

        val records = listOf(
            BillingRecordEntity(
                id = 100L,
                subscriptionId = 1L,
                subscriptionName = "iCloud+",
                originalAmount = 21.0,
                originalCurrency = CurrencyCode.CNY,
                amountCny = 21.0,
                billingEpochDay = LocalDate.of(2026, 12, 1).toEpochDay()
            )
        )

        val summary = SubscriptionEngine.buildForecastSummary(
            subscriptions = subs,
            billingRecords = records,
            accounts = emptyList(),
            rates = rates,
            today = today,
            forecastMonths = 6
        )

        // 月均折算 = 20*7 + 120/12 = 140 + 10 = 150
        assertEquals(150.0, summary.normalizedMonthlyCny, 0.01)
        // 本月已付 21 + 本月剩余待扣 140 = 161
        assertEquals(21.0, summary.paidThisMonthCny, 0.01)
        assertEquals(140.0, summary.remainingThisMonthCny, 0.01)
        assertEquals(161.0, summary.projectedFullMonthCny, 0.01)
        // 2027年2月应包含月付 ¥140 + 年付波峰 ¥120 = ¥260
        val febPoint = summary.monthlyPoints.first { it.yearMonth.year == 2027 && it.yearMonth.monthValue == 2 }
        assertEquals(260.0, febPoint.totalAmountCny, 0.01)
        assertTrue(summary.categorySlices.size == 2)
    }

    @Test
    fun `per account customization supports credit autopay mode and custom lookahead days`() {
        val today = LocalDate.of(2026, 12, 20)
        val rates = CurrencyRates()

        val creditCard = PaymentAccountEntity(
            id = 1L,
            name = "招行全币种卡",
            customTypeLabel = "招商银行信用卡",
            cardIdentifier = "8821",
            badgeText = "MASTER",
            balanceMode = AccountBalanceMode.CREDIT_AUTOPAY,
            currency = CurrencyCode.CNY,
            balance = 0.0,
            customLookaheadDays = 30
        )

        val customWindowPrepaid = PaymentAccountEntity(
            id = 2L,
            name = "季付专户",
            balanceMode = AccountBalanceMode.PREPAID,
            currency = CurrencyCode.CNY,
            balance = 50.0,
            lowBalanceThreshold = 20.0,
            alertEnabled = true,
            customLookaheadDays = 30
        )

        val subs = listOf(
            SubscriptionEntity(
                id = 101L,
                name = "iCloud+ 2TB",
                amount = 68.0,
                currency = CurrencyCode.CNY,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingEpochDay = today.plusDays(5).toEpochDay(),
                paymentAccountId = 1L
            ),
            SubscriptionEntity(
                id = 102L,
                name = "山姆会员卡",
                amount = 260.0,
                currency = CurrencyCode.CNY,
                billingCycle = BillingCycle.YEARLY,
                nextBillingEpochDay = today.plusDays(22).toEpochDay(), // 超出默认14天但在该卡专属30天窗口内！
                paymentAccountId = 2L
            )
        )

        assertEquals("招行全币种卡 •• 8821", creditCard.displayTitle)
        assertEquals("招商银行信用卡", creditCard.displayTypeLabel)
        assertEquals("MASTER", creditCard.displayBadge)

        val diags = SubscriptionEngine.diagnoseAccounts(
            accounts = listOf(creditCard, customWindowPrepaid),
            subscriptions = subs,
            rates = rates,
            today = today,
            lookaheadDays = 14
        )

        // 信用卡自动代扣：虽然 balance=0，但统计出 ¥68 待代扣且不报余额缺口！
        val creditDiag = diags.first { it.account.id == 1L }
        assertEquals(68.0, creditDiag.upcomingChargesInAccountCurrency, 0.01)
        assertEquals(0.0, creditDiag.shortfallInAccountCurrency, 0.01)
        assertEquals(AccountHealthStatus.HEALTHY, creditDiag.healthStatus)

        // 专属 30 天预测窗口的储值卡：成功捕获第 22 天的 ¥260 扣款并算出 ¥210 差额！
        val prepaidDiag = diags.first { it.account.id == 2L }
        assertEquals(30, prepaidDiag.lookaheadDays)
        assertEquals(AccountHealthStatus.DEFICIT, prepaidDiag.healthStatus)
        assertEquals(210.0, prepaidDiag.shortfallInAccountCurrency, 0.01)
    }

    @Test
    fun `fx markup simulation and standalone currency converter breakdown calculate accurately`() {
        val ratesWithMarkup = CurrencyRates(
            customRatesToCny = mapOf(CurrencyCode.USD to 7.20),
            fxMarkupPercent = 1.5
        )

        // 纯牌价 $20 = ¥144.00；叠加 1.5% 外币刷卡损耗后 = ¥146.16
        assertEquals(144.0, ratesWithMarkup.rawConvert(20.0, CurrencyCode.USD, CurrencyCode.CNY), 0.01)
        assertEquals(146.16, ratesWithMarkup.toCny(20.0, CurrencyCode.USD), 0.01)

        // 独立换算器按月订阅折算：$20/月 -> 单次实付 ¥146.16，月均 ¥146.16，全年 ¥1753.92，日均 ¥4.80
        val monthlyBreakdown = SubscriptionEngine.calculateConvertedBreakdown(
            amount = 20.0,
            from = CurrencyCode.USD,
            to = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            rates = ratesWithMarkup
        )
        assertEquals(144.0, monthlyBreakdown.singleChargeInTarget, 0.01)
        assertEquals(146.16, monthlyBreakdown.singleChargeWithMarkup, 0.01)
        assertEquals(146.16, monthlyBreakdown.monthlyEquivalentInTarget, 0.01)
        assertEquals(1753.92, monthlyBreakdown.yearlyTotalInTarget, 0.01)
        assertEquals(4.80, monthlyBreakdown.dailyCostInTarget, 0.02)
        assertEquals(7.2, monthlyBreakdown.unitExchangeRate, 0.0001)

        // 年付 $199 折算：月均 = (199 * 7.2 * 1.015) / 12 = 1454.29 / 12 = ¥121.19
        val yearlyBreakdown = SubscriptionEngine.calculateConvertedBreakdown(
            amount = 199.0,
            from = CurrencyCode.USD,
            to = CurrencyCode.CNY,
            cycle = BillingCycle.YEARLY,
            rates = ratesWithMarkup
        )
        assertEquals(1454.29, yearlyBreakdown.yearlyTotalInTarget, 0.02)
        assertEquals(121.19, yearlyBreakdown.monthlyEquivalentInTarget, 0.02)
    }

    @Test
    fun `trialExtraGuard forces free trial reminder at least 3 days before even when remindDaysBefore is 0`() {
        val today = LocalDate.of(2026, 12, 20)
        val rates = CurrencyRates()
        val zeroRemindTrial = SubscriptionEntity(
            id = 88L,
            name = "Figma Pro 试用",
            amount = 15.0,
            currency = CurrencyCode.USD,
            billingCycle = BillingCycle.MONTHLY,
            nextBillingEpochDay = today.plusDays(3).toEpochDay(),
            status = SubscriptionStatus.TRIAL,
            autoRenew = true,
            remindDaysBefore = 0
        )

        val guarded = SubscriptionEngine.scanDueReminders(
            subscriptions = listOf(zeroRemindTrial),
            accounts = emptyList(),
            rates = rates,
            today = today,
            trialExtraGuard = true
        )
        assertEquals(1, guarded.size)
        assertEquals(DueUrgency.TRIAL_ENDING, guarded.first().urgency)

        val unguarded = SubscriptionEngine.scanDueReminders(
            subscriptions = listOf(zeroRemindTrial),
            accounts = emptyList(),
            rates = rates,
            today = today,
            trialExtraGuard = false
        )
        assertTrue(unguarded.isEmpty())
    }

    @Test
    fun `app settings preserve theme mode font scale and granular notification defaults`() {
        val defaultSettings = AppSettings()
        assertEquals(AppThemeMode.LIGHT, defaultSettings.themeMode)
        assertEquals(1.0f, defaultSettings.fontScale, 0.001f)
        assertTrue(defaultSettings.notifyDeficitAlert)
        assertTrue(defaultSettings.notifyTrialAlert)
        assertTrue(defaultSettings.notifyRegularDue)

        assertEquals(AppThemeMode.DARK, AppThemeMode.fromRaw("DARK"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromRaw("SYSTEM"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromRaw("UNKNOWN"))
    }

    @Test
    fun `cancelled subscription contributes zero cost zero due reminder and zero account shortfall`() {
        val today = LocalDate.of(2026, 12, 20)
        val rates = CurrencyRates(mapOf(CurrencyCode.USD to 7.25))
        val prepaidUsd = PaymentAccountEntity(
            id = 1L,
            name = "美区虚拟卡",
            balanceMode = AccountBalanceMode.PREPAID,
            currency = CurrencyCode.USD,
            balance = 5.0,
            lowBalanceThreshold = 10.0,
            alertEnabled = true
        )
        val cancelledSub = SubscriptionEntity(
            id = 99L,
            name = "已取消的 ChatGPT Plus",
            amount = 20.0,
            currency = CurrencyCode.USD,
            billingCycle = BillingCycle.MONTHLY,
            nextBillingEpochDay = today.plusDays(1).toEpochDay(),
            status = SubscriptionStatus.CANCELLED,
            autoRenew = false,
            paymentAccountId = 1L
        )

        assertTrue(cancelledSub.status.isInactive)
        assertEquals(0.0, SubscriptionEngine.monthlyEquivalentCny(cancelledSub, rates), 0.001)
        assertEquals(0.0, SubscriptionEngine.yearlyEquivalentCny(cancelledSub, rates), 0.001)

        val reminders = SubscriptionEngine.scanDueReminders(
            subscriptions = listOf(cancelledSub),
            accounts = listOf(prepaidUsd),
            rates = rates,
            today = today
        )
        assertTrue(reminders.isEmpty())

        val diag = SubscriptionEngine.diagnoseAccounts(
            accounts = listOf(prepaidUsd),
            subscriptions = listOf(cancelledSub),
            rates = rates,
            today = today
        ).first()
        assertEquals(0.0, diag.upcomingChargesInAccountCurrency, 0.001)
        assertEquals(0.0, diag.shortfallInAccountCurrency, 0.001)
    }
}
