package com.jaguar.gearbox.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.BarometerAccuracy
import com.jaguar.gearbox.sensors.BarometerState
import com.jaguar.gearbox.sensors.BarometerStatus
import com.jaguar.gearbox.sensors.approximatePressureAltitude
import com.jaguar.gearbox.sensors.parseSeaLevelReference
import com.jaguar.gearbox.sensors.validPressureHpa
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.InstrumentReadout
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberBarometerState
import java.text.NumberFormat

@Composable
fun BarometerScreen(onNavigateBack: () -> Unit, state: BarometerState = rememberBarometerState()) {
    // Reference is transient, not a remembered mode or a location/weather lookup.
    var reference by remember { mutableStateOf("1013.25") }
    val parsed = parseSeaLevelReference(reference)
    val format = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }
    val pressure = state.pressureHpa?.takeIf {
        state.status == BarometerStatus.READING && validPressureHpa(it)
    }
    val statusLabel = stringResource(
        when (state.status) {
            BarometerStatus.STOPPED -> R.string.barometer_stopped
            BarometerStatus.UNAVAILABLE -> R.string.barometer_unavailable
            BarometerStatus.REGISTRATION_FAILED -> R.string.barometer_failed
            BarometerStatus.WAITING, BarometerStatus.READING ->
                if (pressure == null) R.string.barometer_waiting else R.string.barometer_reading
        }
    )
    ToolScaffold(
        stringResource(R.string.barometer_title),
        Tools.byRoute(Tools.ROUTE_BAROMETER)!!.icon,
        onNavigateBack
    ) {
        AdaptiveToolLayout(input = {
            InstrumentReadout(
                label = stringResource(R.string.barometer_live_label),
                value = pressure?.let { stringResource(R.string.barometer_live_value, format.format(it)) } ?: "—",
                status = statusLabel
            )
        }, result = {
            if (state.status != BarometerStatus.UNAVAILABLE && state.status != BarometerStatus.REGISTRATION_FAILED) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.barometer_estimate_label), style = MaterialTheme.typography.titleMedium)
                        val altitude = if (pressure != null && parsed != null)
                            approximatePressureAltitude(pressure.toDouble(), parsed) else null
                        if (altitude != null) Text(
                            stringResource(R.string.barometer_estimate_value, format.format(altitude)),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(stringResource(R.string.barometer_estimate_note), style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = reference,
                            onValueChange = { if (it.length <= 7) reference = it },
                            label = { Text(stringResource(R.string.barometer_reference)) },
                            singleLine = true,
                            isError = parsed == null,
                            supportingText = {
                                Text(stringResource(if (parsed == null) R.string.barometer_reference_error else R.string.barometer_default_note))
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        })
        ToolReferenceFooter(R.string.barometer_reference_help, R.string.barometer_warning, R.string.barometer_local) {
            if (pressure != null) {
                Text(stringResource(R.string.barometer_accuracy, stringResource(
                    when (state.accuracy) {
                        BarometerAccuracy.UNKNOWN -> R.string.light_unknown
                        BarometerAccuracy.UNRELIABLE -> R.string.light_unreliable
                        BarometerAccuracy.LOW -> R.string.light_low
                        BarometerAccuracy.MEDIUM -> R.string.light_medium
                        BarometerAccuracy.HIGH -> R.string.light_high
                    }
                )))
            }
        }
    }
}
