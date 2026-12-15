package com.clayspeed.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.domain.ActivityEstimate
import com.clayspeed.tv.domain.ActivityRating
import com.clayspeed.tv.domain.SpeedCalculations
import com.clayspeed.tv.domain.SpeedTestLiveState
import com.clayspeed.tv.domain.SpeedTestResult
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.ui.components.ClayAnalyticsIcon
import com.clayspeed.tv.ui.components.ClayFocusableButton
import com.clayspeed.tv.ui.components.ClayLineChart
import com.clayspeed.tv.ui.components.ClayPlayIcon
import com.clayspeed.tv.ui.components.ClayTone
import com.clayspeed.tv.ui.components.claySurface
import com.clayspeed.tv.ui.theme.ClayPalette
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    liveState: SpeedTestLiveState,
    latestHistory: SpeedTestResult?,
    inspectedResult: SpeedTestResult?,
    speedUnit: SpeedUnit,
    reduceMotion: Boolean,
    sidebarFocusRequester: FocusRequester,
    primaryContentFocusRequester: FocusRequester,
    onRunTestClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeData = inspectedResult ?: if (liveState.downloadMbps != null && liveState.uploadMbps != null) {
        SpeedTestResult(
            timestampMs = System.currentTimeMillis(),
            downloadMbps = liveState.downloadMbps,
            uploadMbps = liveState.uploadMbps,
            pingMs = liveState.pingMs ?: 0.0,
            jitterMs = liveState.jitterMs ?: 0.0,
            loadedLatencyMs = liveState.loadedLatencyMs,
            packetRetransmissionPercent = liveState.packetRetransmissionPercent,
            stabilityPercent = liveState.stabilityPercent,
            connectionType = "Current",
            serverLocation = liveState.activeServer?.displayLocation ?: "Nearest Server",
            serverMachine = liveState.activeServer?.machine ?: "",
            providerName = liveState.activeServer?.providerName ?: "M-Lab NDT7",
            downloadSamples = liveState.downloadSeries,
            uploadSamples = liveState.uploadSeries
        )
    } else {
        latestHistory
    }

    if (activeData == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(500.dp)
                    .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    text = "No Connection Analysis Yet",
                    style = TextStyle(
                        color = ClayPalette.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                BasicText(
                    text = "Run a speed test first to inspect throughput stability, loaded latency, and streaming readiness.",
                    style = TextStyle(
                        color = ClayPalette.TextSecondary,
                        fontSize = 15.sp
                    )
                )
                Spacer(modifier = Modifier.height(22.dp))
                ClayFocusableButton(
                    onClick = onRunTestClick,
                    focusRequester = primaryContentFocusRequester,
                    tone = ClayTone.Sage,
                    cornerRadius = 32.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                    modifier = Modifier.focusProperties { left = sidebarFocusRequester }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayPlayIcon(tint = ClayPalette.ButtonText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicText(
                            text = "Run First Speed Test",
                            style = TextStyle(
                                color = ClayPalette.ButtonText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
        return
    }

    val (summaryTitle, summaryDesc) = SpeedCalculations.qualitySummary(
        activeData.downloadMbps,
        activeData.uploadMbps,
        activeData.pingMs,
        activeData.jitterMs
    )
    val estimates = SpeedCalculations.evaluateActivityEstimates(
        activeData.downloadMbps,
        activeData.uploadMbps,
        activeData.pingMs,
        activeData.jitterMs
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top 4 Core Metric Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnalyticsStatChip(
                label = "Download",
                value = "${speedUnit.formatValue(activeData.downloadMbps)} ${speedUnit.label}",
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatChip(
                label = "Upload",
                value = "${speedUnit.formatValue(activeData.uploadMbps)} ${speedUnit.label}",
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatChip(
                label = "Ping (App RTT)",
                value = formatMs(activeData.pingMs),
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatChip(
                label = "Jitter",
                value = formatMs(activeData.jitterMs),
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatChip(
                label = "Stability",
                value = activeData.stabilityPercent?.let { "${it.roundToInt()}%" } ?: "N/A",
                modifier = Modifier.weight(1f)
            )
        }

        // Middle Row: Charts + Advanced Telemetry
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ClayLineChart(
                title = "Download Over Time",
                samples = activeData.downloadSamples,
                speedUnit = speedUnit,
                lineColor = ClayPalette.PrimarySage,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            ClayLineChart(
                title = "Upload Over Time",
                samples = activeData.uploadSamples,
                speedUnit = speedUnit,
                lineColor = ClayPalette.DeepOlive,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            Column(
                modifier = Modifier
                    .width(250.dp)
                    .fillMaxHeight()
                    .claySurface(cornerRadius = 22.dp, tone = ClayTone.Cream)
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .claySurface(cornerRadius = 10.dp, tone = ClayTone.Recessed),
                            contentAlignment = Alignment.Center
                        ) {
                            ClayAnalyticsIcon(
                                tint = ClayPalette.DeepOlive,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        BasicText(
                            text = summaryTitle,
                            style = TextStyle(
                                color = ClayPalette.DeepOlive,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    BasicText(
                        text = summaryDesc,
                        style = TextStyle(
                            color = ClayPalette.TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp
                        ),
                        maxLines = 3
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailRow(
                        "Loaded Latency",
                        activeData.loadedLatencyMs?.let { formatMs(it) } ?: "Unavailable"
                    )
                    DetailRow(
                        "TCP Retrans.",
                        activeData.packetRetransmissionPercent?.let {
                            String.format(Locale.US, "%.2f%%", it)
                        } ?: "Unavailable"
                    )
                    DetailRow("Server", activeData.serverLocation)
                    DetailRow("Provider", activeData.providerName)
                }

                ClayFocusableButton(
                    onClick = onRunTestClick,
                    focusRequester = primaryContentFocusRequester,
                    tone = ClayTone.Sage,
                    cornerRadius = 18.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .focusProperties { left = sidebarFocusRequester }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayPlayIcon(tint = ClayPalette.ButtonText, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicText(
                            text = "Test Again",
                            style = TextStyle(
                                color = ClayPalette.ButtonText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Bottom Row: Activity Estimates
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .claySurface(cornerRadius = 22.dp, tone = ClayTone.Cream)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    text = "Estimated Experience",
                    style = TextStyle(
                        color = ClayPalette.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                BasicText(
                    text = "Estimates based on measured TV speed; streaming & gaming also depend on router & service conditions.",
                    style = TextStyle(
                        color = ClayPalette.TextSecondary,
                        fontSize = 11.sp
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                estimates.forEach { est ->
                    ActivityEstimateChip(
                        estimate = est,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .claySurface(cornerRadius = 20.dp, tone = ClayTone.Cream)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = ClayPalette.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(modifier = Modifier.height(3.dp))
        BasicText(
            text = value,
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicText(
            text = label,
            style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 12.sp)
        )
        BasicText(
            text = value,
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun ActivityEstimateChip(
    estimate: ActivityEstimate,
    modifier: Modifier = Modifier
) {
    val pillTone = when (estimate.rating) {
        ActivityRating.SMOOTH -> ClayTone.Sage
        ActivityRating.FAIR -> ClayTone.Amber
        ActivityRating.LIMITED -> ClayTone.Error
    }

    Column(
        modifier = modifier
            .claySurface(cornerRadius = 16.dp, tone = ClayTone.Recessed)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        BasicText(
            text = estimate.name.replace(" & Apps", "").replace(" & Cloud", ""),
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .claySurface(cornerRadius = 10.dp, tone = pillTone, elevationScale = 0.55f)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = estimate.rating.label,
                    style = TextStyle(
                        color = ClayPalette.ButtonText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            BasicText(
                text = estimate.requirement
                    .replace(" download", "")
                    .replace(" ping, <15 ms jitter", ""),
                style = TextStyle(
                    color = ClayPalette.TextSecondary,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
    }
}

private fun formatMs(ms: Double): String {
    if (ms <= 0.0) return "--"
    return if (ms >= 10.0) "${ms.roundToInt()} ms" else String.format(Locale.US, "%.1f ms", ms)
}
