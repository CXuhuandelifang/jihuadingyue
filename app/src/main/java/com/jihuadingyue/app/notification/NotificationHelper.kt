package com.jihuadingyue.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jihuadingyue.app.MainActivity
import com.jihuadingyue.app.R
import com.jihuadingyue.app.domain.AccountBalanceDiagnosis
import com.jihuadingyue.app.domain.AccountHealthStatus
import com.jihuadingyue.app.domain.DueReminderItem
import com.jihuadingyue.app.domain.DueUrgency
import com.jihuadingyue.app.domain.formatMoney

object NotificationHelper {

    const val CHANNEL_HIGH_ALERT = "channel_balance_and_trial_alert"
    const val CHANNEL_DUE_REMINDER = "channel_subscription_due_reminder"

    private const val NOTIF_ID_BALANCE = 2001
    private const val NOTIF_ID_TRIAL = 2002
    private const val NOTIF_ID_DUE = 2003
    private const val NOTIF_ID_MANUAL_OK = 2004

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alertChannel = NotificationChannel(
            CHANNEL_HIGH_ALERT,
            "余额不足与试用转正告警",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "当扣款账户余额不足以支付近期订阅、低于安全水位线，或免费试用即将扣费转正时发出高优提醒"
            enableVibration(true)
        }

        val dueChannel = NotificationChannel(
            CHANNEL_DUE_REMINDER,
            "订阅到期续费提醒",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "在订阅扣款日前按设定的提前天数发送续费提醒"
        }

        manager.createNotificationChannel(alertChannel)
        manager.createNotificationChannel(dueChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun openSystemNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    private fun buildContentIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * 根据当前账户诊断与到期扫描结果发送系统通知。
     * 返回实际发出的通知条数。
     */
    fun dispatchAlerts(
        context: Context,
        accountDiagnoses: List<AccountBalanceDiagnosis>,
        dueReminders: List<DueReminderItem>,
        sendAllClearIfManual: Boolean = false,
        enableDeficitAlert: Boolean = true,
        enableTrialAlert: Boolean = true,
        enableRegularDue: Boolean = true
    ): Int {
        if (!hasNotificationPermission(context)) return 0

        val manager = NotificationManagerCompat.from(context)
        val pendingIntent = buildContentIntent(context)
        var sentCount = 0

        // 1. 账户余额告警（严重缺口 + 跌破安全水位）
        val deficitAccounts = accountDiagnoses.filter { it.healthStatus == AccountHealthStatus.DEFICIT }
        val lowAccounts = accountDiagnoses.filter { it.healthStatus == AccountHealthStatus.BELOW_SAFETY_LINE }

        if (enableDeficitAlert && (deficitAccounts.isNotEmpty() || lowAccounts.isNotEmpty())) {
            val title = if (deficitAccounts.isNotEmpty()) {
                "⚠️ ${deficitAccounts.size} 个扣款账户余额不足！"
            } else {
                "🔔 ${lowAccounts.size} 个支付账户低于安全水位线"
            }

            val lines = buildList {
                deficitAccounts.forEach { diag ->
                    val gapStr = formatMoney(diag.shortfallInAccountCurrency, diag.account.currency)
                    val curStr = formatMoney(diag.account.balance, diag.account.currency)
                    add("【缺口 $gapStr】${diag.account.name} 当前仅剩 $curStr，近期应扣 ${formatMoney(diag.upcomingChargesInAccountCurrency, diag.account.currency)}")
                }
                lowAccounts.forEach { diag ->
                    val projStr = formatMoney(diag.projectedBalanceAfterWindow, diag.account.currency)
                    val lineStr = formatMoney(diag.account.lowBalanceThreshold, diag.account.currency)
                    add("【低于安全线】${diag.account.name} 扣款后预计剩 $projStr（安全线 $lineStr）")
                }
            }

            val summaryText = lines.first()
            val bigText = lines.joinToString("\n")

            val notification = NotificationCompat.Builder(context, CHANNEL_HIGH_ALERT)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(summaryText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            try {
                manager.notify(NOTIF_ID_BALANCE, notification)
                sentCount++
            } catch (_: SecurityException) {
            }
        }

        // 2. 免费试用即将转正扣费高优告警
        val trialReminders = dueReminders.filter { it.urgency == DueUrgency.TRIAL_ENDING }
        if (enableTrialAlert && trialReminders.isNotEmpty()) {
            val first = trialReminders.first()
            val dayLabel = if (first.daysUntilDue == 0L) "今天" else "${first.daysUntilDue} 天后"
            val title = "🚨 免费试用即将扣费转正 (${trialReminders.size} 项)"
            val bodyLines = trialReminders.map { item ->
                val whenStr = if (item.daysUntilDue <= 0L) "今日" else "${item.daysUntilDue}天后"
                "${item.subscription.iconEmoji} ${item.subscription.name}：$whenStr 将扣款 ${formatMoney(item.subscription.amount, item.subscription.currency)}"
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_HIGH_ALERT)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText("${first.subscription.name} 将在 $dayLabel 自动转正扣费，不续用请及时取消")
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyLines.joinToString("\n")))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            try {
                manager.notify(NOTIF_ID_TRIAL, notification)
                sentCount++
            } catch (_: SecurityException) {
            }
        }

        // 3. 常规到期与今日扣款提醒
        val regularReminders = dueReminders.filter { it.urgency != DueUrgency.TRIAL_ENDING }
        if (enableRegularDue && regularReminders.isNotEmpty()) {
            val lines = regularReminders.take(5).map { item ->
                val tag = when {
                    item.daysUntilDue < 0 -> "已逾期 ${-item.daysUntilDue} 天"
                    item.daysUntilDue == 0L -> "今日扣款"
                    else -> "${item.daysUntilDue} 天后到期"
                }
                "${item.subscription.iconEmoji} ${item.subscription.name} ($tag · ${formatMoney(item.subscription.amount, item.subscription.currency)})"
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_DUE_REMINDER)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("📅 近期有 ${regularReminders.size} 项订阅到期或待确认")
                .setContentText(lines.first())
                .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            try {
                manager.notify(NOTIF_ID_DUE, notification)
                sentCount++
            } catch (_: SecurityException) {
            }
        }

        if (sentCount == 0 && sendAllClearIfManual) {
            val okNotification = NotificationCompat.Builder(context, CHANNEL_DUE_REMINDER)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("✅ 订阅与账户余额巡检正常")
                .setContentText("所有扣款账户余额充足，近期暂无紧急到期订阅")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            try {
                manager.notify(NOTIF_ID_MANUAL_OK, okNotification)
                sentCount++
            } catch (_: SecurityException) {
            }
        }

        return sentCount
    }
}
