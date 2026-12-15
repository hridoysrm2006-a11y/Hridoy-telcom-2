package com.example.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.util.Formatters
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginErrorKey {
    NONE,
    IDENTIFIER_REQUIRED,
    PASSWORD_REQUIRED,
    INVALID_CREDENTIALS,
    RATE_LIMITED,
    ACCOUNT_BLOCKED
}

enum class ResetErrorKey {
    NONE,
    MOBILE_INVALID,
    PASSWORD_TOO_SHORT,
    PASSWORD_MISMATCH,
    ACCOUNT_NOT_FOUND
}

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val identifierError: LoginErrorKey = LoginErrorKey.NONE,
    val passwordError: LoginErrorKey = LoginErrorKey.NONE,
    val generalError: LoginErrorKey = LoginErrorKey.NONE,
    val retryAfterSeconds: Int = 0,
    val showResetSheet: Boolean = false,
    val resetMobile: String = "",
    val resetNewPassword: String = "",
    val resetConfirmPassword: String = "",
    val isResetLoading: Boolean = false,
    val resetError: ResetErrorKey = ResetErrorKey.NONE,
    val resetSuccessMessage: Boolean = false
)

class LoginViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    val currentLanguage: StateFlow<AppLanguage> = authRepository.currentLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.ENGLISH
    )

    fun onIdentifierChanged(value: String) {
        _uiState.update {
            it.copy(
                identifier = value,
                identifierError = LoginErrorKey.NONE,
                generalError = LoginErrorKey.NONE
            )
        }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                passwordError = LoginErrorKey.NONE,
                generalError = LoginErrorKey.NONE
            )
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            authRepository.setLanguage(language)
        }
    }

    fun submitLogin(
        onCustomerSuccess: () -> Unit,
        onAdminSuccess: (mustChangePassword: Boolean) -> Unit
    ) {
        val current = _uiState.value
        val identifierValid = current.identifier.trim().isNotEmpty()
        val passwordValid = current.password.isNotEmpty()

        if (!identifierValid || !passwordValid) {
            _uiState.update {
                it.copy(
                    identifierError = if (identifierValid) LoginErrorKey.NONE else LoginErrorKey.IDENTIFIER_REQUIRED,
                    passwordError = if (passwordValid) LoginErrorKey.NONE else LoginErrorKey.PASSWORD_REQUIRED
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = LoginErrorKey.NONE) }
            when (val result = authRepository.login(current.identifier, current.password)) {
                is AuthResult.CustomerSuccess -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    onCustomerSuccess()
                }
                is AuthResult.AdminSuccess -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    onAdminSuccess(result.mustChangePassword)
                }
                is AuthResult.Error -> {
                    val errorKey = when (result.messageKey) {
                        AuthErrorType.RATE_LIMITED -> LoginErrorKey.RATE_LIMITED
                        AuthErrorType.ACCOUNT_BLOCKED -> LoginErrorKey.ACCOUNT_BLOCKED
                        else -> LoginErrorKey.INVALID_CREDENTIALS
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            generalError = errorKey,
                            retryAfterSeconds = result.retryAfterSeconds
                        )
                    }
                }
            }
        }
    }

    fun openResetSheet() {
        _uiState.update {
            it.copy(
                showResetSheet = true,
                resetMobile = if (Formatters.isValidBangladeshMobile(it.identifier)) it.identifier else "",
                resetNewPassword = "",
                resetConfirmPassword = "",
                resetError = ResetErrorKey.NONE,
                resetSuccessMessage = false
            )
        }
    }

    fun dismissResetSheet() {
        _uiState.update { it.copy(showResetSheet = false) }
    }

    fun onResetMobileChanged(value: String) {
        _uiState.update { it.copy(resetMobile = value, resetError = ResetErrorKey.NONE) }
    }

    fun onResetNewPasswordChanged(value: String) {
        _uiState.update { it.copy(resetNewPassword = value, resetError = ResetErrorKey.NONE) }
    }

    fun onResetConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(resetConfirmPassword = value, resetError = ResetErrorKey.NONE) }
    }

    fun submitPasswordReset() {
        val state = _uiState.value
        if (!Formatters.isValidBangladeshMobile(state.resetMobile)) {
            _uiState.update { it.copy(resetError = ResetErrorKey.MOBILE_INVALID) }
            return
        }
        if (state.resetNewPassword.length < 6) {
            _uiState.update { it.copy(resetError = ResetErrorKey.PASSWORD_TOO_SHORT) }
            return
        }
        if (state.resetNewPassword != state.resetConfirmPassword) {
            _uiState.update { it.copy(resetError = ResetErrorKey.PASSWORD_MISMATCH) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isResetLoading = true, resetError = ResetErrorKey.NONE) }
            when (authRepository.resetPassword(state.resetMobile, state.resetNewPassword)) {
                is AuthResult.CustomerSuccess, is AuthResult.AdminSuccess -> {
                    _uiState.update {
                        it.copy(
                            isResetLoading = false,
                            resetSuccessMessage = true,
                            identifier = Formatters.normalizeBangladeshMobile(state.resetMobile),
                            password = ""
                        )
                    }
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isResetLoading = false,
                            resetError = ResetErrorKey.ACCOUNT_NOT_FOUND
                        )
                    }
                }
            }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(authRepository) as T
        }
    }
}
