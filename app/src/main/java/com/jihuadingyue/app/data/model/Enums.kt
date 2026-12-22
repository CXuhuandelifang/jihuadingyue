package com.jihuadingyue.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class CurrencyCode(
    val code: String,
    val symbol: String,
    val labelCn: String,
    val defaultRateToCny: Double
) {
    CNY("CNY", "¥", "人民币", 1.0),
    USD("USD", "$", "美元", 7.25),
    HKD("HKD", "HK$", "港币", 0.93),
    JPY("JPY", "JP¥", "日元", 0.048),
    EUR("EUR", "€", "欧元", 7.65),
    GBP("GBP", "£", "英镑", 9.15),
    TWD("TWD", "NT$", "新台币", 0.225),
    SGD("SGD", "S$", "新元", 5.40);

    companion object {
        fun fromCode(code: String): CurrencyCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CNY
    }
}

@Serializable
enum class BillingCycle(
    val labelCn: String,
    val shortUnit: String
) {
    WEEKLY("按周续费", "周"),
    MONTHLY("按月续费", "月"),
    QUARTERLY("按季续费", "季"),
    SEMI_ANNUAL("每半年", "半年"),
    YEARLY("按年续费", "年"),
    CUSTOM_DAYS("自定义天数", "天")
}

@Serializable
enum class SubscriptionCategory(
    val labelCn: String,
    val defaultEmoji: String,
    val colorHex: Long
) {
    AI_SAAS("AI 与效率", "🤖", 0xFF0E9F6E),
    ENTERTAINMENT("影音娱乐", "🎬", 0xFFE5484D),
    CLOUD_SERVER("云服务与存储", "☁️", 0xFF0284C7),
    GAMING("游戏与会员", "🎮", 0xFF4F46E5),
    LIFE_SHOPPING("生活与电商", "🛍️", 0xFFB45309),
    TELECOM_UTILITY("通信与网络", "📡", 0xFF0D9488),
    OTHER("其他服务", "📦", 0xFF475569)
}

@Serializable
enum class SubscriptionStatus(
    val labelCn: String
) {
    ACTIVE("生效中"),
    TRIAL("免费试用"),
    PAUSED("已暂停"),
    CANCELLED("已取消");

    val isInactive: Boolean
        get() = this == PAUSED || this == CANCELLED
}

@Serializable
enum class AccountType(
    val labelCn: String,
    val defaultBadge: String,
    val defaultEmoji: String
) {
    BANK_CARD("银行卡 / 信用卡", "CARD", "💳"),
    VIRTUAL_CARD("海外虚拟卡 / 储值卡", "VIRTUAL", "🌐"),
    DIGITAL_WALLET("电子钱包 / 小荷包", "WALLET", "👛"),
    PLATFORM_BALANCE("平台账户余额", "ACCOUNT", "🪙")
}

@Serializable
enum class AccountBalanceMode(
    val labelCn: String,
    val subtitleCn: String
) {
    PREPAID("储值 / 余额扣减", "实时跟踪可用余额，不足支付或低于安全线时告警"),
    CREDIT_AUTOPAY("信用卡 / 免充值代扣", "仅统计归集待扣账单金额，不触发余额缺口告警")
}
