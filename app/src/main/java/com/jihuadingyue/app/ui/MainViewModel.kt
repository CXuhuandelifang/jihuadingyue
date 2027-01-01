package com.jihuadingyue.app.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jihuadingyue.app.JiHuaApp
import com.jihuadingyue.app.data.local.BillingRecordEntity
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.data.preferences.AppSettings
import com.jihuadingyue.app.data.preferences.AppThemeMode
import com.jihuadingyue.app.data.preferences.UserPreferencesRepository
import com.jihuadingyue.app.data.repository.SubscriptionRepository
import com.jihuadingyue.app.domain.AccountBalanceDiagnosis
import com.jihuadingyue.app.domain.AccountHealthStatus
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.DueReminderItem
import com.jihuadingyue.app.domain.SpendingForecastSummary
import com.jihuadingyue.app.domain.SubscriptionEngine
import com.jihuadingyue.app.notification.SubscriptionCheckWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class AppUiState(
    val isLoading: Boolean = true,
    val accounts: List<PaymentAccountEntity> = emptyList(),
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val billingRecords: List<BillingRecordEntity> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val rates: CurrencyRates = CurrencyRates(),
    val forecast: SpendingForecastSummary? = null,
    val accountDiagnoses: List<AccountBalanceDiagnosis> = emptyList(),
    val dueReminders: List<DueReminderItem> = emptyList()
) {
    val alertAccountCount: Int
        get() = accountDiagnoses.count { it.healthStatus != AccountHealthStatus.HEALTHY }

    val deficitAccountCount: Int
        get() = accountDiagnoses.count { it.healthStatus == AccountHealthStatus.DEFICIT }

    val totalBadgeAlerts: Int
        get() = alertAccountCount + dueReminders.size
}

class MainViewModel(
    private val repository: SubscriptionRepository,
    private val preferences: UserPreferencesRepository,
    private val requestInspection: () -> Unit
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    val uiState: StateFlow<AppUiState> = combine(
        repository.accountsFlow,
        repository.subscriptionsFlow,
        repository.billingRecordsFlow,
        preferences.settingsFlow
    ) { accounts, subscriptions, records, settings ->
        val today = LocalDate.now()
        val rates = settings.toCurrencyRates()

        val diagnoses = SubscriptionEngine.diagnoseAccounts(
            accounts = accounts,
            subscriptions = subscriptions,
            rates = rates,
            today = today,
            lookaheadDays = settings.balanceLookaheadDays
        )

        val reminders = SubscriptionEngine.scanDueReminders(
            subscriptions = subscriptions,
            accounts = accounts,
            rates = rates,
            today = today,
            trialExtraGuard = settings.trialExtraGuard
        )

        val forecast = SubscriptionEngine.buildForecastSummary(
            subscriptions = subscriptions,
            billingRecords = records,
            accounts = accounts,
            rates = rates,
            today = today,
            forecastMonths = 6
        )

        AppUiState(
            isLoading = false,
            accounts = accounts,
            subscriptions = subscriptions,
            billingRecords = records,
            settings = settings,
            rates = rates,
            forecast = forecast,
            accountDiagnoses = diagnoses,
            dueReminders = reminders
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState(isLoading = true)
    )

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun saveSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val isNew = sub.id == 0L
            repository.saveSubscription(sub)
            requestInspection()
            _messages.emit(if (isNew) "已添加订阅「${sub.name}」" else "已保存「${sub.name}」修改")
        }
    }

    fun deleteSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            repository.deleteSubscription(sub)
            _messages.emit("已删除订阅「${sub.name}」")
        }
    }

    fun toggleSubscriptionPause(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val nextStatus = if (sub.status.isInactive) {
                SubscriptionStatus.ACTIVE
            } else {
                SubscriptionStatus.PAUSED
            }
            repository.saveSubscription(
                sub.copy(
                    status = nextStatus,
                    autoRenew = if (nextStatus == SubscriptionStatus.ACTIVE) true else sub.autoRenew
                )
            )
            _messages.emit(
                if (nextStatus == SubscriptionStatus.PAUSED) "已暂停「${sub.name}」"
                else "已恢复「${sub.name}」"
            )
            if (nextStatus == SubscriptionStatus.ACTIVE) requestInspection()
        }
    }

    fun cancelSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            repository.saveSubscription(
                sub.copy(
                    status = SubscriptionStatus.CANCELLED,
                    autoRenew = false
                )
            )
            _messages.emit("已取消订阅「${sub.name}」，不再计入后续扣费与差额预警")
        }
    }

    fun settleSubscriptionCharge(sub: SubscriptionEntity) {
        viewModelScope.launch {
            val ok = repository.settleSubscriptionCharge(sub.id)
            if (ok) {
                _messages.emit("已确认「${sub.name}」扣款入账，自动推进至下一计费周期")
            }
        }
    }

    fun saveAccount(account: PaymentAccountEntity) {
        viewModelScope.launch {
            val isNew = account.id == 0L
            repository.saveAccount(account)
            requestInspection()
            _messages.emit(if (isNew) "已新增账户「${account.name}」" else "已更新账户「${account.name}」")
        }
    }

    fun deleteAccount(account: PaymentAccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            _messages.emit("已移除账户「${account.name}」")
        }
    }

    fun adjustAccountBalance(account: PaymentAccountEntity, delta: Double) {
        viewModelScope.launch {
            repository.adjustAccountBalance(account.id, delta)
            requestInspection()
            val action = if (delta >= 0) "充值入账" else "调减余额"
            _messages.emit("「${account.name}」已$action")
        }
    }

    fun setExactAccountBalance(account: PaymentAccountEntity, newBalance: Double) {
        viewModelScope.launch {
            repository.saveAccount(account.copy(balance = CurrencyRates.round2(newBalance)))
            requestInspection()
            _messages.emit("已校准「${account.name}」当前余额")
        }
    }

    fun deleteBillingRecord(record: BillingRecordEntity) {
        viewModelScope.launch {
            repository.deleteBillingRecord(record)
            _messages.emit("已删除一条账单记录")
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
            _messages.emit("外观已切换为「${mode.labelCn}」")
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            preferences.setFontScale(scale)
            val pct = (scale * 100).toInt()
            _messages.emit("全局显示字号已调整为 $pct%")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            if (enabled) requestInspection()
        }
    }

    fun setNotifyDeficitAlert(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotifyDeficitAlert(enabled)
            if (enabled) requestInspection()
        }
    }

    fun setNotifyTrialAlert(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotifyTrialAlert(enabled)
            if (enabled) requestInspection()
        }
    }

    fun setNotifyRegularDue(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotifyRegularDue(enabled)
            if (enabled) requestInspection()
        }
    }

    fun setBalanceLookaheadDays(days: Int) {
        viewModelScope.launch {
            preferences.setBalanceLookaheadDays(days)
            requestInspection()
            _messages.emit("余额告警窗口已调整为未来 $days 天")
        }
    }

    fun setMonthlyBudgetCap(capCny: Double) {
        viewModelScope.launch {
            preferences.setMonthlyBudgetCapCny(capCny)
            _messages.emit(if (capCny > 0) "月度预算上限已设为 ¥${capCny.toInt()}" else "已关闭月度预算上限显示")
        }
    }

    fun setDefaultRemindDays(days: Int) {
        viewModelScope.launch {
            preferences.setDefaultRemindDays(days)
            _messages.emit("新建订阅默认提醒时间已设为提前 $days 天")
        }
    }

    fun setTrialExtraGuard(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setTrialExtraGuard(enabled)
            if (enabled) requestInspection()
        }
    }

    fun setDefaultAutoDeduct(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDefaultAutoDeduct(enabled)
        }
    }

    fun setFxMarkupPercent(percent: Double) {
        viewModelScope.launch {
            preferences.setFxMarkupPercent(percent)
            _messages.emit(
                if (percent > 0.0) "已启用外币刷卡手续费模拟 (+$percent%)"
                else "已设为 0% 纯基准汇率折算"
            )
        }
    }

    fun setPrivacyMaskAmounts(masked: Boolean) {
        viewModelScope.launch {
            preferences.setPrivacyMaskAmounts(masked)
            _messages.emit(if (masked) "已开启余额隐私遮罩" else "已恢复显示真实余额")
        }
    }

    fun runImmediateAutoDeductions() {
        viewModelScope.launch {
            val settled = repository.processAutoDeductions(LocalDate.now())
            if (settled > 0) {
                _messages.emit("已自动结算入账 $settled 笔到期订阅")
            } else {
                _messages.emit("当前没有待自动结算的到期订阅")
            }
        }
    }

    fun exportCsvToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val csv = repository.exportSubscriptionsCsv()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开导出文件流")
                }
            }.onSuccess {
                _messages.emit("CSV 订阅对账表导出成功")
            }.onFailure { err ->
                _messages.emit("导出失败：${err.localizedMessage ?: "未知错误"}")
            }
        }
    }

    fun updateExchangeRate(currency: CurrencyCode, rateToCny: Double) {
        viewModelScope.launch {
            preferences.updateExchangeRate(currency, rateToCny)
            _messages.emit("已更新 ${currency.code} 汇率为 1 ${currency.code} = ¥$rateToCny")
        }
    }

    fun resetExchangeRates() {
        viewModelScope.launch {
            preferences.resetExchangeRates()
            _messages.emit("已恢复默认参考汇率")
        }
    }

    fun triggerManualCheck(context: Context) {
        SubscriptionCheckWorker.triggerImmediateInspection(context, forceManual = true)
        _messages.tryEmit("已安排测试推送，请查看系统通知栏")
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开导出文件流")
                }
            }.onSuccess {
                _messages.emit("✅ JSON 备份导出成功")
            }.onFailure { err ->
                _messages.emit("导出失败：${err.localizedMessage ?: "未知错误"}")
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri, replaceExisting: Boolean) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("无法读取所选备份文件")
                }
                repository.importBackupJson(raw, replaceExisting = replaceExisting)
            }.onSuccess { payload ->
                requestInspection()
                _messages.emit(
                    "✅ 导入成功：${payload.subscriptions.size} 项订阅、${payload.accounts.size} 个账户、${payload.billingRecords.size} 条流水"
                )
            }.onFailure { err ->
                _messages.emit("导入失败，请确认文件为有效备份 JSON：${err.localizedMessage ?: ""}")
            }
        }
    }

    fun resetToDemoData() {
        viewModelScope.launch {
            repository.seedShowcaseData()
            _messages.emit("已载入示例订阅与账户数据")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _messages.emit("已清空本地所有订阅、账户与历史流水")
        }
    }

    class Factory(private val app: JiHuaApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app.repository, app.preferences) {
                SubscriptionCheckWorker.inspectAfterEdit(app)
            } as T
        }
    }
}
