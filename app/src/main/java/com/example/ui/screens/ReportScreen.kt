package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.FocusSessionEntity
import com.example.data.mock.InsightIconType
import com.example.data.mock.WeeklyInsight
import com.example.ui.components.DailyChartBar
import com.example.ui.components.FocusTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.FocusDanger
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusWarningFlame
import com.example.ui.theme.LocalFocusGlassColors
import com.example.util.formatHoursMinutes

@Composable
fun ReportScreen(
    selectedWeekOffset: Int,
    weeklySessions: List<FocusSessionEntity>,
    insights: List<WeeklyInsight>,
    onSelectWeekOffset: (Int) -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val glass = LocalFocusGlassColors.current
    var weekMenuExpanded by remember { mutableStateOf(false) }

    val hoursShort = stringResource(R.string.hours_short)
    val minutesShort = stringResource(R.string.minutes_short)
    val dayLabels = listOf(
        stringResource(R.string.day_sun),
        stringResource(R.string.day_mon),
        stringResource(R.string.day_tue),
        stringResource(R.string.day_wed),
        stringResource(R.string.day_thu),
        stringResource(R.string.day_fri),
        stringResource(R.string.day_sat)
    )

    val chartData = remember(weeklySessions, dayLabels) {
        (0..6).map { dayIdx ->
            val daySessions = weeklySessions.filter { it.dayIndex == dayIdx }
            DailyChartBar(
                dayLabel = dayLabels[dayIdx],
                focusMinutes = daySessions.sumOf { it.focusMinutes },
                wastedMinutes = daySessions.sumOf { it.wastedMinutes }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp)
                .padding(bottomContentPadding)
        ) {
            FocusTopBar(
                trailingContent = {
                    Box {
                        GlassCard(
                            cornerRadius = 50.dp,
                            elevated = true,
                            onClick = { weekMenuExpanded = true },
                            modifier = Modifier.testTag("report_week_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        if (selectedWeekOffset == 0) R.string.this_week else R.string.last_week
                                    ),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = glass.textPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = glass.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = weekMenuExpanded,
                            onDismissRequest = { weekMenuExpanded = false },
                            modifier = Modifier.background(
                                if (glass.isDark) Color(0xFF102523) else Color.White
                            )
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.this_week), color = glass.textPrimary) },
                                onClick = {
                                    weekMenuExpanded = false
                                    onSelectWeekOffset(0)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.last_week), color = glass.textPrimary) },
                                onClick = {
                                    weekMenuExpanded = false
                                    onSelectWeekOffset(-1)
                                }
                            )
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.your_focus_report),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = glass.textPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.focus_vs_wasted),
                    style = MaterialTheme.typography.bodySmall,
                    color = glass.textMuted
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(FocusMint)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.legend_focus),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textPrimary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(glass.chartWastedTop)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.legend_wasted),
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Custom Canvas Weekly Bar Chart Card
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_bar_chart_card"),
                cornerRadius = 24.dp,
                elevated = true
            ) {
                WeeklyBarChart(
                    data = chartData,
                    focusLegendLabel = stringResource(R.string.legend_focus),
                    wastedLegendLabel = stringResource(R.string.legend_wasted),
                    formatDuration = { mins -> formatHoursMinutes(mins, hoursShort, minutesShort) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // AI Insights Section
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = FocusMint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ai_insights),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = glass.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                insights.forEach { insight ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val (iconVec, iconTint) = when (insight.iconType) {
                                InsightIconType.TARGET -> Icons.Outlined.TrackChanges to FocusDanger
                                InsightIconType.CHART -> Icons.Outlined.BarChart to FocusMint
                                InsightIconType.BOLT -> Icons.Rounded.Bolt to FocusWarningFlame
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(iconTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconVec,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = stringResource(insight.messageRes),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                                color = glass.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
