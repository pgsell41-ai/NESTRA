package com.example.nestra

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.BuildConfig
import com.example.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NestraUiComposeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `launch nestra shows 5 nav destinations and navigates across screens`() {
        composeRule.mainClock.advanceTimeBy(1000L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_explore").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_add").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_spaces").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_settings").assertIsDisplayed()

        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("empty_vault_card"))
        composeRule.onNodeWithText("Your Memory Vault Awaits").assertIsDisplayed()

        // Navigate to Explore
        composeRule.onNodeWithTag("nav_explore").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("explore_screen").assertIsDisplayed()

        // Navigate to Spaces & create Bedroom
        composeRule.onNodeWithTag("nav_spaces").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spaces_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("create_space_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("new_space_name_input").performTextInput("Bedroom")
        composeRule.onNodeWithTag("confirm_create_space_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Bedroom").assertIsDisplayed()

        // Navigate to Add
        composeRule.onNodeWithTag("nav_add").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_edit_item_screen").assertIsDisplayed()

        // Navigate to Settings -> About NESTRA (allow earlier space-created snackbar to dismiss)
        composeRule.mainClock.advanceTimeBy(5000L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("open_about_button"))
        composeRule.onNodeWithTag("open_about_button").performClick()
        composeRule.mainClock.advanceTimeBy(800L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("about_screen").assertIsDisplayed()
        composeRule.onNodeWithText("NESTRA").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Your World. Never Forgotten.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("PRODUCED BY").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("YUGAI").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("FOUNDER & CEO").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Yugant Patil").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("© 2026 NESTRA. All Rights Reserved.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("about_back_button").performClick()
        composeRule.mainClock.advanceTimeBy(800L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_screen").assertIsDisplayed()
    }
}
