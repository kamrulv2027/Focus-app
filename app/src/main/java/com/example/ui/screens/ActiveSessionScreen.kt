package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.HighlightOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.FocusDangerButton
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.FocusTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconCircleButton
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.TimerRing
import com.example.ui.theme.FocusDanger
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusWarningFlame
import com.example.ui.theme.LocalFocusGlassColors
import com.example.ui.viewmodel.ActiveSessionUiState
import com.example.util.formatHoursMinutes
import com.example.util.formatTargetChipDuration
import com.example.util.formatTimerMmSs
import kotlinx.coroutines.delay

@Composable
fun ActiveSessionScreen(
    state: ActiveSessionUiState,
    strictMode: Boolean,
    onTogglePause: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleDim: () -> Unit,
    onClearDim: () -> Unit,
    onConfirmEndSession: () -> Unit,
    onSimulateIntercept: () -> Unit,
    onSimulateBlock: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    var optionsMenuExpanded by remember { mutableStateOf(false) }
    var showEndConfirmDialog by remember { mutableStateOf(false) }

    BackHandler {
        showEndConfirmDialog = true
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
                                        tint = FocusDanger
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

            // Center Status + TimerRing + Break Indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(
                        if (state.isPaused) R.string.on_break_label else R.string.focusing_on
                    ),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (state.isPaused) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = if (state.isPaused) FocusWarningFlame else glass.textMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassCard(
                    cornerRadius = 50.dp,
                    elevated = true,
                    borderColor = if (state.isPaused) FocusWarningFlame.copy(alpha = 0.45f) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = if (state.isPaused) FocusWarningFlame else FocusMint,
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

                Spacer(modifier = Modifier.height(26.dp))

                TimerRing(
                    progress = state.progress,
                    timeText = formatTimerMmSs(state.remainingSeconds),
                    focusTimeLabel = stringResource(
                        if (state.isPaused) R.string.on_break_label else R.string.focus_time
                    ),
                    targetDurationLabel = formatTargetChipDuration(
                        totalMinutes = state.totalSeconds / 60,
                        hoursShort = stringResource(R.string.hours_short),
                        minutesShort = stringResource(R.string.minutes_short)
                    ),
                    isPaused = state.isPaused,
                    breakTimeLabel = if (state.isPaused || state.breakSeconds > 0) {
                        stringResource(R.string.break_time_format, formatTimerMmSs(state.breakSeconds))
                    } else {
                        null
                    },
                    modifier = Modifier.testTag("active_session_timer_ring")
                )

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedVisibility(
                    visible = state.isMusicEnabled && !state.isPaused,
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

            // Controls: Pause/Resume CTA + Music / End / Dim
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.isPaused) {
                    FocusPrimaryButton(
                        text = stringResource(R.string.resume_button),
                        leadingIcon = Icons.Rounded.PlayArrow,
                        onClick = onTogglePause,
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .testTag("active_session_resume_button")
                    )
                } else {
                    val shape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(50.dp)
                            .clip(shape)
                            .background(glass.glassFillElevated, shape)
                            .border(BorderStroke(1.dp, glass.glassBorder), shape)
                            .clickable(onClick = onTogglePause)
                            .testTag("active_session_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = null,
                                tint = glass.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.pause_button),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = glass.textPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        onClick = { showEndConfirmDialog = true },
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

    if (showEndConfirmDialog) {
        EndSessionConfirmationDialog(
            realFocusMinutes = state.realFocusMinutesSoFar,
            strictMode = strictMode,
            onConfirmEnd = {
                showEndConfirmDialog = false
                onConfirmEndSession()
            },
            onDismiss = { showEndConfirmDialog = false }
        )
    }
}

@Composable
private fun EndSessionConfirmationDialog(
    realFocusMinutes: Int,
    strictMode: Boolean,
    onConfirmEnd: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    val hoursShort = stringResource(R.string.hours_short)
    val minutesShort = stringResource(R.string.minutes_short)
    val formattedFocus = formatHoursMinutes(realFocusMinutes, hoursShort, minutesShort)

    var isHolding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val totalMillis = 5000L
            val stepMillis = 50L
            var elapsed = 0L
            while (isHolding && elapsed < totalMillis) {
                delay(stepMillis)
                elapsed += stepMillis
                holdProgress = (elapsed.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
            }
            if (isHolding && elapsed >= totalMillis) {
                isHolding = false
                onConfirmEnd()
            }
        } else {
            holdProgress = 0f
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (glass.isDark) Color(0xFF0E211F) else Color(0xFFF3FAF8),
        title = {
            Text(
                text = stringResource(R.string.end_confirm_title),
                color = glass.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.end_confirm_body, formattedFocus),
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textMuted
                )

                if (strictMode) {
                    Text(
                        text = stringResource(R.string.end_confirm_strict_hint),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = FocusWarningFlame
                    )

                    val secondsRemaining = (5 - (holdProgress * 5f).toInt()).coerceIn(1, 5)
                    val shape = RoundedCornerShape(50)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(shape)
                            .background(glass.dangerFill, shape)
                            .border(BorderStroke(1.dp, glass.dangerBorder), shape)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        isHolding = true
                                        tryAwaitRelease()
                                        isHolding = false
                                    }
                                )
                            }
                            .testTag("strict_hold_to_end_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(holdProgress)
                                .fillMaxHeight()
                                .align(Alignment.CenterStart)
                                .background(FocusDanger.copy(alpha = 0.55f))
                        )
                        Text(
                            text = if (isHolding) {
                                stringResource(R.string.hold_to_end_countdown, secondsRemaining)
                            } else {
                                stringResource(R.string.hold_to_end_idle)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (!strictMode) {
                TextButton(
                    onClick = onConfirmEnd,
                    modifier = Modifier.testTag("confirm_end_session_button")
                ) {
                    Text(
                        text = stringResource(R.string.confirm_end),
                        color = FocusDanger,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.keep_focusing),
                    color = FocusMint,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}
