package com.jihuadingyue.app.ui.screens

import android.app.ActivityManager
import android.app.NotificationManager
import android.os.Build

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jihuadingyue.app.JiHuaApp
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.preferences.AppThemeMode
import com.jihuadingyue.app.BuildConfig
import com.jihuadingyue.app.notification.NotificationHelper
import com.jihuadingyue.app.notification.SubscriptionCheckWorker
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.HealthyGreen
import com.jihuadingyue.app.ui.theme.LocalIsDarkTheme
import com.jihuadingyue.app.ui.theme.PocketLayeredBg
import com.jihuadingyue.app.ui.theme.PocketNavyDeep
import com.jihuadingyue.app.ui.theme.StageAccentBg
import com.jihuadingyue.app.ui.theme.StageAccentFg
import com.jihuadingyue.app.ui.theme.StageDividerSoft
import com.jihuadingyue.app.ui.theme.StageHairline
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary
import com.jihuadingyue.app.ui.theme.StageInputWell
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StagePureWhite
import com.jihuadingyue.app.ui.theme.StageSubtleFill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun SettingsScreen(
    uiState: AppUiState,
    onOpenSubRoute: (SettingsSubRoute) -> Unit,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onOpenSystemNotificationSettings: () -> Unit,
    onToggleNotifyDeficit: (Boolean) -> Unit,
    onToggleNotifyTrialAndGuard: (Boolean) -> Unit,
    onToggleNotifyRegularDue: (Boolean) -> Unit,
    onChangeDefaultRemindDays: (Int) -> Unit,
    onChangeLookaheadDays: (Int) -> Unit,
    onChangeFxMarkupPercent: (Double) -> Unit,
    onChangeBudgetCap: (Double) -> Unit,
    onTogglePrivacyMask: (Boolean) -> Unit,
    onToggleDefaultAutoDeduct: (Boolean) -> Unit,
    onRunImmediateAutoDeductions: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJsonReplace: () -> Unit,
    onImportJsonMerge: () -> Unit,
    onReloadDemoData: () -> Unit,
    onClearAllData: () -> Unit
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val rates = uiState.rates
    val app = context.applicationContext as? JiHuaApp
    var foregroundAt by remember { mutableStateOf(0L) }
    var hasSystemNotifPerm by remember { mutableStateOf(false) }
    var dueImportance by remember { mutableStateOf(NotificationManager.IMPORTANCE_NONE) }
    var alertImportance by remember { mutableStateOf(NotificationManager.IMPORTANCE_NONE) }
    LifecycleResumeEffect(context) {
        foregroundAt = app?.lastForegroundAt ?: 0L
        hasSystemNotifPerm = NotificationHelper.hasNotificationPermission(context)
        dueImportance = NotificationHelper.channelImportance(context, NotificationHelper.CHANNEL_DUE_REMINDER)
        alertImportance = NotificationHelper.channelImportance(context, NotificationHelper.CHANNEL_HIGH_ALERT)
        onPauseOrDispose { }
    }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var budgetInputText by remember { mutableStateOf(settings.monthlyBudgetCapCny.toInt().toString()) }
    var confirmClearAll by remember { mutableStateOf(false) }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("月度订阅预算参考线") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("当本月预计支出超出该金额时将在首页胶囊与预测页标示提醒（输入 0 关闭）：")
                    OutlinedTextField(
                        value = budgetInputText,
                        onValueChange = { budgetInputText = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        label = { Text("月度预算上限 (¥ CNY)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StageAccentBg,
                        contentColor = StageAccentFg
                    ),
                    onClick = {
                        val v = budgetInputText.trim().toDoubleOrNull() ?: 0.0
                        onChangeBudgetCap(v.coerceAtLeast(0.0))
                        showBudgetDialog = false
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text("取消") }
            }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("清空全部本地数据") },
            text = { Text("确定要删除所有订阅、自定义扣款账户与历史流水吗？此操作不可撤销，建议先导出备份。") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearAll = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("确认清空") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("取消") }
            }
        )
    }

    val usdRate = rates.rateToCny(CurrencyCode.USD)
    val hkdRate = rates.rateToCny(CurrencyCode.HKD)
    val jpy100Rate = String.format(Locale.US, "%.2f", rates.rateToCny(CurrencyCode.JPY) * 100.0)
    val sampleCny = String.format(Locale.US, "%.0f", 20.0 * usdRate)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 42.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 页眉
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "应用设置",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = StageInkPrimary,
                    letterSpacing = (-0.4).sp
                )
                Surface(
                    onClick = { onOpenSubRoute(SettingsSubRoute.ABOUT) },
                    shape = CircleShape,
                    color = StagePureWhite,
                    shadowElevation = 0.dp
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} · 离线版",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HealthyGreen,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 0. 顶部清爽一体式「汇率换算」入口卡（无重叠尖角）
        item {
            val openConverter = { onOpenSubRoute(SettingsSubRoute.CURRENCY_CONVERTER) }
            Surface(
                onClick = openConverter,
                shape = RoundedCornerShape(24.dp),
                color = StagePureWhite,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StageSubtleFill
                        ) {
                            Text(
                                text = "独立多币种工具",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StageInkSecondary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        if (settings.customRates.isNotEmpty()) {
                            Text(
                                text = "已自定义 ${settings.customRates.size} 项牌价",
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = StageInkMuted
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "汇率换算与离线牌价",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Black,
                            color = StageInkPrimary,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "1 USD = ¥$usdRate  ·  1 HKD = ¥$hkdRate  ·  100 JPY = ¥$jpy100Rate",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            color = StageInkMuted,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    GroupDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "双向试算 · 折算月均 · 直建订阅",
                            fontSize = 12.sp,
                            color = StageInkSecondary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            onClick = openConverter,
                            shape = CircleShape,
                            color = StageAccentBg
                        ) {
                            Text(
                                text = "打开换算器 →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = StageAccentFg,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1. 分组一：显示外观与字号（白天/夜间模式 + 四档字体字号 + 隐私遮罩）
        item {
            SettingsCardGroup(title = "显示外观与字号") {
                SettingsChoiceRow(
                    title = "界面主题模式",
                    subtitle = "切换日间雾白舞台、夜间深邃舞台或跟随系统",
                    options = listOf(
                        AppThemeMode.LIGHT to "白天模式",
                        AppThemeMode.DARK to "夜间模式",
                        AppThemeMode.SYSTEM to "跟随系统"
                    ),
                    selectedCheck = { it == settings.themeMode },
                    onSelect = onChangeThemeMode
                )

                GroupDivider()

                SettingsChoiceRow(
                    title = "字体大小与字号",
                    subtitle = "实时调整全应用正文、标签与等宽金额显示比例",
                    options = listOf(
                        0.90f to "小号",
                        1.00f to "标准",
                        1.10f to "大号",
                        1.20f to "特大"
                    ),
                    selectedCheck = { abs(it - settings.fontScale) < 0.03f },
                    onSelect = onChangeFontScale
                )

                // 实时字号效果预览槽
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StageInputWell,
                    border = BorderStroke(1.dp, StageHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "字号实时预览 · ChatGPT Plus",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StageInkPrimary
                            )
                            Text(
                                text = "当前比例 ${(settings.fontScale * 100).toInt()}% · 等宽数字对齐",
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                color = StageInkMuted
                            )
                        }
                        Text(
                            text = if (settings.privacyMaskAmounts) "¥ ••••" else "$20 ≈ ¥$sampleCny",
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary
                        )
                    }
                }

                GroupDivider()

                SettingsSwitchRow(
                    title = "敏感账户余额隐私遮罩",
                    subtitle = "将首页与卡包可用余额隐藏为 ••••，方便截屏分享",
                    checked = settings.privacyMaskAmounts,
                    onCheckedChange = onTogglePrivacyMask
                )
            }
        }

        // 2. 分组二：通知与到期提醒（总开关 + 系统渠道跳转 + 三类提醒独立开关 + 默认提前量）
        item {
            SettingsCardGroup(title = "通知与到期提醒") {
                SettingsSwitchRow(
                    title = "后台自动巡检",
                    subtitle = if (hasSystemNotifPerm) {
                        "系统通知已授权 · 约每 3 小时检查一次，省电策略可能延迟执行"
                    } else {
                        "系统通知未授权 · 点「测试推送」可申请开启"
                    },
                    checked = settings.notificationsEnabled,
                    onCheckedChange = onToggleNotifications
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onTestNotification, modifier = Modifier.weight(1f)) {
                        Text("测试推送")
                    }
                    OutlinedButton(onClick = onOpenSystemNotificationSettings, modifier = Modifier.weight(1f)) {
                        Text("通知渠道")
                    }
                }
                TextButton(
                    enabled = hasSystemNotifPerm && dueImportance != NotificationManager.IMPORTANCE_NONE,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { SubscriptionCheckWorker.scheduleBackgroundTest(context) }
                ) { Text("1 分钟后测试后台通知") }
                if (app != null) {
                    val test by remember(app) { SubscriptionCheckWorker.backgroundTestStatus(app) }
                        .collectAsStateWithLifecycle(initialValue = null)
                    val due = test?.dueAt
                    var startNote by remember(foregroundAt, due) { mutableStateOf("") }
                    LaunchedEffect(foregroundAt, due) {
                        if (due != null && foregroundAt >= due && Build.VERSION.SDK_INT >= 35) {
                            val stopped = withContext(Dispatchers.IO) {
                                runCatching {
                                    app.getSystemService(ActivityManager::class.java)
                                        .getHistoricalProcessStartReasons(1).firstOrNull()?.wasForceStopped()
                                }.getOrNull()
                            }
                            startNote = when (stopped) {
                                true -> "\n系统记录：最近一次启动前应用处于强行停止状态"
                                false -> "\n最近一次启动记录未标记强行停止"
                                null -> "\n未获取到系统启动记录"
                            }
                        }
                    }
                    Text(
                        text = test?.let { it.describe(foregroundAt) + startNote }
                            ?: "点上方按钮，看到「已排队」后返回桌面。系统省电时可能延迟。",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = StageInkPrimary
                    )
                    if (Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
                        Build.BRAND.equals("Redmi", ignoreCase = true)
                    ) {
                        Text(
                            text = "一键清理后收不到？请为「${context.getString(com.jihuadingyue.app.R.string.app_name)}」单独开启自启动，并在手机管家的加速设置中锁定后台应用。",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = StageInkSecondary
                        )
                    }
                }
                val lastCheck = if (settings.lastPeriodicCheckMillis == 0L) "暂无记录" else {
                    Instant.ofEpochMilli(settings.lastPeriodicCheckMillis).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
                }
                Text(
                    text = buildString {
                        append("上次周期巡检：$lastCheck")
                        if (hasSystemNotifPerm) {
                            if (dueImportance == NotificationManager.IMPORTANCE_NONE) {
                                append("\n续费通知渠道已关闭，请在「通知渠道」中开启")
                            } else if (dueImportance < NotificationManager.IMPORTANCE_HIGH) {
                                append("\n续费提醒可能只在通知栏显示。需要横幅时，请在「通知渠道」中开启悬浮通知")
                            }
                            if (alertImportance == NotificationManager.IMPORTANCE_NONE) {
                                append("\n余额与试用告警渠道已关闭，请在「通知渠道」中开启")
                            }
                        }
                    },
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = StageInkSecondary
                )

                GroupDivider()

                SettingsSwitchRow(
                    title = "储值卡差额与低水位告警",
                    subtitle = "当预付卡余额不足支付近期账单或跌破安全线时高优提醒",
                    checked = settings.notifyDeficitAlert,
                    onCheckedChange = onToggleNotifyDeficit
                )

                GroupDivider()

                SettingsSwitchRow(
                    title = "免费试用转正保底强提醒",
                    subtitle = "免费试用强制至少提前 3 天置顶进入首页舞台并推送预警",
                    checked = settings.notifyTrialAlert && settings.trialExtraGuard,
                    onCheckedChange = onToggleNotifyTrialAndGuard
                )

                GroupDivider()

                SettingsSwitchRow(
                    title = "常规订阅续费到期通知",
                    subtitle = "按各订阅设定的提前天数发送常规扣款提醒",
                    checked = settings.notifyRegularDue,
                    onCheckedChange = onToggleNotifyRegularDue
                )

                GroupDivider()

                SettingsChoiceRow(
                    title = "新建订阅默认提醒提前量",
                    options = listOf(0 to "当天", 1 to "1天", 3 to "3天", 5 to "5天", 7 to "7天"),
                    selectedCheck = { it == settings.defaultRemindDays },
                    onSelect = onChangeDefaultRemindDays
                )
            }
        }

        // 3. 分组三：计费模拟与预算规则
        item {
            SettingsCardGroup(title = "计费模拟与预算规则") {
                SettingsChoiceRow(
                    title = "全局默认卡余额预警窗口",
                    subtitle = "未单独设窗口的账户自动采用此预测天数",
                    options = listOf(7 to "7天", 14 to "14天", 30 to "30天", 60 to "60天"),
                    selectedCheck = { it == settings.balanceLookaheadDays },
                    onSelect = onChangeLookaheadDays
                )

                GroupDivider()

                SettingsChoiceRow(
                    title = "外币刷卡手续费 / 货转损耗模拟",
                    subtitle = "折算外币与算卡差额时计入刷卡损耗，防擦边拒付",
                    options = listOf(0.0 to "0% 免损", 1.0 to "+1%", 1.5 to "+1.5%", 2.5 to "+2.5%"),
                    selectedCheck = { abs(it - settings.fxMarkupPercent) < 0.01 },
                    onSelect = onChangeFxMarkupPercent
                )

                GroupDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "月度订阅预算参考线",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = StageInkPrimary
                        )
                        Text(
                            text = if (settings.monthlyBudgetCapCny > 0) {
                                "当前上限 ¥${settings.monthlyBudgetCapCny.toInt()} / 月"
                            } else {
                                "未启用上限提醒"
                            },
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            color = StageInkMuted
                        )
                    }
                    Surface(
                        onClick = {
                            budgetInputText = settings.monthlyBudgetCapCny.toInt().toString()
                            showBudgetDialog = true
                        },
                        shape = CircleShape,
                        color = StageSubtleFill
                    ) {
                        Text(
                            text = "设定预算",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                GroupDivider()

                SettingsSwitchRow(
                    title = "默认到期自动入账",
                    subtitle = "新建订阅默认开启到期自动扣减储值卡余额并记流水",
                    checked = settings.defaultAutoDeduct,
                    onCheckedChange = onToggleDefaultAutoDeduct,
                    trailingActionLabel = "扫描入账",
                    onTrailingAction = onRunImmediateAutoDeductions
                )
            }
        }

        // 4. 分组四：本地数据金库与导出
        item {
            SettingsCardGroup(title = "本地数据金库与导出") {
                Text(
                    text = "支持导出全量无损 JSON 备份（含自定义卡色与规则），或导出可直接用 Excel / WPS 打开的 CSV 订阅折算报表。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = StageInkMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportJson,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StageAccentBg,
                            contentColor = StageAccentFg
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("导出 JSON 备份", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onExportCsv,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StageSubtleFill,
                            contentColor = StageInkPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("导出 CSV 报表", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onImportJsonReplace,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StageHairline),
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("覆盖恢复 JSON", fontSize = 12.sp, color = StageInkSecondary)
                    }
                    OutlinedButton(
                        onClick = onImportJsonMerge,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StageHairline),
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("合并导入 JSON", fontSize = 12.sp, color = StageInkSecondary)
                    }
                }

                GroupDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "恢复演示样例数据",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = StageInkSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onReloadDemoData() }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    )

                    Text(
                        text = "清空全部本地数据",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CoralAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { confirmClearAll = true }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    )
                }
            }
        }

        // 5. 分组五：帮助、反馈与关于（标准完整二级服务区）
        item {
            SettingsCardGroup(title = "帮助、反馈与关于") {
                SettingsNavRow(
                    title = "使用帮助与常见问题",
                    subtitle = "海外虚拟卡防拒付、信用卡代扣与换机迁移指南",
                    trailingBadge = "6 篇指南",
                    onClick = { onOpenSubRoute(SettingsSubRoute.HELP_GUIDE) }
                )

                GroupDivider()

                SettingsNavRow(
                    title = "报告问题与功能建议",
                    subtitle = "一键生成零敏感信息环境诊断快照，支持复制与邮件分享",
                    trailingBadge = "脱敏诊断",
                    onClick = { onOpenSubRoute(SettingsSubRoute.REPORT_ISSUE) }
                )

                GroupDivider()

                SettingsNavRow(
                    title = "更新记录",
                    subtitle = "查看 v1.0.0 至 v${BuildConfig.VERSION_NAME} 各版本演进日志",
                    trailingBadge = "v${BuildConfig.VERSION_NAME}",
                    onClick = { onOpenSubRoute(SettingsSubRoute.CHANGELOG) }
                )

                GroupDivider()

                SettingsNavRow(
                    title = "关于计划订阅",
                    subtitle = "离线隐私承诺、零联网权限审计与技术架构说明",
                    trailingBadge = "离线纯净",
                    onClick = { onOpenSubRoute(SettingsSubRoute.ABOUT) }
                )
            }
        }

        // 底部离线隐私铭牌
        item {
            Text(
                text = "计划订阅 v${BuildConfig.VERSION_NAME} · 未声明 INTERNET 联网权限 · 数据仅存于本机",
                fontSize = 11.sp,
                color = StageInkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingsCardGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = StagePureWhite,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = StageInkPrimary
            )
            content()
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    trailingBadge: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = StageInkPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = StageInkMuted
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = StageSubtleFill
            ) {
                Text(
                    text = trailingBadge,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StageInkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = StageInkMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    trailingActionLabel: String? = null,
    onTrailingAction: (() -> Unit)? = null
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = StageInkPrimary
                )
                if (trailingActionLabel != null && onTrailingAction != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StageSubtleFill)
                            .clickable(onClick = onTrailingAction)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = trailingActionLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = StageInkMuted
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (isDark) Color(0xFF0F172A) else Color.White,
                checkedTrackColor = StageAccentBg,
                checkedBorderColor = StageAccentBg,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (isDark) Color(0xFF28374E) else Color(0xFFDCE4EE),
                uncheckedBorderColor = if (isDark) Color(0xFF3A4E6C) else Color(0xFFC5D1DF)
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> SettingsChoiceRow(
    title: String,
    subtitle: String? = null,
    options: List<Pair<T, String>>,
    selectedCheck: (T) -> Boolean,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = StageInkPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = StageInkMuted
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            options.forEach { (value, label) ->
                val active = selectedCheck(value)
                Surface(
                    onClick = { onSelect(value) },
                    shape = CircleShape,
                    color = if (active) StageAccentBg else StageSubtleFill
                ) {
                    Text(
                        text = label,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) StageAccentFg else StageInkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
