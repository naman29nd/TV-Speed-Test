package com.clayspeed.tv.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.BuildConfig
import com.clayspeed.tv.domain.AppSettings
import com.clayspeed.tv.domain.SpeedTestServer
import com.clayspeed.tv.domain.SpeedUnit
import com.clayspeed.tv.ui.components.ClayFocusableButton
import com.clayspeed.tv.ui.components.ClayModalContainer
import com.clayspeed.tv.ui.components.ClaySettingsIcon
import com.clayspeed.tv.ui.components.ClayTone
import com.clayspeed.tv.ui.components.claySurface
import com.clayspeed.tv.ui.theme.ClayPalette

@Composable
fun SettingsOverlay(
    settings: AppSettings,
    discoveredServers: List<SpeedTestServer>,
    isRefreshingServers: Boolean,
    reduceMotion: Boolean,
    onSelectSpeedUnit: (SpeedUnit) -> Unit,
    onSelectReduceAnimations: (Boolean) -> Unit,
    onSelectDataSaver: (Boolean) -> Unit,
    onSelectServer: (String?) -> Unit,
    onRefreshServers: () -> Unit,
    onClearHistory: () -> Unit,
    onClose: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        firstFocus.requestFocus()
        if (discoveredServers.isEmpty()) {
            onRefreshServers()
        }
    }

    BackHandler(enabled = true) {
        if (confirmClear) confirmClear = false else onClose()
    }

    ClayModalContainer {
        Column(
            modifier = Modifier
                .width(660.dp)
                .heightIn(max = 480.dp)
                .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream)
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                        ClaySettingsIcon(
                            tint = ClayPalette.DeepOlive,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        BasicText(
                            text = "Settings",
                            style = TextStyle(
                                color = ClayPalette.TextPrimary,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        BasicText(
                            text = "Customize measurements, display units, and preferences",
                            style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 13.sp)
                        )
                    }
                }
                ClayFocusableButton(
                    onClick = onClose,
                    focusRequester = firstFocus,
                    tone = ClayTone.Sage,
                    cornerRadius = 20.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    BasicText(
                        text = "Done",
                        style = TextStyle(
                            color = ClayPalette.ButtonText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(4.dp)
            ) {
                // Speed Unit
                item {
                    SettingRowCard(
                        title = "Speed Unit",
                        subtitle = "Choose how download and upload speeds are displayed"
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeedUnit.entries.forEach { unit ->
                                val selected = settings.speedUnit == unit
                                ClayFocusableButton(
                                    onClick = { onSelectSpeedUnit(unit) },
                                    tone = if (selected) ClayTone.Sage else ClayTone.Cream,
                                    cornerRadius = 16.dp,
                                    reduceMotion = reduceMotion,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    BasicText(
                                        text = unit.label,
                                        style = TextStyle(
                                            color = if (selected) ClayPalette.ButtonText else ClayPalette.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Animation Preference
                item {
                    SettingRowCard(
                        title = "Animations",
                        subtitle = "Smooth clay transitions or reduced motion"
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "Smooth", true to "Reduced").forEach { (reduced, label) ->
                                val selected = settings.reduceAnimations == reduced
                                ClayFocusableButton(
                                    onClick = { onSelectReduceAnimations(reduced) },
                                    tone = if (selected) ClayTone.Sage else ClayTone.Cream,
                                    cornerRadius = 16.dp,
                                    reduceMotion = reduceMotion,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    BasicText(
                                        text = label,
                                        style = TextStyle(
                                            color = if (selected) ClayPalette.ButtonText else ClayPalette.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Data-Saving Test Mode
                item {
                    SettingRowCard(
                        title = "Test Duration & Data Mode",
                        subtitle = "Data Saver runs shorter 5-second transfers (~half the data)"
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "Standard", true to "Data Saver").forEach { (saver, label) ->
                                val selected = settings.dataSaverMode == saver
                                ClayFocusableButton(
                                    onClick = { onSelectDataSaver(saver) },
                                    tone = if (selected) ClayTone.Sage else ClayTone.Cream,
                                    cornerRadius = 16.dp,
                                    reduceMotion = reduceMotion,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    BasicText(
                                        text = label,
                                        style = TextStyle(
                                            color = if (selected) ClayPalette.ButtonText else ClayPalette.TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Server Selection
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .claySurface(cornerRadius = 20.dp, tone = ClayTone.Recessed)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                BasicText(
                                    text = "M-Lab NDT7 Test Server",
                                    style = TextStyle(
                                        color = ClayPalette.TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                BasicText(
                                    text = "Automatic selects the closest healthy server",
                                    style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 12.sp)
                                )
                            }
                            ClayFocusableButton(
                                onClick = onRefreshServers,
                                tone = ClayTone.Cream,
                                cornerRadius = 16.dp,
                                reduceMotion = reduceMotion,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                BasicText(
                                    text = if (isRefreshingServers) "Scanning..." else "Refresh List",
                                    style = TextStyle(
                                        color = ClayPalette.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isAuto = settings.preferredServerMachine == null
                            ClayFocusableButton(
                                onClick = { onSelectServer(null) },
                                tone = if (isAuto) ClayTone.Sage else ClayTone.Cream,
                                cornerRadius = 16.dp,
                                reduceMotion = reduceMotion,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                BasicText(
                                    text = "Automatic",
                                    style = TextStyle(
                                        color = if (isAuto) ClayPalette.ButtonText else ClayPalette.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }

                            discoveredServers.take(3).forEach { srv ->
                                val selected = settings.preferredServerMachine == srv.machine
                                val nodePrefix = srv.machine.substringBefore("-")
                                val serverLabel = if (nodePrefix.isNotBlank() && discoveredServers.count { it.displayLocation == srv.displayLocation } > 1) {
                                    "${srv.city.ifBlank { srv.displayLocation }} ($nodePrefix)"
                                } else {
                                    srv.displayLocation
                                }
                                ClayFocusableButton(
                                    onClick = { onSelectServer(srv.machine) },
                                    tone = if (selected) ClayTone.Sage else ClayTone.Cream,
                                    cornerRadius = 16.dp,
                                    reduceMotion = reduceMotion,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    BasicText(
                                        text = serverLabel,
                                        style = TextStyle(
                                            color = if (selected) ClayPalette.ButtonText else ClayPalette.TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // History Management
                item {
                    SettingRowCard(
                        title = "Test History",
                        subtitle = "Remove all locally stored speed test records"
                    ) {
                        if (!confirmClear) {
                            ClayFocusableButton(
                                onClick = { confirmClear = true },
                                tone = ClayTone.Cream,
                                cornerRadius = 16.dp,
                                reduceMotion = reduceMotion,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                BasicText(
                                    text = "Clear History",
                                    style = TextStyle(
                                        color = ClayPalette.ErrorClay,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClayFocusableButton(
                                    onClick = { confirmClear = false },
                                    tone = ClayTone.Cream,
                                    cornerRadius = 16.dp,
                                    reduceMotion = reduceMotion,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    BasicText(
                                        text = "Cancel",
                                        style = TextStyle(color = ClayPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                                ClayFocusableButton(
                                    onClick = {
                                        confirmClear = false
                                        onClearHistory()
                                    },
                                    tone = ClayTone.Error,
                                    cornerRadius = 16.dp,
                                    reduceMotion = reduceMotion,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    BasicText(
                                        text = "Confirm Delete",
                                        style = TextStyle(color = ClayPalette.ButtonText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }

                // Privacy & About
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .claySurface(cornerRadius = 20.dp, tone = ClayTone.Recessed)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BasicText(
                            text = "Privacy & About · Internet Speed Tester v${BuildConfig.VERSION_NAME}",
                            style = TextStyle(
                                color = ClayPalette.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        BasicText(
                            text = "No accounts, no ads, no third-party tracking. Speed tests consume data and connect to Measurement Lab (M-Lab NDT7), which publishes anonymized network test metrics and IP addresses under its open-data privacy policy (measurementlab.net/privacy).",
                            style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 12.sp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRowCard(
    title: String,
    subtitle: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 20.dp, tone = ClayTone.Recessed)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = ClayPalette.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            BasicText(
                text = subtitle,
                style = TextStyle(color = ClayPalette.TextSecondary, fontSize = 12.sp)
            )
        }
        control()
    }
}
