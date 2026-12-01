package com.jaguar.gearbox.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.BatteryInfoState
import com.jaguar.gearbox.sensors.BatteryInfoStatus
import com.jaguar.gearbox.sensors.sanitizeBatteryPresence
import com.jaguar.gearbox.ui.components.AdaptiveToolLayout
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberBatteryInfoState
import java.text.NumberFormat

@Composable
fun BatteryInfoScreen(
    onNavigateBack: () -> Unit,
    state: BatteryInfoState = rememberBatteryInfoState()
) {
    val format = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 3 }
    val battery = state.snapshot?.let(::sanitizeBatteryPresence)
        ?.takeIf { state.status == BatteryInfoStatus.AVAILABLE }
    val charge = battery?.percent?.takeIf { it in 0..100 }
    val statuses = stringArrayResource(R.array.battery_statuses)
    val powers = stringArrayResource(R.array.battery_powers)
    val health = stringArrayResource(R.array.battery_healths)
    val unknown = stringResource(R.string.battery_unknown)
    val status = when {
        battery?.present == false -> stringResource(R.string.battery_absent)
        battery != null -> statuses[battery.status.ordinal]
        else -> stringResource(
            when (state.status) {
                BatteryInfoStatus.STOPPED -> R.string.battery_stopped
                BatteryInfoStatus.WAITING -> R.string.battery_waiting
                BatteryInfoStatus.UNAVAILABLE, BatteryInfoStatus.AVAILABLE -> R.string.battery_unavailable
            }
        )
    }
    ToolScaffold(
        stringResource(R.string.battery_title),
        Tools.byRoute(Tools.ROUTE_BATTERY_INFO)!!.icon,
        onNavigateBack
    ) {
        AdaptiveToolLayout(input = {
            Card(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(stringResource(R.string.battery_level_label), style = MaterialTheme.typography.titleMedium)
                    if (charge != null) {
                        val percent = NumberFormat.getPercentInstance().format(charge / 100.0)
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { charge / 100f },
                                modifier = Modifier.size(144.dp).clearAndSetSemantics {},
                                strokeWidth = 8.dp,
                                trackColor = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Text(
                                percent, modifier = Modifier.padding(horizontal = 26.dp),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.headlineLarge,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else if (battery != null && battery.present != false) {
                        Text(unknown, textAlign = TextAlign.Center)
                    }
                    Text(status, textAlign = TextAlign.Center)
                    if (battery != null && battery.present != false) {
                        Text(stringResource(R.string.battery_power, powers[battery.power.ordinal]))
                    }
                }
            }
        }, result = {
            if (battery != null && battery.present != false) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BatteryDetail(
                        stringResource(R.string.battery_temperature_label),
                        battery.temperatureCelsius?.let { stringResource(R.string.battery_celsius_value, format.format(it)) } ?: unknown
                    )
                    BatteryDetail(
                        stringResource(R.string.battery_voltage_label),
                        battery.voltageVolts?.let { stringResource(R.string.battery_volts_value, format.format(it)) } ?: unknown
                    )
                    BatteryDetail(stringResource(R.string.battery_health_label), health[battery.health.ordinal])
                }
            }
        })
        ToolReferenceFooter(R.string.battery_warning, R.string.battery_local) {
            if (battery != null && battery.present != false) {
                if (battery.present == null) Text(stringResource(R.string.battery_presence_unknown))
                val current = battery.currentMilliamps?.let { stringResource(R.string.battery_milliamps_value, format.format(it)) } ?: unknown
                val chargeCounter = battery.chargeMilliampHours?.let { stringResource(R.string.battery_milliamp_hours_value, format.format(it)) } ?: unknown
                Text(stringResource(R.string.battery_current_detail, current))
                Text(stringResource(R.string.battery_charge_detail, chargeCounter))
            }
        }
    }
}

@Composable
private fun BatteryDetail(label: String, value: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}
