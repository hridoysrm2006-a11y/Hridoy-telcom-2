package com.example.domain.repository

import com.example.domain.model.AppNotification
import com.example.domain.model.AuditLogRecord
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.LoyaltyTxRecord
import com.example.domain.model.MemoHistoryEntry
import com.example.domain.model.MemoRecord
import com.example.domain.model.MonthlySummaryReport
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.QuickService
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportStatus
import com.example.domain.model.SupportTicketRecord
import kotlinx.coroutines.flow.Flow

data class MemoLineDraft(
    val serviceId: String?,
    val serviceName: String,
    val unit: String,
    val quantity: Int,
    val unitRate: Double
)

data class CreateMemoInput(
    val customerId: String,
    val lines: List<MemoLineDraft>,
    val manualDiscount: Double = 0.0,
    val applyFridayDiscount: Boolean = false,
    val loyaltyPointsToRedeem: Int = 0,
    val initialPaidAmount: Double = 0.0,
    val initialPaymentMethod: PaymentMethod = PaymentMethod.CASH,
    val notes: String? = null
)

data class SyncStatusInfo(
    val isSupabaseConfigured: Boolean,
    val lastSyncedMillis: Long?,
    val message: String
)

interface ShopRepository {
    val services: Flow<List<QuickService>>
    val memos: Flow<List<MemoRecord>>
    val payments: Flow<List<PaymentRecord>>
    val paymentRequests: Flow<List<PaymentRequestRecord>>
    val supportTickets: Flow<List<SupportTicketRecord>>
    val loyaltyTransactions: Flow<List<LoyaltyTxRecord>>
    val fridayWinners: Flow<List<FridayWinnerRecord>>
    val adminNotifications: Flow<List<AppNotification>>
    val auditLogs: Flow<List<AuditLogRecord>>
    val settings: Flow<ShopSettings>
    val monthlyArchives: Flow<List<MonthlySummaryReport>>

    fun observeCustomerMemos(customerId: String): Flow<List<MemoRecord>>
    fun observeCustomerPayments(customerId: String): Flow<List<PaymentRecord>>
    fun observeCustomerPaymentRequests(customerId: String): Flow<List<PaymentRequestRecord>>
    fun observeCustomerTickets(customerId: String): Flow<List<SupportTicketRecord>>
    fun observeCustomerLoyalty(customerId: String): Flow<List<LoyaltyTxRecord>>
    fun observeCustomerNotifications(customerId: String): Flow<List<AppNotification>>
    fun observeMemoHistory(memoInternalId: String): Flow<List<MemoHistoryEntry>>

    suspend fun ensureDefaultsInitialized()

    // Quick Services
    suspend fun saveService(id: String?, name: String, unit: String, defaultPrice: Double, isActive: Boolean)
    suspend fun loadStandardTelecomServices()

    // Customers (Admin creation & profile edits)
    suspend fun adminCreateCustomer(request: RegistrationRequest, autoVerify: Boolean): Result<CustomerProfile>
    suspend fun adminUpdateCustomerInfo(
        customerId: String,
        fullName: String,
        address: String,
        companyName: String?,
        email: String?
    )
    suspend fun findCustomerByQrToken(qrToken: String): CustomerProfile?

    // Memos
    suspend fun createMemo(input: CreateMemoInput, actor: String): Result<MemoRecord>
    suspend fun editMemo(memoInternalId: String, input: CreateMemoInput, actor: String): Result<MemoRecord>
    suspend fun duplicateMemo(memoInternalId: String, actor: String): Result<MemoRecord>
    suspend fun cancelMemo(memoInternalId: String, reason: String, actor: String): Result<Unit>
    suspend fun recordMemoPrinted(memoInternalId: String, actor: String)

    // Payments & FIFO Allocation
    suspend fun recordPaymentFifo(
        customerId: String,
        amount: Double,
        method: PaymentMethod,
        transactionRef: String?,
        note: String?,
        isAdjustment: Boolean,
        actor: String
    ): Result<PaymentRecord>

    suspend fun submitPaymentRequest(
        customerId: String,
        amount: Double,
        method: PaymentMethod,
        transactionRef: String,
        screenshotUri: String?,
        note: String?
    ): Result<Unit>

    suspend fun approvePaymentRequest(requestId: String, actor: String): Result<Unit>
    suspend fun rejectPaymentRequest(requestId: String, reason: String, actor: String): Result<Unit>

    // Monthly Accounting & Carry-Forward
    suspend fun approveCarryForward(yearMonth: String, actor: String): Result<Unit>

    // Support
    suspend fun createSupportTicket(
        customerId: String,
        category: SupportCategory,
        subject: String,
        initialMessage: String
    ): Result<Unit>

    suspend fun replySupportTicket(
        ticketId: String,
        senderRole: String,
        senderName: String,
        message: String,
        newStatus: SupportStatus? = null
    ): Result<Unit>

    // Loyalty & Friday Lucky Customer
    suspend fun adjustLoyaltyPoints(customerId: String, pointsDelta: Int, note: String, actor: String)
    suspend fun runFridayLuckyDraw(actor: String): Result<FridayWinnerRecord>

    // Notifications & Announcements
    suspend fun sendDailyDueRemindersIfNeeded()
    suspend fun sendMonthEndRemindersIfNeeded()
    suspend fun sendAnnouncement(
        title: String,
        body: String,
        targetCustomerId: String?,
        targetRanking: CustomerRanking?,
        actor: String
    )
    suspend fun markNotificationRead(notificationId: String)
    suspend fun markAllNotificationsRead(role: String, customerId: String?)

    // Settings
    suspend fun saveSettings(newSettings: ShopSettings, actor: String)

    // Cloud Backup / Restore & Supabase Sync
    suspend fun exportFullBackupJson(): String
    suspend fun restoreFullBackupJson(jsonString: String, actor: String): Result<Int>
    suspend fun syncWithSupabaseIfConfigured(): SyncStatusInfo
}
