package com.jaguar.gearbox.ui.tools

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.sensors.ProximityAccuracy
import com.jaguar.gearbox.sensors.ProximityClassification
import com.jaguar.gearbox.sensors.ProximityState
import com.jaguar.gearbox.sensors.ProximityStatus
import com.jaguar.gearbox.sensors.validProximityDistance
import com.jaguar.gearbox.ui.components.InstrumentReadout
import com.jaguar.gearbox.ui.components.ToolReferenceFooter
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberProximityState
import java.text.NumberFormat

@Composable
fun ProximityScreen(onNavigateBack: () -> Unit, state: ProximityState = rememberProximityState()) {
    val format = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 340 }
    val distance = state.distanceCm?.takeIf {
        state.status == ProximityStatus.READING && validProximityDistance(it)
    }
    val result = when (state.status) {
        ProximityStatus.STOPPED -> R.string.proximity_stopped
        ProximityStatus.UNAVAILABLE -> R.string.proximity_unavailable
        ProximityStatus.REGISTRATION_FAILED -> R.string.proximity_failed
        ProximityStatus.WAITING, ProximityStatus.READING ->
            if (distance == null) R.string.proximity_waiting else when (state.classification) {
                ProximityClassification.NEAR -> R.string.proximity_near
                ProximityClassification.FAR -> R.string.proximity_far
                ProximityClassification.UNKNOWN -> R.string.proximity_classification_unknown
            }
    }
    ToolScaffold(
        stringResource(R.string.proximity_title),
        Tools.byRoute(Tools.ROUTE_PROXIMITY)!!.icon,
        onNavigateBack
    ) {
        val isClassified = distance != null && state.classification != ProximityClassification.UNKNOWN
        InstrumentReadout(
            label = stringResource(R.string.proximity_live_label),
            value = if (isClassified) stringResource(result) else "—",
            status = stringResource(if (isClassified) R.string.proximity_binary_hint else result)
        ) {
            distance?.let {
                Text(stringResource(R.string.proximity_distance, format.format(it.toString().toBigDecimal())))
            }
        }
        if (distance != null) Text(stringResource(R.string.proximity_try_it))
        ToolReferenceFooter(R.string.proximity_warning, R.string.proximity_local) {
            state.maximumRange?.let {
                Text(stringResource(R.string.proximity_maximum, format.format(it.toString().toBigDecimal())))
            }
            state.resolution?.let {
                Text(stringResource(R.string.proximity_resolution, format.format(it.toString().toBigDecimal())))
            }
            if (distance != null) Text(stringResource(R.string.proximity_accuracy, stringResource(
                when (state.accuracy) {
                    ProximityAccuracy.UNKNOWN -> R.string.light_unknown
                    ProximityAccuracy.UNRELIABLE -> R.string.light_unreliable
                    ProximityAccuracy.LOW -> R.string.light_low
                    ProximityAccuracy.MEDIUM -> R.string.light_medium
                    ProximityAccuracy.HIGH -> R.string.light_high
                }
            )))
        }
    }
}
