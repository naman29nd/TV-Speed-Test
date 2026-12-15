package com.clayspeed.tv.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.domain.SpeedSample
import com.clayspeed.tv.domain.SpeedTestResult
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.ui.theme.ClayPalette
import kotlin.math.max

@Composable
fun ClayLineChart(
    title: String,
    samples: List<SpeedSample>,
    speedUnit: SpeedUnit,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .claySurface(cornerRadius = 22.dp, tone = ClayTone.Cream)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        val peakMbps = samples.maxOfOrNull { it.mbps } ?: 0.0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                ClayBeadDot(color = lineColor, modifier = Modifier.size(8.dp))
                Spacer(modifier = Modifier.width(5.dp))
                BasicText(
                    text = title,
                    style = TextStyle(
                        color = ClayPalette.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .claySurface(cornerRadius = 10.dp, tone = ClayTone.Recessed)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                BasicText(
                    text = if (samples.isEmpty()) "--" else "Peak ${speedUnit.formatValue(peakMbps)} ${speedUnit.label}",
                    style = TextStyle(
                        color = ClayPalette.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .claySurface(cornerRadius = 16.dp, tone = ClayTone.Recessed)
                .padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (samples.size < 2) {
                BasicText(
                    text = "Not enough samples recorded",
                    style = TextStyle(
                        color = ClayPalette.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val maxVal = max(samples.maxOf { it.mbps } * 1.15, 1.0)

                    // Subtle recessed guide lines
                    for (i in 1..3) {
                        val y = h * (i / 4f)
                        drawLine(
                            color = ClayPalette.WarmShadow.copy(alpha = 0.42f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val pts = samples.mapIndexed { index, s ->
                        val x = (index.toFloat() / (samples.size - 1).coerceAtLeast(1)) * w
                        val y = h - ((s.mbps / maxVal).toFloat().coerceIn(0f, 1f) * (h * 0.86f)) - h * 0.07f
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(pts.first().x, pts.first().y)
                        for (i in 1 until pts.size) {
                            val prev = pts[i - 1]
                            val curr = pts[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(pts.last().x, h)
                        lineTo(pts.first().x, h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.32f),
                                lineColor.copy(alpha = 0.03f)
                            )
                        )
                    )

                    // Sculpted clay tube drop shadow under curve
                    translate(left = 1.8.dp.toPx(), top = 3.2.dp.toPx()) {
                        drawPath(
                            path = linePath,
                            color = ClayPalette.DeepWarmShadow.copy(alpha = 0.48f),
                            style = Stroke(
                                width = 4.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Main extruded clay curve
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 4.0.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Upper catchlight ridge along curve
                    translate(left = -0.6.dp.toPx(), top = -0.9.dp.toPx()) {
                        drawPath(
                            path = linePath,
                            color = ClayPalette.LightHighlight.copy(alpha = 0.38f),
                            style = Stroke(
                                width = 1.3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // 3D marble end bead
                    val endPt = pts.last()
                    drawCircle(
                        color = ClayPalette.DeepWarmShadow.copy(alpha = 0.45f),
                        radius = 6.2.dp.toPx(),
                        center = Offset(endPt.x + 1.5.dp.toPx(), endPt.y + 2.5.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ClayPalette.LightHighlight, ClayPalette.CardSurface, ClayPalette.WarmShadow),
                            center = Offset(endPt.x - 1.8.dp.toPx(), endPt.y - 1.8.dp.toPx()),
                            radius = 7.dp.toPx()
                        ),
                        radius = 5.8.dp.toPx(),
                        center = endPt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 2.7.dp.toPx(),
                        center = endPt
                    )
                }
            }
        }
    }
}

@Composable
fun ClayHistoryTrendChart(
    results: List<SpeedTestResult>,
    speedUnit: SpeedUnit,
    modifier: Modifier = Modifier
) {
    // Chronological order (oldest -> newest) for left-to-right trend
    val ordered = results.take(12).reversed()
    Column(
        modifier = modifier
            .claySurface(cornerRadius = 22.dp, tone = ClayTone.Cream)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            BasicText(
                text = "Recent Speed Trend",
                style = TextStyle(
                    color = ClayPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                LegendDot(color = ClayPalette.PrimarySage, label = "Download")
                Spacer(modifier = Modifier.width(12.dp))
                LegendDot(color = ClayPalette.DeepOlive, label = "Upload")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .claySurface(cornerRadius = 16.dp, tone = ClayTone.Recessed)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (ordered.isEmpty()) {
                BasicText(
                    text = "Run tests to build a trend",
                    style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 13.sp)
                )
            } else {
                val maxSpeed = max(
                    ordered.maxOf { max(it.downloadMbps, it.uploadMbps) } * 1.15,
                    1.0
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val groupWidth = w / ordered.size.coerceAtLeast(1)
                    val barW = (groupWidth * 0.28f).coerceIn(7.dp.toPx(), 18.dp.toPx())
                    val gap = barW * 0.36f
                    val radius = CornerRadius(barW / 2f, barW / 2f)

                    ordered.forEachIndexed { idx, item ->
                        val cx = idx * groupWidth + groupWidth * 0.5f
                        val dlH = ((item.downloadMbps / maxSpeed).toFloat().coerceIn(0.06f, 1f)) * h
                        val ulH = ((item.uploadMbps / maxSpeed).toFloat().coerceIn(0.06f, 1f)) * h

                        drawClayBar(
                            left = cx - barW - gap * 0.5f,
                            top = h - dlH,
                            width = barW,
                            height = dlH,
                            corner = radius,
                            light = ClayPalette.SecondarySage,
                            mid = ClayPalette.PrimarySage,
                            dark = ClayPalette.PrimarySageDark
                        )
                        drawClayBar(
                            left = cx + gap * 0.5f,
                            top = h - ulH,
                            width = barW,
                            height = ulH,
                            corner = radius,
                            light = ClayPalette.DeepOliveLight,
                            mid = ClayPalette.DeepOlive,
                            dark = ClayPalette.DeepOliveDark
                        )
                    }
                }
            }
        }

        if (ordered.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            val latest = ordered.last()
            BasicText(
                text = "Latest: ${speedUnit.formatValue(latest.downloadMbps)} down / ${speedUnit.formatValue(latest.uploadMbps)} up ${speedUnit.label}",
                style = TextStyle(
                    color = ClayPalette.TextSecondary,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum"
                )
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawClayBar(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    corner: CornerRadius,
    light: Color,
    mid: Color,
    dark: Color
) {
    // Cast shadow onto recessed basin
    drawRoundRect(
        color = ClayPalette.DeepWarmShadow.copy(alpha = 0.45f),
        topLeft = Offset(left + 2.dp.toPx(), top + 2.5.dp.toPx()),
        size = Size(width, height),
        cornerRadius = corner
    )
    // Plump cylindrical clay pillar
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(light, mid, dark),
            startX = left,
            endX = left + width
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner
    )
    // Specular ridge along left highlight side
    val sheenW = (width * 0.24f).coerceAtLeast(1.5.dp.toPx())
    val sheenH = (height - width * 0.45f).coerceAtLeast(width * 0.35f)
    drawRoundRect(
        color = ClayPalette.LightHighlight.copy(alpha = 0.30f),
        topLeft = Offset(left + width * 0.16f, top + width * 0.20f),
        size = Size(sheenW, sheenH),
        cornerRadius = CornerRadius(sheenW * 0.5f, sheenW * 0.5f)
    )
}

@Composable
private fun ClayBeadDot(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = ClayPalette.DeepWarmShadow.copy(alpha = 0.45f),
            radius = r,
            center = Offset(c.x + 1.dp.toPx(), c.y + 1.5.dp.toPx())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ClayPalette.LightHighlight.copy(alpha = 0.7f),
                    color
                ),
                center = Offset(c.x - r * 0.3f, c.y - r * 0.3f),
                radius = r * 1.4f
            ),
            radius = r,
            center = c
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ClayBeadDot(color = color, modifier = Modifier.size(10.dp))
        Spacer(modifier = Modifier.width(6.dp))
        BasicText(
            text = label,
            style = TextStyle(
                color = ClayPalette.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
