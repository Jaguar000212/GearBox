package com.jaguar.gearbox.ui.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jaguar.gearbox.R
import com.jaguar.gearbox.data.RandomResultSnapshots
import com.jaguar.gearbox.data.Tools
import com.jaguar.gearbox.data.UiPreferencesStore
import com.jaguar.gearbox.ui.components.ToolScaffold
import com.jaguar.gearbox.ui.components.rememberToolHistory
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun SpinBottleScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val uiPreferencesStore = remember(context) { UiPreferencesStore(context) }
    val uiPreferences by uiPreferencesStore.preferences.collectAsState()
    var runId by rememberSaveable { mutableStateOf("") }
    var finalAngle by rememberSaveable { mutableStateOf(-1) }
    val rotation = remember { Animatable(finalAngle.coerceAtLeast(0).toFloat()) }
    val scope = rememberCoroutineScope()
    var spinning by remember { mutableStateOf(false) }
    var spinStartAngle by remember { mutableStateOf(0f) }
    var animationAligned by remember { mutableStateOf(false) }
    val status = when {
        spinning -> context.getString(R.string.game_spinning)
        finalAngle < 0 -> context.getString(R.string.game_ready_to_spin)
        else -> context.getString(
            R.string.game_bottle_points_1_s_clockwise_from_the_top,
            finalAngle
        )
    }

    val history = rememberToolHistory(
        route = Tools.ROUTE_SPIN_BOTTLE,
        inputs = mapOf("spin" to "Full circle", "_run" to runId, "_angle" to finalAngle.toString()),
        output = status.takeIf { !spinning && finalAngle in 0..359 },
        recordingDelayMillis = 0L,
        onRestore = { saved ->
            if (!spinning) {
                finalAngle = RandomResultSnapshots.bottle(saved) ?: -1
                runId = saved["_run"].orEmpty()
            }
        },
    )

    ToolScaffold(
        title = context.getString(R.string.game_spin_the_bottle),
        icon = Tools.byRoute(Tools.ROUTE_SPIN_BOTTLE)!!.icon,
        onNavigateBack = onNavigateBack,
        history = history,
    ) {
        Text(
            context.getString(R.string.game_place_your_phone_flat_between_players_the_neck_of_the_bott),
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    status,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .widthIn(max = 320.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val ring = MaterialTheme.colorScheme.outlineVariant
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(
                            ring,
                            radius = size.minDimension / 2 - 4.dp.toPx(),
                            style = Stroke(1.dp.toPx())
                        )
                        drawLine(
                            ring,
                            Offset(center.x, 4.dp.toPx()),
                            Offset(center.x, 16.dp.toPx()),
                            3.dp.toPx()
                        )
                    }
                    BottleIllustration(Modifier
                        .fillMaxSize(0.72f)
                        .graphicsLayer {
                            rotationZ = when {
                                !spinning -> finalAngle.coerceAtLeast(0).toFloat()
                                !animationAligned -> spinStartAngle
                                else -> rotation.value
                            }
                        })
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    context.getString(R.string.game_the_narrow_capped_end_is_the_pointer),
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (!spinning) {
                    // A restored outcome can differ from the transient Animatable. Keep
                    // displaying that exact angle until the animation has been aligned.
                    val current = finalAngle.coerceAtLeast(0).toFloat()
                    spinStartAngle = current
                    animationAligned = false
                    // Lock synchronously so rapid taps cannot launch concurrent spins.
                    spinning = true
                    // An interrupted spin must not restore the previous round as its result.
                    finalAngle = -1
                    val nextAngle = Random.nextInt(360)
                    val delta = (nextAngle - current + 360f) % 360f
                    val target = current + 360f * (5 + Random.nextInt(3)) + delta
                    scope.launch {
                        try {
                            rotation.snapTo(current)
                            animationAligned = true
                            // Animatable honors the system animation-duration scale, including zero.
                            if (!uiPreferences.reduceMotion) rotation.animateTo(
                                target,
                                animationSpec = tween(durationMillis = 2500)
                            )
                            rotation.snapTo(nextAngle.toFloat())
                            runId = java.util.UUID.randomUUID().toString()
                            finalAngle = nextAngle
                        } finally {
                            spinning = false
                        }
                    }
                }
            },
            enabled = !spinning,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (spinning) context.getString(R.string.game_spinning) else if (finalAngle < 0) context.getString(
                    R.string.game_spin
                ) else context.getString(R.string.game_spin_again)
            )
        }
    }
}

/** Theme-aware vector artwork: no bitmap dependency and a clearly distinct pointer end. */
@Composable
private fun BottleIllustration(modifier: Modifier = Modifier) {
    val glass = MaterialTheme.colorScheme.primaryContainer
    val outline = MaterialTheme.colorScheme.primary
    val label = MaterialTheme.colorScheme.onPrimaryContainer
    Canvas(modifier.clearAndSetSemantics { }) {
        val w = size.width
        val h = size.height
        val bottle = Path().apply {
            moveTo(w * .43f, h * .08f)
            lineTo(w * .57f, h * .08f)
            lineTo(w * .57f, h * .32f)
            cubicTo(w * .57f, h * .38f, w * .72f, h * .39f, w * .72f, h * .48f)
            lineTo(w * .72f, h * .84f)
            quadraticBezierTo(w * .72f, h * .92f, w * .64f, h * .92f)
            lineTo(w * .36f, h * .92f)
            quadraticBezierTo(w * .28f, h * .92f, w * .28f, h * .84f)
            lineTo(w * .28f, h * .48f)
            cubicTo(w * .28f, h * .39f, w * .43f, h * .38f, w * .43f, h * .32f)
            close()
        }
        drawPath(bottle, glass)
        drawPath(bottle, outline, style = Stroke(3.dp.toPx()))
        drawRoundRect(outline, Offset(w * .41f, h * .07f), Size(w * .18f, h * .07f))
        drawRoundRect(label.copy(alpha = .14f), Offset(w * .31f, h * .54f), Size(w * .38f, h * .2f))
        val pointer = Path().apply {
            moveTo(w * .5f, h * .56f); lineTo(w * .42f, h * .65f)
            lineTo(w * .58f, h * .65f); close()
        }
        drawPath(pointer, label)
    }
}
