package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app launches through splash welcome home quran qibla more settings bookmarks and reader without crashing`() {
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isNotEmpty()) {
            // Switch locale to Arabic and back to English to verify LocalizedContextWrapper
            composeRule.onNodeWithTag("lang_ar").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("lang_en").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("welcome_continue_button").performClick()
            composeRule.waitUntil(timeoutMillis = 10_000L) {
                composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
            }
        }

        composeRule.onNodeWithTag("tab_quran").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("quran_tab_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("tab_qibla").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("qibla_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("tab_more").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("more_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Settings (uses rememberLauncherForActivityResult & mosque emblem)
        composeRule.onNodeWithTag("more_settings").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("settings_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_profile_card").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("about_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("settings_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("more_screen").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Bookmarks empty state (uses realistic Qur'an image)
        composeRule.onNodeWithTag("more_bookmarks").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("bookmarks_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("top_bar_back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("more_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("tab_home").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("home_screen").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("continue_reading_card").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithTag("reader_screen").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
