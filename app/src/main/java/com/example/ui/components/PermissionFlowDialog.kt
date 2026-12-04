package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.ui.theme.FocusDanger
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusWarningFlame
import com.example.ui.theme.LocalFocusGlassColors
import com.example.util.CrashReporter
import com.example.util.PermissionHelper
import com.example.util.PermissionStatusSnapshot

@Composable
fun PermissionFlowDialog(
    notificationDenialCount: Int,
    onNotificationDenied: () -> Unit,
    requireMandatoryBeforeStart: Boolean = false,
    onDismiss: () -> Unit,
    onAllRequiredGrantedAndContinue: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalFocusGlassColors.current

    var snapshot by remember { mutableStateOf(PermissionHelper.getStatusSnapshot(context)) }
    var activeStep by remember { mutableIntStateOf(firstMissingStep(snapshot)) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onNotificationDenied()
        }
        val updated = PermissionHelper.getStatusSnapshot(context)
        snapshot = updated
        activeStep = firstMissingStep(updated)
    }

    // Re-check all 4 permissions on every ON_RESUME and auto-advance to next missing one
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val updated = PermissionHelper.getStatusSnapshot(context)
                snapshot = updated
                activeStep = firstMissingStep(updated)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(snapshot.allRequiredGranted, requireMandatoryBeforeStart) {
        if (requireMandatoryBeforeStart && snapshot.allRequiredGranted && onAllRequiredGrantedAndContinue != null) {
            // Let user see green checkmarks or tap Continue; keep auto-advance to recommended steps
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .testTag("permission_flow_dialog"),
            cornerRadius = 26.dp,
            tintColor = if (glass.isDark) Color(0xFF0A1B19).copy(alpha = 0.96f) else Color(0xFFF3FAF8),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.permissions_dialog_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = glass.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close_desc),
                            tint = glass.textMuted
                        )
                    }
                }

                Text(
                    text = stringResource(
                        if (requireMandatoryBeforeStart && !snapshot.allRequiredGranted) {
                            R.string.permissions_required_banner
                        } else {
                            R.string.permissions_dialog_subtitle
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = if (requireMandatoryBeforeStart && !snapshot.allRequiredGranted) {
                        FocusWarningFlame
                    } else {
                        glass.textMuted
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Step 1: Display over other apps (Required)
                PermissionStepCard(
                    stepNumber = 1,
                    icon = Icons.Outlined.Layers,
                    title = stringResource(R.string.perm_step_overlay_title),
                    description = stringResource(R.string.perm_step_overlay_desc),
                    isRequired = true,
                    isGranted = snapshot.overlayGranted,
                    isExpanded = activeStep == 0,
                    onClick = { activeStep = 0 },
                    actionContent = {
                        FocusPrimaryButton(
                            text = stringResource(R.string.perm_grant_button),
                            onClick = {
                                launchIntentSafely(context, PermissionHelper.overlaySettingsIntent(context))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perm_grant_overlay_button")
                        )
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Step 2: Accessibility Service (Required + Prominent Disclosure + Android 13+ Help)
                PermissionStepCard(
                    stepNumber = 2,
                    icon = Icons.Outlined.AccessibilityNew,
                    title = stringResource(R.string.perm_step_accessibility_title),
                    description = stringResource(R.string.perm_step_accessibility_desc),
                    isRequired = true,
                    isGranted = snapshot.accessibilityGranted,
                    isExpanded = activeStep == 1,
                    onClick = { activeStep = 1 },
                    actionContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                GlassCard(
                                    cornerRadius = 14.dp,
                                    tintColor = FocusWarningFlame.copy(alpha = 0.12f),
                                    borderColor = FocusWarningFlame.copy(alpha = 0.35f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = stringResource(R.string.restricted_settings_title),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = FocusWarningFlame
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(R.string.restricted_settings_body),
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                            color = glass.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        TextButton(
                                            onClick = {
                                                launchIntentSafely(
                                                    context,
                                                    PermissionHelper.appDetailsSettingsIntent(context)
                                                )
                                            },
                                            modifier = Modifier.testTag("perm_open_app_info_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.open_app_info),
                                                color = FocusMint,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            FocusPrimaryButton(
                                text = stringResource(R.string.perm_grant_button),
                                onClick = { showAccessibilityDisclosure = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("perm_grant_accessibility_button")
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Step 3: Notifications (Recommended, Android 13+)
                PermissionStepCard(
                    stepNumber = 3,
                    icon = Icons.Outlined.NotificationsActive,
                    title = stringResource(R.string.perm_step_notifications_title),
                    description = stringResource(R.string.perm_step_notifications_desc),
                    isRequired = false,
                    isGranted = snapshot.notificationsGranted,
                    isExpanded = activeStep == 2,
                    onClick = { activeStep = 2 },
                    actionContent = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (notificationDenialCount >= 2) {
                                Text(
                                    text = stringResource(R.string.perm_notifications_denied_twice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FocusWarningFlame
                                )
                                FocusPrimaryButton(
                                    text = stringResource(R.string.perm_open_settings_button),
                                    onClick = {
                                        launchIntentSafely(
                                            context,
                                            PermissionHelper.notificationSettingsIntent(context)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                FocusPrimaryButton(
                                    text = stringResource(R.string.perm_grant_button),
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("perm_grant_notifications_button")
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Step 4: Ignore Battery Optimisation (Recommended)
                PermissionStepCard(
                    stepNumber = 4,
                    icon = Icons.Outlined.BatterySaver,
                    title = stringResource(R.string.perm_step_battery_title),
                    description = stringResource(R.string.perm_step_battery_desc),
                    isRequired = false,
                    isGranted = snapshot.batteryOptimizationIgnored,
                    isExpanded = activeStep == 3,
                    onClick = { activeStep = 3 },
                    actionContent = {
                        FocusPrimaryButton(
                            text = stringResource(R.string.perm_grant_button),
                            onClick = {
                                launchIntentSafely(context, PermissionHelper.batteryOptimizationIntent(context))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("perm_grant_battery_button")
                        )
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = stringResource(R.string.perm_skip_for_now),
                            color = glass.textMuted
                        )
                    }

                    if (onAllRequiredGrantedAndContinue != null && snapshot.allRequiredGranted) {
                        FocusPrimaryButton(
                            text = stringResource(R.string.perm_continue_button),
                            onClick = onAllRequiredGrantedAndContinue,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                }
            }
        }
    }

    // Prominent Disclosure Dialog before opening Accessibility Settings
    if (showAccessibilityDisclosure) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosure = false },
            containerColor = if (glass.isDark) Color(0xFF0E211F) else Color(0xFFF3FAF8),
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AccessibilityNew,
                    contentDescription = null,
                    tint = FocusMint,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.accessibility_disclosure_title),
                    color = glass.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.accessibility_disclosure_body),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = glass.textPrimary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccessibilityDisclosure = false
                        launchIntentSafely(context, PermissionHelper.accessibilitySettingsIntent())
                    },
                    modifier = Modifier.testTag("accessibility_disclosure_agree_button")
                ) {
                    Text(
                        text = stringResource(R.string.accessibility_disclosure_agree),
                        color = FocusMint,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAccessibilityDisclosure = false },
                    modifier = Modifier.testTag("accessibility_disclosure_not_now_button")
                ) {
                    Text(
                        text = stringResource(R.string.accessibility_disclosure_not_now),
                        color = glass.textMuted
                    )
                }
            }
        )
    }
}

@Composable
fun PermissionLostSafetyNetDialog(
    onReEnableClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (glass.isDark) Color(0xFF1F1212) else Color(0xFFFDECEC),
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = FocusDanger,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.safety_net_title),
                color = glass.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = stringResource(R.string.safety_net_body),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = glass.textPrimary
            )
        },
        confirmButton = {
            TextButton(onClick = onReEnableClick) {
                Text(
                    text = stringResource(R.string.safety_net_reenable),
                    color = FocusMint,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.perm_skip_for_now),
                    color = glass.textMuted
                )
            }
        }
    )
}

@Composable
private fun PermissionStepCard(
    stepNumber: Int,
    icon: ImageVector,
    title: String,
    description: String,
    isRequired: Boolean,
    isGranted: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit,
    actionContent: @Composable () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    val borderColor = when {
        isGranted -> FocusMint.copy(alpha = 0.45f)
        isExpanded -> glass.mintTintBorder
        else -> null
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        cornerRadius = 18.dp,
        tintColor = if (isExpanded && !isGranted) glass.glassFillElevated else glass.glassFill,
        borderColor = borderColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGranted) FocusMint.copy(alpha = 0.16f) else glass.glassFillElevated
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isGranted) FocusMint else glass.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$stepNumber. $title",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = glass.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                if (isRequired) R.string.perm_badge_required else R.string.perm_badge_recommended
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                            color = if (isRequired) FocusWarningFlame else glass.textMuted
                        )
                        Text(text = "•", color = glass.textMuted, fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (isGranted) FocusMint else FocusDanger,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (isGranted) R.string.perm_status_granted else R.string.perm_status_missing
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isGranted) FocusMint else FocusDanger
                            )
                        }
                    }
                }
            }

            if (isExpanded && !isGranted) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = glass.textMuted
                )
                Spacer(modifier = Modifier.height(12.dp))
                actionContent()
            }
        }
    }
}

private fun firstMissingStep(snapshot: PermissionStatusSnapshot): Int {
    return when {
        !snapshot.overlayGranted -> 0
        !snapshot.accessibilityGranted -> 1
        !snapshot.notificationsGranted -> 2
        !snapshot.batteryOptimizationIgnored -> 3
        else -> -1
    }
}

private fun launchIntentSafely(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (t: Throwable) {
        CrashReporter.logNonFatal(context, "Failed opening permission settings intent: ${intent.action}", t)
        runCatching {
            context.startActivity(PermissionHelper.appDetailsSettingsIntent(context))
        }
    }
}
