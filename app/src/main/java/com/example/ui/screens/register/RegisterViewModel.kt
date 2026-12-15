package com.example.ui.screens.register

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.core.util.Formatters
import com.example.domain.model.AuthErrorType
import com.example.domain.model.AuthResult
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.RegistrationRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RegisterErrorKey {
    NONE,
    NAME_REQUIRED,
    MOBILE_INVALID,
    MOBILE_ALREADY_EXISTS,
    PASSWORD_TOO_SHORT,
    PASSWORD_MISMATCH,
    ADDRESS_REQUIRED,
    EMAIL_INVALID
}

data class RegisterUiState(
    val fullName: String = "",
    val mobileNumber: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val address: String = "",
    val companyName: String = "",
    val email: String = "",
    val photoUri: String? = null,
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val nameError: RegisterErrorKey = RegisterErrorKey.NONE,
    val mobileError: RegisterErrorKey = RegisterErrorKey.NONE,
    val passwordError: RegisterErrorKey = RegisterErrorKey.NONE,
    val confirmPasswordError: RegisterErrorKey = RegisterErrorKey.NONE,
    val addressError: RegisterErrorKey = RegisterErrorKey.NONE,
    val emailError: RegisterErrorKey = RegisterErrorKey.NONE
)

class RegisterViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    val currentLanguage: StateFlow<AppLanguage> = authRepository.currentLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.ENGLISH
    )

    fun onFullNameChanged(value: String) {
        _uiState.update { it.copy(fullName = value, nameError = RegisterErrorKey.NONE) }
    }

    fun onMobileChanged(value: String) {
        _uiState.update { it.copy(mobileNumber = value, mobileError = RegisterErrorKey.NONE) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, passwordError = RegisterErrorKey.NONE) }
    }

    fun onConfirmPasswordChanged(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = RegisterErrorKey.NONE) }
    }

    fun onAddressChanged(value: String) {
        _uiState.update { it.copy(address = value, addressError = RegisterErrorKey.NONE) }
    }

    fun onCompanyNameChanged(value: String) {
        _uiState.update { it.copy(companyName = value) }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(email = value, emailError = RegisterErrorKey.NONE) }
    }

    fun onPhotoSelected(uri: String?) {
        _uiState.update { it.copy(photoUri = uri) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            authRepository.setLanguage(language)
        }
    }

    fun submitRegistration(onSuccess: () -> Unit) {
        val state = _uiState.value
        val nameErr = if (state.fullName.trim().isEmpty()) RegisterErrorKey.NAME_REQUIRED else RegisterErrorKey.NONE
        val mobileErr = if (!Formatters.isValidBangladeshMobile(state.mobileNumber)) RegisterErrorKey.MOBILE_INVALID else RegisterErrorKey.NONE
        val passErr = if (state.password.length < 6) RegisterErrorKey.PASSWORD_TOO_SHORT else RegisterErrorKey.NONE
        val confirmErr = if (state.confirmPassword != state.password || state.confirmPassword.isEmpty()) RegisterErrorKey.PASSWORD_MISMATCH else RegisterErrorKey.NONE
        val addrErr = if (state.address.trim().isEmpty()) RegisterErrorKey.ADDRESS_REQUIRED else RegisterErrorKey.NONE
        val trimmedEmail = state.email.trim()
        val emailErr = if (trimmedEmail.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            RegisterErrorKey.EMAIL_INVALID
        } else {
            RegisterErrorKey.NONE
        }

        if (listOf(nameErr, mobileErr, passErr, confirmErr, addrErr, emailErr).any { it != RegisterErrorKey.NONE }) {
            _uiState.update {
                it.copy(
                    nameError = nameErr,
                    mobileError = mobileErr,
                    passwordError = passErr,
                    confirmPasswordError = confirmErr,
                    addressError = addrErr,
                    emailError = emailErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            val result = authRepository.registerCustomer(
                RegistrationRequest(
                    fullName = state.fullName,
                    mobileNumber = state.mobileNumber,
                    password = state.password,
                    address = state.address,
                    companyName = state.companyName,
                    email = trimmedEmail.ifEmpty { null },
                    photoUri = state.photoUri
                )
            )

            when (result) {
                is AuthResult.CustomerSuccess, is AuthResult.AdminSuccess -> {
                    _uiState.update { it.copy(isSubmitting = false, password = "", confirmPassword = "") }
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            mobileError = if (result.messageKey == AuthErrorType.MOBILE_ALREADY_EXISTS) {
                                RegisterErrorKey.MOBILE_ALREADY_EXISTS
                            } else {
                                RegisterErrorKey.NONE
                            }
                        )
                    }
                }
            }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RegisterViewModel(authRepository) as T
        }
    }
}
