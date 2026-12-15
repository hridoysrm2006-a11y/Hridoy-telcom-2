package com.example.data.repository

import com.example.core.i18n.AppLanguage
import com.example.core.security.PasswordHasher
import com.example.core.util.Formatters
import com.example.data.local.CustomerDao
import com.example.data.local.CustomerEntity
import com.example.data.local.SessionPreferences
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.VerificationStatus
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.RegistrationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class CustomerAuthRepositoryImpl(
    private val customerDao: CustomerDao,
    private val sessionPreferences: SessionPreferences
) : AuthRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override val activeCustomer: Flow<CustomerProfile?> =
        sessionPreferences.activeCustomerId.flatMapLatest { customerId ->
            if (customerId == null) {
                flowOf(null)
            } else {
                customerDao.observeById(customerId).map { it?.toDomain() }
            }
        }

    override val currentLanguage: Flow<AppLanguage> = sessionPreferences.currentLanguage

    override suspend fun login(identifier: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val lockoutSeconds = sessionPreferences.getRemainingLockoutSeconds()
            if (lockoutSeconds > 0) {
                return@withContext AuthResult.Error(AuthErrorType.RATE_LIMITED, lockoutSeconds)
            }

            val trimmedIdentifier = identifier.trim()
            val normalizedMobile = Formatters.normalizeBangladeshMobile(trimmedIdentifier)
            val entity = customerDao.findByMobileOrCode(
                mobile = normalizedMobile,
                identifier = trimmedIdentifier.uppercase()
            )

            if (entity == null || !PasswordHasher.verifyPassword(password, entity.passwordSalt, entity.passwordHash)) {
                val triggeredLockout = sessionPreferences.recordFailedAttempt()
                return@withContext if (triggeredLockout > 0) {
                    AuthResult.Error(AuthErrorType.RATE_LIMITED, triggeredLockout)
                } else {
                    AuthResult.Error(AuthErrorType.INVALID_CREDENTIALS)
                }
            }

            if (entity.verificationStatus == VerificationStatus.BLOCKED.name) {
                return@withContext AuthResult.Error(AuthErrorType.ACCOUNT_BLOCKED)
            }

            sessionPreferences.resetFailedAttempts()
            sessionPreferences.saveSession(entity.id)
            AuthResult.Success(entity.toDomain())
        }

    override suspend fun registerCustomer(request: RegistrationRequest): AuthResult =
        withContext(Dispatchers.IO) {
            val normalizedMobile = Formatters.normalizeBangladeshMobile(request.mobileNumber)
            val existing = customerDao.getByMobile(normalizedMobile)
            if (existing != null) {
                return@withContext AuthResult.Error(AuthErrorType.MOBILE_ALREADY_EXISTS)
            }

            val existingCount = customerDao.countCustomers()
            val customerCode = "HT-${1001 + existingCount}"
            val salt = PasswordHasher.generateSalt()
            val passwordHash = PasswordHasher.hashPassword(request.password, salt)

            val entity = CustomerEntity(
                id = UUID.randomUUID().toString(),
                customerCode = customerCode,
                fullName = request.fullName.trim(),
                mobileNumber = normalizedMobile,
                passwordHash = passwordHash,
                passwordSalt = salt,
                address = request.address.trim(),
                companyName = request.companyName?.trim()?.takeIf { it.isNotEmpty() },
                email = request.email?.trim()?.takeIf { it.isNotEmpty() },
                photoUri = request.photoUri,
                qrToken = PasswordHasher.generateOpaqueQrToken(),
                verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
                ranking = CustomerRanking.NEW_CUSTOMER.name,
                createdAtMillis = System.currentTimeMillis()
            )

            customerDao.insert(entity)
            sessionPreferences.saveSession(entity.id)
            AuthResult.Success(entity.toDomain())
        }

    override suspend fun resetPassword(mobileNumber: String, newPassword: String): AuthResult =
        withContext(Dispatchers.IO) {
            val normalizedMobile = Formatters.normalizeBangladeshMobile(mobileNumber)
            val entity = customerDao.getByMobile(normalizedMobile)
                ?: return@withContext AuthResult.Error(AuthErrorType.ACCOUNT_NOT_FOUND)

            val newSalt = PasswordHasher.generateSalt()
            val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
            val updated = entity.copy(passwordSalt = newSalt, passwordHash = newHash)
            customerDao.update(updated)
            AuthResult.Success(updated.toDomain())
        }

    override suspend fun updateProfileDetails(
        customerId: String,
        fullName: String,
        address: String,
        companyName: String?,
        email: String?,
        photoUri: String?
    ): CustomerProfile? = withContext(Dispatchers.IO) {
        val existing = customerDao.getById(customerId) ?: return@withContext null
        val updated = existing.copy(
            fullName = fullName.trim(),
            address = address.trim(),
            companyName = companyName?.trim()?.takeIf { it.isNotEmpty() },
            email = email?.trim()?.takeIf { it.isNotEmpty() },
            photoUri = photoUri ?: existing.photoUri
        )
        customerDao.update(updated)
        updated.toDomain()
    }

    override suspend fun setLanguage(language: AppLanguage) {
        sessionPreferences.setLanguage(language)
    }

    override suspend fun logout() {
        sessionPreferences.clearSession()
    }
}
