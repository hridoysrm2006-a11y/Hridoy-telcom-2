package com.example.data.repository

import com.example.BuildConfig
import com.example.core.i18n.AppLanguage
import com.example.core.security.PasswordHasher
import com.example.core.util.Formatters
import com.example.data.local.AdminAccountEntity
import com.example.data.local.AppDatabase
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionRole
import com.example.data.remote.SupabaseCloudSyncService
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.model.AuthSessionState
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.MemoStatus
import com.example.domain.model.MemoSummary
import com.example.domain.model.MonthlyServiceLine
import com.example.domain.model.VerificationStatus
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.RegistrationRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CustomerAuthRepositoryImpl(
    private val db: AppDatabase,
    private val sessionPreferences: SessionPreferences,
    private val cloudSyncService: SupabaseCloudSyncService? = null
) : AuthRepository {

    private val customerDao = db.customerDao()
    private val adminDao = db.adminDao()
    private val memoDao = db.memoDao()
    private val engagementAuditDao = db.engagementAndAuditDao()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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
                combine(
                    customerDao.observeById(session.userId),
                    memoDao.observeForCustomer(session.userId),
                    memoDao.observeAllItems()
                ) { entity, customerMemos, allItems ->
                    if (entity == null) return@combine null
                    val currentMonth = Formatters.currentDhakaYearMonth()
                    val validMemos = customerMemos.filter { it.status != MemoStatus.CANCELLED.name }
                    val latest = customerMemos.firstOrNull()?.let { m ->
                        MemoSummary(
                            internalId = m.internalId,
                            memoNumber = m.memoNumber,
                            createdAtMillis = m.createdAtMillis,
                            grandTotal = m.grandTotal,
                            paidAmount = m.paidAmount,
                            dueAmount = m.dueAmount,
                            status = m.status
                        )
                    }
                    val monthMemoIds = validMemos.filter { it.yearMonth == currentMonth }.map { it.internalId }.toSet()
                    val monthItems = allItems
                        .filter { it.memoInternalId in monthMemoIds }
                        .groupBy { it.serviceName }
                        .map { (serviceName, group) ->
                            MonthlyServiceLine(
                                serviceName = serviceName,
                                quantity = group.sumOf { it.quantity },
                                totalAmount = group.sumOf { it.lineTotal }
                            )
                        }
                    entity.toDomain().copy(
                        latestMemo = latest,
                        currentMonthServices = monthItems
                    )
                }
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
            val deviceId = sessionPreferences.getOrCreateDeviceId()

            // 1. Admin login (Cloud RPC first when configured, local Room fallback if offline)
            if (trimmedIdentifier.equals(ADMIN_USERNAME, ignoreCase = true)) {
                val cloud = cloudSyncService
                if (cloud != null && cloud.isConfigured()) {
                    val cloudResp = cloud.adminAuth(trimmedIdentifier, password, deviceId)
                    if (cloudResp.isSuccess) {
                        val json = cloudResp.getOrThrow()
                        if (json.optBoolean("ok", false)) {
                            val token = json.optString("token").takeIf { it.isNotBlank() }
                            val mustChange = json.optBoolean("must_change_password", true)
                            val now = System.currentTimeMillis()
                            val existingAdmin = adminDao.findByUsername(ADMIN_USERNAME)
                            val salt = PasswordHasher.generateSalt()
                            val hash = PasswordHasher.hashPassword(password, salt)
                            val syncedAdmin = AdminAccountEntity(
                                id = existingAdmin?.id ?: ADMIN_ID,
                                username = ADMIN_USERNAME,
                                passwordHash = hash,
                                passwordSalt = salt,
                                mustChangePassword = mustChange,
                                createdAtMillis = existingAdmin?.createdAtMillis ?: now,
                                lastLoginAtMillis = now
                            )
                            adminDao.upsert(syncedAdmin)
                            sessionPreferences.resetFailedAttempts()
                            sessionPreferences.saveSession(syncedAdmin.id, SessionRole.ADMIN, cloudToken = token)
                            return@withContext AuthResult.AdminSuccess(
                                username = syncedAdmin.username,
                                mustChangePassword = mustChange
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
                }

                val adminEntity = adminDao.findByUsername(trimmedIdentifier)
                if (adminEntity != null && PasswordHasher.verifyPassword(password, adminEntity.passwordSalt, adminEntity.passwordHash)) {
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

            // 2. Customer login (Cloud RPC first for multi-device support, local Room fallback)
            val normalizedMobile = Formatters.normalizeBangladeshMobile(trimmedIdentifier)
            val lookupIdent = if (trimmedIdentifier.startsWith("HT-", ignoreCase = true)) {
                trimmedIdentifier.uppercase()
            } else {
                normalizedMobile.ifEmpty { trimmedIdentifier }
            }

            val cloud = cloudSyncService
            if (cloud != null && cloud.isConfigured()) {
                val cloudResp = cloud.loginCustomer(lookupIdent, password, deviceId)
                if (cloudResp.isSuccess) {
                    val json = cloudResp.getOrThrow()
                    if (json.optBoolean("ok", false)) {
                        val token = json.optString("token").takeIf { it.isNotBlank() }
                        val cJson = json.optJSONObject("customer")
                        if (cJson != null) {
                            val id = cJson.getString("id")
                            val existingLocal = customerDao.getById(id)
                            val salt = PasswordHasher.generateSalt()
                            val hash = PasswordHasher.hashPassword(password, salt)
                            val entity = CustomerEntity(
                                id = id,
                                customerCode = cJson.optString("customer_code", existingLocal?.customerCode ?: "HT-1001"),
                                fullName = cJson.optString("full_name", existingLocal?.fullName ?: ""),
                                mobileNumber = cJson.optString("mobile_number", normalizedMobile),
                                passwordHash = hash,
                                passwordSalt = salt,
                                address = cJson.optString("address", existingLocal?.address ?: ""),
                                companyName = cJson.optString("company_name").takeIf { it.isNotBlank() && it != "null" },
                                email = cJson.optString("email").takeIf { it.isNotBlank() && it != "null" },
                                photoUri = cJson.optString("photo_uri").takeIf { it.isNotBlank() && it != "null" } ?: existingLocal?.photoUri,
                                qrToken = cJson.optString("qr_token", existingLocal?.qrToken ?: PasswordHasher.generateOpaqueQrToken()),
                                verificationStatus = cJson.optString("verification_status", VerificationStatus.PENDING_VERIFICATION.name),
                                ranking = cJson.optString("ranking", CustomerRanking.NEW_CUSTOMER.name),
                                totalWorkAmount = cJson.optDouble("total_work_amount", 0.0),
                                totalPaid = cJson.optDouble("total_paid", 0.0),
                                totalDue = cJson.optDouble("total_due", 0.0),
                                lifetimeWorkAmount = cJson.optDouble("lifetime_work_amount", 0.0),
                                currentMonthWorkAmount = cJson.optDouble("current_month_work_amount", 0.0),
                                currentMonthServiceCount = cJson.optInt("current_month_service_count", 0),
                                loyaltyPoints = cJson.optInt("loyalty_points", 0),
                                createdAtMillis = cJson.optLong("created_at_millis", System.currentTimeMillis())
                            )
                            customerDao.upsert(entity)
                            sessionPreferences.resetFailedAttempts()
                            sessionPreferences.saveSession(entity.id, SessionRole.CUSTOMER, cloudToken = token)
                            return@withContext AuthResult.CustomerSuccess(entity.toDomain())
                        }
                    } else {
                        val errCode = json.optString("error")
                        if (errCode == "ACCOUNT_BLOCKED") {
                            return@withContext AuthResult.Error(AuthErrorType.ACCOUNT_BLOCKED)
                        }
                        // Fallback check: what if customer registered offline locally & isn't on cloud yet?
                        val offlineEntity = customerDao.findByMobileOrCode(
                            mobile = normalizedMobile,
                            identifier = trimmedIdentifier.uppercase()
                        )
                        if (offlineEntity != null && PasswordHasher.verifyPassword(password, offlineEntity.passwordSalt, offlineEntity.passwordHash)) {
                            if (offlineEntity.verificationStatus == VerificationStatus.BLOCKED.name) {
                                return@withContext AuthResult.Error(AuthErrorType.ACCOUNT_BLOCKED)
                            }
                            sessionPreferences.resetFailedAttempts()
                            sessionPreferences.saveSession(offlineEntity.id, SessionRole.CUSTOMER)
                            return@withContext AuthResult.CustomerSuccess(offlineEntity.toDomain())
                        }
                        val triggeredLockout = sessionPreferences.recordFailedAttempt()
                        return@withContext if (triggeredLockout > 0) {
                            AuthResult.Error(AuthErrorType.RATE_LIMITED, triggeredLockout)
                        } else {
                            AuthResult.Error(AuthErrorType.INVALID_CREDENTIALS)
                        }
                    }
                }
            }

            // Local Room fallback (offline mode or before SQL schema is executed)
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

            val now = System.currentTimeMillis()
            val existingCount = customerDao.countCustomers()
            var customerCode = "HT-${1001 + existingCount}"
            val salt = PasswordHasher.generateSalt()
            val passwordHash = PasswordHasher.hashPassword(request.password, salt)
            var customerId = UUID.randomUUID().toString()
            var qrToken = PasswordHasher.generateOpaqueQrToken()
            var cloudToken: String? = null
            val deviceId = sessionPreferences.getOrCreateDeviceId()

            val cloud = cloudSyncService
            if (cloud != null && cloud.isConfigured()) {
                val cloudResp = cloud.registerCustomer(
                    id = customerId,
                    customerCode = customerCode,
                    fullName = request.fullName.trim(),
                    mobileNumber = normalizedMobile,
                    password = request.password,
                    address = request.address.trim(),
                    companyName = request.companyName?.trim()?.takeIf { it.isNotEmpty() },
                    email = request.email?.trim()?.takeIf { it.isNotEmpty() },
                    qrToken = qrToken,
                    verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
                    deviceId = deviceId
                )
                if (cloudResp.isSuccess) {
                    val json = cloudResp.getOrThrow()
                    if (!json.optBoolean("ok", false)) {
                        if (json.optString("error") == "MOBILE_ALREADY_EXISTS") {
                            return@withContext AuthResult.Error(AuthErrorType.MOBILE_ALREADY_EXISTS)
                        }
                    } else {
                        cloudToken = json.optString("token").takeIf { it.isNotBlank() }
                        val serverCust = json.optJSONObject("customer")
                        if (serverCust != null) {
                            customerId = serverCust.optString("id", customerId)
                            customerCode = serverCust.optString("customer_code", customerCode)
                            qrToken = serverCust.optString("qr_token", qrToken)
                        }
                    }
                }
            }

            val entity = CustomerEntity(
                id = customerId,
                customerCode = customerCode,
                fullName = request.fullName.trim(),
                mobileNumber = normalizedMobile,
                passwordHash = passwordHash,
                passwordSalt = salt,
                address = request.address.trim(),
                companyName = request.companyName?.trim()?.takeIf { it.isNotEmpty() },
                email = request.email?.trim()?.takeIf { it.isNotEmpty() },
                photoUri = request.photoUri,
                qrToken = qrToken,
                verificationStatus = VerificationStatus.PENDING_VERIFICATION.name,
                ranking = CustomerRanking.NEW_CUSTOMER.name,
                createdAtMillis = now
            )

            customerDao.upsert(entity)
            engagementAuditDao.insertNotification(
                NotificationEntity(
                    id = UUID.randomUUID().toString(),
                    recipientRole = "ADMIN",
                    recipientCustomerId = null,
                    type = "NEW_REGISTRATION",
                    title = "New Customer Registration",
                    body = "${entity.fullName} ($customerCode • $normalizedMobile) awaits verification.",
                    dedupeKey = "NEW_REG_$customerId",
                    createdAtMillis = now
                )
            )
            sessionPreferences.saveSession(entity.id, SessionRole.CUSTOMER, cloudToken = cloudToken)
            AuthResult.CustomerSuccess(entity.toDomain())
        }

    override suspend fun resetPassword(mobileNumber: String, newPassword: String): AuthResult =
        withContext(Dispatchers.IO) {
            val normalizedMobile = Formatters.normalizeBangladeshMobile(mobileNumber)
            val entity = customerDao.getByMobile(normalizedMobile)

            var cloudSuccess = false
            val cloud = cloudSyncService
            if (cloud != null && cloud.isConfigured()) {
                val resp = cloud.resetCustomerPassword(normalizedMobile, newPassword)
                if (resp.isSuccess && resp.getOrThrow().optBoolean("ok", false)) {
                    cloudSuccess = true
                }
            }

            if (entity == null) {
                return@withContext if (cloudSuccess) {
                    AuthResult.CustomerSuccess(
                        CustomerProfile(
                            id = "cloud-reset",
                            customerCode = "",
                            fullName = "",
                            mobileNumber = normalizedMobile,
                            address = "",
                            companyName = null,
                            email = null,
                            photoUri = null,
                            qrToken = "",
                            verificationStatus = VerificationStatus.PENDING_VERIFICATION,
                            ranking = CustomerRanking.NEW_CUSTOMER,
                            totalWorkAmount = 0.0,
                            totalPaid = 0.0,
                            totalDue = 0.0,
                            lifetimeWorkAmount = 0.0,
                            currentMonthWorkAmount = 0.0,
                            currentMonthServiceCount = 0,
                            loyaltyPoints = 0,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                } else {
                    AuthResult.Error(AuthErrorType.ACCOUNT_NOT_FOUND)
                }
            }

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

            val cloud = cloudSyncService
            val token = sessionPreferences.getCloudToken()
            if (cloud != null && cloud.isConfigured() && !token.isNullOrBlank()) {
                val resp = cloud.changePassword(token, newPassword)
                if (resp.isSuccess) {
                    val json = resp.getOrThrow()
                    if (!json.optBoolean("ok", false) && json.optString("error") == "SAME_AS_INITIAL") {
                        return@withContext AuthResult.Error(AuthErrorType.PASSWORD_SAME_AS_INITIAL)
                    }
                }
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
        val now = System.currentTimeMillis()
        val existing = customerDao.getById(customerId) ?: return@withContext
        customerDao.updateVerificationStatus(customerId, status.name)

        val message = when (status) {
            VerificationStatus.VERIFIED -> "Your Hridoy Telecom customer profile is now verified!"
            VerificationStatus.CORRECTION_REQUIRED -> "Please update your profile details for shop verification."
            VerificationStatus.BLOCKED -> "Your customer account has been restricted by Hridoy Telecom."
            VerificationStatus.PENDING_VERIFICATION -> "Your profile is pending verification."
        }
        val notif = NotificationEntity(
            id = UUID.randomUUID().toString(),
            recipientRole = "CUSTOMER",
            recipientCustomerId = customerId,
            type = "PROFILE_VERIFICATION",
            title = "Verification Status Updated",
            body = message,
            dedupeKey = "VERIF_${customerId}_${status.name}_$now",
            createdAtMillis = now
        )
        engagementAuditDao.insertNotification(notif)
        val audit = AuditLogEntity(
            id = UUID.randomUUID().toString(),
            action = "CUSTOMER_STATUS_CHANGED",
            entityType = "CUSTOMER",
            entityId = customerId,
            oldValue = existing.verificationStatus,
            newValue = status.name,
            actor = "Admin",
            createdAtMillis = now
        )
        engagementAuditDao.insertAuditLog(audit)

        pushAdminVerificationToCloud(existing.copy(verificationStatus = status.name), notif, audit)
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
        pushCustomerProfileUpdateToCloud(updated)
        updated.toDomain()
    }

    private fun pushAdminVerificationToCloud(
        updatedCustomer: CustomerEntity,
        notif: NotificationEntity,
        audit: AuditLogEntity
    ) {
        val cloud = cloudSyncService ?: return
        if (!cloud.isConfigured()) return
        syncScope.launch {
            val token = sessionPreferences.getCloudToken() ?: return@launch
            val payload = JSONObject().apply {
                put("customers", JSONArray().put(customerEntityToSyncJson(updatedCustomer)))
                put("notifications", JSONArray().put(JSONObject().apply {
                    put("id", notif.id); put("recipientRole", notif.recipientRole)
                    put("recipientCustomerId", notif.recipientCustomerId ?: "")
                    put("type", notif.type); put("title", notif.title); put("body", notif.body)
                    put("isRead", notif.isRead); put("dedupeKey", notif.dedupeKey)
                    put("createdAtMillis", notif.createdAtMillis)
                }))
                put("auditLogs", JSONArray().put(JSONObject().apply {
                    put("id", audit.id); put("action", audit.action); put("entityType", audit.entityType)
                    put("entityId", audit.entityId); put("oldValue", audit.oldValue ?: "")
                    put("newValue", audit.newValue ?: ""); put("actor", audit.actor)
                    put("createdAtMillis", audit.createdAtMillis)
                }))
            }
            cloud.syncPush(token, payload)
        }
    }

    private fun pushCustomerProfileUpdateToCloud(updated: CustomerEntity) {
        val cloud = cloudSyncService ?: return
        if (!cloud.isConfigured()) return
        syncScope.launch {
            val token = sessionPreferences.getCloudToken() ?: return@launch
            val payload = JSONObject().apply {
                put("profileUpdate", JSONObject().apply {
                    put("fullName", updated.fullName)
                    put("address", updated.address)
                    put("companyName", updated.companyName ?: "")
                    put("email", updated.email ?: "")
                })
            }
            cloud.syncPush(token, payload)
        }
    }

    private fun customerEntityToSyncJson(c: CustomerEntity): JSONObject = JSONObject().apply {
        put("id", c.id); put("customerCode", c.customerCode); put("fullName", c.fullName)
        put("mobileNumber", c.mobileNumber); put("address", c.address)
        put("companyName", c.companyName ?: ""); put("email", c.email ?: "")
        put("photoUri", c.photoUri ?: ""); put("qrToken", c.qrToken)
        put("verificationStatus", c.verificationStatus); put("ranking", c.ranking)
        put("totalWorkAmount", c.totalWorkAmount); put("totalPaid", c.totalPaid); put("totalDue", c.totalDue)
        put("lifetimeWorkAmount", c.lifetimeWorkAmount)
        put("currentMonthWorkAmount", c.currentMonthWorkAmount)
        put("currentMonthServiceCount", c.currentMonthServiceCount)
        put("loyaltyPoints", c.loyaltyPoints); put("createdAtMillis", c.createdAtMillis)
    }

    override suspend fun setLanguage(language: AppLanguage) {
        sessionPreferences.setLanguage(language)
    }

    override suspend fun logout() {
        sessionPreferences.clearSession()
    }
}
