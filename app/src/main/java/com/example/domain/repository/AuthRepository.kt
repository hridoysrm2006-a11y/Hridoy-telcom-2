package com.example.domain.repository

import com.example.core.i18n.AppLanguage
import com.example.domain.model.AuthResult
import com.example.domain.model.CustomerProfile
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
    val activeCustomer: Flow<CustomerProfile?>
    val currentLanguage: Flow<AppLanguage>

    suspend fun login(identifier: String, password: String): AuthResult
    suspend fun registerCustomer(request: RegistrationRequest): AuthResult
    suspend fun resetPassword(mobileNumber: String, newPassword: String): AuthResult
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
