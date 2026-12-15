package com.clayspeed.tv.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.domain.SpeedTestLiveState
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.domain.TestPhase
import com.clayspeed.tv.ui.components.ClayDownloadIcon
import com.clayspeed.tv.ui.components.ClayFocusableButton
import com.clayspeed.tv.ui.components.ClayJitterIcon
import com.clayspeed.tv.ui.components.ClayPingIcon
import com.clayspeed.tv.ui.components.ClayPlayIcon
import com.clayspeed.tv.ui.components.ClaySpeedometer
import com.clayspeed.tv.ui.components.ClayStopIcon
import com.clayspeed.tv.ui.components.ClayTone
import com.clayspeed.tv.ui.components.ClayUploadIcon
import com.clayspeed.tv.ui.components.claySurface
import com.clayspeed.tv.ui.theme.ClayPalette
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    liveState: SpeedTestLiveState,
    speedUnit: SpeedUnit,
    reduceMotion: Boolean,
    primaryButtonFocusRequester: FocusRequester,
    sidebarFocusRequester: FocusRequester,
    settingsFocusRequester: FocusRequester,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val availableHeight = maxHeight
        val availableWidth = maxWidth
        val gaugeSize = (availableHeight * 0.80f).coerceIn(230.dp, 350.dp)
        val rightColWidth = (availableWidth * 0.48f).coerceIn(330.dp, 500.dp)
        val isRunning = liveState.phase.isRunning
        val isError = liveState.phase == TestPhase.ERROR

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left / Center: Hero Claymorphic Speedometer
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val displayedSpeed = when (liveState.phase) {
                        TestPhase.READY -> null
                        TestPhase.CONNECTING,
                        TestPhase.MEASURING_LATENCY,
                        TestPhase.MEASURING_JITTER -> null
                        TestPhase.MEASURING_DOWNLOAD -> liveState.liveGaugeMbps ?: liveState.downloadMbps
                        TestPhase.MEASURING_UPLOAD -> liveState.liveGaugeMbps ?: liveState.uploadMbps
                        TestPhase.FINALIZING,
                        TestPhase.COMPLETED -> liveState.downloadMbps
                        TestPhase.CANCELLED -> liveState.downloadMbps
                        TestPhase.ERROR -> null
                    }

                    ClaySpeedometer(
                        displaySpeedMbps = displayedSpeed,
                        targetFraction = liveState.liveGaugeFraction,
                        phaseLabel = when {
                            isError -> liveState.error?.title ?: "Connection Error"
                            liveState.isLiveResult && (liveState.phase == TestPhase.MEASURING_DOWNLOAD || liveState.phase == TestPhase.MEASURING_UPLOAD) ->
                                "Live · ${liveState.phase.label}"
                            else -> liveState.phase.label
                        },
                        speedUnit = speedUnit,
                        isActive = isRunning,
                        isError = isError,
                        reduceMotion = reduceMotion,
                        gaugeSize = gaugeSize
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val footerNote = when {
                        isError -> liveState.error?.message ?: ""
                        liveState.activeServer != null && liveState.phase != TestPhase.READY ->
                            "Server: ${liveState.activeServer.displayLocation} · ${liveState.activeServer.providerName}"
                        else -> "Measures actual internet speed reaching this TV"
                    }

                    BasicText(
                        text = footerNote,
                        maxLines = 2,
                        style = TextStyle(
                            color = if (isError) ClayPalette.ErrorClay else ClayPalette.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(20.dp))

            // Right Side: 2x2 Metric Cards + Large Pill Action Button
            Column(
                modifier = Modifier
                    .width(rightColWidth)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val cardGap = 14.dp
                val cardHeight = (availableHeight * 0.255f).coerceIn(88.dp, 122.dp)
                val buttonHeight = (availableHeight * 0.165f).coerceIn(60.dp, 78.dp)

                // Top Row: Ping | Jitter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardGap)
                ) {
                    MetricClayCard(
                        title = "Ping",
                        valueText = formatMsValue(liveState.pingMs),
                        unitText = if (liveState.pingMs != null) "ms" else "",
                        isHighlighted = liveState.phase == TestPhase.MEASURING_LATENCY,
                        modifier = Modifier
                            .weight(1f)
                            .height(cardHeight),
                        icon = {
                            ClayPingIcon(
                                tint = ClayPalette.DeepOlive,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    )
                    MetricClayCard(
                        title = "Jitter",
                        valueText = formatMsValue(liveState.jitterMs),
                        unitText = if (liveState.jitterMs != null) "ms" else "",
                        isHighlighted = liveState.phase == TestPhase.MEASURING_JITTER,
                        modifier = Modifier
                            .weight(1f)
                            .height(cardHeight),
                        icon = {
                            ClayJitterIcon(
                                tint = ClayPalette.DeepOlive,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(cardGap))

                // Bottom Row: Download | Upload
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(cardGap)
                ) {
                    MetricClayCard(
                        title = "Download",
                        valueText = liveState.downloadMbps?.let { speedUnit.formatValue(it) } ?: "--",
                        unitText = if (liveState.downloadMbps != null) speedUnit.label else "",
                        isHighlighted = liveState.phase == TestPhase.MEASURING_DOWNLOAD,
                        modifier = Modifier
                            .weight(1f)
                            .height(cardHeight),
                        icon = {
                            ClayDownloadIcon(
                                tint = ClayPalette.DeepOlive,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    )
                    MetricClayCard(
                        title = "Upload",
                        valueText = liveState.uploadMbps?.let { speedUnit.formatValue(it) } ?: "--",
                        unitText = if (liveState.uploadMbps != null) speedUnit.label else "",
                        isHighlighted = liveState.phase == TestPhase.MEASURING_UPLOAD,
                        modifier = Modifier
                            .weight(1f)
                            .height(cardHeight),
                        icon = {
                            ClayUploadIcon(
                                tint = ClayPalette.DeepOlive,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Primary Pill CTA Button
                val buttonLabel = when {
                    isRunning -> "Cancel Test"
                    isError -> "Try Again"
                    liveState.hasCompletedAtLeastOne || liveState.phase == TestPhase.COMPLETED -> "Test Again"
                    else -> "Start Test"
                }

                ClayFocusableButton(
                    onClick = onPrimaryAction,
                    focusRequester = primaryButtonFocusRequester,
                    tone = if (isRunning) ClayTone.Error else ClayTone.Sage,
                    cornerRadius = 40.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(buttonHeight)
                        .focusProperties {
                            left = sidebarFocusRequester
                            up = settingsFocusRequester
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isRunning) {
                            ClayStopIcon(
                                tint = ClayPalette.ButtonText,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            ClayPlayIcon(
                                tint = ClayPalette.ButtonText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        BasicText(
                            text = buttonLabel,
                            style = TextStyle(
                                color = ClayPalette.ButtonText,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricClayCard(
    title: String,
    valueText: String,
    unitText: String,
    isHighlighted: Boolean,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .claySurface(
                cornerRadius = 26.dp,
                tone = ClayTone.Cream,
                isHighlighted = isHighlighted
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Sculpted clay medallion socket holding the 3D layered icon
        Box(
            modifier = Modifier
                .size(48.dp)
                .claySurface(cornerRadius = 17.dp, tone = ClayTone.Recessed),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.width(13.dp))
        Column(verticalArrangement = Arrangement.Center) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = ClayPalette.TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = Modifier.height(3.dp))
            BasicText(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(valueText)
                    }
                    if (unitText.isNotEmpty()) {
                        append(" ")
                        withStyle(
                            SpanStyle(
                                color = ClayPalette.TextPrimary.copy(alpha = 0.8f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(unitText)
                        }
                    }
                },
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
        }
    }
}

private fun formatMsValue(ms: Double?): String {
    if (ms == null || ms <= 0.0) return "--"
    return if (ms >= 10.0) ms.roundToInt().toString() else String.format(Locale.US, "%.1f", ms)
}
