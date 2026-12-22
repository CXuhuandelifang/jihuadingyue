package com.jihuadingyue.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.SubscriptionEngine
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.screens.AboutAppScreen
import com.jihuadingyue.app.ui.screens.AccountsAndMoreScreen
import com.jihuadingyue.app.ui.screens.ChangelogScreen
import com.jihuadingyue.app.ui.screens.CurrencyConverterScreen
import com.jihuadingyue.app.ui.screens.DashboardScreen
import com.jihuadingyue.app.ui.screens.ForecastScreen
import com.jihuadingyue.app.ui.screens.HelpGuideScreen
import com.jihuadingyue.app.ui.screens.ReportIssueScreen
import com.jihuadingyue.app.ui.screens.SettingsScreen
import com.jihuadingyue.app.ui.screens.SubscriptionsScreen
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.JiHuaDingYueTheme
import com.jihuadingyue.app.ui.theme.StageHairline
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StageNavBarBg
import com.jihuadingyue.app.ui.theme.StageNavIndicator
import java.time.LocalDate

private fun buildRichShowcaseUiState(): AppUiState {
    val today = LocalDate.now()
    val rates = CurrencyRates()

    val accounts = listOf(
        PaymentAccountEntity(
            id = 1L,
            name = "美区虚拟卡",
            type = AccountType.VIRTUAL_CARD,
            customTypeLabel = "WildCard 美元卡",
            cardIdentifier = "4092",
            badgeText = "VISA",
            balanceMode = AccountBalanceMode.PREPAID,
            currency = CurrencyCode.USD,
            balance = 16.50,
            lowBalanceThreshold = 25.0,
            customLookaheadDays = 14,
            colorHex = 0xFF0F2342
        ),
        PaymentAccountEntity(
            id = 2L,
            name = "订阅小荷包",
            type = AccountType.DIGITAL_WALLET,
            customTypeLabel = "支付宝自动扣款专户",
            cardIdentifier = "专享",
            badgeText = "ALIPAY",
            balanceMode = AccountBalanceMode.PREPAID,
            currency = CurrencyCode.CNY,
            balance = 136.0,
            lowBalanceThreshold = 80.0,
            customLookaheadDays = 14,
            colorHex = 0xFF133A36
        ),
        PaymentAccountEntity(
            id = 3L,
            name = "招行全币种卡",
            type = AccountType.BANK_CARD,
            customTypeLabel = "招商银行信用卡",
            cardIdentifier = "8821",
            badgeText = "MASTER",
            balanceMode = AccountBalanceMode.CREDIT_AUTOPAY,
            currency = CurrencyCode.CNY,
            balance = 0.0,
            customLookaheadDays = 30,
            colorHex = 0xFF27303F
        )
    )

    val subscriptions = listOf(
        SubscriptionEntity(
            id = 101L,
            name = "ChatGPT Plus",
            category = SubscriptionCategory.AI_SAAS,
            amount = 20.0,
            currency = CurrencyCode.USD,
            billingCycle = BillingCycle.MONTHLY,
            nextBillingEpochDay = today.plusDays(2).toEpochDay(),
            status = SubscriptionStatus.ACTIVE,
            autoRenew = true,
            remindDaysBefore = 5,
            paymentAccountId = 1L
        ),
        SubscriptionEntity(
            id = 102L,
            name = "Apple Music",
            category = SubscriptionCategory.ENTERTAINMENT,
            amount = 11.0,
            currency = CurrencyCode.CNY,
            billingCycle = BillingCycle.MONTHLY,
            nextBillingEpochDay = today.plusDays(3).toEpochDay(),
            status = SubscriptionStatus.TRIAL,
            autoRenew = true,
            remindDaysBefore = 5,
            paymentAccountId = 2L
        ),
        SubscriptionEntity(
            id = 103L,
            name = "iCloud+ 200GB",
            category = SubscriptionCategory.CLOUD_SERVER,
            amount = 21.0,
            currency = CurrencyCode.CNY,
            billingCycle = BillingCycle.MONTHLY,
            nextBillingEpochDay = today.plusDays(5).toEpochDay(),
            status = SubscriptionStatus.ACTIVE,
            autoRenew = true,
            remindDaysBefore = 3,
            paymentAccountId = 3L
        ),
        SubscriptionEntity(
            id = 104L,
            name = "京东 PLUS 年卡",
            category = SubscriptionCategory.LIFE_SHOPPING,
            amount = 99.0,
            currency = CurrencyCode.CNY,
            billingCycle = BillingCycle.YEARLY,
            nextBillingEpochDay = today.plusMonths(2).toEpochDay(),
            status = SubscriptionStatus.ACTIVE,
            autoRenew = true,
            remindDaysBefore = 7,
            paymentAccountId = 3L
        )
    )

    val diagnoses = SubscriptionEngine.diagnoseAccounts(accounts, subscriptions, rates, today, 14)
    val reminders = SubscriptionEngine.scanDueReminders(subscriptions, accounts, rates, today)
    val forecast = SubscriptionEngine.buildForecastSummary(subscriptions, emptyList(), accounts, rates, today, 6)

    return AppUiState(
        isLoading = false,
        accounts = accounts,
        subscriptions = subscriptions,
        billingRecords = emptyList(),
        settings = AppSettings(),
        rates = rates,
        forecast = forecast,
        accountDiagnoses = diagnoses,
        dueReminders = reminders
    )
}

@Composable
private fun PreviewTabFrame(
    state: AppUiState,
    activeTab: Int,
    content: @Composable () -> Unit
) {
    JiHuaDingYueTheme(
        themeMode = state.settings.themeMode,
        fontScaleMultiplier = state.settings.fontScale
    ) {
        Scaffold(
            containerColor = StageMistCanvas,
            bottomBar = {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = StageHairline)
                    NavigationBar(containerColor = StageNavBarBg, tonalElevation = 0.dp) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StageInkPrimary,
                            selectedTextColor = StageInkPrimary,
                            indicatorColor = StageNavIndicator,
                            unselectedIconColor = StageInkMuted,
                            unselectedTextColor = StageInkMuted
                        )
                        NavigationBarItem(
                            selected = activeTab == 0,
                            onClick = {},
                            colors = navColors,
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = null) },
                            label = { Text("总览") }
                        )
                        NavigationBarItem(
                            selected = activeTab == 1,
                            onClick = {},
                            colors = navColors,
                            icon = {
                                BadgedBox(badge = {
                                    if (activeTab != 1 && state.deficitAccountCount > 0) {
                                        Badge(containerColor = CoralAccent)
                                    }
                                }) { Icon(Icons.Default.AccountBalanceWallet, contentDescription = null) }
                            },
                            label = { Text("卡包") }
                        )
                        NavigationBarItem(
                            selected = activeTab == 2,
                            onClick = {},
                            colors = navColors,
                            icon = { Icon(Icons.Default.Autorenew, contentDescription = null) },
                            label = { Text("订阅") }
                        )
                        NavigationBarItem(
                            selected = activeTab == 3,
                            onClick = {},
                            colors = navColors,
                            icon = { Icon(Icons.Default.Insights, contentDescription = null) },
                            label = { Text("预测") }
                        )
                        NavigationBarItem(
                            selected = activeTab == 4,
                            onClick = {},
                            colors = navColors,
                            icon = { Icon(Icons.Default.Tune, contentDescription = null) },
                            label = { Text("设置") }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                content()
            }
        }
    }
}

@Preview(name = "Tab0_Dashboard", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab0DashboardScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 0) {
        DashboardScreen(
            uiState = state,
            onAddWithTemplate = {},
            onEditSubscription = {},
            onSettleSubscription = {},
            onTopUpAccount = { _, _ -> },
            onNavigateToAccounts = {},
            onNavigateToForecast = {}
        )
    }
}

@Preview(name = "Tab1_Subscriptions", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab1SubscriptionsScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 2) {
        SubscriptionsScreen(
            uiState = state,
            onAddSubscription = {},
            onEditSubscription = {},
            onTogglePause = {},
            onSettleCharge = {}
        )
    }
}

@Preview(name = "Tab2_Forecast", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab2ForecastScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 3) {
        ForecastScreen(uiState = state)
    }
}

@Preview(name = "Tab3_Accounts", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab3AccountsScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 1) {
        AccountsAndMoreScreen(
            uiState = state,
            selectedSubTab = 0,
            onSelectSubTab = {},
            onAddAccount = {},
            onEditAccount = {},
            onTopUpAccount = { _, _ -> },
            onDeleteBillingRecord = {},
            onToggleNotifications = {},
            onTestNotification = {},
            onChangeLookaheadDays = {},
            onChangeBudgetCap = {},
            onUpdateRate = { _, _ -> },
            onResetRates = {},
            onExportJson = {},
            onImportJsonReplace = {},
            onImportJsonMerge = {},
            onReloadDemoData = {},
            onClearAllData = {}
        )
    }
}

@Preview(name = "Tab4_Settings", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab4SettingsScreenshot() {
    val base = buildRichShowcaseUiState()
    val settings = base.settings.copy(
        fxMarkupPercent = 1.5,
        monthlyBudgetCapCny = 300.0,
        customRates = mapOf("USD" to 7.25)
    )
    val state = base.copy(settings = settings, rates = settings.toCurrencyRates())
    PreviewTabFrame(state, activeTab = 4) {
        SettingsScreen(
            uiState = state,
            onOpenSubRoute = {},
            onChangeThemeMode = {},
            onChangeFontScale = {},
            onToggleNotifications = {},
            onTestNotification = {},
            onOpenSystemNotificationSettings = {},
            onToggleNotifyDeficit = {},
            onToggleNotifyTrialAndGuard = {},
            onToggleNotifyRegularDue = {},
            onChangeDefaultRemindDays = {},
            onChangeLookaheadDays = {},
            onChangeFxMarkupPercent = {},
            onChangeBudgetCap = {},
            onTogglePrivacyMask = {},
            onToggleDefaultAutoDeduct = {},
            onRunImmediateAutoDeductions = {},
            onExportJson = {},
            onExportCsv = {},
            onImportJsonReplace = {},
            onImportJsonMerge = {},
            onReloadDemoData = {},
            onClearAllData = {}
        )
    }
}

@Preview(name = "Tab4_Settings_Full", widthDp = 393, heightDp = 2680, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab4SettingsFullScreenshot() {
    Tab4SettingsScreenshot()
}

@Preview(name = "Tab4_Settings_Night", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab4SettingsNightScreenshot() {
    val base = buildRichShowcaseUiState()
    val settings = base.settings.copy(
        themeMode = AppThemeMode.DARK,
        fontScale = 1.0f,
        fxMarkupPercent = 1.5,
        monthlyBudgetCapCny = 300.0,
        customRates = mapOf("USD" to 7.25)
    )
    val state = base.copy(settings = settings, rates = settings.toCurrencyRates())
    PreviewTabFrame(state, activeTab = 4) {
        SettingsScreen(
            uiState = state,
            onOpenSubRoute = {},
            onChangeThemeMode = {},
            onChangeFontScale = {},
            onToggleNotifications = {},
            onTestNotification = {},
            onOpenSystemNotificationSettings = {},
            onToggleNotifyDeficit = {},
            onToggleNotifyTrialAndGuard = {},
            onToggleNotifyRegularDue = {},
            onChangeDefaultRemindDays = {},
            onChangeLookaheadDays = {},
            onChangeFxMarkupPercent = {},
            onChangeBudgetCap = {},
            onTogglePrivacyMask = {},
            onToggleDefaultAutoDeduct = {},
            onRunImmediateAutoDeductions = {},
            onExportJson = {},
            onExportCsv = {},
            onImportJsonReplace = {},
            onImportJsonMerge = {},
            onReloadDemoData = {},
            onClearAllData = {}
        )
    }
}

@Preview(name = "Tab0_Dashboard_Night_LargeFont", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun Tab0DashboardNightLargeFontScreenshot() {
    val base = buildRichShowcaseUiState()
    val settings = base.settings.copy(
        themeMode = AppThemeMode.DARK,
        fontScale = 1.10f
    )
    val state = base.copy(settings = settings, rates = settings.toCurrencyRates())
    PreviewTabFrame(state, activeTab = 0) {
        DashboardScreen(
            uiState = state,
            onAddWithTemplate = {},
            onEditSubscription = {},
            onSettleSubscription = {},
            onTopUpAccount = { _, _ -> },
            onNavigateToAccounts = {},
            onNavigateToForecast = {}
        )
    }
}

@Preview(name = "Standalone_CurrencyConverter", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun StandaloneCurrencyConverterScreenshot() {
    val base = buildRichShowcaseUiState()
    val settings = base.settings.copy(
        fxMarkupPercent = 1.5,
        customRates = mapOf("USD" to 7.25)
    )
    val state = base.copy(settings = settings, rates = settings.toCurrencyRates())
    PreviewTabFrame(state, activeTab = 4) {
        CurrencyConverterScreen(
            rates = state.rates,
            hasCustomRates = true,
            onBack = {},
            onUpdateRate = { _, _ -> },
            onResetRates = {},
            onCreateSubscriptionFromConverted = {}
        )
    }
}

@Preview(name = "Sub_HelpGuide", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun SubHelpGuideScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 4) {
        HelpGuideScreen(onBack = {}, onGoReportIssue = {})
    }
}

@Preview(name = "Sub_ReportIssue", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun SubReportIssueScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 4) {
        ReportIssueScreen(uiState = state, onBack = {}, onEmitMessage = {})
    }
}

@Preview(name = "Sub_Changelog", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun SubChangelogScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 4) {
        ChangelogScreen(onBack = {})
    }
}

@Preview(name = "Sub_AboutApp", widthDp = 393, heightDp = 852, showBackground = true, locale = "zh-rCN")
@Composable
fun SubAboutAppScreenshot() {
    val state = buildRichShowcaseUiState()
    PreviewTabFrame(state, activeTab = 4) {
        AboutAppScreen(onBack = {}, onOpenChangelog = {}, onOpenReportIssue = {})
    }
}
