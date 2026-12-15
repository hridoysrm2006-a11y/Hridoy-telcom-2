package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.core.notifications.HridoyNotificationDispatcher
import com.example.data.local.NotificationEntity
import com.example.ui.components.BrandLoadingScreen
import com.example.ui.theme.HridoyTelecomTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string and brand drawables from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Hridoy Telecom", context.getString(R.string.app_name))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher))
        assertNotNull(ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.ic_launcher_monochrome))
        assertNotNull(ContextCompat.getDrawable(context, R.drawable.splash_window_background))
    }

    @Test
    fun `brand loading screen displays branding and status`() {
        composeTestRule.setContent {
            HridoyTelecomTheme {
                BrandLoadingScreen()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("brand_loading_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("HRIDOY TELECOM").assertIsDisplayed()
    }

    @Test
    fun `push notification channels and deduplicated system dispatch work`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        HridoyNotificationDispatcher.ensureChannels(app)
        assertNotNull(nm.getNotificationChannel(HridoyNotificationDispatcher.CHANNEL_CUSTOMER))
        assertNotNull(nm.getNotificationChannel(HridoyNotificationDispatcher.CHANNEL_ADMIN))

        val alert = NotificationEntity(
            id = "notif-push-1",
            recipientRole = "CUSTOMER",
            recipientCustomerId = "cust-1",
            type = "MEMO_CREATED",
            title = "New Memo #0001",
            body = "Total ৳500 due.",
            isRead = false,
            dedupeKey = "MEMO_PUSH_1",
            createdAtMillis = System.currentTimeMillis()
        )
        HridoyNotificationDispatcher.dispatchNewNotifications(app, listOf(alert))
        assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)

        // Dispatching same notification again should deduplicate
        HridoyNotificationDispatcher.dispatchNewNotifications(app, listOf(alert))
        assertEquals(1, Shadows.shadowOf(nm).allNotifications.size)
    }

    @Test
    fun `save to downloads saves pdf into system downloads`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempPdf = java.io.File(context.cacheDir, "HridoyTelecom_Memo_0001.pdf").apply {
            writeText("%PDF-1.4\n%test memo content")
        }
        val saved = com.example.core.export.ShareHelper.saveToDownloads(context, tempPdf).getOrThrow()
        assertEquals("HridoyTelecom_Memo_0001.pdf", saved.fileName)
        assertNotNull(saved.uri)
    }
}
