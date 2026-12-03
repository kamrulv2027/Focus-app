package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.FocusDangerButton
import com.example.ui.components.FocusTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconCircleButton
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.TimerRing
import com.example.ui.theme.FocusMint
import com.example.ui.theme.LocalFocusGlassColors
import com.example.ui.viewmodel.ActiveSessionUiState
import com.example.util.formatTargetChipDuration
import com.example.util.formatTimerMmSs

@Composable
fun ActiveSessionScreen(
    state: ActiveSessionUiState,
    onToggleMusic: () -> Unit,
    onToggleDim: () -> Unit,
    onClearDim: () -> Unit,
    onEndSession: () -> Unit,
    onSimulateIntercept: () -> Unit,
    onSimulateBlock: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    var optionsMenuExpanded by remember { mutableStateOf(false) }

    BackHandler {
        onEndSession()
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar with overflow menu for V1 intercept/block testing
            FocusTopBar(
                trailingContent = {
                    Box {
                        IconButton(
                            onClick = { optionsMenuExpanded = true },
                            modifier = Modifier.testTag("active_session_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.more_options_desc),
                                tint = glass.textPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = optionsMenuExpanded,
                            onDismissRequest = { optionsMenuExpanded = false },
                            modifier = Modifier.background(
                                if (glass.isDark) Color(0xFF102523) else Color.White
                            )
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = FocusMint
                                    )
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.simulate_intercept),
                                        color = glass.textPrimary
                                    )
                                },
                                onClick = {
                                    optionsMenuExpanded = false
                                    onSimulateIntercept()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = com.example.ui.theme.FocusDanger
                                    )
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.simulate_block),
                                        color = glass.textPrimary
                                    )
                                },
                                onClick = {
                                    optionsMenuExpanded = false
                                    onSimulateBlock()
                                }
                            )
                        }
                    }
                }
            )

            // Center subject badge + animated TimerRing
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.focusing_on),
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(
                    cornerRadius = 50.dp,
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = FocusMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = localizedSubjectLabel(state.subject),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(34.dp))

                TimerRing(
                    progress = state.progress,
                    timeText = formatTimerMmSs(state.remainingSeconds),
                    focusTimeLabel = stringResource(R.string.focus_time),
                    targetDurationLabel = formatTargetChipDuration(
                        totalMinutes = state.totalSeconds / 60,
                        hoursShort = stringResource(R.string.hours_short),
                        minutesShort = stringResource(R.string.minutes_short)
                    ),
                    modifier = Modifier.testTag("active_session_timer_ring")
                )

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedVisibility(
                    visible = state.isMusicEnabled,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    GlassCard(
                        cornerRadius = 50.dp,
                        tintColor = glass.mintTintFill,
                        borderColor = glass.mintTintBorder
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = FocusMint,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.music_playing_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = FocusMint
                            )
                        }
                    }
                }
            }

            // Bottom Action Controls: Music | End | Dim
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 26.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconCircleButton(
                    icon = Icons.Outlined.MusicNote,
                    contentDescription = stringResource(R.string.music_toggle_desc),
                    isActive = state.isMusicEnabled,
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("active_session_music_button")
                )
                Spacer(modifier = Modifier.width(24.dp))
                FocusDangerButton(
                    text = stringResource(R.string.end_button),
                    icon = Icons.Outlined.HighlightOff,
                    onClick = onEndSession,
                    modifier = Modifier.testTag("active_session_end_button")
                )
                Spacer(modifier = Modifier.width(24.dp))
                GlassIconCircleButton(
                    icon = Icons.Outlined.WbSunny,
                    contentDescription = stringResource(R.string.dim_toggle_desc),
                    isActive = state.isDimmed,
                    onClick = onToggleDim,
                    modifier = Modifier.testTag("active_session_dim_button")
                )
            }
        }

        // Screen Dim Overlay
        AnimatedVisibility(
            visible = state.isDimmed,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClearDim
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(
                    text = stringResource(R.string.dim_mode_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 36.dp)
                )
            }
        }
    }
}
