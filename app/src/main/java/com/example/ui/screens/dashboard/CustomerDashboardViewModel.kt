package com.example.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.util.Formatters
import com.example.domain.model.AppNotification
import com.example.domain.model.CustomerProfile
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.LoyaltyTxRecord
import com.example.domain.model.MemoRecord
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportTicketRecord
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.ShopRepository
import com.example.domain.repository.SyncStatusInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CustomerNavTab {
    HOME,
    MY_MEMOS,
    NOTIFICATIONS,
    SUPPORT,
    PROFILE
}

data class DashboardUiState(
    val selectedTab: CustomerNavTab = CustomerNavTab.HOME,
    val selectedMemoMonth: String = Formatters.currentDhakaYearMonth(),
    val memoSearchQuery: String = "",
    val showDigitalCardSheet: Boolean = false,
    val showMonthlySummarySheet: Boolean = false,
    val showLoyaltyHistorySheet: Boolean = false,
    val showEditProfileSheet: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val editFullName: String = "",
    val editAddress: String = "",
    val editCompanyName: String = "",
    val editEmail: String = "",
    val isSavingProfile: Boolean = false,
    val isRefreshing: Boolean = false,
    val profileSavedBanner: Boolean = false,
    val statusMessage: String? = null,
    val syncStatusInfo: SyncStatusInfo? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CustomerDashboardViewModel(
    private val authRepository: AuthRepository,
    private val shopRepository: ShopRepository
) : ViewModel() {

    val customer: StateFlow<CustomerProfile?> = authRepository.activeCustomer.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val memos: StateFlow<List<MemoRecord>> = customer
        .flatMapLatest { c -> if (c == null) flowOf(emptyList()) else shopRepository.observeCustomerMemos(c.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentRecord>> = customer
        .flatMapLatest { c -> if (c == null) flowOf(emptyList()) else shopRepository.observeCustomerPayments(c.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentRequests: StateFlow<List<PaymentRequestRecord>> = customer
        .flatMapLatest { c -> if (c == null) flowOf(emptyList()) else shopRepository.observeCustomerPaymentRequests(c.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tickets: StateFlow<List<SupportTicketRecord>> = customer
        .flatMapLatest { c -> if (c == null) flowOf(emptyList()) else shopRepository.observeCustomerTickets(c.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loyaltyTransactions: StateFlow<List<LoyaltyTxRecord>> = customer
        .flatMapLatest { c -> if (c == null) flowOf(emptyList()) else shopRepository.observeCustomerLoyalty(c.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<AppNotification>> = customer
        .flatMapLatest { c -> if (c == null) flowOf(emptyList()) else shopRepository.observeCustomerNotifications(c.id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fridayWinners: StateFlow<List<FridayWinnerRecord>> = shopRepository.fridayWinners
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<ShopSettings> = shopRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings())

    val currentLanguage: StateFlow<AppLanguage> = authRepository.currentLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.ENGLISH
    )

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val info = shopRepository.syncWithSupabaseIfConfigured()
            _uiState.update { it.copy(syncStatusInfo = info) }
        }
    }

    fun syncCloudNow() {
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

    fun selectTab(tab: CustomerNavTab) {
        _uiState.update { it.copy(selectedTab = tab, profileSavedBanner = false) }
    }

    fun onMemoSearchChanged(query: String) {
        _uiState.update { it.copy(memoSearchQuery = query) }
    }

    fun onMemoMonthChanged(yearMonth: String) {
        _uiState.update { it.copy(selectedMemoMonth = yearMonth) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { authRepository.setLanguage(language) }
    }

    fun openDigitalCard() {
        _uiState.update { it.copy(showDigitalCardSheet = true) }
    }

    fun closeDigitalCard() {
        _uiState.update { it.copy(showDigitalCardSheet = false) }
    }

    fun openMonthlySummary() {
        _uiState.update { it.copy(showMonthlySummarySheet = true) }
    }

    fun closeMonthlySummary() {
        _uiState.update { it.copy(showMonthlySummarySheet = false) }
    }

    fun openLoyaltyHistory() {
        _uiState.update { it.copy(showLoyaltyHistorySheet = true) }
    }

    fun closeLoyaltyHistory() {
        _uiState.update { it.copy(showLoyaltyHistorySheet = false) }
    }

    fun submitPaymentRequest(
        customerId: String,
        amount: Double,
        method: PaymentMethod,
        transactionRef: String,
        screenshotUri: String?,
        note: String?,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            shopRepository.submitPaymentRequest(customerId, amount, method, transactionRef, screenshotUri, note)
                .onSuccess {
                    showStatus("Payment request submitted for Admin review.")
                    onDone()
                }
                .onFailure {
                    showStatus(it.message ?: "Unable to submit payment request.")
                }
        }
    }

    fun createSupportTicket(
        customerId: String,
        category: SupportCategory,
        subject: String,
        initialMessage: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            shopRepository.createSupportTicket(customerId, category, subject, initialMessage)
                .onSuccess {
                    showStatus("Support request sent to Hridoy Telecom.")
                    onDone()
                }
                .onFailure {
                    showStatus(it.message ?: "Failed to create support ticket.")
                }
        }
    }

    fun replySupportTicket(ticketId: String, customerName: String, message: String) {
        viewModelScope.launch {
            shopRepository.replySupportTicket(ticketId, "CUSTOMER", customerName, message, null)
                .onSuccess { showStatus("Reply sent.") }
                .onFailure { showStatus(it.message ?: "Unable to send reply.") }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { shopRepository.markNotificationRead(notificationId) }
    }

    fun markAllNotificationsRead(customerId: String) {
        viewModelScope.launch { shopRepository.markAllNotificationsRead("CUSTOMER", customerId) }
    }

    fun openEditProfile(profile: CustomerProfile) {
        _uiState.update {
            it.copy(
                showEditProfileSheet = true,
                editFullName = profile.fullName,
                editAddress = profile.address,
                editCompanyName = profile.companyName ?: "",
                editEmail = profile.email ?: "",
                profileSavedBanner = false
            )
        }
    }

    fun closeEditProfile() {
        _uiState.update { it.copy(showEditProfileSheet = false) }
    }

    fun onEditFullNameChanged(value: String) {
        _uiState.update { it.copy(editFullName = value) }
    }

    fun onEditAddressChanged(value: String) {
        _uiState.update { it.copy(editAddress = value) }
    }

    fun onEditCompanyChanged(value: String) {
        _uiState.update { it.copy(editCompanyName = value) }
    }

    fun onEditEmailChanged(value: String) {
        _uiState.update { it.copy(editEmail = value) }
    }

    fun saveProfileUpdates(profileId: String, photoUri: String? = null) {
        val state = _uiState.value
        if (state.editFullName.trim().isEmpty() || state.editAddress.trim().isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            authRepository.updateProfileDetails(
                customerId = profileId,
                fullName = state.editFullName,
                address = state.editAddress,
                companyName = state.editCompanyName,
                email = state.editEmail,
                photoUri = photoUri
            )
            _uiState.update {
                it.copy(
                    isSavingProfile = false,
                    showEditProfileSheet = false,
                    profileSavedBanner = true
                )
            }
        }
    }

    fun updateProfilePhoto(profile: CustomerProfile, uri: String) {
        viewModelScope.launch {
            authRepository.updateProfileDetails(
                customerId = profile.id,
                fullName = profile.fullName,
                address = profile.address,
                companyName = profile.companyName,
                email = profile.email,
                photoUri = uri
            )
        }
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
            return CustomerDashboardViewModel(authRepository, shopRepository) as T
        }
    }
}
