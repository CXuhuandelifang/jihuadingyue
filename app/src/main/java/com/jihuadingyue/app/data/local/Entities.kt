package com.jihuadingyue.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.AccountType
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionCategory
import com.jihuadingyue.app.data.model.SubscriptionStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "payment_accounts")
data class PaymentAccountEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: AccountType = AccountType.BANK_CARD,
    val customTypeLabel: String = "",
    val cardIdentifier: String = "",
    val badgeText: String = "",
    val balanceMode: AccountBalanceMode = AccountBalanceMode.PREPAID,
    val currency: CurrencyCode = CurrencyCode.CNY,
    val balance: Double = 0.0,
    val lowBalanceThreshold: Double = 50.0,
    val alertEnabled: Boolean = true,
    val customLookaheadDays: Int = 0,
    val colorHex: Long = 0xFF0F2342,
    val note: String = "",
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
) {
    /**
     * 组合展示名称与自定义尾号/账号标识（避免重复拼接）
     */
    val displayTitle: String
        get() {
            val cleanId = cardIdentifier.trim()
            if (cleanId.isEmpty() || name.contains(cleanId)) return name
            val isDigitsOnly = cleanId.all { it.isDigit() } && cleanId.length in 3..6
            return if (isDigitsOnly) "$name •• $cleanId" else "$name · $cleanId"
        }

    val displayTypeLabel: String
        get() = customTypeLabel.trim().ifEmpty { type.labelCn }

    val displayBadge: String
        get() = badgeText.trim().ifEmpty { type.defaultBadge }
}

@Serializable
@Entity(
    tableName = "subscriptions",
    indices = [
        Index(value = ["paymentAccountId"]),
        Index(value = ["nextBillingEpochDay"])
    ]
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val iconEmoji: String = "📦",
    val amount: Double,
    val currency: CurrencyCode = CurrencyCode.CNY,
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val customCycleDays: Int = 30,
    val nextBillingEpochDay: Long,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val autoRenew: Boolean = true,
    val remindDaysBefore: Int = 3,
    val autoDeductOnDue: Boolean = false,
    val paymentAccountId: Long? = null,
    val notes: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "billing_records",
    indices = [
        Index(value = ["billingEpochDay"]),
        Index(value = ["subscriptionId"])
    ]
)
data class BillingRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subscriptionId: Long? = null,
    val subscriptionName: String,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val iconEmoji: String = "🧾",
    val originalAmount: Double,
    val originalCurrency: CurrencyCode = CurrencyCode.CNY,
    val amountCny: Double,
    val accountDeductedAmount: Double? = null,
    val paymentAccountId: Long? = null,
    val paymentAccountName: String? = null,
    val billingEpochDay: Long,
    val wasTrialConversion: Boolean = false,
    val note: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

class RoomConverters {
    @TypeConverter
    fun fromCurrency(value: CurrencyCode): String = value.name

    @TypeConverter
    fun toCurrency(value: String): CurrencyCode =
        runCatching { CurrencyCode.valueOf(value) }.getOrDefault(CurrencyCode.CNY)

    @TypeConverter
    fun fromCycle(value: BillingCycle): String = value.name

    @TypeConverter
    fun toCycle(value: String): BillingCycle =
        runCatching { BillingCycle.valueOf(value) }.getOrDefault(BillingCycle.MONTHLY)

    @TypeConverter
    fun fromCategory(value: SubscriptionCategory): String = value.name

    @TypeConverter
    fun toCategory(value: String): SubscriptionCategory =
        runCatching { SubscriptionCategory.valueOf(value) }.getOrDefault(SubscriptionCategory.OTHER)

    @TypeConverter
    fun fromStatus(value: SubscriptionStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): SubscriptionStatus =
        runCatching { SubscriptionStatus.valueOf(value) }.getOrDefault(SubscriptionStatus.ACTIVE)

    @TypeConverter
    fun fromAccountType(value: AccountType): String = value.name

    @TypeConverter
    fun toAccountType(value: String): AccountType =
        runCatching { AccountType.valueOf(value) }.getOrDefault(AccountType.BANK_CARD)

    @TypeConverter
    fun fromAccountBalanceMode(value: AccountBalanceMode): String = value.name

    @TypeConverter
    fun toAccountBalanceMode(value: String): AccountBalanceMode =
        runCatching { AccountBalanceMode.valueOf(value) }.getOrDefault(AccountBalanceMode.PREPAID)
}
