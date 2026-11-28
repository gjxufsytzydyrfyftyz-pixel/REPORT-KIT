package com.example.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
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
import androidx.media3.transformer.DefaultMuxer
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.InAppMp4Muxer
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.data.CompressionEstimate
import com.example.data.CompressionPreset
import com.example.data.CropMode
import com.example.data.EditorState
import com.example.data.FormatUtils
import com.example.data.SandboxMediaEntity
import com.example.data.WatermarkCorner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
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
        val sourceFile = File(sourceItem.filePath)
        if (!sourceFile.exists()) {
            return Result.failure(IllegalStateException("Source video missing from sandbox."))
        }

        // Tier 1: Full Media3 Transformer with InAppMp4Muxer & infinite muxer sample delay (prevents emulator timeout)
        val tier1 = runTransformerPass(
            context = context,
            sourceItem = sourceItem,
            sourceFile = sourceFile,
            outputFile = outputFile,
            editorState = editorState,
            targetBitrateBps = estimate.videoBitrateBps,
            useFrameworkMuxer = false,
            includeEffects = true,
            forceMuteAudio = editorState.isMuted,
            onProgress = onProgress
        )
        if (tier1.isSuccess) return tier1

        // Tier 2: Retry with FrameworkMuxer (DefaultMuxer) + auto encoder settings (handles InAppMp4Muxer / bitrate quirks)
        outputFile.delete()
        onProgress(0.15f)
        val tier2 = runTransformerPass(
            context = context,
            sourceItem = sourceItem,
            sourceFile = sourceFile,
            outputFile = outputFile,
            editorState = editorState,
            targetBitrateBps = null,
            useFrameworkMuxer = true,
            includeEffects = true,
            forceMuteAudio = editorState.isMuted,
            onProgress = onProgress
        )
        if (tier2.isSuccess) return tier2

        // Tier 3: Retry minimal Transformer without GL effects (recovers from emulator SwiftShader GL/codec failures)
        outputFile.delete()
        onProgress(0.25f)
        val tier3 = runTransformerPass(
            context = context,
            sourceItem = sourceItem,
            sourceFile = sourceFile,
            outputFile = outputFile,
            editorState = editorState,
            targetBitrateBps = null,
            useFrameworkMuxer = true,
            includeEffects = false,
            forceMuteAudio = true,
            onProgress = onProgress
        )
        if (tier3.isSuccess) return tier3

        // Tier 4: Pure Android MediaExtractor + MediaMuxer fallback (guaranteed trim/mute export on any emulator)
        outputFile.delete()
        onProgress(0.55f)
        val remuxResult = remuxWithMediaMuxer(
            sourceFile = sourceFile,
            outputFile = outputFile,
            sourceDurationMs = sourceItem.durationMs,
            trimStartMs = editorState.trimStartMs,
            trimEndMs = editorState.trimEndMs,
            muteAudio = editorState.isMuted
        )
        if (remuxResult.isSuccess) {
            onProgress(1f)
            return remuxResult
        }

        // Surface original informative failure if all tiers fail
        return tier1
    }

    @OptIn(UnstableApi::class)
    private suspend fun runTransformerPass(
        context: Context,
        sourceItem: SandboxMediaEntity,
        sourceFile: File,
        outputFile: File,
        editorState: EditorState,
        targetBitrateBps: Int?,
        useFrameworkMuxer: Boolean,
        includeEffects: Boolean,
        forceMuteAudio: Boolean,
        onProgress: (Float) -> Unit
    ): Result<File> {
        return suspendCancellableCoroutine { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            mainHandler.post {
                try {
                    val itemBuilder = MediaItem.Builder()
                        .setUri(Uri.fromFile(sourceFile))

                    val safeDuration = sourceItem.durationMs
                    val clampedStart = editorState.trimStartMs.coerceIn(0L, (safeDuration - 250L).coerceAtLeast(0L))
                    val clampedEnd = if (safeDuration > 0L) {
                        val minEnd = (clampedStart + 250L).coerceAtMost(safeDuration)
                        editorState.trimEndMs.coerceIn(minEnd, safeDuration)
                    } else {
                        editorState.trimEndMs.coerceAtLeast(clampedStart + 250L)
                    }

                    val hasTrim = safeDuration > 300L &&
                        (clampedStart > 50L || (clampedEnd > clampedStart && clampedEnd < safeDuration - 50L))

                    if (hasTrim) {
                        itemBuilder.setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(clampedStart)
                                .setEndPositionMs(clampedEnd.coerceAtLeast(clampedStart + 250L))
                                .build()
                        )
                    }

                    val audioProcessors = mutableListOf<AudioProcessor>()
                    val videoEffects = mutableListOf<Effect>()

                    if (includeEffects) {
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
                            if (!forceMuteAudio) {
                                audioProcessors.add(speedPair.first)
                            }
                            videoEffects.add(speedPair.second)
                        }

                        // 3. Resolution cap
                        editorState.resolution.targetHeight?.let { targetH ->
                            if (sourceItem.height > 0 && targetH < sourceItem.height) {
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
                    }

                    val editedMediaItem = EditedMediaItem.Builder(itemBuilder.build())
                        .setRemoveAudio(forceMuteAudio)
                        .setEffects(Effects(audioProcessors, videoEffects))
                        .build()

                    val compositionBuilder = Composition.Builder(EditedMediaItemSequence(editedMediaItem))
                    if (useFrameworkMuxer) {
                        compositionBuilder.setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
                    }
                    val composition = compositionBuilder.build()

                    val encoderFactoryBuilder = DefaultEncoderFactory.Builder(context)
                        .setEnableFallback(true)
                    if (targetBitrateBps != null) {
                        encoderFactoryBuilder.setRequestedVideoEncoderSettings(
                            VideoEncoderSettings.Builder()
                                .setBitrate(targetBitrateBps)
                                .build()
                        )
                    }

                    var progressPollingActive = true
                    val progressHolder = ProgressHolder()

                    val transformerBuilder = Transformer.Builder(context)
                        .setVideoMimeType(MimeTypes.VIDEO_H264)
                        .setEncoderFactory(encoderFactoryBuilder.build())
                        .setMaxDelayBetweenMuxerSamplesMs(C.TIME_UNSET)
                        .setMuxerFactory(
                            if (useFrameworkMuxer) DefaultMuxer.Factory() else InAppMp4Muxer.Factory()
                        )
                        .addListener(object : Transformer.Listener {
                            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                progressPollingActive = false
                                onProgress(1f)
                                if (continuation.isActive) {
                                    if (outputFile.exists() && outputFile.length() > 0L) {
                                        continuation.resume(Result.success(outputFile))
                                    } else {
                                        continuation.resume(Result.failure(IllegalStateException("Muxer produced empty output file.")))
                                    }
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

                    val transformer = transformerBuilder.build()
                    transformer.start(composition, outputFile.absolutePath)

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

    private suspend fun remuxWithMediaMuxer(
        sourceFile: File,
        outputFile: File,
        sourceDurationMs: Long,
        trimStartMs: Long,
        trimEndMs: Long,
        muteAudio: Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val extractor = MediaExtractor()
            extractor.setDataSource(sourceFile.absolutePath)

            val trackMap = mutableMapOf<Int, Int>()
            val trackLastPtsUs = mutableMapOf<Int, Long>()
            var muxer: MediaMuxer? = null
            var muxerStarted = false

            try {
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                var maxBufferSize = 256 * 1024

                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                    val isVideo = mime.startsWith("video/")
                    val isAudio = mime.startsWith("audio/") && !muteAudio
                    if (isVideo || isAudio) {
                        val dstTrack = muxer.addTrack(format)
                        trackMap[i] = dstTrack
                        trackLastPtsUs[i] = -1L
                        extractor.selectTrack(i)
                        if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                            maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                        }
                    }
                }

                if (trackMap.isEmpty()) {
                    error("No playable tracks found in source clip.")
                }

                val startUs = trimStartMs.coerceAtLeast(0L) * 1000L
                val endUs = if (sourceDurationMs > 0L && trimEndMs > trimStartMs && trimEndMs < sourceDurationMs) {
                    trimEndMs * 1000L
                } else {
                    Long.MAX_VALUE
                }

                if (startUs > 0L) {
                    extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                }

                muxer.start()
                muxerStarted = true

                val buffer = ByteBuffer.allocate(maxBufferSize)
                val info = MediaCodec.BufferInfo()

                while (true) {
                    val srcTrack = extractor.sampleTrackIndex
                    if (srcTrack < 0) break

                    val samplePtsUs = extractor.sampleTime
                    if (samplePtsUs > endUs) {
                        break
                    }

                    val dstTrack = trackMap[srcTrack]
                    if (dstTrack == null) {
                        extractor.advance()
                        continue
                    }

                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break

                    val prevPts = trackLastPtsUs[srcTrack] ?: -1L
                    val adjustedPts = (samplePtsUs - startUs).coerceAtLeast(0L)
                    val monotonicPts = if (adjustedPts <= prevPts) prevPts + 1L else adjustedPts
                    trackLastPtsUs[srcTrack] = monotonicPts

                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = monotonicPts
                    @Suppress("WrongConstant")
                    info.flags = extractor.sampleFlags
                    buffer.position(0)
                    buffer.limit(size)

                    muxer.writeSampleData(dstTrack, buffer, info)
                    extractor.advance()
                }
            } finally {
                runCatching { extractor.release() }
                if (muxerStarted) {
                    runCatching { muxer?.stop() }
                }
                runCatching { muxer?.release() }
            }

            if (!outputFile.exists() || outputFile.length() <= 0L) {
                error("Fallback muxer produced empty file.")
            }
            outputFile
        }
    }

    fun buildCompressionSummaryLabel(item: SandboxMediaEntity, state: EditorState, finalBytes: Long): String {
        val kind = if (item.mediaType == "VIDEO") {
            val presetShort = when (state.compressionPreset) {
                CompressionPreset.DISCORD_20MB -> "Discord <20MB"
                CompressionPreset.CHAT_16MB -> "Chat <16MB"
                CompressionPreset.BALANCED_720P -> "720p"
                CompressionPreset.CUSTOM_MB -> "Custom"
            }
            "$presetShort • ${state.resolution.label}"
        } else {
            "${state.cropMode.label} • Q${state.imageQualityPercent}"
        }
        val sizeTxt = FormatUtils.formatBytes(finalBytes)
        return "$kind ($sizeTxt)"
    }
}
