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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionCategory
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.SubscriptionEngine
import com.jihuadingyue.app.domain.formatCleanMoney
import com.jihuadingyue.app.ui.components.PresetSubscriptionTemplate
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
import java.util.Locale

private data class QuickPriceSample(
    val label: String,
    val amount: String,
    val currency: CurrencyCode,
    val cycle: BillingCycle
)

private val OverseasPriceSamples = listOf(
    QuickPriceSample("$20 月付", "20", CurrencyCode.USD, BillingCycle.MONTHLY),
    QuickPriceSample("HK$78 港区", "78", CurrencyCode.HKD, BillingCycle.MONTHLY),
    QuickPriceSample("JP¥1280 日区", "1280", CurrencyCode.JPY, BillingCycle.MONTHLY),
    QuickPriceSample("$199 年付", "199", CurrencyCode.USD, BillingCycle.YEARLY),
    QuickPriceSample("NT$390 台区", "390", CurrencyCode.TWD, BillingCycle.MONTHLY),
    QuickPriceSample("€9.99 欧区", "9.99", CurrencyCode.EUR, BillingCycle.MONTHLY)
)

/**
 * 独立「汇率换算」页面：
 * - 上层纯白聚光舞台承载源币种金额输入、常见海外订阅价快捷试算、双向一键互换 (⇅) 与目标币种实时折算结果；
 * - 下层深海蓝实体卡夹承载「订阅周期折算（日均 / 月均 / 全年）」以及「以此金额新建订阅」闭环动作；
 * - 底部提供八币种实时联动牌价表，并支持点按任意币种当场微调离线汇率。
 */
@Composable
fun CurrencyConverterScreen(
    rates: CurrencyRates,
    hasCustomRates: Boolean,
    onBack: () -> Unit,
    onUpdateRate: (CurrencyCode, Double) -> Unit,
    onResetRates: () -> Unit,
    onCreateSubscriptionFromConverted: (PresetSubscriptionTemplate) -> Unit
) {
    var amountInput by rememberSaveable { mutableStateOf("20") }
    var fromCurrencyName by rememberSaveable { mutableStateOf(CurrencyCode.USD.name) }
    var toCurrencyName by rememberSaveable { mutableStateOf(CurrencyCode.CNY.name) }
    var cycleName by rememberSaveable { mutableStateOf(BillingCycle.MONTHLY.name) }

    val fromCurrency = CurrencyCode.fromCode(fromCurrencyName)
    val toCurrency = CurrencyCode.fromCode(toCurrencyName)
    val selectedCycle = runCatching { BillingCycle.valueOf(cycleName) }.getOrDefault(BillingCycle.MONTHLY)

    var editingCurrency by remember { mutableStateOf<CurrencyCode?>(null) }
    var editingRateInput by remember { mutableStateOf("") }

    val parsedAmount = amountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val breakdown = remember(parsedAmount, fromCurrency, toCurrency, selectedCycle, rates) {
        SubscriptionEngine.calculateConvertedBreakdown(
            amount = parsedAmount,
            from = fromCurrency,
            to = toCurrency,
            cycle = selectedCycle,
            rates = rates
        )
    }

    if (editingCurrency != null) {
        val target = editingCurrency!!
        AlertDialog(
            onDismissRequest = { editingCurrency = null },
            title = { Text("自定义 ${target.code} (${target.labelCn}) 汇率") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("设置本地离线折算基准：1 ${target.code} 等于多少人民币 (CNY)")
                    OutlinedTextField(
                        value = editingRateInput,
                        onValueChange = { editingRateInput = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        label = { Text("1 ${target.code} = ? CNY") }
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = PocketNavyDeep),
                    onClick = {
                        val v = editingRateInput.trim().toDoubleOrNull()
                        if (v != null && v > 0.0) {
                            onUpdateRate(target, v)
                            editingCurrency = null
                        }
                    }
                ) { Text("保存牌价") }
            },
            dismissButton = {
                TextButton(onClick = { editingCurrency = null }) { Text("取消") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas)
            .imePadding(),
        contentPadding = PaddingValues(top = 18.dp, bottom = 44.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. 顶部轻量导航栏
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = StagePureWhite.copy(alpha = 0.85f),
                        shadowElevation = 0.dp,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = StageInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = "汇率换算",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = StageInkPrimary,
                        letterSpacing = (-0.4).sp
                    )
                }

                if (hasCustomRates) {
                    Surface(
                        onClick = onResetRates,
                        shape = CircleShape,
                        color = StagePureWhite.copy(alpha = 0.78f),
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = "恢复默认牌价",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = CircleShape,
                        color = StagePureWhite.copy(alpha = 0.72f),
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = "离线实时试算",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = StageInkMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 2. 常见海外订阅价格一键试算胶囊条（通栏边缘出血，不硬切胶囊）
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(OverseasPriceSamples) { sample ->
                    val isMatched = amountInput == sample.amount &&
                        fromCurrency == sample.currency &&
                        selectedCycle == sample.cycle
                    Surface(
                        onClick = {
                            amountInput = sample.amount
                            fromCurrencyName = sample.currency.name
                            if (toCurrency == sample.currency) {
                                toCurrencyName = CurrencyCode.CNY.name
                            }
                            cycleName = sample.cycle.name
                        },
                        shape = CircleShape,
                        color = if (isMatched) StageAccentBg else StagePureWhite.copy(alpha = 0.78f),
                        shadowElevation = 0.dp
                    ) {
                        Text(
                            text = sample.label,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMatched) StageAccentFg else StageInkSecondary,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        // 3. 核心双向换算卡片 + 独立周期摊销卡片（自然分卡间距，消除重叠尖角）
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 卡片一：双向换算主卡片
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = StagePureWhite,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp)
                    ) {
                        // 源币种选择与输入
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencySelectorPill(
                                selected = fromCurrency,
                                onSelect = { picked ->
                                    if (picked == toCurrency) {
                                        toCurrencyName = fromCurrency.name
                                    }
                                    fromCurrencyName = picked.name
                                }
                            )

                            Text(
                                text = "输入外币或原币金额",
                                fontSize = 12.sp,
                                color = StageInkMuted
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StageInputWell,
                            border = BorderStroke(1.dp, StageHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = fromCurrency.symbol,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StageInkSecondary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                BasicTextField(
                                    value = amountInput,
                                    onValueChange = { next ->
                                        if (next.length <= 10 && next.count { it == '.' } <= 1 &&
                                            next.all { it.isDigit() || it == '.' }
                                        ) {
                                            amountInput = next
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontFeatureSettings = "tnum",
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Black,
                                        color = StageInkPrimary,
                                        letterSpacing = (-1.1).sp
                                    ),
                                    cursorBrush = SolidColor(StageInkPrimary),
                                    decorationBox = { innerTextField ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (amountInput.isEmpty()) {
                                                Text(
                                                    text = "0",
                                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                                    fontSize = 36.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = StageInkMuted.copy(alpha = 0.45f)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (amountInput.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterVertically)
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(StageSubtleFill)
                                            .clickable { amountInput = "" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "清空金额",
                                            tint = StageInkMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 中轴分割线 + 一键双向对调按钮 + 实时基准单价
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            HorizontalDivider(thickness = 1.dp, color = StageHairline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        val tmp = fromCurrencyName
                                        fromCurrencyName = toCurrencyName
                                        toCurrencyName = tmp
                                    },
                                    shape = CircleShape,
                                    color = StageSubtleFill,
                                    border = BorderStroke(1.dp, StageHairline),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.SwapVert,
                                            contentDescription = "互换币种",
                                            tint = StageInkPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = StagePureWhite,
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text(
                                        text = "1 ${fromCurrency.code} = ${breakdown.unitExchangeRate} ${toCurrency.code}",
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = StageInkMuted,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 目标币种选择与折算大数字结果
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencySelectorPill(
                                selected = toCurrency,
                                onSelect = { picked ->
                                    if (picked == fromCurrency) {
                                        fromCurrencyName = toCurrency.name
                                    }
                                    toCurrencyName = picked.name
                                }
                            )

                            if (fromCurrency != toCurrency && rates.fxMarkupPercent > 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = StageSubtleFill
                                ) {
                                    Text(
                                        text = "含 +${rates.fxMarkupPercent}% 刷卡货转损耗",
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StageInkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = "折算实付参考",
                                    fontSize = 12.sp,
                                    color = StageInkMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = formatCleanMoney(breakdown.singleChargeWithMarkup, toCurrency),
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 44.sp,
                            lineHeight = 48.sp,
                            fontWeight = FontWeight.Black,
                            color = StageInkPrimary,
                            letterSpacing = (-1.5).sp
                        )

                        if (fromCurrency != toCurrency && rates.fxMarkupPercent > 0.0) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "纯牌价 ${formatCleanMoney(breakdown.singleChargeInTarget, toCurrency)} · 货转差约 ${
                                    formatCleanMoney(
                                        CurrencyRates.round2(breakdown.singleChargeWithMarkup - breakdown.singleChargeInTarget),
                                        toCurrency
                                    )
                                }",
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 12.sp,
                                color = StageInkMuted
                            )
                        }
                    }
                }

                // 卡片二：独立清爽计费周期摊销与新建订阅卡片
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "计费周期摊销",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = StageInkPrimary
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    BillingCycle.WEEKLY to "按周",
                                    BillingCycle.MONTHLY to "按月",
                                    BillingCycle.QUARTERLY to "按季",
                                    BillingCycle.YEARLY to "按年"
                                ).forEach { (cyc, label) ->
                                    val active = selectedCycle == cyc
                                    Surface(
                                        onClick = { cycleName = cyc.name },
                                        shape = CircleShape,
                                        color = if (active) StageAccentBg else StageSubtleFill
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) StageAccentFg else StageInkSecondary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CycleMetricColumn(
                                label = "折合日均",
                                value = formatCleanMoney(breakdown.dailyCostInTarget, toCurrency),
                                alignment = Alignment.Start,
                                modifier = Modifier.weight(1f)
                            )
                            CycleMetricColumn(
                                label = "折合月均",
                                value = formatCleanMoney(breakdown.monthlyEquivalentInTarget, toCurrency),
                                alignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            )
                            CycleMetricColumn(
                                label = "折合全年",
                                value = formatCleanMoney(breakdown.yearlyTotalInTarget, toCurrency),
                                alignment = Alignment.End,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onCreateSubscriptionFromConverted(
                                        PresetSubscriptionTemplate(
                                            name = "",
                                            emoji = "🤖",
                                            category = SubscriptionCategory.AI_SAAS,
                                            amount = parsedAmount,
                                            currency = fromCurrency,
                                            cycle = selectedCycle
                                        )
                                    )
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StageAccentBg,
                                    contentColor = StageAccentFg
                                ),
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                                modifier = Modifier.weight(1.12f)
                            ) {
                                Text(
                                    text = "以此金额新建订阅",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            val rateEditTarget = when {
                                fromCurrency != CurrencyCode.CNY -> fromCurrency
                                toCurrency != CurrencyCode.CNY -> toCurrency
                                else -> CurrencyCode.USD
                            }
                            OutlinedButton(
                                onClick = {
                                    editingCurrency = rateEditTarget
                                    editingRateInput = rates.rateToCny(rateEditTarget).toString()
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, StageHairline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = StageSubtleFill,
                                    contentColor = StageInkPrimary
                                ),
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 10.dp),
                                modifier = Modifier.weight(0.88f)
                            ) {
                                Text(
                                    text = "微调 ${rateEditTarget.code} 汇率",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. 一屏多币种联动看板 & 离线牌价管理
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = StagePureWhite,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "全币种同步折算与基准牌价",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary
                        )
                        Text(
                            text = "点按外币改牌价",
                            fontSize = 11.sp,
                            color = StageInkMuted
                        )
                    }

                    CurrencyCode.entries.forEachIndexed { idx, code ->
                        if (idx > 0) {
                            HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                        }
                        val convertedVal = rates.rawConvert(parsedAmount, fromCurrency, code)
                        val isBaseCny = code == CurrencyCode.CNY
                        val isCustom = code in rates.customRatesToCny
                        val unitRateLabel = when {
                            isBaseCny -> "结算基准本币"
                            code == CurrencyCode.JPY -> "100 JPY = ¥${
                                String.format(Locale.US, "%.2f", rates.rateToCny(code) * 100.0)
                            } · 改牌价"
                            else -> "1 ${code.code} = ¥${rates.rateToCny(code)} · 改牌价"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isBaseCny) {
                                    editingCurrency = code
                                    editingRateInput = rates.rateToCny(code).toString()
                                }
                                .padding(vertical = 10.dp, horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${code.code} · ${code.labelCn}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StageInkPrimary
                                    )
                                    if (isCustom) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = StageSubtleFill
                                        ) {
                                            Text(
                                                text = "已自定义",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = StageInkSecondary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = unitRateLabel,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 11.sp,
                                    color = StageInkMuted
                                )
                            }

                            Text(
                                text = formatCleanMoney(convertedVal, code),
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = StageInkPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencySelectorPill(
    selected: CurrencyCode,
    onSelect: (CurrencyCode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = StageSubtleFill
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${selected.code} · ${selected.labelCn}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = StageInkPrimary
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = StageInkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            CurrencyCode.entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text("${item.symbol} ${item.code} · ${item.labelCn}") },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CycleMetricColumn(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = alignment
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = StageInkMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = StageInkPrimary
        )
    }
}
