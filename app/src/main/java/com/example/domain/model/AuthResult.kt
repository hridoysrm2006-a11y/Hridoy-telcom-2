package com.example.domain.model

sealed interface AuthResult {
    data class CustomerSuccess(val customer: CustomerProfile) : AuthResult
    data class AdminSuccess(val username: String, val mustChangePassword: Boolean) : AuthResult
    data class Error(val messageKey: AuthErrorType, val retryAfterSeconds: Int = 0) : AuthResult
}

sealed interface AuthSessionState {
    data object Unauthenticated : AuthSessionState
    data class Customer(val profile: CustomerProfile) : AuthSessionState
    data class Admin(val username: String, val mustChangePassword: Boolean) : AuthSessionState
}

enum class AuthErrorType {
    INVALID_CREDENTIALS,
    RATE_LIMITED,
    ACCOUNT_BLOCKED,
    MOBILE_ALREADY_EXISTS,
    ACCOUNT_NOT_FOUND,
    PASSWORD_SAME_AS_INITIAL
}
