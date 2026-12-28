package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.common.ShareResultActionRow
import com.example.ui.theme.MyApplicationTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShareResultActionRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun collapsibleShareRowStartsCollapsedAndTogglesShareAndCopyButtons() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ShareResultActionRow(
                    shareText = "Daily test result",
                    clipboardLabel = "Test Result",
                    shareTag = "test_share_button",
                    copyTag = "test_copy_button",
                    collapsible = true,
                    isOledMode = false
                )
            }
        }

        composeTestRule.onNodeWithTag("share_result_toggle_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_share_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("test_copy_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("share_result_toggle_pill").performClick()
        composeTestRule.onNodeWithTag("test_share_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_copy_button").assertIsDisplayed()

        composeTestRule.onNodeWithTag("share_result_toggle_pill").performClick()
        composeTestRule.onNodeWithTag("test_share_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("test_copy_button").assertDoesNotExist()
    }

    @Test
    fun nonCollapsibleShareRowShowsShareAndCopyButtonsImmediately() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ShareResultActionRow(
                    shareText = "Daily sweep",
                    clipboardLabel = "Sweep",
                    shareTag = "sweep_share_button",
                    copyTag = "sweep_copy_button",
                    collapsible = false
                )
            }
        }

        composeTestRule.onNodeWithTag("share_result_toggle_pill").assertDoesNotExist()
        composeTestRule.onNodeWithTag("sweep_share_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sweep_copy_button").assertIsDisplayed()
    }
}
