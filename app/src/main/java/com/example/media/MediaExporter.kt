package com.example.media

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Crop
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.CompressionCalculator
import com.example.data.CompressionEstimate
import com.example.data.CropMode
import com.example.data.EditorState
import com.example.data.SandboxMediaEntity
import com.example.data.WatermarkCorner
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.abs

object MediaExporter {

    @OptIn(UnstableApi::class)
    suspend fun exportVideo(
        context: Context,
        sourceItem: SandboxMediaEntity,
        outputFile: File,
        editorState: EditorState,
        estimate: CompressionEstimate,
        onProgress: (Float) -> Unit
    ): Result<File> {
        return suspendCancellableCoroutine { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            mainHandler.post {
                try {
                    val sourceFile = File(sourceItem.filePath)
                    if (!sourceFile.exists()) {
                        if (continuation.isActive) {
                            continuation.resume(Result.failure(IllegalStateException("Source video missing from sandbox.")))
                        }
                        return@post
                    }

                    val itemBuilder = MediaItem.Builder()
                        .setUri(Uri.fromFile(sourceFile))

                    val hasTrim = sourceItem.durationMs > 0L &&
                        (editorState.trimStartMs > 50L ||
                            (editorState.trimEndMs > editorState.trimStartMs &&
                                editorState.trimEndMs < sourceItem.durationMs - 50L))

                    if (hasTrim) {
                        itemBuilder.setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(editorState.trimStartMs.coerceAtLeast(0L))
                                .setEndPositionMs(
                                    editorState.trimEndMs.coerceAtLeast(editorState.trimStartMs + 250L)
                                )
                                .build()
                        )
                    }

                    val audioProcessors = mutableListOf<AudioProcessor>()
                    val videoEffects = mutableListOf<Effect>()

                    // 1. Crop
                    if (editorState.cropMode != CropMode.ORIGINAL && sourceItem.width > 0 && sourceItem.height > 0) {
                        WatermarkRenderer.computeMedia3CropNdc(
                            sourceItem.width,
                            sourceItem.height,
                            editorState.cropMode
                        )?.let { ndc ->
                            videoEffects.add(Crop(ndc[0], ndc[1], ndc[2], ndc[3]))
                        }
                    }

                    // 2. Speed change
                    if (abs(editorState.playbackSpeed - 1.0f) > 0.02f) {
                        val speed = editorState.playbackSpeed.coerceIn(0.5f, 2.0f)
                        val speedProvider = object : SpeedProvider {
                            override fun getSpeed(timeUs: Long): Float = speed
                            override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                        }
                        val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                        if (!editorState.isMuted) {
                            audioProcessors.add(speedPair.first)
                        }
                        videoEffects.add(speedPair.second)
                    }

                    // 3. Resolution cap
                    editorState.resolution.targetHeight?.let { targetH ->
                        if (sourceItem.height <= 0 || targetH < sourceItem.height) {
                            videoEffects.add(Presentation.createForHeight(targetH))
                        }
                    }

                    // 4. Watermark Overlay
                    val overlayBmp = WatermarkRenderer.buildWatermarkOverlayBitmap(
                        context = context,
                        config = editorState.watermark,
                        referenceShortSidePx = editorState.resolution.targetHeight ?: 720
                    )
                    if (overlayBmp != null) {
                        val anchorX = when (editorState.watermark.corner) {
                            WatermarkCorner.TOP_LEFT, WatermarkCorner.BOTTOM_LEFT -> -0.92f
                            WatermarkCorner.TOP_RIGHT, WatermarkCorner.BOTTOM_RIGHT -> 0.92f
                        }
                        val anchorY = when (editorState.watermark.corner) {
                            WatermarkCorner.TOP_LEFT, WatermarkCorner.TOP_RIGHT -> 0.90f
                            WatermarkCorner.BOTTOM_LEFT, WatermarkCorner.BOTTOM_RIGHT -> -0.90f
                        }
                        val overlaySettings = StaticOverlaySettings.Builder()
                            .setBackgroundFrameAnchor(anchorX, anchorY)
                            .setOverlayFrameAnchor(anchorX, anchorY)
                            .build()
                        val bitmapOverlay = BitmapOverlay.createStaticBitmapOverlay(overlayBmp, overlaySettings)
                        videoEffects.add(OverlayEffect(listOf(bitmapOverlay)))
                    }

                    val editedMediaItem = EditedMediaItem.Builder(itemBuilder.build())
                        .setRemoveAudio(editorState.isMuted)
                        .setEffects(Effects(audioProcessors, videoEffects))
                        .build()

                    val encoderFactory = DefaultEncoderFactory.Builder(context)
                        .setEnableFallback(true)
                        .setRequestedVideoEncoderSettings(
                            VideoEncoderSettings.Builder()
                                .setBitrate(estimate.videoBitrateBps)
                                .build()
                        )
                        .build()

                    var progressPollingActive = true
                    val progressHolder = ProgressHolder()

                    val transformer = Transformer.Builder(context)
                        .setVideoMimeType(MimeTypes.VIDEO_H264)
                        .setEncoderFactory(encoderFactory)
                        .addListener(object : Transformer.Listener {
                            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                progressPollingActive = false
                                onProgress(1f)
                                if (continuation.isActive) {
                                    continuation.resume(Result.success(outputFile))
                                }
                            }

                            override fun onError(
                                composition: Composition,
                                exportResult: ExportResult,
                                exportException: ExportException
                            ) {
                                progressPollingActive = false
                                outputFile.delete()
                                if (continuation.isActive) {
                                    continuation.resume(Result.failure(exportException))
                                }
                            }
                        })
                        .build()

                    transformer.start(editedMediaItem, outputFile.absolutePath)

                    val progressRunnable = object : Runnable {
                        override fun run() {
                            if (!progressPollingActive || !continuation.isActive) return
                            val state = transformer.getProgress(progressHolder)
                            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                                onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                            }
                            if (state != Transformer.PROGRESS_STATE_NOT_STARTED && progressPollingActive) {
                                mainHandler.postDelayed(this, 250L)
                            }
                        }
                    }
                    mainHandler.postDelayed(progressRunnable, 250L)

                    continuation.invokeOnCancellation {
                        progressPollingActive = false
                        mainHandler.post {
                            runCatching { transformer.cancel() }
                            outputFile.delete()
                        }
                    }
                } catch (e: Exception) {
                    outputFile.delete()
                    if (continuation.isActive) {
                        continuation.resume(Result.failure(e))
                    }
                }
            }
        }
    }

    fun buildCompressionSummaryLabel(item: SandboxMediaEntity, state: EditorState, finalBytes: Long): String {
        val kind = if (item.mediaType == "VIDEO") {
            val presetShort = when (state.compressionPreset) {
                com.example.data.CompressionPreset.DISCORD_20MB -> "Discord <20MB"
                com.example.data.CompressionPreset.CHAT_16MB -> "Chat <16MB"
                com.example.data.CompressionPreset.BALANCED_720P -> "Balanced"
                com.example.data.CompressionPreset.CUSTOM_MB -> "Custom"
            }
            "$presetShort • ${state.resolution.label}"
        } else {
            "${state.cropMode.label} • Q${state.imageQualityPercent}"
        }
        val sizeTxt = com.example.data.FormatUtils.formatBytes(finalBytes)
        return "$kind ($sizeTxt)"
    }
}
