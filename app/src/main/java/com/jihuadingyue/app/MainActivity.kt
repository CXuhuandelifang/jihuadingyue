package com.jihuadingyue.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.notification.NotificationHelper
import com.jihuadingyue.app.notification.SubscriptionCheckWorker
import com.jihuadingyue.app.ui.MainViewModel
import com.jihuadingyue.app.ui.components.AccountEditorDialog
import com.jihuadingyue.app.ui.components.PresetSubscriptionTemplate
import com.jihuadingyue.app.ui.components.SubscriptionEditorDialog
import com.jihuadingyue.app.ui.components.TopUpAccountDialog
import com.jihuadingyue.app.ui.screens.AboutAppScreen
import com.jihuadingyue.app.ui.screens.AccountsAndMoreScreen
import com.jihuadingyue.app.ui.screens.ChangelogScreen
import com.jihuadingyue.app.ui.screens.CurrencyConverterScreen
import com.jihuadingyue.app.ui.screens.DashboardScreen
import com.jihuadingyue.app.ui.screens.ForecastScreen
import com.jihuadingyue.app.ui.screens.HelpGuideScreen
import com.jihuadingyue.app.ui.screens.ReportIssueScreen
import com.jihuadingyue.app.ui.screens.SettingsScreen
import com.jihuadingyue.app.ui.screens.SettingsSubRoute
import com.jihuadingyue.app.ui.screens.SubscriptionsScreen
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.JiHuaDingYueTheme
import com.jihuadingyue.app.ui.theme.LocalIsDarkTheme
import com.jihuadingyue.app.ui.theme.StageHairline
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StageNavBarBg
import com.jihuadingyue.app.ui.theme.StageNavIndicator
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        if (BuildConfig.DEBUG) (application as JiHuaApp).lastForegroundAt = System.currentTimeMillis()
        // 返回前台时补查，交由同一个 Worker 协调提醒和自动入账。
        SubscriptionCheckWorker.triggerImmediateInspection(this, forceManual = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as JiHuaApp
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app))
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            JiHuaDingYueTheme(
                themeMode = uiState.settings.themeMode,
                fontScaleMultiplier = uiState.settings.fontScale
            ) {
                val isDark = LocalIsDarkTheme.current
                SideEffect {
                    if (isDark) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            ),
                            navigationBarStyle = SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        )
                    }
                }
                JiHuaMainApp(vm)
            }
        }
    }
}

@Composable
fun JiHuaMainApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    var accountsSubTab by rememberSaveable { mutableIntStateOf(0) }
    var settingsSubRouteName by rememberSaveable { mutableStateOf(SettingsSubRoute.NONE.name) }
    val activeSubRoute = runCatching { SettingsSubRoute.valueOf(settingsSubRouteName) }
        .getOrDefault(SettingsSubRoute.NONE)

    // 订阅新建/编辑状态
    var showSubscriptionDialog by remember { mutableStateOf(false) }
    var editingSubscription by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var activePresetTemplate by remember { mutableStateOf<PresetSubscriptionTemplate?>(null) }

    // 账户新建/编辑/充值状态
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<PaymentAccountEntity?>(null) }
    var topUpTarget by remember { mutableStateOf<Pair<PaymentAccountEntity, Double>?>(null) }

    // 备份导入模式标记
    var importReplaceMode by remember { mutableStateOf(true) }

    BackHandler(enabled = activeSubRoute != SettingsSubRoute.NONE) {
        settingsSubRouteName = SettingsSubRoute.NONE.name
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var testingNotification by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            SubscriptionCheckWorker.triggerImmediateInspection(context, forceManual = testingNotification)
        } else {
            viewModel.emitMessage("未授予系统通知权限，你仍可在应用首页查看所有到期与余额告警")
        }
        testingNotification = false
    }

    var askedPermissionOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading && !askedPermissionOnce) {
            askedPermissionOnce = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportCsvToUri(context, uri)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri, replaceExisting = importReplaceMode)
        }
    }

    val runNotificationTestAction = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            testingNotification = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.triggerManualCheck(context)
        }
    }

    if (showSubscriptionDialog) {
        SubscriptionEditorDialog(
            initial = editingSubscription,
            initialTemplate = activePresetTemplate,
            accounts = uiState.accounts,
            defaultRemindDays = uiState.settings.defaultRemindDays,
            defaultAutoDeduct = uiState.settings.defaultAutoDeduct,
            onDismiss = {
                showSubscriptionDialog = false
                editingSubscription = null
                activePresetTemplate = null
            },
            onSave = { entity ->
                viewModel.saveSubscription(entity)
                showSubscriptionDialog = false
                editingSubscription = null
                activePresetTemplate = null
            },
            onDelete = { entity ->
                viewModel.deleteSubscription(entity)
                showSubscriptionDialog = false
                editingSubscription = null
                activePresetTemplate = null
            }
        )
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            initial = editingAccount,
            onDismiss = {
                showAccountDialog = false
                editingAccount = null
            },
            onSave = { entity ->
                viewModel.saveAccount(entity)
                showAccountDialog = false
                editingAccount = null
            },
            onDelete = { entity ->
                viewModel.deleteAccount(entity)
                showAccountDialog = false
                editingAccount = null
            }
        )
    }

    topUpTarget?.let { (account, shortfall) ->
        val freshAccount = uiState.accounts.firstOrNull { it.id == account.id } ?: account
        TopUpAccountDialog(
            account = freshAccount,
            recommendedShortfall = shortfall,
            onDismiss = { topUpTarget = null },
            onRechargeDelta = { delta ->
                viewModel.adjustAccountBalance(freshAccount, delta)
                topUpTarget = null
            },
            onCalibrateExact = { exact ->
                viewModel.setExactAccountBalance(freshAccount, exact)
                topUpTarget = null
            }
        )
    }

    Scaffold(
        containerColor = StageMistCanvas,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.dp, color = StageHairline)
                NavigationBar(
                    containerColor = StageNavBarBg,
                    tonalElevation = 0.dp
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = StageInkPrimary,
                        selectedTextColor = StageInkPrimary,
                        indicatorColor = StageNavIndicator,
                        unselectedIconColor = StageInkMuted,
                        unselectedTextColor = StageInkMuted
                    )

                    val inSubRoute = activeSubRoute != SettingsSubRoute.NONE

                    NavigationBarItem(
                        selected = !inSubRoute && currentTab == 0,
                        onClick = {
                            settingsSubRouteName = SettingsSubRoute.NONE.name
                            currentTab = 0
                        },
                        colors = navColors,
                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "总览") },
                        label = { Text("总览") }
                    )

                    NavigationBarItem(
                        selected = !inSubRoute && currentTab == 1,
                        onClick = {
                            settingsSubRouteName = SettingsSubRoute.NONE.name
                            currentTab = 1
                        },
                        colors = navColors,
                        icon = {
                            BadgedBox(
                                badge = {
                                    if ((inSubRoute || currentTab != 1) && uiState.deficitAccountCount > 0) {
                                        Badge(containerColor = CoralAccent)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = "卡包")
                            }
                        },
                        label = { Text("卡包") }
                    )

                    NavigationBarItem(
                        selected = !inSubRoute && currentTab == 2,
                        onClick = {
                            settingsSubRouteName = SettingsSubRoute.NONE.name
                            currentTab = 2
                        },
                        colors = navColors,
                        icon = { Icon(Icons.Default.Autorenew, contentDescription = "订阅") },
                        label = { Text("订阅") }
                    )

                    NavigationBarItem(
                        selected = !inSubRoute && currentTab == 3,
                        onClick = {
                            settingsSubRouteName = SettingsSubRoute.NONE.name
                            currentTab = 3
                        },
                        colors = navColors,
                        icon = { Icon(Icons.Default.Insights, contentDescription = "预测") },
                        label = { Text("预测") }
                    )

                    NavigationBarItem(
                        selected = inSubRoute || currentTab == 4,
                        onClick = {
                            settingsSubRouteName = SettingsSubRoute.NONE.name
                            currentTab = 4
                        },
                        colors = navColors,
                        icon = { Icon(Icons.Default.Tune, contentDescription = "设置") },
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
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else when (activeSubRoute) {
                SettingsSubRoute.CURRENCY_CONVERTER -> CurrencyConverterScreen(
                    rates = uiState.rates,
                    hasCustomRates = uiState.settings.customRates.isNotEmpty(),
                    onBack = { settingsSubRouteName = SettingsSubRoute.NONE.name },
                    onUpdateRate = { code, rate ->
                        viewModel.updateExchangeRate(code, rate)
                    },
                    onResetRates = {
                        viewModel.resetExchangeRates()
                    },
                    onCreateSubscriptionFromConverted = { tpl ->
                        editingSubscription = null
                        activePresetTemplate = tpl
                        showSubscriptionDialog = true
                    }
                )

                SettingsSubRoute.HELP_GUIDE -> HelpGuideScreen(
                    onBack = { settingsSubRouteName = SettingsSubRoute.NONE.name },
                    onGoReportIssue = { settingsSubRouteName = SettingsSubRoute.REPORT_ISSUE.name }
                )

                SettingsSubRoute.REPORT_ISSUE -> ReportIssueScreen(
                    uiState = uiState,
                    onBack = { settingsSubRouteName = SettingsSubRoute.NONE.name },
                    onEmitMessage = { msg -> viewModel.emitMessage(msg) }
                )

                SettingsSubRoute.CHANGELOG -> ChangelogScreen(
                    onBack = { settingsSubRouteName = SettingsSubRoute.NONE.name }
                )

                SettingsSubRoute.ABOUT -> AboutAppScreen(
                    onBack = { settingsSubRouteName = SettingsSubRoute.NONE.name },
                    onOpenChangelog = { settingsSubRouteName = SettingsSubRoute.CHANGELOG.name },
                    onOpenReportIssue = { settingsSubRouteName = SettingsSubRoute.REPORT_ISSUE.name }
                )

                SettingsSubRoute.NONE -> {
                when (currentTab) {
                    0 -> DashboardScreen(
                        uiState = uiState,
                        onAddWithTemplate = { tpl ->
                            editingSubscription = null
                            activePresetTemplate = tpl
                            showSubscriptionDialog = true
                        },
                        onEditSubscription = { sub ->
                            editingSubscription = sub
                            activePresetTemplate = null
                            showSubscriptionDialog = true
                        },
                        onSettleSubscription = { sub ->
                            viewModel.settleSubscriptionCharge(sub)
                        },
                        onCancelSubscription = { sub ->
                            viewModel.cancelSubscription(sub)
                        },
                        onTopUpAccount = { acc, shortfall ->
                            topUpTarget = acc to shortfall
                        },
                        onNavigateToAccounts = {
                            accountsSubTab = 0
                            currentTab = 1
                        },
                        onNavigateToForecast = {
                            currentTab = 3
                        },
                        onLoadDemoData = {
                            viewModel.resetToDemoData()
                        },
                        onTriggerNotificationTest = runNotificationTestAction
                    )

                    1 -> AccountsAndMoreScreen(
                        uiState = uiState,
                        selectedSubTab = accountsSubTab.coerceIn(0, 1),
                        onSelectSubTab = { accountsSubTab = it },
                        onAddAccount = {
                            editingAccount = null
                            showAccountDialog = true
                        },
                        onEditAccount = { acc ->
                            editingAccount = acc
                            showAccountDialog = true
                        },
                        onTopUpAccount = { acc, shortfall ->
                            topUpTarget = acc to shortfall
                        },
                        onDeleteBillingRecord = { rec ->
                            viewModel.deleteBillingRecord(rec)
                        },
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

                    2 -> SubscriptionsScreen(
                        uiState = uiState,
                        onAddSubscription = {
                            editingSubscription = null
                            activePresetTemplate = null
                            showSubscriptionDialog = true
                        },
                        onEditSubscription = { sub ->
                            editingSubscription = sub
                            activePresetTemplate = null
                            showSubscriptionDialog = true
                        },
                        onTogglePause = { sub ->
                            viewModel.toggleSubscriptionPause(sub)
                        },
                        onSettleCharge = { sub ->
                            viewModel.settleSubscriptionCharge(sub)
                        },
                        onTopUpAccount = { acc, shortfall ->
                            topUpTarget = acc to shortfall
                        }
                    )

                    3 -> ForecastScreen(
                        uiState = uiState,
                        onOpenCurrencyConverter = {
                            settingsSubRouteName = SettingsSubRoute.CURRENCY_CONVERTER.name
                        }
                    )

                    4 -> SettingsScreen(
                        uiState = uiState,
                        onOpenSubRoute = { route ->
                            settingsSubRouteName = route.name
                        },
                        onChangeThemeMode = { mode ->
                            viewModel.setThemeMode(mode)
                        },
                        onChangeFontScale = { scale ->
                            viewModel.setFontScale(scale)
                        },
                        onToggleNotifications = { enabled ->
                            viewModel.setNotificationsEnabled(enabled)
                        },
                        onTestNotification = runNotificationTestAction,
                        onOpenSystemNotificationSettings = {
                            NotificationHelper.openSystemNotificationSettings(context)
                        },
                        onToggleNotifyDeficit = { enabled ->
                            viewModel.setNotifyDeficitAlert(enabled)
                        },
                        onToggleNotifyTrialAndGuard = { enabled ->
                            viewModel.setNotifyTrialAlert(enabled)
                            viewModel.setTrialExtraGuard(enabled)
                        },
                        onToggleNotifyRegularDue = { enabled ->
                            viewModel.setNotifyRegularDue(enabled)
                        },
                        onChangeDefaultRemindDays = { days ->
                            viewModel.setDefaultRemindDays(days)
                        },
                        onChangeLookaheadDays = { days ->
                            viewModel.setBalanceLookaheadDays(days)
                        },
                        onChangeFxMarkupPercent = { pct ->
                            viewModel.setFxMarkupPercent(pct)
                        },
                        onChangeBudgetCap = { cap ->
                            viewModel.setMonthlyBudgetCap(cap)
                        },
                        onTogglePrivacyMask = { masked ->
                            viewModel.setPrivacyMaskAmounts(masked)
                        },
                        onToggleDefaultAutoDeduct = { enabled ->
                            viewModel.setDefaultAutoDeduct(enabled)
                        },
                        onRunImmediateAutoDeductions = {
                            viewModel.runImmediateAutoDeductions()
                        },
                        onExportJson = {
                            val fileName = "计划订阅备份_${LocalDate.now()}.json"
                            exportJsonLauncher.launch(fileName)
                        },
                        onExportCsv = {
                            val fileName = "计划订阅对账单_${LocalDate.now()}.csv"
                            exportCsvLauncher.launch(fileName)
                        },
                        onImportJsonReplace = {
                            importReplaceMode = true
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onImportJsonMerge = {
                            importReplaceMode = false
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onReloadDemoData = {
                            viewModel.resetToDemoData()
                        },
                        onClearAllData = {
                            viewModel.clearAllData()
                        }
                    )
                }
                }
            }
        }
    }
}
