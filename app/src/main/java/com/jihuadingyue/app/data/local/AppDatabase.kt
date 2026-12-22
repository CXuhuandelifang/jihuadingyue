package com.jihuadingyue.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentAccountDao {
    @Query("SELECT * FROM payment_accounts ORDER BY id ASC")
    fun observeAll(): Flow<List<PaymentAccountEntity>>

    @Query("SELECT * FROM payment_accounts ORDER BY id ASC")
    suspend fun getAll(): List<PaymentAccountEntity>

    @Query("SELECT * FROM payment_accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PaymentAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: PaymentAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<PaymentAccountEntity>)

    @Update
    suspend fun update(account: PaymentAccountEntity)

    @Delete
    suspend fun delete(account: PaymentAccountEntity)

    @Query("DELETE FROM payment_accounts")
    suspend fun deleteAll()
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY nextBillingEpochDay ASC, id ASC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY nextBillingEpochDay ASC, id ASC")
    suspend fun getAll(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subscription: SubscriptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subscriptions: List<SubscriptionEntity>)

    @Update
    suspend fun update(subscription: SubscriptionEntity)

    @Delete
    suspend fun delete(subscription: SubscriptionEntity)

    @Query("UPDATE subscriptions SET paymentAccountId = NULL WHERE paymentAccountId = :accountId")
    suspend fun clearAccountReference(accountId: Long)

    @Query("DELETE FROM subscriptions")
    suspend fun deleteAll()
}

@Dao
interface BillingRecordDao {
    @Query("SELECT * FROM billing_records ORDER BY billingEpochDay DESC, createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<BillingRecordEntity>>

    @Query("SELECT * FROM billing_records ORDER BY billingEpochDay DESC, createdAtEpochMillis DESC")
    suspend fun getAll(): List<BillingRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: BillingRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<BillingRecordEntity>)

    @Delete
    suspend fun delete(record: BillingRecordEntity)

    @Query("DELETE FROM billing_records")
    suspend fun deleteAll()
}

@Database(
    entities = [
        PaymentAccountEntity::class,
        SubscriptionEntity::class,
        BillingRecordEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun paymentAccountDao(): PaymentAccountDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun billingRecordDao(): BillingRecordDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE payment_accounts ADD COLUMN customTypeLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payment_accounts ADD COLUMN cardIdentifier TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payment_accounts ADD COLUMN badgeText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE payment_accounts ADD COLUMN balanceMode TEXT NOT NULL DEFAULT 'PREPAID'")
                db.execSQL("ALTER TABLE payment_accounts ADD COLUMN alertEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE payment_accounts ADD COLUMN customLookaheadDays INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "jihuadingyue.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
