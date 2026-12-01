package com.jaguar.gearbox.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Rounded, centered preview. The caller still owns permission, view binding and lifecycle. */
@Composable
internal fun CameraStage(maxWidth: Dp, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            content = content
        )
    }
}

@Composable
internal fun CameraStagePlaceholder(icon: ImageVector, title: String, hint: String? = null) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}

/** An aiming guide only. The scanner continues to decode the existing full frame. */
@Composable
internal fun ScannerAimGuide(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().aspectRatio(1f).clearAndSetSemantics {}) {
        val half = size.minDimension * .27f
        val arm = half * .35f
        val center = Offset(size.width / 2f, size.height / 2f)
        for (x in listOf(-1f, 1f)) for (y in listOf(-1f, 1f)) {
            val anchor = center + Offset(x * half, y * half)
            val endX = anchor - Offset(x * arm, 0f)
            val endY = anchor - Offset(0f, y * arm)
            drawLine(Color.Black.copy(alpha = .7f), anchor, endX, 6.dp.toPx(), StrokeCap.Round)
            drawLine(Color.Black.copy(alpha = .7f), anchor, endY, 6.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, anchor, endX, 3.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, anchor, endY, 3.dp.toPx(), StrokeCap.Round)
        }
    }
}
