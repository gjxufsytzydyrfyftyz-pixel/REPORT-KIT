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
import com.example.data.EditorTool
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.QualityTier
import com.example.data.SandboxMediaEntity
import com.example.data.VideoResolutionOption
import com.example.data.WatermarkCorner
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusedEditorToolPanel(
    tool: EditorTool,
    item: SandboxMediaEntity,
    editorState: EditorState,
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
    onImageQualityChange: (Int) -> Unit
) {
    val isVideo = item.mediaType == MediaKind.VIDEO.name
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = PureWhite,
        selectedLabelColor = AmoledBlack,
        containerColor = SurfaceElevated,
        labelColor = MutedGray
    )
    val sliderColors = SliderDefaults.colors(
        thumbColor = PureWhite,
        activeTrackColor = PureWhite,
        inactiveTrackColor = BorderSubtle
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("focused_tool_panel_${tool.name}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tool) {
                EditorTool.TRIM -> {
                    if (isVideo) {
                        val totalMs = item.durationMs.coerceAtLeast(1000L).toFloat()
                        val startMs = editorState.trimStartMs.coerceIn(0L, item.durationMs.coerceAtLeast(1000L))
                        val endMs = editorState.trimEndMs.coerceIn(startMs + 250L, item.durationMs.coerceAtLeast(1000L))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Trim Range", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = "${FormatUtils.formatTimecodeMs(startMs)} – ${FormatUtils.formatTimecodeMs(endMs)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite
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
                            colors = sliderColors,
                            modifier = Modifier.testTag("trim_range_slider")
                        )
                    } else {
                        Text("Trim is available for video clips.", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    }
                }

                EditorTool.SPEED -> {
                    Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    if (isVideo) {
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
                                    label = { Text(if (spd == 1.0f) "1x" else "${spd}x", fontFamily = JetBrainsMonoFamily) },
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = PureWhite
                                    ),
                                    modifier = Modifier.testTag("speed_chip_${spd}x")
                                )
                            }
                        }
                    } else {
                        Text("Speed applies to video clips.", style = MaterialTheme.typography.bodySmall, color = MutedGray)
                    }
                }

                EditorTool.AUDIO -> {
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
                                imageVector = if (editorState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Mute Audio", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                Text(
                                    text = if (editorState.isMuted) "Audio stripped on export" else "Keep original audio track",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedGray
                                )
                            }
                        }
                        Switch(
                            checked = editorState.isMuted,
                            onCheckedChange = onToggleMute,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = PureWhite,
                                uncheckedThumbColor = MutedGray,
                                uncheckedTrackColor = SurfaceHighest,
                                uncheckedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.testTag("mute_audio_switch")
                        )
                    }
                }

                EditorTool.CROP -> {
                    Text("Crop Frame", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CropMode.entries.forEach { mode ->
                            val selected = editorState.cropMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onCropSelect(mode) },
                                label = { Text(mode.label) },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = BorderSubtle,
                                    selectedBorderColor = PureWhite
                                ),
                                modifier = Modifier.testTag("crop_chip_${mode.name}")
                            )
                        }
                    }
                }

                EditorTool.WATERMARK -> {
                    val wm = editorState.watermark
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Custom Watermark", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = if (wm.enabled) "Active overlay" else "OFF by default",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGray
                            )
                        }
                        Switch(
                            checked = wm.enabled,
                            onCheckedChange = onWatermarkToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = PureWhite,
                                uncheckedThumbColor = MutedGray,
                                uncheckedTrackColor = SurfaceHighest,
                                uncheckedBorderColor = BorderSubtle
                            ),
                            modifier = Modifier.testTag("watermark_toggle")
                        )
                    }

                    AnimatedVisibility(visible = wm.enabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (wm.imageUriString != null) "Change Image" else "Pick Image",
                                        color = PureWhite
                                    )
                                }
                                if (wm.imageUriString != null) {
                                    IconButton(onClick = onClearWatermarkImage) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear image", tint = MutedGray)
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = wm.textTag,
                                onValueChange = onWatermarkTextChange,
                                label = { Text("Custom Text") },
                                placeholder = { Text("e.g. @RektNinja") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PureWhite,
                                    unfocusedBorderColor = BorderSubtle,
                                    focusedLabelColor = PureWhite,
                                    unfocusedLabelColor = MutedGray,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("watermark_text_input")
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                WatermarkCorner.entries.forEach { corner ->
                                    val selected = wm.corner == corner
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onWatermarkCornerSelect(corner) },
                                        label = { Text(corner.label) },
                                        colors = chipColors,
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = BorderSubtle,
                                            selectedBorderColor = PureWhite
                                        ),
                                        modifier = Modifier.testTag("watermark_corner_${corner.name}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Size", style = MaterialTheme.typography.labelLarge, color = MutedGray)
                                Text("${String.format("%.1f", wm.sizeScale)}x", fontFamily = JetBrainsMonoFamily, color = PureWhite)
                            }
                            Slider(
                                value = wm.sizeScale,
                                onValueChange = onWatermarkSizeChange,
                                valueRange = 0.5f..2.0f,
                                colors = sliderColors
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Opacity", style = MaterialTheme.typography.labelLarge, color = MutedGray)
                                Text("${(wm.opacity * 100).roundToInt()}%", fontFamily = JetBrainsMonoFamily, color = PureWhite)
                            }
                            Slider(
                                value = wm.opacity,
                                onValueChange = onWatermarkOpacityChange,
                                valueRange = 0.15f..1.0f,
                                colors = sliderColors
                            )
                        }
                    }
                }

                EditorTool.COMPRESS -> {
                    if (isVideo) {
                        val estimate = CompressionCalculator.estimateVideoCompression(item, editorState)
                        Text("Video Size Compressor", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompressionPreset.entries.forEach { preset ->
                                val selected = editorState.compressionPreset == preset
                                FilterChip(
                                    selected = selected,
                                    onClick = { onPresetSelect(preset) },
                                    label = { Text(preset.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = PureWhite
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
                                    Text("Custom Target", style = MaterialTheme.typography.labelLarge, color = MutedGray)
                                    Text("${editorState.customTargetMb.roundToInt()} MB", fontFamily = JetBrainsMonoFamily, color = PureWhite)
                                }
                                Slider(
                                    value = editorState.customTargetMb,
                                    onValueChange = onCustomMbChange,
                                    valueRange = 2f..100f,
                                    colors = sliderColors,
                                    modifier = Modifier.testTag("custom_mb_slider")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VideoResolutionOption.entries.forEach { res ->
                                val selected = editorState.resolution == res
                                FilterChip(
                                    selected = selected,
                                    onClick = { onResolutionSelect(res) },
                                    label = { Text(res.label) },
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = PureWhite
                                    ),
                                    modifier = Modifier.testTag("res_${res.name}")
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QualityTier.entries.forEach { tier ->
                                val selected = editorState.qualityTier == tier
                                FilterChip(
                                    selected = selected,
                                    onClick = { onQualityTierSelect(tier) },
                                    label = { Text(tier.label) },
                                    colors = chipColors,
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = BorderSubtle,
                                        selectedBorderColor = PureWhite
                                    )
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.testTag("compression_estimate_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatBytes(estimate.originalBytes),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MutedGray
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "~${FormatUtils.formatBytes(estimate.estimatedBytes)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.testTag("estimated_compressed_size")
                                    )
                                }
                                Text(
                                    text = "${estimate.videoBitrateBps / 1000} kbps",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedGray
                                )
                            }
                        }
                    } else {
                        val estBytes = CompressionCalculator.estimateImageBytes(item, editorState)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("JPEG Quality", style = MaterialTheme.typography.labelLarge, color = MutedGray)
                            Text("${editorState.imageQualityPercent}%", fontFamily = JetBrainsMonoFamily, color = PureWhite)
                        }
                        Slider(
                            value = editorState.imageQualityPercent.toFloat(),
                            onValueChange = { onImageQualityChange(it.roundToInt()) },
                            valueRange = 30f..100f,
                            colors = sliderColors
                        )
                        Text(
                            text = "${FormatUtils.formatBytes(item.sizeBytes)} → ~${FormatUtils.formatBytes(estBytes)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }
}
