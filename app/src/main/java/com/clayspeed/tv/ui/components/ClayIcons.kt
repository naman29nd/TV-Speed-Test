package com.clayspeed.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClayWifiIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.105f, cap = StrokeCap.Round)
        val cx = w * 0.5f
        val cy = h * 0.78f

        // Outer wave
        drawArc(
            color = tint,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.44f, cy - w * 0.44f),
            size = Size(w * 0.88f, w * 0.88f),
            style = stroke
        )
        // Middle wave
        drawArc(
            color = tint,
            startAngle = 225f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.28f, cy - w * 0.28f),
            size = Size(w * 0.56f, w * 0.56f),
            style = stroke
        )
        // Center dot
        drawCircle(
            color = tint,
            radius = w * 0.085f,
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun ClayHomeIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.46f)
            lineTo(w * 0.80f, h * 0.46f)
            lineTo(w * 0.80f, h * 0.84f)
            lineTo(w * 0.60f, h * 0.84f)
            lineTo(w * 0.60f, h * 0.61f)
            lineTo(w * 0.40f, h * 0.61f)
            lineTo(w * 0.40f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.84f)
            lineTo(w * 0.20f, h * 0.46f)
            lineTo(w * 0.12f, h * 0.46f)
            close()
        }
        drawPath(path = path, color = tint)
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.06f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ClayAnalyticsIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.17f
        val radius = CornerRadius(barW * 0.45f, barW * 0.45f)
        val bottom = h * 0.82f

        // Left short bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.17f, h * 0.52f),
            size = Size(barW, bottom - h * 0.52f),
            cornerRadius = radius
        )
        // Middle medium bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.415f, h * 0.35f),
            size = Size(barW, bottom - h * 0.35f),
            cornerRadius = radius
        )
        // Right tall bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.66f, h * 0.18f),
            size = Size(barW, bottom - h * 0.18f),
            cornerRadius = radius
        )
    }
}

@Composable
fun ClayHistoryIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.095f
        val r = w * 0.36f
        val center = Offset(w * 0.5f, h * 0.5f)
        drawCircle(
            color = tint,
            radius = r,
            center = center,
            style = Stroke(width = strokeW)
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(w * 0.5f, h * 0.31f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(w * 0.64f, h * 0.60f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ClayInfoIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.09f
        drawCircle(
            color = tint,
            radius = w * 0.36f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = tint,
            radius = w * 0.055f,
            center = Offset(w * 0.5f, h * 0.34f)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.46f),
            end = Offset(w * 0.5f, h * 0.67f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ClaySettingsIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(26.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val outerR = w * 0.39f
        val innerR = w * 0.25f

        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val start = Offset(
                cx + (innerR * 0.85f * cos(angle)).toFloat(),
                cy + (innerR * 0.85f * sin(angle)).toFloat()
            )
            val end = Offset(
                cx + (outerR * cos(angle)).toFloat(),
                cy + (outerR * sin(angle)).toFloat()
            )
            drawLine(
                color = tint,
                start = start,
                end = end,
                strokeWidth = w * 0.14f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = tint,
            radius = w * 0.26f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.13f)
        )
    }
}

@Composable
fun ClayPingIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)

        drawCircle(color = tint, radius = w * 0.09f, center = Offset(cx, cy))

        // Inner left & right arcs
        drawArc(
            color = tint,
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.24f, cy - w * 0.24f),
            size = Size(w * 0.48f, w * 0.48f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.24f, cy - w * 0.24f),
            size = Size(w * 0.48f, w * 0.48f),
            style = stroke
        )

        // Outer left & right arcs
        drawArc(
            color = tint,
            startAngle = 135f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.39f, cy - w * 0.39f),
            size = Size(w * 0.78f, w * 0.78f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = -45f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.39f, cy - w * 0.39f),
            size = Size(w * 0.78f, w * 0.78f),
            style = stroke
        )
    }
}

@Composable
fun ClayJitterIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.52f)
            lineTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.40f, h * 0.22f)
            lineTo(w * 0.54f, h * 0.78f)
            lineTo(w * 0.68f, h * 0.38f)
            lineTo(w * 0.76f, h * 0.52f)
            lineTo(w * 0.92f, h * 0.52f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.095f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ClayDownloadIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.105f
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.18f),
            end = Offset(w * 0.5f, h * 0.78f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val chevron = Path().apply {
            moveTo(w * 0.26f, h * 0.55f)
            lineTo(w * 0.50f, h * 0.80f)
            lineTo(w * 0.74f, h * 0.55f)
        }
        drawPath(
            path = chevron,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ClayUploadIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.105f
        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.82f),
            end = Offset(w * 0.5f, h * 0.22f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        val chevron = Path().apply {
            moveTo(w * 0.26f, h * 0.45f)
            lineTo(w * 0.50f, h * 0.20f)
            lineTo(w * 0.74f, h * 0.45f)
        }
        drawPath(
            path = chevron,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun ClayPlayIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.84f)
            close()
        }
        drawPath(path = path, color = tint)
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = w * 0.08f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ClayStopIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val pad = size.width * 0.18f
        val r = size.width * 0.16f
        drawRoundRect(
            color = tint,
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2, size.height - pad * 2),
            cornerRadius = CornerRadius(r, r)
        )
    }
}

@Composable
fun ClayCloseIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = w * 0.14f
        val pad = w * 0.24f
        drawLine(
            color = tint,
            start = Offset(pad, pad),
            end = Offset(w - pad, h - pad),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w - pad, pad),
            end = Offset(pad, h - pad),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
