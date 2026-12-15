package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.core.notifications.CloudNotificationSyncJobService
import com.example.core.notifications.HridoyNotificationDispatcher
import com.example.data.local.AppDatabase
import com.example.data.local.SessionPreferences
import com.example.data.local.SessionRole
import com.example.data.remote.SupabaseCloudSyncService
import com.example.data.repository.CustomerAuthRepositoryImpl
import com.example.data.repository.ShopRepositoryImpl
import com.example.domain.repository.AuthRepository
import com.example.domain.repository.ShopRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val sessionPreferences: SessionPreferences by lazy { SessionPreferences(application) }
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
    @Volatile
    private var startedActivitiesCount = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        HridoyNotificationDispatcher.ensureChannels(this)
        CloudNotificationSyncJobService.schedulePeriodicSync(this)

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {
                startedActivitiesCount++
            }
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {
                startedActivitiesCount = (startedActivitiesCount - 1).coerceAtLeast(0)
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })

        appScope.launch {
            container.shopRepository.ensureDefaultsInitialized()
            container.shopRepository.syncWithSupabaseIfConfigured()
            container.shopRepository.sendDailyDueRemindersIfNeeded()
            container.shopRepository.sendMonthEndRemindersIfNeeded()
        }

        // Real-time system push dispatcher for any new unread notification belonging to the active session
        appScope.launch {
            container.sessionPreferences.activeSession
                .flatMapLatest { session ->
                    when {
                        session == null -> flowOf(emptyList())
                        session.role == SessionRole.ADMIN -> container.database.engagementAndAuditDao().observeAdminNotifications()
                        else -> container.database.engagementAndAuditDao().observeCustomerNotifications(session.userId)
                    }
                }
                .collectLatest { notifications ->
                    HridoyNotificationDispatcher.dispatchNewNotifications(applicationContext, notifications)
                }
        }

        // Foreground periodic cloud sync every 25s when app is visible so remote alerts pop up immediately
        appScope.launch {
            while (isActive) {
                delay(25_000L)
                if (startedActivitiesCount > 0 && container.sessionPreferences.activeSession.first() != null) {
                    try {
                        container.shopRepository.syncWithSupabaseIfConfigured()
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}
