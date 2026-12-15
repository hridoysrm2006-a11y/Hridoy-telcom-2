package com.example.domain.model

sealed interface AuthResult {
    data class Success(val customer: CustomerProfile) : AuthResult
    data class Error(val messageKey: AuthErrorType, val retryAfterSeconds: Int = 0) : AuthResult
}

enum class AuthErrorType {
    INVALID_CREDENTIALS,
    RATE_LIMITED,
    ACCOUNT_BLOCKED,
    MOBILE_ALREADY_EXISTS,
    ACCOUNT_NOT_FOUND
}
