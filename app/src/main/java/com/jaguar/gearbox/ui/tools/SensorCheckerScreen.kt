package com.jaguar.gearbox.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.CheckedSensor
import com.jaguar.gearbox.sensors.SensorCheckStatus
import com.jaguar.gearbox.sensors.checkedSensorValues
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.CompactChoiceSelector
import com.jaguar.gearbox.ui.components.SensorCheckerHandle
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberSensorChecker
import java.text.NumberFormat

@Composable
fun SensorCheckerScreen(
    onNavigateBack: () -> Unit,
    handle: SensorCheckerHandle = rememberSensorChecker()
) {
    var selected by remember {
        mutableStateOf(CheckedSensor.entries.firstOrNull { handle.inventory[it]?.available == true }
            ?: CheckedSensor.ACCELEROMETER)
    }
    val names = stringArrayResource(R.array.checker_names)
    val units = stringArrayResource(R.array.checker_units)
    val axes = stringArrayResource(R.array.checker_axes)
    val statuses = stringArrayResource(R.array.checker_statuses)
    val accuracies = stringArrayResource(R.array.checker_accuracies)
    val unknown = stringResource(R.string.checker_unknown)
    val format = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 4 }
    val meta = handle.inventory[selected]
    val unavailable = stringResource(R.string.checker_unavailable_option)
    val choices = CheckedSensor.entries.map { sensor ->
        val name = names[sensor.ordinal]
        if (handle.inventory[sensor]?.available == true) name
        else stringResource(R.string.checker_sensor_option_unavailable, name, unavailable)
    }
    val available = meta?.available == true
    val running = handle.state.status == SensorCheckStatus.WAITING ||
        handle.state.status == SensorCheckStatus.READING
    val values = if (handle.state.status == SensorCheckStatus.READING) {
        checkedSensorValues(selected, handle.state.values)
    } else null
    ToolScaffold(
        stringResource(R.string.checker_title),
        Tools.byRoute(Tools.ROUTE_SENSOR_CHECKER)!!.icon,
        onNavigateBack
    ) {
        AdaptiveToolLayout(input = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactChoiceSelector(
                    stringResource(R.string.checker_select),
                    selected,
                    CheckedSensor.entries,
                    { choices[it.ordinal] },
                    {
                        if (it != selected) {
                            handle.stop()
                            selected = it
                        }
                    }
                )
                if (running) {
                    OutlinedButton(onClick = handle.stop) { Text(stringResource(R.string.checker_stop)) }
                } else if (available) {
                    Button(onClick = { handle.start(selected) }) { Text(stringResource(R.string.checker_start)) }
                }
            }
        }, result = {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.checker_live_readings), style = MaterialTheme.typography.titleMedium)
                    val status = when {
                        !available -> stringResource(R.string.checker_unavailable)
                        handle.state.status == SensorCheckStatus.STOPPED -> stringResource(R.string.checker_ready_hint)
                        else -> statuses[handle.state.status.ordinal]
                    }
                    Text(status, style = MaterialTheme.typography.bodyMedium)
                    values?.forEachIndexed { index, value ->
                        val display = if (selected.components == 1) {
                            stringResource(R.string.checker_scalar_reading, format.format(value), units[selected.ordinal])
                        } else {
                            stringResource(R.string.checker_value, axes[index], format.format(value), units[selected.ordinal])
                        }
                        Text(display, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (values != null) {
                        Text(stringResource(R.string.checker_accuracy, accuracies[handle.state.accuracy.ordinal]))
                    }
                }
            }
        })
        ToolReferenceFooter(
            if (selected == CheckedSensor.ROTATION_VECTOR) R.string.checker_rotation else R.string.checker_axes_note,
            R.string.checker_warning,
            R.string.checker_privacy
        ) {
            if (available) {
                Text(stringResource(
                    R.string.checker_metadata,
                    meta?.maximumRange?.let(format::format) ?: unknown,
                    meta?.resolution?.let(format::format) ?: unknown,
                    units[selected.ordinal]
                ))
            }
        }
    }
}
