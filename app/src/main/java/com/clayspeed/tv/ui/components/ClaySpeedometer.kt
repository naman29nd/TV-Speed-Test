package com.clayspeed.tv.ui.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.Shader
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.ui.theme.ClayPalette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

private val SmoothGaugeEasing = CubicBezierEasing(0.22f, 0.72f, 0.30f, 1.0f)

/**
 * Tactile Claymorphic circular speedometer:
 * - Pre-baked ImageBitmap dial with sculpted recessed clay channel and pillowy raised center disc
 * - Thick cylindrical sage-green clay tube arc with rounded endpoints and upper ridge sheen
 * - Plump domed cream clay marble knob riding smoothly at the active tip
 * - Calm, damped needle & number interpolation for low-jitter visual readability
 */
@Composable
fun ClaySpeedometer(
    displaySpeedMbps: Double?,
    targetFraction: Float,
    phaseLabel: String,
    speedUnit: SpeedUnit,
    isActive: Boolean,
    isError: Boolean,
    reduceMotion: Boolean,
    gaugeSize: Dp,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction.coerceIn(0f, 1f),
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 80)
        } else {
            tween(durationMillis = 480, easing = SmoothGaugeEasing)
        },
        label = "gaugeFraction"
    )

    val animatedSpeed by animateFloatAsState(
        targetValue = (displaySpeedMbps ?: 0.0).toFloat(),
        animationSpec = if (reduceMotion || displaySpeedMbps == null) {
            tween(durationMillis = 60)
        } else {
            tween(durationMillis = 420, easing = SmoothGaugeEasing)
        },
        label = "gaugeNumber"
    )

    val sizeScale = (gaugeSize.value / 340f).coerceIn(0.65f, 1.5f)
    val speedFontSize = (64f * sizeScale).sp
    val unitFontSize = (21f * sizeScale).sp
    val phaseFontSize = (13f * sizeScale).sp
    val wifiSize = (36f * sizeScale).dp

    Box(
        modifier = modifier.size(gaugeSize),
        contentAlignment = Alignment.Center
    ) {
        // Pre-baked sculpted clay dial base + carved circular channel + raised pillow center
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val d = size.minDimension
                    val pad = ceil(16.dp.toPx()).toInt()
                    val bmpW = (ceil(size.width).toInt() + pad * 2).coerceAtLeast(2)
                    val bmpH = (ceil(size.height).toInt() + pad * 2).coerceAtLeast(2)

                    val cx = bmpW / 2f
                    val cy = bmpH / 2f
                    val outerRadius = d * 0.47f
                    val strokeW = d * 0.095f
                    val trackRadius = outerRadius - strokeW * 0.56f
                    val innerFaceRadius = trackRadius - strokeW * 0.50f

                    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(bitmap)

                    // Outer soft light bloom & warm ambient shadow around recessed rim
                    val outerBloom = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0xCCFFFDF6.toInt()
                        maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 3.dp.toPx(), cy + 4.dp.toPx(), outerRadius + 1.dp.toPx(), outerBloom)

                    val outerShadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0x80B6A890.toInt()
                        maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 2.dp.toPx(), cy - 2.dp.toPx(), outerRadius + 1.dp.toPx(), outerShadow)

                    // Recessed bowl body
                    val bowlPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            cx - outerRadius,
                            cy - outerRadius,
                            cx + outerRadius,
                            cy + outerRadius,
                            intArrayOf(0xFFD5CBB7.toInt(), 0xFFE3DAC8.toInt(), 0xFFF3ECE0.toInt()),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(cx, cy, outerRadius, bowlPaint)

                    // Deep carved circular groove (inner shadow top-left inside channel)
                    val bowlPath = AndroidPath().apply {
                        addCircle(cx, cy, outerRadius, AndroidPath.Direction.CW)
                    }
                    canvas.save()
                    canvas.clipPath(bowlPath)
                    val grooveDark = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = strokeW * 0.9f
                        color = 0x8FB0A28A.toInt()
                        maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 3.dp.toPx(), cy + 4.dp.toPx(), outerRadius + strokeW * 0.2f, grooveDark)
                    canvas.restore()

                    // Soft drop shadow cast by raised center clay disc into the channel
                    val centerDrop = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0xAAAEA088.toInt()
                        maskFilter = BlurMaskFilter(11.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 3.5.dp.toPx(), cy + 6.dp.toPx(), innerFaceRadius, centerDrop)

                    val centerBloom = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0xD8FFFDF7.toInt()
                        maskFilter = BlurMaskFilter(7.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 2.5.dp.toPx(), cy - 3.dp.toPx(), innerFaceRadius, centerBloom)

                    // Raised center cream clay disc
                    val centerFill = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            cx - innerFaceRadius,
                            cy - innerFaceRadius,
                            cx + innerFaceRadius,
                            cy + innerFaceRadius,
                            intArrayOf(0xFFFCF7EE.toInt(), 0xFFF3EBDC.toInt(), 0xFFE8DEC9.toInt()),
                            floatArrayOf(0f, 0.55f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(cx, cy, innerFaceRadius, centerFill)

                    // Inner pillow bevel inside center disc
                    val centerPath = AndroidPath().apply {
                        addCircle(cx, cy, innerFaceRadius, AndroidPath.Direction.CW)
                    }
                    canvas.save()
                    canvas.clipPath(centerPath)
                    val ringW = 14.dp.toPx()
                    val innerShade = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = ringW
                        color = 0x77BEB097.toInt()
                        maskFilter = BlurMaskFilter(7.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 5.dp.toPx(), cy - 6.dp.toPx(), innerFaceRadius + ringW * 0.5f - 5.dp.toPx(), innerShade)

                    val innerHighlight = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = ringW
                        color = 0xEEFFFDF8.toInt()
                        maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 5.dp.toPx(), cy + 6.dp.toPx(), innerFaceRadius + ringW * 0.5f - 5.dp.toPx(), innerHighlight)
                    canvas.restore()

                    val dialImage = bitmap.asImageBitmap()
                    onDrawBehind {
                        drawImage(
                            image = dialImage,
                            dstOffset = IntOffset(-pad, -pad),
                            dstSize = IntSize(bmpW, bmpH)
                        )
                    }
                }
        )

        // Dynamic 3D sculpted sage clay tube arc + clay marble knob
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer {}) {
            val d = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerRadius = d * 0.47f
            val strokeW = d * 0.095f
            val trackRadius = outerRadius - strokeW * 0.56f
            val arcTopLeft = Offset(cx - trackRadius, cy - trackRadius)
            val arcSize = Size(trackRadius * 2f, trackRadius * 2f)

            val sweep = (270f * animatedFraction).coerceIn(0f, 270f)
            val activePrimary = if (isError) ClayPalette.ErrorClay else ClayPalette.PrimarySage
            val activeLight = if (isError) ClayPalette.ErrorClayLight else ClayPalette.SecondarySage
            val activeDark = if (isError) ClayPalette.ErrorClayDark else ClayPalette.PrimarySageDark
            val tubeHighlight = if (isError) ClayPalette.LightHighlight.copy(alpha = 0.25f) else ClayPalette.LightHighlight.copy(alpha = 0.28f)

            if (sweep > 1.5f) {
                // 1. Soft drop shadow beneath sculpted clay tube
                drawArc(
                    color = ClayPalette.DeepWarmShadow.copy(alpha = 0.55f),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(arcTopLeft.x + d * 0.008f, arcTopLeft.y + d * 0.015f),
                    size = arcSize,
                    style = Stroke(width = strokeW * 1.01f, cap = StrokeCap.Round)
                )

                // 2. Soft lower-right underside shade (subtle clay volume, no hard dark outline)
                drawArc(
                    color = activeDark.copy(alpha = 0.65f),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(arcTopLeft.x + d * 0.003f, arcTopLeft.y + d * 0.004f),
                    size = arcSize,
                    style = Stroke(width = strokeW * 0.98f, cap = StrokeCap.Round)
                )

                // 3. Main plump sage clay tube body
                val firstHalf = sweep.coerceAtMost(135f)
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(activeLight, activePrimary),
                        start = Offset(cx - trackRadius, cy + trackRadius * 0.5f),
                        end = Offset(cx, cy - trackRadius)
                    ),
                    startAngle = 135f,
                    sweepAngle = firstHalf,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW * 0.96f, cap = StrokeCap.Round)
                )
                if (sweep > 135f) {
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = listOf(activePrimary, activeDark),
                            start = Offset(cx, cy - trackRadius),
                            end = Offset(cx + trackRadius, cy + trackRadius * 0.5f)
                        ),
                        startAngle = 270f,
                        sweepAngle = sweep - 135f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW * 0.96f, cap = StrokeCap.Round)
                    )
                }

                // 4. Cylindrical upper ridge sheen along the clay tube
                drawArc(
                    color = tubeHighlight,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(arcTopLeft.x + strokeW * 0.12f, arcTopLeft.y + strokeW * 0.10f),
                    size = Size(arcSize.width - strokeW * 0.24f, arcSize.height - strokeW * 0.24f),
                    style = Stroke(width = strokeW * 0.30f, cap = StrokeCap.Round)
                )
            }

            // Plump clay marble indicator knob at active arc tip
            val tipAngleDeg = 135f + sweep
            val tipAngleRad = tipAngleDeg * (PI / 180.0)
            val knobX = cx + (trackRadius * cos(tipAngleRad)).toFloat()
            val knobY = cy + (trackRadius * sin(tipAngleRad)).toFloat()
            val knobRadius = strokeW * 0.74f

            // Multi-step soft drop shadow under knob
            for (step in 3 downTo 1) {
                drawCircle(
                    color = ClayPalette.DeepWarmShadow.copy(alpha = 0.24f / step),
                    radius = knobRadius + d * 0.006f * step,
                    center = Offset(knobX + d * 0.008f, knobY + d * 0.016f)
                )
            }
            // Domed cream clay sphere fill
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ClayPalette.LightHighlight,
                        ClayPalette.CardSurface,
                        ClayPalette.RecessedWell
                    ),
                    center = Offset(knobX - knobRadius * 0.28f, knobY - knobRadius * 0.28f),
                    radius = knobRadius * 1.35f
                ),
                radius = knobRadius,
                center = Offset(knobX, knobY)
            )
        }

        // Center Speed Readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ClayWifiIcon(
                tint = if (isError) ClayPalette.ErrorClay else ClayPalette.DeepOlive,
                modifier = Modifier.size(wifiSize)
            )
            Spacer(modifier = Modifier.height((6 * sizeScale).dp))

            val speedText = if (displaySpeedMbps == null) {
                "--"
            } else {
                val shown = if (isActive) animatedSpeed.toDouble() else displaySpeedMbps
                speedUnit.formatValue(shown)
            }

            BasicText(
                text = speedText,
                style = TextStyle(
                    color = ClayPalette.TextPrimary,
                    fontSize = speedFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
            BasicText(
                text = speedUnit.label,
                style = TextStyle(
                    color = ClayPalette.TextPrimary.copy(alpha = 0.85f),
                    fontSize = unitFontSize,
                    fontWeight = FontWeight.Medium
                )
            )
            if (phaseLabel.isNotEmpty()) {
                Spacer(modifier = Modifier.height((6 * sizeScale).dp))
                BasicText(
                    text = phaseLabel,
                    style = TextStyle(
                        color = if (isError) ClayPalette.ErrorClay else ClayPalette.TextSecondary,
                        fontSize = phaseFontSize,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}
