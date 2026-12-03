package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusMintDeep
import com.example.ui.theme.LocalFocusGlassColors

data class DailyChartBar(
    val dayLabel: String,
    val focusMinutes: Int,
    val wastedMinutes: Int
)

@Composable
fun WeeklyBarChart(
    data: List<DailyChartBar>,
    focusLegendLabel: String,
    wastedLegendLabel: String,
    formatDuration: (Int) -> String,
    modifier: Modifier = Modifier
) {
    val glass = LocalFocusGlassColors.current
    var selectedIndex by remember(data) { mutableIntStateOf(-1) }
    val animFraction by animateFloatAsState(
        targetValue = if (data.isNotEmpty()) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "barChartAnim"
    )

    val maxMinutes = 240f // 4h Y-axis scale matching reference design
    val yLabels = listOf("4h", "3h", "2h", "1h", "0")

    Column(modifier = modifier.fillMaxWidth()) {
        // Optional tap tooltip for selected day
        AnimatedVisibility(
            visible = selectedIndex in data.indices,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200))
        ) {
            if (selectedIndex in data.indices) {
                val item = data[selectedIndex]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glass.glassFillElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.dayLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = glass.textPrimary
                        )
                        Text(
                            text = "$focusLegendLabel: ${formatDuration(item.focusMinutes)}  •  $wastedLegendLabel: ${formatDuration(item.wastedMinutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = FocusMint
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis hour labels
            Column(
                modifier = Modifier
                    .height(152.dp)
                    .padding(end = 10.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = glass.textMuted
                    )
                }
            }

            // Canvas bars + gridlines
            Column(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .pointerInput(data) {
                            detectTapGestures { offset ->
                                if (data.isNotEmpty()) {
                                    val colWidth = size.width / data.size.toFloat()
                                    val tapped = (offset.x / colWidth).toInt().coerceIn(0, data.lastIndex)
                                    selectedIndex = if (selectedIndex == tapped) -1 else tapped
                                }
                            }
                        }
                ) {
                    val gridColor = if (glass.isDark) {
                        Color.White.copy(alpha = 0.09f)
                    } else {
                        FocusMintDeep.copy(alpha = 0.12f)
                    }
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    val topPad = 6.dp.toPx()
                    val chartHeight = size.height - topPad

                    // 5 horizontal guide lines (4h, 3h, 2h, 1h, 0)
                    for (i in 0..4) {
                        val y = topPad + (chartHeight / 4f) * i
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (i < 4) dashEffect else null
                        )
                    }

                    if (data.isEmpty()) return@Canvas

                    val groupWidth = size.width / data.size.toFloat()
                    val barWidth = (groupWidth * 0.27f).coerceAtMost(13.dp.toPx())
                    val innerGap = 3.dp.toPx()
                    val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                    data.forEachIndexed { index, item ->
                        val groupCenter = groupWidth * index + groupWidth / 2f

                        // Focus Bar (left of pair)
                        val focusRatio = (item.focusMinutes / maxMinutes).coerceIn(0f, 1f) * animFraction
                        val focusHeight = (chartHeight * focusRatio).coerceAtLeast(4.dp.toPx())
                        val focusLeft = groupCenter - barWidth - innerGap / 2f
                        val focusTop = size.height - focusHeight

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF5AF5CE),
                                    FocusMint,
                                    FocusMintDeep
                                ),
                                startY = focusTop,
                                endY = size.height
                            ),
                            topLeft = Offset(focusLeft, focusTop),
                            size = Size(barWidth, focusHeight),
                            cornerRadius = radius
                        )

                        // Wasted Bar (right of pair)
                        val wastedRatio = (item.wastedMinutes / maxMinutes).coerceIn(0f, 1f) * animFraction
                        val wastedHeight = (chartHeight * wastedRatio).coerceAtLeast(4.dp.toPx())
                        val wastedLeft = groupCenter + innerGap / 2f
                        val wastedTop = size.height - wastedHeight

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    glass.chartWastedTop,
                                    glass.chartWastedBottom
                                ),
                                startY = wastedTop,
                                endY = size.height
                            ),
                            topLeft = Offset(wastedLeft, wastedTop),
                            size = Size(barWidth, wastedHeight),
                            cornerRadius = radius
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // X-axis Day labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    data.forEachIndexed { index, item ->
                        Text(
                            text = item.dayLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (selectedIndex == index) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (selectedIndex == index) FocusMint else glass.textMuted
                        )
                    }
                }
            }
        }
    }
}
