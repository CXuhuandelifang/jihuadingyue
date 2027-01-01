package com.jihuadingyue.app.notification

import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.preferences.AppSettings
import com.jihuadingyue.app.domain.AccountBalanceDiagnosis
import com.jihuadingyue.app.domain.AccountHealthStatus
import com.jihuadingyue.app.domain.DueReminderItem
import com.jihuadingyue.app.domain.DueUrgency

internal data class ReminderBatch(
    val balances: List<AccountBalanceDiagnosis>,
    val trials: List<DueReminderItem>,
    val regular: List<DueReminderItem>
) {
    val isEmpty get() = balances.isEmpty() && trials.isEmpty() && regular.isEmpty()
}

internal fun AccountBalanceDiagnosis.reminderKey() = "balance:${account.id}:$healthStatus"
internal fun DueReminderItem.reminderKey() = "due:${subscription.id}:$dueDate:$urgency"

internal fun subscriptionsForReminder(
    before: List<SubscriptionEntity>,
    after: List<SubscriptionEntity>,
    day: Long
): List<SubscriptionEntity> {
    if (before === after) return after
    val dueToday = before.filter {
        it.autoDeductOnDue && it.autoRenew && !it.status.isInactive && it.nextBillingEpochDay == day
    }.associateBy { it.id }
    return after.map { current ->
        if (current.nextBillingEpochDay > day) dueToday[current.id] ?: current else current
    }
}

internal fun selectReminders(
    settings: AppSettings,
    day: Long,
    diagnoses: List<AccountBalanceDiagnosis>,
    due: List<DueReminderItem>,
    manual: Boolean
): ReminderBatch {
    val seen = if (!manual && settings.lastNotifiedEpochDay == day) settings.notifiedItems else emptySet()
    val balances = diagnoses.filter {
        settings.notifyDeficitAlert && it.healthStatus != AccountHealthStatus.HEALTHY &&
            it.reminderKey() !in seen
    }
    val (trial, regular) = due.filter { it.reminderKey() !in seen }
        .partition { it.urgency == DueUrgency.TRIAL_ENDING }
    return ReminderBatch(
        balances,
        if (settings.notifyTrialAlert) trial else emptyList(),
        if (settings.notifyRegularDue) regular else emptyList()
    )
}
