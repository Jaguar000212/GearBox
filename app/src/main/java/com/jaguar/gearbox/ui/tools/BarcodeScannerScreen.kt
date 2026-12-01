package com.jaguar.gearbox.ui.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.jaguar.gearbox.R
import com.jaguar.gearbox.camera.BarcodeScannerStatus
import com.jaguar.gearbox.camera.ScannedBarcode
import com.jaguar.gearbox.camera.safeScannerHttpUrl
import com.jaguar.gearbox.camera.scannerUrlHost
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.CameraStage
import com.jaguar.gearbox.ui.components.CameraStagePlaceholder
import com.jaguar.gearbox.ui.components.ScannerAimGuide
import com.jaguar.gearbox.ui.components.SensitiveTextShareDialog
import com.jaguar.gearbox.ui.components.ToolActions
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberBarcodeScanner

@Composable
fun BarcodeScannerScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current;
    val scanner = rememberBarcodeScanner();
    val latest by rememberUpdatedState(scanner.state)
    var active by remember { mutableStateOf(true) };
    var notice by remember { mutableStateOf(false) };
    var openFailed by remember { mutableStateOf(false) }
    var shareReview by remember { mutableStateOf<ScannedBarcode?>(null) };
    var openReview by remember { mutableStateOf<ScannedBarcode?>(null) }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (active) notice = true
        }
    DisposableEffect(Unit) { onDispose { active = false; shareReview = null; openReview = null } }
    val result = scanner.state.result
    val status = scanner.state.status
    val running = status == BarcodeScannerStatus.STARTING || status == BarcodeScannerStatus.SCANNING
    val icon = Tools.byRoute(Tools.ROUTE_BARCODE_SCANNER)!!.icon
    ToolScaffold(
        stringResource(R.string.scanner_title),
        icon,
        onNavigateBack
    ) {
        AdaptiveToolLayout(input = {
            val statusLabel = stringArrayResource(R.array.scanner_statuses)[status.ordinal]
            if (running) {
                CameraStage(360.dp) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        AndroidView(factory = { scanner.previewView }, modifier = Modifier.matchParentSize())
                        ScannerAimGuide()
                    }
                }
                Text(statusLabel, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.scanner_aim_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    shareReview = null; openReview = null; scanner.stop()
                }) { Text(stringResource(R.string.scanner_stop)) }
            } else {
                if (result == null) CameraStage(480.dp) {
                    CameraStagePlaceholder(
                        icon,
                        if (status == BarcodeScannerStatus.STOPPED) stringResource(R.string.scanner_stage_heading) else statusLabel,
                        if (status == BarcodeScannerStatus.STOPPED && !notice)
                            stringResource(R.string.scanner_stage_hint) else null
                    )
                } else Text(statusLabel, style = MaterialTheme.typography.titleMedium)
                if (notice) Text(stringResource(R.string.scanner_permission_notice))
                Button(onClick = {
                    notice = false; shareReview = null; openReview = null; openFailed = false
                    if (ContextCompat.checkSelfPermission(
                            context, Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                    ) scanner.start() else permission.launch(Manifest.permission.CAMERA)
                }) { Text(stringResource(if (result == null) R.string.scanner_start else R.string.scanner_scan_another)) }
            }
        }, result = {
            if (result != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.scanner_result_title), style = MaterialTheme.typography.titleMedium)
                        Text(result.text)
                        Text(stringResource(R.string.scanner_format, result.format), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.scanner_review_hint), style = MaterialTheme.typography.bodySmall)
                    }
                }
                ToolActions(
                    onCopy = {
                    if (active && latest.result === result) context.copyToClipboard(
                        context.getString(R.string.scanner_title),
                        result.text,
                        sensitive = true
                    )
                },
                    onShare = { if (active && latest.result === result) shareReview = result },
                    onClear = { shareReview = null; openReview = null; scanner.clear() },
                    resultEnabled = true,
                    clearEnabled = true
                )
                if (safeScannerHttpUrl(result.text) != null) TextButton(onClick = {
                    if (active && latest.result === result) openReview = result
                }) { Text(stringResource(R.string.scanner_open)) }
            }
            if (openFailed) Text(stringResource(R.string.scanner_open_failed))
        })
        ToolReferenceFooter(R.string.scanner_warning, R.string.scanner_privacy)
    }
    shareReview?.let { reviewed ->
        if (latest.result !== reviewed) LaunchedEffect(reviewed) { shareReview = null }
        else SensitiveTextShareDialog(reviewed.text, onConfirm = {
            val valid =
                active && shareReview === reviewed && latest.result === reviewed; shareReview = null
            if (valid) context.shareText(reviewed.text)
        }, onDismiss = { shareReview = null })
    }
    openReview?.let { reviewed ->
        val url = safeScannerHttpUrl(reviewed.text);
        val host = scannerUrlHost(reviewed.text)
        if (latest.result !== reviewed || url == null || host == null) LaunchedEffect(reviewed) {
            openReview = null
        }
        else AlertDialog(
            onDismissRequest = { openReview = null },
            title = { Text(stringResource(R.string.scanner_open)) },
            text = { Text(stringResource(R.string.scanner_open_review, host, url)) },
            confirmButton = {
                TextButton(onClick = {
                    val valid =
                        active && openReview === reviewed && latest.result === reviewed && safeScannerHttpUrl(
                            reviewed.text
                        ) == url; openReview = null
                    if (valid) try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (_: Exception) {
                        openFailed = true
                    }
                }) { Text(stringResource(R.string.scanner_open)) }
            },
            dismissButton = {
                TextButton(onClick = { openReview = null }) {
                    Text(
                        stringResource(android.R.string.cancel)
                    )
                }
            })
    }
}
