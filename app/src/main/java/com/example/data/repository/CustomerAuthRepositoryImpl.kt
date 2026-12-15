package com.example.data.repository

import com.example.BuildConfig
import com.example.core.i18n.AppLanguage
import com.example.core.security.PasswordHasher
import com.example.core.util.Formatters
import com.example.data.local.AdminAccountEntity
import com.example.data.local.AdminDao
import com.example.data.local.CustomerDao
import com.example.data.local.CustomerEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionRole
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.model.AuthSessionState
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
    private val adminDao: AdminDao,
    private val sessionPreferences: SessionPreferences
) : AuthRepository {

    companion object {
        private const val ADMIN_ID = "admin-root"
        private const val ADMIN_USERNAME = "Admin"
        private const val PLACEHOLDER_SECRET = "SET_IN_AI_STUDIO_SECRETS"
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val authSessionState: Flow<AuthSessionState> =
        sessionPreferences.activeSession.flatMapLatest { session ->
            when {
                session == null -> flowOf(AuthSessionState.Unauthenticated)
                session.role == SessionRole.ADMIN -> adminDao.observeById(session.userId).map { admin ->
                    if (admin == null) {
                        AuthSessionState.Unauthenticated
                    } else {
                        AuthSessionState.Admin(
                            username = admin.username,
                            mustChangePassword = admin.mustChangePassword
                        )
                    }
                }
                else -> customerDao.observeById(session.userId).map { customer ->
                    if (customer == null) {
                        AuthSessionState.Unauthenticated
                    } else {
                        AuthSessionState.Customer(customer.toDomain())
                    }
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override val activeCustomer: Flow<CustomerProfile?> =
        sessionPreferences.activeSession.flatMapLatest { session ->
            if (session == null || session.role != SessionRole.CUSTOMER) {
                flowOf(null)
            } else {
                customerDao.observeById(session.userId).map { it?.toDomain() }
            }
        }

    override val allCustomers: Flow<List<CustomerProfile>> =
        customerDao.observeAllCustomers().map { entities ->
            entities.map { it.toDomain() }
        }

    override val currentLanguage: Flow<AppLanguage> = sessionPreferences.currentLanguage

    private suspend fun ensureAdminProvisioned() {
        val initialSecret = BuildConfig.ADMIN_INITIAL_PASSWORD.trim()
        if (initialSecret.isEmpty() || initialSecret == PLACEHOLDER_SECRET) return

        if (adminDao.findByUsername(ADMIN_USERNAME) == null) {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashPassword(initialSecret, salt)
            adminDao.insert(
                AdminAccountEntity(
                    id = ADMIN_ID,
                    username = ADMIN_USERNAME,
                    passwordHash = hash,
                    passwordSalt = salt,
                    mustChangePassword = true,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun login(identifier: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val lockoutSeconds = sessionPreferences.getRemainingLockoutSeconds()
            if (lockoutSeconds > 0) {
                return@withContext AuthResult.Error(AuthErrorType.RATE_LIMITED, lockoutSeconds)
            }

            ensureAdminProvisioned()
            val trimmedIdentifier = identifier.trim()

            // Server-side/database role check: check Admin account first if username matches
            val adminEntity = adminDao.findByUsername(trimmedIdentifier)
            if (adminEntity != null) {
                if (PasswordHasher.verifyPassword(password, adminEntity.passwordSalt, adminEntity.passwordHash)) {
                    sessionPreferences.resetFailedAttempts()
                    adminDao.update(adminEntity.copy(lastLoginAtMillis = System.currentTimeMillis()))
                    sessionPreferences.saveSession(adminEntity.id, SessionRole.ADMIN)
                    return@withContext AuthResult.AdminSuccess(
                        username = adminEntity.username,
                        mustChangePassword = adminEntity.mustChangePassword
                    )
                } else {
                    val triggeredLockout = sessionPreferences.recordFailedAttempt()
                    return@withContext if (triggeredLockout > 0) {
                        AuthResult.Error(AuthErrorType.RATE_LIMITED, triggeredLockout)
                    } else {
                        AuthResult.Error(AuthErrorType.INVALID_CREDENTIALS)
                    }
                }
            }

            // Otherwise check Customer account by mobile number or Customer Code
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
            sessionPreferences.saveSession(entity.id, SessionRole.CUSTOMER)
            AuthResult.CustomerSuccess(entity.toDomain())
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
            sessionPreferences.saveSession(entity.id, SessionRole.CUSTOMER)
            AuthResult.CustomerSuccess(entity.toDomain())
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
            AuthResult.CustomerSuccess(updated.toDomain())
        }

    override suspend fun changeAdminPassword(newPassword: String): AuthResult =
        withContext(Dispatchers.IO) {
            val admin = adminDao.findByUsername(ADMIN_USERNAME)
                ?: return@withContext AuthResult.Error(AuthErrorType.ACCOUNT_NOT_FOUND)

            if (PasswordHasher.verifyPassword(newPassword, admin.passwordSalt, admin.passwordHash)) {
                return@withContext AuthResult.Error(AuthErrorType.PASSWORD_SAME_AS_INITIAL)
            }

            val newSalt = PasswordHasher.generateSalt()
            val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
            val updated = admin.copy(
                passwordSalt = newSalt,
                passwordHash = newHash,
                mustChangePassword = false
            )
            adminDao.update(updated)
            AuthResult.AdminSuccess(username = updated.username, mustChangePassword = false)
        }

    override suspend fun updateCustomerVerificationStatus(
        customerId: String,
        status: VerificationStatus
    ) = withContext(Dispatchers.IO) {
        customerDao.updateVerificationStatus(customerId, status.name)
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
