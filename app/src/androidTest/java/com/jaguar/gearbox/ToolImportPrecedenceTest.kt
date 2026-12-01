package com.jaguar.gearbox

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.jaguar.gearbox.ui.components.LocalConsumeToolImport
import com.jaguar.gearbox.ui.components.LocalToolImport
import com.jaguar.gearbox.ui.components.ToolHistoryBinding
import com.jaguar.gearbox.ui.components.ToolHistoryDialog
import com.jaguar.gearbox.ui.components.ToolImport
import com.jaguar.gearbox.ui.components.rememberToolHistory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.UUID

class ToolImportPrecedenceTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var isolatedDirectory: File? = null
    @After
    fun cleanup() {
        isolatedDirectory?.deleteRecursively()
    }

    @Test
    fun newImportsApplyOnceEvenAfterInitializationAndModesLeaveInputsAlone() {
        val directory = File(
            compose.activity.cacheDir,
            "imports_${UUID.randomUUID()}"
        ).also { isolatedDirectory = it }
        val context = object : ContextWrapper(compose.activity) {
            override fun getApplicationContext(): Context = this
            override fun getNoBackupFilesDir(): File = directory.also { it.mkdirs() }
        }
        val pending = mutableStateOf<ToolImport?>(null)
        var applied = 0
        compose.setContent {
            var input by remember { mutableStateOf("draft") }
            var mode by remember { mutableStateOf("original") }
            CompositionLocalProvider(
                LocalContext provides context, LocalToolImport provides pending.value,
                LocalConsumeToolImport provides { pending.value = null }) {
                rememberToolHistory(
                    "tool/text_tools", mapOf("text" to input), null,
                    onRestore = { input = it["text"].orEmpty(); applied++ },
                    onRestoreMode = { mode = it["mode"].orEmpty(); applied++ },
                    restoreLastResult = false
                )
                Text("$input|$mode")
            }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            applied = 0; pending.value = ToolImport("tool/text_tools", mapOf("text" to "imported"))
        }
        compose.onNodeWithText("imported|original").assertExists()
        compose.runOnIdle {
            assertEquals(1, applied); pending.value =
            ToolImport("tool/text_tools", mapOf("mode" to "new"), modeOnly = true)
        }
        compose.onNodeWithText("imported|new").assertExists()
        compose.runOnIdle {
            assertEquals(2, applied); pending.value =
            ToolImport("tool/text_tools", mapOf("text" to "imported"))
        }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(3, applied) }
    }

    @Test
    fun guardedRestoresLeaveTheDraftAloneUntilConfirmed() {
        val directory = File(
            compose.activity.cacheDir,
            "guarded_imports_${UUID.randomUUID()}"
        ).also { isolatedDirectory = it }
        val context = object : ContextWrapper(compose.activity) {
            override fun getApplicationContext(): Context = this
            override fun getNoBackupFilesDir(): File = directory.also { it.mkdirs() }
        }
        val pending = mutableStateOf<ToolImport?>(null)
        val route = "tool/text_tools"
        compose.setContent {
            var input by remember { mutableStateOf("draft") }
            var mode by remember { mutableStateOf("original") }
            MaterialTheme {
                CompositionLocalProvider(
                    LocalContext provides context, LocalToolImport provides pending.value,
                    LocalConsumeToolImport provides { pending.value = null }) {
                    rememberToolHistory(
                        route, mapOf("text" to input), null,
                        onRestore = { input = it["text"].orEmpty() },
                        onRestoreMode = { mode = it["mode"].orEmpty() },
                        restoreLastResult = false
                    )
                    Text("$input|$mode")
                }
            }
        }
        compose.waitForIdle()
        compose.runOnIdle {
            pending.value =
                ToolImport(route, mapOf("text" to "saved"), confirmDraftReplacement = true)
        }
        compose.onNodeWithText(context.getString(R.string.shared_replace_current_inputs))
            .assertExists()
        compose.onNodeWithText(context.getString(R.string.shared_cancel)).performClick()
        compose.onNodeWithText("draft|original").assertExists()
        compose.runOnIdle {
            assertEquals(null, pending.value)
            pending.value = ToolImport(
                route,
                mapOf("mode" to "chosen"),
                modeOnly = true,
                confirmDraftReplacement = true
            )
        }
        compose.onNodeWithText(context.getString(R.string.memory_replace_settings_title))
            .assertExists()
        compose.onNodeWithText(context.getString(R.string.memory_apply_preset)).performClick()
        compose.onNodeWithText("draft|chosen").assertExists()
        compose.runOnIdle {
            assertEquals(null, pending.value)
            pending.value =
                ToolImport(route, mapOf("text" to "saved"), confirmDraftReplacement = true)
        }
        compose.onNodeWithText(context.getString(R.string.shared_replace_inputs)).performClick()
        compose.onNodeWithText("saved|chosen").assertExists()
    }

    @Test
    fun cancelHistoryLoadReturnsToTheListWithoutRestoring() {
        val directory = File(
            compose.activity.cacheDir,
            "history_restore_${UUID.randomUUID()}"
        ).also { isolatedDirectory = it }
        val context = object : ContextWrapper(compose.activity) {
            override fun getApplicationContext(): Context = this
            override fun getNoBackupFilesDir(): File = directory.also { it.mkdirs() }
        }
        val route = com.jaguar.gearbox.data.Tools.ROUTE_COLOR_BLEND
        val store = com.jaguar.gearbox.data.ToolMemoryStore(context)
        org.junit.Assert.assertTrue(
            store.saveSettings(
                com.jaguar.gearbox.data.ToolMemorySettings(
                    historyEnabled = true
                )
            )
        )
        org.junit.Assert.assertTrue(
            store.record(
                route,
                mapOf("text" to "stored draft"),
                "stored result"
            )
        )
        var restored: Map<String, String>? = null
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            MaterialTheme {
                CompositionLocalProvider(LocalContext provides context) {
                    if (open) ToolHistoryDialog(
                        ToolHistoryBinding(
                            route,
                            restore = { restored = it })
                    ) { open = false }
                }
            }
        }
        val action = context.getString(R.string.memory_load_inputs)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(action).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(action).performClick()
        compose.onNodeWithText(context.getString(R.string.shared_cancel)).performClick()
        compose.onNodeWithText(action).assertExists().performClick()
        compose.runOnIdle { assertEquals(null, restored) }
        compose.onNodeWithText(context.getString(R.string.shared_replace_inputs)).performClick()
        compose.runOnIdle { assertEquals(mapOf("text" to "stored draft"), restored) }
    }
}
