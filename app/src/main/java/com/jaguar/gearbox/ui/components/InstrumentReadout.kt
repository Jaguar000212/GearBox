package com.jaguar.gearbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Values stay text-accessible. Gauges are supplementary and never signal a safety threshold. */
@Composable
fun InstrumentReadout(
    label: String,
    value: String,
    status: String,
    details: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = colors.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
            Text(
                value, style = MaterialTheme.typography.displayLarge,
                color = colors.primary, textAlign = TextAlign.Center,
            )
            Text(status, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            details()
        }
    }
}

@Composable
fun InstrumentArc(fraction: Float?, pointer: Boolean = false) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.widthIn(max = 272.dp).fillMaxWidth().height(96.dp).clearAndSetSemantics {}) {
        val strokeWidth = 5.dp.toPx()
        val radius = if (pointer) minOf(size.width * .40f, size.height * .76f)
            else minOf(size.width * .39f, size.height * .42f)
        val center = Offset(size.width / 2f, size.height * if (pointer) .88f else .51f)
        val bounds = center - Offset(radius, radius)
        val diameter = Size(radius * 2f, radius * 2f)
        val start = if (pointer) 200f else 135f
        val sweep = if (pointer) 140f else 270f
        fun location(angle: Float, distance: Float): Offset {
            val radians = Math.toRadians(angle.toDouble())
            return center + Offset(cos(radians).toFloat() * distance, sin(radians).toFloat() * distance)
        }
        val reading = fraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f)
        if (pointer) {
            for (tick in 0..10) {
                val angle = start + sweep * tick / 10f
                drawLine(
                    color = track, start = location(angle, radius), end = location(angle, radius * .84f),
                    strokeWidth = if (tick == 5) strokeWidth else strokeWidth * .55f,
                    cap = StrokeCap.Round,
                )
            }
            reading?.let {
                val angle = start + sweep * it
                drawLine(primary, location(angle, radius * .24f), location(angle, radius * .79f), strokeWidth, StrokeCap.Round)
            }
        } else {
            drawArc(track, start, sweep, useCenter = false, topLeft = bounds, size = diameter, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            if (reading != null && reading > 0f) {
                drawArc(primary, start, sweep * reading, useCenter = false, topLeft = bounds, size = diameter, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
fun InstrumentSegments(fraction: Float?) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(24.dp).clearAndSetSemantics {}) {
        val count = 24
        val active = ((fraction?.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f) * count).roundToInt()
        val step = size.width / count
        repeat(count) { index ->
            val x = index * step + step / 2
            drawLine(
                color = if (index < active) primary else track,
                start = Offset(x, size.height * .22f),
                end = Offset(x, size.height * .78f),
                strokeWidth = step * .58f,
                cap = StrokeCap.Round,
            )
        }
    }
}
