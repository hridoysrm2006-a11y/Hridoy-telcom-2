package com.example.core.notifications

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.HridoyTelecomApp
import com.example.data.local.SessionRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CloudNotificationSyncJobService : JobService() {
    private val jobScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val app = application as? HridoyTelecomApp ?: return false
        runningJob = jobScope.launch {
            try {
                val container = app.container
                container.shopRepository.syncWithSupabaseIfConfigured()
                container.shopRepository.sendDailyDueRemindersIfNeeded()
                container.shopRepository.sendMonthEndRemindersIfNeeded()

                val session = container.sessionPreferences.activeSession.first()
                if (session != null) {
                    val notifications = if (session.role == SessionRole.ADMIN) {
                        container.database.engagementAndAuditDao().observeAdminNotifications().first()
                    } else {
                        container.database.engagementAndAuditDao().observeCustomerNotifications(session.userId).first()
                    }
                    HridoyNotificationDispatcher.dispatchNewNotifications(applicationContext, notifications)
                }
            } catch (_: Exception) {
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true
    }

    override fun onDestroy() {
        jobScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val JOB_ID = 4107

        fun schedulePeriodicSync(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.getPendingJob(JOB_ID) != null) return

            val component = ComponentName(context, CloudNotificationSyncJobService::class.java)
            val jobInfo = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(15L * 60L * 1000L)
                .setPersisted(false)
                .build()
            scheduler.schedule(jobInfo)
        }
    }
}
