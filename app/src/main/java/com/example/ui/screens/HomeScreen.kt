package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.FocusTopBar
import com.example.ui.components.GlassActionRow
import com.example.ui.components.GlassCard
import com.example.ui.viewmodel.TodayStatsUiState
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusMintBright
import com.example.ui.theme.FocusWarningFlame
import com.example.ui.theme.LocalFocusGlassColors
import com.example.ui.theme.YouTubeRed
import com.example.util.formatGoalHours
import com.example.util.formatHoursMinutes
import com.example.util.timeOfDayGreetingRes
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    stats: TodayStatsUiState,
    onStartFocusClick: () -> Unit,
    onOpenInterceptDebug: () -> Unit,
    onOpenBlockDebug: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val glass = LocalFocusGlassColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showDebugDialog by remember { mutableStateOf(false) }

    val notificationMessage = stringResource(R.string.notifications_empty_msg)
    val hoursShort = stringResource(R.string.hours_short)
    val minutesShort = stringResource(R.string.minutes_short)
    val greetingRes = remember { timeOfDayGreetingRes() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp)
                .padding(bottomContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Bell + Avatar
            FocusTopBar(
                trailingContent = {
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(notificationMessage)
                            }
                        },
                        modifier = Modifier.testTag("home_bell_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.notifications_desc),
                            tint = glass.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(FocusMint.copy(alpha = 0.35f), glass.glassFillElevated)
                                )
                            )
                            .border(1.dp, glass.mintTintBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = stringResource(R.string.profile_desc),
                            tint = glass.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Greeting Section (Long-press opens hidden V1 Debug Preview dialog)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { showDebugDialog = true }
                    )
                    .padding(vertical = 4.dp)
                    .testTag("home_greeting_area")
            ) {
                Text(
                    text = stringResource(greetingRes),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = glass.textMuted
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Hero Today's Focus Glass Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_todays_focus_card"),
                cornerRadius = 26.dp,
                elevated = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.todays_focus),
                        style = MaterialTheme.typography.bodyLarge,
                        color = glass.textMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formatHoursMinutes(stats.focusMinutes, hoursShort, minutesShort),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.of_goal_format,
                            formatGoalHours(stats.goalMinutes, hoursShort)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = glass.textMuted
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    // Progress bar + Percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(glass.trackColor)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(stats.progressFraction.coerceAtLeast(0.04f))
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(FocusMint, FocusMintBright)
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${stats.progressPercent}%",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Start Focus CTA
            FocusPrimaryButton(
                text = stringResource(R.string.start_focus),
                leadingIcon = Icons.Rounded.PlayArrow,
                onClick = onStartFocusClick,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .testTag("home_start_focus_button")
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Distraction Today & Streak Dual Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Distraction Today Card
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_distraction_card"),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp, 22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(YouTubeRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.distraction_today),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 15.sp),
                                color = glass.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = FocusMint,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    )
                                ) {
                                    append("${stats.distractionCount} ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = glass.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                ) {
                                    append(stringResource(R.string.times_unit))
                                }
                            }
                        )
                    }
                }

                // Streak Card
                GlassCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_streak_card"),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = FocusWarningFlame,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.streak_title),
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = glass.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    )
                                ) {
                                    append("${stats.streakDays} ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = glass.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp
                                    )
                                ) {
                                    append(stringResource(R.string.days_unit))
                                }
                            }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
        )
    }

    if (showDebugDialog) {
        AlertDialog(
            onDismissRequest = { showDebugDialog = false },
            containerColor = if (glass.isDark) Color(0xFF0E211F) else Color(0xFFF3FAF8),
            title = {
                Text(
                    text = stringResource(R.string.debug_menu_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = glass.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.debug_menu_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted
                    )
                    GlassActionRow(
                        icon = Icons.Rounded.Shield,
                        label = stringResource(R.string.debug_open_intercept),
                        highlighted = true,
                        onClick = {
                            showDebugDialog = false
                            onOpenInterceptDebug()
                        },
                        modifier = Modifier.testTag("debug_open_intercept_button")
                    )
                    GlassActionRow(
                        icon = Icons.Rounded.Block,
                        label = stringResource(R.string.debug_open_block),
                        onClick = {
                            showDebugDialog = false
                            onOpenBlockDebug()
                        },
                        modifier = Modifier.testTag("debug_open_block_button")
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showDebugDialog = false }) {
                    Text(stringResource(R.string.cancel_action), color = FocusMint)
                }
            }
        )
    }
}
