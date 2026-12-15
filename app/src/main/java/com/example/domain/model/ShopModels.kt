package com.example.domain.model

enum class MemoStatus { PAID, PARTIAL_PAID, UNPAID, CANCELLED }
enum class PaymentMethod { CASH, BKASH, NAGAD, BANK_TRANSFER, OTHER }
enum class PaymentRequestStatus { PENDING, APPROVED, REJECTED }
enum class SupportCategory { GENERAL, MEMO_CORRECTION, PAYMENT_ISSUE, ACCOUNT_ISSUE, OTHER }
enum class SupportStatus { OPEN, PENDING, RESOLVED }
enum class LoyaltyTxType { EARNED, REDEEMED, REVERSED, ADMIN_ADJUSTMENT }

data class QuickService(
    val id: String,
    val name: String,
    val unit: String,
    val defaultPrice: Double,
    val isActive: Boolean,
    val createdAtMillis: Long
)

data class MemoItemLine(
    val id: String,
    val memoInternalId: String,
    val serviceId: String?,
    val serviceName: String,
    val unit: String,
    val quantity: Int,
    val unitRate: Double,
    val lineTotal: Double
)

data class MemoHistoryEntry(
    val id: String,
    val memoInternalId: String,
    val action: String,
    val summary: String,
    val actor: String,
    val createdAtMillis: Long
)

data class MemoRecord(
    val internalId: String,
    val memoNumber: String,
    val yearMonth: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val customerMobile: String,
    val companyName: String?,
    val subtotal: Double,
    val discount: Double,
    val fridayDiscount: Double,
    val loyaltyDiscount: Double,
    val grandTotal: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val status: MemoStatus,
    val notes: String?,
    val createdBy: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val items: List<MemoItemLine> = emptyList()
)

data class PaymentAllocation(
    val id: String,
    val paymentId: String,
    val memoInternalId: String,
    val memoNumber: String,
    val allocatedAmount: Double,
    val createdAtMillis: Long
)

data class PaymentRecord(
    val id: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val amount: Double,
    val method: PaymentMethod,
    val transactionRef: String?,
    val recordedBy: String,
    val note: String?,
    val isAdjustment: Boolean,
    val createdAtMillis: Long,
    val allocations: List<PaymentAllocation> = emptyList()
)

data class PaymentRequestRecord(
    val id: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val amount: Double,
    val method: PaymentMethod,
    val transactionRef: String,
    val screenshotUri: String?,
    val note: String?,
    val status: PaymentRequestStatus,
    val rejectionReason: String?,
    val reviewedBy: String?,
    val reviewedAtMillis: Long?,
    val createdAtMillis: Long
)

data class MonthlySummaryReport(
    val yearMonth: String,
    val workAmount: Double,
    val memoCount: Int,
    val totalCollection: Double,
    val outstandingDue: Double,
    val previousMonthOutstanding: Double,
    val carryForwardApproved: Boolean,
    val approvedBy: String?,
    val approvedAtMillis: Long?
)

data class SupportMessageRecord(
    val id: String,
    val ticketId: String,
    val senderRole: String,
    val senderName: String,
    val message: String,
    val createdAtMillis: Long
)

data class SupportTicketRecord(
    val id: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val category: SupportCategory,
    val subject: String,
    val status: SupportStatus,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val messages: List<SupportMessageRecord> = emptyList()
)

data class LoyaltyTxRecord(
    val id: String,
    val customerId: String,
    val pointsDelta: Int,
    val type: LoyaltyTxType,
    val referenceMemoId: String?,
    val note: String,
    val actor: String,
    val createdAtMillis: Long
)

data class FridayWinnerRecord(
    val id: String,
    val fridayDateKey: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val customerMobile: String,
    val discountRedeemed: Boolean,
    val redeemedMemoId: String?,
    val discountAmount: Double,
    val selectedAtMillis: Long
)

data class AppNotification(
    val id: String,
    val recipientRole: String,
    val recipientCustomerId: String?,
    val type: String,
    val title: String,
    val body: String,
    val isRead: Boolean,
    val createdAtMillis: Long
)

data class AuditLogRecord(
    val id: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val oldValue: String?,
    val newValue: String?,
    val actor: String,
    val createdAtMillis: Long
)

data class ShopSettings(
    val shopName: String = "HRIDOY TELECOM",
    val shopMobile: String = "+880 1700-000000",
    val shopAddress: String = "Dhaka, Bangladesh",
    val shopEmail: String = "contact@hridoytelecom.com",
    val regularThreshold: Double = 2000.0,
    val vipThreshold: Double = 10000.0,
    val highDueThreshold: Double = 2000.0,
    val loyaltyPointsPerRedemption: Int = 100,
    val loyaltyDiscountValue: Double = 50.0,
    val minRedemptionPoints: Int = 50,
    val maxRedemptionPoints: Int = 500,
    val redemptionEnabled: Boolean = true,
    val fridayPromoEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = true,
    val whatsappBusinessNote: String = "Manual WhatsApp sharing enabled. Official WhatsApp Business API webhook ready."
)
