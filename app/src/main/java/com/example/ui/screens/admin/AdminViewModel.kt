package com.example.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.util.Formatters
import com.example.domain.model.AppNotification
import com.example.domain.model.AuditLogRecord
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.MemoHistoryEntry
import com.example.domain.model.MemoRecord
import com.example.domain.model.MonthlySummaryReport
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.QuickService
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportStatus
import com.example.domain.model.SupportTicketRecord
import com.example.domain.model.VerificationStatus
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.CreateMemoInput
import com.example.domain.repository.MemoLineDraft
import com.example.domain.repository.RegistrationRequest
import com.example.domain.repository.ShopRepository
import com.example.domain.repository.SyncStatusInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AdminNavTab {
    HOME,
    CUSTOMERS,
    ADD_MEMO,
    REPORTS,
    SETTINGS
}

enum class AdminPasswordError {
    NONE,
    TOO_SHORT,
    MISMATCH,
    SAME_AS_INITIAL
}

data class AdminUiState(
    val selectedTab: AdminNavTab = AdminNavTab.HOME,
    val searchQuery: String = "",
    val memoSearchQuery: String = "",
    val selectedMemoFilter: String = "ALL",
    val selectedMonth: String = Formatters.currentDhakaYearMonth(),
    val selectedCustomerId: String? = null,
    val editingMemoId: String? = null,
    val memoInitialCustomerId: String? = null,
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isChangingPassword: Boolean = false,
    val passwordError: AdminPasswordError = AdminPasswordError.NONE,
    val showChangePasswordSheet: Boolean = false,
    val passwordChangedBanner: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
    val syncStatusInfo: SyncStatusInfo? = null
)

class AdminViewModel(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository
) : ViewModel() {

    val customers: StateFlow<List<CustomerProfile>> = authRepository.allCustomers.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val services: StateFlow<List<QuickService>> = shopRepository.services.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val memos: StateFlow<List<MemoRecord>> = shopRepository.memos.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val payments: StateFlow<List<PaymentRecord>> = shopRepository.payments.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val paymentRequests: StateFlow<List<PaymentRequestRecord>> = shopRepository.paymentRequests.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val supportTickets: StateFlow<List<SupportTicketRecord>> = shopRepository.supportTickets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val fridayWinners: StateFlow<List<FridayWinnerRecord>> = shopRepository.fridayWinners.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val adminNotifications: StateFlow<List<AppNotification>> = shopRepository.adminNotifications.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val auditLogs: StateFlow<List<AuditLogRecord>> = shopRepository.auditLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val settings: StateFlow<ShopSettings> = shopRepository.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings()
    )
    val monthlyArchives: StateFlow<List<MonthlySummaryReport>> = shopRepository.monthlyArchives.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val currentLanguage: StateFlow<AppLanguage> = authRepository.currentLanguage.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), AppLanguage.ENGLISH
    )

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val info = shopRepository.syncWithSupabaseIfConfigured()
            _uiState.update { it.copy(syncStatusInfo = info) }
        }
    }

    fun selectTab(tab: AdminNavTab) {
        _uiState.update { it.copy(selectedTab = tab, passwordChangedBanner = false) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onMemoSearchChanged(query: String) {
        _uiState.update { it.copy(memoSearchQuery = query) }
    }

    fun onMemoFilterChanged(filter: String) {
        _uiState.update { it.copy(selectedMemoFilter = filter) }
    }

    fun onMonthChanged(yearMonth: String) {
        _uiState.update { it.copy(selectedMonth = yearMonth) }
    }

    fun selectCustomer(customerId: String?) {
        _uiState.update { it.copy(selectedCustomerId = customerId) }
    }

    fun startMemoForCustomer(customerId: String) {
        _uiState.update {
            it.copy(
                selectedCustomerId = null,
                editingMemoId = null,
                memoInitialCustomerId = customerId,
                selectedTab = AdminNavTab.ADD_MEMO
            )
        }
    }

    fun startEditingMemo(memoInternalId: String) {
        _uiState.update {
            it.copy(
                editingMemoId = memoInternalId,
                memoInitialCustomerId = null,
                selectedTab = AdminNavTab.ADD_MEMO
            )
        }
    }

    fun clearMemoEditing() {
        _uiState.update { it.copy(editingMemoId = null, memoInitialCustomerId = null) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { authRepository.setLanguage(language) }
    }

    fun onNewPasswordChanged(value: String) {
        _uiState.update { it.copy(newPassword = value, passwordError = AdminPasswordError.NONE) }
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmPassword = value, passwordError = AdminPasswordError.NONE) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submitAdminPasswordChange(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.newPassword.length < 6) {
            _uiState.update { it.copy(passwordError = AdminPasswordError.TOO_SHORT) }
            return
        }
        if (state.newPassword != state.confirmPassword) {
            _uiState.update { it.copy(passwordError = AdminPasswordError.MISMATCH) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true, passwordError = AdminPasswordError.NONE) }
            when (val result = authRepository.changeAdminPassword(state.newPassword)) {
                is AuthResult.AdminSuccess -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            newPassword = "",
                            confirmPassword = "",
                            showChangePasswordSheet = false,
                            passwordChangedBanner = true
                        )
                    }
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isChangingPassword = false,
                            passwordError = if (result.messageKey == AuthErrorType.PASSWORD_SAME_AS_INITIAL) {
                                AdminPasswordError.SAME_AS_INITIAL
                            } else {
                                AdminPasswordError.NONE
                            }
                        )
                    }
                }
                else -> _uiState.update { it.copy(isChangingPassword = false) }
            }
        }
    }

    // Customer management
    fun updateCustomerStatus(customerId: String, status: VerificationStatus) {
        viewModelScope.launch {
            authRepository.updateCustomerVerificationStatus(customerId, status)
            showStatus("Customer status updated to ${status.name}")
        }
    }

    fun adminCreateCustomer(
        fullName: String,
        mobile: String,
        password: String,
        address: String,
        company: String,
        email: String,
        autoVerify: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val res = authRepository.adminCreateCustomerCompat(
                shopRepository,
                RegistrationRequest(fullName, mobile, password, address, company, email, null),
                autoVerify
            )
            res.onSuccess {
                showStatus("Created ${it.customerCode} (${it.fullName})")
                onDone()
            }.onFailure {
                showStatus(it.message ?: "Failed to create customer.")
            }
        }
    }

    fun adminEditCustomer(
        customerId: String,
        fullName: String,
        address: String,
        company: String,
        email: String
    ) {
        viewModelScope.launch {
            shopRepository.adminUpdateCustomerInfo(customerId, fullName, address, company, email)
            showStatus("Customer details updated.")
        }
    }

    fun openCustomerByQrToken(token: String, onNotFound: () -> Unit) {
        viewModelScope.launch {
            val found = shopRepository.findCustomerByQrToken(token)
            if (found != null) {
                _uiState.update { it.copy(selectedCustomerId = found.id, selectedTab = AdminNavTab.CUSTOMERS) }
            } else {
                onNotFound()
            }
        }
    }

    // Quick Services
    fun saveService(id: String?, name: String, unit: String, price: Double, isActive: Boolean) {
        viewModelScope.launch {
            shopRepository.saveService(id, name, unit, price, isActive)
            showStatus("Service saved: $name")
        }
    }

    fun loadStandardServices() {
        viewModelScope.launch {
            shopRepository.loadStandardTelecomServices()
            showStatus("Standard telecom services loaded.")
        }
    }

    // Memos
    fun saveMemo(
        editingId: String?,
        customerId: String,
        lines: List<MemoLineDraft>,
        manualDiscount: Double,
        applyFridayDiscount: Boolean,
        loyaltyPointsToRedeem: Int,
        initialPaid: Double,
        paymentMethod: PaymentMethod,
        notes: String?,
        onSaved: (MemoRecord) -> Unit
    ) {
        viewModelScope.launch {
            val input = CreateMemoInput(
                customerId = customerId,
                lines = lines,
                manualDiscount = manualDiscount,
                applyFridayDiscount = applyFridayDiscount,
                loyaltyPointsToRedeem = loyaltyPointsToRedeem,
                initialPaidAmount = initialPaid,
                initialPaymentMethod = paymentMethod,
                notes = notes
            )
            val result = if (editingId == null) {
                shopRepository.createMemo(input, "Admin")
            } else {
                shopRepository.editMemo(editingId, input, "Admin")
            }
            result.onSuccess { memo ->
                clearMemoEditing()
                showStatus("Saved Memo #${memo.memoNumber} (${Formatters.formatTaka(memo.grandTotal)})")
                onSaved(memo)
            }.onFailure {
                showStatus(it.message ?: "Unable to save memo.")
            }
        }
    }

    fun duplicateMemo(memoInternalId: String) {
        viewModelScope.launch {
            shopRepository.duplicateMemo(memoInternalId, "Admin")
                .onSuccess { showStatus("Duplicated as Memo #${it.memoNumber}") }
                .onFailure { showStatus(it.message ?: "Duplicate failed.") }
        }
    }

    fun cancelMemo(memoInternalId: String, reason: String) {
        viewModelScope.launch {
            shopRepository.cancelMemo(memoInternalId, reason, "Admin")
                .onSuccess { showStatus("Memo cancelled & loyalty points reconciled.") }
                .onFailure { showStatus(it.message ?: "Cancel failed.") }
        }
    }

    fun recordMemoPrinted(memoInternalId: String) {
        viewModelScope.launch { shopRepository.recordMemoPrinted(memoInternalId, "Admin") }
    }

    fun observeMemoHistory(memoInternalId: String): Flow<List<MemoHistoryEntry>> =
        shopRepository.observeMemoHistory(memoInternalId)

    // Payments & Requests
    fun recordFifoPayment(
        customerId: String,
        amount: Double,
        method: PaymentMethod,
        ref: String?,
        note: String?,
        isAdjustment: Boolean
    ) {
        viewModelScope.launch {
            shopRepository.recordPaymentFifo(customerId, amount, method, ref, note, isAdjustment, "Admin")
                .onSuccess { p ->
                    showStatus("Recorded ${Formatters.formatTaka(p.amount)} across ${p.allocations.size} invoice(s).")
                }
                .onFailure { showStatus(it.message ?: "Payment failed.") }
        }
    }

    fun approvePaymentRequest(requestId: String) {
        viewModelScope.launch {
            shopRepository.approvePaymentRequest(requestId, "Admin")
                .onSuccess { showStatus("Payment request approved & FIFO allocated.") }
                .onFailure { showStatus(it.message ?: "Approval failed.") }
        }
    }

    fun rejectPaymentRequest(requestId: String, reason: String) {
        viewModelScope.launch {
            shopRepository.rejectPaymentRequest(requestId, reason, "Admin")
                .onSuccess { showStatus("Payment request rejected.") }
                .onFailure { showStatus(it.message ?: "Rejection failed.") }
        }
    }

    // Carry-Forward, Support, Loyalty, Friday Draw, Notifications, Settings, Backup
    fun approveCarryForward(yearMonth: String) {
        viewModelScope.launch {
            shopRepository.approveCarryForward(yearMonth, "Admin")
                .onSuccess { showStatus("Carry-forward approved for ${Formatters.formatYearMonthDisplay(yearMonth)}.") }
        }
    }

    fun replySupportTicket(ticketId: String, message: String, status: SupportStatus) {
        viewModelScope.launch {
            shopRepository.replySupportTicket(ticketId, "ADMIN", "Hridoy Telecom Admin", message, status)
                .onSuccess { showStatus("Support ticket updated.") }
        }
    }

    fun adjustLoyaltyPoints(customerId: String, delta: Int, note: String) {
        viewModelScope.launch {
            shopRepository.adjustLoyaltyPoints(customerId, delta, note, "Admin")
            showStatus("Loyalty points updated.")
        }
    }

    fun runFridayDraw() {
        viewModelScope.launch {
            shopRepository.runFridayLuckyDraw("Admin")
                .onSuccess { winner ->
                    showStatus("Friday Lucky Winner (${winner.fridayDateKey}): ${winner.customerName} (${winner.customerCode})")
                }
                .onFailure { showStatus(it.message ?: "Unable to run draw.") }
        }
    }

    fun sendAnnouncement(title: String, body: String, customerId: String?, ranking: CustomerRanking?) {
        viewModelScope.launch {
            shopRepository.sendAnnouncement(title, body, customerId, ranking, "Admin")
            showStatus("Announcement sent.")
        }
    }

    fun markAllAdminNotificationsRead() {
        viewModelScope.launch { shopRepository.markAllNotificationsRead("ADMIN", null) }
    }

    fun saveSettings(newSettings: ShopSettings) {
        viewModelScope.launch {
            shopRepository.saveSettings(newSettings, "Admin")
            showStatus("Settings saved.")
        }
    }

    suspend fun exportBackupJson(): String = shopRepository.exportFullBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            shopRepository.restoreFullBackupJson(json, "Admin")
                .onSuccess { count -> showStatus("Restored $count records from backup.") }
                .onFailure { showStatus("Backup restore failed: ${it.localizedMessage}") }
        }
    }

    fun checkSupabaseSync() {
        refreshHome()
    }

    fun refreshHome() {
        if (_uiState.value.isRefreshing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val start = System.currentTimeMillis()
            val info = try {
                shopRepository.syncWithSupabaseIfConfigured()
            } finally {
                val elapsed = System.currentTimeMillis() - start
                if (elapsed < 350L) {
                    kotlinx.coroutines.delay(350L - elapsed)
                }
            }
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    syncStatusInfo = info,
                    statusMessage = info.message
                )
            }
        }
    }

    fun openChangePasswordSheet() {
        _uiState.update {
            it.copy(
                showChangePasswordSheet = true,
                newPassword = "",
                confirmPassword = "",
                passwordError = AdminPasswordError.NONE
            )
        }
    }

    fun closeChangePasswordSheet() {
        _uiState.update { it.copy(showChangePasswordSheet = false) }
    }

    fun requestLogout() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun cancelLogout() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun confirmLogout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(showLogoutDialog = false) }
            authRepository.logout()
            onLoggedOut()
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val shopRepository: ShopRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminViewModel(authRepository, shopRepository) as T
        }
    }
}

private suspend fun AuthRepository.adminCreateCustomerCompat(
    shopRepository: ShopRepository,
    request: RegistrationRequest,
    autoVerify: Boolean
): Result<CustomerProfile> = shopRepository.adminCreateCustomer(request, autoVerify)
