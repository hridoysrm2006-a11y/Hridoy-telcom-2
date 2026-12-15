package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CustomerEntity::class,
        AdminAccountEntity::class,
        QuickServiceEntity::class,
        MemoEntity::class,
        MemoItemEntity::class,
        MemoHistoryEntity::class,
        PaymentEntity::class,
        PaymentAllocationEntity::class,
        PaymentRequestEntity::class,
        MonthlyArchiveEntity::class,
        SupportTicketEntity::class,
        SupportMessageEntity::class,
        LoyaltyTransactionEntity::class,
        FridayWinnerEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        ShopSettingsEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun adminDao(): AdminDao
    abstract fun quickServiceDao(): QuickServiceDao
    abstract fun memoDao(): MemoDao
    abstract fun paymentDao(): PaymentDao
    abstract fun accountingAndSupportDao(): AccountingAndSupportDao
    abstract fun engagementAndAuditDao(): EngagementAndAuditDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hridoy_telecom_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
