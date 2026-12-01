package com.jaguar.gearbox.ui.tools
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.Alignment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.jaguar.gearbox.R
import com.jaguar.gearbox.camera.*
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.ui.components.*
import kotlinx.coroutines.*

@Composable fun MagnifierScreen(onNavigateBack:()->Unit){
    val context=LocalContext.current;val camera=rememberMagnifier();val latest by rememberUpdatedState(camera.state)
    val startCamera by rememberUpdatedState(camera.start)
    val scope=rememberCoroutineScope();var active by remember{mutableStateOf(true)}
    var denied by remember{mutableStateOf(false)};var settingsFailed by remember{mutableStateOf(false)};var failure by remember{mutableStateOf(false)};var saving by remember{mutableStateOf(false)}
    var review by remember{mutableStateOf<Bitmap?>(null)};val pending=remember{MagnifierExportSelection()}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted ->
        if (active) {
            denied = !granted
            if (granted) startCamera()
        }
    }
    val destination=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()){result->
        val frame=pending.take();val uri=result.data?.data
        if(result.resultCode==android.app.Activity.RESULT_OK && uri!=null){
            if(!active || frame==null || uri.scheme!="content")failure=true
            else scope.launch{
                saving=true
                try{val ok=withContext(Dispatchers.IO){ensureActive();context.contentResolver.openOutputStream(uri,"w")?.use{writeMagnifierPng(frame,it)}==true};failure=!ok}
                catch(cancel:CancellationException){throw cancel}catch(_:Exception){failure=true}finally{saving=false}
            }
        }
    }
    DisposableEffect(Unit){onDispose{active=false;pending.clear();review=null}}
    ToolScaffold(stringResource(R.string.magnifier_title),Tools.byRoute(Tools.ROUTE_MAGNIFIER)!!.icon,onNavigateBack){
        val state = camera.state
        val cameraSurface = state.status in setOf(MagnifierStatus.LIVE, MagnifierStatus.STARTING, MagnifierStatus.FROZEN)
        val maxFrame = with(LocalDensity.current) { 1000.toDp() }
        if (cameraSurface) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.widthIn(max = maxFrame).fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    if (state.status == MagnifierStatus.FROZEN) {
                        state.frozen?.let {
                            Image(it.asImageBitmap(), stringResource(R.string.magnifier_frozen),
                                modifier = Modifier.fillMaxWidth().heightIn(max = maxFrame))
                        }
                    } else {
                        AndroidView(factory = { camera.previewView },
                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f))
                    }
                }
            }
        }
        Text(stringArrayResource(R.array.magnifier_statuses)[state.status.ordinal],
            style = MaterialTheme.typography.titleMedium)
        if (!cameraSurface && state.status != MagnifierStatus.UNAVAILABLE) {
            val needsPermission = denied || state.status == MagnifierStatus.PERMISSION_REQUIRED
            Text(stringResource(if (needsPermission) R.string.magnifier_permission_denied else R.string.magnifier_ready),
                style = MaterialTheme.typography.bodyMedium)
            Button(enabled = !saving, onClick = {
                failure = false
                settingsFailed = false
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    denied = false
                    camera.start()
                } else permission.launch(Manifest.permission.CAMERA)
            }) { Text(stringResource(if (needsPermission) R.string.magnifier_retry_permission else R.string.magnifier_start)) }
            if (needsPermission) {
                TextButton(onClick = {
                    settingsFailed = runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.isFailure
                }) { Text(stringResource(R.string.magnifier_open_settings)) }
                if (settingsFailed) Text(stringResource(R.string.magnifier_settings_unavailable),
                    color = MaterialTheme.colorScheme.error)
            }
        }
        if (state.status == MagnifierStatus.LIVE) {
            if (state.maxZoom > state.minZoom) MagnifierZoomSlider(state.zoom, state.minZoom, state.maxZoom, camera.zoom)
            Text(stringResource(R.string.magnifier_zoom, state.zoom))
            if (state.torchAvailable) TextButton(onClick = camera.torch) {
                Text(stringResource(if (state.torch) R.string.magnifier_torch_off else R.string.magnifier_torch_on))
            }
            Button(onClick = camera.freeze) { Text(stringResource(R.string.magnifier_freeze)) }
        }
        if (state.status == MagnifierStatus.FROZEN) {
            Button(onClick = { review = null; camera.resume() }, enabled = !saving) {
                Text(stringResource(R.string.magnifier_resume))
            }
            OutlinedButton(onClick = { if (active && latest.frozen === state.frozen) review = state.frozen }, enabled = !saving) {
                Text(stringResource(R.string.magnifier_export))
            }
        }
        if (cameraSurface) OutlinedButton(onClick = { review = null; camera.stop() }, enabled = !saving) {
            Text(stringResource(R.string.magnifier_stop))
        }
        if (failure) Text(stringResource(R.string.magnifier_export_failed), color = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.magnifier_warning), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.magnifier_privacy), style = MaterialTheme.typography.bodySmall)
    }
    review?.let{frame->
        if(latest.status!=MagnifierStatus.FROZEN || latest.frozen!==frame)LaunchedEffect(frame){review=null}
        else AlertDialog(onDismissRequest={review=null},title={Text(stringResource(R.string.magnifier_export))},
            text={Column{Image(frame.asImageBitmap(),stringResource(R.string.magnifier_frozen),modifier=Modifier.heightIn(max=200.dp));Text(stringResource(R.string.magnifier_export_review))}},
            confirmButton={TextButton(onClick={
                val valid=active && review===frame && latest.status==MagnifierStatus.FROZEN && latest.frozen===frame
                review=null
                if(valid && pending.select(frame))try{destination.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="image/png";putExtra(Intent.EXTRA_TITLE,"magnifier.png")})}catch(_:Exception){pending.clear();failure=true}
            }){Text(stringResource(R.string.magnifier_export))}},dismissButton={TextButton(onClick={review=null}){Text(stringResource(android.R.string.cancel))}})
    }
}

/** Keeps the adjustable control named independently of its adjacent visual label. */
@Composable
internal fun MagnifierZoomSlider(zoom: Float, minimum: Float, maximum: Float, onZoom: (Float) -> Unit) {
    val description = stringResource(R.string.magnifier_zoom, zoom)
    Slider(zoom, onValueChange = onZoom, valueRange = minimum..maximum,
        modifier = Modifier.semantics {
            contentDescription = description
            stateDescription = description
        })
}
