package com.jaguar.gearbox

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.jaguar.gearbox.data.ToolMemoryStore
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.ui.components.ToolActions
import com.jaguar.gearbox.ui.components.ToolHistoryBinding
import com.jaguar.gearbox.ui.components.ToolScaffold
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ManualToolSaveUiTest {
    @get:Rule
    val compose = createComposeRule()
    private val context = IsolatedToolTestContext()
    @After
    fun cleanup() {
        context.cleanup()
    }

    @Test
    fun saveActionsReviewAndNameSeparateItemsWithoutAutomaticHistory() {
        val route = Tools.ROUTE_TEXT_TOOLS
        val tool = Tools.byRoute(route)!!
        val store = ToolMemoryStore(context)
        val inputs = mapOf("text" to "private draft")
        val config = mapOf("mode" to "EXAMPLE")
        val output = "reviewed result"
        compose.setContent {
            context.Provide {
                MaterialTheme {
                    val binding = ToolHistoryBinding(route, {}, inputs, output, config)
                    ToolScaffold(
                        tool.name,
                        tool.icon,
                        {},
                        history = binding
                    ) { ToolActions(onCopy = {}) }
                }
            }
        }

        val resultAction = context.getString(R.string.memory_save_result)
        compose.onNodeWithText(resultAction).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.shared_save_preview)).assertExists()
        compose.onNodeWithText(output).assertExists()
        compose.onNodeWithText(context.getString(R.string.shared_cancel)).performClick()
        assertTrue(store.savedResults().isEmpty())

        compose.onNodeWithText(resultAction).performScrollTo().performClick()
        enterNameAndSave("Example result")
        compose.waitUntil(5_000) { store.savedResults().isNotEmpty() }
        compose.onNodeWithContentDescription(context.getString(R.string.shared_more_tool_actions))
            .performClick()
        compose.onNodeWithText(context.getString(R.string.memory_save_preset)).performClick()
        enterNameAndSave("Example preset")
        compose.waitUntil(5_000) { store.presets().isNotEmpty() }

        assertEquals(inputs, store.savedResults().single().inputs)
        assertEquals(output, store.savedResults().single().output)
        assertEquals(config, store.presets().single().inputs)
        assertFalse(store.settings().permitsHistory(route))
        assertTrue(store.history(route).isEmpty())
    }

    private fun enterNameAndSave(name: String) {
        val save = context.getString(R.string.shared_save)
        compose.onNodeWithText(save).assertIsNotEnabled()
        compose.onNodeWithText(context.getString(R.string.shared_name)).performTextInput(name)
        compose.onNodeWithText(save).performClick()
    }
}
