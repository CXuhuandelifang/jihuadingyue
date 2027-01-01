package com.jihuadingyue.app.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jihuadingyue.app.BuildConfig
import com.jihuadingyue.app.notification.NotificationHelper
import com.jihuadingyue.app.ui.AppUiState
import com.jihuadingyue.app.ui.theme.HealthyGreen
import com.jihuadingyue.app.ui.theme.HealthySoftBg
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

enum class SettingsSubRoute {
    NONE,
    CURRENCY_CONVERTER,
    HELP_GUIDE,
    REPORT_ISSUE,
    CHANGELOG,
    ABOUT
}

private data class FaqGuideItem(
    val tag: String,
    val question: String,
    val answer: String
)

private val BuiltInFaqItems = listOf(
    FaqGuideItem(
        tag = "虚拟卡防拒付",
        question = "海外虚拟卡（WildCard / Dupay 等）如何防止因差几毛钱被拒付封卡？",
        answer = "1. 在「卡包」中将该卡设为「储值预付模式」，并填入当前卡内美元/港币余额与安全水位线；\n2. 在「设置 → 计费模拟」中开启 +1% 至 +2.5% 的「外币刷卡手续费模拟」；\n3. 系统在计算近期应扣总额与缺口差额时会自动把跨境货转损耗算进去，提前在首页聚光舞台给出精确补差建议。"
    ),
    FaqGuideItem(
        tag = "信用卡与花呗",
        question = "信用卡或花呗自动代扣卡为什么不会一直误报「余额不足」？",
        answer = "新建或编辑扣款账户时，将计费模式切换为「免充值自动代扣」。该模式下系统不再检查卡内储值余额，也不会报缺口红标，但仍会精准统计该卡未来 30 天待代扣总额与绑定项目。"
    ),
    FaqGuideItem(
        tag = "防免费试用反薅",
        question = "免费试用期订阅怎么防止忘记退订被直接扣走整年会员费？",
        answer = "添加订阅时将状态选为「免费试用」。只要设置里的「免费试用保底强提醒」处于开启状态，哪怕提醒天数误设为当天，系统也会强制至少提前 3 天将其置顶推上首页焦点舞台并发送高优通知；若已在平台取消续订，关闭「自动续订」即可归零转正金额。"
    ),
    FaqGuideItem(
        tag = "入账与顺延周期",
        question = "到了扣款日是自动扣减卡余额，还是需要手动点「记已付」？",
        answer = "两种方式皆可：若希望全自动流转，可在编辑订阅时打开「到期自动扣减余额」（或在设置中开启新建默认自动入账），到达扣款日即自动扣减对应储值卡余额、生成历史账单并推进至下一周期；若想核对银行实扣金额后再确认，保持关闭并在首页点「记已付」即可。"
    ),
    FaqGuideItem(
        tag = "后台通知送达",
        question = "手机锁屏后收不到到期或差额提醒通知怎么办？",
        answer = "在底部「设置」中找到「通知与到期提醒」，开启后台自动巡检并点「测试推送」。如果通知栏里有消息但没弹窗，请点「通知渠道」检查对应类别的悬浮通知。如果测试能收到，但上次周期巡检时间长期未更新，请检查系统应用详情中的自启动和后台省电限制。系统可能延后执行周期任务，返回应用时也会补查。"
    ),
    FaqGuideItem(
        tag = "换机无损迁移",
        question = "纯离线不联网，换新手机时怎么迁移所有订阅和自定义卡面？",
        answer = "前往「设置 → 本地数据金库」，点击「导出 JSON 备份」保存至手机文件或发送给新设备，在新手机安装后点击「覆盖恢复 JSON」即可 100% 无损还原全部订阅、自定义卡面色值、离线汇率与历史账单。"
    )
)

private data class ChangelogRelease(
    val version: String,
    val date: String,
    val isLatest: Boolean,
    val headline: String,
    val items: List<String>
)

private val AppReleaseHistory = listOf(
    ChangelogRelease(
        version = "v1.3.1",
        date = "2027-01-01",
        isLatest = true,
        headline = "修复当天自动入账时的提醒遗漏，新增后台通知测试",
        items = listOf(
            "自动入账前保留当天到期和试用转正信息，避免扣款日顺延后漏发提醒",
            "按订阅和账户分别去重，保存订阅或返回应用时补查提醒",
            "在设置中查看上次周期巡检时间，或安排一分钟后的通知测试并核对执行结果"
        )
    ),
    ChangelogRelease(
        version = "v1.3.0",
        date = "2026-12-22",
        isLatest = false,
        headline = "公开发行正式版：专属正式签名、清爽首装引导与开源商店合规纯净包",
        items = listOf(
            "切换至专属正式发布签名证书（支持 v1 / v2 / v3 全签名方案），移除构建加密依赖块以 100% 满足 F-Droid / IzzyOnDroid 纯净审计标准",
            "优化新用户首次安装体验：默认开启零预置干扰的清爽空白账本，并在首页空状态提供「一键载入示例账本」快速预览入口",
            "开启 R8 资源与代码瘦身优化，内置完整隐私安全声明，零 INTERNET 联网权限、零追踪 SDK"
        )
    ),
    ChangelogRelease(
        version = "v1.2.2",
        date = "2026-12-21",
        isLatest = false,
        headline = "免费试用与一键取消订阅增强、五栏导航居中及卡片圆角精修",
        items = listOf(
            "新增「已取消」订阅状态与一键「取消订阅 / 取消试用」操作：支持在编辑弹窗底栏、订阅目录筛选与首页免费试用聚光卡直接取消续订，自动归零后续花费预测与储值卡缺口",
            "调整底部五栏导航为「总览 · 卡包 · 订阅 · 预测 · 设置」，将高频核心「订阅」置于居中C位",
            "优化「汇率换算」连续输入实时折算体验，支持不收起键盘连续录入与一键清空重输",
            "全面移除双层卡片负间距咬合尖角，升级为无死角平滑圆角一体式与自然分卡布局"
        )
    ),
    ChangelogRelease(
        version = "v1.2.1",
        date = "2026-12-21",
        isLatest = false,
        headline = "输入法避让与编辑弹窗交互体验优化",
        items = listOf(
            "修复新建 / 编辑订阅与扣款账户弹窗中点击底部「备注」等输入框时被系统软键盘遮挡的问题，支持键盘弹起自动收缩可视高度并把焦点输入框滚入视野",
            "重构订阅与账户编辑弹窗为「固定标题栏 + 可滚表单 + 固定底栏保存按钮」，键盘开启时无需收起键盘即可直接点击保存",
            "优化订阅编辑弹窗「下次扣款」与「到期提醒」双栏等高对齐，消除「提前 5 天」换行问题，并同步适配夜间模式弹窗底色"
        )
    ),
    ChangelogRelease(
        version = "v1.2.0",
        date = "2026-12-21",
        isLatest = false,
        headline = "独立汇率换算器、全局日夜外观与完整设置中心",
        items = listOf(
            "新增独立「汇率换算」工具页：支持八币种双向实时换算、常见海外订阅档位一键试算、按周/月/季/年周期成本摊销与直建订阅闭环",
            "新增全局外观与字号引擎：支持白天 / 夜间 / 跟随系统三种模式切换，以及 90%–120% 四档字号实时缩放",
            "新增外币刷卡手续费 / 货转损耗模拟（0%–2.5%）与敏感账户余额隐私遮罩（••••）",
            "升级通知中心：支持储值卡差额、免费试用转正、常规续费三类提醒独立开关及系统通知渠道直达",
            "新增 Excel / WPS 直接可读的 UTF-8 BOM CSV 对账单导出，以及使用帮助、脱敏问题反馈、更新记录与关于应用页"
        )
    ),
    ChangelogRelease(
        version = "v1.1.0",
        date = "2026-12-20",
        isLatest = false,
        headline = "近景焦点舞台视觉重构与全量自定义卡包",
        items = listOf(
            "全应用升级「近景焦点舞台与叠层卡夹」设计体系，统一首页、订阅库、花费预测与卡包视觉秩序",
            "扣款账户支持全维度自定义：实时卡面预览、8 款预设专色 + 自定义 #RRGGBB 色值、专属机构副标题、卡尾号与右上角卡组织角标",
            "新增「免充值自动代扣（信用卡/花呗）」与「每卡独立预警窗口（7/14/30/60天）」双规则引擎"
        )
    ),
    ChangelogRelease(
        version = "v1.0.0",
        date = "2026-12-19",
        isLatest = false,
        headline = "离线隐私订阅管家首发版本",
        items = listOf(
            "支持周/月/季/半年/年/自定义天数多周期订阅管理与多币种自动折算",
            "上线储值账户余额差额诊断、免费试用转正预警与 6 个月现金流波峰预测",
            "内置 WorkManager 本地后台巡检与无损 JSON 备份导入导出，零 INTERNET 联网权限"
        )
    )
)

@Composable
private fun SubPageTopBar(
    title: String,
    badgeText: String? = null,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
                color = StagePureWhite,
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
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = StageInkPrimary,
                letterSpacing = (-0.4).sp
            )
        }

        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = StagePureWhite,
                shadowElevation = 0.dp
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StageInkSecondary,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}

/**
 * 1. 使用帮助与防踩坑指南子页
 */
@Composable
fun HelpGuideScreen(
    onBack: () -> Unit,
    onGoReportIssue: () -> Unit
) {
    var expandedIndex by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SubPageTopBar(
                title = "使用帮助",
                badgeText = "6 项核心指南",
                onBack = onBack
            )
        }

        // 顶部核心理念速览卡
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = PocketLayeredBg,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "三步建立零断供订阅防线",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "① 先在「卡包」按储值预付或信用卡代扣建卡 → ② 添加订阅并绑定扣款卡 → ③ 首页焦点舞台自动提前拦截余额缺口与免费试用转正。",
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = Color.White.copy(alpha = 0.84f)
                    )
                }
            }
        }

        itemsIndexed(BuiltInFaqItems) { index, item ->
            val expanded = expandedIndex == index
            Surface(
                onClick = { expandedIndex = if (expanded) -1 else index },
                shape = RoundedCornerShape(22.dp),
                color = StagePureWhite,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StageSubtleFill
                        ) {
                            Text(
                                text = item.tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StageInkSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = StageInkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = item.question,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = StageInkPrimary
                    )

                    if (expanded) {
                        HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                        Text(
                            text = item.answer,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = StageInkSecondary
                        )
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StagePureWhite,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "遇到未涵盖的问题或有新想法？",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StageInkPrimary
                        )
                        Text(
                            text = "可生成脱敏环境快照一键反馈",
                            fontSize = 12.sp,
                            color = StageInkMuted
                        )
                    }
                    Surface(
                        onClick = onGoReportIssue,
                        shape = CircleShape,
                        color = StageAccentBg
                    ) {
                        Text(
                            text = "报告问题 →",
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
}

/**
 * 2. 报告问题与脱敏诊断反馈子页
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportIssueScreen(
    uiState: AppUiState,
    onBack: () -> Unit,
    onEmitMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val issueTypes = listOf("功能异常", "汇率与金额", "通知未送达", "显示与字号", "新功能建议")
    var selectedType by rememberSaveable { mutableStateOf(issueTypes.first()) }
    var descriptionText by rememberSaveable { mutableStateOf("") }
    var attachDiagnostics by rememberSaveable { mutableStateOf(true) }

    val hasNotifPerm = remember(context) { NotificationHelper.hasNotificationPermission(context) }
    val settings = uiState.settings

    val diagnosticBlock = remember(settings, uiState.subscriptions.size, uiState.accounts.size, hasNotifPerm) {
        buildString {
            appendLine("--- 脱敏运行环境快照（不含金额与卡号） ---")
            appendLine("应用版本：计划订阅 v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
            appendLine("设备系统：Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("外观字号：${settings.themeMode.labelCn}模式 · 字号 ${(settings.fontScale * 100).toInt()}%")
            appendLine("通知状态：系统权限${if (hasNotifPerm) "已授权" else "未授权"} · 巡检开关${if (settings.notificationsEnabled) "开启" else "关闭"}")
            append("数据规模：${uiState.subscriptions.size} 项订阅 · ${uiState.accounts.size} 个账户 · 自定义汇率 ${settings.customRates.size} 项")
        }
    }

    val buildFullReport: () -> String = {
        buildString {
            appendLine("【计划订阅反馈】分类：$selectedType")
            appendLine()
            appendLine("问题描述：")
            appendLine(if (descriptionText.isBlank()) "（请在此补充具体现象或建议）" else descriptionText.trim())
            if (attachDiagnostics) {
                appendLine()
                append(diagnosticBlock)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas)
            .imePadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SubPageTopBar(
                title = "报告问题",
                badgeText = "零隐私泄露反馈",
                onBack = onBack
            )
        }

        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = StagePureWhite,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "反馈分类",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            issueTypes.forEach { type ->
                                val active = selectedType == type
                                Surface(
                                    onClick = { selectedType = type },
                                    shape = CircleShape,
                                    color = if (active) StageAccentBg else StageSubtleFill
                                ) {
                                    Text(
                                        text = type,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) StageAccentFg else StageInkSecondary,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)

                        Text(
                            text = "问题现象或改进建议",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = StageInkPrimary
                        )

                        OutlinedTextField(
                            value = descriptionText,
                            onValueChange = { descriptionText = it },
                            placeholder = {
                                Text(
                                    text = "请简述复现步骤、计算疑问或希望增加的功能细节……",
                                    fontSize = 13.sp,
                                    color = StageInkMuted
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "附带脱敏运行环境快照",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = StageInkPrimary
                                )
                                Text(
                                    text = "仅含机型、系统版本与设置状态，绝不含卡号与金额",
                                    fontSize = 12.sp,
                                    color = StageInkMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = attachDiagnostics,
                                onCheckedChange = { attachDiagnostics = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PocketNavyDeep,
                                    checkedBorderColor = PocketNavyDeep,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = StageSubtleFill,
                                    uncheckedBorderColor = StageHairline
                                )
                            )
                        }

                        if (attachDiagnostics) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StageInputWell,
                                border = BorderStroke(1.dp, StageHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = diagnosticBlock,
                                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                    fontSize = 11.sp,
                                    lineHeight = 17.sp,
                                    color = StageInkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)

                        Text(
                            text = "零联网权限 · 可一键复制反馈单或调起系统分享提交",
                            fontSize = 11.sp,
                            color = StageInkMuted,
                            maxLines = 1
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val report = buildFullReport()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("计划订阅问题反馈", report))
                                    onEmitMessage("已复制完整反馈单，可直接粘贴至社区或邮件")
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StageAccentBg,
                                    contentColor = StageAccentFg
                                ),
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("复制反馈单", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = {
                                    val report = buildFullReport()
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "【计划订阅 v${BuildConfig.VERSION_NAME} 反馈】$selectedType")
                                        putExtra(Intent.EXTRA_TEXT, report)
                                    }
                                    val chooser = Intent.createChooser(sendIntent, "选择发送反馈的应用").apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    runCatching { context.startActivity(chooser) }
                                        .onFailure { onEmitMessage("未找到可用的分享目标，请先点击左侧复制反馈单") }
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, StageHairline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = StageSubtleFill,
                                    contentColor = StageInkPrimary
                                ),
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("系统分享 / 邮件", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3. 版本更新记录子页
 */
@Composable
fun ChangelogScreen(
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SubPageTopBar(
                title = "更新记录",
                badgeText = "当前 v${BuildConfig.VERSION_NAME}",
                onBack = onBack
            )
        }

        itemsIndexed(AppReleaseHistory) { _, rel ->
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = rel.version,
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = StageInkPrimary
                            )
                            if (rel.isLatest) {
                                Surface(
                                    shape = CircleShape,
                                    color = HealthySoftBg
                                ) {
                                    Text(
                                        text = "当前版本",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HealthyGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = rel.date,
                            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            fontSize = 12.sp,
                            color = StageInkMuted
                        )
                    }

                    Text(
                        text = rel.headline,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = StageInkPrimary
                    )

                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)

                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        rel.items.forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StageInkMuted,
                                    modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                                )
                                Text(
                                    text = line,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    color = StageInkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. 关于计划订阅子页（含动态联网权限安全自检）
 */
@Composable
fun AboutAppScreen(
    onBack: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenReportIssue: () -> Unit
) {
    val context = LocalContext.current
    val requestsInternet = remember(context) {
        runCatching {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            }
            pkgInfo.requestedPermissions?.contains(Manifest.permission.INTERNET) == true
        }.getOrDefault(false)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StageMistCanvas),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SubPageTopBar(
                title = "关于应用",
                badgeText = "离线纯净版",
                onBack = onBack
            )
        }

        // 顶部清爽一体式应用铭牌卡（无重叠尖角）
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = PocketLayeredBg,
                            modifier = Modifier.size(60.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.30f),
                                    topLeft = Offset(w * 0.20f, h * 0.44f),
                                    size = Size(w * 0.60f, h * 0.34f),
                                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                                    style = Stroke(width = w * 0.045f)
                                )
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(w * 0.20f, h * 0.22f),
                                    size = Size(w * 0.60f, h * 0.34f),
                                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "计划订阅",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = StageInkPrimary,
                                    letterSpacing = (-0.5).sp
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = StageSubtleFill
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StageInkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "专注防断供与防反薅的离线订阅管家",
                                fontSize = 13.sp,
                                color = StageInkMuted
                            )
                            Text(
                                text = "包名 ${BuildConfig.APPLICATION_ID} · Build ${BuildConfig.VERSION_CODE}",
                                style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                                fontSize = 11.sp,
                                color = StageInkMuted
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (!requestsInternet) {
                                "实机校验通过：未声明 INTERNET 权限"
                            } else {
                                "本机运行环境"
                            },
                            fontSize = 12.sp,
                            color = StageInkSecondary
                        )
                        Surface(
                            onClick = onOpenChangelog,
                            shape = CircleShape,
                            color = StageSubtleFill
                        ) {
                            Text(
                                text = "更新记录 →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = StageInkPrimary,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 隐私与架构审计卡片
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
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "隐私安全与技术架构",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = StageInkPrimary
                    )

                    AboutFactRow("联网权限状态", if (!requestsInternet) "0 联网权限（纯本机离线）" else "受控模式", highlightGreen = !requestsInternet)
                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                    AboutFactRow("结构化存储", "Room SQLite 2.6 无损迁移")
                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                    AboutFactRow("后台到期巡检", "Jetpack WorkManager 定时引擎")
                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                    AboutFactRow("界面渲染引擎", "Jetpack Compose · 等宽数字排版")
                    HorizontalDivider(thickness = 1.dp, color = StageDividerSoft)
                    AboutFactRow("广告与遥测", "零广告 SDK · 零第三方埋点")
                }
            }
        }

        // 快捷操作行
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenChangelog,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StageAccentBg,
                        contentColor = StageAccentFg
                    ),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("查看版本更新记录", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenReportIssue,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, StageHairline),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("提交问题或建议", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = StageInkSecondary)
                }
            }
        }
    }
}

@Composable
private fun AboutFactRow(
    label: String,
    value: String,
    highlightGreen: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = StageInkMuted
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (highlightGreen) HealthyGreen else StageInkPrimary,
            textAlign = TextAlign.End
        )
    }
}
