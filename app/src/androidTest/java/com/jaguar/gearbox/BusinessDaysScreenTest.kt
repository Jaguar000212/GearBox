package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.jaguar.gearbox.data.ToolMemorySettings
import com.jaguar.gearbox.data.ToolMemoryStore
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.ui.components.LocalConsumeToolImport
import com.jaguar.gearbox.ui.components.LocalToolImport
import com.jaguar.gearbox.ui.components.ToolImport
import com.jaguar.gearbox.ui.tools.BusinessDaysScreen
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BusinessDaysScreenTest {
    @get:Rule
    val compose = createComposeRule()
    private val isolated = IsolatedToolTestContext()
    @After
    fun cleanup() {
        isolated.cleanup()
    }

    private val inputs = mapOf(
        "mode" to "ADD", "start" to "2026-11-20", "end" to "2026-11-23", "offset" to "1",
        "weekendMask" to "96", "excludedDates" to " 2026-11-23\n2026-11-23 "
    )

    private fun output() =
        isolated.getString(R.string.business_result_date, "2026-11-24", "2026-11-20", 1)

    @Test
    fun explicitImportRequiresCalculateAndSameInputRestoreClearsResult() {
        val pending =
            mutableStateOf<ToolImport?>(ToolImport(Tools.ROUTE_BUSINESS_DAY_PLANNER, inputs))
        compose.setContent {
            isolated.Provide {
                MaterialTheme {
                    CompositionLocalProvider(
                        LocalToolImport provides pending.value,
                        LocalConsumeToolImport provides {
                            pending.value = null
                        }) { BusinessDaysScreen({}) }
                }
            }
        }
        compose.onNodeWithText(output()).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.business_calculate)).performScrollTo()
            .performClick()
        compose.onNodeWithText(output()).assertExists()
        compose.runOnIdle { pending.value = ToolImport(Tools.ROUTE_BUSINESS_DAY_PLANNER, inputs) }
        compose.onNodeWithText(output()).assertDoesNotExist()
    }

    @Test
    fun modesShowOnlyTheirOwnFieldAndKeepDraftsWhenSwitched() {
        val pending = mutableStateOf<ToolImport?>(null)
        compose.setContent {
            isolated.Provide {
                MaterialTheme {
                    CompositionLocalProvider(
                        LocalToolImport provides pending.value,
                        LocalConsumeToolImport provides {
                            pending.value = null
                        }) { BusinessDaysScreen({}) }
                }
            }
        }
        val offset = isolated.getString(R.string.business_offset)
        val end = isolated.getString(R.string.business_end)
        compose.onNodeWithText(offset).assertExists()
        compose.onNodeWithText(end).assertDoesNotExist()
        compose.onNodeWithText(offset).performScrollTo().performTextReplacement("")
        fun select(label: Int) {
            val current =
                isolated.getString(if (label == R.string.business_count) R.string.business_add else R.string.business_count)
            val trigger = isolated.getString(
                R.string.shared_label_value,
                isolated.getString(R.string.business_mode),
                current
            )
            compose.onNodeWithText(trigger).performScrollTo().performClick()
            compose.onNodeWithText(isolated.getString(label)).performClick()
        }
        select(R.string.business_count)
        compose.onNodeWithText(end).assertExists()
        compose.onNodeWithText(offset).assertDoesNotExist()
        compose.onNodeWithText(isolated.getString(R.string.business_calculate)).assertIsEnabled()
        select(R.string.business_add)
        compose.onNodeWithText(offset).assertExists()
        compose.onNodeWithText(isolated.getString(R.string.business_calculate)).assertIsNotEnabled()
    }

    @Test
    fun rememberedResultPreservesRawExclusionsAndDoesNotReplayHistory() {
        val store = ToolMemoryStore(isolated)
        assertTrue(
            store.saveSettings(
                ToolMemorySettings(
                    rememberResults = true,
                    historyEnabled = true
                )
            )
        )
        assertTrue(store.saveResult(Tools.ROUTE_BUSINESS_DAY_PLANNER, inputs, "old result"))
        compose.setContent { isolated.Provide { MaterialTheme { BusinessDaysScreen({}) } } }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(output()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.mainClock.advanceTimeBy(1_600)
        compose.waitForIdle()
        Thread.sleep(1_500)
        assertTrue(store.history(Tools.ROUTE_BUSINESS_DAY_PLANNER).isEmpty())
    }
}
