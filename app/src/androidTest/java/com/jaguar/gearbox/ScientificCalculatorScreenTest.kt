package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.jaguar.gearbox.data.ToolMemorySettings
import com.jaguar.gearbox.data.ToolMemoryStore
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.ui.components.LocalConsumeToolImport
import com.jaguar.gearbox.ui.components.LocalToolImport
import com.jaguar.gearbox.ui.components.ToolImport
import com.jaguar.gearbox.ui.tools.ScientificCalculatorScreen
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScientificCalculatorScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private val isolated = IsolatedToolTestContext()
    @After
    fun cleanup() {
        isolated.cleanup()
    }

    private val inputs = mapOf("expression" to " 2^3 ", "angleMode" to "DEG")
    private fun output() = isolated.getString(R.string.scientific_output, " 2^3 ", "DEG", "8.0")
    @Test
    fun explicitImportRequiresCalculateAndModeChangeClearsOutput() {
        val pending =
            mutableStateOf<ToolImport?>(ToolImport(Tools.ROUTE_SCIENTIFIC_CALCULATOR, inputs))
        compose.setContent {
            isolated.Provide {
                MaterialTheme {
                    CompositionLocalProvider(
                        LocalToolImport provides pending.value,
                        LocalConsumeToolImport provides {
                            pending.value = null
                        }) { ScientificCalculatorScreen({}) }
                }
            }
        }
        compose.onNodeWithText(output()).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.scientific_calculate)).performScrollTo()
            .performClick()
        compose.onNodeWithText(output()).assertExists()
        compose.runOnIdle {
            pending.value = ToolImport(
                Tools.ROUTE_SCIENTIFIC_CALCULATOR,
                mapOf("angleMode" to "RAD"),
                modeOnly = true
            )
        }
        compose.onNodeWithText(output()).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.scientific_expression))
            .assertTextContains(" 2^3 ")
    }

    @Test
    fun starterExpressionDoesNotCalculateUntilAsked() {
        compose.setContent { isolated.Provide { MaterialTheme { ScientificCalculatorScreen({}) } } }
        compose.onNodeWithText(isolated.getString(R.string.scientific_try_example)).performScrollTo().performClick()
        val example = isolated.getString(R.string.scientific_example_expression)
        val expected = isolated.getString(R.string.scientific_output, example, "DEG", "11.0")
        compose.onNodeWithText(isolated.getString(R.string.scientific_expression)).assertTextContains(example)
        compose.onNodeWithText(expected).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.scientific_calculate)).performScrollTo().performClick()
        compose.onNodeWithText(expected).assertExists()
    }

    @Test
    fun rememberedResultHydratesWithoutReplayingHistory() {
        val store = ToolMemoryStore(isolated)
        assertTrue(
            store.saveSettings(
                ToolMemorySettings(
                    rememberResults = true,
                    historyEnabled = true
                )
            )
        )
        assertTrue(store.saveResult(Tools.ROUTE_SCIENTIFIC_CALCULATOR, inputs, "old output"))
        compose.setContent { isolated.Provide { MaterialTheme { ScientificCalculatorScreen({}) } } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(output()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.mainClock.advanceTimeBy(1_600)
        compose.waitForIdle()
        Thread.sleep(1_500)
        assertTrue(store.history(Tools.ROUTE_SCIENTIFIC_CALCULATOR).isEmpty())
    }
}
