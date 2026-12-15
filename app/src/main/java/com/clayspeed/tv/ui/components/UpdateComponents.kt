package com.clayspeed.tv.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clayspeed.tv.ui.theme.ClayPalette
import com.clayspeed.tv.update.AppUpdateInfo
import com.clayspeed.tv.update.UpdateUiState

/**
 * Nuvio-style sleek top update bar:
 * Left: "Update available: vX.Y.Z" (or live download progress)
 * Right: [Update] [Information] [X]
 */
@Composable
fun UpdateBannerBar(
    updateState: UpdateUiState,
    reduceMotion: Boolean,
    updateButtonFocusRequester: FocusRequester,
    infoButtonFocusRequester: FocusRequester,
    downFocusTarget: FocusRequester,
    onUpdateClick: () -> Unit,
    onInfoClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val info = when (updateState) {
        is UpdateUiState.Available -> updateState.info
        is UpdateUiState.Downloading -> updateState.info
        is UpdateUiState.Error -> updateState.info
        else -> return
    }

    val isDownloading = updateState is UpdateUiState.Downloading
    val isError = updateState is UpdateUiState.Error
    val message = when (updateState) {
        is UpdateUiState.Available -> "Version ${info.versionName} is available"
        is UpdateUiState.Downloading -> "Downloading v${info.versionName}... ${updateState.progressPercent}%"
        is UpdateUiState.Error -> "Update failed: ${updateState.message}"
        else -> ""
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .claySurface(cornerRadius = 20.dp, tone = ClayTone.Cream)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayUpdateBadgeIcon(
                isError = isError,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicText(
                text = message,
                style = TextStyle(
                    color = if (isError) ClayPalette.ErrorClay else ClayPalette.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClayFocusableButton(
                onClick = onUpdateClick,
                focusRequester = updateButtonFocusRequester,
                enabled = !isDownloading,
                tone = ClayTone.Sage,
                cornerRadius = 16.dp,
                reduceMotion = reduceMotion,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                modifier = Modifier.focusProperties {
                    down = downFocusTarget
                }
            ) {
                BasicText(
                    text = when (updateState) {
                        is UpdateUiState.Downloading -> "${updateState.progressPercent}%"
                        is UpdateUiState.Error -> "Retry"
                        else -> "Update"
                    },
                    style = TextStyle(
                        color = ClayPalette.ButtonText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            ClayFocusableButton(
                onClick = onInfoClick,
                focusRequester = infoButtonFocusRequester,
                tone = ClayTone.Cream,
                cornerRadius = 16.dp,
                reduceMotion = reduceMotion,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                modifier = Modifier.focusProperties {
                    down = downFocusTarget
                }
            ) {
                BasicText(
                    text = "Information",
                    style = TextStyle(
                        color = ClayPalette.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            ClayFocusableButton(
                onClick = onDismissClick,
                tone = ClayTone.Cream,
                cornerRadius = 17.dp,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .size(34.dp)
                    .focusProperties {
                        down = downFocusTarget
                    }
            ) {
                ClayCloseIcon(
                    tint = ClayPalette.DeepOlive,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun UpdateChangelogDialog(
    info: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Int?,
    reduceMotion: Boolean,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }
    BackHandler(enabled = true) { onDismiss() }

    ClayModalContainer {
        Column(
            modifier = Modifier
                .width(560.dp)
                .claySurface(cornerRadius = 28.dp, tone = ClayTone.Cream)
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .claySurface(cornerRadius = 18.dp, tone = ClayTone.Recessed),
                    contentAlignment = Alignment.Center
                ) {
                    ClayUpdateBadgeIcon(
                        isError = false,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = info.releaseTitle,
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    BasicText(
                        text = "Latest version: v${info.versionName}",
                        style = TextStyle(
                            color = ClayPalette.DeepOlive,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp, max = 230.dp)
                    .claySurface(cornerRadius = 18.dp, tone = ClayTone.Recessed)
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    BasicText(
                        text = info.changelog,
                        style = TextStyle(
                            color = ClayPalette.TextPrimary,
                            fontSize = 14.sp,
                            lineHeight = 21.sp
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClayFocusableButton(
                    onClick = onUpdateNow,
                    enabled = !isDownloading,
                    tone = ClayTone.Sage,
                    cornerRadius = 22.dp,
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    BasicText(
                        text = if (isDownloading && downloadProgress != null) {
                            "Downloading $downloadProgress%..."
                        } else {
                            "Update Now"
                        },
                        style = TextStyle(
                            color = ClayPalette.ButtonText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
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
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
