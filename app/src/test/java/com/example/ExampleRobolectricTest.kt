package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.BrandLoadingScreen
import com.example.ui.theme.HridoyTelecomTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
}
