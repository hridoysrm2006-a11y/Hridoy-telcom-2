package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.CustomerAuthRepositoryImpl
import com.example.domain.repository.AuthRepository

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    private val sessionPreferences: SessionPreferences by lazy { SessionPreferences(application) }

    val authRepository: AuthRepository by lazy {
        CustomerAuthRepositoryImpl(
            customerDao = database.customerDao(),
            adminDao = database.adminDao(),
            sessionPreferences = sessionPreferences
        )
    }
}

class HridoyTelecomApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
