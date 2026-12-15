package com.example.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.NotificationEntity

object HridoyNotificationDispatcher {
    private const val PREFS_NAME = "hridoy_push_prefs"
    private const val KEY_DISPATCHED_KEYS = "dispatched_notification_keys"
    const val CHANNEL_CUSTOMER = "hridoy_customer_alerts"
    const val CHANNEL_ADMIN = "hridoy_admin_alerts"
    private const val MAX_STORED_KEYS = 400

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val customerChannel = NotificationChannel(
            CHANNEL_CUSTOMER,
            "Customer Alerts & Memos",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Memos, due reminders, payment updates, and Friday Lucky rewards"
            enableVibration(true)
        }

        val adminChannel = NotificationChannel(
            CHANNEL_ADMIN,
            "Admin Shop Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "New customer registrations, payment requests, and support tickets"
            enableVibration(true)
        }

        manager.createNotificationChannel(customerChannel)
        manager.createNotificationChannel(adminChannel)
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun areSystemNotificationsEnabled(context: Context): Boolean =
        hasPostNotificationPermission(context) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    @Synchronized
    fun dispatchNewNotifications(
        context: Context,
        notifications: List<NotificationEntity>,
        maxInstantPop: Int = 3
    ) {
        if (notifications.isEmpty()) return
        ensureChannels(context)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_DISPATCHED_KEYS, emptySet())?.toMutableSet() ?: mutableSetOf()

        val unseenUnread = notifications
            .filter { !it.isRead }
            .filter { entity ->
                val key = entity.dedupeKey.ifBlank { entity.id }
                entity.id !in seen && key !in seen
            }
            .sortedByDescending { it.createdAtMillis }

        if (unseenUnread.isEmpty()) return

        // Always record all unseen notifications so an old backlog doesn't replay repeatedly
        unseenUnread.forEach { entity ->
            seen.add(entity.id)
            if (entity.dedupeKey.isNotBlank()) seen.add(entity.dedupeKey)
        }
        val trimmed = if (seen.size > MAX_STORED_KEYS) {
            seen.toList().takeLast(MAX_STORED_KEYS).toSet()
        } else {
            seen.toSet()
        }
        prefs.edit().putStringSet(KEY_DISPATCHED_KEYS, trimmed).apply()

        if (!areSystemNotificationsEnabled(context)) return

        val toPost = unseenUnread.take(maxInstantPop)
        toPost.forEach { entity ->
            val channelId = if (entity.recipientRole == "ADMIN") CHANNEL_ADMIN else CHANNEL_CUSTOMER
            postSystemNotification(
                context = context,
                notificationId = entity.id.hashCode(),
                channelId = channelId,
                title = entity.title,
                body = entity.body
            )
        }
    }

    fun sendTestPush(context: Context, isAdmin: Boolean): Boolean {
        ensureChannels(context)
        if (!areSystemNotificationsEnabled(context)) return false
        val channelId = if (isAdmin) CHANNEL_ADMIN else CHANNEL_CUSTOMER
        val title = if (isAdmin) {
            "Hridoy Telecom Admin Push Active"
        } else {
            "Hridoy Telecom Push Alerts Active"
        }
        val body = if (isAdmin) {
            "You will receive instant alerts for new registrations, payment requests, and support tickets."
        } else {
            "You will receive instant notifications for memos, payment approvals, due reminders, and rewards."
        }
        return postSystemNotification(
            context = context,
            notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            channelId = channelId,
            title = title,
            body = body
        )
    }

    private fun postSystemNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String
    ): Boolean {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setColor(0xFF0A4D3C.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
