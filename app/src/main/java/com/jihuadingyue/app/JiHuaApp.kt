package com.jihuadingyue.app

import android.app.Application
import com.jihuadingyue.app.data.local.AppDatabase
import com.jihuadingyue.app.data.preferences.UserPreferencesRepository
import com.jihuadingyue.app.data.repository.SubscriptionRepository
import com.jihuadingyue.app.notification.NotificationHelper
import com.jihuadingyue.app.notification.SubscriptionCheckWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class JiHuaApp : Application() {
    var lastForegroundAt: Long = 0L
        internal set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: SubscriptionRepository by lazy {
        SubscriptionRepository(database, preferences)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        SubscriptionCheckWorker.schedulePeriodicInspection(this)

        appScope.launch {
            // 公开发行版首次安装默认保持清爽空白账本；用户可在首页空状态或设置中主动一键载入示例体验
            preferences.markDemoSeeded()
        }
    }
}
