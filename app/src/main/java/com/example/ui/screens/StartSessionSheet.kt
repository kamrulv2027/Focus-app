package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.R
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusOnMint
import com.example.ui.theme.LocalFocusGlassColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartSessionSheet(
    subjects: List<String>,
    onAddSubject: (String) -> Unit,
    onDismiss: () -> Unit,
    onStartSession: (subject: String, durationMinutes: Int) -> Unit
) {
    val glass = LocalFocusGlassColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedSubject by remember(subjects) {
        mutableStateOf(subjects.firstOrNull() ?: "Physics")
    }
    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var newSubjectInput by remember { mutableStateOf("") }

    var selectedMinutes by remember { mutableIntStateOf(60) }
    var isCustomSelected by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }
    var customMinutesSlider by remember { mutableIntStateOf(45) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (glass.isDark) Color(0xFF0A1B19) else Color(0xFFF3FAF8),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(glass.textMuted.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.start_focus_session),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = glass.textPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("sheet_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close_desc),
                        tint = glass.textMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Subject Section
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = FocusMint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.subject_label),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = glass.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxWidth()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_dropdown_trigger"),
                    cornerRadius = 16.dp,
                    onClick = { subjectMenuExpanded = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = localizedSubjectLabel(selectedSubject),
                            style = MaterialTheme.typography.bodyLarge,
                            color = glass.textPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = glass.textMuted
                        )
                    }
                }

                DropdownMenu(
                    expanded = subjectMenuExpanded,
                    onDismissRequest = { subjectMenuExpanded = false },
                    modifier = Modifier.background(
                        if (glass.isDark) Color(0xFF102523) else Color.White
                    )
                ) {
                    subjects.forEach { subject ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = localizedSubjectLabel(subject),
                                    color = glass.textPrimary
                                )
                            },
                            onClick = {
                                selectedSubject = subject
                                subjectMenuExpanded = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = FocusMint
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.add_new_subject),
                                color = FocusMint,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        onClick = {
                            subjectMenuExpanded = false
                            showAddSubjectDialog = true
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Duration Section
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = FocusMint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.duration_label),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = glass.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DurationChip(
                    label = stringResource(R.string.duration_30m),
                    selected = !isCustomSelected && selectedMinutes == 30,
                    onClick = {
                        isCustomSelected = false
                        selectedMinutes = 30
                    },
                    modifier = Modifier.weight(1f).testTag("duration_chip_30m")
                )
                DurationChip(
                    label = stringResource(R.string.duration_1h),
                    selected = !isCustomSelected && selectedMinutes == 60,
                    onClick = {
                        isCustomSelected = false
                        selectedMinutes = 60
                    },
                    modifier = Modifier.weight(1f).testTag("duration_chip_1h")
                )
                DurationChip(
                    label = stringResource(R.string.duration_2h),
                    selected = !isCustomSelected && selectedMinutes == 120,
                    onClick = {
                        isCustomSelected = false
                        selectedMinutes = 120
                    },
                    modifier = Modifier.weight(1f).testTag("duration_chip_2h")
                )
                DurationChip(
                    label = if (isCustomSelected) "${selectedMinutes}m" else stringResource(R.string.custom_duration),
                    selected = isCustomSelected,
                    onClick = { showCustomDurationDialog = true },
                    modifier = Modifier.weight(1.15f).testTag("duration_chip_custom")
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            FocusPrimaryButton(
                text = stringResource(R.string.start_button),
                leadingIcon = Icons.Rounded.PlayArrow,
                onClick = { onStartSession(selectedSubject, selectedMinutes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_start_session_button")
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAddSubjectDialog) {
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            containerColor = if (glass.isDark) Color(0xFF0E211F) else Color(0xFFF3FAF8),
            title = {
                Text(
                    text = stringResource(R.string.add_new_subject),
                    color = glass.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = newSubjectInput,
                    onValueChange = { newSubjectInput = it },
                    placeholder = { Text(stringResource(R.string.new_subject_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FocusMint,
                        unfocusedBorderColor = glass.glassBorder,
                        focusedTextColor = glass.textPrimary,
                        unfocusedTextColor = glass.textPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = newSubjectInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddSubject(trimmed)
                            selectedSubject = trimmed
                        }
                        newSubjectInput = ""
                        showAddSubjectDialog = false
                    }
                ) {
                    Text(stringResource(R.string.add_action), color = FocusMint)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    newSubjectInput = ""
                    showAddSubjectDialog = false
                }) {
                    Text(stringResource(R.string.cancel_action), color = glass.textMuted)
                }
            }
        )
    }

    if (showCustomDurationDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDurationDialog = false },
            containerColor = if (glass.isDark) Color(0xFF0E211F) else Color(0xFFF3FAF8),
            title = {
                Text(
                    text = stringResource(R.string.custom_duration_title),
                    color = glass.textPrimary
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$customMinutesSlider ${stringResource(R.string.minutes_unit)}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = FocusMint
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = customMinutesSlider.toFloat(),
                        onValueChange = { customMinutesSlider = (it / 5f).roundToInt() * 5 },
                        valueRange = 10f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = FocusMint,
                            activeTrackColor = FocusMint
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedMinutes = customMinutesSlider.coerceAtLeast(5)
                        isCustomSelected = true
                        showCustomDurationDialog = false
                    }
                ) {
                    Text(stringResource(R.string.save_action), color = FocusMint)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDurationDialog = false }) {
                    Text(stringResource(R.string.cancel_action), color = glass.textMuted)
                }
            }
        )
    }
}

@Composable
private fun DurationChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalFocusGlassColors.current
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(if (selected) FocusMint else glass.glassFill, shape)
            .border(
                BorderStroke(1.dp, if (selected) FocusMint else glass.glassBorder),
                shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) FocusOnMint else glass.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
fun localizedSubjectLabel(subject: String): String {
    return when (subject.lowercase()) {
        "physics" -> stringResource(R.string.subject_physics)
        "math" -> stringResource(R.string.subject_math)
        "chemistry" -> stringResource(R.string.subject_chemistry)
        else -> subject
    }
}
