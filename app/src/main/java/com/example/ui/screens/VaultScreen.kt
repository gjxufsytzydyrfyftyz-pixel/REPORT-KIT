package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CompressionCalculator
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.SandboxMediaEntity
import com.example.ui.MainUiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    uiState: MainUiState,
    isWideLayout: Boolean,
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit,
    onCreateDemoClip: (MediaKind) -> Unit,
    onPurgeOldest: () -> Unit,
    onOpenInEditor: (SandboxMediaEntity) -> Unit,
    onAttachToReport: (SandboxMediaEntity) -> Unit,
    onShareItem: (SandboxMediaEntity) -> Unit,
    onDeleteItem: (SandboxMediaEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var inspectedItem by remember { mutableStateOf<SandboxMediaEntity?>(null) }
    val columns = if (isWideLayout) 3 else 2

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("vault_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Privacy Pill Banner
        item(span = { GridItemSpan(columns) }) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "100% Offline • System Photo Picker • 1 GB Auto-Cap",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Ongoing subtle warning indicators when storage approaches 1 GB or items near auto-delete
        if (uiState.isNearStorageLimit || uiState.expiringSoonCount > 0) {
            item(span = { GridItemSpan(columns) }) {
                OngoingWarningBanner(
                    isNearLimit = uiState.isNearStorageLimit,
                    usedBytes = uiState.usedBytes,
                    expiringSoonCount = uiState.expiringSoonCount,
                    onPurgeOldest = onPurgeOldest
                )
            }
        }

        // Storage Vault Meter + Picker CTAs Card
        item(span = { GridItemSpan(columns) }) {
            StorageVaultCard(
                uiState = uiState,
                onPickVideo = onPickVideo,
                onPickScreenshot = onPickScreenshot
            )
        }

        // Active Proof Header
        item(span = { GridItemSpan(columns) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Active Proof",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = "${uiState.mediaItems.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CyanAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                if (uiState.mediaItems.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onPurgeOldest,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("purge_oldest_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoDelete,
                            contentDescription = null,
                            tint = AmberWarn,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Purge Oldest",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Empty State or Active Proof Cards
        if (uiState.mediaItems.isEmpty()) {
            item(span = { GridItemSpan(columns) }) {
                EmptyVaultCard(
                    onPickVideo = onPickVideo,
                    onPickScreenshot = onPickScreenshot,
                    onCreateDemoClip = onCreateDemoClip
                )
            }
        } else {
            items(uiState.mediaItems, key = { it.id }) { item ->
                ProofVaultCard(
                    item = item,
                    nowMillis = uiState.nowMillis,
                    onClick = { inspectedItem = item },
                    onQuickEdit = { onOpenInEditor(item) }
                )
            }
        }
    }

    inspectedItem?.let { item ->
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            containerColor = SurfaceCard,
            contentColor = TextPrimary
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
private fun OngoingWarningBanner(
    isNearLimit: Boolean,
    usedBytes: Long,
    expiringSoonCount: Int,
    onPurgeOldest: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AmberContainer,
        border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.6f)),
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
                tint = AmberWarn,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                val parts = buildList {
                    if (isNearLimit) {
                        add("Sandbox at ${FormatUtils.formatBytes(usedBytes)} / 1.00 GB")
                    }
                    if (expiringSoonCount > 0) {
                        add("$expiringSoonCount item(s) auto-delete under 2h")
                    }
                }
                Text(
                    text = parts.joinToString(" • "),
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberWarn
                )
                Text(
                    text = "Export or share important proof before auto-deletion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary.copy(alpha = 0.85f)
                )
            }
            if (isNearLimit) {
                TextButton(onClick = onPurgeOldest) {
                    Text("Purge", color = CyanAccent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StorageVaultCard(
    uiState: MainUiState,
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit
) {
    val meterColor = when {
        uiState.usageFraction >= 0.92f -> CrimsonAlert
        uiState.usageFraction >= CompressionCalculator.NEAR_LIMIT_THRESHOLD -> AmberWarn
        else -> EmeraldSafe
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Storage Vault",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Used: ${FormatUtils.formatBytes(uiState.usedBytes)} / 1.00 GB",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.testTag("storage_usage_text")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyanContainer,
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Timer: ${FormatUtils.formatTimerHours(uiState.settings.defaultTimerHours)}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { uiState.usageFraction.coerceAtLeast(0.015f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .testTag("storage_usage_bar"),
                    color = meterColor,
                    trackColor = SurfaceHighest
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${(uiState.usageFraction * 100).toInt()}% used",
                        style = MaterialTheme.typography.labelSmall,
                        color = meterColor
                    )
                    Text(
                        text = "${FormatUtils.formatBytes((CompressionCalculator.SANDBOX_LIMIT_BYTES - uiState.usedBytes).coerceAtLeast(0L))} free",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickVideo,
                    enabled = !uiState.isImporting,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_video_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = AmoledBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Pick Video", fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onPickScreenshot,
                    enabled = !uiState.isImporting,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_screenshot_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SurfaceElevated,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Pick Shot", fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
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
        shape = RoundedCornerShape(18.dp),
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
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(CyanContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = "Sandbox Vault is Empty",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "Import gameplay recordings or screenshots using Android's zero-permission System Photo Picker. Everything stays strictly offline inside this 1.00 GB sandbox.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onCreateDemoClip(MediaKind.VIDEO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_demo_video_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text("Test Video", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                }
                OutlinedButton(
                    onClick = { onCreateDemoClip(MediaKind.IMAGE) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("create_demo_shot_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Text("Test Shot", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                }
            }
        }
    }
}

@Composable
private fun ProofVaultCard(
    item: SandboxMediaEntity,
    nowMillis: Long,
    onClick: () -> Unit,
    onQuickEdit: () -> Unit
) {
    val isVideo = item.mediaType == MediaKind.VIDEO.name
    val remainingMs = (item.expiresAtMillis - nowMillis).coerceAtLeast(0L)
    val expiringSoon = remainingMs <= CompressionCalculator.EXPIRING_SOON_MS
    val timerColor = if (expiringSoon) AmberWarn else TextSecondary

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (expiringSoon) AmberWarn.copy(alpha = 0.55f) else BorderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("vault_item_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(SurfaceHighest)
            ) {
                val thumbFile = item.thumbnailPath?.let { File(it) }
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xCC000000))
                            )
                        )
                )

                // Top-left type badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AmoledBlack.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Image,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isVideo) FormatUtils.formatDurationMs(item.durationMs) else "SHOT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                if (item.isEdited) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CyanAccent,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "EDITED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmoledBlack,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AmoledBlack.copy(alpha = 0.65f))
                            .border(1.dp, CyanAccent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Preview video",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Text(
                    text = FormatUtils.formatBytes(item.sizeBytes),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                )

                IconButton(
                    onClick = onQuickEdit,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Open in Editor",
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoDelete,
                        contentDescription = null,
                        tint = timerColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Deletes in ${FormatUtils.formatRemainingTime(item.expiresAtMillis, nowMillis)}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = timerColor,
                        maxLines = 1
                    )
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
            color = TextPrimary
        )
        Text(
            text = "${FormatUtils.formatBytes(item.sizeBytes)} • ${item.width}x${item.height} • Deletes in ${
                FormatUtils.formatRemainingTime(item.expiresAtMillis, nowMillis)
            }",
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        item.compressionSummary?.let { summary ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = CyanContainer
            ) {
                Text(
                    text = "Processed: $summary",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onEdit,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("sheet_edit_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = AmoledBlack)
        ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Edit, Watermark & Compress", fontWeight = FontWeight.Bold)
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
            Icon(Icons.Rounded.Description, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Attach to Report Builder", color = TextPrimary)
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
                Icon(Icons.Rounded.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share", color = TextPrimary)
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
