package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CompressionCalculator
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.SandboxMediaEntity
import com.example.ui.MainUiState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    uiState: MainUiState,
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit,
    onCreateDemoClip: (MediaKind) -> Unit,
    onPurgeOldest: () -> Unit,
    onOpenInEditor: (SandboxMediaEntity) -> Unit,
    onAttachToReport: (SandboxMediaEntity) -> Unit,
    onSaveToGallery: (SandboxMediaEntity) -> Unit,
    onShareItem: (SandboxMediaEntity) -> Unit,
    onDeleteItem: (SandboxMediaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedItem by remember { mutableStateOf<SandboxMediaEntity?>(null) }
    var showImportSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("vault_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar: "Vault" (left) + "+ Import" white pill button (right)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vault",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = PureWhite
                )

                Button(
                    onClick = { showImportSheet = true },
                    enabled = !uiState.isImporting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PureWhite,
                        contentColor = AmoledBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("vault_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Ongoing subtle warning indicators when storage approaches 1 GB or items near auto-delete
        if (uiState.isNearStorageLimit || uiState.expiringSoonCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("ongoing_warning_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Warning",
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            val parts = buildList {
                                if (uiState.isNearStorageLimit) add("Near 1.00 GB cap")
                                if (uiState.expiringSoonCount > 0) add("${uiState.expiringSoonCount} expiring <2h")
                            }
                            Text(
                                text = parts.joinToString(" • "),
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite
                            )
                            Text(
                                text = "Export important proof before auto-deletion.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                        if (uiState.isNearStorageLimit) {
                            TextButton(onClick = onPurgeOldest) {
                                Text("Purge", color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Live Storage Usage Card (#0D0D0D surface, #FFFFFF progress on #262626 track)
        item {
            val remainingBytes = (CompressionCalculator.SANDBOX_LIMIT_BYTES - uiState.usedBytes).coerceAtLeast(0L)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    fontFamily = SpaceGroteskFamily
                                )
                            ) {
                                append(FormatUtils.formatBytesCompact(uiState.usedBytes))
                            }
                            withStyle(
                                SpanStyle(
                                    color = MutedGray,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 14.sp
                                )
                            ) {
                                append(" / 1.00 GB Used")
                            }
                        },
                        modifier = Modifier.testTag("storage_usage_text")
                    )

                    LinearProgressIndicator(
                        progress = { uiState.usageFraction.coerceAtLeast(0.02f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .testTag("storage_usage_bar"),
                        color = PureWhite,
                        trackColor = BorderSubtle
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${FormatUtils.formatBytesCompact(remainingBytes)} left in sandbox",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedGray
                        )
                        Text(
                            text = "Timer: ${FormatUtils.formatTimerHours(uiState.settings.defaultTimerHours)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedGray
                        )
                    }
                }
            }
        }

        // File List or Empty State
        if (uiState.mediaItems.isEmpty()) {
            item {
                EmptyVaultCard(
                    onPickVideo = onPickVideo,
                    onPickScreenshot = onPickScreenshot,
                    onCreateDemoClip = onCreateDemoClip
                )
            }
        } else {
            items(uiState.mediaItems, key = { it.id }) { item ->
                VaultFileRow(
                    item = item,
                    nowMillis = uiState.nowMillis,
                    onClick = { inspectedItem = item }
                )
            }
        }
    }

    if (showImportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            containerColor = SurfaceCard,
            contentColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Import to 1 GB Sandbox", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                Text(
                    text = "Uses Android's zero-permission System Photo Picker. 100% offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )

                Button(
                    onClick = {
                        showImportSheet = false
                        onPickVideo()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_video_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack)
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Gameplay Video", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        showImportSheet = false
                        onPickScreenshot()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_screenshot_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Screenshot", color = PureWhite)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showImportSheet = false
                            onCreateDemoClip(MediaKind.VIDEO)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_demo_video_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text("Test Clip", color = MutedGray)
                    }
                    OutlinedButton(
                        onClick = {
                            showImportSheet = false
                            onCreateDemoClip(MediaKind.IMAGE)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_demo_shot_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text("Test Shot", color = MutedGray)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    inspectedItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            containerColor = SurfaceCard,
            contentColor = PureWhite
        ) {
            ProofActionSheet(
                item = item,
                nowMillis = uiState.nowMillis,
                onEdit = {
                    inspectedItem = null
                    onOpenInEditor(item)
                },
                onAttachToReport = {
                    inspectedItem = null
                    onAttachToReport(item)
                },
                onSaveToGallery = {
                    inspectedItem = null
                    onSaveToGallery(item)
                },
                onShare = {
                    inspectedItem = null
                    onShareItem(item)
                },
                onDelete = {
                    inspectedItem = null
                    onDeleteItem(item)
                }
            )
        }
    }
}

@Composable
private fun VaultFileRow(
    item: SandboxMediaEntity,
    nowMillis: Long,
    onClick: () -> Unit
) {
    val isVideo = item.mediaType == MediaKind.VIDEO.name
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("vault_item_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 62.dp, height = 42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(SurfaceHighest),
                contentAlignment = Alignment.Center
            ) {
                val thumbFile = item.thumbnailPath?.let { File(it) }
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Image,
                        contentDescription = null,
                        tint = MutedGray,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = FormatUtils.formatBytesCompact(item.sizeBytes),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = MutedGray
                )
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text(
                    text = "Deletes in ${FormatUtils.formatRemainingTime(item.expiresAtMillis, nowMillis)}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyVaultCard(
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit,
    onCreateDemoClip: (MediaKind) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(26.dp)
                )
            }

            Text(
                text = "No Proof in Sandbox",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Text(
                text = "Tap + Import to add clips or screenshots via the zero-permission System Photo Picker.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onPickVideo,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack)
                ) {
                    Text("Pick Video", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickScreenshot,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text("Pick Shot", color = PureWhite)
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onCreateDemoClip(MediaKind.VIDEO) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_demo_video_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text("Test Clip", color = MutedGray)
                }
                OutlinedButton(
                    onClick = { onCreateDemoClip(MediaKind.IMAGE) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_demo_shot_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text("Test Shot", color = MutedGray)
                }
            }
        }
    }
}

@Composable
private fun ProofActionSheet(
    item: SandboxMediaEntity,
    nowMillis: Long,
    onEdit: () -> Unit,
    onAttachToReport: () -> Unit,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = item.displayName,
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite
        )
        Text(
            text = "${FormatUtils.formatBytesCompact(item.sizeBytes)} • Deletes in ${
                FormatUtils.formatRemainingTime(item.expiresAtMillis, nowMillis)
            }",
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.bodySmall,
            color = MutedGray
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onEdit,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_edit_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack)
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open in Editor", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = onAttachToReport,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_attach_report_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Icon(Icons.Rounded.Description, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Attach to Report", color = PureWhite)
        }

        OutlinedButton(
            onClick = onSaveToGallery,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_save_gallery_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Copy to Gallery", color = PureWhite)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", color = PureWhite)
            }

            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f))
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete", color = CrimsonAlert)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}
