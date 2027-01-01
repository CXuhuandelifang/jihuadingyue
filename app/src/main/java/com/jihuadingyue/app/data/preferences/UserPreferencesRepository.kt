package com.jihuadingyue.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jihuadingyue.app.BuildConfig
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.domain.CurrencyRates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "jihuadingyue_prefs")

@Serializable
enum class AppThemeMode(val labelCn: String) {
    LIGHT("白天"),
    DARK("夜间"),
    SYSTEM("跟随系统");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

@Serializable
data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val fontScale: Float = 1.0f,
    val notificationsEnabled: Boolean = true,
    val notifyDeficitAlert: Boolean = true,
    val notifyTrialAlert: Boolean = true,
    val notifyRegularDue: Boolean = true,
    val balanceLookaheadDays: Int = 14,
    val monthlyBudgetCapCny: Double = 300.0,
    val defaultRemindDays: Int = 3,
    val trialExtraGuard: Boolean = true,
    val defaultAutoDeduct: Boolean = false,
    val fxMarkupPercent: Double = 0.0,
    val privacyMaskAmounts: Boolean = false,
    val customRates: Map<String, Double> = emptyMap(),
    val demoSeeded: Boolean = false,
    val lastNotifiedEpochDay: Long = -1L,
    val notifiedItems: Set<String> = emptySet(),
    val lastPeriodicCheckMillis: Long = 0L
) {
    fun toCurrencyRates(): CurrencyRates {
        val map = customRates.mapNotNull { (code, value) ->
            val currency = CurrencyCode.entries.firstOrNull { it.code == code }
            if (currency != null && value > 0.0) currency to value else null
        }.toMap()
        return CurrencyRates(
            customRatesToCny = map,
            fxMarkupPercent = fxMarkupPercent
        )
    }
}

class UserPreferencesRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val FONT_SCALE = floatPreferencesKey("app_font_scale")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_DEFICIT_ALERT = booleanPreferencesKey("notify_deficit_alert")
        val NOTIFY_TRIAL_ALERT = booleanPreferencesKey("notify_trial_alert")
        val NOTIFY_REGULAR_DUE = booleanPreferencesKey("notify_regular_due")
        val BALANCE_LOOKAHEAD_DAYS = intPreferencesKey("balance_lookahead_days")
        val MONTHLY_BUDGET_CAP_CNY = doublePreferencesKey("monthly_budget_cap_cny")
        val DEFAULT_REMIND_DAYS = intPreferencesKey("default_remind_days")
        val TRIAL_EXTRA_GUARD = booleanPreferencesKey("trial_extra_guard")
        val DEFAULT_AUTO_DEDUCT = booleanPreferencesKey("default_auto_deduct")
        val FX_MARKUP_PERCENT = doublePreferencesKey("fx_markup_percent")
        val PRIVACY_MASK_AMOUNTS = booleanPreferencesKey("privacy_mask_amounts")
        val CUSTOM_RATES_JSON = stringPreferencesKey("custom_rates_json")
        val DEMO_SEEDED = booleanPreferencesKey("demo_seeded")
        val LAST_NOTIFIED_EPOCH_DAY = longPreferencesKey("last_notified_epoch_day")
        val NOTIFIED_ITEMS = stringSetPreferencesKey("notified_items")
        val LAST_PERIODIC_CHECK = longPreferencesKey("last_periodic_check")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rawRates = prefs[Keys.CUSTOM_RATES_JSON]
        val parsedRates: Map<String, Double> = if (!rawRates.isNullOrBlank()) {
            runCatching { json.decodeFromString<Map<String, Double>>(rawRates) }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        AppSettings(
            themeMode = AppThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.30f),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notifyDeficitAlert = prefs[Keys.NOTIFY_DEFICIT_ALERT] ?: true,
            notifyTrialAlert = prefs[Keys.NOTIFY_TRIAL_ALERT] ?: true,
            notifyRegularDue = prefs[Keys.NOTIFY_REGULAR_DUE] ?: true,
            balanceLookaheadDays = prefs[Keys.BALANCE_LOOKAHEAD_DAYS] ?: 14,
            monthlyBudgetCapCny = prefs[Keys.MONTHLY_BUDGET_CAP_CNY] ?: 300.0,
            defaultRemindDays = prefs[Keys.DEFAULT_REMIND_DAYS] ?: 3,
            trialExtraGuard = prefs[Keys.TRIAL_EXTRA_GUARD] ?: true,
            defaultAutoDeduct = prefs[Keys.DEFAULT_AUTO_DEDUCT] ?: false,
            fxMarkupPercent = prefs[Keys.FX_MARKUP_PERCENT] ?: 0.0,
            privacyMaskAmounts = prefs[Keys.PRIVACY_MASK_AMOUNTS] ?: false,
            customRates = parsedRates,
            demoSeeded = prefs[Keys.DEMO_SEEDED] ?: false,
            lastNotifiedEpochDay = prefs[Keys.LAST_NOTIFIED_EPOCH_DAY] ?: -1L,
            notifiedItems = prefs[Keys.NOTIFIED_ITEMS].orEmpty(),
            lastPeriodicCheckMillis = if (BuildConfig.DEBUG) prefs[Keys.LAST_PERIODIC_CHECK] ?: 0L else 0L
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotifyDeficitAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_DEFICIT_ALERT] = enabled }
    }

    suspend fun setNotifyTrialAlert(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_TRIAL_ALERT] = enabled }
    }

    suspend fun setNotifyRegularDue(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_REGULAR_DUE] = enabled }
    }

    suspend fun setBalanceLookaheadDays(days: Int) {
        context.dataStore.edit { it[Keys.BALANCE_LOOKAHEAD_DAYS] = days.coerceIn(3, 90) }
    }

    suspend fun setMonthlyBudgetCapCny(capCny: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_BUDGET_CAP_CNY] = capCny.coerceAtLeast(0.0) }
    }

    suspend fun setDefaultRemindDays(days: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_REMIND_DAYS] = days.coerceIn(0, 30) }
    }

    suspend fun setTrialExtraGuard(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TRIAL_EXTRA_GUARD] = enabled }
    }

    suspend fun setDefaultAutoDeduct(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_AUTO_DEDUCT] = enabled }
    }

    suspend fun setFxMarkupPercent(percent: Double) {
        context.dataStore.edit { it[Keys.FX_MARKUP_PERCENT] = percent.coerceIn(0.0, 10.0) }
    }

    suspend fun setPrivacyMaskAmounts(masked: Boolean) {
        context.dataStore.edit { it[Keys.PRIVACY_MASK_AMOUNTS] = masked }
    }

    suspend fun updateExchangeRate(currency: CurrencyCode, rateToCny: Double) {
        if (currency == CurrencyCode.CNY || rateToCny <= 0.0) return
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.CUSTOM_RATES_JSON]?.let {
                runCatching { json.decodeFromString<Map<String, Double>>(it) }.getOrDefault(emptyMap())
            } ?: emptyMap()
            val updated = existing.toMutableMap().apply { put(currency.code, rateToCny) }
            prefs[Keys.CUSTOM_RATES_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun resetExchangeRates() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.CUSTOM_RATES_JSON)
        }
    }

    suspend fun replaceCustomRates(rates: Map<String, Double>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_RATES_JSON] = json.encodeToString(rates)
        }
    }

    suspend fun markDemoSeeded() {
        context.dataStore.edit { it[Keys.DEMO_SEEDED] = true }
    }

    suspend fun recordInspection(epochDay: Long, posted: Set<String>, periodic: Boolean) {
        context.dataStore.edit { prefs ->
            if (BuildConfig.DEBUG && periodic) prefs[Keys.LAST_PERIODIC_CHECK] = System.currentTimeMillis()
            val previous = if (prefs[Keys.LAST_NOTIFIED_EPOCH_DAY] == epochDay) {
                prefs[Keys.NOTIFIED_ITEMS].orEmpty()
            } else emptySet()
            prefs[Keys.LAST_NOTIFIED_EPOCH_DAY] = epochDay
            prefs[Keys.NOTIFIED_ITEMS] = previous + posted
        }
    }
}
