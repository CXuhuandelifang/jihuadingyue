package com.jihuadingyue.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jihuadingyue.app.JiHuaApp
import com.jihuadingyue.app.domain.SubscriptionEngine
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class SubscriptionCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? JiHuaApp ?: return Result.failure()
        val repository = app.repository
        val preferences = app.preferences
        val forceManual = inputData.getBoolean(KEY_FORCE_MANUAL, false)

        val today = LocalDate.now()

        // 1. 先处理开启了自动入账扣减的到期订阅
        repository.processAutoDeductions(today)

        val settings = preferences.getSnapshot()
        if (!forceManual && !settings.notificationsEnabled) {
            return Result.success()
        }

        // 后台自动巡检每日最多通知一次，避免重复打扰
        val todayEpoch = today.toEpochDay()
        if (!forceManual && settings.lastNotifiedEpochDay == todayEpoch) {
            return Result.success()
        }

        val accounts = repository.accountsFlow.first()
        val subscriptions = repository.subscriptionsFlow.first()
        val rates = settings.toCurrencyRates()

        val diagnoses = SubscriptionEngine.diagnoseAccounts(
            accounts = accounts,
            subscriptions = subscriptions,
            rates = rates,
            today = today,
            lookaheadDays = settings.balanceLookaheadDays
        )

        val dueReminders = SubscriptionEngine.scanDueReminders(
            subscriptions = subscriptions,
            accounts = accounts,
            rates = rates,
            today = today,
            trialExtraGuard = settings.trialExtraGuard
        )

        val sent = NotificationHelper.dispatchAlerts(
            context = applicationContext,
            accountDiagnoses = diagnoses,
            dueReminders = dueReminders,
            sendAllClearIfManual = forceManual,
            enableDeficitAlert = settings.notifyDeficitAlert,
            enableTrialAlert = settings.notifyTrialAlert,
            enableRegularDue = settings.notifyRegularDue
        )

        if (sent > 0 && !forceManual) {
            preferences.setLastNotifiedEpochDay(todayEpoch)
        }

        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK_NAME = "jihuadingyue_daily_check"
        const val KEY_FORCE_MANUAL = "force_manual"

        fun schedulePeriodicInspection(context: Context) {
            val request = PeriodicWorkRequestBuilder<SubscriptionCheckWorker>(
                12, TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun triggerImmediateInspection(context: Context, forceManual: Boolean = true) {
            val request = OneTimeWorkRequestBuilder<SubscriptionCheckWorker>()
                .setInputData(workDataOf(KEY_FORCE_MANUAL to forceManual))
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
