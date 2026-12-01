package com.jaguar.gearbox.ui.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.jaguar.gearbox.R
import com.jaguar.gearbox.camera.MagnifierExportSelection
import com.jaguar.gearbox.camera.MagnifierStatus
import com.jaguar.gearbox.camera.writeMagnifierPng
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.ui.components.CameraStage
import com.jaguar.gearbox.ui.components.CameraStagePlaceholder
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberMagnifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MagnifierScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current;
    val camera = rememberMagnifier();
    val latest by rememberUpdatedState(camera.state)
    val startCamera by rememberUpdatedState(camera.start)
    val scope = rememberCoroutineScope();
    var active by remember { mutableStateOf(true) }
    var denied by remember { mutableStateOf(false) };
    var settingsFailed by remember { mutableStateOf(false) };
    var failure by remember { mutableStateOf(false) };
    var saving by remember { mutableStateOf(false) }
    var review by remember { mutableStateOf<Bitmap?>(null) };
    val pending = remember { MagnifierExportSelection() }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (active) {
                denied = !granted
                if (granted) startCamera()
            }
        }
    val destination =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val frame = pending.take();
            val uri = result.data?.data
            if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) {
                if (!active || frame == null || uri.scheme != "content") failure = true
                else scope.launch {
                    saving = true
                    try {
                        val ok = withContext(Dispatchers.IO) {
                            ensureActive(); context.contentResolver.openOutputStream(
                            uri,
                            "w"
                        )?.use { writeMagnifierPng(frame, it) } == true
                        }; failure = !ok
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        failure = true
                    } finally {
                        saving = false
                    }
                }
            }
        }
    DisposableEffect(Unit) { onDispose { active = false; pending.clear(); review = null } }
    val icon = Tools.byRoute(Tools.ROUTE_MAGNIFIER)!!.icon
    ToolScaffold(
        stringResource(R.string.magnifier_title),
        icon,
        onNavigateBack
    ) {
        val state = camera.state
        val cameraSurface = state.status in setOf(
            MagnifierStatus.LIVE,
            MagnifierStatus.STARTING,
            MagnifierStatus.FROZEN
        )
        val maxFrame = minOf(480.dp, with(LocalDensity.current) { 1000.toDp() })
        val needsPermission = denied || state.status == MagnifierStatus.PERMISSION_REQUIRED
        val status = stringArrayResource(R.array.magnifier_statuses)[state.status.ordinal]
        CameraStage(if (cameraSurface) maxFrame else 480.dp) {
            when {
                state.status == MagnifierStatus.FROZEN -> state.frozen?.let {
                    Image(
                        it.asImageBitmap(), stringResource(R.string.magnifier_frozen),
                        modifier = Modifier.fillMaxWidth().heightIn(max = maxFrame)
                    )
                } ?: Unit
                cameraSurface -> AndroidView(
                    factory = { camera.previewView },
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)
                )
                else -> CameraStagePlaceholder(
                    icon,
                    if (state.status == MagnifierStatus.STOPPED && !needsPermission)
                        stringResource(R.string.magnifier_stage_heading) else status,
                    when {
                        needsPermission -> stringResource(R.string.magnifier_permission_denied)
                        state.status == MagnifierStatus.STOPPED -> stringResource(R.string.magnifier_stage_hint)
                        else -> null
                    }
                )
            }
        }
        if (cameraSurface) Text(status, style = MaterialTheme.typography.titleMedium)
        if (!cameraSurface && state.status != MagnifierStatus.UNAVAILABLE) {
            Button(enabled = !saving, onClick = {
                failure = false
                settingsFailed = false
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    denied = false
                    camera.start()
                } else permission.launch(Manifest.permission.CAMERA)
            }) { Text(stringResource(if (needsPermission) R.string.magnifier_retry_permission else R.string.magnifier_start)) }
            if (needsPermission) {
                TextButton(onClick = {
                    settingsFailed = runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.isFailure
                }) { Text(stringResource(R.string.magnifier_open_settings)) }
                if (settingsFailed) Text(
                    stringResource(R.string.magnifier_settings_unavailable),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        if (state.status == MagnifierStatus.LIVE) {
            Text(stringResource(R.string.magnifier_zoom, state.zoom), style = MaterialTheme.typography.labelLarge)
            if (state.maxZoom > state.minZoom) MagnifierZoomSlider(
                state.zoom, state.minZoom, state.maxZoom, camera.zoom
            )
        }
        if (cameraSurface) FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.status == MagnifierStatus.LIVE) {
                Button(onClick = camera.freeze) { Text(stringResource(R.string.magnifier_freeze)) }
                if (state.torchAvailable) OutlinedButton(onClick = camera.torch) {
                    Text(stringResource(if (state.torch) R.string.magnifier_torch_off else R.string.magnifier_torch_on))
                }
            }
            if (state.status == MagnifierStatus.FROZEN) {
                Button(onClick = { review = null; camera.resume() }, enabled = !saving) {
                    Text(stringResource(R.string.magnifier_resume))
                }
                OutlinedButton(onClick = {
                    if (active && latest.frozen === state.frozen) review = state.frozen
                }, enabled = !saving) {
                    Text(stringResource(R.string.magnifier_export))
                }
            }
            TextButton(onClick = { review = null; camera.stop() }, enabled = !saving) {
                Text(stringResource(R.string.magnifier_stop))
            }
        }
        if (failure) Text(
            stringResource(R.string.magnifier_export_failed),
            color = MaterialTheme.colorScheme.error
        )
        ToolReferenceFooter(R.string.magnifier_warning, R.string.magnifier_privacy)

    }
    review?.let { frame ->
        if (latest.status != MagnifierStatus.FROZEN || latest.frozen !== frame) LaunchedEffect(frame) {
            review = null
        }
        else AlertDialog(
            onDismissRequest = { review = null },
            title = { Text(stringResource(R.string.magnifier_export)) },
            text = {
                Column {
                    Image(
                        frame.asImageBitmap(),
                        stringResource(R.string.magnifier_frozen),
                        modifier = Modifier.heightIn(max = 200.dp)
                    ); Text(stringResource(R.string.magnifier_export_review))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val valid =
                        active && review === frame && latest.status == MagnifierStatus.FROZEN && latest.frozen === frame
                    review = null
                    if (valid && pending.select(frame)) try {
                        destination.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(
                                Intent.CATEGORY_OPENABLE
                            ); type = "image/png"; putExtra(Intent.EXTRA_TITLE, "magnifier.png")
                        })
                    } catch (_: Exception) {
                        pending.clear(); failure = true
                    }
                }) { Text(stringResource(R.string.magnifier_export)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    review = null
                }) { Text(stringResource(android.R.string.cancel)) }
            })
    }
}

/** Keeps the adjustable control named independently of its adjacent visual label. */
@Composable
internal fun MagnifierZoomSlider(
    zoom: Float,
    minimum: Float,
    maximum: Float,
    onZoom: (Float) -> Unit
) {
    val description = stringResource(R.string.magnifier_zoom, zoom)
    Slider(
        zoom, onValueChange = onZoom, valueRange = minimum..maximum,
        modifier = Modifier.semantics {
            contentDescription = description
            stateDescription = description
        })
}
