package com.jihuadingyue.app.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jihuadingyue.app.BuildConfig
import com.jihuadingyue.app.JiHuaApp
import com.jihuadingyue.app.domain.SubscriptionEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.util.concurrent.TimeUnit

class SubscriptionCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = inspectionLock.withLock {
        if (inputData.getBoolean(KEY_BACKGROUND_TEST, false)) {
            // 升级时旧版可能仍有排队的诊断任务，正式版直接结束，不发送通知或入账。
            if (!BuildConfig.DEBUG) return Result.success()
            val executedAt = System.currentTimeMillis()
            val result = NotificationHelper.postTest(applicationContext, background = true)
            return Result.success(workDataOf(KEY_EXECUTED to executedAt, KEY_OUTCOME to result))
        }
        val app = applicationContext as? JiHuaApp ?: return Result.failure()
        val repository = app.repository
        val settings = app.preferences.getSnapshot()
        val manual = inputData.getBoolean(KEY_FORCE_MANUAL, false)
        val periodic = BuildConfig.DEBUG && inputData.getBoolean(KEY_PERIODIC, false)
        val today = LocalDate.now()
        val day = today.toEpochDay()

        // 先保留当天自动入账前的订阅状态（尤其是试用转正），余额仍以入账后为准。
        val enabled = manual || settings.notificationsEnabled
        val before = if (enabled) repository.subscriptionsFlow.first() else emptyList()
        val settled = if (inputData.getBoolean(KEY_EDIT, false)) 0 else repository.processAutoDeductions(today)
        if (!enabled) {
            if (periodic) app.preferences.recordInspection(day, emptySet(), true)
            return Result.success()
        }

        val subscriptions = if (settled > 0) repository.subscriptionsFlow.first() else before
        val accounts = repository.accountsFlow.first()
        val rates = settings.toCurrencyRates()
        val diagnoses = SubscriptionEngine.diagnoseAccounts(
            accounts, subscriptions, rates, today, settings.balanceLookaheadDays
        )
        val due = SubscriptionEngine.scanDueReminders(
            subscriptionsForReminder(before, subscriptions, day),
            accounts, rates, today, settings.trialExtraGuard
        )
        val batch = selectReminders(settings, day, diagnoses, due, manual)
        val posted = NotificationHelper.dispatchAlerts(applicationContext, batch, manual)
        if (!manual && (periodic || posted.isNotEmpty())) {
            app.preferences.recordInspection(day, posted, periodic)
        }
        Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK_NAME = "jihuadingyue_daily_check"
        private const val KEY_FORCE_MANUAL = "force_manual"
        private const val KEY_PERIODIC = "periodic"
        private const val KEY_EDIT = "after_edit"
        private const val KEY_BACKGROUND_TEST = "jihuadingyue_background_test"
        private const val TEST_DUE_TAG = "test_due:"
        private const val KEY_EXECUTED = "test_executed"
        private const val KEY_OUTCOME = "test_outcome"

        // 冷启动、周期任务和编辑后的补查可能同时到达，串行执行读、发送、记录。
        private val inspectionLock = Mutex()

        fun schedulePeriodicInspection(context: Context) {
            val request = PeriodicWorkRequestBuilder<SubscriptionCheckWorker>(
                3, TimeUnit.HOURS
            ).setInputData(workDataOf(KEY_PERIODIC to true)).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun triggerImmediateInspection(context: Context, forceManual: Boolean) {
            val request = OneTimeWorkRequestBuilder<SubscriptionCheckWorker>()
                .setInputData(workDataOf(KEY_FORCE_MANUAL to forceManual))
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }

        internal fun scheduleBackgroundTest(context: Context) {
            if (!BuildConfig.DEBUG) return
            val dueAt = System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(1)
            val request = OneTimeWorkRequestBuilder<SubscriptionCheckWorker>()
                .setInputData(workDataOf(KEY_BACKGROUND_TEST to true))
                .addTag("$TEST_DUE_TAG$dueAt")
                .setInitialDelay(1, TimeUnit.MINUTES)
                .keepResultsForAtLeast(1, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                KEY_BACKGROUND_TEST, ExistingWorkPolicy.REPLACE, request
            )
        }

        // 由 WorkManager 已持久化的记录驱动界面，不能把点击按钮当成排队成功。
        internal fun backgroundTestStatus(context: Context) = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(KEY_BACKGROUND_TEST)
            .map { jobs ->
                jobs.mapNotNull { job ->
                    val due = job.tags.firstOrNull { it.startsWith(TEST_DUE_TAG) }
                        ?.removePrefix(TEST_DUE_TAG)?.toLongOrNull() ?: return@mapNotNull null
                    val result = when (job.state) {
                        WorkInfo.State.ENQUEUED -> "已排队，等待系统执行"
                        WorkInfo.State.RUNNING -> "正在执行"
                        WorkInfo.State.SUCCEEDED -> job.outputData.getString(KEY_OUTCOME) ?: "已执行"
                        WorkInfo.State.FAILED -> "任务执行失败"
                        WorkInfo.State.CANCELLED -> "任务已取消"
                        WorkInfo.State.BLOCKED -> "任务等待中"
                    }
                    BackgroundTestStatus(due, job.outputData.getLong(KEY_EXECUTED, 0L), result)
                }.maxByOrNull { it.dueAt }
            }

        fun inspectAfterEdit(context: Context) {
            // 保存订阅只触发提醒，不能因此提前执行自动入账。
            val request = OneTimeWorkRequestBuilder<SubscriptionCheckWorker>()
                .setInputData(workDataOf(KEY_EDIT to true))
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
