package com.jaguar.gearbox.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.ToolMemoryStore
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.logic.azimuthDegrees
import com.jaguar.gearbox.logic.compassPoint
import com.jaguar.gearbox.ui.components.OrientationState
import com.jaguar.gearbox.ui.components.OrientationStatus
import com.jaguar.gearbox.ui.components.OrientationStatusMessage
import com.jaguar.gearbox.ui.components.ToolFocusView
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberOrientationState
import com.jaguar.gearbox.ui.components.rememberToolHistory
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassScreen(
    onNavigateBack: () -> Unit,
    sensorState: OrientationState = rememberOrientationState(),
) {
    val snapshot = sensorState.snapshot
    val context = LocalContext.current
    fun pointLabel(point: String): String = context.getString(
        when (point) {
            "N" -> R.string.special_n
            "NE" -> R.string.special_ne
            "E" -> R.string.special_e
            "SE" -> R.string.special_se
            "S" -> R.string.special_s
            "SW" -> R.string.special_sw
            "W" -> R.string.special_w
            "NW" -> R.string.special_nw
            "NNE" -> R.string.special_nne
            "ENE" -> R.string.special_ene
            "ESE" -> R.string.special_ese
            "SSE" -> R.string.special_sse
            "SSW" -> R.string.special_ssw
            "WSW" -> R.string.special_wsw
            "WNW" -> R.string.special_wnw
            else -> R.string.special_nnw
        }
    )

    val historyStore = remember(context) { ToolMemoryStore(context) }
    var captureGeneration by remember { mutableStateOf<Long?>(null) }
    var capturedOutput by remember { mutableStateOf("") }
    var captureId by remember { mutableStateOf("") }
    val history = rememberToolHistory(
        route = Tools.ROUTE_COMPASS,
        inputs = mapOf(
            "source" to context.getString(R.string.special_device_orientation_sensor),
            "_capture" to captureId
        ),
        output = capturedOutput.takeIf { it.isNotEmpty() },
        expectedHistoryGeneration = captureGeneration,
        onRestore = {}, allowRestore = false, restoreLastResult = false, recordingDelayMillis = 0L,
    )

    val heading = snapshot?.takeIf { sensorState.status == OrientationStatus.READY }?.let { azimuthDegrees(it.azimuthRad) }
    val point = heading?.let { pointLabel(compassPoint(it)) }
    var focusView by rememberSaveable { mutableStateOf(false) }
    var showData by rememberSaveable { mutableStateOf(false) }

    ToolScaffold(
        title = stringResource(R.string.compass_title),
        icon = Tools.byRoute(Tools.ROUTE_COMPASS)!!.icon,
        onNavigateBack = onNavigateBack,
        history = history,
        options = { TextButton(onClick = { showData = true }) { Text(stringResource(R.string.compass_data)) } },
    ) {
        if (heading != null && point != null) {
            CompassFace(heading, point)
        } else {
            OrientationStatusMessage(sensorState.status)
            Text(stringResource(R.string.sensor_live_hidden), style = MaterialTheme.typography.bodyMedium)
            if (capturedOutput.isNotEmpty()) Text(stringResource(R.string.sensor_previous_capture), style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        DeviceSnapshotActions(
            captureLabel = stringResource(R.string.special_capture_reading),
            enabled = heading != null && point != null,
            capturedOutput = capturedOutput,
            onCapture = {
                if (heading != null && point != null) {
                    captureGeneration = historyStore.historyGeneration(Tools.ROUTE_COMPASS)
                    capturedOutput = context.getString(R.string.special_compass_capture, point, "%.1f".format(heading))
                    captureId = UUID.randomUUID().toString()
                }
            },
            onClear = { captureGeneration = null; capturedOutput = ""; captureId = "" },
        )
    }

    if (showData) AlertDialog(
        onDismissRequest = { showData = false },
        title = { Text(stringResource(R.string.compass_data_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OrientationStatusMessage(sensorState.status)
                if (heading != null && point != null) {
                    Text(stringResource(R.string.special_compass_capture, point, "%.1f".format(heading)))
                } else Text(stringResource(R.string.sensor_live_hidden))
                Text(stringResource(R.string.compass_note))
                Text(stringResource(R.string.compass_usage_help))
            }
        },
        confirmButton = { TextButton(onClick = { showData = false }) { Text(stringResource(R.string.shared_close)) } },
        dismissButton = { TextButton(onClick = { showData = false; focusView = true }) {
            Text(stringResource(R.string.special_focus_view))
        } },
    )
    if (focusView) ToolFocusView(stringResource(R.string.compass_title), onExit = { focusView = false }) {
        if (heading != null && point != null) {
            CompassFace(heading, point)
        } else {
            OrientationStatusMessage(sensorState.status)
            Text(stringResource(R.string.special_a_reliable_reading_is_not_available_no_measurement_is_shown))
        }
    }
}

@Composable
private fun CompassFace(heading: Double, point: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.compass_readout, heading.roundToInt() % 360, point),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.compass_magnetic_label), style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(24.dp))
        CompassDial(heading)
    }
}

@Composable
private fun CompassDial(heading: Double) {
    val colors = MaterialTheme.colorScheme
    val cardinals = listOf(
        stringResource(R.string.special_n), stringResource(R.string.special_e),
        stringResource(R.string.special_s), stringResource(R.string.special_w),
    )
    val measurer = rememberTextMeasurer(cacheSize = 12)
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(
        Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f).clearAndSetSemantics {},
    ) {
        val relativeSize = maxWidth.value
        val labels = (0 until 360 step 30).map { degrees ->
            val cardinal = degrees % 90 == 0
            val value = if (cardinal) cardinals[degrees / 90] else stringResource(R.string.compass_dial_degrees, degrees)
            val targetSize = if (cardinal) (relativeSize * .061f).coerceIn(11f, 21f) else (relativeSize * .039f).coerceIn(9f, 13f)
            measurer.measure(value, style = TextStyle(
                color = if (degrees == 0) colors.error else if (cardinal) colors.primary else colors.onSurfaceVariant,
                fontWeight = if (cardinal) FontWeight.Bold else FontWeight.Normal,
                fontSize = (targetSize / fontScale).sp,
            ))
        }
        Canvas(Modifier.fillMaxSize()) {
            val origin = center
            val radius = size.minDimension * .46f
            fun at(degrees: Double, distance: Float): Offset {
                val angle = Math.toRadians(degrees - 90)
                return Offset(origin.x + cos(angle).toFloat() * distance, origin.y + sin(angle).toFloat() * distance)
            }
            drawCircle(colors.surfaceContainerLow, radius * .75f, origin)
            drawCircle(colors.outlineVariant, radius * .75f, origin, style = Stroke(1.dp.toPx()))
            drawCircle(colors.outlineVariant, radius, origin, style = Stroke(1.dp.toPx()))
            for (degrees in 0 until 360 step 2) {
                val angle = degrees - heading
                val major = degrees % 30 == 0
                val middle = degrees % 10 == 0
                val length = when { major -> .124f; middle -> .077f; else -> .038f }
                drawLine(
                    color = if (major) colors.primary else colors.outline,
                    start = at(angle, radius * (1 - length)),
                    end = at(angle, radius),
                    strokeWidth = (if (major) 2.dp else if (middle) 1.5.dp else .8.dp).toPx(),
                    cap = StrokeCap.Round,
                )
            }
            labels.forEachIndexed { index, label ->
                val position = at(index * 30 - heading, radius * .65f)
                drawText(label, topLeft = Offset(position.x - label.size.width / 2f, position.y - label.size.height / 2f))
            }
            val arm = radius * .105f
            drawLine(colors.outlineVariant, origin - Offset(arm, 0f), origin + Offset(arm, 0f), 1.dp.toPx())
            drawLine(colors.outlineVariant, origin - Offset(0f, arm), origin + Offset(0f, arm), 1.dp.toPx())
            // The bezel rotates opposite the heading; the red device-facing index stays at 12 o'clock.
            val tip = at(0.0, radius * .94f)
            val base = at(0.0, radius * .82f)
            drawPath(Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(base.x - radius * .045f, base.y)
                lineTo(base.x + radius * .045f, base.y)
                close()
            }, colors.error)
        }
    }
}
