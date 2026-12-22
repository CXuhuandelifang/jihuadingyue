package com.jihuadingyue.app.ui.components

import android.view.WindowManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.AccountType
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionCategory
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.domain.formatCleanMoney
import com.jihuadingyue.app.domain.formatMoney
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.LocalIsDarkTheme
import com.jihuadingyue.app.ui.theme.StageAccentBg
import com.jihuadingyue.app.ui.theme.StageAccentFg
import com.jihuadingyue.app.ui.theme.StageDividerSoft
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary
import com.jihuadingyue.app.ui.theme.StagePureWhite
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class PresetSubscriptionTemplate(
    val name: String,
    val emoji: String,
    val category: SubscriptionCategory,
    val amount: Double,
    val currency: CurrencyCode,
    val cycle: BillingCycle
)

val PopularTemplates = listOf(
    PresetSubscriptionTemplate("ChatGPT Plus", "🤖", SubscriptionCategory.AI_SAAS, 20.0, CurrencyCode.USD, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("Claude Pro", "🧠", SubscriptionCategory.AI_SAAS, 20.0, CurrencyCode.USD, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("Cursor Pro", "💻", SubscriptionCategory.AI_SAAS, 20.0, CurrencyCode.USD, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("iCloud+ 200GB", "☁️", SubscriptionCategory.CLOUD_SERVER, 21.0, CurrencyCode.CNY, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("Bilibili 大会员", "📺", SubscriptionCategory.ENTERTAINMENT, 25.0, CurrencyCode.CNY, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("Apple Music", "🎵", SubscriptionCategory.ENTERTAINMENT, 11.0, CurrencyCode.CNY, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("YouTube Premium", "▶️", SubscriptionCategory.ENTERTAINMENT, 78.0, CurrencyCode.HKD, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("Netflix 高级版", "🎬", SubscriptionCategory.ENTERTAINMENT, 93.0, CurrencyCode.HKD, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("Spotify Premium", "🎧", SubscriptionCategory.ENTERTAINMENT, 68.0, CurrencyCode.HKD, BillingCycle.MONTHLY),
    PresetSubscriptionTemplate("淘宝 88VIP", "👑", SubscriptionCategory.LIFE_SHOPPING, 88.0, CurrencyCode.CNY, BillingCycle.YEARLY),
    PresetSubscriptionTemplate("京东 PLUS 年卡", "🛍️", SubscriptionCategory.LIFE_SHOPPING, 99.0, CurrencyCode.CNY, BillingCycle.YEARLY)
)

private data class AccountQuickPreset(
    val label: String,
    val name: String,
    val type: AccountType,
    val customTypeLabel: String,
    val identifier: String,
    val badge: String,
    val mode: AccountBalanceMode,
    val currency: CurrencyCode,
    val colorHex: Long
)

private val AccountPresets = listOf(
    AccountQuickPreset("美区虚拟卡", "美区虚拟卡", AccountType.VIRTUAL_CARD, "海外虚拟卡", "4092", "VISA", AccountBalanceMode.PREPAID, CurrencyCode.USD, 0xFF0F2342L),
    AccountQuickPreset("支付宝小荷包", "订阅小荷包", AccountType.DIGITAL_WALLET, "支付宝专户", "专享", "ALIPAY", AccountBalanceMode.PREPAID, CurrencyCode.CNY, 0xFF133A36L),
    AccountQuickPreset("Apple ID 余额", "Apple ID 余额", AccountType.PLATFORM_BALANCE, "App Store 储值", "CN", "APPLE", AccountBalanceMode.PREPAID, CurrencyCode.CNY, 0xFF1A2230L),
    AccountQuickPreset("信用卡自动代扣", "全币种信用卡", AccountType.BANK_CARD, "银行信用卡", "8821", "MASTER", AccountBalanceMode.CREDIT_AUTOPAY, CurrencyCode.CNY, 0xFF27303FL),
    AccountQuickPreset("API 预充值池", "OpenAI / API 余额", AccountType.PLATFORM_BALANCE, "开发者储值", "API", "TOKEN", AccountBalanceMode.PREPAID, CurrencyCode.USD, 0xFF3F1624L)
)

// 精选高级实体卡面材质色盘
private val CuratedCardColors = listOf(
    0xFF0F2342L to "深海蓝",
    0xFF14171FL to "曜石黑",
    0xFF133A36L to "松石绿",
    0xFF3F1624L to "勃艮第红",
    0xFF27303FL to "钛岩灰",
    0xFF231E42L to "深靛紫",
    0xFF3B2618L to "古铜棕",
    0xFF134E4AL to "深青黛"
)

private fun parseCustomHexColor(hexInput: String): Long? {
    val cleaned = hexInput.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}

private fun formatHexCode(colorHex: Long): String {
    val rgb = colorHex and 0xFFFFFFL
    return String.format("#%06X", rgb)
}

/**
 * 当软键盘弹起（无论是通过 WindowInsets.ime 还是系统窗口尺寸收缩导致 scrollState.maxValue 增大）时，
 * 自动将当前获得焦点的输入框完整滚动到键盘与固定底栏上方的可视区域内。
 */
@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.keepVisibleAboveIme(scrollState: ScrollState): Modifier = composed {
    val requester = remember { BringIntoViewRequester() }
    var isFocused by remember { mutableStateOf(false) }
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)

    LaunchedEffect(isFocused, imeBottom, scrollState.maxValue) {
        if (isFocused) {
            delay(32)
            requester.bringIntoView()
        }
    }

    this
        .bringIntoViewRequester(requester)
        .onFocusChanged { state ->
            isFocused = state.isFocused
        }
}

@Composable
private fun dialogSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = if (LocalIsDarkTheme.current) Color(0xFF0F172A) else Color.White,
    checkedTrackColor = StageAccentBg,
    checkedBorderColor = StageAccentBg,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = if (LocalIsDarkTheme.current) Color(0xFF28374E) else Color(0xFFDCE4EE),
    uncheckedBorderColor = if (LocalIsDarkTheme.current) Color(0xFF3A4E6C) else Color(0xFFC5D1DF)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubscriptionEditorDialog(
    initial: SubscriptionEntity?,
    initialTemplate: PresetSubscriptionTemplate? = null,
    accounts: List<PaymentAccountEntity>,
    defaultRemindDays: Int = 3,
    defaultAutoDeduct: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (SubscriptionEntity) -> Unit,
    onDelete: ((SubscriptionEntity) -> Unit)? = null
) {
    val today = remember { LocalDate.now() }

    var name by remember { mutableStateOf(initial?.name ?: initialTemplate?.name ?: "") }
    var iconEmoji by remember { mutableStateOf(initial?.iconEmoji ?: initialTemplate?.emoji ?: "🤖") }
    var category by remember { mutableStateOf(initial?.category ?: initialTemplate?.category ?: SubscriptionCategory.AI_SAAS) }
    var amountText by remember { mutableStateOf(initial?.amount?.toString() ?: initialTemplate?.amount?.toString() ?: "") }
    var currency by remember { mutableStateOf(initial?.currency ?: initialTemplate?.currency ?: CurrencyCode.CNY) }
    var billingCycle by remember { mutableStateOf(initial?.billingCycle ?: initialTemplate?.cycle ?: BillingCycle.MONTHLY) }
    var customDaysText by remember { mutableStateOf((initial?.customCycleDays ?: 30).toString()) }
    var nextBillingEpochDay by remember { mutableLongStateOf(initial?.nextBillingEpochDay ?: today.plusMonths(1).toEpochDay()) }
    var status by remember { mutableStateOf(initial?.status ?: SubscriptionStatus.ACTIVE) }
    var autoRenew by remember { mutableStateOf(initial?.autoRenew ?: true) }
    var remindDaysBefore by remember { mutableIntStateOf(initial?.remindDaysBefore ?: defaultRemindDays) }
    var autoDeductOnDue by remember { mutableStateOf(initial?.autoDeductOnDue ?: defaultAutoDeduct) }
    var selectedAccountId by remember { mutableStateOf(initial?.paymentAccountId ?: accounts.firstOrNull()?.id) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd") }

    if (showDatePicker) {
        val initialMillis = LocalDate.ofEpochDay(nextBillingEpochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            nextBillingEpochDay = picked.toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (confirmDelete && initial != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除订阅") },
            text = { Text("确定要删除「${initial.name}」吗？已生成的历史扣款账单仍会保留。") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(initial)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = StagePureWhite
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 顶部固定标题栏
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ServiceMonogram(name = name.ifBlank { "订阅" }, category = category, boxSize = 36.dp)
                            Text(
                                text = if (initial == null) "新增订阅计划" else "编辑订阅计划",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = StageInkPrimary
                            )
                        }
                        if (initial != null && onDelete != null) {
                            TextButton(
                                onClick = { confirmDelete = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("删除")
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)

                    val subScrollState = rememberScrollState()

                    // 中部自适应可滚动表单区（软键盘弹起时自动让位并滚动聚焦输入框）
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(subScrollState)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                if (initial == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "快速填入常见服务",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PopularTemplates.forEach { tpl ->
                                SuggestionChip(
                                    onClick = {
                                        name = tpl.name
                                        iconEmoji = tpl.emoji
                                        category = tpl.category
                                        amountText = tpl.amount.toString()
                                        currency = tpl.currency
                                        billingCycle = tpl.cycle
                                    },
                                    label = { Text(tpl.name) }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMessage = null
                    },
                    label = { Text("订阅名称 (任意自定义)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .keepVisibleAboveIme(subScrollState)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it
                            errorMessage = null
                        },
                        label = { Text(if (status == SubscriptionStatus.TRIAL) "转正扣费金额" else "每期金额") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.2f)
                            .keepVisibleAboveIme(subScrollState)
                    )

                    var currencyExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = currencyExpanded,
                        onExpandedChange = { currencyExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "${currency.symbol} ${currency.code}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("币种") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = currencyExpanded,
                            onDismissRequest = { currencyExpanded = false }
                        ) {
                            CurrencyCode.entries.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text("${item.symbol} ${item.code} · ${item.labelCn}") },
                                    onClick = {
                                        currency = item
                                        currencyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("当前状态（支持切换免费试用或取消订阅）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SubscriptionStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = {
                                    status = st
                                    if (st == SubscriptionStatus.TRIAL && initial == null) {
                                        nextBillingEpochDay = today.plusDays(7).toEpochDay()
                                        remindDaysBefore = 3
                                        autoRenew = true
                                    } else if (st == SubscriptionStatus.CANCELLED) {
                                        autoRenew = false
                                    } else if (st == SubscriptionStatus.ACTIVE) {
                                        autoRenew = true
                                    }
                                },
                                label = { Text(st.labelCn) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("所属分类", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SubscriptionCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.labelCn) }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("续费周期", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BillingCycle.entries.forEach { cyc ->
                            FilterChip(
                                selected = billingCycle == cyc,
                                onClick = { billingCycle = cyc },
                                label = { Text(cyc.labelCn) }
                            )
                        }
                    }
                    if (billingCycle == BillingCycle.CUSTOM_DAYS) {
                        OutlinedTextField(
                            value = customDaysText,
                            onValueChange = { customDaysText = it },
                            label = { Text("自定义间隔天数 (例如 28 天)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .keepVisibleAboveIme(subScrollState)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1.12f)) {
                        OutlinedTextField(
                            value = LocalDate.ofEpochDay(nextBillingEpochDay).format(dateFormatter),
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text(if (status == SubscriptionStatus.TRIAL) "转正日期" else "下次扣款") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { showDatePicker = true }
                        )
                    }

                    var remindExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = remindExpanded,
                        onExpandedChange = { remindExpanded = it },
                        modifier = Modifier.weight(0.88f)
                    ) {
                        OutlinedTextField(
                            value = if (remindDaysBefore == 0) "当天提醒" else "提前${remindDaysBefore}天",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("到期提醒") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = remindExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = remindExpanded,
                            onDismissRequest = { remindExpanded = false }
                        ) {
                            listOf(0, 1, 2, 3, 5, 7, 14).forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(if (d == 0) "当天提醒" else "提前 $d 天提醒") },
                                    onClick = {
                                        remindDaysBefore = d
                                        remindExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // 绑定自定义扣款账户
                var accountExpanded by remember { mutableStateOf(false) }
                val currentAccount = accounts.firstOrNull { it.id == selectedAccountId }
                ExposedDropdownMenuBox(
                    expanded = accountExpanded,
                    onExpandedChange = { accountExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = currentAccount?.let { acc ->
                            if (acc.balanceMode == AccountBalanceMode.CREDIT_AUTOPAY) {
                                "[${acc.displayBadge}] ${acc.displayTitle} (免充值代扣)"
                            } else {
                                "[${acc.displayBadge}] ${acc.displayTitle} (余 ${formatCleanMoney(acc.balance, acc.currency)})"
                            }
                        } ?: "不绑定扣款账户",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("绑定扣款账户 / 卡片") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = accountExpanded,
                        onDismissRequest = { accountExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("不绑定扣款账户") },
                            onClick = {
                                selectedAccountId = null
                                accountExpanded = false
                            }
                        )
                        accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = {
                                    val subInfo = if (acc.balanceMode == AccountBalanceMode.CREDIT_AUTOPAY) {
                                        "免充值代扣"
                                    } else {
                                        "余额 ${formatCleanMoney(acc.balance, acc.currency)}"
                                    }
                                    Text("[${acc.displayBadge}] ${acc.displayTitle} · $subInfo")
                                },
                                onClick = {
                                    selectedAccountId = acc.id
                                    accountExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("开启自动续订", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (autoRenew) "计入未来花费预测与卡余额预警" else "到期自动结束，不计入后续扣款预测",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoRenew,
                        onCheckedChange = { autoRenew = it },
                        colors = dialogSwitchColors()
                    )
                }

                if (autoRenew) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("到期日自动入账并扣减余额", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = "到达扣款日自动生成历史流水并推进下一周期",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoDeductOnDue,
                            onCheckedChange = { autoDeductOnDue = it },
                            colors = dialogSwitchColors()
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注 (选填)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .keepVisibleAboveIme(subScrollState)
                )

                errorMessage?.let { msg ->
                    Text(text = msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                    }

                    // 底部固定操作栏：左侧提供一键「取消订阅 / 恢复生效」，右侧提供「关闭」与「保存订阅」
                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (initial != null) {
                            if (!status.isInactive) {
                                TextButton(
                                    onClick = {
                                        val trimmed = name.trim().ifEmpty { initial.name }
                                        val parsedAmount = amountText.trim().toDoubleOrNull() ?: initial.amount
                                        val parsedCustomDays = customDaysText.trim().toIntOrNull() ?: initial.customCycleDays
                                        onSave(
                                            SubscriptionEntity(
                                                id = initial.id,
                                                name = trimmed,
                                                category = category,
                                                iconEmoji = iconEmoji,
                                                amount = parsedAmount,
                                                currency = currency,
                                                billingCycle = billingCycle,
                                                customCycleDays = parsedCustomDays.coerceAtLeast(1),
                                                nextBillingEpochDay = nextBillingEpochDay,
                                                status = SubscriptionStatus.CANCELLED,
                                                autoRenew = false,
                                                remindDaysBefore = remindDaysBefore,
                                                autoDeductOnDue = false,
                                                paymentAccountId = selectedAccountId,
                                                notes = notes.trim(),
                                                createdAtEpochMillis = initial.createdAtEpochMillis
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = CoralAccent)
                                ) {
                                    Text("取消订阅", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                TextButton(
                                    onClick = {
                                        val trimmed = name.trim().ifEmpty { initial.name }
                                        val parsedAmount = amountText.trim().toDoubleOrNull() ?: initial.amount
                                        val parsedCustomDays = customDaysText.trim().toIntOrNull() ?: initial.customCycleDays
                                        onSave(
                                            SubscriptionEntity(
                                                id = initial.id,
                                                name = trimmed,
                                                category = category,
                                                iconEmoji = iconEmoji,
                                                amount = parsedAmount,
                                                currency = currency,
                                                billingCycle = billingCycle,
                                                customCycleDays = parsedCustomDays.coerceAtLeast(1),
                                                nextBillingEpochDay = nextBillingEpochDay,
                                                status = SubscriptionStatus.ACTIVE,
                                                autoRenew = true,
                                                remindDaysBefore = remindDaysBefore,
                                                autoDeductOnDue = autoDeductOnDue,
                                                paymentAccountId = selectedAccountId,
                                                notes = notes.trim(),
                                                createdAtEpochMillis = initial.createdAtEpochMillis
                                            )
                                        )
                                    }
                                ) {
                                    Text("恢复订阅", fontWeight = FontWeight.Bold, color = StageInkPrimary)
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onDismiss) { Text("关闭") }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StageAccentBg,
                                    contentColor = StageAccentFg
                                ),
                                onClick = {
                                    val trimmed = name.trim()
                                    val parsedAmount = amountText.trim().toDoubleOrNull()
                                    val parsedCustomDays = customDaysText.trim().toIntOrNull() ?: 30
                                    when {
                                        trimmed.isEmpty() -> errorMessage = "请输入订阅名称"
                                        parsedAmount == null || parsedAmount < 0.0 -> errorMessage = "请输入有效的金额"
                                        billingCycle == BillingCycle.CUSTOM_DAYS && parsedCustomDays < 1 ->
                                            errorMessage = "自定义天数需至少为 1 天"
                                        else -> {
                                            onSave(
                                                SubscriptionEntity(
                                                    id = initial?.id ?: 0L,
                                                    name = trimmed,
                                                    category = category,
                                                    iconEmoji = iconEmoji,
                                                    amount = parsedAmount,
                                                    currency = currency,
                                                    billingCycle = billingCycle,
                                                    customCycleDays = parsedCustomDays.coerceAtLeast(1),
                                                    nextBillingEpochDay = nextBillingEpochDay,
                                                    status = status,
                                                    autoRenew = if (status == SubscriptionStatus.CANCELLED) false else autoRenew,
                                                    remindDaysBefore = remindDaysBefore,
                                                    autoDeductOnDue = autoDeductOnDue,
                                                    paymentAccountId = selectedAccountId,
                                                    notes = notes.trim(),
                                                    createdAtEpochMillis = initial?.createdAtEpochMillis ?: System.currentTimeMillis()
                                                )
                                            )
                                        }
                                    }
                                }
                            ) { Text("保存订阅") }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 全维自定义扣款账户工作台弹窗（带顶部实时动态实体卡面预览！）
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
    initial: PaymentAccountEntity?,
    onDismiss: () -> Unit,
    onSave: (PaymentAccountEntity) -> Unit,
    onDelete: ((PaymentAccountEntity) -> Unit)? = null
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: AccountType.VIRTUAL_CARD) }
    var customTypeLabel by remember { mutableStateOf(initial?.customTypeLabel ?: "") }
    var cardIdentifier by remember { mutableStateOf(initial?.cardIdentifier ?: "") }
    var badgeText by remember { mutableStateOf(initial?.badgeText ?: "") }
    var balanceMode by remember { mutableStateOf(initial?.balanceMode ?: AccountBalanceMode.PREPAID) }
    var currency by remember { mutableStateOf(initial?.currency ?: CurrencyCode.CNY) }
    var balanceText by remember { mutableStateOf(initial?.balance?.toString() ?: "0") }
    var thresholdText by remember { mutableStateOf(initial?.lowBalanceThreshold?.toString() ?: "50") }
    var alertEnabled by remember { mutableStateOf(initial?.alertEnabled ?: true) }
    var customLookaheadDays by remember { mutableIntStateOf(initial?.customLookaheadDays ?: 0) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: CuratedCardColors.first().first) }
    var customHexInput by remember { mutableStateOf(formatHexCode(initial?.colorHex ?: CuratedCardColors.first().first)) }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    // 实时预览对象
    val previewEntity = PaymentAccountEntity(
        name = name.ifBlank { "自定义扣款卡" },
        type = type,
        customTypeLabel = customTypeLabel,
        cardIdentifier = cardIdentifier,
        badgeText = badgeText,
        balanceMode = balanceMode,
        currency = currency,
        balance = balanceText.toDoubleOrNull() ?: 0.0,
        lowBalanceThreshold = thresholdText.toDoubleOrNull() ?: 0.0,
        alertEnabled = alertEnabled,
        customLookaheadDays = customLookaheadDays,
        colorHex = colorHex
    )

    if (confirmDelete && initial != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("移除扣款账户") },
            text = { Text("确定要移除「${initial.displayTitle}」吗？关联订阅将自动解除绑定，不会被删除。") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete(initial)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("确认移除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = StagePureWhite
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (initial == null) "定制专属扣款账户" else "自定义扣款账户",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary
                        )
                        if (initial != null && onDelete != null) {
                            TextButton(
                                onClick = { confirmDelete = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("移除")
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)

                    val acctScrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(acctScrollState)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                // 1. 顶部实时动态实体卡面预览！
                val previewBg = Color(previewEntity.colorHex)
                val previewFg = if (previewBg.luminance() > 0.52f) StageInkPrimary else Color.White
                val previewMuted = if (previewBg.luminance() > 0.52f) StageInkSecondary else Color.White.copy(alpha = 0.72f)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = previewBg,
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = previewEntity.displayTypeLabel,
                                    fontSize = 11.sp,
                                    color = previewMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = previewEntity.displayTitle,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = previewFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = previewFg.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = previewEntity.displayBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = previewFg,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = if (balanceMode == AccountBalanceMode.CREDIT_AUTOPAY) {
                                    "免充值自动代扣"
                                } else {
                                    formatCleanMoney(previewEntity.balance, previewEntity.currency)
                                },
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = if (balanceMode == AccountBalanceMode.CREDIT_AUTOPAY) 18.sp else 26.sp,
                                fontWeight = FontWeight.Black,
                                color = previewFg
                            )
                            Text(
                                text = if (customLookaheadDays > 0) "专属${customLookaheadDays}天预警" else "跟随全局窗口",
                                fontSize = 11.sp,
                                color = previewMuted
                            )
                        }
                    }
                }

                // 新建时提供常用模板一键带入（带入后每个字段仍可自由修改）
                if (initial == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccountPresets.forEach { preset ->
                            SuggestionChip(
                                onClick = {
                                    name = preset.name
                                    type = preset.type
                                    customTypeLabel = preset.customTypeLabel
                                    cardIdentifier = preset.identifier
                                    badgeText = preset.badge
                                    balanceMode = preset.mode
                                    currency = preset.currency
                                    colorHex = preset.colorHex
                                    customHexInput = formatHexCode(preset.colorHex)
                                },
                                label = { Text(preset.label) }
                            )
                        }
                    }
                }

                // 2. 身份全自定义区：名称 + 发卡机构/类型说明 + 尾号/标识 + 右上角卡标
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("账户名称 (完全自定义，如 美区虚拟卡 / 招行卡)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .keepVisibleAboveIme(acctScrollState)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customTypeLabel,
                        onValueChange = { customTypeLabel = it },
                        label = { Text("机构 / 副标题 (如 WildCard)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .keepVisibleAboveIme(acctScrollState)
                    )
                    OutlinedTextField(
                        value = cardIdentifier,
                        onValueChange = { cardIdentifier = it.take(16) },
                        label = { Text("卡尾号 / 标识 (如 4092)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .keepVisibleAboveIme(acctScrollState)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = badgeText,
                        onValueChange = { badgeText = it.take(10).uppercase() },
                        label = { Text("右上角卡标 (如 VISA / APPLE)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .keepVisibleAboveIme(acctScrollState)
                    )

                    var currencyExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = currencyExpanded,
                        onExpandedChange = { currencyExpanded = it },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = "${currency.symbol} ${currency.code}",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("结算币种") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = currencyExpanded,
                            onDismissRequest = { currencyExpanded = false }
                        ) {
                            CurrencyCode.entries.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.symbol} ${c.code} · ${c.labelCn}") },
                                    onClick = {
                                        currency = c
                                        currencyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // 3. 记账与扣款模式自定义：储值余额 vs 信用卡免充值代扣
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("扣款记账模式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccountBalanceMode.entries.forEach { mode ->
                            FilterChip(
                                selected = balanceMode == mode,
                                onClick = { balanceMode = mode },
                                label = { Text(mode.labelCn) }
                            )
                        }
                    }
                    Text(
                        text = balanceMode.subtitleCn,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (balanceMode == AccountBalanceMode.PREPAID) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = balanceText,
                            onValueChange = {
                                balanceText = it
                                errorMsg = null
                            },
                            label = { Text("当前可用余额 (${currency.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .keepVisibleAboveIme(acctScrollState)
                        )

                        OutlinedTextField(
                            value = thresholdText,
                            onValueChange = {
                                thresholdText = it
                                errorMsg = null
                            },
                            label = { Text("安全水位线 (${currency.symbol})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .keepVisibleAboveIme(acctScrollState)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("开启此卡余额不足告警", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("关闭后该卡不产生红色差额与低水位提醒", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = alertEnabled,
                            onCheckedChange = { alertEnabled = it },
                            colors = dialogSwitchColors()
                        )
                    }
                }

                // 4. 此账户专属预测窗口天数
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("此卡专属待扣预测窗口", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(0 to "跟随全局", 7 to "7天", 14 to "14天", 30 to "30天", 60 to "60天").forEach { (days, label) ->
                            FilterChip(
                                selected = customLookaheadDays == days,
                                onClick = { customLookaheadDays = days },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                // 5. 专属实体卡面配色（精选色盘 + 支持输入任意 #RRGGBB 自定义色值！）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("专属卡面配色（同步应用于首页与订阅页露边卡夹）", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CuratedCardColors.forEach { (hex, _) ->
                            val selected = colorHex == hex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) StageInkPrimary else Color(0x22000000),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        colorHex = hex
                                        customHexInput = formatHexCode(hex)
                                    }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customHexInput,
                        onValueChange = { raw ->
                            customHexInput = raw
                            parseCustomHexColor(raw)?.let { parsed ->
                                colorHex = parsed
                            }
                        },
                        label = { Text("自定义十六进制色值 (如 #0F2342 / #3B1D5E)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .keepVisibleAboveIme(acctScrollState)
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注 (选填，如充值路径、免年费条件)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .keepVisibleAboveIme(acctScrollState)
                )

                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                    }

                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) { Text("取消") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StageAccentBg,
                                contentColor = StageAccentFg
                            ),
                            onClick = {
                                val trimmed = name.trim()
                                val bal = if (balanceMode == AccountBalanceMode.CREDIT_AUTOPAY) {
                                    balanceText.trim().toDoubleOrNull() ?: 0.0
                                } else {
                                    balanceText.trim().toDoubleOrNull()
                                }
                                val line = thresholdText.trim().toDoubleOrNull() ?: 0.0
                                when {
                                    trimmed.isEmpty() -> errorMsg = "请输入账户名称"
                                    bal == null -> errorMsg = "请输入有效的当前余额"
                                    line < 0.0 -> errorMsg = "安全水位线不能为负数"
                                    else -> {
                                        onSave(
                                            PaymentAccountEntity(
                                                id = initial?.id ?: 0L,
                                                name = trimmed,
                                                type = type,
                                                customTypeLabel = customTypeLabel.trim(),
                                                cardIdentifier = cardIdentifier.trim(),
                                                badgeText = badgeText.trim(),
                                                balanceMode = balanceMode,
                                                currency = currency,
                                                balance = bal,
                                                lowBalanceThreshold = line,
                                                alertEnabled = alertEnabled,
                                                customLookaheadDays = customLookaheadDays,
                                                colorHex = colorHex,
                                                note = note.trim(),
                                                updatedAtEpochMillis = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                }
                            }
                        ) {
                            Text("保存账户")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopUpAccountDialog(
    account: PaymentAccountEntity,
    recommendedShortfall: Double = 0.0,
    onDismiss: () -> Unit,
    onRechargeDelta: (Double) -> Unit,
    onCalibrateExact: (Double) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
    val defaultInput = if (recommendedShortfall > 0.0) {
        val suggested = (recommendedShortfall + account.lowBalanceThreshold).toInt().coerceAtLeast(10)
        suggested.toString()
    } else {
        "100"
    }
    var amountText by remember { mutableStateOf(defaultInput) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("[${account.displayBadge}] ${account.displayTitle}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "当前可用余额：${formatMoney(account.balance, account.currency)}（安全线 ${formatMoney(account.lowBalanceThreshold, account.currency)}）",
                    style = MaterialTheme.typography.bodyMedium
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = {
                            mode = 0
                            amountText = defaultInput
                        },
                        label = { Text("充值 / 增加余额") }
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = {
                            mode = 1
                            amountText = account.balance.toString()
                        },
                        label = { Text("直接校准余额") }
                    )
                }

                if (mode == 0) {
                    val quickValues = if (account.currency == CurrencyCode.USD) {
                        listOf(10, 20, 50, 100)
                    } else {
                        listOf(50, 100, 200, 500)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickValues.forEach { q ->
                            SuggestionChip(
                                onClick = { amountText = q.toString() },
                                label = { Text("+${account.currency.symbol}$q") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = {
                        Text(
                            if (mode == 0) "充值金额 (${account.currency.symbol})"
                            else "校准后的准确余额 (${account.currency.symbol})"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = StageAccentBg,
                    contentColor = StageAccentFg
                ),
                onClick = {
                    val v = amountText.trim().toDoubleOrNull()
                    if (v == null) {
                        errorMsg = "请输入合法数字"
                    } else if (mode == 0) {
                        onRechargeDelta(v)
                    } else {
                        onCalibrateExact(v)
                    }
                }
            ) {
                Text(if (mode == 0) "确认充值" else "保存余额")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
