package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "services")
data class QuickServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val unit: String,
    val defaultPrice: Double,
    val isActive: Boolean = true,
    val createdAtMillis: Long
)

@Entity(
    tableName = "memos",
    indices = [
        Index(value = ["memoNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["yearMonth"]),
        Index(value = ["status"])
    ]
)
data class MemoEntity(
    @PrimaryKey val internalId: String,
    val memoNumber: String,
    val yearMonth: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val customerMobile: String,
    val companyName: String?,
    val subtotal: Double,
    val discount: Double,
    val fridayDiscount: Double = 0.0,
    val loyaltyDiscount: Double = 0.0,
    val grandTotal: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val status: String,
    val notes: String?,
    val createdBy: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "memo_items",
    foreignKeys = [
        ForeignKey(
            entity = MemoEntity::class,
            parentColumns = ["internalId"],
            childColumns = ["memoInternalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["memoInternalId"])]
)
data class MemoItemEntity(
    @PrimaryKey val id: String,
    val memoInternalId: String,
    val serviceId: String?,
    val serviceName: String,
    val unit: String,
    val quantity: Int,
    val unitRate: Double,
    val lineTotal: Double
)

@Entity(
    tableName = "memo_history",
    indices = [Index(value = ["memoInternalId"])]
)
data class MemoHistoryEntity(
    @PrimaryKey val id: String,
    val memoInternalId: String,
    val action: String,
    val summary: String,
    val actor: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "payments",
    indices = [Index(value = ["customerId"])]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val amount: Double,
    val method: String,
    val transactionRef: String?,
    val recordedBy: String,
    val note: String?,
    val isAdjustment: Boolean = false,
    val createdAtMillis: Long
)

@Entity(
    tableName = "payment_allocations",
    indices = [
        Index(value = ["paymentId"]),
        Index(value = ["memoInternalId"])
    ]
)
data class PaymentAllocationEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val memoInternalId: String,
    val memoNumber: String,
    val allocatedAmount: Double,
    val createdAtMillis: Long
)

@Entity(
    tableName = "payment_requests",
    indices = [Index(value = ["customerId"]), Index(value = ["status"])]
)
data class PaymentRequestEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val amount: Double,
    val method: String,
    val transactionRef: String,
    val screenshotUri: String?,
    val note: String?,
    val status: String,
    val rejectionReason: String? = null,
    val reviewedBy: String? = null,
    val reviewedAtMillis: Long? = null,
    val createdAtMillis: Long
)

@Entity(
    tableName = "monthly_archives",
    indices = [Index(value = ["yearMonth"], unique = true)]
)
data class MonthlyArchiveEntity(
    @PrimaryKey val id: String,
    val yearMonth: String,
    val workAmount: Double,
    val memoCount: Int,
    val totalCollection: Double,
    val outstandingDue: Double,
    val previousMonthOutstanding: Double,
    val carryForwardApproved: Boolean,
    val approvedBy: String?,
    val approvedAtMillis: Long?,
    val createdAtMillis: Long
)

@Entity(
    tableName = "support_tickets",
    indices = [Index(value = ["customerId"]), Index(value = ["status"])]
)
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val category: String,
    val subject: String,
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "support_messages",
    foreignKeys = [
        ForeignKey(
            entity = SupportTicketEntity::class,
            parentColumns = ["id"],
            childColumns = ["ticketId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["ticketId"])]
)
data class SupportMessageEntity(
    @PrimaryKey val id: String,
    val ticketId: String,
    val senderRole: String,
    val senderName: String,
    val message: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "loyalty_transactions",
    indices = [Index(value = ["customerId"])]
)
data class LoyaltyTransactionEntity(
    @PrimaryKey val id: String,
    val customerId: String,
    val pointsDelta: Int,
    val type: String,
    val referenceMemoId: String?,
    val note: String,
    val actor: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "friday_winners",
    indices = [Index(value = ["fridayDateKey"], unique = true)]
)
data class FridayWinnerEntity(
    @PrimaryKey val id: String,
    val fridayDateKey: String,
    val customerId: String,
    val customerCode: String,
    val customerName: String,
    val customerMobile: String,
    val discountRedeemed: Boolean = false,
    val redeemedMemoId: String? = null,
    val discountAmount: Double = 0.0,
    val selectedAtMillis: Long
)

@Entity(
    tableName = "notifications",
    indices = [
        Index(value = ["recipientRole"]),
        Index(value = ["recipientCustomerId"]),
        Index(value = ["dedupeKey"], unique = true)
    ]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val recipientRole: String,
    val recipientCustomerId: String?,
    val type: String,
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val dedupeKey: String,
    val createdAtMillis: Long
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val oldValue: String?,
    val newValue: String?,
    val actor: String,
    val createdAtMillis: Long
)

@Entity(tableName = "app_settings")
data class ShopSettingsEntity(
    @PrimaryKey val id: Int = 1,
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
