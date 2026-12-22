package com.jihuadingyue.app.data.repository

import androidx.room.withTransaction
import com.jihuadingyue.app.data.local.AppDatabase
import com.jihuadingyue.app.data.local.BillingRecordEntity
import com.jihuadingyue.app.data.local.PaymentAccountEntity
import com.jihuadingyue.app.data.local.SubscriptionEntity
import com.jihuadingyue.app.data.model.AccountBalanceMode
import com.jihuadingyue.app.data.model.AccountType
import com.jihuadingyue.app.data.model.BillingCycle
import com.jihuadingyue.app.data.model.CurrencyCode
import com.jihuadingyue.app.data.model.SubscriptionCategory
import com.jihuadingyue.app.data.model.SubscriptionStatus
import com.jihuadingyue.app.data.preferences.UserPreferencesRepository
import com.jihuadingyue.app.domain.CurrencyRates
import com.jihuadingyue.app.domain.SubscriptionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val accounts: List<PaymentAccountEntity> = emptyList(),
    val subscriptions: List<SubscriptionEntity> = emptyList(),
    val billingRecords: List<BillingRecordEntity> = emptyList(),
    val customRates: Map<String, Double> = emptyMap(),
    val balanceLookaheadDays: Int = 14,
    val monthlyBudgetCapCny: Double = 300.0
)

class SubscriptionRepository(
    private val database: AppDatabase,
    private val preferences: UserPreferencesRepository
) {
    private val accountDao = database.paymentAccountDao()
    private val subscriptionDao = database.subscriptionDao()
    private val billingDao = database.billingRecordDao()

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val accountsFlow: Flow<List<PaymentAccountEntity>> = accountDao.observeAll()
    val subscriptionsFlow: Flow<List<SubscriptionEntity>> = subscriptionDao.observeAll()
    val billingRecordsFlow: Flow<List<BillingRecordEntity>> = billingDao.observeAll()
    val settingsFlow = preferences.settingsFlow

    suspend fun saveAccount(account: PaymentAccountEntity): Long {
        return accountDao.upsert(account.copy(updatedAtEpochMillis = System.currentTimeMillis()))
    }

    suspend fun deleteAccount(account: PaymentAccountEntity) {
        database.withTransaction {
            subscriptionDao.clearAccountReference(account.id)
            accountDao.delete(account)
        }
    }

    /**
     * 为账户充值或调整余额（delta > 0 为充值，delta < 0 为扣减）
     */
    suspend fun adjustAccountBalance(accountId: Long, deltaInAccountCurrency: Double) {
        val account = accountDao.getById(accountId) ?: return
        val newBalance = CurrencyRates.round2(account.balance + deltaInAccountCurrency)
        accountDao.update(
            account.copy(
                balance = newBalance,
                updatedAtEpochMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveSubscription(subscription: SubscriptionEntity): Long {
        return subscriptionDao.upsert(subscription)
    }

    suspend fun deleteSubscription(subscription: SubscriptionEntity) {
        subscriptionDao.delete(subscription)
    }

    suspend fun deleteBillingRecord(record: BillingRecordEntity) {
        billingDao.delete(record)
    }

    /**
     * 确认一笔订阅扣款入账：
     * 1. 生成历史账单流水 BillingRecordEntity（记录当时汇率折算的 CNY 与扣减账户金额）
     * 2. 若绑定了支付账户，自动按账户币种折算并扣减余额
     * 3. 若处于免费试用 (TRIAL) 且开启自动续订，转正为 ACTIVE 并推进至下一计费日；
     *    若未开启自动续订，则结算后将状态置为 PAUSED（不再续费）
     */
    suspend fun settleSubscriptionCharge(
        subscriptionId: Long,
        settlementDate: LocalDate = LocalDate.now()
    ): Boolean {
        val settings = preferences.getSnapshot()
        val rates = settings.toCurrencyRates()

        return database.withTransaction {
            val sub = subscriptionDao.getById(subscriptionId) ?: return@withTransaction false
            val account = sub.paymentAccountId?.let { accountDao.getById(it) }

            val amountCny = rates.toCny(sub.amount, sub.currency)
            val deductedInAccountCurrency = account?.let {
                rates.convert(sub.amount, sub.currency, it.currency)
            }

            if (account != null && deductedInAccountCurrency != null && account.balanceMode == AccountBalanceMode.PREPAID) {
                accountDao.update(
                    account.copy(
                        balance = CurrencyRates.round2(account.balance - deductedInAccountCurrency),
                        updatedAtEpochMillis = System.currentTimeMillis()
                    )
                )
            }

            val wasTrial = sub.status == SubscriptionStatus.TRIAL
            val dueDate = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
            val recordEpochDay = if (dueDate.isBefore(settlementDate)) {
                dueDate.toEpochDay()
            } else {
                settlementDate.toEpochDay()
            }

            billingDao.insert(
                BillingRecordEntity(
                    subscriptionId = sub.id,
                    subscriptionName = sub.name,
                    category = sub.category,
                    iconEmoji = sub.iconEmoji,
                    originalAmount = sub.amount,
                    originalCurrency = sub.currency,
                    amountCny = amountCny,
                    accountDeductedAmount = deductedInAccountCurrency,
                    paymentAccountId = account?.id,
                    paymentAccountName = account?.displayTitle,
                    billingEpochDay = recordEpochDay,
                    wasTrialConversion = wasTrial,
                    note = if (wasTrial) "免费试用期满转正扣款" else "${sub.billingCycle.labelCn}自动扣款"
                )
            )

            val baseNext = SubscriptionEngine.advanceOneCycle(
                dueDate,
                sub.billingCycle,
                sub.customCycleDays
            )
            val newStatus = when {
                !sub.autoRenew -> SubscriptionStatus.CANCELLED
                wasTrial -> SubscriptionStatus.ACTIVE
                else -> sub.status
            }

            subscriptionDao.update(
                sub.copy(
                    nextBillingEpochDay = baseNext.toEpochDay(),
                    status = newStatus
                )
            )
            true
        }
    }

    /**
     * 自动处理开启了「到期自动入账扣减余额 (autoDeductOnDue)」且已到达扣款日的订阅
     */
    suspend fun processAutoDeductions(today: LocalDate = LocalDate.now()): Int {
        val allSubs = subscriptionDao.getAll()
        var settledCount = 0
        for (sub in allSubs) {
            if (sub.status.isInactive) continue
            if (!sub.autoRenew || !sub.autoDeductOnDue) continue

            var current = subscriptionDao.getById(sub.id) ?: continue
            var guard = 0
            while (
                !current.status.isInactive &&
                current.autoRenew &&
                current.autoDeductOnDue &&
                current.nextBillingEpochDay <= today.toEpochDay() &&
                guard < 24
            ) {
                settleSubscriptionCharge(current.id, LocalDate.ofEpochDay(current.nextBillingEpochDay))
                settledCount++
                guard++
                current = subscriptionDao.getById(sub.id) ?: break
            }
        }
        return settledCount
    }

    /**
     * 首次启动初始化一套贴近真实场景的演示数据（含外币虚拟卡余额不足告警、免费试用即将转正、常规续费与历史账单）
     */
    suspend fun ensureDemoSeededIfFirstLaunch(today: LocalDate = LocalDate.now()) {
        val settings = preferences.getSnapshot()
        if (settings.demoSeeded) return
        val existingSubs = subscriptionDao.getAll()
        val existingAccounts = accountDao.getAll()
        if (existingSubs.isEmpty() && existingAccounts.isEmpty()) {
            seedShowcaseData(today)
        }
        preferences.markDemoSeeded()
    }

    suspend fun seedShowcaseData(today: LocalDate = LocalDate.now()) {
        database.withTransaction {
            billingDao.deleteAll()
            subscriptionDao.deleteAll()
            accountDao.deleteAll()

            val virtualCardId = accountDao.upsert(
                PaymentAccountEntity(
                    name = "美区虚拟卡",
                    type = AccountType.VIRTUAL_CARD,
                    customTypeLabel = "WildCard 美元卡",
                    cardIdentifier = "4092",
                    badgeText = "VISA",
                    balanceMode = AccountBalanceMode.PREPAID,
                    currency = CurrencyCode.USD,
                    balance = 16.50,
                    lowBalanceThreshold = 25.0,
                    alertEnabled = true,
                    customLookaheadDays = 14,
                    colorHex = 0xFF0F2342,
                    note = "海外 AI 与流媒体专卡，建议保持 $25 以上防止拒付封号"
                )
            )

            val alipayWalletId = accountDao.upsert(
                PaymentAccountEntity(
                    name = "支付宝 · 订阅小荷包",
                    type = AccountType.DIGITAL_WALLET,
                    customTypeLabel = "自动扣款专户",
                    cardIdentifier = "专享",
                    badgeText = "ALIPAY",
                    balanceMode = AccountBalanceMode.PREPAID,
                    currency = CurrencyCode.CNY,
                    balance = 92.00,
                    lowBalanceThreshold = 80.0,
                    alertEnabled = true,
                    customLookaheadDays = 14,
                    colorHex = 0xFF133A36,
                    note = "国内影音与生活会员自动扣款隔离资金池"
                )
            )

            val appleIdBalanceId = accountDao.upsert(
                PaymentAccountEntity(
                    name = "Apple ID 国区余额",
                    type = AccountType.PLATFORM_BALANCE,
                    customTypeLabel = "App Store 储值",
                    cardIdentifier = "CN",
                    badgeText = "APPLE",
                    balanceMode = AccountBalanceMode.PREPAID,
                    currency = CurrencyCode.CNY,
                    balance = 168.00,
                    lowBalanceThreshold = 50.0,
                    alertEnabled = true,
                    customLookaheadDays = 30,
                    colorHex = 0xFF1A2230,
                    note = "充值卡 9 折囤入"
                )
            )

            val chatgptId = subscriptionDao.upsert(
                SubscriptionEntity(
                    name = "ChatGPT Plus",
                    category = SubscriptionCategory.AI_SAAS,
                    iconEmoji = "🤖",
                    amount = 20.0,
                    currency = CurrencyCode.USD,
                    billingCycle = BillingCycle.MONTHLY,
                    nextBillingEpochDay = today.plusDays(2).toEpochDay(),
                    status = SubscriptionStatus.ACTIVE,
                    autoRenew = true,
                    remindDaysBefore = 5,
                    autoDeductOnDue = false,
                    paymentAccountId = virtualCardId,
                    notes = "主力 AI 助手，绑定美区虚拟卡"
                )
            )

            subscriptionDao.upsert(
                SubscriptionEntity(
                    name = "Apple Music 免费试用",
                    category = SubscriptionCategory.ENTERTAINMENT,
                    iconEmoji = "🎵",
                    amount = 11.0,
                    currency = CurrencyCode.CNY,
                    billingCycle = BillingCycle.MONTHLY,
                    nextBillingEpochDay = today.plusDays(3).toEpochDay(),
                    status = SubscriptionStatus.TRIAL,
                    autoRenew = true,
                    remindDaysBefore = 5,
                    autoDeductOnDue = false,
                    paymentAccountId = appleIdBalanceId,
                    notes = "新设备赠送 3 个月试用，若不常听记得在转正前取消"
                )
            )

            val icloudId = subscriptionDao.upsert(
                SubscriptionEntity(
                    name = "iCloud+ 200GB 家庭共享",
                    category = SubscriptionCategory.CLOUD_SERVER,
                    iconEmoji = "☁️",
                    amount = 21.0,
                    currency = CurrencyCode.CNY,
                    billingCycle = BillingCycle.MONTHLY,
                    nextBillingEpochDay = today.plusDays(5).toEpochDay(),
                    status = SubscriptionStatus.ACTIVE,
                    autoRenew = true,
                    remindDaysBefore = 3,
                    autoDeductOnDue = true,
                    paymentAccountId = appleIdBalanceId,
                    notes = "相册与整机自动备份"
                )
            )

            subscriptionDao.upsert(
                SubscriptionEntity(
                    name = "Bilibili 大会员",
                    category = SubscriptionCategory.ENTERTAINMENT,
                    iconEmoji = "📺",
                    amount = 25.0,
                    currency = CurrencyCode.CNY,
                    billingCycle = BillingCycle.MONTHLY,
                    nextBillingEpochDay = today.plusDays(9).toEpochDay(),
                    status = SubscriptionStatus.ACTIVE,
                    autoRenew = true,
                    remindDaysBefore = 3,
                    autoDeductOnDue = false,
                    paymentAccountId = alipayWalletId,
                    notes = "连续包月优惠价"
                )
            )

            subscriptionDao.upsert(
                SubscriptionEntity(
                    name = "YouTube Premium (港区)",
                    category = SubscriptionCategory.ENTERTAINMENT,
                    iconEmoji = "▶️",
                    amount = 78.0,
                    currency = CurrencyCode.HKD,
                    billingCycle = BillingCycle.MONTHLY,
                    nextBillingEpochDay = today.plusDays(18).toEpochDay(),
                    status = SubscriptionStatus.ACTIVE,
                    autoRenew = true,
                    remindDaysBefore = 3,
                    autoDeductOnDue = false,
                    paymentAccountId = virtualCardId,
                    notes = "含 YouTube Music 免广告"
                )
            )

            subscriptionDao.upsert(
                SubscriptionEntity(
                    name = "京东 PLUS 联名年卡",
                    category = SubscriptionCategory.LIFE_SHOPPING,
                    iconEmoji = "🛍️",
                    amount = 99.0,
                    currency = CurrencyCode.CNY,
                    billingCycle = BillingCycle.YEARLY,
                    nextBillingEpochDay = today.plusMonths(2).toEpochDay(),
                    status = SubscriptionStatus.ACTIVE,
                    autoRenew = true,
                    remindDaysBefore = 7,
                    autoDeductOnDue = false,
                    paymentAccountId = alipayWalletId,
                    notes = "每年无限免邮与生活特权"
                )
            )

            // 预置两条本月/上月真实感历史扣款流水
            billingDao.insert(
                BillingRecordEntity(
                    subscriptionId = icloudId,
                    subscriptionName = "iCloud+ 200GB 家庭共享",
                    category = SubscriptionCategory.CLOUD_SERVER,
                    iconEmoji = "☁️",
                    originalAmount = 21.0,
                    originalCurrency = CurrencyCode.CNY,
                    amountCny = 21.0,
                    accountDeductedAmount = 21.0,
                    paymentAccountId = appleIdBalanceId,
                    paymentAccountName = "Apple ID 国区余额",
                    billingEpochDay = today.withDayOfMonth(1).toEpochDay(),
                    note = "按月续费自动扣款"
                )
            )

            billingDao.insert(
                BillingRecordEntity(
                    subscriptionId = chatgptId,
                    subscriptionName = "ChatGPT Plus",
                    category = SubscriptionCategory.AI_SAAS,
                    iconEmoji = "🤖",
                    originalAmount = 20.0,
                    originalCurrency = CurrencyCode.USD,
                    amountCny = 145.0,
                    accountDeductedAmount = 20.0,
                    paymentAccountId = virtualCardId,
                    paymentAccountName = "美区虚拟卡 (尾号 4092)",
                    billingEpochDay = today.minusMonths(1).plusDays(2).toEpochDay(),
                    note = "按月续费自动扣款"
                )
            )
        }
    }

    suspend fun exportBackupJson(): String {
        val settings = preferences.getSnapshot()
        val payload = BackupPayload(
            schemaVersion = 1,
            exportedAtEpochMillis = System.currentTimeMillis(),
            accounts = accountDao.getAll(),
            subscriptions = subscriptionDao.getAll(),
            billingRecords = billingDao.getAll(),
            customRates = settings.customRates,
            balanceLookaheadDays = settings.balanceLookaheadDays,
            monthlyBudgetCapCny = settings.monthlyBudgetCapCny
        )
        return backupJson.encodeToString(payload)
    }

    /**
     * 导入 JSON 备份：
     * - replaceExisting = true：清空当前本地库后原样无损恢复所有账户、订阅、历史账单与配置
     * - replaceExisting = false：保留当前数据并安全重映射 ID 合并导入
     */
    suspend fun importBackupJson(rawJson: String, replaceExisting: Boolean = true): BackupPayload {
        val payload = backupJson.decodeFromString<BackupPayload>(rawJson)
        database.withTransaction {
            if (replaceExisting) {
                billingDao.deleteAll()
                subscriptionDao.deleteAll()
                accountDao.deleteAll()

                accountDao.insertAll(payload.accounts)
                subscriptionDao.insertAll(payload.subscriptions)
                billingDao.insertAll(payload.billingRecords)
            } else {
                val accountIdMap = mutableMapOf<Long, Long>()
                for (acc in payload.accounts) {
                    val newId = accountDao.upsert(acc.copy(id = 0))
                    accountIdMap[acc.id] = newId
                }
                val subIdMap = mutableMapOf<Long, Long>()
                for (sub in payload.subscriptions) {
                    val mappedAcct = sub.paymentAccountId?.let { accountIdMap[it] }
                    val newSubId = subscriptionDao.upsert(
                        sub.copy(id = 0, paymentAccountId = mappedAcct)
                    )
                    subIdMap[sub.id] = newSubId
                }
                for (rec in payload.billingRecords) {
                    billingDao.insert(
                        rec.copy(
                            id = 0,
                            subscriptionId = rec.subscriptionId?.let { subIdMap[it] },
                            paymentAccountId = rec.paymentAccountId?.let { accountIdMap[it] }
                        )
                    )
                }
            }
        }
        if (payload.customRates.isNotEmpty() || replaceExisting) {
            preferences.replaceCustomRates(payload.customRates)
        }
        preferences.setBalanceLookaheadDays(payload.balanceLookaheadDays)
        preferences.setMonthlyBudgetCapCny(payload.monthlyBudgetCapCny)
        preferences.markDemoSeeded()
        return payload
    }

    suspend fun clearAllData() {
        database.withTransaction {
            billingDao.deleteAll()
            subscriptionDao.deleteAll()
            accountDao.deleteAll()
        }
        preferences.markDemoSeeded()
    }

    /**
     * 导出可直接用 Excel / WPS 打开的 UTF-8 BOM CSV 订阅与折算成本报表
     */
    suspend fun exportSubscriptionsCsv(): String {
        val settings = preferences.getSnapshot()
        val rates = settings.toCurrencyRates()
        val accounts = accountDao.getAll().associateBy { it.id }
        val subs = subscriptionDao.getAll()

        val sb = StringBuilder("\uFEFF")
        sb.appendLine("订阅名称,状态,分类,原币种金额,币种,计费周期,下次扣款日,折算月均(CNY),折算全年(CNY),绑定扣款账户,自动续订,备注")
        for (sub in subs) {
            val dueDate = LocalDate.ofEpochDay(sub.nextBillingEpochDay)
            val mCny = SubscriptionEngine.monthlyEquivalentCny(sub, rates)
            val yCny = SubscriptionEngine.yearlyEquivalentCny(sub, rates)
            val acctTitle = sub.paymentAccountId?.let { accounts[it]?.displayTitle } ?: "未绑定"
            val cycleStr = if (sub.billingCycle == BillingCycle.CUSTOM_DAYS) {
                "每${sub.customCycleDays}天"
            } else {
                sub.billingCycle.labelCn
            }
            sb.appendLine(
                listOf(
                    escapeCsv(sub.name),
                    sub.status.labelCn,
                    sub.category.labelCn,
                    sub.amount.toString(),
                    sub.currency.code,
                    cycleStr,
                    dueDate.toString(),
                    String.format("%.2f", mCny),
                    String.format("%.2f", yCny),
                    escapeCsv(acctTitle),
                    if (sub.autoRenew) "是" else "否",
                    escapeCsv(sub.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\"", "\"\"")
        return if (cleaned.contains(",") || cleaned.contains("\n") || cleaned.contains("\"")) {
            "\"$cleaned\""
        } else {
            cleaned
        }
    }
}
