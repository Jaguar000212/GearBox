package com.jaguar.gearbox.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.ToolMemoryPolicy
import com.jaguar.gearbox.data.ToolMemoryStore
import com.jaguar.gearbox.data.localizedInputLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class ToolSaveRequest(
    val route: String,
    val preset: Boolean,
    val inputs: Map<String, String>,
    val output: String? = null,
)

internal val LocalSaveToolResult = staticCompositionLocalOf<(() -> Unit)?> { null }

internal fun ToolHistoryBinding.canSavePreset(): Boolean =
    ToolMemoryPolicy.permitsRoute(route) && configuration.isNotEmpty() && ToolMemoryPolicy.validMode(
        route,
        configuration
    )

internal fun ToolHistoryBinding.canSaveResult(): Boolean =
    ToolMemoryPolicy.permitsRoute(route) && output?.isNotBlank() == true && ToolMemoryPolicy.validRecord(
        inputs,
        output
    )

internal fun ToolHistoryBinding.snapshotForSave(preset: Boolean): ToolSaveRequest? = when {
    preset && canSavePreset() -> ToolSaveRequest(route, true, configuration.toMap())
    !preset && canSaveResult() -> ToolSaveRequest(route, false, inputs.toMap(), output)
    else -> null
}

/** The reviewed snapshot is fixed at the tap, even if the tool updates while the dialog is open. */
@Composable
internal fun SaveToolItemDialog(
    request: ToolSaveRequest,
    onDismiss: () -> Unit,
    onSaved: () -> Unit = {}
) {
    val context = LocalContext.current
    val store = remember(context) { ToolMemoryStore(context) }
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(if (request.preset) R.string.memory_save_preset else R.string.memory_save_result)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(if (request.preset) R.string.memory_preset_review else R.string.memory_result_review))
                OutlinedTextField(
                    name,
                    { name = it.take(80); failed = false },
                    label = { Text(stringResource(R.string.shared_name)) },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                )
                if (ToolMemoryPolicy.isSensitiveTextRoute(request.route)) {
                    Text(stringResource(R.string.shared_text_qr_and_hash_may_contain_passwords_tokens_or_private_information_t))
                }
                Text(
                    stringResource(R.string.shared_save_preview),
                    style = MaterialTheme.typography.titleSmall
                )
                request.inputs.filterKeys { !it.startsWith("_") }.forEach { (key, value) ->
                    Text(
                        stringResource(
                            R.string.shared_label_value,
                            localizedInputLabel(context, key),
                            value
                        )
                    )
                }
                request.output?.let { Text(it) }
                if (failed) Text(
                    stringResource(R.string.shared_could_not_save_check_the_100_item_limit_and_input_size),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && name.isNotBlank(), onClick = {
                if (!busy) {
                    busy = true
                    val label = name.trim()
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            if (request.preset) store.savePreset(
                                label,
                                request.route,
                                request.inputs
                            )
                            else store.saveToWorkbench(
                                label,
                                request.route,
                                request.inputs,
                                request.output.orEmpty()
                            )
                        }
                        busy = false
                        if (saved) {
                            Toast.makeText(
                                context,
                                if (request.preset) R.string.memory_preset_saved else R.string.memory_result_saved,
                                Toast.LENGTH_SHORT
                            ).show()
                            onSaved()
                            onDismiss()
                        } else failed = true
                    }
                }
            }) { Text(stringResource(R.string.shared_save)) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !busy
            ) { Text(stringResource(R.string.shared_cancel)) }
        },
    )
}
