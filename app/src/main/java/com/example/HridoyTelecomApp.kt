package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.remote.SupabaseCloudSyncService
import com.example.data.repository.CustomerAuthRepositoryImpl
import com.example.data.repository.ShopRepositoryImpl
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.ShopRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    private val sessionPreferences: SessionPreferences by lazy { SessionPreferences(application) }
    private val cloudSyncService: SupabaseCloudSyncService by lazy { SupabaseCloudSyncService() }

    val authRepository: AuthRepository by lazy {
        CustomerAuthRepositoryImpl(
            db = database,
            sessionPreferences = sessionPreferences,
            cloudSyncService = cloudSyncService
        )
    }

    val shopRepository: ShopRepository by lazy {
        ShopRepositoryImpl(
            db = database,
            sessionPreferences = sessionPreferences,
            cloudSyncService = cloudSyncService
        )
    }
}

class HridoyTelecomApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.shopRepository.ensureDefaultsInitialized()
            container.shopRepository.syncWithSupabaseIfConfigured()
            container.shopRepository.sendDailyDueRemindersIfNeeded()
            container.shopRepository.sendMonthEndRemindersIfNeeded()
        }
    }
}
