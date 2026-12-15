package com.example.ui.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.domain.model.CustomerProfile
import com.example.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val showDigitalCardSheet: Boolean = false,
    val showMonthlySummarySheet: Boolean = false,
    val showEditProfileSheet: Boolean = false,
    val showLogoutDialog: Boolean = false,
    val editFullName: String = "",
    val editAddress: String = "",
    val editCompanyName: String = "",
    val editEmail: String = "",
    val isSavingProfile: Boolean = false,
    val profileSavedBanner: Boolean = false
)

class CustomerDashboardViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val customer: StateFlow<CustomerProfile?> = authRepository.activeCustomer.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val currentLanguage: StateFlow<AppLanguage> = authRepository.currentLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.ENGLISH
    )

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun selectTab(tab: CustomerNavTab) {
        _uiState.update { it.copy(selectedTab = tab, profileSavedBanner = false) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            authRepository.setLanguage(language)
        }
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

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerDashboardViewModel(authRepository) as T
        }
    }
}
