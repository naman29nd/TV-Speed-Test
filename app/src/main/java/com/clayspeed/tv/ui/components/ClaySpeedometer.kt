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
import androidx.compose.foundation.layout.padding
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
 * - Pre-baked ImageBitmap dial with sculpted deep carved circular channel and pillowy raised center disc
 * - Thick cylindrical sage-green clay tube arc with multi-pass soft cast shadow and upper ridge sheen
 * - Two-layer domed cream clay marble knob with sage inner dimple riding smoothly along the track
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
    val speedFontSize = (62f * sizeScale).sp
    val unitFontSize = (19f * sizeScale).sp
    val phaseFontSize = (11.5f * sizeScale).sp
    val wifiSize = (38f * sizeScale).dp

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
                    val pad = ceil(20.dp.toPx()).toInt()
                    val bmpW = (ceil(size.width).toInt() + pad * 2).coerceAtLeast(2)
                    val bmpH = (ceil(size.height).toInt() + pad * 2).coerceAtLeast(2)

                    val cx = bmpW / 2f
                    val cy = bmpH / 2f
                    val outerRadius = d * 0.475f
                    val strokeW = d * 0.098f
                    val trackRadius = outerRadius - strokeW * 0.56f
                    val innerFaceRadius = trackRadius - strokeW * 0.50f

                    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    val canvas = AndroidCanvas(bitmap)

                    // Outer carved lip light catch (bottom-right rim) & ambient shadow (top-left)
                    val outerBloom = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0xE2FFFDF6.toInt()
                        maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 3.5.dp.toPx(), cy + 4.5.dp.toPx(), outerRadius + 1.5.dp.toPx(), outerBloom)

                    val outerShadow = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0x92ACA086.toInt()
                        maskFilter = BlurMaskFilter(9.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 2.5.dp.toPx(), cy - 2.5.dp.toPx(), outerRadius + 1.5.dp.toPx(), outerShadow)

                    // Recessed ceramic trough bowl
                    val bowlPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            cx - outerRadius,
                            cy - outerRadius,
                            cx + outerRadius,
                            cy + outerRadius,
                            intArrayOf(0xFFCBBFA5.toInt(), 0xFFDCD2BE.toInt(), 0xFFF2EADC.toInt()),
                            floatArrayOf(0f, 0.48f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                    canvas.drawCircle(cx, cy, outerRadius, bowlPaint)

                    // Deep carved circular groove inside outer lip
                    val bowlPath = AndroidPath().apply {
                        addCircle(cx, cy, outerRadius, AndroidPath.Direction.CW)
                    }
                    canvas.save()
                    canvas.clipPath(bowlPath)
                    val grooveDark = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = strokeW * 1.05f
                        color = 0xA69E8F75.toInt()
                        maskFilter = BlurMaskFilter(6.5.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 4.dp.toPx(), cy + 5.dp.toPx(), outerRadius + strokeW * 0.24f, grooveDark)

                    val grooveLipLight = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = strokeW * 0.65f
                        color = 0xD8FFFDF7.toInt()
                        maskFilter = BlurMaskFilter(5.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 3.dp.toPx(), cy - 4.dp.toPx(), outerRadius + strokeW * 0.14f, grooveLipLight)
                    canvas.restore()

                    // Grounded double shadow cast by raised center clay disc into the trough
                    val centerAmbient = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0xB8A6977E.toInt()
                        maskFilter = BlurMaskFilter(13.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 4.5.dp.toPx(), cy + 8.dp.toPx(), innerFaceRadius, centerAmbient)

                    val centerContact = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0x708E7F66.toInt()
                        maskFilter = BlurMaskFilter(4.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 2.dp.toPx(), cy + 3.5.dp.toPx(), innerFaceRadius, centerContact)

                    val centerBloom = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        color = 0xE8FFFDF7.toInt()
                        maskFilter = BlurMaskFilter(8.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 3.dp.toPx(), cy - 3.5.dp.toPx(), innerFaceRadius, centerBloom)

                    // Raised pillowy cream clay center disc
                    val centerFill = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            cx - innerFaceRadius,
                            cy - innerFaceRadius,
                            cx + innerFaceRadius,
                            cy + innerFaceRadius,
                            intArrayOf(0xFFFFFBF3.toInt(), 0xFFF4ECDE.toInt(), 0xFFE6DAC4.toInt()),
                            floatArrayOf(0f, 0.52f, 1f),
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
                    val ringW = 15.dp.toPx()
                    val innerShade = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = ringW
                        color = 0x94B5A68A.toInt()
                        maskFilter = BlurMaskFilter(7.5.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx - 5.5.dp.toPx(), cy - 6.5.dp.toPx(), innerFaceRadius + ringW * 0.5f - 5.5.dp.toPx(), innerShade)

                    val innerHighlight = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                        style = AndroidPaint.Style.STROKE
                        strokeWidth = ringW
                        color = 0xF5FFFEFA.toInt()
                        maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx + 5.5.dp.toPx(), cy + 6.5.dp.toPx(), innerFaceRadius + ringW * 0.5f - 5.5.dp.toPx(), innerHighlight)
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

        // Dynamic 3D sculpted sage clay tube arc + two-layer clay marble knob
        Canvas(modifier = Modifier.fillMaxSize().graphicsLayer {}) {
            val d = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerRadius = d * 0.475f
            val strokeW = d * 0.098f
            val trackRadius = outerRadius - strokeW * 0.56f
            val arcTopLeft = Offset(cx - trackRadius, cy - trackRadius)
            val arcSize = Size(trackRadius * 2f, trackRadius * 2f)

            val sweep = (270f * animatedFraction).coerceIn(0f, 270f)
            val activePrimary = if (isError) ClayPalette.ErrorClay else ClayPalette.PrimarySage
            val activeLight = if (isError) ClayPalette.ErrorClayLight else ClayPalette.SecondarySage
            val activeDark = if (isError) ClayPalette.ErrorClayDark else ClayPalette.PrimarySageDark
            val tubeHighlight = ClayPalette.LightHighlight.copy(alpha = 0.34f)

            if (sweep > 1.5f) {
                // 1. Multi-step soft Gaussian-like drop shadow cast onto recessed trough
                for (step in 4 downTo 1) {
                    val spread = 1f + step * 0.045f
                    drawArc(
                        color = ClayPalette.DeepWarmShadow.copy(alpha = 0.14f / step * 1.6f),
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(
                            arcTopLeft.x + d * 0.005f * step,
                            arcTopLeft.y + d * 0.008f * step
                        ),
                        size = arcSize,
                        style = Stroke(width = strokeW * spread, cap = StrokeCap.Round)
                    )
                }

                // 2. Soft lower-right underside shade (3D tube volume)
                drawArc(
                    color = activeDark.copy(alpha = 0.72f),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(arcTopLeft.x + d * 0.0035f, arcTopLeft.y + d * 0.0045f),
                    size = arcSize,
                    style = Stroke(width = strokeW * 0.99f, cap = StrokeCap.Round)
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
                    style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round)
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
                        style = Stroke(width = strokeW * 0.95f, cap = StrokeCap.Round)
                    )
                }

                // 4. Cylindrical upper ridge sheen along the clay tube
                drawArc(
                    color = tubeHighlight,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(arcTopLeft.x + strokeW * 0.13f, arcTopLeft.y + strokeW * 0.11f),
                    size = Size(arcSize.width - strokeW * 0.26f, arcSize.height - strokeW * 0.26f),
                    style = Stroke(width = strokeW * 0.28f, cap = StrokeCap.Round)
                )
            }

            // Two-layer plump clay marble indicator knob riding along active track tip
            val tipAngleDeg = 135f + sweep
            val tipAngleRad = tipAngleDeg * (PI / 180.0)
            val knobX = cx + (trackRadius * cos(tipAngleRad)).toFloat()
            val knobY = cy + (trackRadius * sin(tipAngleRad)).toFloat()
            val knobRadius = strokeW * 0.76f

            // Multi-step soft drop shadow under marble knob
            for (step in 5 downTo 1) {
                drawCircle(
                    color = ClayPalette.DeepWarmShadow.copy(alpha = 0.22f / step * 1.4f),
                    radius = knobRadius + d * 0.0055f * step,
                    center = Offset(knobX + d * 0.004f * step, knobY + d * 0.008f * step)
                )
            }
            // Domed cream clay outer marble sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ClayPalette.CardHighlightTop,
                        ClayPalette.CardSurface,
                        ClayPalette.RecessedWellDeep
                    ),
                    center = Offset(knobX - knobRadius * 0.30f, knobY - knobRadius * 0.30f),
                    radius = knobRadius * 1.40f
                ),
                radius = knobRadius,
                center = Offset(knobX, knobY)
            )
            // Inner sculpted sage clay dimple bead on top of marble knob
            val innerDotR = knobRadius * 0.32f
            drawCircle(
                color = ClayPalette.DeepWarmShadow.copy(alpha = 0.35f),
                radius = innerDotR * 1.15f,
                center = Offset(knobX + d * 0.002f, knobY + d * 0.004f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeLight, activePrimary, activeDark),
                    center = Offset(knobX - innerDotR * 0.25f, knobY - innerDotR * 0.25f),
                    radius = innerDotR * 1.35f
                ),
                radius = innerDotR,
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
            Spacer(modifier = Modifier.height((5 * sizeScale).dp))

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
                val pillTone = when {
                    isError -> ClayTone.Error
                    isActive -> ClayTone.Sage
                    else -> ClayTone.Recessed
                }
                val pillTextColor = when {
                    isError || isActive -> ClayPalette.ButtonText
                    else -> ClayPalette.DeepOlive
                }
                Box(
                    modifier = Modifier
                        .claySurface(
                            cornerRadius = (14 * sizeScale).dp,
                            tone = pillTone,
                            elevationScale = 0.45f
                        )
                        .padding(
                            horizontal = (12 * sizeScale).dp,
                            vertical = (4 * sizeScale).dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = phaseLabel,
                        style = TextStyle(
                            color = pillTextColor,
                            fontSize = phaseFontSize,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
