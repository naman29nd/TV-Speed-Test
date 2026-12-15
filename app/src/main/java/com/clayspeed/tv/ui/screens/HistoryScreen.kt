package com.clayspeed.tv.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.domain.SpeedTestResult
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.ui.components.ClayFocusableButton
import com.clayspeed.tv.ui.components.ClayHistoryIcon
import com.clayspeed.tv.ui.components.ClayHistoryTrendChart
import com.clayspeed.tv.ui.components.ClayModalContainer
import com.clayspeed.tv.ui.components.ClayPlayIcon
import com.clayspeed.tv.ui.components.ClayStopIcon
import com.clayspeed.tv.ui.components.ClayTone
import com.clayspeed.tv.ui.components.claySurface
import com.clayspeed.tv.ui.theme.ClayPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HistoryScreen(
    results: List<SpeedTestResult>,
    speedUnit: SpeedUnit,
    reduceMotion: Boolean,
    sidebarFocusRequester: FocusRequester,
    primaryContentFocusRequester: FocusRequester,
    clearAllButtonFocus: FocusRequester,
    onOpenDetails: (SpeedTestResult) -> Unit,
    onRequestClearAll: () -> Unit,
    onRunTestClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    if (results.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(480.dp)
                    .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(
                    text = "No Speed Test History",
                    style = TextStyle(
                        color = ClayPalette.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                BasicText(
                    text = "Completed tests are saved locally on your TV with zero account or cloud login needed.",
                    style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 15.sp)
                )
                Spacer(modifier = Modifier.height(22.dp))
                ClayFocusableButton(
                    onClick = onRunTestClick,
                    focusRequester = primaryContentFocusRequester,
                    tone = ClayTone.Sage,
                    cornerRadius = 32.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp),
                    modifier = Modifier.focusProperties { left = sidebarFocusRequester }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClayPlayIcon(tint = ClayPalette.ButtonText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicText(
                            text = "Run a Speed Test",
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

    val avgDown = results.map { it.downloadMbps }.average()
    val avgUp = results.map { it.uploadMbps }.average()
    val bestDown = results.maxOf { it.downloadMbps }
    val bestUp = results.maxOf { it.uploadMbps }
    val latest = results.first()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryBox(
                    label = "Latest Download",
                    value = "${speedUnit.formatValue(latest.downloadMbps)} ${speedUnit.label}",
                    modifier = Modifier.weight(1f)
                )
                SummaryBox(
                    label = "Average Down / Up",
                    value = "${speedUnit.formatValue(avgDown)} / ${speedUnit.formatValue(avgUp)}",
                    modifier = Modifier.weight(1f)
                )
                SummaryBox(
                    label = "Best Download",
                    value = "${speedUnit.formatValue(bestDown)} ${speedUnit.label}",
                    modifier = Modifier.weight(1f)
                )
                SummaryBox(
                    label = "Best Upload",
                    value = "${speedUnit.formatValue(bestUp)} ${speedUnit.label}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Chart + Recent List
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ClayHistoryTrendChart(
                    results = results,
                    speedUnit = speedUnit,
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            text = "Recent Tests (${results.size}) — Press OK for details",
                            style = TextStyle(
                                color = ClayPalette.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        ClayFocusableButton(
                            onClick = onRequestClearAll,
                            focusRequester = clearAllButtonFocus,
                            tone = ClayTone.Cream,
                            cornerRadius = 16.dp,
                            reduceMotion = reduceMotion,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.focusProperties { left = sidebarFocusRequester }
                        ) {
                            BasicText(
                                text = "Clear All",
                                style = TextStyle(
                                    color = ClayPalette.ErrorClay,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(4.dp)
                    ) {
                        itemsIndexed(results, key = { _, item -> item.id }) { idx, item ->
                            val rowMod = if (idx == 0) {
                                Modifier
                                    .fillMaxWidth()
                                    .focusProperties { left = sidebarFocusRequester }
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .focusProperties { left = sidebarFocusRequester }
                            }

                            ClayFocusableButton(
                                onClick = { onOpenDetails(item) },
                                focusRequester = if (idx == 0) primaryContentFocusRequester else null,
                                tone = ClayTone.Cream,
                                cornerRadius = 20.dp,
                                reduceMotion = reduceMotion,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = rowMod
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1.25f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .claySurface(cornerRadius = 14.dp, tone = ClayTone.Recessed),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ClayHistoryIcon(
                                                tint = ClayPalette.DeepOlive,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                        Column {
                                            BasicText(
                                                text = formatTimestamp(item.timestampMs),
                                                style = TextStyle(
                                                    color = ClayPalette.TextPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                            BasicText(
                                                text = "${item.connectionType} · ${item.serverLocation}",
                                                style = TextStyle(
                                                    color = ClayPalette.TextSecondary,
                                                    fontSize = 12.sp
                                                ),
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        HistoryMetricCell("Down", "${speedUnit.formatValue(item.downloadMbps)} ${speedUnit.label}")
                                        HistoryMetricCell("Up", "${speedUnit.formatValue(item.uploadMbps)} ${speedUnit.label}")
                                        HistoryMetricCell("Ping", "${item.pingMs.roundToInt()} ms")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .claySurface(cornerRadius = 20.dp, tone = ClayTone.Cream)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        BasicText(
            text = label,
            style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 12.sp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        BasicText(
            text = value,
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryMetricCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.End) {
        BasicText(
            text = label,
            style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 11.sp)
        )
        BasicText(
            text = value,
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
fun HistoryDetailDialog(
    result: SpeedTestResult,
    speedUnit: SpeedUnit,
    reduceMotion: Boolean,
    onInspect: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }
    BackHandler(enabled = true) { onDismiss() }

    ClayModalContainer {
        Column(
            modifier = Modifier
                .width(520.dp)
                .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream)
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .claySurface(cornerRadius = 16.dp, tone = ClayTone.Recessed),
                    contentAlignment = Alignment.Center
                ) {
                    ClayHistoryIcon(
                        tint = ClayPalette.DeepOlive,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column {
                    BasicText(
                        text = "Test Result Details",
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    BasicText(
                        text = formatTimestamp(result.timestampMs),
                        style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 14.sp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .claySurface(cornerRadius = 18.dp, tone = ClayTone.Recessed)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DialogRow("Download", "${speedUnit.formatValue(result.downloadMbps)} ${speedUnit.label}")
                DialogRow("Upload", "${speedUnit.formatValue(result.uploadMbps)} ${speedUnit.label}")
                DialogRow("Ping (App RTT)", String.format(Locale.US, "%.1f ms", result.pingMs))
                DialogRow("Jitter", String.format(Locale.US, "%.1f ms", result.jitterMs))
                result.loadedLatencyMs?.let { DialogRow("Loaded Latency", String.format(Locale.US, "%.1f ms", it)) }
                result.stabilityPercent?.let { DialogRow("Stability", "${it.roundToInt()}%") }
                DialogRow("Connection", result.connectionType)
                DialogRow("Server", "${result.serverLocation} (${result.providerName})")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayFocusableButton(
                    onClick = onInspect,
                    tone = ClayTone.Sage,
                    cornerRadius = 22.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = "View Analytics",
                        style = TextStyle(
                            color = ClayPalette.ButtonText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                ClayFocusableButton(
                    onClick = onDelete,
                    tone = ClayTone.Error,
                    cornerRadius = 22.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(0.8f)
                ) {
                    BasicText(
                        text = "Delete",
                        style = TextStyle(
                            color = ClayPalette.ButtonText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                ClayFocusableButton(
                    onClick = onDismiss,
                    focusRequester = closeFocus,
                    tone = ClayTone.Cream,
                    cornerRadius = 22.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(0.8f)
                ) {
                    BasicText(
                        text = "Close",
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmClearDialog(
    reduceMotion: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    BackHandler(enabled = true) { onDismiss() }

    ClayModalContainer {
        Column(
            modifier = Modifier
                .width(440.dp)
                .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream)
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .claySurface(cornerRadius = 15.dp, tone = ClayTone.Error, elevationScale = 0.65f),
                    contentAlignment = Alignment.Center
                ) {
                    ClayStopIcon(
                        tint = ClayPalette.ButtonText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                BasicText(
                    text = "Clear All History?",
                    style = TextStyle(
                        color = ClayPalette.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            BasicText(
                text = "This permanently removes all saved speed tests stored on your TV.",
                style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 14.sp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClayFocusableButton(
                    onClick = onDismiss,
                    focusRequester = cancelFocus,
                    tone = ClayTone.Cream,
                    cornerRadius = 22.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = "Keep History",
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                ClayFocusableButton(
                    onClick = onConfirm,
                    tone = ClayTone.Error,
                    cornerRadius = 22.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = "Clear All",
                        style = TextStyle(
                            color = ClayPalette.ButtonText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicText(text = label, style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 13.sp))
        BasicText(
            text = value,
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

private fun formatTimestamp(ms: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
    return sdf.format(Date(ms))
}
