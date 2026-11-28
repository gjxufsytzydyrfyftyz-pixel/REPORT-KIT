package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormatUtils
import com.example.data.SaveDestinationMode
import com.example.data.StaticSplashStyle
import com.example.ui.MainUiState
import com.example.ui.components.ConfirmWipeAllDialog
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onToggleSplashAnimation: (Boolean) -> Unit,
    onSelectStaticSplashStyle: (StaticSplashStyle) -> Unit,
    onPreviewSplash: () -> Unit,
    onDefaultReporterChange: (String) -> Unit,
    onDefaultTimerHoursChange: (Int) -> Unit,
    onToggleDeleteSourceAfterExport: (Boolean) -> Unit,
    onSelectSaveDestinationMode: (SaveDestinationMode) -> Unit,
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar: "Settings"
        item {
            Text(
                text = "Settings",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = PureWhite,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        // Card 1: Auto-Delete Timer (1h, 6h, 12h, 1d, 3d segmented pill bar)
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
                    Text(
                        text = "Auto-Delete Timer",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(1, 6, 12, 24, 72).forEach { hours ->
                                val selected = settings.defaultTimerHours == hours
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) PureWhite else Color.Transparent)
                                        .clickable { onDefaultTimerHoursChange(hours) }
                                        .testTag("settings_timer_chip_${hours}h"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = FormatUtils.formatTimerHours(hours),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) AmoledBlack else MutedGray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Splash Animation Toggle
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Splash Animation",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            text = if (settings.splashAnimationEnabled) "3s Monkey animation" else "Static splash screen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                    }
                    Switch(
                        checked = settings.splashAnimationEnabled,
                        onCheckedChange = onToggleSplashAnimation,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AmoledBlack,
                            checkedTrackColor = PureWhite,
                            uncheckedThumbColor = MutedGray,
                            uncheckedTrackColor = SurfaceHighest,
                            uncheckedBorderColor = BorderSubtle
                        ),
                        modifier = Modifier.testTag("splash_animation_toggle")
                    )
                }
            }
        }

        // Card 3: Static Splash Style (Shown when Splash Animation is OFF)
        item {
            AnimatedVisibility(visible = !settings.splashAnimationEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.testTag("static_splash_style_section")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Static Splash Style",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val isMonkeyLogo = settings.staticSplashStyle == StaticSplashStyle.MONKEY_LOGO
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isMonkeyLogo) PureWhite else Color.Transparent)
                                        .clickable { onSelectStaticSplashStyle(StaticSplashStyle.MONKEY_LOGO) }
                                        .testTag("static_style_monkey_logo"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Monkey Logo",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isMonkeyLogo) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMonkeyLogo) AmoledBlack else MutedGray,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                val isMadeBy = settings.staticSplashStyle == StaticSplashStyle.MADE_BY_MONKEY
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isMadeBy) PureWhite else Color.Transparent)
                                        .clickable { onSelectStaticSplashStyle(StaticSplashStyle.MADE_BY_MONKEY) }
                                        .testTag("static_style_made_by_monkey"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Made by Monkey",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isMadeBy) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMadeBy) AmoledBlack else MutedGray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 4: Storage & Privacy Warning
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
                    Text(
                        text = "Storage & Privacy Warning",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )

                    Button(
                        onClick = onReopenWarning,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SurfaceHighest,
                            contentColor = SoftWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reopen_warning_button")
                    ) {
                        Text(
                            text = "View offline/sandbox warning again",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Compact Utilities: Default Reporter Name, Source Cleanup, Splash Preview & Wipe All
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
                    Text(
                        text = "Defaults & Sandbox",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite
                    )

                    Text(
                        text = "Save Destination",
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SaveDestinationMode.entries.forEach { mode ->
                                val selected = settings.saveDestinationMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) PureWhite else Color.Transparent)
                                        .clickable { onSelectSaveDestinationMode(mode) }
                                        .testTag("settings_save_mode_${mode.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) AmoledBlack else MutedGray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = settings.defaultReporterId,
                        onValueChange = onDefaultReporterChange,
                        placeholder = { Text("Default My Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = SurfaceElevated,
                            unfocusedContainerColor = SurfaceElevated,
                            focusedPlaceholderColor = MutedGray,
                            unfocusedPlaceholderColor = MutedGray,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reporter_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delete Source After Export",
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "Frees 1 GB sandbox space automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                        Switch(
                            checked = settings.deleteSourceAfterExport,
                            onCheckedChange = onToggleDeleteSourceAfterExport,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = PureWhite,
                                uncheckedThumbColor = MutedGray,
                                uncheckedTrackColor = SurfaceHighest,
                                uncheckedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.testTag("delete_source_after_export_toggle")
                        )
                    }

                    OutlinedButton(
                        onClick = onPreviewSplash,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("preview_splash_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preview Splash Screen", color = PureWhite)
                    }

                    OutlinedButton(
                        onClick = { showWipeConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wipe_all_media_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wipe All App Media Now", color = CrimsonAlert, fontWeight = FontWeight.Bold)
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
