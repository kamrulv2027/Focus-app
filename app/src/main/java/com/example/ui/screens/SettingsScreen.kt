package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.CrashReportActivity
import com.example.R
import com.example.data.local.UserPreferencesState
import com.example.ui.components.FocusTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.FocusMint
import com.example.ui.theme.FocusOnMint
import com.example.ui.theme.FocusWarningFlame
import com.example.ui.theme.LocalFocusGlassColors
import com.example.ui.theme.ThemeMode
import com.example.util.CrashReporter
import com.example.util.PermissionHelper

@Composable
fun SettingsScreen(
    preferences: UserPreferencesState,
    onLanguageSelected: (String) -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onStrictModeChanged: (Boolean) -> Unit,
    onAiSourceSelected: (String) -> Unit,
    onOpenMonitoredApps: () -> Unit,
    onOpenPermissions: () -> Unit,
    bottomContentPadding: PaddingValues = PaddingValues(bottom = 96.dp)
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalFocusGlassColors.current

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAiSourceDialog by remember { mutableStateOf(false) }
    var permissionSnapshot by remember { mutableStateOf(PermissionHelper.getStatusSnapshot(context)) }
    var hasCrashReport by remember { mutableStateOf(CrashReporter.hasCrashReport(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionSnapshot = PermissionHelper.getStatusSnapshot(context)
                hasCrashReport = CrashReporter.hasCrashReport(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val languageDisplay = if (preferences.languageCode == "bn") {
        stringResource(R.string.language_bengali)
    } else {
        stringResource(R.string.language_english)
    }

    val monitoredSummary = stringResource(R.string.apps_selected_summary, preferences.monitoredPackages.size)

    val permissionsSummary = if (permissionSnapshot.allGranted) {
        stringResource(R.string.permissions_summary_all)
    } else {
        stringResource(R.string.permissions_summary_count, permissionSnapshot.grantedCount, 4)
    }

    val aiSourceDisplay = when (preferences.aiSource) {
        "gemini" -> stringResource(R.string.ai_source_gemini)
        "claude" -> stringResource(R.string.ai_source_claude)
        else -> stringResource(R.string.ai_source_builtin)
    }

    val themeDisplay = when (preferences.themeMode) {
        ThemeMode.AUTO -> stringResource(R.string.theme_auto)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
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
            FocusTopBar()

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                color = glass.textPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                elevated = true
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsChevronRow(
                        icon = Icons.Outlined.Language,
                        title = stringResource(R.string.language_label),
                        valueText = languageDisplay,
                        onClick = { showLanguageDialog = true },
                        modifier = Modifier.testTag("settings_language_row")
                    )

                    SettingsDivider()

                    SettingsChevronRow(
                        icon = Icons.Outlined.GridView,
                        title = stringResource(R.string.monitored_apps_label),
                        valueText = monitoredSummary,
                        onClick = onOpenMonitoredApps,
                        modifier = Modifier.testTag("settings_monitored_apps_row")
                    )

                    SettingsDivider()

                    SettingsChevronRow(
                        icon = Icons.Outlined.Security,
                        title = stringResource(R.string.permissions_title),
                        valueText = permissionsSummary,
                        valueColor = if (permissionSnapshot.allRequiredGranted) FocusMint else FocusWarningFlame,
                        onClick = onOpenPermissions,
                        modifier = Modifier.testTag("settings_permissions_row")
                    )

                    SettingsDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onStrictModeChanged(!preferences.strictMode) }
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .testTag("settings_strict_mode_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = glass.textMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.strict_mode_label),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = glass.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.strict_mode_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.textMuted
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Switch(
                            checked = preferences.strictMode,
                            onCheckedChange = onStrictModeChanged,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FocusOnMint,
                                checkedTrackColor = FocusMint,
                                uncheckedThumbColor = glass.textMuted,
                                uncheckedTrackColor = glass.glassFill
                            ),
                            modifier = Modifier.testTag("settings_strict_mode_switch")
                        )
                    }

                    SettingsDivider()

                    SettingsChevronRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = stringResource(R.string.ai_source_label),
                        valueText = aiSourceDisplay,
                        onClick = { showAiSourceDialog = true },
                        modifier = Modifier.testTag("settings_ai_source_row")
                    )

                    SettingsDivider()

                    SettingsChevronRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.theme_label),
                        valueText = themeDisplay,
                        onClick = { showThemeDialog = true },
                        modifier = Modifier.testTag("settings_theme_row")
                    )

                    if (hasCrashReport) {
                        SettingsDivider()

                        SettingsChevronRow(
                            icon = Icons.Outlined.BugReport,
                            title = stringResource(R.string.last_crash_report_label),
                            valueText = stringResource(R.string.last_crash_report_view),
                            valueColor = FocusWarningFlame,
                            onClick = {
                                val intent = Intent(context, CrashReportActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    putExtra(CrashReportActivity.EXTRA_FROM_CRASH, false)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.testTag("settings_last_crash_row")
                        )
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        val options = listOf(
            "en" to stringResource(R.string.language_english),
            "bn" to stringResource(R.string.language_bengali)
        )
        GlassRadioDialog(
            title = stringResource(R.string.select_language_title),
            options = options,
            selectedKey = preferences.languageCode,
            onSelect = {
                onLanguageSelected(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showThemeDialog) {
        val options = listOf(
            ThemeMode.AUTO.name to stringResource(R.string.theme_auto),
            ThemeMode.LIGHT.name to stringResource(R.string.theme_light),
            ThemeMode.DARK.name to stringResource(R.string.theme_dark)
        )
        GlassRadioDialog(
            title = stringResource(R.string.select_theme_title),
            options = options,
            selectedKey = preferences.themeMode.name,
            onSelect = {
                onThemeModeSelected(ThemeMode.valueOf(it))
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showAiSourceDialog) {
        val options = listOf(
            "builtin" to stringResource(R.string.ai_source_builtin),
            "gemini" to stringResource(R.string.ai_source_gemini),
            "claude" to stringResource(R.string.ai_source_claude)
        )
        GlassRadioDialog(
            title = stringResource(R.string.select_ai_source_title),
            options = options,
            selectedKey = preferences.aiSource,
            onSelect = {
                onAiSourceSelected(it)
                showAiSourceDialog = false
            },
            onDismiss = { showAiSourceDialog = false }
        )
    }
}

@Composable
private fun SettingsChevronRow(
    icon: ImageVector,
    title: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    val glass = LocalFocusGlassColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = glass.textMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = glass.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor ?: glass.textMuted
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = glass.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsDivider() {
    val glass = LocalFocusGlassColors.current
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 1.dp,
        color = glass.glassBorder.copy(alpha = 0.55f)
    )
}

@Composable
private fun GlassRadioDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalFocusGlassColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (glass.isDark) Color(0xFF0E211F) else Color(0xFFF3FAF8),
        title = {
            Text(text = title, color = glass.textPrimary)
        },
        text = {
            Column {
                options.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(key) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = key == selectedKey,
                            onClick = { onSelect(key) },
                            colors = RadioButtonDefaults.colors(selectedColor = FocusMint)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = glass.textPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_action), color = FocusMint)
            }
        }
    )
}
