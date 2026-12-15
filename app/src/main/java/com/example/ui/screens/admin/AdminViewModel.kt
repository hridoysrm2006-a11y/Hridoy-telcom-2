package com.example.ui.screens.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.model.CustomerProfile
import com.example.domain.model.VerificationStatus
import com.example.domain.repository.AuthRepository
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
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isChangingPassword: Boolean = false,
    val passwordError: AdminPasswordError = AdminPasswordError.NONE,
    val showChangePasswordSheet: Boolean = false,
    val passwordChangedBanner: Boolean = false,
    val showLogoutDialog: Boolean = false
)

class AdminViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val customers: StateFlow<List<CustomerProfile>> = authRepository.allCustomers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val currentLanguage: StateFlow<AppLanguage> = authRepository.currentLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.ENGLISH
    )

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun selectTab(tab: AdminNavTab) {
        _uiState.update { it.copy(selectedTab = tab, passwordChangedBanner = false) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            authRepository.setLanguage(language)
        }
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
                else -> {
                    _uiState.update { it.copy(isChangingPassword = false) }
                }
            }
        }
    }

    fun updateCustomerStatus(customerId: String, status: VerificationStatus) {
        viewModelScope.launch {
            authRepository.updateCustomerVerificationStatus(customerId, status)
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

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminViewModel(authRepository) as T
        }
    }
}
