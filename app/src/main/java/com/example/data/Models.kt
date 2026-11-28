package com.example.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

enum class MediaKind {
    VIDEO,
    IMAGE
}

enum class StaticSplashStyle(val label: String) {
    MONKEY_LOGO("Monkey Logo"),
    MADE_BY_MONKEY("Made by Monkey")
}

enum class SaveDestinationMode(val label: String) {
    ASK("Ask"),
    VAULT_ONLY("Only Vault"),
    VAULT_AND_GALLERY("Gallery + Vault")
}

enum class EditorTool(val label: String) {
    TRIM("Trim"),
    SPEED("Speed"),
    AUDIO("Audio"),
    CROP("Crop"),
    WATERMARK("Watermark"),
    COMPRESS("Compress")
}

enum class CropMode(val label: String) {
    ORIGINAL("Original"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3"),
    RATIO_1_1("1:1"),
    CENTER_80("Center 80%")
}

enum class WatermarkCorner(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right")
}

enum class CompressionPreset(
    val label: String,
    val subtitle: String,
    val safeTargetMb: Double?
) {
    DISCORD_20MB("Discord (< 20 MB)", "18.5 MB safe cap", 18.5),
    CHAT_16MB("Chat (< 16 MB)", "14.8 MB safe cap", 14.8),
    BALANCED_720P("720p", "~2.5 Mbps HD", null),
    CUSTOM_MB("Custom MB", "Set exact target", null)
}

enum class VideoResolutionOption(val label: String, val targetHeight: Int?) {
    SOURCE("Source", null),
    RES_1080P("1080p", 1080),
    RES_720P("720p", 720),
    RES_480P("480p", 480),
    RES_360P("360p", 360)
}

enum class QualityTier(val label: String, val bitrateScale: Float) {
    HIGH("High", 1.15f),
    STANDARD("Standard", 1.0f),
    COMPACT("Compact", 0.78f)
}

data class WatermarkConfig(
    val enabled: Boolean = false,
    val imageUriString: String? = null,
    val textTag: String = "",
    val corner: WatermarkCorner = WatermarkCorner.BOTTOM_RIGHT,
    val sizeScale: Float = 1.0f,
    val opacity: Float = 0.85f
)

data class EditorSnapshot(
    val trimStartMs: Long,
    val trimEndMs: Long,
    val playbackSpeed: Float,
    val isMuted: Boolean,
    val cropMode: CropMode,
    val watermark: WatermarkConfig,
    val compressionPreset: CompressionPreset,
    val resolution: VideoResolutionOption,
    val qualityTier: QualityTier,
    val customTargetMb: Float,
    val imageQualityPercent: Int
)

data class EditorState(
    val selectedItemId: String? = null,
    val activeTool: EditorTool? = null,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val playheadMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isMuted: Boolean = false,
    val cropMode: CropMode = CropMode.ORIGINAL,
    val watermark: WatermarkConfig = WatermarkConfig(),
    val compressionPreset: CompressionPreset = CompressionPreset.DISCORD_20MB,
    val resolution: VideoResolutionOption = VideoResolutionOption.RES_720P,
    val qualityTier: QualityTier = QualityTier.STANDARD,
    val customTargetMb: Float = 12f,
    val imageQualityPercent: Int = 85,
    val overrideTimerHours: Int = 24,
    val isExporting: Boolean = false,
    val isCapturingFrame: Boolean = false,
    val exportProgress: Float = 0f,
    val exportError: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
) {
    fun toSnapshot(): EditorSnapshot = EditorSnapshot(
        trimStartMs = trimStartMs,
        trimEndMs = trimEndMs,
        playbackSpeed = playbackSpeed,
        isMuted = isMuted,
        cropMode = cropMode,
        watermark = watermark,
        compressionPreset = compressionPreset,
        resolution = resolution,
        qualityTier = qualityTier,
        customTargetMb = customTargetMb,
        imageQualityPercent = imageQualityPercent
    )

    fun applySnapshot(snapshot: EditorSnapshot): EditorState = copy(
        trimStartMs = snapshot.trimStartMs,
        trimEndMs = snapshot.trimEndMs,
        playbackSpeed = snapshot.playbackSpeed,
        isMuted = snapshot.isMuted,
        cropMode = snapshot.cropMode,
        watermark = snapshot.watermark,
        compressionPreset = snapshot.compressionPreset,
        resolution = snapshot.resolution,
        qualityTier = snapshot.qualityTier,
        customTargetMb = snapshot.customTargetMb,
        imageQualityPercent = snapshot.imageQualityPercent
    )
}

data class CompressionEstimate(
    val originalBytes: Long,
    val estimatedBytes: Long,
    val videoBitrateBps: Int,
    val audioBitrateBps: Int,
    val effectiveDurationSec: Double,
    val reductionPercent: Int,
    val exceedsTargetWarning: Boolean
)

data class UserSettings(
    val splashAnimationEnabled: Boolean = true,
    val staticSplashStyle: StaticSplashStyle = StaticSplashStyle.MONKEY_LOGO,
    val firstLaunchWarningAcknowledged: Boolean = false,
    val defaultTimerHours: Int = 24,
    val defaultReporterId: String = "",
    val deleteSourceAfterExport: Boolean = false,
    val saveDestinationMode: SaveDestinationMode = SaveDestinationMode.ASK
)

object CompressionCalculator {
    const val SANDBOX_LIMIT_BYTES: Long = 1_000_000_000L // Strict 1.00 GB
    const val NEAR_LIMIT_THRESHOLD: Float = 0.80f
    const val EXPIRING_SOON_MS: Long = 2L * 3_600_000L

    fun estimateVideoCompression(
        item: SandboxMediaEntity,
        state: EditorState
    ): CompressionEstimate {
        val rawTrimMs = max(500L, (state.trimEndMs - state.trimStartMs).takeIf { it > 0L } ?: max(1000L, item.durationMs))
        val effectiveDurationSec = max(0.5, (rawTrimMs / 1000.0) / state.playbackSpeed.toDouble())
        val audioBitrate = if (state.isMuted) 0 else when (state.compressionPreset) {
            CompressionPreset.CHAT_16MB -> 64_000
            CompressionPreset.DISCORD_20MB -> 96_000
            else -> 128_000
        }

        val targetCapMb: Double? = when (state.compressionPreset) {
            CompressionPreset.DISCORD_20MB -> 18.5
            CompressionPreset.CHAT_16MB -> 14.8
            CompressionPreset.CUSTOM_MB -> state.customTargetMb.toDouble().coerceIn(2.0, 100.0) * 0.94
            CompressionPreset.BALANCED_720P -> null
        }

        val resCapBps = when (state.resolution) {
            VideoResolutionOption.SOURCE -> 4_500_000
            VideoResolutionOption.RES_1080P -> 4_000_000
            VideoResolutionOption.RES_720P -> 2_400_000
            VideoResolutionOption.RES_480P -> 1_300_000
            VideoResolutionOption.RES_360P -> 750_000
        }

        val sourceBitrateBps = if (item.durationMs > 0L) {
            ((item.sizeBytes * 8.0) / (item.durationMs / 1000.0)).toInt().coerceIn(400_000, 18_000_000)
        } else {
            3_000_000
        }

        val desiredVideoBps = if (targetCapMb != null) {
            val targetBits = targetCapMb * 1_000_000.0 * 8.0
            val totalBps = (targetBits / effectiveDurationSec).toInt()
            val candidate = ((totalBps - audioBitrate) * state.qualityTier.bitrateScale).toInt()
            candidate.coerceIn(180_000, min(resCapBps, 8_000_000))
        } else {
            (min(sourceBitrateBps, resCapBps) * state.qualityTier.bitrateScale)
                .toInt()
                .coerceIn(250_000, 8_000_000)
        }

        val estimatedTotalBytes = (((desiredVideoBps.toDouble() + audioBitrate.toDouble()) * effectiveDurationSec) / 8.0)
            .roundToLong()
            .coerceAtLeast(35_000L)

        val exceedsWarning = targetCapMb != null && estimatedTotalBytes > (targetCapMb * 1_000_000.0 * 1.05)
        val reduction = if (item.sizeBytes > 0L) {
            (((item.sizeBytes - estimatedTotalBytes).toDouble() / item.sizeBytes.toDouble()) * 100.0)
                .toInt()
                .coerceIn(-200, 99)
        } else 0

        return CompressionEstimate(
            originalBytes = item.sizeBytes,
            estimatedBytes = estimatedTotalBytes,
            videoBitrateBps = desiredVideoBps,
            audioBitrateBps = audioBitrate,
            effectiveDurationSec = effectiveDurationSec,
            reductionPercent = reduction,
            exceedsTargetWarning = exceedsWarning
        )
    }

    fun estimateImageBytes(item: SandboxMediaEntity, state: EditorState): Long {
        val cropFactor = when (state.cropMode) {
            CropMode.ORIGINAL -> 1.0
            CropMode.RATIO_16_9 -> 0.82
            CropMode.RATIO_4_3 -> 0.85
            CropMode.RATIO_1_1 -> 0.68
            CropMode.CENTER_80 -> 0.64
        }
        val qualityFactor = (state.imageQualityPercent / 100.0).coerceIn(0.25, 1.0)
        return (item.sizeBytes * cropFactor * qualityFactor).roundToLong().coerceAtLeast(18_000L)
    }
}

object FormatUtils {
    fun formatBytes(bytes: Long): String {
        val safe = max(0L, bytes)
        return when {
            safe >= 1_000_000_000L -> String.format("%.2f GB", safe / 1_000_000_000.0)
            safe >= 1_000_000L -> String.format("%.1f MB", safe / 1_000_000.0)
            safe >= 1_000L -> String.format("%.0f KB", safe / 1_000.0)
            else -> "$safe B"
        }
    }

    fun formatBytesCompact(bytes: Long): String {
        val safe = max(0L, bytes)
        return when {
            safe >= 1_000_000_000L -> String.format("%.2f GB", safe / 1_000_000_000.0)
            safe >= 100_000_000L -> String.format("%.0f MB", safe / 1_000_000.0)
            safe >= 1_000_000L -> String.format("%.1f MB", safe / 1_000_000.0)
            safe >= 1_000L -> String.format("%.0f KB", safe / 1_000.0)
            else -> "$safe B"
        }
    }

    fun formatRemainingTime(expiresAtMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = max(0L, expiresAtMillis - nowMillis)
        val totalMinutes = diff / 60_000L
        val days = totalMinutes / (60L * 24L)
        val hours = (totalMinutes % (60L * 24L)) / 60L
        val minutes = totalMinutes % 60L
        return when {
            diff <= 0L -> "Expired"
            days > 0L -> "${days}d ${String.format("%02d", hours)}h"
            hours > 0L -> "${hours}h ${minutes}m"
            else -> "${max(1L, minutes)}m"
        }
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = max(0L, ms / 1000L)
        val minutes = totalSec / 60L
        val seconds = totalSec % 60L
        val tenths = (ms % 1000L) / 100L
        return String.format("%d:%02d.%d", minutes, seconds, tenths)
    }

    fun formatTimecodeMs(ms: Long): String {
        val safe = max(0L, ms)
        val totalSec = safe / 1000L
        val minutes = totalSec / 60L
        val seconds = totalSec % 60L
        val centis = (safe % 1000L) / 10L
        return String.format("%d:%02d.%02d", minutes, seconds, centis)
    }

    fun formatTimerHours(hours: Int): String {
        return when {
            hours >= 24 && hours % 24 == 0 -> "${hours / 24}d"
            else -> "${hours}h"
        }
    }
}
