package com.jaguar.gearbox.ui.tools

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.core.content.ContextCompat
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.SoundMeterStatus
import com.jaguar.gearbox.sensors.soundMeterBarFraction
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberSoundMeter
import java.text.NumberFormat

@Composable
fun SoundMeterScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val meter = rememberSoundMeter()
    var permissionGranted by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var settingsFailed by remember { mutableStateOf(false) }
    // A permission result never starts capture, including delayed/background grants.
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionGranted = granted
        }
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }
    }
    ToolScaffold(
        stringResource(R.string.sound_title),
        Tools.byRoute(Tools.ROUTE_SOUND_METER)!!.icon,
        onNavigateBack
    ) {
        AdaptiveToolLayout(input = {
            Text(
                stringResource(
                    when (meter.state.status) {
                        SoundMeterStatus.STOPPED -> R.string.sound_stopped
                        SoundMeterStatus.STARTING -> R.string.sound_starting
                        SoundMeterStatus.READING -> R.string.sound_reading
                        SoundMeterStatus.BUSY -> R.string.sound_busy
                        SoundMeterStatus.ERROR -> R.string.sound_error
                        SoundMeterStatus.PERMISSION_REQUIRED -> R.string.sound_permission
                    }
                )
            )
            val needsPermission =
                permissionGranted == false || meter.state.status == SoundMeterStatus.PERMISSION_REQUIRED
            if (needsPermission) Text(stringResource(R.string.sound_permission_denied))
            else if (permissionGranted == true) Text(stringResource(R.string.sound_permission_notice))
            val running =
                meter.state.status == SoundMeterStatus.STARTING || meter.state.status == SoundMeterStatus.READING
            Button(onClick = {
                permissionGranted = null
                settingsFailed = false
                if (ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                ) meter.start()
                else permission.launch(Manifest.permission.RECORD_AUDIO)
            }, enabled = !running) {
                Text(stringResource(if (needsPermission) R.string.sound_retry_permission else R.string.sound_start))
            }
            if (needsPermission && !running) {
                TextButton(onClick = {
                    settingsFailed = runCatching {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.isFailure
                }) { Text(stringResource(R.string.sound_open_settings)) }
                if (settingsFailed) Text(
                    stringResource(R.string.sound_settings_unavailable),
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (running) OutlinedButton(onClick = meter.stop) { Text(stringResource(R.string.sound_stop)) }
        }, result = {
            Text(
                stringResource(R.string.sound_relative_label),
                style = MaterialTheme.typography.titleLarge
            )
            val levels = meter.state.levels
            if (levels == null) Text(stringResource(R.string.sound_no_readings))
            levels?.let {
                fun value(v: Double) = if (v == Double.NEGATIVE_INFINITY) "−∞" else format.format(v)
                // The adjacent text provides the actual value for screen readers, without a duplicate percentage.
                LinearProgressIndicator(
                    progress = { soundMeterBarFraction(levels.rmsDbfs) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics { })
                Text(
                    stringResource(R.string.sound_rms, value(levels.rmsDbfs)),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(stringResource(R.string.sound_peak, value(levels.peakDbfs)))
                if (levels.rmsDbfs == Double.NEGATIVE_INFINITY) Text(stringResource(R.string.sound_silence))
            }
            Text(stringResource(R.string.sound_warning))
            Text(stringResource(R.string.sound_local))
        })
    }
}
