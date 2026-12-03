package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.mock.InterceptEvaluation
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.GlassActionRow
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.YouTubeInterceptArtwork
import com.example.ui.theme.FocusDanger
import com.example.ui.theme.FocusMint
import com.example.ui.theme.LocalFocusGlassColors
import kotlinx.coroutines.delay

@Composable
fun InterceptScreen(
    subject: String,
    onEvaluateStudyIntent: (String) -> InterceptEvaluation,
    onAllowedStudyReturn: () -> Unit,
    onBlockedRedirect: () -> Unit,
    onGoBack: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    var queryText by remember { mutableStateOf("") }
    var feedbackRes by remember { mutableStateOf<Int?>(null) }
    var feedbackPositive by remember { mutableStateOf(true) }

    var isThinkingMode by remember { mutableStateOf(false) }
    var thinkSecondsLeft by remember { mutableIntStateOf(10) }

    LaunchedEffect(isThinkingMode) {
        if (isThinkingMode) {
            thinkSecondsLeft = 10
            while (thinkSecondsLeft > 0) {
                delay(1000L)
                thinkSecondsLeft -= 1
            }
        }
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            YouTubeInterceptArtwork(showLock = false)

            Spacer(modifier = Modifier.height(10.dp))

            // "You're studying: [Physics]"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.youre_studying),
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.textMuted
                )
                Spacer(modifier = Modifier.width(8.dp))
                GlassCard(
                    cornerRadius = 50.dp,
                    tintColor = glass.mintTintFill,
                    borderColor = glass.mintTintBorder
                ) {
                    Text(
                        text = localizedSubjectLabel(subject),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = FocusMint,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.what_do_you_want_to_watch),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                color = glass.textPrimary
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Glass Input Field
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("intercept_input_card"),
                cornerRadius = 18.dp,
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = glass.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (queryText.isEmpty()) {
                            Text(
                                text = stringResource(R.string.intercept_input_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = glass.textMuted
                            )
                        }
                        BasicTextField(
                            value = queryText,
                            onValueChange = {
                                queryText = it
                                feedbackRes = null
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = glass.textPrimary
                            ),
                            cursorBrush = SolidColor(FocusMint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("intercept_text_field")
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = feedbackRes != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                feedbackRes?.let { resId ->
                    Text(
                        text = stringResource(resId),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (feedbackPositive) FocusMint else FocusDanger,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (!isThinkingMode) {
                // Three Action Rows matching the reference UI
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassActionRow(
                        icon = Icons.Outlined.School,
                        label = stringResource(R.string.for_study),
                        highlighted = true,
                        onClick = {
                            val result = onEvaluateStudyIntent(queryText)
                            feedbackRes = result.feedbackRes
                            feedbackPositive = result.isStudyRelated
                            if (result.isStudyRelated) {
                                onAllowedStudyReturn()
                            } else {
                                onBlockedRedirect()
                            }
                        },
                        modifier = Modifier.testTag("intercept_for_study_row")
                    )

                    GlassActionRow(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = stringResource(R.string.go_back),
                        onClick = onGoBack,
                        modifier = Modifier.testTag("intercept_go_back_row")
                    )

                    GlassActionRow(
                        icon = Icons.Outlined.HourglassEmpty,
                        label = stringResource(R.string.think_10s),
                        onClick = { isThinkingMode = true },
                        modifier = Modifier.testTag("intercept_think_10s_row")
                    )
                }
            } else {
                // 10-second breathing countdown card
                val infiniteTransition = rememberInfiniteTransition(label = "breathPulse")
                val pulseScale by infiniteTransition.animateFloat(
                    initialValue = 0.92f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1800),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulseScale"
                )

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("intercept_think_countdown_card"),
                    cornerRadius = 24.dp,
                    tintColor = glass.mintTintFill,
                    borderColor = glass.mintTintBorder
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (thinkSecondsLeft > 0) {
                                stringResource(R.string.think_breathing_title)
                            } else {
                                stringResource(R.string.think_complete_msg)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = glass.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(if (thinkSecondsLeft > 0) pulseScale else 1f)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(FocusMint.copy(alpha = 0.30f), FocusMint.copy(alpha = 0.06f))
                                    )
                                )
                                .border(2.dp, FocusMint, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.think_seconds_left, thinkSecondsLeft),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = FocusMint
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        FocusPrimaryButton(
                            text = stringResource(R.string.return_to_study),
                            onClick = onGoBack,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
