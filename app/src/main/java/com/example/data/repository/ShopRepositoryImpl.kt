package com.example.data.repository

import androidx.room.withTransaction
import com.example.BuildConfig
import com.example.core.security.PasswordHasher
import com.example.core.util.Formatters
import com.example.data.local.AppDatabase
import com.example.data.local.AuditLogEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.FridayWinnerEntity
import com.example.data.local.LoyaltyTransactionEntity
import com.example.data.local.MemoEntity
import com.example.data.local.MemoHistoryEntity
import com.example.data.local.MemoItemEntity
import com.example.data.local.MonthlyArchiveEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PaymentAllocationEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentRequestEntity
import com.example.data.local.QuickServiceEntity
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionRole
import com.example.data.local.ShopSettingsEntity
import com.example.data.local.SupportMessageEntity
import com.example.data.local.SupportTicketEntity
import com.example.data.remote.SupabaseCloudSyncService
import com.example.domain.model.AppNotification
import com.example.domain.model.AuditLogRecord
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.LoyaltyTxRecord
import com.example.domain.model.LoyaltyTxType
import com.example.domain.model.MemoHistoryEntry
import com.example.domain.model.MemoItemLine
import com.example.domain.model.MemoRecord
import com.example.domain.model.MemoStatus
import com.example.domain.model.MonthlySummaryReport
import com.example.domain.model.PaymentAllocation
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.PaymentRequestStatus
import com.example.domain.model.QuickService
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportMessageRecord
import com.example.domain.model.SupportStatus
import com.example.domain.model.SupportTicketRecord
import com.example.domain.model.VerificationStatus
import com.example.domain.repository.CreateMemoInput
import com.example.domain.repository.MemoLineDraft
import com.example.domain.repository.RegistrationRequest
import com.example.domain.repository.ShopRepository
import com.example.domain.repository.SyncStatusInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

class ShopRepositoryImpl(
    private val db: AppDatabase,
    private val sessionPreferences: SessionPreferences? = null,
    private val cloudSyncService: SupabaseCloudSyncService? = null
) : ShopRepository {

    private val customerDao = db.customerDao()
    private val serviceDao = db.quickServiceDao()
    private val memoDao = db.memoDao()
    private val paymentDao = db.paymentDao()
    private val accountingSupportDao = db.accountingAndSupportDao()
    private val engagementAuditDao = db.engagementAndAuditDao()
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val services: Flow<List<QuickService>> = serviceDao.observeAll().map { list ->
        list.map {
            QuickService(
                id = it.id,
                name = it.name,
                unit = it.unit,
                defaultPrice = it.defaultPrice,
                isActive = it.isActive,
                createdAtMillis = it.createdAtMillis
            )
        }
    }

    override val memos: Flow<List<MemoRecord>> = combine(
        memoDao.observeAll(),
        memoDao.observeAllItems()
    ) { memoEntities, itemEntities ->
        val grouped = itemEntities.groupBy { it.memoInternalId }
        memoEntities.map { m -> m.toDomain(grouped[m.internalId].orEmpty()) }
    }

    override val payments: Flow<List<PaymentRecord>> = combine(
        paymentDao.observeAllPayments(),
        paymentDao.observeAllAllocations()
    ) { paymentEntities, allocEntities ->
        val grouped = allocEntities.groupBy { it.paymentId }
        paymentEntities.map { p -> p.toDomain(grouped[p.id].orEmpty()) }
    }

    override val paymentRequests: Flow<List<PaymentRequestRecord>> = paymentDao.observeAllRequests().map { list ->
        list.map { it.toDomain() }
    }

    override val supportTickets: Flow<List<SupportTicketRecord>> = combine(
        accountingSupportDao.observeAllTickets(),
        accountingSupportDao.observeAllMessages()
    ) { tickets, msgs ->
        val grouped = msgs.groupBy { it.ticketId }
        tickets.map { t -> t.toDomain(grouped[t.id].orEmpty()) }
    }

    override val loyaltyTransactions: Flow<List<LoyaltyTxRecord>> = engagementAuditDao.observeAllLoyalty().map { list ->
        list.map { it.toDomain() }
    }

    override val fridayWinners: Flow<List<FridayWinnerRecord>> = engagementAuditDao.observeFridayWinners().map { list ->
        list.map { it.toDomain() }
    }

    override val adminNotifications: Flow<List<AppNotification>> = engagementAuditDao.observeAdminNotifications().map { list ->
        list.map { it.toDomain() }
    }

    override val auditLogs: Flow<List<AuditLogRecord>> = engagementAuditDao.observeAuditLogs().map { list ->
        list.map { it.toDomain() }
    }

    override val settings: Flow<ShopSettings> = engagementAuditDao.observeSettings().map { entity ->
        entity?.toDomain() ?: ShopSettings()
    }

    override val monthlyArchives: Flow<List<MonthlySummaryReport>> = accountingSupportDao.observeArchives().map { list ->
        list.map {
            MonthlySummaryReport(
                yearMonth = it.yearMonth,
                workAmount = it.workAmount,
                memoCount = it.memoCount,
                totalCollection = it.totalCollection,
                outstandingDue = it.outstandingDue,
                previousMonthOutstanding = it.previousMonthOutstanding,
                carryForwardApproved = it.carryForwardApproved,
                approvedBy = it.approvedBy,
                approvedAtMillis = it.approvedAtMillis
            )
        }
    }

    override fun observeCustomerMemos(customerId: String): Flow<List<MemoRecord>> =
        memos.map { all -> all.filter { it.customerId == customerId } }

    override fun observeCustomerPayments(customerId: String): Flow<List<PaymentRecord>> =
        payments.map { all -> all.filter { it.customerId == customerId } }

    override fun observeCustomerPaymentRequests(customerId: String): Flow<List<PaymentRequestRecord>> =
        paymentDao.observeRequestsForCustomer(customerId).map { list -> list.map { it.toDomain() } }

    override fun observeCustomerTickets(customerId: String): Flow<List<SupportTicketRecord>> =
        supportTickets.map { all -> all.filter { it.customerId == customerId } }

    override fun observeCustomerLoyalty(customerId: String): Flow<List<LoyaltyTxRecord>> =
        engagementAuditDao.observeLoyaltyForCustomer(customerId).map { list -> list.map { it.toDomain() } }

    override fun observeCustomerNotifications(customerId: String): Flow<List<AppNotification>> =
        engagementAuditDao.observeCustomerNotifications(customerId).map { list -> list.map { it.toDomain() } }

    override fun observeMemoHistory(memoInternalId: String): Flow<List<MemoHistoryEntry>> =
        memoDao.observeHistoryForMemo(memoInternalId).map { list ->
            list.map { MemoHistoryEntry(it.id, it.memoInternalId, it.action, it.summary, it.actor, it.createdAtMillis) }
        }

    override suspend fun ensureDefaultsInitialized() = withContext(Dispatchers.IO) {
        if (engagementAuditDao.getSettings() == null) {
            engagementAuditDao.upsertSettings(ShopSettingsEntity())
        }
    }

    override suspend fun saveService(
        id: String?,
        name: String,
        unit: String,
        defaultPrice: Double,
        isActive: Boolean
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entity = QuickServiceEntity(
            id = id ?: UUID.randomUUID().toString(),
            name = name.trim(),
            unit = unit.trim().ifEmpty { "pcs" },
            defaultPrice = max(0.0, defaultPrice),
            isActive = isActive,
            createdAtMillis = now
        )
        serviceDao.upsert(entity)
        logAudit(
            action = if (id == null) "SERVICE_CREATED" else "SERVICE_UPDATED",
            entityType = "SERVICE",
            entityId = entity.id,
            oldValue = null,
            newValue = "${entity.name} (৳${entity.defaultPrice}/${entity.unit})",
            actor = "Admin"
        )
        scheduleBackgroundPush()
    }

    override suspend fun loadStandardTelecomServices() = withContext(Dispatchers.IO) {
        val existingNames = serviceDao.getAll().map { it.name.lowercase() }.toSet()
        val now = System.currentTimeMillis()
        val catalog = listOf(
            QuickServiceEntity(UUID.randomUUID().toString(), "B/W Print", "page", 10.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Color Print", "page", 20.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Passport Photo", "copy", 60.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Online Application", "app", 150.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Typing & Compose", "page", 40.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Photocopy", "page", 5.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Lamination", "sheet", 30.0, true, now),
            QuickServiceEntity(UUID.randomUUID().toString(), "Scan & Email", "file", 20.0, true, now)
        ).filter { it.name.lowercase() !in existingNames }

        if (catalog.isNotEmpty()) {
            serviceDao.insertAll(catalog)
            scheduleBackgroundPush()
        }
    }

    override suspend fun adminCreateCustomer(
        request: RegistrationRequest,
        autoVerify: Boolean
    ): Result<CustomerProfile> = withContext(Dispatchers.IO) {
        val normalizedMobile = Formatters.normalizeBangladeshMobile(request.mobileNumber)
        if (!Formatters.isValidBangladeshMobile(normalizedMobile)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Bangladesh mobile number."))
        }
        if (customerDao.getByMobile(normalizedMobile) != null) {
            return@withContext Result.failure(IllegalStateException("A customer with this mobile already exists."))
        }
        val count = customerDao.countCustomers()
        val code = "HT-${1001 + count}"
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(request.password, salt)
        val status = if (autoVerify) VerificationStatus.VERIFIED else VerificationStatus.PENDING_VERIFICATION
        val entity = CustomerEntity(
            id = UUID.randomUUID().toString(),
            customerCode = code,
            fullName = request.fullName.trim(),
            mobileNumber = normalizedMobile,
            passwordHash = hash,
            passwordSalt = salt,
            address = request.address.trim(),
            companyName = request.companyName?.trim()?.takeIf { it.isNotEmpty() },
            email = request.email?.trim()?.takeIf { it.isNotEmpty() },
            photoUri = request.photoUri,
            qrToken = PasswordHasher.generateOpaqueQrToken(),
            verificationStatus = status.name,
            ranking = CustomerRanking.NEW_CUSTOMER.name,
            createdAtMillis = System.currentTimeMillis()
        )
        customerDao.insert(entity)
        logAudit("CUSTOMER_CREATED_BY_ADMIN", "CUSTOMER", entity.id, null, "${entity.customerCode} ${entity.fullName}", "Admin")
        pushCustomerCreatedByAdmin(entity, request.password)
        Result.success(entity.toDomain())
    }

    override suspend fun adminUpdateCustomerInfo(
        customerId: String,
        fullName: String,
        address: String,
        companyName: String?,
        email: String?
    ) = withContext(Dispatchers.IO) {
        val existing = customerDao.getById(customerId) ?: return@withContext
        val updated = existing.copy(
            fullName = fullName.trim(),
            address = address.trim(),
            companyName = companyName?.trim()?.takeIf { it.isNotEmpty() },
            email = email?.trim()?.takeIf { it.isNotEmpty() }
        )
        customerDao.update(updated)
        logAudit("CUSTOMER_EDITED", "CUSTOMER", customerId, existing.fullName, updated.fullName, "Admin")
        scheduleBackgroundPush()
    }

    override suspend fun findCustomerByQrToken(qrToken: String): CustomerProfile? =
        withContext(Dispatchers.IO) {
            customerDao.findByQrToken(qrToken.trim())?.toDomain()
        }

    override suspend fun createMemo(input: CreateMemoInput, actor: String): Result<MemoRecord> =
        withContext(Dispatchers.IO) {
            if (input.lines.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Add at least one service item."))
            }
            val now = System.currentTimeMillis()
            val settings = engagementAuditDao.getSettings() ?: ShopSettingsEntity()

            val created = db.withTransaction {
                val customer = customerDao.getById(input.customerId)
                    ?: throw IllegalStateException("Customer not found.")
                if (customer.verificationStatus == VerificationStatus.BLOCKED.name) {
                    throw IllegalStateException("Customer account is blocked.")
                }

                val nextNumberInt = (memoDao.getMaxMemoNumberInt() ?: 0) + 1
                val memoNumber = "%04d".format(nextNumberInt)
                val internalId = UUID.randomUUID().toString()
                val yearMonth = Formatters.currentDhakaYearMonth(now)

                val lineItems = input.lines.map { line ->
                    val qty = max(1, line.quantity)
                    val rate = max(0.0, line.unitRate)
                    MemoItemEntity(
                        id = UUID.randomUUID().toString(),
                        memoInternalId = internalId,
                        serviceId = line.serviceId,
                        serviceName = line.serviceName.trim(),
                        unit = line.unit.ifBlank { "pcs" },
                        quantity = qty,
                        unitRate = rate,
                        lineTotal = qty * rate
                    )
                }

                val subtotal = lineItems.sumOf { it.lineTotal }
                val manualDiscount = max(0.0, input.manualDiscount)

                // Friday Lucky Customer benefit: 50% of first item/work up to ৳100, once per Friday
                var fridayDiscount = 0.0
                if (input.applyFridayDiscount && settings.fridayPromoEnabled && Formatters.isDhakaFriday(now)) {
                    val todayKey = Formatters.currentDhakaDateKey(now)
                    val winner = engagementAuditDao.getWinnerForDate(todayKey)
                    if (winner != null && winner.customerId == customer.id && !winner.discountRedeemed) {
                        val firstWorkAmount = lineItems.firstOrNull()?.lineTotal ?: 0.0
                        fridayDiscount = min(100.0, firstWorkAmount * 0.50)
                        engagementAuditDao.updateFridayWinner(
                            winner.copy(
                                discountRedeemed = true,
                                redeemedMemoId = internalId,
                                discountAmount = fridayDiscount
                            )
                        )
                    }
                }

                // Loyalty points redemption (Admin-controlled rate)
                var loyaltyDiscount = 0.0
                var pointsRedeemed = 0
                if (input.loyaltyPointsToRedeem > 0 && settings.redemptionEnabled &&
                    input.loyaltyPointsToRedeem >= settings.minRedemptionPoints &&
                    input.loyaltyPointsToRedeem <= settings.maxRedemptionPoints &&
                    input.loyaltyPointsToRedeem <= customer.loyaltyPoints
                ) {
                    val unitPoints = max(1, settings.loyaltyPointsPerRedemption)
                    loyaltyDiscount = (input.loyaltyPointsToRedeem.toDouble() / unitPoints) * settings.loyaltyDiscountValue
                    pointsRedeemed = input.loyaltyPointsToRedeem
                }

                val totalDiscount = min(subtotal, manualDiscount + fridayDiscount + loyaltyDiscount)
                val grandTotal = max(0.0, subtotal - totalDiscount)
                val initialPaid = min(grandTotal, max(0.0, input.initialPaidAmount))
                val due = max(0.0, grandTotal - initialPaid)
                val status = when {
                    due <= 0.0 -> MemoStatus.PAID
                    initialPaid > 0.0 -> MemoStatus.PARTIAL_PAID
                    else -> MemoStatus.UNPAID
                }

                val memoEntity = MemoEntity(
                    internalId = internalId,
                    memoNumber = memoNumber,
                    yearMonth = yearMonth,
                    customerId = customer.id,
                    customerCode = customer.customerCode,
                    customerName = customer.fullName,
                    customerMobile = customer.mobileNumber,
                    companyName = customer.companyName,
                    subtotal = subtotal,
                    discount = manualDiscount,
                    fridayDiscount = fridayDiscount,
                    loyaltyDiscount = loyaltyDiscount,
                    grandTotal = grandTotal,
                    paidAmount = initialPaid,
                    dueAmount = due,
                    status = status.name,
                    notes = input.notes?.trim()?.takeIf { it.isNotEmpty() },
                    createdBy = actor,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )

                memoDao.upsertMemo(memoEntity)
                memoDao.insertItems(lineItems)
                memoDao.insertHistory(
                    MemoHistoryEntity(
                        id = UUID.randomUUID().toString(),
                        memoInternalId = internalId,
                        action = "CREATED",
                        summary = "Memo #$memoNumber created • Total ${Formatters.formatTaka(grandTotal)}",
                        actor = actor,
                        createdAtMillis = now
                    )
                )

                if (pointsRedeemed > 0) {
                    engagementAuditDao.insertLoyalty(
                        LoyaltyTransactionEntity(
                            id = UUID.randomUUID().toString(),
                            customerId = customer.id,
                            pointsDelta = -pointsRedeemed,
                            type = LoyaltyTxType.REDEEMED.name,
                            referenceMemoId = internalId,
                            note = "Redeemed on Memo #$memoNumber (${Formatters.formatTaka(loyaltyDiscount)} off)",
                            actor = actor,
                            createdAtMillis = now
                        )
                    )
                }

                if (initialPaid > 0.0) {
                    val paymentId = UUID.randomUUID().toString()
                    paymentDao.insertPayment(
                        PaymentEntity(
                            id = paymentId,
                            customerId = customer.id,
                            customerCode = customer.customerCode,
                            customerName = customer.fullName,
                            amount = initialPaid,
                            method = input.initialPaymentMethod.name,
                            transactionRef = "MEMO-$memoNumber",
                            recordedBy = actor,
                            note = "Initial payment on Memo #$memoNumber",
                            createdAtMillis = now
                        )
                    )
                    paymentDao.insertAllocations(
                        listOf(
                            PaymentAllocationEntity(
                                id = UUID.randomUUID().toString(),
                                paymentId = paymentId,
                                memoInternalId = internalId,
                                memoNumber = memoNumber,
                                allocatedAmount = initialPaid,
                                createdAtMillis = now
                            )
                        )
                    )
                }

                recalculateCustomerMetrics(customer.id, now, actor)

                insertNotification(
                    recipientRole = "CUSTOMER",
                    recipientCustomerId = customer.id,
                    type = "NEW_MEMO",
                    title = "New Memo #$memoNumber",
                    body = "Amount: ${Formatters.formatTaka(grandTotal)} • Due: ${Formatters.formatTaka(due)}",
                    dedupeKey = "NEW_MEMO_$internalId",
                    now = now
                )

                logAudit(
                    action = "MEMO_CREATED",
                    entityType = "MEMO",
                    entityId = internalId,
                    oldValue = null,
                    newValue = "Memo #$memoNumber (${Formatters.formatTaka(grandTotal)}) for ${customer.customerCode}",
                    actor = actor
                )

                memoEntity.toDomain(lineItems)
            }
            scheduleBackgroundPush()
            Result.success(created)
        }

    override suspend fun editMemo(
        memoInternalId: String,
        input: CreateMemoInput,
        actor: String
    ): Result<MemoRecord> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val updated = db.withTransaction {
            val existing = memoDao.getById(memoInternalId)
                ?: throw IllegalStateException("Memo not found.")
            if (existing.status == MemoStatus.CANCELLED.name) {
                throw IllegalStateException("Cancelled memos cannot be edited.")
            }

            val lineItems = input.lines.map { line ->
                val qty = max(1, line.quantity)
                val rate = max(0.0, line.unitRate)
                MemoItemEntity(
                    id = UUID.randomUUID().toString(),
                    memoInternalId = memoInternalId,
                    serviceId = line.serviceId,
                    serviceName = line.serviceName.trim(),
                    unit = line.unit.ifBlank { "pcs" },
                    quantity = qty,
                    unitRate = rate,
                    lineTotal = qty * rate
                )
            }

            val subtotal = lineItems.sumOf { it.lineTotal }
            val manualDiscount = max(0.0, input.manualDiscount)
            val totalDiscount = min(subtotal, manualDiscount + existing.fridayDiscount + existing.loyaltyDiscount)
            val grandTotal = max(0.0, subtotal - totalDiscount)
            val paid = min(grandTotal, existing.paidAmount)
            val due = max(0.0, grandTotal - paid)
            val status = when {
                due <= 0.0 -> MemoStatus.PAID
                paid > 0.0 -> MemoStatus.PARTIAL_PAID
                else -> MemoStatus.UNPAID
            }

            val edited = existing.copy(
                subtotal = subtotal,
                discount = manualDiscount,
                grandTotal = grandTotal,
                paidAmount = paid,
                dueAmount = due,
                status = status.name,
                notes = input.notes?.trim()?.takeIf { it.isNotEmpty() },
                updatedAtMillis = now
            )

            memoDao.upsertMemo(edited)
            memoDao.deleteItemsForMemo(memoInternalId)
            memoDao.insertItems(lineItems)
            memoDao.insertHistory(
                MemoHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    memoInternalId = memoInternalId,
                    action = "EDITED",
                    summary = "Updated from ${Formatters.formatTaka(existing.grandTotal)} to ${Formatters.formatTaka(grandTotal)}",
                    actor = actor,
                    createdAtMillis = now
                )
            )

            recalculateCustomerMetrics(existing.customerId, now, actor)

            insertNotification(
                recipientRole = "CUSTOMER",
                recipientCustomerId = existing.customerId,
                type = "MEMO_CORRECTED",
                title = "Memo #${existing.memoNumber} Updated",
                body = "New total: ${Formatters.formatTaka(grandTotal)} • Due: ${Formatters.formatTaka(due)}",
                dedupeKey = "MEMO_EDIT_${memoInternalId}_$now",
                now = now
            )

            logAudit(
                action = "MEMO_EDITED",
                entityType = "MEMO",
                entityId = memoInternalId,
                oldValue = "Total ${Formatters.formatTaka(existing.grandTotal)}",
                newValue = "Total ${Formatters.formatTaka(grandTotal)}",
                actor = actor
            )

            edited.toDomain(lineItems)
        }
        scheduleBackgroundPush()
        Result.success(updated)
    }

    override suspend fun duplicateMemo(memoInternalId: String, actor: String): Result<MemoRecord> =
        withContext(Dispatchers.IO) {
            val source = memoDao.getById(memoInternalId)
                ?: return@withContext Result.failure(IllegalStateException("Memo not found."))
            val items = memoDao.getItemsForMemo(memoInternalId)
            createMemo(
                CreateMemoInput(
                    customerId = source.customerId,
                    lines = items.map {
                        MemoLineDraft(it.serviceId, it.serviceName, it.unit, it.quantity, it.unitRate)
                    },
                    manualDiscount = source.discount,
                    notes = source.notes
                ),
                actor = actor
            )
        }

    override suspend fun cancelMemo(memoInternalId: String, reason: String, actor: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                val existing = memoDao.getById(memoInternalId)
                    ?: throw IllegalStateException("Memo not found.")
                if (existing.status == MemoStatus.CANCELLED.name) {
                    throw IllegalStateException("Memo is already cancelled.")
                }

                val cancelled = existing.copy(
                    status = MemoStatus.CANCELLED.name,
                    dueAmount = 0.0,
                    updatedAtMillis = now
                )
                memoDao.upsertMemo(cancelled)
                memoDao.insertHistory(
                    MemoHistoryEntity(
                        id = UUID.randomUUID().toString(),
                        memoInternalId = memoInternalId,
                        action = "CANCELLED",
                        summary = "Cancelled: ${reason.ifBlank { "Admin cancellation" }}",
                        actor = actor,
                        createdAtMillis = now
                    )
                )

                // Recompute metrics & reverse loyalty points if earned balance dropped
                recalculateCustomerMetrics(existing.customerId, now, actor)

                insertNotification(
                    recipientRole = "CUSTOMER",
                    recipientCustomerId = existing.customerId,
                    type = "MEMO_CANCELLED",
                    title = "Memo #${existing.memoNumber} Cancelled",
                    body = reason.ifBlank { "This memo was cancelled by Hridoy Telecom." },
                    dedupeKey = "MEMO_CANCEL_$memoInternalId",
                    now = now
                )

                logAudit(
                    action = "MEMO_CANCELLED",
                    entityType = "MEMO",
                    entityId = memoInternalId,
                    oldValue = existing.status,
                    newValue = "CANCELLED ($reason)",
                    actor = actor
                )
            }
            scheduleBackgroundPush()
            Result.success(Unit)
        }

    override suspend fun recordMemoPrinted(memoInternalId: String, actor: String) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            memoDao.insertHistory(
                MemoHistoryEntity(
                    id = UUID.randomUUID().toString(),
                    memoInternalId = memoInternalId,
                    action = "PRINTED",
                    summary = "PDF generated / printed",
                    actor = actor,
                    createdAtMillis = now
                )
            )
            scheduleBackgroundPush()
        }

    override suspend fun recordPaymentFifo(
        customerId: String,
        amount: Double,
        method: PaymentMethod,
        transactionRef: String?,
        note: String?,
        isAdjustment: Boolean,
        actor: String
    ): Result<PaymentRecord> = withContext(Dispatchers.IO) {
        if (amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Payment amount must be greater than zero."))
        }
        val now = System.currentTimeMillis()
        val record = db.withTransaction {
            val customer = customerDao.getById(customerId)
                ?: throw IllegalStateException("Customer not found.")
            performFifoPaymentInternal(
                customer = customer,
                amount = amount,
                method = method,
                transactionRef = transactionRef,
                note = note,
                isAdjustment = isAdjustment,
                actor = actor,
                now = now
            )
        }
        scheduleBackgroundPush()
        Result.success(record)
    }

    private suspend fun performFifoPaymentInternal(
        customer: CustomerEntity,
        amount: Double,
        method: PaymentMethod,
        transactionRef: String?,
        note: String?,
        isAdjustment: Boolean,
        actor: String,
        now: Long
    ): PaymentRecord {
        val paymentId = UUID.randomUUID().toString()
        val paymentEntity = PaymentEntity(
            id = paymentId,
            customerId = customer.id,
            customerCode = customer.customerCode,
            customerName = customer.fullName,
            amount = amount,
            method = method.name,
            transactionRef = transactionRef?.trim()?.takeIf { it.isNotEmpty() },
            recordedBy = actor,
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            isAdjustment = isAdjustment,
            createdAtMillis = now
        )
        paymentDao.insertPayment(paymentEntity)

        // Strict FIFO allocation across oldest unpaid/partial memos
        var remaining = amount
        val allocations = mutableListOf<PaymentAllocationEntity>()
        val memosAsc = memoDao.getForCustomerAsc(customer.id)
            .filter { it.status == MemoStatus.UNPAID.name || it.status == MemoStatus.PARTIAL_PAID.name }

        for (memo in memosAsc) {
            if (remaining <= 0.0) break
            val alloc = min(remaining, memo.dueAmount)
            if (alloc > 0.0) {
                val newPaid = memo.paidAmount + alloc
                val newDue = max(0.0, memo.grandTotal - newPaid)
                val newStatus = if (newDue <= 0.0) MemoStatus.PAID else MemoStatus.PARTIAL_PAID
                memoDao.upsertMemo(
                    memo.copy(
                        paidAmount = newPaid,
                        dueAmount = newDue,
                        status = newStatus.name,
                        updatedAtMillis = now
                    )
                )
                allocations += PaymentAllocationEntity(
                    id = UUID.randomUUID().toString(),
                    paymentId = paymentId,
                    memoInternalId = memo.internalId,
                    memoNumber = memo.memoNumber,
                    allocatedAmount = alloc,
                    createdAtMillis = now
                )
                remaining -= alloc
            }
        }
        if (allocations.isNotEmpty()) {
            paymentDao.insertAllocations(allocations)
        }

        val updatedCustomer = recalculateCustomerMetrics(customer.id, now, actor)

        insertNotification(
            recipientRole = "CUSTOMER",
            recipientCustomerId = customer.id,
            type = "NEW_TRANSACTION",
            title = "Payment Received: ${Formatters.formatTaka(amount)}",
            body = "Method: ${method.name}. Remaining due: ${Formatters.formatTaka(updatedCustomer.totalDue)}.",
            dedupeKey = "PAYMENT_$paymentId",
            now = now
        )

        if (updatedCustomer.totalDue <= 0.0) {
            insertNotification(
                recipientRole = "CUSTOMER",
                recipientCustomerId = customer.id,
                type = "DUE_FULLY_PAID",
                title = "All Dues Cleared",
                body = "Thank you! Your outstanding balance at Hridoy Telecom is now ৳0.",
                dedupeKey = "DUE_CLEARED_${customer.id}_$now",
                now = now
            )
        }

        logAudit(
            action = if (isAdjustment) "PAYMENT_ADJUSTED" else "PAYMENT_RECORDED",
            entityType = "PAYMENT",
            entityId = paymentId,
            oldValue = "Due ${Formatters.formatTaka(customer.totalDue)}",
            newValue = "Paid ${Formatters.formatTaka(amount)} via ${method.name}; Due ${Formatters.formatTaka(updatedCustomer.totalDue)}",
            actor = actor
        )

        return paymentEntity.toDomain(allocations)
    }

    override suspend fun submitPaymentRequest(
        customerId: String,
        amount: Double,
        method: PaymentMethod,
        transactionRef: String,
        screenshotUri: String?,
        note: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid payment amount."))
        }
        val customer = customerDao.getById(customerId)
            ?: return@withContext Result.failure(IllegalStateException("Customer not found."))
        val now = System.currentTimeMillis()
        val reqId = UUID.randomUUID().toString()
        paymentDao.upsertRequest(
            PaymentRequestEntity(
                id = reqId,
                customerId = customer.id,
                customerCode = customer.customerCode,
                customerName = customer.fullName,
                amount = amount,
                method = method.name,
                transactionRef = transactionRef.trim(),
                screenshotUri = screenshotUri,
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                status = PaymentRequestStatus.PENDING.name,
                createdAtMillis = now
            )
        )
        insertNotification(
            recipientRole = "ADMIN",
            recipientCustomerId = null,
            type = "PAYMENT_REQUEST",
            title = "Payment Request from ${customer.fullName}",
            body = "${Formatters.formatTaka(amount)} via ${method.name} (${transactionRef.trim()})",
            dedupeKey = "ADMIN_PAY_REQ_$reqId",
            now = now
        )
        scheduleBackgroundPush()
        Result.success(Unit)
    }

    override suspend fun approvePaymentRequest(requestId: String, actor: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                val req = paymentDao.getRequestById(requestId)
                    ?: throw IllegalStateException("Payment request not found.")
                if (req.status != PaymentRequestStatus.PENDING.name) {
                    throw IllegalStateException("This payment request has already been processed.")
                }
                val customer = customerDao.getById(req.customerId)
                    ?: throw IllegalStateException("Customer not found.")

                paymentDao.upsertRequest(
                    req.copy(
                        status = PaymentRequestStatus.APPROVED.name,
                        reviewedBy = actor,
                        reviewedAtMillis = now
                    )
                )

                val method = PaymentMethod.entries.firstOrNull { it.name == req.method } ?: PaymentMethod.OTHER
                performFifoPaymentInternal(
                    customer = customer,
                    amount = req.amount,
                    method = method,
                    transactionRef = req.transactionRef,
                    note = req.note ?: "Approved payment request",
                    isAdjustment = false,
                    actor = actor,
                    now = now
                )

                insertNotification(
                    recipientRole = "CUSTOMER",
                    recipientCustomerId = customer.id,
                    type = "PAYMENT_APPROVED",
                    title = "Payment Approved",
                    body = "Your ${Formatters.formatTaka(req.amount)} (${req.method}) payment has been verified and applied.",
                    dedupeKey = "PAY_REQ_APPROVED_$requestId",
                    now = now
                )

                logAudit(
                    action = "PAYMENT_REQUEST_APPROVED",
                    entityType = "PAYMENT_REQUEST",
                    entityId = requestId,
                    oldValue = "PENDING",
                    newValue = "APPROVED (${Formatters.formatTaka(req.amount)})",
                    actor = actor
                )
            }
            scheduleBackgroundPush()
            Result.success(Unit)
        }

    override suspend fun rejectPaymentRequest(requestId: String, reason: String, actor: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                val req = paymentDao.getRequestById(requestId)
                    ?: throw IllegalStateException("Payment request not found.")
                if (req.status != PaymentRequestStatus.PENDING.name) {
                    throw IllegalStateException("This payment request has already been processed.")
                }
                val cleanReason = reason.trim().ifEmpty { "Verification could not be matched." }
                paymentDao.upsertRequest(
                    req.copy(
                        status = PaymentRequestStatus.REJECTED.name,
                        rejectionReason = cleanReason,
                        reviewedBy = actor,
                        reviewedAtMillis = now
                    )
                )
                insertNotification(
                    recipientRole = "CUSTOMER",
                    recipientCustomerId = req.customerId,
                    type = "PAYMENT_REJECTED",
                    title = "Payment Request Rejected",
                    body = cleanReason,
                    dedupeKey = "PAY_REQ_REJECTED_$requestId",
                    now = now
                )
                logAudit(
                    action = "PAYMENT_REQUEST_REJECTED",
                    entityType = "PAYMENT_REQUEST",
                    entityId = requestId,
                    oldValue = "PENDING",
                    newValue = "REJECTED ($cleanReason)",
                    actor = actor
                )
            }
            scheduleBackgroundPush()
            Result.success(Unit)
        }

    override suspend fun approveCarryForward(yearMonth: String, actor: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            db.withTransaction {
                val allMemos = memoDao.getAll().filter { it.status != MemoStatus.CANCELLED.name }
                val monthMemos = allMemos.filter { it.yearMonth == yearMonth }
                val prevMonth = Formatters.previousYearMonth(yearMonth)
                val prevOutstanding = allMemos.filter { it.yearMonth <= prevMonth }.sumOf { it.dueAmount }

                val workAmount = monthMemos.sumOf { it.grandTotal }
                val collection = monthMemos.sumOf { it.paidAmount }
                val outstanding = monthMemos.sumOf { it.dueAmount }

                val existing = accountingSupportDao.getArchiveByMonth(yearMonth)
                val archive = MonthlyArchiveEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    yearMonth = yearMonth,
                    workAmount = workAmount,
                    memoCount = monthMemos.size,
                    totalCollection = collection,
                    outstandingDue = outstanding,
                    previousMonthOutstanding = prevOutstanding,
                    carryForwardApproved = true,
                    approvedBy = actor,
                    approvedAtMillis = now,
                    createdAtMillis = existing?.createdAtMillis ?: now
                )
                accountingSupportDao.upsertArchive(archive)

                logAudit(
                    action = "CARRY_FORWARD_APPROVED",
                    entityType = "MONTHLY_ARCHIVE",
                    entityId = yearMonth,
                    oldValue = existing?.carryForwardApproved?.toString() ?: "false",
                    newValue = "true (Prior Due: ${Formatters.formatTaka(prevOutstanding)})",
                    actor = actor
                )
            }
            scheduleBackgroundPush()
            Result.success(Unit)
        }

    override suspend fun createSupportTicket(
        customerId: String,
        category: SupportCategory,
        subject: String,
        initialMessage: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val customer = customerDao.getById(customerId)
            ?: return@withContext Result.failure(IllegalStateException("Customer not found."))
        val now = System.currentTimeMillis()
        val ticketId = UUID.randomUUID().toString()
        accountingSupportDao.upsertTicket(
            SupportTicketEntity(
                id = ticketId,
                customerId = customer.id,
                customerCode = customer.customerCode,
                customerName = customer.fullName,
                category = category.name,
                subject = subject.trim(),
                status = SupportStatus.OPEN.name,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
        accountingSupportDao.insertMessage(
            SupportMessageEntity(
                id = UUID.randomUUID().toString(),
                ticketId = ticketId,
                senderRole = "CUSTOMER",
                senderName = customer.fullName,
                message = initialMessage.trim(),
                createdAtMillis = now
            )
        )
        insertNotification(
            recipientRole = "ADMIN",
            recipientCustomerId = null,
            type = "SUPPORT_TICKET",
            title = "Support Request: ${subject.trim()}",
            body = "${customer.fullName} (${customer.customerCode})",
            dedupeKey = "ADMIN_TICKET_$ticketId",
            now = now
        )
        scheduleBackgroundPush()
        Result.success(Unit)
    }

    override suspend fun replySupportTicket(
        ticketId: String,
        senderRole: String,
        senderName: String,
        message: String,
        newStatus: SupportStatus?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val ticket = accountingSupportDao.getTicketById(ticketId)
            ?: return@withContext Result.failure(IllegalStateException("Support ticket not found."))

        if (message.trim().isNotEmpty()) {
            accountingSupportDao.insertMessage(
                SupportMessageEntity(
                    id = UUID.randomUUID().toString(),
                    ticketId = ticketId,
                    senderRole = senderRole,
                    senderName = senderName,
                    message = message.trim(),
                    createdAtMillis = now
                )
            )
        }

        val updatedStatus = newStatus?.name ?: if (senderRole == "ADMIN") SupportStatus.PENDING.name else ticket.status
        accountingSupportDao.upsertTicket(
            ticket.copy(status = updatedStatus, updatedAtMillis = now)
        )

        if (senderRole == "ADMIN") {
            insertNotification(
                recipientRole = "CUSTOMER",
                recipientCustomerId = ticket.customerId,
                type = "SUPPORT_REPLY",
                title = "Support Reply: ${ticket.subject}",
                body = message.trim().ifEmpty { "Ticket status updated to $updatedStatus" },
                dedupeKey = "SUPPORT_REPLY_${ticketId}_$now",
                now = now
            )
        }
        scheduleBackgroundPush()
        Result.success(Unit)
    }

    override suspend fun adjustLoyaltyPoints(
        customerId: String,
        pointsDelta: Int,
        note: String,
        actor: String
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            engagementAuditDao.insertLoyalty(
                LoyaltyTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    customerId = customerId,
                    pointsDelta = pointsDelta,
                    type = LoyaltyTxType.ADMIN_ADJUSTMENT.name,
                    referenceMemoId = null,
                    note = note.trim().ifEmpty { "Admin points adjustment" },
                    actor = actor,
                    createdAtMillis = now
                )
            )
            val customer = customerDao.getById(customerId) ?: return@withTransaction
            val newPoints = max(0, customer.loyaltyPoints + pointsDelta)
            customerDao.update(customer.copy(loyaltyPoints = newPoints))
            logAudit(
                action = "LOYALTY_ADJUSTED",
                entityType = "CUSTOMER",
                entityId = customerId,
                oldValue = "${customer.loyaltyPoints} pts",
                newValue = "$newPoints pts ($note)",
                actor = actor
            )
        }
        scheduleBackgroundPush()
    }

    override suspend fun runFridayLuckyDraw(actor: String): Result<FridayWinnerRecord> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val dateKey = Formatters.currentDhakaDateKey(now)
            val settings = engagementAuditDao.getSettings() ?: ShopSettingsEntity()
            if (!settings.fridayPromoEnabled) {
                return@withContext Result.failure(IllegalStateException("Friday Lucky Customer promotion is currently disabled in Settings."))
            }

            val existing = engagementAuditDao.getWinnerForDate(dateKey)
            if (existing != null) {
                return@withContext Result.success(existing.toDomain())
            }

            val eligible = customerDao.getAll().filter {
                it.verificationStatus != VerificationStatus.BLOCKED.name
            }
            if (eligible.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No eligible active customers available."))
            }

            val picked = eligible[SecureRandom().nextInt(eligible.size)]
            val winner = FridayWinnerEntity(
                id = UUID.randomUUID().toString(),
                fridayDateKey = dateKey,
                customerId = picked.id,
                customerCode = picked.customerCode,
                customerName = picked.fullName,
                customerMobile = picked.mobileNumber,
                selectedAtMillis = now
            )

            val insertedRow = engagementAuditDao.insertFridayWinner(winner)
            val finalWinner = if (insertedRow == -1L) {
                engagementAuditDao.getWinnerForDate(dateKey) ?: winner
            } else {
                insertNotification(
                    recipientRole = "CUSTOMER",
                    recipientCustomerId = picked.id,
                    type = "FRIDAY_LUCKY",
                    title = "Friday Lucky Customer!",
                    body = "Congratulations ${picked.fullName}! Enjoy 50% off (max ৳100) on your first service on $dateKey.",
                    dedupeKey = "FRIDAY_LUCKY_$dateKey",
                    now = now
                )
                insertNotification(
                    recipientRole = "ADMIN",
                    recipientCustomerId = null,
                    type = "FRIDAY_LUCKY_ADMIN",
                    title = "Friday Lucky Winner Selected",
                    body = "${picked.fullName} (${picked.customerCode}) selected for $dateKey.",
                    dedupeKey = "FRIDAY_LUCKY_ADMIN_$dateKey",
                    now = now
                )
                logAudit(
                    action = "FRIDAY_WINNER_SELECTED",
                    entityType = "FRIDAY_WINNER",
                    entityId = dateKey,
                    oldValue = null,
                    newValue = "${picked.customerCode} ${picked.fullName}",
                    actor = actor
                )
                winner
            }

            scheduleBackgroundPush()
            Result.success(finalWinner.toDomain())
        }

    override suspend fun sendDailyDueRemindersIfNeeded() = withContext(Dispatchers.IO) {
        val settings = engagementAuditDao.getSettings() ?: ShopSettingsEntity()
        if (!settings.dailyReminderEnabled) return@withContext

        val now = System.currentTimeMillis()
        val dateKey = Formatters.currentDhakaDateKey(now)
        val customersWithDue = customerDao.getAll().filter {
            it.totalDue > 0.0 && it.verificationStatus != VerificationStatus.BLOCKED.name
        }

        for (c in customersWithDue) {
            insertNotification(
                recipientRole = "CUSTOMER",
                recipientCustomerId = c.id,
                type = "DAILY_DUE_REMINDER",
                title = "Due Balance Reminder",
                body = "Your current outstanding due at Hridoy Telecom is ${Formatters.formatTaka(c.totalDue)}.",
                dedupeKey = "DAILY_DUE_${dateKey}_${c.id}",
                now = now
            )
        }
    }

    override suspend fun sendMonthEndRemindersIfNeeded() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!Formatters.isNearMonthEnd(now)) return@withContext
        val ym = Formatters.currentDhakaYearMonth(now)
        insertNotification(
            recipientRole = "CUSTOMER",
            recipientCustomerId = null,
            type = "MONTH_END_REMINDER",
            title = "Month-End Invoice Review",
            body = "Please review and download your ${Formatters.formatYearMonthDisplay(ym)} memos before download access expires 2 days after month-end.",
            dedupeKey = "MONTH_END_ALL_$ym",
            now = now
        )
    }

    override suspend fun sendAnnouncement(
        title: String,
        body: String,
        targetCustomerId: String?,
        targetRanking: CustomerRanking?,
        actor: String
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val allCustomers = customerDao.getAll()
        val targets = when {
            targetCustomerId != null -> allCustomers.filter { it.id == targetCustomerId }
            targetRanking != null -> allCustomers.filter { it.ranking == targetRanking.name }
            else -> emptyList()
        }

        if (targetCustomerId == null && targetRanking == null) {
            insertNotification(
                recipientRole = "CUSTOMER",
                recipientCustomerId = null,
                type = "ANNOUNCEMENT",
                title = title.trim(),
                body = body.trim(),
                dedupeKey = "ANN_ALL_$now",
                now = now
            )
        } else {
            targets.forEach { c ->
                insertNotification(
                    recipientRole = "CUSTOMER",
                    recipientCustomerId = c.id,
                    type = "ANNOUNCEMENT",
                    title = title.trim(),
                    body = body.trim(),
                    dedupeKey = "ANN_${c.id}_$now",
                    now = now
                )
            }
        }
        logAudit("ANNOUNCEMENT_SENT", "NOTIFICATION", "$now", null, title.trim(), actor)
        scheduleBackgroundPush()
    }

    override suspend fun markNotificationRead(notificationId: String) = withContext(Dispatchers.IO) {
        engagementAuditDao.markNotificationRead(notificationId)
        scheduleBackgroundPush()
    }

    override suspend fun markAllNotificationsRead(role: String, customerId: String?) =
        withContext(Dispatchers.IO) {
            engagementAuditDao.markAllRead(role, customerId)
            scheduleBackgroundPush()
        }

    override suspend fun saveSettings(newSettings: ShopSettings, actor: String) =
        withContext(Dispatchers.IO) {
            val entity = ShopSettingsEntity(
                id = 1,
                shopName = newSettings.shopName.trim().ifEmpty { "HRIDOY TELECOM" },
                shopMobile = newSettings.shopMobile.trim(),
                shopAddress = newSettings.shopAddress.trim(),
                shopEmail = newSettings.shopEmail.trim(),
                regularThreshold = max(0.0, newSettings.regularThreshold),
                vipThreshold = max(0.0, newSettings.vipThreshold),
                highDueThreshold = max(0.0, newSettings.highDueThreshold),
                loyaltyPointsPerRedemption = max(1, newSettings.loyaltyPointsPerRedemption),
                loyaltyDiscountValue = max(0.0, newSettings.loyaltyDiscountValue),
                minRedemptionPoints = max(1, newSettings.minRedemptionPoints),
                maxRedemptionPoints = max(newSettings.minRedemptionPoints, newSettings.maxRedemptionPoints),
                redemptionEnabled = newSettings.redemptionEnabled,
                fridayPromoEnabled = newSettings.fridayPromoEnabled,
                dailyReminderEnabled = newSettings.dailyReminderEnabled,
                whatsappBusinessNote = newSettings.whatsappBusinessNote.trim()
            )
            engagementAuditDao.upsertSettings(entity)

            // Re-evaluate customer rankings under updated thresholds
            val now = System.currentTimeMillis()
            customerDao.getAll().forEach { c ->
                recalculateCustomerMetrics(c.id, now, actor)
            }

            logAudit("SETTINGS_UPDATED", "APP_SETTINGS", "1", null, entity.shopName, actor)
            scheduleBackgroundPush()
        }

    override suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        buildFullSnapshotJson(includeLocalAuthSecrets = true).toString(2)
    }

    override suspend fun restoreFullBackupJson(jsonString: String, actor: String): Result<Int> =
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject(jsonString)
                val restoredCount = db.withTransaction {
                    val count = mergeSnapshotJsonIntoRoom(root, isCloudPull = false)
                    logAudit("BACKUP_RESTORED", "SYSTEM", "backup", null, "Restored $count records", actor)
                    count
                }
                scheduleBackgroundPush()
                Result.success(restoredCount)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun syncWithSupabaseIfConfigured(): SyncStatusInfo = withContext(Dispatchers.IO) {
        val cloud = cloudSyncService
        if (cloud == null || !cloud.isConfigured()) {
            return@withContext SyncStatusInfo(
                isSupabaseConfigured = false,
                lastSyncedMillis = null,
                message = "Local SQLite active. Configure SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets for cloud sync."
            )
        }

        val health = cloud.checkHealth()
        if (!health.reachable || !health.schemaReady) {
            return@withContext SyncStatusInfo(
                isSupabaseConfigured = true,
                lastSyncedMillis = sessionPreferences?.getLastCloudSync(),
                message = health.message
            )
        }

        val prefs = sessionPreferences
        val token = prefs?.getCloudToken()
        val session = prefs?.activeSession?.first()
        if (token.isNullOrBlank() || session == null) {
            return@withContext SyncStatusInfo(
                isSupabaseConfigured = true,
                lastSyncedMillis = prefs?.getLastCloudSync(),
                message = "Supabase cloud tables active. Sign in to sync your account."
            )
        }

        // 1. Push local changes to Supabase
        val pushPayload = buildScopedPushPayload(session.role, session.userId)
        val pushResp = cloud.syncPush(token, pushPayload)
        if (pushResp.isFailure) {
            return@withContext SyncStatusInfo(
                isSupabaseConfigured = true,
                lastSyncedMillis = prefs.getLastCloudSync(),
                message = "Cloud push failed: ${pushResp.exceptionOrNull()?.localizedMessage}"
            )
        }

        // 2. Pull authoritative cloud state back into Room
        val pullResp = cloud.syncPull(token)
        if (pullResp.isFailure) {
            return@withContext SyncStatusInfo(
                isSupabaseConfigured = true,
                lastSyncedMillis = prefs.getLastCloudSync(),
                message = "Cloud pull failed: ${pullResp.exceptionOrNull()?.localizedMessage}"
            )
        }

        val pullJson = pullResp.getOrThrow()
        if (!pullJson.optBoolean("ok", false)) {
            return@withContext SyncStatusInfo(
                isSupabaseConfigured = true,
                lastSyncedMillis = prefs.getLastCloudSync(),
                message = "Cloud session expired (${pullJson.optString("error")}). Please sign in again."
            )
        }

        db.withTransaction {
            mergeSnapshotJsonIntoRoom(pullJson, isCloudPull = true)
        }

        val syncedAt = System.currentTimeMillis()
        prefs.saveLastCloudSync(syncedAt)
        SyncStatusInfo(
            isSupabaseConfigured = true,
            lastSyncedMillis = syncedAt,
            message = "Two-way cloud sync complete (${Formatters.formatDhakaDateTime(syncedAt)})."
        )
    }

    private fun scheduleBackgroundPush() {
        val cloud = cloudSyncService ?: return
        val prefs = sessionPreferences ?: return
        if (!cloud.isConfigured()) return
        syncScope.launch {
            try {
                val token = prefs.getCloudToken() ?: return@launch
                val session = prefs.activeSession.first() ?: return@launch
                val payload = buildScopedPushPayload(session.role, session.userId)
                val resp = cloud.syncPush(token, payload)
                if (resp.isSuccess && resp.getOrThrow().optBoolean("ok", false)) {
                    prefs.saveLastCloudSync(System.currentTimeMillis())
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun pushCustomerCreatedByAdmin(entity: CustomerEntity, plainPassword: String) {
        val cloud = cloudSyncService ?: return
        val prefs = sessionPreferences ?: return
        if (!cloud.isConfigured()) return
        syncScope.launch {
            try {
                val token = prefs.getCloudToken() ?: return@launch
                val custJson = customerToJson(entity, includeLocalAuthSecrets = false).apply {
                    put("plainPassword", plainPassword)
                }
                val payload = JSONObject().put("customers", JSONArray().put(custJson))
                cloud.syncPush(token, payload)
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun buildScopedPushPayload(role: SessionRole, userId: String): JSONObject {
        if (role == SessionRole.ADMIN) {
            return buildFullSnapshotJson(includeLocalAuthSecrets = false)
        }
        val customer = customerDao.getById(userId)
        val root = JSONObject()
        if (customer != null) {
            root.put("profileUpdate", JSONObject().apply {
                put("fullName", customer.fullName)
                put("address", customer.address)
                put("companyName", customer.companyName ?: "")
                put("email", customer.email ?: "")
            })
        }
        val reqsArr = JSONArray()
        paymentDao.getAllRequests().filter { it.customerId == userId }.forEach { r ->
            reqsArr.put(JSONObject().apply {
                put("id", r.id); put("customerId", r.customerId)
                put("customerCode", r.customerCode); put("customerName", r.customerName)
                put("amount", r.amount); put("method", r.method)
                put("transactionRef", r.transactionRef); put("screenshotUri", r.screenshotUri ?: "")
                put("note", r.note ?: ""); put("status", r.status)
                put("createdAtMillis", r.createdAtMillis)
            })
        }
        root.put("paymentRequests", reqsArr)

        val ticketsArr = JSONArray()
        val myTicketIds = mutableSetOf<String>()
        accountingSupportDao.getAllTickets().filter { it.customerId == userId }.forEach { t ->
            myTicketIds += t.id
            ticketsArr.put(JSONObject().apply {
                put("id", t.id); put("customerId", t.customerId)
                put("customerCode", t.customerCode); put("customerName", t.customerName)
                put("category", t.category); put("subject", t.subject)
                put("status", t.status); put("createdAtMillis", t.createdAtMillis)
                put("updatedAtMillis", t.updatedAtMillis)
            })
        }
        root.put("supportTickets", ticketsArr)

        val msgsArr = JSONArray()
        accountingSupportDao.getAllMessages()
            .filter { it.ticketId in myTicketIds && it.senderRole == "CUSTOMER" }
            .forEach { m ->
                msgsArr.put(JSONObject().apply {
                    put("id", m.id); put("ticketId", m.ticketId)
                    put("senderRole", m.senderRole); put("senderName", m.senderName)
                    put("message", m.message); put("createdAtMillis", m.createdAtMillis)
                })
            }
        root.put("supportMessages", msgsArr)

        val notifsArr = JSONArray()
        engagementAuditDao.getAllNotifications()
            .filter { it.recipientCustomerId == userId && it.isRead }
            .forEach { n ->
                notifsArr.put(JSONObject().apply {
                    put("id", n.id); put("isRead", true)
                })
            }
        root.put("notifications", notifsArr)
        return root
    }

    private suspend fun buildFullSnapshotJson(includeLocalAuthSecrets: Boolean): JSONObject {
        val root = JSONObject()
        root.put("version", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("timezone", "Asia/Dhaka")

        val sEntity = engagementAuditDao.getSettings() ?: ShopSettingsEntity()
        root.put("settings", JSONObject().apply {
            put("shopName", sEntity.shopName)
            put("shopMobile", sEntity.shopMobile)
            put("shopAddress", sEntity.shopAddress)
            put("shopEmail", sEntity.shopEmail)
            put("regularThreshold", sEntity.regularThreshold)
            put("vipThreshold", sEntity.vipThreshold)
            put("highDueThreshold", sEntity.highDueThreshold)
            put("loyaltyPointsPerRedemption", sEntity.loyaltyPointsPerRedemption)
            put("loyaltyDiscountValue", sEntity.loyaltyDiscountValue)
            put("minRedemptionPoints", sEntity.minRedemptionPoints)
            put("maxRedemptionPoints", sEntity.maxRedemptionPoints)
            put("redemptionEnabled", sEntity.redemptionEnabled)
            put("fridayPromoEnabled", sEntity.fridayPromoEnabled)
            put("dailyReminderEnabled", sEntity.dailyReminderEnabled)
            put("whatsappBusinessNote", sEntity.whatsappBusinessNote)
        })

        val servicesArr = JSONArray()
        serviceDao.getAll().forEach { s ->
            servicesArr.put(JSONObject().apply {
                put("id", s.id); put("name", s.name); put("unit", s.unit)
                put("defaultPrice", s.defaultPrice); put("isActive", s.isActive); put("createdAtMillis", s.createdAtMillis)
            })
        }
        root.put("services", servicesArr)

        val customersArr = JSONArray()
        customerDao.getAll().forEach { c ->
            customersArr.put(customerToJson(c, includeLocalAuthSecrets))
        }
        root.put("customers", customersArr)

        val memosArr = JSONArray()
        memoDao.getAll().forEach { m ->
            memosArr.put(JSONObject().apply {
                put("internalId", m.internalId); put("memoNumber", m.memoNumber); put("yearMonth", m.yearMonth)
                put("customerId", m.customerId); put("customerCode", m.customerCode); put("customerName", m.customerName)
                put("customerMobile", m.customerMobile); put("companyName", m.companyName ?: "")
                put("subtotal", m.subtotal); put("discount", m.discount); put("fridayDiscount", m.fridayDiscount)
                put("loyaltyDiscount", m.loyaltyDiscount); put("grandTotal", m.grandTotal)
                put("paidAmount", m.paidAmount); put("dueAmount", m.dueAmount); put("status", m.status)
                put("notes", m.notes ?: ""); put("createdBy", m.createdBy)
                put("createdAtMillis", m.createdAtMillis); put("updatedAtMillis", m.updatedAtMillis)
            })
        }
        root.put("memos", memosArr)

        val itemsArr = JSONArray()
        memoDao.getAllItems().forEach { i ->
            itemsArr.put(JSONObject().apply {
                put("id", i.id); put("memoInternalId", i.memoInternalId); put("serviceId", i.serviceId ?: "")
                put("serviceName", i.serviceName); put("unit", i.unit); put("quantity", i.quantity)
                put("unitRate", i.unitRate); put("lineTotal", i.lineTotal)
            })
        }
        root.put("memoItems", itemsArr)

        val historyArr = JSONArray()
        memoDao.getAllHistory().forEach { h ->
            historyArr.put(JSONObject().apply {
                put("id", h.id); put("memoInternalId", h.memoInternalId)
                put("action", h.action); put("summary", h.summary)
                put("actor", h.actor); put("createdAtMillis", h.createdAtMillis)
            })
        }
        root.put("memoHistory", historyArr)

        val paymentsArr = JSONArray()
        paymentDao.getAllPayments().forEach { p ->
            paymentsArr.put(JSONObject().apply {
                put("id", p.id); put("customerId", p.customerId); put("customerCode", p.customerCode)
                put("customerName", p.customerName); put("amount", p.amount); put("method", p.method)
                put("transactionRef", p.transactionRef ?: ""); put("recordedBy", p.recordedBy)
                put("note", p.note ?: ""); put("isAdjustment", p.isAdjustment); put("createdAtMillis", p.createdAtMillis)
            })
        }
        root.put("payments", paymentsArr)

        val allocsArr = JSONArray()
        paymentDao.getAllAllocations().forEach { a ->
            allocsArr.put(JSONObject().apply {
                put("id", a.id); put("paymentId", a.paymentId)
                put("memoInternalId", a.memoInternalId); put("memoNumber", a.memoNumber)
                put("allocatedAmount", a.allocatedAmount); put("createdAtMillis", a.createdAtMillis)
            })
        }
        root.put("paymentAllocations", allocsArr)

        val reqsArr = JSONArray()
        paymentDao.getAllRequests().forEach { r ->
            reqsArr.put(JSONObject().apply {
                put("id", r.id); put("customerId", r.customerId)
                put("customerCode", r.customerCode); put("customerName", r.customerName)
                put("amount", r.amount); put("method", r.method)
                put("transactionRef", r.transactionRef); put("screenshotUri", r.screenshotUri ?: "")
                put("note", r.note ?: ""); put("status", r.status)
                put("rejectionReason", r.rejectionReason ?: ""); put("reviewedBy", r.reviewedBy ?: "")
                if (r.reviewedAtMillis != null) put("reviewedAtMillis", r.reviewedAtMillis)
                put("createdAtMillis", r.createdAtMillis)
            })
        }
        root.put("paymentRequests", reqsArr)

        val archivesArr = JSONArray()
        accountingSupportDao.getAllArchives().forEach { ar ->
            archivesArr.put(JSONObject().apply {
                put("id", ar.id); put("yearMonth", ar.yearMonth)
                put("workAmount", ar.workAmount); put("memoCount", ar.memoCount)
                put("totalCollection", ar.totalCollection); put("outstandingDue", ar.outstandingDue)
                put("previousMonthOutstanding", ar.previousMonthOutstanding)
                put("carryForwardApproved", ar.carryForwardApproved)
                put("approvedBy", ar.approvedBy ?: "")
                if (ar.approvedAtMillis != null) put("approvedAtMillis", ar.approvedAtMillis)
                put("createdAtMillis", ar.createdAtMillis)
            })
        }
        root.put("monthlyArchives", archivesArr)

        val ticketsArr = JSONArray()
        accountingSupportDao.getAllTickets().forEach { t ->
            ticketsArr.put(JSONObject().apply {
                put("id", t.id); put("customerId", t.customerId)
                put("customerCode", t.customerCode); put("customerName", t.customerName)
                put("category", t.category); put("subject", t.subject)
                put("status", t.status); put("createdAtMillis", t.createdAtMillis)
                put("updatedAtMillis", t.updatedAtMillis)
            })
        }
        root.put("supportTickets", ticketsArr)

        val msgsArr = JSONArray()
        accountingSupportDao.getAllMessages().forEach { m ->
            msgsArr.put(JSONObject().apply {
                put("id", m.id); put("ticketId", m.ticketId)
                put("senderRole", m.senderRole); put("senderName", m.senderName)
                put("message", m.message); put("createdAtMillis", m.createdAtMillis)
            })
        }
        root.put("supportMessages", msgsArr)

        val loyaltyArr = JSONArray()
        engagementAuditDao.getAllLoyalty().forEach { l ->
            loyaltyArr.put(JSONObject().apply {
                put("id", l.id); put("customerId", l.customerId)
                put("pointsDelta", l.pointsDelta); put("type", l.type)
                put("referenceMemoId", l.referenceMemoId ?: ""); put("note", l.note)
                put("actor", l.actor); put("createdAtMillis", l.createdAtMillis)
            })
        }
        root.put("loyaltyTransactions", loyaltyArr)

        val winnersArr = JSONArray()
        engagementAuditDao.getAllFridayWinners().forEach { w ->
            winnersArr.put(JSONObject().apply {
                put("id", w.id); put("fridayDateKey", w.fridayDateKey)
                put("customerId", w.customerId); put("customerCode", w.customerCode)
                put("customerName", w.customerName); put("customerMobile", w.customerMobile)
                put("discountRedeemed", w.discountRedeemed)
                put("redeemedMemoId", w.redeemedMemoId ?: "")
                put("discountAmount", w.discountAmount); put("selectedAtMillis", w.selectedAtMillis)
            })
        }
        root.put("fridayWinners", winnersArr)

        val notifsArr = JSONArray()
        engagementAuditDao.getAllNotifications().forEach { n ->
            notifsArr.put(JSONObject().apply {
                put("id", n.id); put("recipientRole", n.recipientRole)
                put("recipientCustomerId", n.recipientCustomerId ?: "")
                put("type", n.type); put("title", n.title); put("body", n.body)
                put("isRead", n.isRead); put("dedupeKey", n.dedupeKey)
                put("createdAtMillis", n.createdAtMillis)
            })
        }
        root.put("notifications", notifsArr)

        val auditArr = JSONArray()
        engagementAuditDao.getAllAuditLogs().forEach { a ->
            auditArr.put(JSONObject().apply {
                put("id", a.id); put("action", a.action); put("entityType", a.entityType)
                put("entityId", a.entityId); put("oldValue", a.oldValue ?: "")
                put("newValue", a.newValue ?: ""); put("actor", a.actor)
                put("createdAtMillis", a.createdAtMillis)
            })
        }
        root.put("auditLogs", auditArr)

        return root
    }

    private fun customerToJson(c: CustomerEntity, includeLocalAuthSecrets: Boolean): JSONObject = JSONObject().apply {
        put("id", c.id); put("customerCode", c.customerCode); put("fullName", c.fullName)
        put("mobileNumber", c.mobileNumber)
        if (includeLocalAuthSecrets) {
            put("passwordHash", c.passwordHash)
            put("passwordSalt", c.passwordSalt)
        }
        put("address", c.address); put("companyName", c.companyName ?: ""); put("email", c.email ?: "")
        put("photoUri", c.photoUri ?: ""); put("qrToken", c.qrToken)
        put("verificationStatus", c.verificationStatus); put("ranking", c.ranking)
        put("totalWorkAmount", c.totalWorkAmount); put("totalPaid", c.totalPaid); put("totalDue", c.totalDue)
        put("lifetimeWorkAmount", c.lifetimeWorkAmount)
        put("currentMonthWorkAmount", c.currentMonthWorkAmount)
        put("currentMonthServiceCount", c.currentMonthServiceCount)
        put("loyaltyPoints", c.loyaltyPoints); put("createdAtMillis", c.createdAtMillis)
    }

    private suspend fun mergeSnapshotJsonIntoRoom(root: JSONObject, isCloudPull: Boolean): Int {
        var count = 0

        // 1. Settings
        root.optJSONObject("settings")?.let { s ->
            engagementAuditDao.upsertSettings(
                ShopSettingsEntity(
                    id = 1,
                    shopName = s.dualStr("shop_name", "shopName", "HRIDOY TELECOM"),
                    shopMobile = s.dualStr("shop_mobile", "shopMobile", "+880 1700-000000"),
                    shopAddress = s.dualStr("shop_address", "shopAddress", "Dhaka, Bangladesh"),
                    shopEmail = s.dualStr("shop_email", "shopEmail", "contact@hridoytelecom.com"),
                    regularThreshold = s.dualDbl("regular_threshold", "regularThreshold", 2000.0),
                    vipThreshold = s.dualDbl("vip_threshold", "vipThreshold", 10000.0),
                    highDueThreshold = s.dualDbl("high_due_threshold", "highDueThreshold", 2000.0),
                    loyaltyPointsPerRedemption = s.dualInt("loyalty_points_per_redemption", "loyaltyPointsPerRedemption", 100),
                    loyaltyDiscountValue = s.dualDbl("loyalty_discount_value", "loyaltyDiscountValue", 50.0),
                    minRedemptionPoints = s.dualInt("min_redemption_points", "minRedemptionPoints", 50),
                    maxRedemptionPoints = s.dualInt("max_redemption_points", "maxRedemptionPoints", 500),
                    redemptionEnabled = s.dualBool("redemption_enabled", "redemptionEnabled", true),
                    fridayPromoEnabled = s.dualBool("friday_promo_enabled", "fridayPromoEnabled", true),
                    dailyReminderEnabled = s.dualBool("daily_reminder_enabled", "dailyReminderEnabled", true),
                    whatsappBusinessNote = s.dualStr("whatsapp_business_note", "whatsappBusinessNote", "")
                )
            )
            count++
        }

        // 2. Services
        val servicesArr = root.optJSONArray("services") ?: JSONArray()
        for (i in 0 until servicesArr.length()) {
            val o = servicesArr.getJSONObject(i)
            serviceDao.upsert(
                QuickServiceEntity(
                    id = o.dualStr("id", "id"),
                    name = o.dualStr("name", "name"),
                    unit = o.dualStr("unit", "unit", "pcs"),
                    defaultPrice = o.dualDbl("default_price", "defaultPrice", 0.0),
                    isActive = o.dualBool("is_active", "isActive", true),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", System.currentTimeMillis())
                )
            )
            count++
        }

        // 3. Customers
        val customersArr = root.optJSONArray("customers") ?: JSONArray()
        for (i in 0 until customersArr.length()) {
            val o = customersArr.getJSONObject(i)
            val id = o.dualStr("id", "id")
            val mobile = o.dualStr("mobile_number", "mobileNumber")
            val existing = customerDao.getById(id) ?: customerDao.getByMobile(mobile)
            val hash = o.optString("passwordHash").takeIf { it.isNotBlank() && it != "null" }
                ?: existing?.passwordHash ?: "CLOUD_AUTH"
            val salt = o.optString("passwordSalt").takeIf { it.isNotBlank() && it != "null" }
                ?: existing?.passwordSalt ?: "CLOUD_AUTH"
            customerDao.upsert(
                CustomerEntity(
                    id = id,
                    customerCode = o.dualStr("customer_code", "customerCode"),
                    fullName = o.dualStr("full_name", "fullName"),
                    mobileNumber = mobile,
                    passwordHash = hash,
                    passwordSalt = salt,
                    address = o.dualStr("address", "address", ""),
                    companyName = o.dualNullableStr("company_name", "companyName"),
                    email = o.dualNullableStr("email", "email"),
                    photoUri = o.dualNullableStr("photo_uri", "photoUri") ?: existing?.photoUri,
                    qrToken = o.dualStr("qr_token", "qrToken"),
                    verificationStatus = o.dualStr("verification_status", "verificationStatus", VerificationStatus.PENDING_VERIFICATION.name),
                    ranking = o.dualStr("ranking", "ranking", CustomerRanking.NEW_CUSTOMER.name),
                    totalWorkAmount = o.dualDbl("total_work_amount", "totalWorkAmount", 0.0),
                    totalPaid = o.dualDbl("total_paid", "totalPaid", 0.0),
                    totalDue = o.dualDbl("total_due", "totalDue", 0.0),
                    lifetimeWorkAmount = o.dualDbl("lifetime_work_amount", "lifetimeWorkAmount", 0.0),
                    currentMonthWorkAmount = o.dualDbl("current_month_work_amount", "currentMonthWorkAmount", 0.0),
                    currentMonthServiceCount = o.dualInt("current_month_service_count", "currentMonthServiceCount", 0),
                    loyaltyPoints = o.dualInt("loyalty_points", "loyaltyPoints", 0),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", System.currentTimeMillis())
                )
            )
            count++
        }

        // 4. Memos
        val memosArr = root.optJSONArray("memos") ?: JSONArray()
        for (i in 0 until memosArr.length()) {
            val o = memosArr.getJSONObject(i)
            val internalId = o.dualStr("internal_id", "internalId")
            val incomingUpdated = o.dualLng("updated_at_millis", "updatedAtMillis", o.dualLng("created_at_millis", "createdAtMillis", 0L))
            val existing = memoDao.getById(internalId)
            if (!isCloudPull || existing == null || incomingUpdated >= existing.updatedAtMillis) {
                memoDao.upsertMemo(
                    MemoEntity(
                        internalId = internalId,
                        memoNumber = o.dualStr("memo_number", "memoNumber"),
                        yearMonth = o.dualStr("year_month", "yearMonth"),
                        customerId = o.dualStr("customer_id", "customerId"),
                        customerCode = o.dualStr("customer_code", "customerCode"),
                        customerName = o.dualStr("customer_name", "customerName"),
                        customerMobile = o.dualStr("customer_mobile", "customerMobile"),
                        companyName = o.dualNullableStr("company_name", "companyName"),
                        subtotal = o.dualDbl("subtotal", "subtotal", 0.0),
                        discount = o.dualDbl("discount", "discount", 0.0),
                        fridayDiscount = o.dualDbl("friday_discount", "fridayDiscount", 0.0),
                        loyaltyDiscount = o.dualDbl("loyalty_discount", "loyaltyDiscount", 0.0),
                        grandTotal = o.dualDbl("grand_total", "grandTotal", 0.0),
                        paidAmount = o.dualDbl("paid_amount", "paidAmount", 0.0),
                        dueAmount = o.dualDbl("due_amount", "dueAmount", 0.0),
                        status = o.dualStr("status", "status", MemoStatus.UNPAID.name),
                        notes = o.dualNullableStr("notes", "notes"),
                        createdBy = o.dualStr("created_by", "createdBy", "Admin"),
                        createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", System.currentTimeMillis()),
                        updatedAtMillis = incomingUpdated
                    )
                )
                count++
            }
        }

        // 5. Memo Items (FK requires memo_internal_id in memos)
        val itemsArr = root.optJSONArray("memoItems") ?: JSONArray()
        val itemsToInsert = mutableListOf<MemoItemEntity>()
        for (i in 0 until itemsArr.length()) {
            val o = itemsArr.getJSONObject(i)
            val memoId = o.dualStr("memo_internal_id", "memoInternalId")
            if (memoDao.getById(memoId) != null) {
                itemsToInsert += MemoItemEntity(
                    id = o.dualStr("id", "id"),
                    memoInternalId = memoId,
                    serviceId = o.dualNullableStr("service_id", "serviceId"),
                    serviceName = o.dualStr("service_name", "serviceName"),
                    unit = o.dualStr("unit", "unit", "pcs"),
                    quantity = o.dualInt("quantity", "quantity", 1),
                    unitRate = o.dualDbl("unit_rate", "unitRate", 0.0),
                    lineTotal = o.dualDbl("line_total", "lineTotal", 0.0)
                )
                count++
            }
        }
        if (itemsToInsert.isNotEmpty()) memoDao.insertItems(itemsToInsert)

        // 6. Memo History
        val historyArr = root.optJSONArray("memoHistory") ?: JSONArray()
        for (i in 0 until historyArr.length()) {
            val o = historyArr.getJSONObject(i)
            memoDao.insertHistory(
                MemoHistoryEntity(
                    id = o.dualStr("id", "id"),
                    memoInternalId = o.dualStr("memo_internal_id", "memoInternalId"),
                    action = o.dualStr("action", "action"),
                    summary = o.dualStr("summary", "summary"),
                    actor = o.dualStr("actor", "actor", "Admin"),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            count++
        }

        // 7. Payments
        val paymentsArr = root.optJSONArray("payments") ?: JSONArray()
        for (i in 0 until paymentsArr.length()) {
            val o = paymentsArr.getJSONObject(i)
            paymentDao.insertPayment(
                PaymentEntity(
                    id = o.dualStr("id", "id"),
                    customerId = o.dualStr("customer_id", "customerId"),
                    customerCode = o.dualStr("customer_code", "customerCode"),
                    customerName = o.dualStr("customer_name", "customerName"),
                    amount = o.dualDbl("amount", "amount", 0.0),
                    method = o.dualStr("method", "method", PaymentMethod.CASH.name),
                    transactionRef = o.dualNullableStr("transaction_ref", "transactionRef"),
                    recordedBy = o.dualStr("recorded_by", "recordedBy", "Admin"),
                    note = o.dualNullableStr("note", "note"),
                    isAdjustment = o.dualBool("is_adjustment", "isAdjustment", false),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            count++
        }

        // 8. Payment Allocations
        val allocsArr = root.optJSONArray("paymentAllocations") ?: JSONArray()
        val allocsToInsert = mutableListOf<PaymentAllocationEntity>()
        for (i in 0 until allocsArr.length()) {
            val o = allocsArr.getJSONObject(i)
            allocsToInsert += PaymentAllocationEntity(
                id = o.dualStr("id", "id"),
                paymentId = o.dualStr("payment_id", "paymentId"),
                memoInternalId = o.dualStr("memo_internal_id", "memoInternalId"),
                memoNumber = o.dualStr("memo_number", "memoNumber"),
                allocatedAmount = o.dualDbl("allocated_amount", "allocatedAmount", 0.0),
                createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
            )
            count++
        }
        if (allocsToInsert.isNotEmpty()) paymentDao.insertAllocations(allocsToInsert)

        // 9. Payment Requests
        val reqsArr = root.optJSONArray("paymentRequests") ?: JSONArray()
        for (i in 0 until reqsArr.length()) {
            val o = reqsArr.getJSONObject(i)
            paymentDao.upsertRequest(
                PaymentRequestEntity(
                    id = o.dualStr("id", "id"),
                    customerId = o.dualStr("customer_id", "customerId"),
                    customerCode = o.dualStr("customer_code", "customerCode"),
                    customerName = o.dualStr("customer_name", "customerName"),
                    amount = o.dualDbl("amount", "amount", 0.0),
                    method = o.dualStr("method", "method", PaymentMethod.BKASH.name),
                    transactionRef = o.dualStr("transaction_ref", "transactionRef"),
                    screenshotUri = o.dualNullableStr("screenshot_uri", "screenshotUri"),
                    note = o.dualNullableStr("note", "note"),
                    status = o.dualStr("status", "status", PaymentRequestStatus.PENDING.name),
                    rejectionReason = o.dualNullableStr("rejection_reason", "rejectionReason"),
                    reviewedBy = o.dualNullableStr("reviewed_by", "reviewedBy"),
                    reviewedAtMillis = o.dualNullableLng("reviewed_at_millis", "reviewedAtMillis"),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            count++
        }

        // 10. Monthly Archives
        val archivesArr = root.optJSONArray("monthlyArchives") ?: JSONArray()
        for (i in 0 until archivesArr.length()) {
            val o = archivesArr.getJSONObject(i)
            accountingSupportDao.upsertArchive(
                MonthlyArchiveEntity(
                    id = o.dualStr("id", "id"),
                    yearMonth = o.dualStr("year_month", "yearMonth"),
                    workAmount = o.dualDbl("work_amount", "workAmount", 0.0),
                    memoCount = o.dualInt("memo_count", "memoCount", 0),
                    totalCollection = o.dualDbl("total_collection", "totalCollection", 0.0),
                    outstandingDue = o.dualDbl("outstanding_due", "outstandingDue", 0.0),
                    previousMonthOutstanding = o.dualDbl("previous_month_outstanding", "previousMonthOutstanding", 0.0),
                    carryForwardApproved = o.dualBool("carry_forward_approved", "carryForwardApproved", false),
                    approvedBy = o.dualNullableStr("approved_by", "approvedBy"),
                    approvedAtMillis = o.dualNullableLng("approved_at_millis", "approvedAtMillis"),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            count++
        }

        // 11. Support Tickets
        val ticketsArr = root.optJSONArray("supportTickets") ?: JSONArray()
        for (i in 0 until ticketsArr.length()) {
            val o = ticketsArr.getJSONObject(i)
            accountingSupportDao.upsertTicket(
                SupportTicketEntity(
                    id = o.dualStr("id", "id"),
                    customerId = o.dualStr("customer_id", "customerId"),
                    customerCode = o.dualStr("customer_code", "customerCode"),
                    customerName = o.dualStr("customer_name", "customerName"),
                    category = o.dualStr("category", "category", SupportCategory.GENERAL.name),
                    subject = o.dualStr("subject", "subject"),
                    status = o.dualStr("status", "status", SupportStatus.OPEN.name),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L),
                    updatedAtMillis = o.dualLng("updated_at_millis", "updatedAtMillis", 0L)
                )
            )
            count++
        }

        // 12. Support Messages (FK requires ticket_id in support_tickets)
        val msgsArr = root.optJSONArray("supportMessages") ?: JSONArray()
        for (i in 0 until msgsArr.length()) {
            val o = msgsArr.getJSONObject(i)
            val ticketId = o.dualStr("ticket_id", "ticketId")
            if (accountingSupportDao.getTicketById(ticketId) != null) {
                accountingSupportDao.insertMessage(
                    SupportMessageEntity(
                        id = o.dualStr("id", "id"),
                        ticketId = ticketId,
                        senderRole = o.dualStr("sender_role", "senderRole", "CUSTOMER"),
                        senderName = o.dualStr("sender_name", "senderName"),
                        message = o.dualStr("message", "message"),
                        createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                    )
                )
                count++
            }
        }

        // 13. Loyalty Transactions
        val loyaltyArr = root.optJSONArray("loyaltyTransactions") ?: JSONArray()
        for (i in 0 until loyaltyArr.length()) {
            val o = loyaltyArr.getJSONObject(i)
            engagementAuditDao.insertLoyalty(
                LoyaltyTransactionEntity(
                    id = o.dualStr("id", "id"),
                    customerId = o.dualStr("customer_id", "customerId"),
                    pointsDelta = o.dualInt("points_delta", "pointsDelta", 0),
                    type = o.dualStr("type", "type", LoyaltyTxType.EARNED.name),
                    referenceMemoId = o.dualNullableStr("reference_memo_id", "referenceMemoId"),
                    note = o.dualStr("note", "note"),
                    actor = o.dualStr("actor", "actor", "Admin"),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            count++
        }

        // 14. Friday Winners
        val winnersArr = root.optJSONArray("fridayWinners") ?: JSONArray()
        for (i in 0 until winnersArr.length()) {
            val o = winnersArr.getJSONObject(i)
            val dateKey = o.dualStr("friday_date_key", "fridayDateKey")
            val winner = FridayWinnerEntity(
                id = o.dualStr("id", "id"),
                fridayDateKey = dateKey,
                customerId = o.dualStr("customer_id", "customerId"),
                customerCode = o.dualStr("customer_code", "customerCode"),
                customerName = o.dualStr("customer_name", "customerName"),
                customerMobile = o.dualStr("customer_mobile", "customerMobile"),
                discountRedeemed = o.dualBool("discount_redeemed", "discountRedeemed", false),
                redeemedMemoId = o.dualNullableStr("redeemed_memo_id", "redeemedMemoId"),
                discountAmount = o.dualDbl("discount_amount", "discountAmount", 0.0),
                selectedAtMillis = o.dualLng("selected_at_millis", "selectedAtMillis", 0L)
            )
            if (engagementAuditDao.insertFridayWinner(winner) == -1L) {
                engagementAuditDao.updateFridayWinner(winner)
            }
            count++
        }

        // 15. Notifications
        val notifsArr = root.optJSONArray("notifications") ?: JSONArray()
        for (i in 0 until notifsArr.length()) {
            val o = notifsArr.getJSONObject(i)
            val id = o.dualStr("id", "id")
            val isRead = o.dualBool("is_read", "isRead", false)
            engagementAuditDao.insertNotification(
                NotificationEntity(
                    id = id,
                    recipientRole = o.dualStr("recipient_role", "recipientRole", "CUSTOMER"),
                    recipientCustomerId = o.dualNullableStr("recipient_customer_id", "recipientCustomerId"),
                    type = o.dualStr("type", "type"),
                    title = o.dualStr("title", "title"),
                    body = o.dualStr("body", "body"),
                    isRead = isRead,
                    dedupeKey = o.dualStr("dedupe_key", "dedupeKey", id),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            if (isRead) engagementAuditDao.markNotificationRead(id)
            count++
        }

        // 16. Audit Logs
        val auditArr = root.optJSONArray("auditLogs") ?: JSONArray()
        for (i in 0 until auditArr.length()) {
            val o = auditArr.getJSONObject(i)
            engagementAuditDao.insertAuditLog(
                AuditLogEntity(
                    id = o.dualStr("id", "id"),
                    action = o.dualStr("action", "action"),
                    entityType = o.dualStr("entity_type", "entityType"),
                    entityId = o.dualStr("entity_id", "entityId"),
                    oldValue = o.dualNullableStr("old_value", "oldValue"),
                    newValue = o.dualNullableStr("new_value", "newValue"),
                    actor = o.dualStr("actor", "actor", "Admin"),
                    createdAtMillis = o.dualLng("created_at_millis", "createdAtMillis", 0L)
                )
            )
            count++
        }

        return count
    }

    private fun JSONObject.dualStr(snake: String, camel: String, default: String = ""): String {
        val raw = when {
            has(snake) && !isNull(snake) -> optString(snake)
            has(camel) && !isNull(camel) -> optString(camel)
            else -> ""
        }
        return if (raw.isBlank() || raw == "null") default else raw
    }

    private fun JSONObject.dualNullableStr(snake: String, camel: String): String? {
        val raw = when {
            has(snake) && !isNull(snake) -> optString(snake)
            has(camel) && !isNull(camel) -> optString(camel)
            else -> ""
        }
        return raw.takeIf { it.isNotBlank() && it != "null" }
    }

    private fun JSONObject.dualDbl(snake: String, camel: String, default: Double = 0.0): Double = when {
        has(snake) && !isNull(snake) -> optDouble(snake, default)
        has(camel) && !isNull(camel) -> optDouble(camel, default)
        else -> default
    }

    private fun JSONObject.dualLng(snake: String, camel: String, default: Long = 0L): Long = when {
        has(snake) && !isNull(snake) -> optLong(snake, default)
        has(camel) && !isNull(camel) -> optLong(camel, default)
        else -> default
    }

    private fun JSONObject.dualNullableLng(snake: String, camel: String): Long? = when {
        has(snake) && !isNull(snake) -> optLong(snake)
        has(camel) && !isNull(camel) -> optLong(camel)
        else -> null
    }

    private fun JSONObject.dualInt(snake: String, camel: String, default: Int = 0): Int = when {
        has(snake) && !isNull(snake) -> optInt(snake, default)
        has(camel) && !isNull(camel) -> optInt(camel, default)
        else -> default
    }

    private fun JSONObject.dualBool(snake: String, camel: String, default: Boolean = false): Boolean = when {
        has(snake) && !isNull(snake) -> optBoolean(snake, default)
        has(camel) && !isNull(camel) -> optBoolean(camel, default)
        else -> default
    }

    private suspend fun recalculateCustomerMetrics(
        customerId: String,
        now: Long,
        actor: String
    ): CustomerEntity {
        val customer = customerDao.getById(customerId)
            ?: throw IllegalStateException("Customer not found.")
        val settings = engagementAuditDao.getSettings() ?: ShopSettingsEntity()
        val currentMonth = Formatters.currentDhakaYearMonth(now)

        val validMemos = memoDao.getForCustomerAsc(customerId)
            .filter { it.status != MemoStatus.CANCELLED.name }

        val totalWork = validMemos.sumOf { it.grandTotal }
        val totalPaid = validMemos.sumOf { it.paidAmount }
        val totalDue = validMemos.sumOf { it.dueAmount }
        val currentMonthWork = validMemos.filter { it.yearMonth == currentMonth }.sumOf { it.grandTotal }
        val currentMonthItems = validMemos
            .filter { it.yearMonth == currentMonth }
            .sumOf { memoDao.getItemsForMemo(it.internalId).sumOf { item -> item.quantity } }

        // Loyalty earning: every ৳1,000 of valid work earns 10 points (reconcile earned vs reversed)
        val expectedEarned = (totalWork / 1000.0).toInt() * 10
        val existingTx = engagementAuditDao.getLoyaltyForCustomer(customerId)
        val currentEarnedNet = existingTx
            .filter { it.type == LoyaltyTxType.EARNED.name || it.type == LoyaltyTxType.REVERSED.name }
            .sumOf { it.pointsDelta }

        val earnDelta = expectedEarned - currentEarnedNet
        if (earnDelta > 0) {
            engagementAuditDao.insertLoyalty(
                LoyaltyTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    customerId = customerId,
                    pointsDelta = earnDelta,
                    type = LoyaltyTxType.EARNED.name,
                    referenceMemoId = validMemos.lastOrNull()?.internalId,
                    note = "Earned from finalized work (${Formatters.formatTaka(totalWork)})",
                    actor = actor,
                    createdAtMillis = now
                )
            )
        } else if (earnDelta < 0) {
            engagementAuditDao.insertLoyalty(
                LoyaltyTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    customerId = customerId,
                    pointsDelta = earnDelta,
                    type = LoyaltyTxType.REVERSED.name,
                    referenceMemoId = null,
                    note = "Points reversed due to memo cancellation/adjustment",
                    actor = actor,
                    createdAtMillis = now
                )
            )
        }

        val finalPoints = max(0, engagementAuditDao.getLoyaltyForCustomer(customerId).sumOf { it.pointsDelta })

        val newRanking = when {
            totalDue >= settings.highDueThreshold -> CustomerRanking.HIGH_DUE_CUSTOMER
            totalWork >= settings.vipThreshold -> CustomerRanking.VIP_CUSTOMER
            totalWork >= settings.regularThreshold -> CustomerRanking.REGULAR_CUSTOMER
            else -> CustomerRanking.NEW_CUSTOMER
        }

        val updated = customer.copy(
            totalWorkAmount = totalWork,
            totalPaid = totalPaid,
            totalDue = totalDue,
            lifetimeWorkAmount = totalWork,
            currentMonthWorkAmount = currentMonthWork,
            currentMonthServiceCount = currentMonthItems,
            loyaltyPoints = finalPoints,
            ranking = newRanking.name
        )
        customerDao.update(updated)
        return updated
    }

    private suspend fun insertNotification(
        recipientRole: String,
        recipientCustomerId: String?,
        type: String,
        title: String,
        body: String,
        dedupeKey: String,
        now: Long
    ) {
        engagementAuditDao.insertNotification(
            NotificationEntity(
                id = UUID.randomUUID().toString(),
                recipientRole = recipientRole,
                recipientCustomerId = recipientCustomerId,
                type = type,
                title = title,
                body = body,
                isRead = false,
                dedupeKey = dedupeKey,
                createdAtMillis = now
            )
        )
    }

    private suspend fun logAudit(
        action: String,
        entityType: String,
        entityId: String,
        oldValue: String?,
        newValue: String?,
        actor: String
    ) {
        engagementAuditDao.insertAuditLog(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                action = action,
                entityType = entityType,
                entityId = entityId,
                oldValue = oldValue,
                newValue = newValue,
                actor = actor,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    // Entity Mappers
    private fun MemoEntity.toDomain(items: List<MemoItemEntity>): MemoRecord = MemoRecord(
        internalId = internalId,
        memoNumber = memoNumber,
        yearMonth = yearMonth,
        customerId = customerId,
        customerCode = customerCode,
        customerName = customerName,
        customerMobile = customerMobile,
        companyName = companyName,
        subtotal = subtotal,
        discount = discount,
        fridayDiscount = fridayDiscount,
        loyaltyDiscount = loyaltyDiscount,
        grandTotal = grandTotal,
        paidAmount = paidAmount,
        dueAmount = dueAmount,
        status = MemoStatus.entries.firstOrNull { it.name == status } ?: MemoStatus.UNPAID,
        notes = notes,
        createdBy = createdBy,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        items = items.map {
            MemoItemLine(it.id, it.memoInternalId, it.serviceId, it.serviceName, it.unit, it.quantity, it.unitRate, it.lineTotal)
        }
    )

    private fun PaymentEntity.toDomain(allocs: List<PaymentAllocationEntity>): PaymentRecord = PaymentRecord(
        id = id,
        customerId = customerId,
        customerCode = customerCode,
        customerName = customerName,
        amount = amount,
        method = PaymentMethod.entries.firstOrNull { it.name == method } ?: PaymentMethod.CASH,
        transactionRef = transactionRef,
        recordedBy = recordedBy,
        note = note,
        isAdjustment = isAdjustment,
        createdAtMillis = createdAtMillis,
        allocations = allocs.map { PaymentAllocation(it.id, it.paymentId, it.memoInternalId, it.memoNumber, it.allocatedAmount, it.createdAtMillis) }
    )

    private fun PaymentRequestEntity.toDomain(): PaymentRequestRecord = PaymentRequestRecord(
        id = id,
        customerId = customerId,
        customerCode = customerCode,
        customerName = customerName,
        amount = amount,
        method = PaymentMethod.entries.firstOrNull { it.name == method } ?: PaymentMethod.BKASH,
        transactionRef = transactionRef,
        screenshotUri = screenshotUri,
        note = note,
        status = PaymentRequestStatus.entries.firstOrNull { it.name == status } ?: PaymentRequestStatus.PENDING,
        rejectionReason = rejectionReason,
        reviewedBy = reviewedBy,
        reviewedAtMillis = reviewedAtMillis,
        createdAtMillis = createdAtMillis
    )

    private fun SupportTicketEntity.toDomain(msgs: List<SupportMessageEntity>): SupportTicketRecord = SupportTicketRecord(
        id = id,
        customerId = customerId,
        customerCode = customerCode,
        customerName = customerName,
        category = SupportCategory.entries.firstOrNull { it.name == category } ?: SupportCategory.GENERAL,
        subject = subject,
        status = SupportStatus.entries.firstOrNull { it.name == status } ?: SupportStatus.OPEN,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        messages = msgs.map { SupportMessageRecord(it.id, it.ticketId, it.senderRole, it.senderName, it.message, it.createdAtMillis) }
    )

    private fun LoyaltyTransactionEntity.toDomain(): LoyaltyTxRecord = LoyaltyTxRecord(
        id = id,
        customerId = customerId,
        pointsDelta = pointsDelta,
        type = LoyaltyTxType.entries.firstOrNull { it.name == type } ?: LoyaltyTxType.EARNED,
        referenceMemoId = referenceMemoId,
        note = note,
        actor = actor,
        createdAtMillis = createdAtMillis
    )

    private fun FridayWinnerEntity.toDomain(): FridayWinnerRecord = FridayWinnerRecord(
        id = id,
        fridayDateKey = fridayDateKey,
        customerId = customerId,
        customerCode = customerCode,
        customerName = customerName,
        customerMobile = customerMobile,
        discountRedeemed = discountRedeemed,
        redeemedMemoId = redeemedMemoId,
        discountAmount = discountAmount,
        selectedAtMillis = selectedAtMillis
    )

    private fun NotificationEntity.toDomain(): AppNotification = AppNotification(
        id = id,
        recipientRole = recipientRole,
        recipientCustomerId = recipientCustomerId,
        type = type,
        title = title,
        body = body,
        isRead = isRead,
        createdAtMillis = createdAtMillis
    )

    private fun AuditLogEntity.toDomain(): AuditLogRecord = AuditLogRecord(
        id = id,
        action = action,
        entityType = entityType,
        entityId = entityId,
        oldValue = oldValue,
        newValue = newValue,
        actor = actor,
        createdAtMillis = createdAtMillis
    )

    private fun ShopSettingsEntity.toDomain(): ShopSettings = ShopSettings(
        shopName = shopName,
        shopMobile = shopMobile,
        shopAddress = shopAddress,
        shopEmail = shopEmail,
        regularThreshold = regularThreshold,
        vipThreshold = vipThreshold,
        highDueThreshold = highDueThreshold,
        loyaltyPointsPerRedemption = loyaltyPointsPerRedemption,
        loyaltyDiscountValue = loyaltyDiscountValue,
        minRedemptionPoints = minRedemptionPoints,
        maxRedemptionPoints = maxRedemptionPoints,
        redemptionEnabled = redemptionEnabled,
        fridayPromoEnabled = fridayPromoEnabled,
        dailyReminderEnabled = dailyReminderEnabled,
        whatsappBusinessNote = whatsappBusinessNote
    )
}
