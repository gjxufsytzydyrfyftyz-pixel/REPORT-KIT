package com.example.ui.screens

import android.net.Uri
import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CompressionPreset
import com.example.data.CropMode
import com.example.data.EditorState
import com.example.data.EditorTool
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.QualityTier
import com.example.data.SandboxMediaEntity
import com.example.data.SaveDestinationMode
import com.example.data.VideoResolutionOption
import com.example.data.WatermarkConfig
import com.example.data.WatermarkCorner
import com.example.ui.MainUiState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DimGray
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    uiState: MainUiState,
    editorState: EditorState,
    onNavigateBack: () -> Unit,
    onShowHelp: () -> Unit,
    onSelectItem: (SandboxMediaEntity) -> Unit,
    onPickVideo: () -> Unit,
    onPickScreenshot: () -> Unit,
    onToggleTool: (EditorTool) -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onCaptureFrame: () -> Unit,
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
    onSaveEditedProof: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedItem = uiState.mediaItems.firstOrNull { it.id == editorState.selectedItemId }
    var showSaveDestinationSheet by remember { mutableStateOf(false) }

    if (selectedItem == null) {
        EmptyEditorSelector(
            items = uiState.mediaItems,
            onNavigateBack = onNavigateBack,
            onShowHelp = onShowHelp,
            onSelectItem = onSelectItem,
            onPickVideo = onPickVideo,
            onPickScreenshot = onPickScreenshot,
            modifier = modifier
        )
        return
    }

    val context = LocalContext.current
    val isVideo = selectedItem.mediaType == MediaKind.VIDEO.name
    val durationMs = selectedItem.durationMs.coerceAtLeast(1000L)

    var isPlaying by remember(selectedItem.id) { mutableStateOf(false) }
    var currentPosMs by remember(selectedItem.id) { mutableLongStateOf(0L) }

    val exoPlayer = remember(selectedItem.filePath) {
        if (isVideo) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(File(selectedItem.filePath))))
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
            }
        } else {
            null
        }
    }

    if (exoPlayer != null) {
        LaunchedEffect(editorState.playbackSpeed) {
            exoPlayer.setPlaybackSpeed(editorState.playbackSpeed)
        }
        LaunchedEffect(editorState.isMuted) {
            exoPlayer.volume = if (editorState.isMuted) 0f else 1f
        }
        LaunchedEffect(exoPlayer, editorState.trimStartMs, editorState.trimEndMs) {
            var lastDispatchedPos = -1L
            while (true) {
                isPlaying = exoPlayer.isPlaying
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                if (pos != lastDispatchedPos) {
                    lastDispatchedPos = pos
                    currentPosMs = pos
                    onPlayheadChange(pos)
                }
                val endBound = editorState.trimEndMs
                if (exoPlayer.isPlaying && endBound > editorState.trimStartMs && pos >= endBound) {
                    exoPlayer.seekTo(editorState.trimStartMs)
                }
                delay(65L)
            }
        }
        DisposableEffect(exoPlayer) {
            onDispose { exoPlayer.release() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("editor_screen")
    ) {
        // 48dp Top Bar: Back arrow (left), "?" info icon (center), solid white "Save" pill (right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("editor_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = PureWhite
                )
            }

            IconButton(
                onClick = onShowHelp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("editor_help_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = "Offline & Sandbox Info",
                    tint = PureWhite
                )
            }

            Button(
                onClick = {
                    when (uiState.settings.saveDestinationMode) {
                        SaveDestinationMode.ASK -> showSaveDestinationSheet = true
                        SaveDestinationMode.VAULT_ONLY -> onSaveEditedProof(false)
                        SaveDestinationMode.VAULT_AND_GALLERY -> onSaveEditedProof(true)
                    }
                },
                enabled = !editorState.isExporting,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = AmoledBlack,
                    disabledContainerColor = PureWhite.copy(alpha = 0.6f),
                    disabledContentColor = AmoledBlack
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("save_edited_proof_button")
            ) {
                if (editorState.isExporting) {
                    CircularProgressIndicator(
                        color = AmoledBlack,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (editorState.isExporting) "Saving" else "Save",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (editorState.isExporting) {
            LinearProgressIndicator(
                progress = { editorState.exportProgress.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = PureWhite,
                trackColor = BorderSubtle
            )
        }

        editorState.exportError?.let { err ->
            Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = CrimsonAlert,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Centered Video / Image Preview Stage + Floating Screenshot Button on left
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
            ) {
                if (isVideo && exoPlayer != null) {
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.editor_player_view, null, false) as PlayerView).apply {
                                player = exoPlayer
                            }
                        },
                        update = { view ->
                            if (view.player !== exoPlayer) {
                                view.player = exoPlayer
                            }
                        },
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
                    )
                } else {
                    AsyncImage(
                        model = File(selectedItem.filePath),
                        contentDescription = selectedItem.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Live Crop Guide Indicator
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
                            .border(1.5.dp, PureWhite.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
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

            // Floating Circular White-Bordered Screenshot Button on the left side of the video stage
            Surface(
                onClick = onCaptureFrame,
                enabled = !editorState.isCapturingFrame,
                shape = CircleShape,
                color = PureWhite,
                border = BorderStroke(2.dp, AmoledBlack),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(48.dp)
                    .testTag("capture_frame_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (editorState.isCapturingFrame) {
                        CircularProgressIndicator(
                            color = AmoledBlack,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = "Capture Frame Screenshot",
                            tint = AmoledBlack,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Focused Tool Controls Panel cleanly above timeline when a tool is tapped
        AnimatedVisibility(visible = editorState.activeTool != null) {
            editorState.activeTool?.let { activeTool ->
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    FocusedEditorToolPanel(
                        tool = activeTool,
                        item = selectedItem,
                        editorState = editorState,
                        onTrimChange = onTrimChange,
                        onSpeedSelect = onSpeedSelect,
                        onToggleMute = onToggleMute,
                        onCropSelect = onCropSelect,
                        onWatermarkToggle = onWatermarkToggle,
                        onPickWatermarkImage = onPickWatermarkImage,
                        onClearWatermarkImage = onClearWatermarkImage,
                        onWatermarkTextChange = onWatermarkTextChange,
                        onWatermarkCornerSelect = onWatermarkCornerSelect,
                        onWatermarkSizeChange = onWatermarkSizeChange,
                        onWatermarkOpacityChange = onWatermarkOpacityChange,
                        onPresetSelect = onPresetSelect,
                        onResolutionSelect = onResolutionSelect,
                        onQualityTierSelect = onQualityTierSelect,
                        onCustomMbChange = onCustomMbChange,
                        onImageQualityChange = onImageQualityChange
                    )
                }
            }
        }

        // Playback & Timecode Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isVideo) {
                    "${FormatUtils.formatTimecodeMs(currentPosMs)} / ${FormatUtils.formatTimecodeMs(durationMs)}"
                } else {
                    "${selectedItem.width}×${selectedItem.height} • ${FormatUtils.formatBytesCompact(selectedItem.sizeBytes)}"
                },
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = PureWhite,
                modifier = Modifier.testTag("editor_timecode_text")
            )

            if (isVideo && exoPlayer != null) {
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
                        .size(48.dp)
                        .testTag("editor_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = PureWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onUndo,
                    enabled = editorState.canUndo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (editorState.canUndo) PureWhite else DimGray
                    )
                }
                IconButton(
                    onClick = onRedo,
                    enabled = editorState.canRedo,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("editor_redo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (editorState.canRedo) PureWhite else DimGray
                    )
                }
            }
        }

        // Scrubbable Timeline with white playhead line and start/end trim handles
        if (isVideo) {
            ScrubbableVideoTimeline(
                itemId = selectedItem.id,
                durationMs = durationMs,
                playheadMs = currentPosMs,
                trimStartMs = editorState.trimStartMs,
                trimEndMs = editorState.trimEndMs,
                onScrubToMs = { targetMs ->
                    currentPosMs = targetMs
                    onPlayheadChange(targetMs)
                    exoPlayer?.seekTo(targetMs)
                },
                onTrimChange = { newStart, newEnd ->
                    onTrimChange(newStart, newEnd)
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Static frame • Use Crop, Watermark, or Compress below",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedGray
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bottom Tool Dock: Single horizontal scrollable bar
        Surface(
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EditorTool.entries.forEach { tool ->
                    val active = editorState.activeTool == tool
                    EditorDockToolButton(
                        tool = tool,
                        active = active,
                        onClick = { onToggleTool(tool) }
                    )
                }
            }
        }
    }

    if (showSaveDestinationSheet) {
        SaveDestinationBottomSheet(
            onDismiss = { showSaveDestinationSheet = false },
            onSaveGalleryAndVault = {
                showSaveDestinationSheet = false
                onSaveEditedProof(true)
            },
            onSaveVaultOnly = {
                showSaveDestinationSheet = false
                onSaveEditedProof(false)
            }
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaveDestinationBottomSheet(
    onDismiss: () -> Unit,
    onSaveGalleryAndVault: () -> Unit,
    onSaveVaultOnly: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        contentColor = PureWhite,
        modifier = Modifier.testTag("save_destination_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Save Edited Proof",
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite
            )
            Text(
                text = "Choose whether to keep this export only inside ReportKit's auto-deleting 1 GB Vault or also save a copy to your device Gallery.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedGray
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onSaveGalleryAndVault,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_to_gallery_and_vault_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = AmoledBlack
                )
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save to Gallery & Vault", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSaveVaultOnly,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_to_vault_only_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Icon(Icons.Rounded.Folder, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save to Vault Only", color = PureWhite, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ScrubbableVideoTimeline(
    itemId: String,
    durationMs: Long,
    playheadMs: Long,
    trimStartMs: Long,
    trimEndMs: Long,
    onScrubToMs: (Long) -> Unit,
    onTrimChange: (Long, Long) -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1000L)
    val startFraction = (trimStartMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 0.96f)
    val endFraction = (trimEndMs.toFloat() / safeDuration.toFloat()).coerceIn(startFraction + 0.04f, 1f)
    val playheadFraction = (playheadMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    var trackWidthPx by remember(itemId) { mutableStateOf(1f) }
    val density = LocalDensity.current

    val currentTrimStart by rememberUpdatedState(trimStartMs)
    val currentTrimEnd by rememberUpdatedState(trimEndMs)
    val currentPlayhead by rememberUpdatedState(playheadMs)
    val currentTrackWidth by rememberUpdatedState(trackWidthPx)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        // Tick marks ruler
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(9) { idx ->
                val isMajor = idx % 2 == 0
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(if (isMajor) 7.dp else 4.dp)
                        .background(if (isMajor) MutedGray else BorderSubtle)
                )
            }
        }

        // Scrubbable track with playhead + left/right trim handles
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceCard)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                    .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(itemId, safeDuration) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val fraction = (change.position.x / currentTrackWidth).coerceIn(0f, 1f)
                            val targetMs = (fraction * safeDuration).roundToLong()
                            onScrubToMs(targetMs)
                        }
                    }
                    .testTag("editor_timeline_track")
            ) {
                // Dimmed area before trim start
                if (startFraction > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(startFraction)
                            .background(AmoledBlack.copy(alpha = 0.65f))
                    )
                }

                // Dimmed area after trim end
                if (endFraction < 0.995f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .fillMaxWidth((1f - endFraction).coerceIn(0f, 1f))
                            .background(AmoledBlack.copy(alpha = 0.65f))
                    )
                }

                // Active trim region highlight border
                val activeStartPx = (startFraction * trackWidthPx).roundToInt()
                val activeWidthDp = with(density) {
                    ((endFraction - startFraction).coerceAtLeast(0.02f) * trackWidthPx).toDp()
                }
                Box(
                    modifier = Modifier
                        .offset { IntOffset(activeStartPx, 0) }
                        .width(activeWidthDp)
                        .fillMaxHeight()
                        .background(SurfaceElevated.copy(alpha = 0.7f))
                        .border(1.5.dp, PureWhite.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                )
            }

            // Left Trim Handle
            val handleWidthPx = with(density) { 18.dp.toPx() }
            val startHandleX = (startFraction * trackWidthPx - handleWidthPx * 0.25f)
                .coerceIn(0f, (trackWidthPx - handleWidthPx).coerceAtLeast(0f))
                .roundToInt()

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PureWhite,
                modifier = Modifier
                    .offset { IntOffset(startHandleX, 0) }
                    .size(width = 18.dp, height = 50.dp)
                    .pointerInput(itemId, safeDuration) {
                        var dragStartMs = 0L
                        detectHorizontalDragGestures(
                            onDragStart = { dragStartMs = currentTrimStart },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaMs = ((dragAmount / currentTrackWidth) * safeDuration).roundToLong()
                                dragStartMs = (dragStartMs + deltaMs).coerceIn(0L, (currentTrimEnd - 500L).coerceAtLeast(0L))
                                onTrimChange(dragStartMs, currentTrimEnd)
                            }
                        )
                    }
                    .testTag("timeline_trim_start_handle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.dp, height = 16.dp)
                            .background(AmoledBlack, RoundedCornerShape(1.dp))
                    )
                }
            }

            // Right Trim Handle
            val endHandleX = (endFraction * trackWidthPx - handleWidthPx * 0.75f)
                .coerceIn(0f, (trackWidthPx - handleWidthPx).coerceAtLeast(0f))
                .roundToInt()

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = PureWhite,
                modifier = Modifier
                    .offset { IntOffset(endHandleX, 0) }
                    .size(width = 18.dp, height = 50.dp)
                    .pointerInput(itemId, safeDuration) {
                        var dragEndMs = safeDuration
                        detectHorizontalDragGestures(
                            onDragStart = { dragEndMs = currentTrimEnd },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaMs = ((dragAmount / currentTrackWidth) * safeDuration).roundToLong()
                                dragEndMs = (dragEndMs + deltaMs).coerceIn((currentTrimStart + 500L).coerceAtMost(safeDuration), safeDuration)
                                onTrimChange(currentTrimStart, dragEndMs)
                            }
                        )
                    }
                    .testTag("timeline_trim_end_handle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(width = 2.dp, height = 16.dp)
                            .background(AmoledBlack, RoundedCornerShape(1.dp))
                    )
                }
            }

            // Crisp White Vertical Playhead Line
            val playheadPx = (playheadFraction * trackWidthPx)
                .coerceIn(0f, trackWidthPx)
                .roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(playheadPx, 0) }
                    .width(2.dp)
                    .height(66.dp)
                    .background(PureWhite)
                    .pointerInput(itemId, safeDuration) {
                        var dragPosMs = currentPlayhead
                        detectHorizontalDragGestures(
                            onDragStart = { dragPosMs = currentPlayhead },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaMs = ((dragAmount / currentTrackWidth) * safeDuration).roundToLong()
                                dragPosMs = (dragPosMs + deltaMs).coerceIn(0L, safeDuration)
                                onScrubToMs(dragPosMs)
                            }
                        )
                    }
                    .testTag("timeline_playhead")
            )
        }
    }
}

@Composable
private fun EditorDockToolButton(
    tool: EditorTool,
    active: Boolean,
    onClick: () -> Unit
) {
    val icon: ImageVector = when (tool) {
        EditorTool.TRIM -> Icons.Rounded.ContentCut
        EditorTool.SPEED -> Icons.Rounded.Speed
        EditorTool.AUDIO -> Icons.AutoMirrored.Rounded.VolumeUp
        EditorTool.CROP -> Icons.Rounded.Crop
        EditorTool.WATERMARK -> Icons.Outlined.Badge
        EditorTool.COMPRESS -> Icons.Rounded.CompareArrows
    }

    val tint = if (active) PureWhite else MutedGray

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) SurfaceElevated else Color.Transparent,
        border = if (active) BorderStroke(1.dp, BorderSubtle) else null,
        modifier = Modifier
            .height(54.dp)
            .testTag("dock_tool_${tool.name}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tool.label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = tint
            )
        }
    }
}

@Composable
private fun EmptyEditorSelector(
    items: List<SandboxMediaEntity>,
    onNavigateBack: () -> Unit,
    onShowHelp: () -> Unit,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = PureWhite
                        )
                    }
                    Text(
                        text = "Editor",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = PureWhite
                    )
                }
                IconButton(
                    onClick = onShowHelp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Offline Info",
                        tint = PureWhite
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text("Select Clip or Screenshot", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Text(
                        text = if (items.isEmpty()) {
                            "Pick a clip or screenshot via System Photo Picker to trim, capture frames, watermark, and compress."
                        } else {
                            "Choose an active sandbox item below to open the timeline editor."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray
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
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = AmoledBlack)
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
                            Text("Pick Shot", color = PureWhite)
                        }
                    }
                }
            }
        }

        if (items.isNotEmpty()) {
            item {
                Text(
                    text = "Vault Proof (${items.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MutedGray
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
                                    .size(width = 60.dp, height = 42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.mediaType} • ${FormatUtils.formatBytesCompact(item.sizeBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedGray
                            )
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Open", tint = PureWhite)
                    }
                }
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
        color = AmoledBlack.copy(alpha = 0.6f * watermark.opacity),
        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.7f * watermark.opacity)),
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
                    color = PureWhite
                )
            }
        }
    }
}
