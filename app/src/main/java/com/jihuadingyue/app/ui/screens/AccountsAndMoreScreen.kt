package com.jihuadingyue.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jihuadingyue.app.data.local.BillingRecordEntity
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.domain.AccountBalanceDiagnosis
import com.jihuadingyue.app.domain.AccountHealthStatus
import com.jihuadingyue.app.domain.formatCleanMoney
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.components.ServiceMonogram
import com.jihuadingyue.app.ui.theme.CoralAccent
import com.jihuadingyue.app.ui.theme.HealthyGreen
import com.jihuadingyue.app.ui.theme.HealthySoftBg
import com.jihuadingyue.app.ui.theme.PocketNavyDeep
import com.jihuadingyue.app.ui.theme.StageAccentBg
import com.jihuadingyue.app.ui.theme.StageAccentFg
import com.jihuadingyue.app.ui.theme.StageDividerSoft
import com.jihuadingyue.app.ui.theme.StageHairline
import com.jihuadingyue.app.ui.theme.StageInkMuted
import com.jihuadingyue.app.ui.theme.StageInkPrimary
import com.jihuadingyue.app.ui.theme.StageInkSecondary
import com.jihuadingyue.app.ui.theme.StageMistCanvas
import com.jihuadingyue.app.ui.theme.StagePureWhite
import com.jihuadingyue.app.ui.theme.StageSubtleFill
import com.jihuadingyue.app.ui.theme.TrialAmberBg
import com.jihuadingyue.app.ui.theme.TrialAmberFg
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AccountsAndMoreScreen(
    uiState: AppUiState,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (PaymentAccountEntity) -> Unit,
    onTopUpAccount: (PaymentAccountEntity, Double) -> Unit,
    onDeleteBillingRecord: (BillingRecordEntity) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onChangeLookaheadDays: (Int) -> Unit,
    onChangeBudgetCap: (Double) -> Unit,
    onUpdateRate: (CurrencyCode, Double) -> Unit,
    onResetRates: () -> Unit,
    onExportJson: () -> Unit,
    onImportJsonReplace: () -> Unit,
    onImportJsonMerge: () -> Unit,
    onReloadDemoData: () -> Unit,
    onClearAllData: () -> Unit
) {
    var editingCurrency by remember { mutableStateOf<CurrencyCode?>(null) }
    var editingRateText by remember { mutableStateOf("") }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var budgetInputText by remember { mutableStateOf(uiState.settings.monthlyBudgetCapCny.toInt().toString()) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("MM-dd") }

    if (editingCurrency != null) {
        val target = editingCurrency!!
        AlertDialog(
            onDismissRequest = { editingCurrency = null },
            title = { Text("设置 ${target.code} (${target.labelCn}) 汇率") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("请输入 1 ${target.code} 折合人民币 (CNY)：")
                    OutlinedTextField(
                        value = editingRateText,
                        onValueChange = { editingRateText = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        label = { Text("1 ${target.code} = ? CNY") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = editingRateText.trim().toDoubleOrNull()
                        if (v != null && v > 0.0) {
                            onUpdateRate(target, v)
                            editingCurrency = null
                        }
                    }
                ) { Text("保存汇率") }
            },
            dismissButton = {
                TextButton(onClick = { editingCurrency = null }) { Text("取消") }
            }
        )
    }

    if (showBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("月度订阅预算参考线") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("当本月预计支出超出该金额时将在顶部胶囊标示提醒（输入 0 关闭）：")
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
            text = { Text("确定要删除所有订阅、自定义扣款账户与历史账单吗？建议先导出 JSON 备份。") },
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 页眉与统一纯白圆形「+」新建入口（消除跨页沉重深色大按钮跳变）
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "账户卡包",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = StageInkPrimary,
                    letterSpacing = (-0.4).sp
                )
                if (selectedSubTab == 0) {
                    Surface(
                        onClick = onAddAccount,
                        shape = CircleShape,
                        color = StagePureWhite.copy(alpha = 0.85f),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "新增自定义扣款卡",
                                tint = StageInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 统一分段胶囊栏（纯粹聚焦「扣款卡包」与「历史账单」，设置已独立成专属一级页面）
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountTabPill(
                    label = "扣款卡包 ${uiState.accounts.size}",
                    hasDot = selectedSubTab != 0 && uiState.alertAccountCount > 0,
                    selected = selectedSubTab == 0,
                    onClick = { onSelectSubTab(0) }
                )
                AccountTabPill(
                    label = if (uiState.billingRecords.isNotEmpty()) "历史账单 ${uiState.billingRecords.size}" else "历史账单",
                    hasDot = false,
                    selected = selectedSubTab == 1,
                    onClick = { onSelectSubTab(1) }
                )
            }
        }

        when (selectedSubTab) {
            0 -> {
                if (uiState.accountDiagnoses.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = StagePureWhite,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "尚未创建自定义扣款账户",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StageInkPrimary
                                )
                                Text(
                                    text = "支持自由定制虚拟卡、储蓄卡、信用卡代扣、小荷包或平台余额的名称、尾号、角标、HEX 卡色与专属预警天数。",
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = StageInkMuted
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = onAddAccount,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = PocketNavyDeep)
                                ) {
                                    Text("创建第一张自定义扣款卡")
                                }
                            }
                        }
                    }
                } else {
                    items(uiState.accountDiagnoses, key = { it.account.id }) { diag ->
                        CustomPhysicalAccountCard(
                            diagnosis = diag,
                            globalLookaheadDays = uiState.settings.balanceLookaheadDays,
                            privacyMask = uiState.settings.privacyMaskAmounts,
                            onEdit = { onEditAccount(diag.account) },
                            onTopUp = { onTopUpAccount(diag.account, diag.shortfallInAccountCurrency) }
                        )
                    }
                }
            }

            1 -> {
                val totalHistoryCny = uiState.billingRecords.sumOf { it.amountCny }
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = StagePureWhite,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 20.dp)
                        ) {
                            Text(
                                text = "累计已入账支出",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StageInkMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = formatCleanMoney(totalHistoryCny, CurrencyCode.CNY),
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 34.sp,
                                    fontWeight = FontWeight.Black,
                                    color = StageInkPrimary,
                                    letterSpacing = (-1.1).sp
                                )
                                Text(
                                    text = "共 ${uiState.billingRecords.size} 笔流水",
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 13.sp,
                                    color = StageInkMuted,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (uiState.billingRecords.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = StagePureWhite,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "暂无历史扣款记录。在首页或订阅页点击「确认已扣」后将自动沉淀账单明细。",
                                fontSize = 13.sp,
                                color = StageInkMuted,
                                modifier = Modifier.padding(22.dp)
                            )
                        }
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = StagePureWhite,
                            shadowElevation = 0.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                uiState.billingRecords.forEachIndexed { idx, record ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = StageDividerSoft,
                                            modifier = Modifier.padding(horizontal = 18.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ServiceMonogram(
                                                name = record.subscriptionName,
                                                category = record.category,
                                                boxSize = 40.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = record.subscriptionName,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = StageInkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (record.wasTrialConversion) {
                                                        Surface(
                                                            shape = RoundedCornerShape(5.dp),
                                                            color = TrialAmberBg
                                                        ) {
                                                            Text(
                                                                text = "试用转正",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = TrialAmberFg,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = "${LocalDate.ofEpochDay(record.billingEpochDay).format(dateFormatter)} · ${record.paymentAccountName ?: "未关联账户"}",
                                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    fontSize = 12.sp,
                                                    color = StageInkMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = "-${formatCleanMoney(record.originalAmount, record.originalCurrency)}",
                                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StageInkPrimary
                                                )
                                                if (record.originalCurrency != CurrencyCode.CNY) {
                                                    Text(
                                                        text = "≈ ${formatCleanMoney(record.amountCny, CurrencyCode.CNY)}",
                                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                        fontSize = 11.sp,
                                                        color = StageInkMuted
                                                    )
                                                }
                                            }
                                            IconButton(onClick = { onDeleteBillingRecord(record) }) {
                                                Icon(
                                                    Icons.Default.DeleteOutline,
                                                    contentDescription = "删除记录",
                                                    tint = StageInkMuted,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // 面板 1：全局提醒与默认预警设置
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = StagePureWhite,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "提醒与全局预警规则",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = StageInkPrimary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "后台自动巡检系统通知",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = StageInkPrimary
                                    )
                                    Text(
                                        text = "定时扫描到期续费、试用转正与各卡差额",
                                        fontSize = 12.sp,
                                        color = StageInkMuted
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.notificationsEnabled,
                                    onCheckedChange = onToggleNotifications
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "全局默认余额预警窗口（各账户可单独覆盖）",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = StageInkSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(7, 14, 30, 60).forEach { d ->
                                        val active = uiState.settings.balanceLookaheadDays == d
                                        Surface(
                                            onClick = { onChangeLookaheadDays(d) },
                                            shape = CircleShape,
                                            color = if (active) StageAccentBg else StageSubtleFill
                                        ) {
                                            Text(
                                                text = "${d}天",
                                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) StageAccentFg else StageInkSecondary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "月度订阅预算参考线",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = StageInkPrimary
                                    )
                                    Text(
                                        text = if (uiState.settings.monthlyBudgetCapCny > 0)
                                            "当前上限 ¥${uiState.settings.monthlyBudgetCapCny.toInt()} / 月"
                                        else "未启用上限提醒",
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        fontSize = 12.sp,
                                        color = StageInkMuted
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        budgetInputText = uiState.settings.monthlyBudgetCapCny.toInt().toString()
                                        showBudgetDialog = true
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, StageHairline)
                                ) {
                                    Text("修改", fontSize = 12.sp, color = StageInkPrimary)
                                }
                            }

                            Button(
                                onClick = onTestNotification,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = PocketNavyDeep),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("立即检测并发送系统通知", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 面板 2：多币种汇率
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = StagePureWhite,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "多币种折算汇率 (兑 CNY)",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StageInkPrimary
                                )
                                Text(
                                    text = "恢复默认",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StageInkMuted,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onResetRates() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            CurrencyCode.entries.filter { it != CurrencyCode.CNY }.forEach { c ->
                                val currentRate = uiState.rates.rateToCny(c)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            editingCurrency = c
                                            editingRateText = currentRate.toString()
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${c.code} · ${c.labelCn}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = StageInkPrimary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "1 ${c.code} = ¥$currentRate",
                                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                            fontSize = 14.sp,
                                            color = StageInkSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "修改汇率",
                                            modifier = Modifier.size(14.dp),
                                            tint = StageInkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 面板 3：纯本地存储与 JSON 备份
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = StagePureWhite,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "离线隐私与 JSON 备份",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StageInkPrimary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = HealthySoftBg
                                    ) {
                                        Text(
                                            text = "零联网权限",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = HealthyGreen,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "包含全部自定义账户配色、规则、订阅与历史流水的无损备份。",
                                    fontSize = 12.sp,
                                    color = StageInkMuted
                                )
                            }

                            Button(
                                onClick = onExportJson,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = PocketNavyDeep),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("导出全量 JSON 备份", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onImportJsonReplace,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, StageHairline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("覆盖恢复", fontSize = 13.sp, color = StageInkPrimary)
                                }
                                OutlinedButton(
                                    onClick = onImportJsonMerge,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, StageHairline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("合并导入", fontSize = 13.sp, color = StageInkPrimary)
                                }
                            }

                            HorizontalDivider(color = StageDividerSoft)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = onReloadDemoData) {
                                    Text("恢复示例数据", fontSize = 12.sp, color = StageInkSecondary)
                                }
                                TextButton(onClick = { confirmClearAll = true }) {
                                    Text("清空全部数据", fontSize = 12.sp, color = CoralAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountTabPill(
    label: String,
    hasDot: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) StageAccentBg else StagePureWhite.copy(alpha = 0.76f),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) StageAccentFg else StageInkSecondary
            )
            if (hasDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CoralAccent)
                )
            }
        }
    }
}

/**
 * 统一「纯白底套咬合专属深色卡面」的全自定义扣款卡组件：
 * - 每张账户卡均保持「上层定制深色实体卡面 + 下层纤薄纯白卡套托盘」的家族叠层隐喻，守住全站明亮呼吸比；
 * - 彻底清除深色卡面上的 `[✎ 定制]` 与静态数字伪胶囊，右上角仅印纯粹的卡组织字标（`VISA` / `ALIPAY` / `MASTER`），所有胶囊造型 100% 留给底部纯白卡套内的真实操作按钮！
 */
@Composable
private fun CustomPhysicalAccountCard(
    diagnosis: AccountBalanceDiagnosis,
    globalLookaheadDays: Int,
    privacyMask: Boolean = false,
    onEdit: () -> Unit,
    onTopUp: () -> Unit
) {
    val acct = diagnosis.account
    val cardColor = Color(acct.colorHex)
    val isLightCard = cardColor.luminance() > 0.52f
    val cardPrimaryFg = if (isLightCard) StageInkPrimary else Color.White
    val cardMutedFg = if (isLightCard) StageInkSecondary else Color.White.copy(alpha = 0.70f)
    val isCredit = acct.balanceMode == AccountBalanceMode.CREDIT_AUTOPAY
    val isDeficit = diagnosis.healthStatus == AccountHealthStatus.DEFICIT
    val isLowLine = diagnosis.healthStatus == AccountHealthStatus.BELOW_SAFETY_LINE

    val windowTag = if (acct.customLookaheadDays > 0) {
        "${acct.customLookaheadDays}天窗口"
    } else {
        "${globalLookaheadDays}天窗口"
    }

    // 一体化内嵌银行卡容器：外框圆润统一，彻底消除双卡负边距叠压产生的两侧尖角
    Surface(
        onClick = onEdit,
        shape = RoundedCornerShape(24.dp),
        color = StagePureWhite,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 上半层：内嵌精工定制深色实体卡面
            Surface(
                onClick = onEdit,
                shape = RoundedCornerShape(18.dp),
                color = cardColor,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 15.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = acct.displayTypeLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = cardMutedFg
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = acct.displayTitle,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = cardPrimaryFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = acct.displayBadge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cardPrimaryFg.copy(alpha = 0.85f),
                            letterSpacing = 1.0.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = when {
                                privacyMask -> "${acct.currency.symbol} ••••"
                                isCredit -> formatCleanMoney(diagnosis.upcomingChargesInAccountCurrency, acct.currency)
                                else -> formatCleanMoney(acct.balance, acct.currency)
                            },
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 25.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = cardPrimaryFg,
                            letterSpacing = (-0.8).sp
                        )

                        Text(
                            text = if (isCredit) {
                                "免充值代扣 · 未来${diagnosis.lookaheadDays}天待扣"
                            } else {
                                "$windowTag · 待扣 ${formatCleanMoney(diagnosis.upcomingChargesInAccountCurrency, acct.currency)}"
                            },
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = cardMutedFg
                        )
                    }
                }
            }

            // 下半层：平整清爽底栏
            val nextItem = diagnosis.upcomingCharges.firstOrNull()
            val summaryText = when {
                nextItem != null -> {
                    val dTag = if (nextItem.daysFromToday <= 0L) "今日" else "${nextItem.daysFromToday}天后"
                    "${dTag}扣 ${nextItem.subscription.name} ${formatCleanMoney(nextItem.amountInAccountCurrency, acct.currency)}"
                }
                isCredit -> "绑定 ${diagnosis.boundActiveCount} 项周期订阅"
                else -> "安全水位线 ${formatCleanMoney(acct.lowBalanceThreshold, acct.currency)}"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 14.dp, top = 11.dp, bottom = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summaryText,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = StageInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                when {
                    isDeficit -> {
                        Surface(
                            onClick = onTopUp,
                            shape = CircleShape,
                            color = CoralAccent
                        ) {
                            Text(
                                text = "补齐差额 ${formatCleanMoney(diagnosis.shortfallInAccountCurrency, acct.currency)}",
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    !isCredit -> {
                        Surface(
                            onClick = onTopUp,
                            shape = CircleShape,
                            color = if (isLowLine) StageAccentBg else StageSubtleFill
                        ) {
                            Text(
                                text = if (isLowLine) "补充余额" else "充值",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isLowLine) StageAccentFg else StageInkPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = "定制 ›",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkMuted,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
