package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.VerificationStatus

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["mobileNumber"], unique = true),
        Index(value = ["customerCode"], unique = true)
    ]
)
data class CustomerEntity(
    @PrimaryKey val id: String,
    val customerCode: String,
    val fullName: String,
    val mobileNumber: String,
    val passwordHash: String,
    val passwordSalt: String,
    val address: String,
    val companyName: String?,
    val email: String?,
    val photoUri: String?,
    val qrToken: String,
    val verificationStatus: String,
    val ranking: String,
    val totalWorkAmount: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val lifetimeWorkAmount: Double = 0.0,
    val currentMonthWorkAmount: Double = 0.0,
    val currentMonthServiceCount: Int = 0,
    val loyaltyPoints: Int = 0,
    val createdAtMillis: Long
) {
    fun toDomain(): CustomerProfile = CustomerProfile(
        id = id,
        customerCode = customerCode,
        fullName = fullName,
        mobileNumber = mobileNumber,
        address = address,
        companyName = companyName,
        email = email,
        photoUri = photoUri,
        qrToken = qrToken,
        verificationStatus = VerificationStatus.entries.firstOrNull { it.name == verificationStatus }
            ?: VerificationStatus.PENDING_VERIFICATION,
        ranking = CustomerRanking.entries.firstOrNull { it.name == ranking }
            ?: CustomerRanking.NEW_CUSTOMER,
        totalWorkAmount = totalWorkAmount,
        totalPaid = totalPaid,
        totalDue = totalDue,
        lifetimeWorkAmount = lifetimeWorkAmount,
        currentMonthWorkAmount = currentMonthWorkAmount,
        currentMonthServiceCount = currentMonthServiceCount,
        loyaltyPoints = loyaltyPoints,
        createdAtMillis = createdAtMillis
    )
}
