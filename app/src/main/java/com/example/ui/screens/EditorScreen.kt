package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.CompressionPreset
import com.example.data.CropMode
import com.example.data.EditorState
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.QualityTier
import com.example.data.SandboxMediaEntity
import com.example.data.VideoResolutionOption
import com.example.data.WatermarkConfig
import com.example.data.WatermarkCorner
import com.example.ui.MainUiState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun EditorScreen(
    uiState: MainUiState,
    editorState: EditorState,
    onSelectItem: (SandboxMediaEntity) -> Unit,
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit,
    onTrimChange: (Long, Long) -> Unit,
    onSpeedSelect: (Float) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onCropSelect: (CropMode) -> Unit,
    onWatermarkToggle: (Boolean) -> Unit,
    onPickWatermarkImage: () -> Unit,
    onClearWatermarkImage: () -> Unit,
    onWatermarkTextChange: (String) -> Unit,
    onWatermarkCornerSelect: (WatermarkCorner) -> Unit,
    onWatermarkSizeChange: (Float) -> Unit,
    onWatermarkOpacityChange: (Float) -> Unit,
    onPresetSelect: (CompressionPreset) -> Unit,
    onResolutionSelect: (VideoResolutionOption) -> Unit,
    onQualityTierSelect: (QualityTier) -> Unit,
    onCustomMbChange: (Float) -> Unit,
    onImageQualityChange: (Int) -> Unit,
    onTimerHoursSelect: (Int) -> Unit,
    onSaveEditedProof: () -> Unit,
    onSaveAndSendToReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedItem = uiState.mediaItems.firstOrNull { it.id == editorState.selectedItemId }

    if (selectedItem == null) {
        EmptyEditorSelector(
            items = uiState.mediaItems,
            onSelectItem = onSelectItem,
            onPickVideo = onPickVideo,
            onPickScreenshot = onPickScreenshot,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("editor_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick switcher strip if multiple vault items exist
        if (uiState.mediaItems.size > 1) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.mediaItems, key = { it.id }) { item ->
                        val isSelected = item.id == selectedItem.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectItem(item) },
                            label = {
                                Text(
                                    text = item.displayName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanAccent,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }

        // Live Video/Image Preview Stage with live Watermark + Crop Overlay
        item {
            MediaPreviewStage(
                item = selectedItem,
                editorState = editorState
            )
        }

        // Trim / Speed / Mute / Crop Controls
        item {
            LiteEditControlsCard(
                item = selectedItem,
                editorState = editorState,
                onTrimChange = onTrimChange,
                onSpeedSelect = onSpeedSelect,
                onToggleMute = onToggleMute,
                onCropSelect = onCropSelect
            )
        }

        // Optional Custom Watermark Card (OFF by default)
        item {
            CustomWatermarkCard(
                editorState = editorState,
                onToggleEnabled = onWatermarkToggle,
                onPickWatermarkImage = onPickWatermarkImage,
                onClearWatermarkImage = onClearWatermarkImage,
                onTextTagChange = onWatermarkTextChange,
                onCornerSelect = onWatermarkCornerSelect,
                onSizeChange = onWatermarkSizeChange,
                onOpacityChange = onWatermarkOpacityChange
            )
        }

        // Dedicated Video Size Compressor (or Image Compression)
        item {
            VideoSizeCompressorCard(
                item = selectedItem,
                editorState = editorState,
                onPresetSelect = onPresetSelect,
                onResolutionSelect = onResolutionSelect,
                onQualityTierSelect = onQualityTierSelect,
                onCustomMbChange = onCustomMbChange,
                onImageQualityChange = onImageQualityChange
            )
        }

        // Auto-Delete Timer Override & Save Actions
        item {
            ExportAndTimerCard(
                editorState = editorState,
                onTimerHoursSelect = onTimerHoursSelect,
                onSaveEditedProof = onSaveEditedProof,
                onSaveAndSendToReport = onSaveAndSendToReport
            )
        }
    }
}

@Composable
private fun EmptyEditorSelector(
    items: List<SandboxMediaEntity>,
    onSelectItem: (SandboxMediaEntity) -> Unit,
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("editor_empty_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(CyanContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text("Lite Proof Editor", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = if (items.isEmpty()) {
                            "Pick a gameplay clip or screenshot via System Photo Picker to trim, crop, watermark, and compress under 20 MB for Discord."
                        } else {
                            "Select an active proof item below to edit, watermark, or compress."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onPickVideo,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = AmoledBlack)
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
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
                            Text("Pick Shot", color = TextPrimary)
                        }
                    }
                }
            }
        }

        if (items.isNotEmpty()) {
            item {
                Text(
                    text = "Select from Vault (${items.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            items(items, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectItem(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val thumb = item.thumbnailPath?.let { File(it) }
                        if (thumb != null && thumb.exists()) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = item.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.mediaType} • ${FormatUtils.formatBytes(item.sizeBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = CyanAccent)
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MediaPreviewStage(
    item: SandboxMediaEntity,
    editorState: EditorState
) {
    val context = LocalContext.current
    val isVideo = item.mediaType == MediaKind.VIDEO.name
    var isPlaying by remember(item.id) { mutableStateOf(false) }
    var currentPosMs by remember(item.id) { mutableLongStateOf(0L) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(AmoledBlack)
            ) {
                if (isVideo) {
                    val exoPlayer = remember(item.filePath) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(item.filePath))))
                            repeatMode = Player.REPEAT_MODE_ONE
                            prepare()
                        }
                    }

                    LaunchedEffect(editorState.playbackSpeed) {
                        exoPlayer.setPlaybackSpeed(editorState.playbackSpeed)
                    }
                    LaunchedEffect(editorState.isMuted) {
                        exoPlayer.volume = if (editorState.isMuted) 0f else 1f
                    }
                    LaunchedEffect(exoPlayer, editorState.trimStartMs, editorState.trimEndMs) {
                        while (true) {
                            isPlaying = exoPlayer.isPlaying
                            val pos = exoPlayer.currentPosition
                            currentPosMs = pos
                            val endBound = editorState.trimEndMs
                            if (exoPlayer.isPlaying && endBound > editorState.trimStartMs && pos >= endBound) {
                                exoPlayer.seekTo(editorState.trimStartMs)
                            }
                            delay(120L)
                        }
                    }

                    DisposableEffect(exoPlayer) {
                        onDispose { exoPlayer.release() }
                    }

                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            }
                        },
                        update = { view -> view.player = exoPlayer },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Tap center to play/pause
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    if (exoPlayer.currentPosition < editorState.trimStartMs ||
                                        exoPlayer.currentPosition >= editorState.trimEndMs
                                    ) {
                                        exoPlayer.seekTo(editorState.trimStartMs)
                                    }
                                    exoPlayer.play()
                                }
                                isPlaying = exoPlayer.isPlaying
                            }
                    ) {
                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) {
                                    exoPlayer.pause()
                                } else {
                                    if (exoPlayer.currentPosition < editorState.trimStartMs ||
                                        exoPlayer.currentPosition >= editorState.trimEndMs
                                    ) {
                                        exoPlayer.seekTo(editorState.trimStartMs)
                                    }
                                    exoPlayer.play()
                                }
                                isPlaying = exoPlayer.isPlaying
                            },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(AmoledBlack.copy(alpha = 0.65f))
                                .border(1.dp, CyanAccent.copy(alpha = 0.65f), CircleShape)
                                .testTag("editor_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                } else {
                    AsyncImage(
                        model = File(item.filePath),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Live Crop Frame Guide Indicator
                if (editorState.cropMode != CropMode.ORIGINAL) {
                    val fraction = when (editorState.cropMode) {
                        CropMode.RATIO_16_9 -> 0.92f
                        CropMode.RATIO_4_3 -> 0.78f
                        CropMode.RATIO_1_1 -> 0.62f
                        CropMode.CENTER_80 -> 0.80f
                        CropMode.ORIGINAL -> 1f
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(fraction)
                            .height(maxHeight * (if (editorState.cropMode == CropMode.CENTER_80) 0.80f else 0.90f))
                            .border(1.5.dp, CyanAccent.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    )
                }

                // Live Custom Watermark Preview Overlay
                if (editorState.watermark.enabled &&
                    (editorState.watermark.imageUriString != null || editorState.watermark.textTag.isNotBlank())
                ) {
                    LiveWatermarkOverlayPreview(
                        watermark = editorState.watermark,
                        modifier = Modifier
                            .align(
                                when (editorState.watermark.corner) {
                                    WatermarkCorner.TOP_LEFT -> Alignment.TopStart
                                    WatermarkCorner.TOP_RIGHT -> Alignment.TopEnd
                                    WatermarkCorner.BOTTOM_LEFT -> Alignment.BottomStart
                                    WatermarkCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
                                }
                            )
                            .padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isVideo) {
                        "${FormatUtils.formatDurationMs(currentPosMs)} / ${FormatUtils.formatDurationMs(item.durationMs)}"
                    } else {
                        "${item.width}x${item.height}"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent
                )
            }
        }
    }
}

@Composable
private fun LiveWatermarkOverlayPreview(
    watermark: WatermarkConfig,
    modifier: Modifier = Modifier
) {
    val scale = watermark.sizeScale.coerceIn(0.5f, 2.0f)
    Surface(
        shape = RoundedCornerShape((8f * scale).dp),
        color = AmoledBlack.copy(alpha = 0.55f * watermark.opacity),
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.7f * watermark.opacity)),
        modifier = modifier.alpha(watermark.opacity.coerceIn(0.15f, 1.0f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = (8 * scale).dp, vertical = (4 * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            watermark.imageUriString?.let { uriStr ->
                AsyncImage(
                    model = Uri.parse(uriStr),
                    contentDescription = "Watermark image preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size((20 * scale).dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
            if (watermark.textTag.isNotBlank()) {
                Text(
                    text = watermark.textTag.trim(),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = (11f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ExportAndTimerCard(
    editorState: EditorState,
    onTimerHoursSelect: (Int) -> Unit,
    onSaveEditedProof: () -> Unit,
    onSaveAndSendToReport: () -> Unit
) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                Text("Auto-Delete Timer for Saved Proof", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1, 6, 24, 72).forEach { hours ->
                    FilterChip(
                        selected = editorState.overrideTimerHours == hours,
                        onClick = { onTimerHoursSelect(hours) },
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
                        modifier = Modifier.testTag("editor_timer_${hours}h")
                    )
                }
            }

            if (editorState.isExporting) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { editorState.exportProgress.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = CyanAccent,
                        trackColor = SurfaceHighest
                    )
                    Text(
                        text = "Processing & compressing offline… ${(editorState.exportProgress * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent
                    )
                }
            }

            editorState.exportError?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonAlert
                )
            }

            Button(
                onClick = onSaveEditedProof,
                enabled = !editorState.isExporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_edited_proof_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = AmoledBlack)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (editorState.isExporting) "Encoding…" else "Save Edited Proof",
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onSaveAndSendToReport,
                enabled = !editorState.isExporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_and_attach_report_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save & Attach to Report", color = TextPrimary)
            }
        }
    }
}
