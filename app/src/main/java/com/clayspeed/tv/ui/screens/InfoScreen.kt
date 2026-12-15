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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.BuildConfig
import com.clayspeed.tv.domain.NetworkSnapshot
import com.clayspeed.tv.domain.SpeedTestServer
import com.clayspeed.tv.ui.components.ClayAnalyticsIcon
import com.clayspeed.tv.ui.components.ClayFocusableButton
import com.clayspeed.tv.ui.components.ClayShieldIcon
import com.clayspeed.tv.ui.components.ClayTone
import com.clayspeed.tv.ui.components.ClayWifiIcon
import com.clayspeed.tv.ui.components.claySurface
import com.clayspeed.tv.ui.theme.ClayPalette

@Composable
fun InfoScreen(
    snapshot: NetworkSnapshot,
    activeServer: SpeedTestServer?,
    preferredServerMachine: String?,
    reduceMotion: Boolean,
    sidebarFocusRequester: FocusRequester,
    primaryContentFocusRequester: FocusRequester,
    onRefreshNetwork: () -> Unit,
    onCheckPublicIp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Column: TV Network Details
        Column(
            modifier = Modifier
                .weight(1.15f)
                .fillMaxHeight()
                .claySurface(cornerRadius = 24.dp, tone = ClayTone.Cream)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .claySurface(cornerRadius = 12.dp, tone = ClayTone.Recessed),
                            contentAlignment = Alignment.Center
                        ) {
                            ClayWifiIcon(
                                tint = ClayPalette.DeepOlive,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        BasicText(
                            text = "TV Network Details",
                            style = TextStyle(
                                color = ClayPalette.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    val statusTone = when {
                        snapshot.isConnected && snapshot.isValidated -> ClayTone.Sage
                        snapshot.isConnected -> ClayTone.Amber
                        else -> ClayTone.Error
                    }
                    Box(
                        modifier = Modifier
                            .claySurface(cornerRadius = 12.dp, tone = statusTone, elevationScale = 0.55f)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = when {
                                snapshot.isConnected && snapshot.isValidated -> "Connected"
                                snapshot.isConnected -> "Limited"
                                else -> "Offline"
                            },
                            style = TextStyle(
                                color = ClayPalette.ButtonText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                InfoRow("Connection Type", snapshot.connectionType)
                InfoRow("Network Name", snapshot.wifiSsid)
                InfoRow("Signal Strength", snapshot.signalQualityLabel)
                InfoRow("Frequency Band", snapshot.wifiFrequencyBand)
                InfoRow(
                    "Wi-Fi Link Speed",
                    snapshot.wifiLinkSpeedMbps?.let { "$it Mbps (local link rate)" } ?: "Unavailable"
                )
                InfoRow("Local IPv4", snapshot.localIpv4)
                InfoRow("Local IPv6", snapshot.localIpv6)
                InfoRow("DNS Servers", snapshot.dnsServers)
                InfoRow(
                    "Public IP",
                    if (snapshot.isPublicIpLoading) "Checking..." else snapshot.publicIp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                BasicText(
                    text = "Wi-Fi link speed is the local TV-to-router rate — not your measured internet speed.",
                    style = TextStyle(
                        color = ClayPalette.TextSecondary,
                        fontSize = 11.sp
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClayFocusableButton(
                        onClick = onRefreshNetwork,
                        focusRequester = primaryContentFocusRequester,
                        tone = ClayTone.Sage,
                        cornerRadius = 18.dp,
                        reduceMotion = reduceMotion,
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .focusProperties { left = sidebarFocusRequester }
                    ) {
                        BasicText(
                            text = "Refresh Network",
                            style = TextStyle(
                                color = ClayPalette.ButtonText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    ClayFocusableButton(
                        onClick = onCheckPublicIp,
                        tone = ClayTone.Cream,
                        cornerRadius = 18.dp,
                        reduceMotion = reduceMotion,
                        contentPadding = PaddingValues(vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        BasicText(
                            text = "Check Public IP",
                            style = TextStyle(
                                color = ClayPalette.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Right Column: Methodology, Server & Privacy Info
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .claySurface(cornerRadius = 24.dp, tone = ClayTone.Cream)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .claySurface(cornerRadius = 11.dp, tone = ClayTone.Recessed),
                        contentAlignment = Alignment.Center
                    ) {
                        ClayAnalyticsIcon(
                            tint = ClayPalette.DeepOlive,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    BasicText(
                        text = "Measurement Infrastructure",
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                InfoRow("Engine", "M-Lab NDT7 (WebSocket)")
                InfoRow(
                    "Selected Server",
                    activeServer?.displayLocation ?: preferredServerMachine ?: "Automatic (Nearest)"
                )
                InfoRow("Latency Method", "HTTPS App RTT (not ICMP)")
                InfoRow("Application", "v${BuildConfig.VERSION_NAME}")
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .claySurface(cornerRadius = 24.dp, tone = ClayTone.Cream)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .claySurface(cornerRadius = 11.dp, tone = ClayTone.Recessed),
                        contentAlignment = Alignment.Center
                    ) {
                        ClayShieldIcon(modifier = Modifier.size(22.dp))
                    }
                    BasicText(
                        text = "Accuracy & Privacy",
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                BasicText(
                    text = "• Reflects real speed reaching this TV (Wi-Fi chips or 100 Mbps Ethernet ports may sit below ISP plan speeds).\n" +
                        "• History stays local on your TV with zero accounts, ads, or analytics SDKs.\n" +
                        "• Tests use data and connect to Measurement Lab (M-Lab), which publishes anonymized test results & IPs (measurementlab.net/privacy).",
                    style = TextStyle(
                        color = ClayPalette.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.5.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 11.dp, tone = ClayTone.Recessed)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(
            text = label,
            style = TextStyle(
                color = ClayPalette.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        BasicText(
            text = value,
            style = TextStyle(
                color = ClayPalette.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                textAlign = TextAlign.End
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
