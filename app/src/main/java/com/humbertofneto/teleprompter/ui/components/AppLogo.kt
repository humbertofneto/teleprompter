package com.humbertofneto.teleprompter.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun MicrophoneLogo(
    size: Dp = 32.dp,
    color: Color = Color(0xFF43A047)
) {
    Canvas(modifier = Modifier.size(size)) {
        val canvasWidth = size.toPx()
        val canvasHeight = size.toPx()
        val centerX = canvasWidth / 2

        val strokeWidth = canvasWidth * 0.1f

        // Microphone head (rounded rectangle/capsule)
        val headWidth = canvasWidth * 0.4f
        val headHeight = canvasHeight * 0.45f
        val headTop = canvasHeight * 0.05f

        drawRoundRect(
            color = color,
            topLeft = Offset(centerX - headWidth / 2, headTop),
            size = Size(headWidth, headHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(headWidth / 2, headWidth / 2),
            style = Stroke(width = strokeWidth)
        )

        // Microphone handle (vertical line)
        val handleTop = headTop + headHeight
        val handleBottom = canvasHeight * 0.75f

        drawLine(
            color = color,
            start = Offset(centerX, handleTop),
            end = Offset(centerX, handleBottom),
            strokeWidth = strokeWidth
        )

        // Microphone base (horizontal line)
        val baseY = canvasHeight * 0.75f
        val baseWidth = canvasWidth * 0.5f

        drawLine(
            color = color,
            start = Offset(centerX - baseWidth / 2, baseY),
            end = Offset(centerX + baseWidth / 2, baseY),
            strokeWidth = strokeWidth
        )

        // Base stand (small vertical line)
        drawLine(
            color = color,
            start = Offset(centerX, baseY),
            end = Offset(centerX, canvasHeight * 0.9f),
            strokeWidth = strokeWidth
        )
    }
}
