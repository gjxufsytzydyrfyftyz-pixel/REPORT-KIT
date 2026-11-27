package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FormatUtils
import com.example.data.StaticSplashStyle
import com.example.ui.MainUiState
import com.example.ui.components.ConfirmWipeAllDialog
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onToggleSplashAnimation: (Boolean) -> Unit,
    onSelectStaticSplashStyle: (StaticSplashStyle) -> Unit,
    onPreviewSplash: () -> Unit,
    onDefaultReporterChange: (String) -> Unit,
    onDefaultTimerHoursChange: (Int) -> Unit,
    onToggleDeleteSourceAfterExport: (Boolean) -> Unit,
    onReopenWarning: () -> Unit,
    onWipeAllMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    var showWipeConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Defaults
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Profile", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedTextField(
                        value = settings.defaultReporterId,
                        onValueChange = onDefaultReporterChange,
                        label = { Text("Default My Name / ID") },
                        placeholder = { Text("e.g. RektNinja#1337") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = BorderSubtle,
                            focusedLabelColor = CyanAccent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reporter_input")
                    )
                }
            }
        }

        // Splash Screen & Startup Settings
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Startup & Splash", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Splash Animation", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = if (settings.splashAnimationEnabled) {
                                    "ON — ~3s animated Monkey Group reveal on #000000"
                                } else {
                                    "OFF — Static splash screen on launch"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = settings.splashAnimationEnabled,
                            onCheckedChange = onToggleSplashAnimation,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = CyanAccent
                            ),
                            modifier = Modifier.testTag("splash_animation_toggle")
                        )
                    }

                    AnimatedVisibility(visible = !settings.splashAnimationEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("static_splash_style_section"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Static Splash Style",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanAccent
                            )

                            StaticSplashOptionRow(
                                title = "Monkey Logo",
                                subtitle = "Static Monkey Group logo on #000000",
                                selected = settings.staticSplashStyle == StaticSplashStyle.MONKEY_LOGO,
                                onClick = { onSelectStaticSplashStyle(StaticSplashStyle.MONKEY_LOGO) },
                                tag = "static_style_monkey_logo"
                            )

                            StaticSplashOptionRow(
                                title = "Made by Monkey",
                                subtitle = "Minimal text-only screen reading \"Made by Monkey\" on #000000",
                                selected = settings.staticSplashStyle == StaticSplashStyle.MADE_BY_MONKEY,
                                onClick = { onSelectStaticSplashStyle(StaticSplashStyle.MADE_BY_MONKEY) },
                                tag = "static_style_made_by_monkey"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPreviewSplash,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("preview_splash_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preview Splash Screen", color = TextPrimary)
                    }
                }
            }
        }

        // Storage Guard & Auto-Delete Timer
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Text("Storage Guard (1.00 GB Cap)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Default Auto-Delete Timer", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = FormatUtils.formatTimerHours(settings.defaultTimerHours),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = CyanAccent,
                            modifier = Modifier.testTag("settings_timer_value")
                        )
                    }

                    Slider(
                        value = settings.defaultTimerHours.toFloat(),
                        onValueChange = { onDefaultTimerHoursChange(it.roundToInt().coerceIn(1, 72)) },
                        valueRange = 1f..72f,
                        colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent),
                        modifier = Modifier.testTag("settings_timer_slider")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1, 6, 12, 24, 48, 72).forEach { hours ->
                            FilterChip(
                                selected = settings.defaultTimerHours == hours,
                                onClick = { onDefaultTimerHoursChange(hours) },
                                label = {
                                    Text(
                                        text = FormatUtils.formatTimerHours(hours),
                                        fontFamily = JetBrainsMonoFamily
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent,
                                    selectedLabelColor = AmoledBlack,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("settings_timer_chip_${hours}h")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Delete Imported Source After Export", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Saves sandbox space by removing original import once edited clip saves.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = settings.deleteSourceAfterExport,
                            onCheckedChange = onToggleDeleteSourceAfterExport,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = CyanAccent
                            ),
                            modifier = Modifier.testTag("delete_source_after_export_toggle")
                        )
                    }

                    OutlinedButton(
                        onClick = onReopenWarning,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reopen_warning_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reopen Offline & Auto-Delete Notice", color = TextPrimary)
                    }

                    Button(
                        onClick = { showWipeConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("wipe_all_media_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAlert,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wipe All App Media Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Offline Privacy Audit Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(22.dp))
                    Column {
                        Text("Privacy & Zero-Permission Audit", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = "100% Offline • Internet Permission: None • Storage Permission: None • Cloud Backup: Disabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "ReportKit by Monkey Group",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }

    if (showWipeConfirm) {
        ConfirmWipeAllDialog(
            itemCount = uiState.mediaItems.size + uiState.bundles.size,
            usedBytes = uiState.usedBytes,
            onConfirmWipe = {
                showWipeConfirm = false
                onWipeAllMedia()
            },
            onDismiss = { showWipeConfirm = false }
        )
    }
}

@Composable
private fun StaticSplashOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CyanContainer.copy(alpha = 0.45f) else SurfaceElevated,
        border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = CyanAccent,
                    unselectedColor = TextMuted
                )
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
    }
}
