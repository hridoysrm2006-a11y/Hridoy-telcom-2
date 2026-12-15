package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuickServiceDao {
    @Query("SELECT * FROM services ORDER BY isActive DESC, name ASC")
    fun observeAll(): Flow<List<QuickServiceEntity>>

    @Query("SELECT * FROM services")
    suspend fun getAll(): List<QuickServiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(service: QuickServiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(services: List<QuickServiceEntity>)
}

@Dao
interface MemoDao {
    @Query("SELECT * FROM memos ORDER BY createdAtMillis DESC, memoNumber DESC")
    fun observeAll(): Flow<List<MemoEntity>>

    @Query("SELECT * FROM memos WHERE customerId = :customerId ORDER BY createdAtMillis DESC, memoNumber DESC")
    fun observeForCustomer(customerId: String): Flow<List<MemoEntity>>

    @Query("SELECT * FROM memos WHERE internalId = :internalId LIMIT 1")
    suspend fun getById(internalId: String): MemoEntity?

    @Query("SELECT * FROM memos")
    suspend fun getAll(): List<MemoEntity>

    @Query("SELECT * FROM memos WHERE customerId = :customerId ORDER BY createdAtMillis ASC, memoNumber ASC")
    suspend fun getForCustomerAsc(customerId: String): List<MemoEntity>

    @Query("SELECT MAX(CAST(memoNumber AS INTEGER)) FROM memos")
    suspend fun getMaxMemoNumberInt(): Int?

    @Query("SELECT * FROM memo_items WHERE memoInternalId = :memoInternalId")
    suspend fun getItemsForMemo(memoInternalId: String): List<MemoItemEntity>

    @Query("SELECT * FROM memo_items")
    fun observeAllItems(): Flow<List<MemoItemEntity>>

    @Query("SELECT * FROM memo_items")
    suspend fun getAllItems(): List<MemoItemEntity>

    @Query("SELECT * FROM memo_history WHERE memoInternalId = :memoInternalId ORDER BY createdAtMillis DESC")
    fun observeHistoryForMemo(memoInternalId: String): Flow<List<MemoHistoryEntity>>

    @Query("SELECT * FROM memo_history")
    suspend fun getAllHistory(): List<MemoHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMemoIgnore(memo: MemoEntity): Long

    @Update
    suspend fun updateMemo(memo: MemoEntity)

    @Transaction
    suspend fun upsertMemo(memo: MemoEntity) {
        if (insertMemoIgnore(memo) == -1L) {
            updateMemo(memo)
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<MemoItemEntity>)

    @Query("DELETE FROM memo_items WHERE memoInternalId = :memoInternalId")
    suspend fun deleteItemsForMemo(memoInternalId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: MemoHistoryEntity)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY createdAtMillis DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE customerId = :customerId ORDER BY createdAtMillis DESC")
    fun observePaymentsForCustomer(customerId: String): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments")
    suspend fun getAllPayments(): List<PaymentEntity>

    @Query("SELECT * FROM payment_allocations ORDER BY createdAtMillis DESC")
    fun observeAllAllocations(): Flow<List<PaymentAllocationEntity>>

    @Query("SELECT * FROM payment_allocations")
    suspend fun getAllAllocations(): List<PaymentAllocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllocations(allocations: List<PaymentAllocationEntity>)

    @Query("SELECT * FROM payment_requests ORDER BY createdAtMillis DESC")
    fun observeAllRequests(): Flow<List<PaymentRequestEntity>>

    @Query("SELECT * FROM payment_requests WHERE customerId = :customerId ORDER BY createdAtMillis DESC")
    fun observeRequestsForCustomer(customerId: String): Flow<List<PaymentRequestEntity>>

    @Query("SELECT * FROM payment_requests WHERE id = :id LIMIT 1")
    suspend fun getRequestById(id: String): PaymentRequestEntity?

    @Query("SELECT * FROM payment_requests")
    suspend fun getAllRequests(): List<PaymentRequestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRequest(request: PaymentRequestEntity)
}

@Dao
interface AccountingAndSupportDao {
    @Query("SELECT * FROM monthly_archives ORDER BY yearMonth DESC")
    fun observeArchives(): Flow<List<MonthlyArchiveEntity>>

    @Query("SELECT * FROM monthly_archives WHERE yearMonth = :yearMonth LIMIT 1")
    suspend fun getArchiveByMonth(yearMonth: String): MonthlyArchiveEntity?

    @Query("SELECT * FROM monthly_archives")
    suspend fun getAllArchives(): List<MonthlyArchiveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArchive(archive: MonthlyArchiveEntity)

    @Query("SELECT * FROM support_tickets ORDER BY updatedAtMillis DESC")
    fun observeAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE customerId = :customerId ORDER BY updatedAtMillis DESC")
    fun observeTicketsForCustomer(customerId: String): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE id = :id LIMIT 1")
    suspend fun getTicketById(id: String): SupportTicketEntity?

    @Query("SELECT * FROM support_tickets")
    suspend fun getAllTickets(): List<SupportTicketEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTicketIgnore(ticket: SupportTicketEntity): Long

    @Update
    suspend fun updateTicket(ticket: SupportTicketEntity)

    @Transaction
    suspend fun upsertTicket(ticket: SupportTicketEntity) {
        if (insertTicketIgnore(ticket) == -1L) {
            updateTicket(ticket)
        }
    }

    @Query("SELECT * FROM support_messages ORDER BY createdAtMillis ASC")
    fun observeAllMessages(): Flow<List<SupportMessageEntity>>

    @Query("SELECT * FROM support_messages")
    suspend fun getAllMessages(): List<SupportMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: SupportMessageEntity)
}

@Dao
interface EngagementAndAuditDao {
    @Query("SELECT * FROM loyalty_transactions ORDER BY createdAtMillis DESC")
    fun observeAllLoyalty(): Flow<List<LoyaltyTransactionEntity>>

    @Query("SELECT * FROM loyalty_transactions WHERE customerId = :customerId ORDER BY createdAtMillis DESC")
    fun observeLoyaltyForCustomer(customerId: String): Flow<List<LoyaltyTransactionEntity>>

    @Query("SELECT * FROM loyalty_transactions WHERE customerId = :customerId")
    suspend fun getLoyaltyForCustomer(customerId: String): List<LoyaltyTransactionEntity>

    @Query("SELECT * FROM loyalty_transactions")
    suspend fun getAllLoyalty(): List<LoyaltyTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoyalty(tx: LoyaltyTransactionEntity)

    @Query("SELECT * FROM friday_winners ORDER BY fridayDateKey DESC")
    fun observeFridayWinners(): Flow<List<FridayWinnerEntity>>

    @Query("SELECT * FROM friday_winners WHERE fridayDateKey = :dateKey LIMIT 1")
    suspend fun getWinnerForDate(dateKey: String): FridayWinnerEntity?

    @Query("SELECT * FROM friday_winners")
    suspend fun getAllFridayWinners(): List<FridayWinnerEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFridayWinner(winner: FridayWinnerEntity): Long

    @Update
    suspend fun updateFridayWinner(winner: FridayWinnerEntity)

    @Query("SELECT * FROM notifications WHERE recipientRole = 'ADMIN' ORDER BY createdAtMillis DESC")
    fun observeAdminNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE recipientRole = 'CUSTOMER' AND (recipientCustomerId IS NULL OR recipientCustomerId = :customerId) ORDER BY createdAtMillis DESC")
    fun observeCustomerNotifications(customerId: String): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE recipientRole = :role AND (:customerId IS NULL OR recipientCustomerId IS NULL OR recipientCustomerId = :customerId)")
    suspend fun markAllRead(role: String, customerId: String?)

    @Query("SELECT * FROM notifications")
    suspend fun getAllNotifications(): List<NotificationEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("SELECT * FROM audit_logs ORDER BY createdAtMillis DESC")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogs(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<ShopSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): ShopSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: ShopSettingsEntity)
}
