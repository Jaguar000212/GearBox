package com.jaguar.gearbox.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.SoundMeterStatus
import com.jaguar.gearbox.ui.components.InstrumentArc
import com.jaguar.gearbox.ui.components.InstrumentReadout
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberPitchTuner
import java.text.NumberFormat

@Composable
fun PitchTunerScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val meter = rememberPitchTuner()
    var permissionGranted by remember { mutableStateOf<Boolean?>(null) }
    // A permission result never starts capture, including delayed/background grants.
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionGranted = granted
        }
    val format = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
    ToolScaffold(
        stringResource(R.string.pitch_title),
        Tools.byRoute(Tools.ROUTE_PITCH_TUNER)!!.icon,
        onNavigateBack
    ) {
        val state = meter.state
        val running = state.status == SoundMeterStatus.STARTING || state.status == SoundMeterStatus.READING
        val estimate = state.estimate?.takeIf { state.status == SoundMeterStatus.READING }
        val names = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
        val note = estimate?.let { names[it.noteNumber % 12] + (it.noteNumber / 12 - 1) }
        val headline = if (note == null) stringResource(R.string.instrument_no_value) else note
        val guidance = if (estimate == null) stringResource(
            when (state.status) {
                SoundMeterStatus.STOPPED -> R.string.pitch_play_one_note
                SoundMeterStatus.STARTING -> R.string.sound_starting
                SoundMeterStatus.READING -> R.string.pitch_unstable
                SoundMeterStatus.BUSY -> R.string.sound_busy
                SoundMeterStatus.ERROR -> R.string.sound_error
                SoundMeterStatus.PERMISSION_REQUIRED -> R.string.sound_permission
            },
        ) else stringResource(
            when {
                estimate.cents < -5 -> R.string.instrument_pitch_flat
                estimate.cents > 5 -> R.string.instrument_pitch_sharp
                else -> R.string.instrument_pitch_aligned
            },
        )
        InstrumentReadout(label = stringResource(R.string.instrument_nearest_note), value = headline, status = guidance) {
            InstrumentArc((estimate?.cents?.toFloat()?.plus(50f))?.div(100f), pointer = true)
            if (estimate != null) {
                Text(stringResource(R.string.pitch_frequency, format.format(estimate.frequencyHz)))
                Text(stringResource(R.string.instrument_pitch_offset, format.format(estimate.cents)))
            }
        }
        if (permissionGranted == true) Text(stringResource(R.string.sound_permission_notice))
        if (permissionGranted == false) Text(stringResource(R.string.instrument_pitch_permission_denied))
        if (running) {
            OutlinedButton(onClick = meter.stop, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.sound_stop))
            }
        } else {
            Button(onClick = {
                permissionGranted = null
                if (ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                ) meter.start()
                else permission.launch(Manifest.permission.RECORD_AUDIO)
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.sound_start)) }
        }
        ToolReferenceFooter(R.string.pitch_warning, R.string.sound_local)
    }
}
