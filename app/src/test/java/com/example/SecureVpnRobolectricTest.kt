package com.example

import android.app.Application
import android.content.ComponentName
import android.os.Binder
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w412dp-h915dp")
class SecureVpnRobolectricTest {

    private val composeRule = createAndroidComposeRule<MainActivity>()

    private val serviceShadowRule = object : ExternalResource() {
        override fun before() {
            val app = ApplicationProvider.getApplicationContext<Application>()
            val serviceName = ComponentName(app.packageName, "com.tim.openvpn.service.OpenVPNService")
            Shadows.shadowOf(app).setComponentNameAndServiceForBindService(serviceName, Binder())
            Shadows.shadowOf(app).setComponentNameAndServiceForBindServiceForIntent(
                android.content.Intent().setComponent(serviceName),
                serviceName,
                Binder()
            )
        }
    }

    @get:Rule
    val ruleChain: RuleChain = RuleChain.outerRule(serviceShadowRule).around(composeRule)

    @Test
    fun `home screen renders primary SecureVPN sections, progress sheet, and navigates tabs`() {
        composeRule.onNodeWithTag("connect_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vpn_progress_card").assertIsDisplayed()
        composeRule.onNodeWithTag("select_server_card").assertIsDisplayed()
        composeRule.onNodeWithTag("vpn_statistics_card").performScrollTo().assertIsDisplayed()

        // Tap live progress card ("All Progress") to open detailed progress & engine log sheet
        composeRule.onNodeWithTag("vpn_progress_card").performScrollTo().performClick()
        composeRule.onNodeWithTag("connection_progress_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("VPN Connection Progress").assertIsDisplayed()
        composeRule.onNodeWithTag("progress_sheet_logs").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_stats").performClick()
        composeRule.onNodeWithText("Network & IP Statistics").assertIsDisplayed()
        composeRule.onNodeWithTag("ip_verification_card").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_upgrade").performClick()
        composeRule.onNodeWithText("Pro Tunneling Tools").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_help").performClick()
        composeRule.onNodeWithText("Diagnostics & Help").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.onNodeWithTag("connect_button").assertIsDisplayed()
    }
}
