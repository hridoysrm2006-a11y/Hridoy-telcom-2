package com.example.domain.model

enum class VerificationStatus {
    PENDING_VERIFICATION,
    VERIFIED,
    CORRECTION_REQUIRED,
    BLOCKED
}

enum class CustomerRanking {
    NEW_CUSTOMER,
    REGULAR_CUSTOMER,
    VIP_CUSTOMER,
    HIGH_DUE_CUSTOMER
}

data class MemoSummary(
    val internalId: String,
    val memoNumber: String,
    val createdAtMillis: Long,
    val grandTotal: Double,
    val paidAmount: Double,
    val dueAmount: Double,
    val status: String
)

data class MonthlyServiceLine(
    val serviceName: String,
    val quantity: Int,
    val totalAmount: Double
)

data class CustomerProfile(
    val id: String,
    val customerCode: String,
    val fullName: String,
    val mobileNumber: String,
    val address: String,
    val companyName: String?,
    val email: String?,
    val photoUri: String?,
    val qrToken: String,
    val verificationStatus: VerificationStatus,
    val ranking: CustomerRanking,
    val totalWorkAmount: Double,
    val totalPaid: Double,
    val totalDue: Double,
    val lifetimeWorkAmount: Double,
    val currentMonthWorkAmount: Double,
    val currentMonthServiceCount: Int,
    val loyaltyPoints: Int,
    val createdAtMillis: Long,
    val latestMemo: MemoSummary? = null,
    val currentMonthServices: List<MonthlyServiceLine> = emptyList()
)
