package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.FormatUtils
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest

@Composable
fun OfflineSandboxWarningModal(
    timerHours: Int,
    isFirstLaunch: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("offline_warning_modal"),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Offline sandbox warning",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isFirstLaunch) "Offline Sandbox Notice" else "Storage & Privacy Warning",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "100% Offline • 1.00 GB Cap • Auto-Delete (${FormatUtils.formatTimerHours(timerHours)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedGray
                        )
                    }
                }

                Text(
                    text = "ReportKit is 100% offline, uses a 1 GB local sandbox, and automatically deletes clips/bundles after the chosen timer (1h–3d). Export/share important proof externally before auto-deletion.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite
                )

                WarningBulletRow(
                    icon = Icons.Rounded.CloudOff,
                    title = "100% Offline • Zero Cloud Backup",
                    description = "Zero internet or storage permissions. Files never leave this device unless you share them."
                )

                WarningBulletRow(
                    icon = Icons.Rounded.SdStorage,
                    title = "Strict 1.00 GB Local Sandbox",
                    description = "Imported clips, edited videos, and captured screenshots stay inside a strict 1.00 GB local sandbox."
                )

                WarningBulletRow(
                    icon = Icons.Rounded.AutoDelete,
                    title = "Auto-Delete Timer (1h–3d)",
                    description = "Currently set to ${FormatUtils.formatTimerHours(timerHours)}. Expired files are permanently deleted."
                )

                WarningBulletRow(
                    icon = Icons.Rounded.Share,
                    title = "Export Before Auto-Deletion",
                    description = "Tap Save in the Editor or Share Bundle in Report before your proof timer expires."
                )

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("acknowledge_warning_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = AmoledBlack
                    )
                ) {
                    Text(
                        text = if (isFirstLaunch) "I Understand" else "Close",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WarningBulletRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
        }
    }
}

@Composable
fun SandboxFullDialog(
    usedBytes: Long,
    incomingBytes: Long,
    onPurgeOldest: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = PureWhite,
        textContentColor = MutedGray,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SdStorage,
                contentDescription = null,
                tint = PureWhite
            )
        },
        title = { Text("1.00 GB Sandbox Full") },
        text = {
            Text(
                "Adding ${FormatUtils.formatBytes(incomingBytes)} would exceed the 1.00 GB sandbox limit " +
                    "(using ${FormatUtils.formatBytes(usedBytes)}). Purge the oldest item or delete unused clips."
            )
        },
        confirmButton = {
            Button(
                onClick = onPurgeOldest,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = AmoledBlack
                ),
                modifier = Modifier.testTag("dialog_purge_oldest_button")
            ) {
                Text("Purge Oldest", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedGray)
            }
        }
    )
}

@Composable
fun ConfirmWipeAllDialog(
    itemCount: Int,
    usedBytes: Long,
    onConfirmWipe: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        titleContentColor = PureWhite,
        textContentColor = MutedGray,
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = CrimsonAlert
            )
        },
        title = { Text("Wipe All App Media?") },
        text = {
            Text(
                "This permanently deletes all $itemCount media items and report bundles " +
                    "(${FormatUtils.formatBytes(usedBytes)}) from the local sandbox. There is no cloud backup."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmWipe,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAlert,
                    contentColor = PureWhite
                ),
                modifier = Modifier.testTag("confirm_wipe_all_button")
            ) {
                Text("Wipe Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text("Cancel", color = MutedGray)
            }
        }
    )
}
