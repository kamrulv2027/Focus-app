package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.GlassCard
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.YouTubeInterceptArtwork
import com.example.ui.theme.FocusWarningFlame
import com.example.ui.theme.LocalFocusGlassColors

@Composable
fun BlockScreen(
    quoteResIds: List<Int>,
    onBackToStudy: () -> Unit,
    isPausedBreak: Boolean = false,
    blockedAppLabel: String? = null
) {
    val glass = LocalFocusGlassColors.current
    val chosenQuoteRes = remember(quoteResIds) {
        quoteResIds.firstOrNull() ?: R.string.block_quote_1
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                YouTubeInterceptArtwork(showLock = true)

                if (!blockedAppLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    GlassCard(
                        cornerRadius = 50.dp,
                        tintColor = if (isPausedBreak) FocusWarningFlame.copy(alpha = 0.16f) else glass.glassFill,
                        borderColor = if (isPausedBreak) FocusWarningFlame.copy(alpha = 0.45f) else null
                    ) {
                        Text(
                            text = stringResource(R.string.blocked_app_title, blockedAppLabel),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isPausedBreak) FocusWarningFlame else glass.textMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.thats_enough),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = glass.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(
                        if (isPausedBreak) R.string.pause_block_subtitle else R.string.block_subtitle
                    ),
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                    color = if (isPausedBreak) FocusWarningFlame else glass.textMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(26.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    elevated = true
                ) {
                    Text(
                        text = stringResource(chosenQuoteRes),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            lineHeight = 24.sp
                        ),
                        color = glass.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 22.dp)
                    )
                }
            }

            FocusPrimaryButton(
                text = stringResource(R.string.back_to_study),
                leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                onClick = onBackToStudy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("block_back_to_study_button")
            )
        }
    }
}
