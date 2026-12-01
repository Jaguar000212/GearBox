package com.jaguar.gearbox.ui.tools

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.LightMeterAccuracy
import com.jaguar.gearbox.sensors.LightMeterState
import com.jaguar.gearbox.sensors.LightMeterStatus
import com.jaguar.gearbox.sensors.validLightLux
import com.jaguar.gearbox.ui.components.InstrumentArc
import com.jaguar.gearbox.ui.components.InstrumentReadout
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberLightMeterState
import java.text.NumberFormat

@Composable
fun LightMeterScreen(
    onNavigateBack: () -> Unit,
    sensorState: LightMeterState = rememberLightMeterState()
) {
    val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 340 }
    ToolScaffold(
        stringResource(R.string.light_title),
        Tools.byRoute(Tools.ROUTE_LIGHT_METER)!!.icon,
        onNavigateBack
    ) {
        val live = sensorState.lux?.takeIf {
            sensorState.status == LightMeterStatus.READING && validLightLux(it)
        }
        val range = sensorState.maximumRange?.takeIf { it.isFinite() && it > 0 }
        val resolution = sensorState.resolution?.takeIf { it.isFinite() && it > 0 }
        val stateLabel = stringResource(when (sensorState.status) {
            LightMeterStatus.STOPPED -> R.string.light_stopped
            LightMeterStatus.UNAVAILABLE -> R.string.light_unavailable
            LightMeterStatus.REGISTRATION_FAILED -> R.string.light_failed
            LightMeterStatus.WAITING -> R.string.light_waiting
            LightMeterStatus.READING -> R.string.light_reading
        })
        fun numeric(value: Float) = formatter.format(value.toString().toBigDecimal())
        InstrumentReadout(
            label = stringResource(R.string.instrument_ambient_light),
            value = if (live == null) stringResource(R.string.instrument_no_value)
                else stringResource(R.string.light_lux, numeric(live)),
            status = stateLabel,
        ) {
            if (live != null && range != null) {
                InstrumentArc(live / range)
                Text(stringResource(R.string.instrument_light_scale), style = MaterialTheme.typography.labelMedium)
            }
            Text(stringResource(R.string.light_accuracy, stringResource(when (sensorState.accuracy) {
                LightMeterAccuracy.UNKNOWN -> R.string.light_unknown
                LightMeterAccuracy.UNRELIABLE -> R.string.light_unreliable
                LightMeterAccuracy.LOW -> R.string.light_low
                LightMeterAccuracy.MEDIUM -> R.string.light_medium
                LightMeterAccuracy.HIGH -> R.string.light_high
            })))
        }
        Text(stringResource(R.string.instrument_light_caveat), style = MaterialTheme.typography.bodySmall)
        ToolReferenceFooter(R.string.light_warning, R.string.light_local) {
            range?.let { Text(stringResource(R.string.light_range, numeric(it))) }
            resolution?.let { Text(stringResource(R.string.light_resolution, numeric(it))) }
        }
    }
}
