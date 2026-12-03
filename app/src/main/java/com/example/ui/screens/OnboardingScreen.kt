package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusMintBright
import com.example.ui.theme.LocalFocusGlassColors
import kotlinx.coroutines.launch

private data class OnboardingPageContent(
    val titleRes: Int,
    val subtitleRes: Int
)

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    val pages = listOf(
        OnboardingPageContent(R.string.onboarding_title_1, R.string.onboarding_subtitle_1),
        OnboardingPageContent(R.string.onboarding_title_2, R.string.onboarding_subtitle_2),
        OnboardingPageContent(R.string.onboarding_title_3, R.string.onboarding_subtitle_3)
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val coroutineScope = rememberCoroutineScope()

    LiquidGlassBackground {
        // Flowing aurora wave lines matching the reference onboarding screen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waveCount = 7
            for (i in 0 until waveCount) {
                val yOffset = h * (0.37f + i * 0.022f)
                val alpha = (0.32f - i * 0.035f).coerceAtLeast(0.06f)
                val path = Path().apply {
                    moveTo(-w * 0.1f, yOffset + 40f)
                    cubicTo(
                        w * 0.28f, yOffset - 130f + i * 16f,
                        w * 0.62f, yOffset + 120f - i * 12f,
                        w * 1.1f, yOffset - 60f + i * 18f
                    )
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            FocusMintBright.copy(alpha = alpha),
                            FocusMint.copy(alpha = alpha * 0.8f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = (2.2f - i * 0.18f).dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Identity
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_focus_logo),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = glass.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.onboarding_brand_tagline),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
                    color = glass.textMuted
                )
            }

            // Middle-lower value proposition pager
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { pageIndex ->
                    val page = pages[pageIndex]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(page.titleRes),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = 30.sp,
                                lineHeight = 38.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = glass.textPrimary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(page.subtitleRes),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                            color = glass.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Page Indicator Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(if (isSelected) 20.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) FocusMint else glass.textMuted.copy(alpha = 0.45f)
                                )
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(index)
                                    }
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                FocusPrimaryButton(
                    text = stringResource(R.string.get_started),
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = onGetStarted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_get_started_button")
                )
            }
        }
    }
}
