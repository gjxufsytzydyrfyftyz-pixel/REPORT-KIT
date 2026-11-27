package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CompressionCalculator
import com.example.data.CompressionPreset
import com.example.data.CropMode
import com.example.data.EditorState
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.QualityTier
import com.example.data.SandboxMediaEntity
import com.example.data.VideoResolutionOption
import com.example.data.WatermarkCorner
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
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
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiteEditControlsCard(
    item: SandboxMediaEntity,
    editorState: EditorState,
    onTrimChange: (Long, Long) -> Unit,
    onSpeedSelect: (Float) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onCropSelect: (CropMode) -> Unit
) {
    val isVideo = item.mediaType == MediaKind.VIDEO.name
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
            if (isVideo) {
                val totalMs = item.durationMs.coerceAtLeast(1000L).toFloat()
                val startMs = editorState.trimStartMs.coerceIn(0L, item.durationMs.coerceAtLeast(1000L))
                val endMs = editorState.trimEndMs.coerceIn(startMs + 250L, item.durationMs.coerceAtLeast(1000L))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Trim Clip", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(
                        text = "${FormatUtils.formatDurationMs(startMs)} → ${FormatUtils.formatDurationMs(endMs)}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanAccent
                    )
                }

                RangeSlider(
                    value = startMs.toFloat()..endMs.toFloat(),
                    onValueChange = { range ->
                        val s = range.start.roundToLong()
                        val e = range.endInclusive.roundToLong().coerceAtLeast(s + 250L)
                        onTrimChange(s, e)
                    },
                    valueRange = 0f..totalMs,
                    colors = SliderDefaults.colors(
                        thumbColor = CyanAccent,
                        activeTrackColor = CyanAccent,
                        inactiveTrackColor = SurfaceHighest
                    ),
                    modifier = Modifier.testTag("trim_range_slider")
                )

                // Speed + Mute row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                        Text("Speed", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (editorState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = if (editorState.isMuted) AmberWarn else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (editorState.isMuted) "Muted" else "Audio On",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Switch(
                            checked = editorState.isMuted,
                            onCheckedChange = onToggleMute,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = AmberWarn
                            ),
                            modifier = Modifier.testTag("mute_audio_switch")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        val selected = kotlin.math.abs(editorState.playbackSpeed - spd) < 0.01f
                        FilterChip(
                            selected = selected,
                            onClick = { onSpeedSelect(spd) },
                            label = {
                                Text(
                                    text = if (spd == 1.0f) "1x" else "${spd}x",
                                    fontFamily = JetBrainsMonoFamily
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent,
                                selectedLabelColor = AmoledBlack,
                                containerColor = SurfaceElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("speed_chip_${spd}x")
                        )
                    }
                }
            }

            // Crop selector (Video & Image)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Crop, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                Text("Crop Frame", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CropMode.entries.forEach { mode ->
                    FilterChip(
                        selected = editorState.cropMode == mode,
                        onClick = { onCropSelect(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanAccent,
                            selectedLabelColor = AmoledBlack,
                            containerColor = SurfaceElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("crop_chip_${mode.name}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomWatermarkCard(
    editorState: EditorState,
    onToggleEnabled: (Boolean) -> Unit,
    onPickWatermarkImage: () -> Unit,
    onClearWatermarkImage: () -> Unit,
    onTextTagChange: (String) -> Unit,
    onCornerSelect: (WatermarkCorner) -> Unit,
    onSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit
) {
    val wm = editorState.watermark
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (wm.enabled) CyanAccent.copy(alpha = 0.45f) else BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = if (wm.enabled) CyanAccent else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text("Custom Watermark", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = if (wm.enabled) "Active overlay on export" else "Optional • OFF by default",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Switch(
                    checked = wm.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AmoledBlack,
                        checkedTrackColor = CyanAccent
                    ),
                    modifier = Modifier.testTag("watermark_toggle")
                )
            }

            AnimatedVisibility(visible = wm.enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onPickWatermarkImage,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_watermark_image_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (wm.imageUriString != null) "Change Watermark Image" else "Pick Watermark Image",
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }

                        if (wm.imageUriString != null) {
                            IconButton(onClick = onClearWatermarkImage) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear watermark image", tint = TextSecondary)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = wm.textTag,
                        onValueChange = onTextTagChange,
                        label = { Text("Custom Text Tag (optional)") },
                        placeholder = { Text("e.g. @RektNinja • Match #42") },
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
                            .testTag("watermark_text_input")
                    )

                    Text("Corner Placement", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatermarkCorner.entries.forEach { corner ->
                            FilterChip(
                                selected = wm.corner == corner,
                                onClick = { onCornerSelect(corner) },
                                label = { Text(corner.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent,
                                    selectedLabelColor = AmoledBlack,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("watermark_corner_${corner.name}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Size", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Text("${String.format("%.1f", wm.sizeScale)}x", fontFamily = JetBrainsMonoFamily, color = CyanAccent)
                    }
                    Slider(
                        value = wm.sizeScale,
                        onValueChange = onSizeChange,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Opacity", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        Text("${(wm.opacity * 100).roundToInt()}%", fontFamily = JetBrainsMonoFamily, color = CyanAccent)
                    }
                    Slider(
                        value = wm.opacity,
                        onValueChange = onOpacityChange,
                        valueRange = 0.15f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoSizeCompressorCard(
    item: SandboxMediaEntity,
    editorState: EditorState,
    onPresetSelect: (CompressionPreset) -> Unit,
    onResolutionSelect: (VideoResolutionOption) -> Unit,
    onQualityTierSelect: (QualityTier) -> Unit,
    onCustomMbChange: (Float) -> Unit,
    onImageQualityChange: (Int) -> Unit
) {
    val isVideo = item.mediaType == MediaKind.VIDEO.name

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
                Icon(Icons.Rounded.Compress, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Text(
                    text = if (isVideo) "Video Size Compressor" else "Screenshot Compression",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }

            if (isVideo) {
                val estimate = CompressionCalculator.estimateVideoCompression(item, editorState)

                // Preset Chips (including one-tap Discord < 20 MB)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompressionPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = editorState.compressionPreset == preset,
                            onClick = { onPresetSelect(preset) },
                            label = {
                                Text(
                                    text = preset.label,
                                    fontWeight = if (preset == CompressionPreset.DISCORD_20MB) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent,
                                selectedLabelColor = AmoledBlack,
                                containerColor = SurfaceElevated,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier.testTag("preset_${preset.name}")
                        )
                    }
                }

                AnimatedVisibility(visible = editorState.compressionPreset == CompressionPreset.CUSTOM_MB) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Custom Target Cap", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Text(
                                text = "${editorState.customTargetMb.roundToInt()} MB",
                                fontFamily = JetBrainsMonoFamily,
                                color = CyanAccent
                            )
                        }
                        Slider(
                            value = editorState.customTargetMb,
                            onValueChange = onCustomMbChange,
                            valueRange = 2f..100f,
                            colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent),
                            modifier = Modifier.testTag("custom_mb_slider")
                        )
                    }
                }

                // Resolution & Quality selectors
                Text("Resolution", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoResolutionOption.entries.forEach { res ->
                        FilterChip(
                            selected = editorState.resolution == res,
                            onClick = { onResolutionSelect(res) },
                            label = { Text(res.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanAccent,
                                containerColor = SurfaceElevated,
                                labelColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("res_${res.name}")
                        )
                    }
                }

                Text("Bitrate Quality", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QualityTier.entries.forEach { tier ->
                        FilterChip(
                            selected = editorState.qualityTier == tier,
                            onClick = { onQualityTierSelect(tier) },
                            label = { Text(tier.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = CyanAccent,
                                containerColor = SurfaceElevated,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                // Live Original Size -> Estimated Compressed Size Preview
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (estimate.exceedsTargetWarning) AmberWarn.copy(alpha = 0.6f) else CyanAccent.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.testTag("compression_estimate_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Original Size → Estimated Compressed Size",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = FormatUtils.formatBytes(estimate.originalBytes),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "~${FormatUtils.formatBytes(estimate.estimatedBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (estimate.exceedsTargetWarning) AmberWarn else EmeraldSafe,
                                modifier = Modifier.testTag("estimated_compressed_size")
                            )
                            if (estimate.reductionPercent > 0) {
                                Text(
                                    text = "(-${estimate.reductionPercent}%)",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyanAccent
                                )
                            }
                        }
                        Text(
                            text = "Target: ${estimate.videoBitrateBps / 1000} kbps video" +
                                if (estimate.audioBitrateBps > 0) " • ${estimate.audioBitrateBps / 1000} kbps audio" else " • Muted",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        if (estimate.exceedsTargetWarning) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Long clip at min bitrate—trim shorter or pick 480p/360p to fit target.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberWarn
                                )
                            }
                        }
                    }
                }
            } else {
                val estBytes = CompressionCalculator.estimateImageBytes(item, editorState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("JPEG Quality", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Text("${editorState.imageQualityPercent}%", fontFamily = JetBrainsMonoFamily, color = CyanAccent)
                }
                Slider(
                    value = editorState.imageQualityPercent.toFloat(),
                    onValueChange = { onImageQualityChange(it.roundToInt()) },
                    valueRange = 30f..100f,
                    colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Original → Estimated", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Text(
                            text = "${FormatUtils.formatBytes(item.sizeBytes)} → ~${FormatUtils.formatBytes(estBytes)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldSafe
                        )
                    }
                }
            }
        }
    }
}
