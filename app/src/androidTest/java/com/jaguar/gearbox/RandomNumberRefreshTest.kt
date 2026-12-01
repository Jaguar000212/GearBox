package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.jaguar.gearbox.ui.tools.RandomNumberScreen
import org.junit.Rule
import org.junit.Test

class RandomNumberRefreshTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun editedBoundsInvalidateResultAndSharing() {
        rule.setContent { MaterialTheme { RandomNumberScreen {} } }
        rule.onNodeWithText("Minimum").performTextInput("12")
        rule.onNodeWithText("Maximum").performTextInput("12")
        rule.onNodeWithText("Generate").performScrollTo().performClick()
        rule.onNodeWithText("Range: 12 to 12 (inclusive)").assertExists()
        rule.onNodeWithText("Copy").performScrollTo().assertIsEnabled()
        rule.onNodeWithText("Maximum").performScrollTo().performTextReplacement("30")
        rule.onNodeWithText("Copy").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Share").assertIsNotEnabled()
    }

    @Test
    fun signToggleNormalizesExplicitSignsAndWhitespace() {
        rule.setContent { MaterialTheme { RandomNumberScreen {} } }
        rule.onNodeWithText("Minimum").performTextInput(" +12 ")
        rule.onNodeWithText("Maximum").performTextInput(" 12 ")
        rule.onNodeWithContentDescription("Toggle Minimum sign").performClick()
        rule.onNodeWithContentDescription("Toggle Maximum sign").performClick()
        rule.onNodeWithText("Minimum").assertTextContains("-12")
        rule.onNodeWithText("Maximum").assertTextContains("-12")
        rule.onNodeWithText("Generate").performScrollTo().performClick()
        rule.onNodeWithText("Range: -12 to -12 (inclusive)").assertExists()
        rule.onNodeWithText("Minimum").performScrollTo().performTextReplacement(" -12 ")
        rule.onNodeWithContentDescription("Toggle Minimum sign").performClick()
        rule.onNodeWithText("Minimum").assertTextContains("12")
        rule.onNodeWithText("Copy").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun invalidBoundsHaveFieldErrorsAndClearResetsForm() {
        rule.setContent { MaterialTheme { RandomNumberScreen {} } }
        rule.onNodeWithText("Minimum").performTextInput("20")
        rule.onNodeWithText("Maximum").performTextInput("10")
        rule.onNodeWithText("Generate").performClick()
        rule.onNodeWithText("Maximum must be at least the minimum.").assertExists()
        rule.onNodeWithText("Clear").performScrollTo().performClick()
        rule.onNodeWithText("Maximum must be at least the minimum.").assertDoesNotExist()
        rule.onNodeWithText("Copy").assertIsNotEnabled()
    }
}
