package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.jaguar.gearbox.ui.tools.AspectRatioScreen
import org.junit.After
import org.junit.Rule
import org.junit.Test

class ToolReferenceFooterTest {
    @get:Rule
    val compose = createComposeRule()
    private val context = IsolatedToolTestContext()
    @After
    fun cleanup() {
        context.cleanup()
    }

    @Test
    fun aspectRatioReferenceIsAvailableWithoutInterruptingTheCalculation() {
        compose.setContent { context.Provide { MaterialTheme { AspectRatioScreen({}) } } }
        val show = context.getString(R.string.reference_show)
        val hide = context.getString(R.string.reference_hide)
        val reference = context.getString(R.string.aspect_rounding)

        compose.onNodeWithText(context.getString(R.string.aspect_calculate)).assertExists()
        compose.onNodeWithText(context.getString(R.string.aspect_result_title)).assertExists()
        compose.onNodeWithText(reference).assertDoesNotExist()
        compose.onNodeWithText(show).performScrollTo().performClick()
        compose.onNodeWithText(reference).assertExists()
        compose.onNodeWithText(hide).performScrollTo().performClick()
        compose.onNodeWithText(reference).assertDoesNotExist()
    }
}
