package com.example.domain.repository

import com.example.core.i18n.AppLanguage
import com.example.domain.model.AuthResult
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CustomerProfile
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.flow.Flow

data class RegistrationRequest(
    val fullName: String,
    val mobileNumber: String,
    val password: String,
    val address: String,
    val companyName: String?,
    val email: String?,
    val photoUri: String?
)

interface AuthRepository {
    val authSessionState: Flow<AuthSessionState>
    val activeCustomer: Flow<CustomerProfile?>
    val allCustomers: Flow<List<CustomerProfile>>
    val currentLanguage: Flow<AppLanguage>

    suspend fun login(identifier: String, password: String): AuthResult
    suspend fun registerCustomer(request: RegistrationRequest): AuthResult
    suspend fun resetPassword(mobileNumber: String, newPassword: String): AuthResult
    suspend fun changeAdminPassword(newPassword: String): AuthResult
    suspend fun updateCustomerVerificationStatus(customerId: String, status: VerificationStatus)
    suspend fun updateProfileDetails(
        customerId: String,
        fullName: String,
        address: String,
        companyName: String?,
        email: String?,
        photoUri: String?
    ): CustomerProfile?
    suspend fun setLanguage(language: AppLanguage)
    suspend fun logout()
}
