package com.jihuadingyue.app.notification

import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.data.preferences.AppSettings
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.SubscriptionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderBatchTest {
    private val today = LocalDate.of(2026, 12, 30)
    private val day = today.toEpochDay()
    private val sub = SubscriptionEntity(
        id = 1, name = "Due", amount = 10.0, nextBillingEpochDay = day,
        remindDaysBefore = 0, autoDeductOnDue = true
    )
    private val trial = sub.copy(id = 2, status = SubscriptionStatus.TRIAL)
    private val balances = SubscriptionEngine.diagnoseAccounts(
        listOf(PaymentAccountEntity(id = 1, name = "Card", balance = 1.0)),
        emptyList(), CurrencyRates(), today
    )

    private fun batch(
        settings: AppSettings = AppSettings(),
        subs: List<SubscriptionEntity> = listOf(sub, trial),
        manual: Boolean = false
    ) = selectReminders(
        settings, day, balances,
        SubscriptionEngine.scanDueReminders(subs, emptyList(), CurrencyRates(), today), manual
    )

    @Test fun autoSettlementKeepsTodaysRegularAndTrialAlerts() {
        val before = listOf(sub, trial)
        val after = before.map { it.copy(nextBillingEpochDay = day + 31, status = SubscriptionStatus.ACTIVE) }
        assertTrue(batch(subs = after).regular.isEmpty())
        val alerts = batch(subs = subscriptionsForReminder(before, after, day))
        assertEquals(sub, alerts.regular.single().subscription)
        assertEquals(trial, alerts.trials.single().subscription)
    }

    @Test fun settledArrearsAreNotReportedAsOutstanding() {
        val overdue = sub.copy(nextBillingEpochDay = day - 1)
        val next = sub.copy(nextBillingEpochDay = day + 30)
        assertEquals(listOf(next), subscriptionsForReminder(listOf(overdue), listOf(next), day))
    }

    @Test fun sentBalanceAndFirstDueDoNotSuppressNewItemsOrBlockedChannel() {
        val first = batch()
        val settings = AppSettings(
            lastNotifiedEpochDay = day,
            notifiedItems = setOf(first.balances.single().reminderKey(), first.regular.single().reminderKey())
        )
        val added = sub.copy(id = 3)
        val again = batch(settings, listOf(sub, trial, added))
        assertTrue(again.balances.isEmpty())
        assertEquals(added, again.regular.single().subscription)
        assertEquals(trial, again.trials.single().subscription)
    }

    @Test fun dedupResetsOnNextDayAndManualTestsBypassIt() {
        val settings = AppSettings(lastNotifiedEpochDay = day,
            notifiedItems = setOf(batch().regular.single().reminderKey()))
        assertTrue(batch(settings).regular.isEmpty())
        assertEquals(1, batch(settings, manual = true).regular.size)
        assertEquals(1, batch(settings.copy(lastNotifiedEpochDay = day - 1)).regular.size)
    }

    @Test fun disabledTypesStaySilentAndFutureItemsWaitForTheirWindow() {
        val settings = AppSettings(notifyTrialAlert = false, notifyDeficitAlert = false)
        assertTrue(batch(settings, listOf(trial, sub.copy(nextBillingEpochDay = day + 1))).isEmpty)
        assertTrue(batch(settings.copy(notifyRegularDue = false)).isEmpty)
    }
}
