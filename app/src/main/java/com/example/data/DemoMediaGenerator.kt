package com.example.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.math.cos
import kotlin.math.sin

object DemoMediaGenerator {

    suspend fun createTestScreenshot(outputFile: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1280
            val height = 720
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawTacticalFrame(canvas, width, height, frameIndex = 42, totalFrames = 120)
            FileOutputStream(outputFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bitmap.recycle()
        }
    }

    suspend fun createTestVideo(outputFile: File): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 640
            val height = 360
            val fps = 24
            val durationSeconds = 5
            val totalFrames = fps * durationSeconds
            val bitRate = 1_600_000

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            try {
                for (frameIndex in 0 until totalFrames) {
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        drawTacticalFrame(canvas, width, height, frameIndex, totalFrames)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drainEncoder(encoder, muxer, bufferInfo, endOfStream = false, trackIndexHolder = { idx ->
                        if (idx >= 0) {
                            trackIndex = idx
                            muxerStarted = true
                        }
                    }, getTrackIndex = { trackIndex }, isMuxerStarted = { muxerStarted })
                }

                encoder.signalEndOfInputStream()
                drainEncoder(encoder, muxer, bufferInfo, endOfStream = true, trackIndexHolder = { idx ->
                    if (idx >= 0) {
                        trackIndex = idx
                        muxerStarted = true
                    }
                }, getTrackIndex = { trackIndex }, isMuxerStarted = { muxerStarted })
            } finally {
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
                runCatching { inputSurface.release() }
                if (muxerStarted) {
                    runCatching { muxer.stop() }
                }
                runCatching { muxer.release() }
            }
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        trackIndexHolder: (Int) -> Unit,
        getTrackIndex: () -> Int,
        isMuxerStarted: () -> Boolean
    ) {
        val timeoutUs = if (endOfStream) 10_000L else 2_000L
        var loops = 0
        while (loops < 60) {
            loops++
            val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!isMuxerStarted()) {
                        val newFormat = encoder.outputFormat
                        val idx = muxer.addTrack(newFormat)
                        muxer.start()
                        trackIndexHolder(idx)
                    }
                }
                outputBufferIndex >= 0 -> {
                    val encodedData: ByteBuffer? = encoder.getOutputBuffer(outputBufferIndex)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (bufferInfo.size > 0 && isMuxerStarted()) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(getTrackIndex(), encodedData, bufferInfo)
                        }
                    }
                    encoder.releaseOutputBuffer(outputBufferIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
    }

    private fun drawTacticalFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        frameIndex: Int,
        totalFrames: Int
    ) {
        val progress = frameIndex.toFloat() / totalFrames.coerceAtLeast(1).toFloat()
        canvas.drawColor(Color.rgb(10, 14, 22))

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(36, 0, 229, 255)
            strokeWidth = 1.5f
        }
        val step = width / 10f
        var x = 0f
        while (x <= width) {
            canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
            x += step
        }
        var y = 0f
        while (y <= height) {
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
            y += step
        }

        // Horizon arena box
        val arenaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 29, 44)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, height * 0.56f, width.toFloat(), height.toFloat(), arenaPaint)

        // Moving player silhouette target
        val targetX = width * (0.22f + 0.56f * (0.5f + 0.5f * sin(progress * 6.28f)))
        val targetY = height * (0.46f + 0.08f * cos(progress * 12.56f))
        val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 69, 58)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(targetX - 18f, targetY - 34f, targetX + 18f, targetY + 34f),
            8f,
            8f,
            targetPaint
        )

        // Crosshair
        val cx = width / 2f
        val cy = height / 2f
        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        canvas.drawCircle(cx, cy, 22f, crossPaint)
        canvas.drawLine(cx - 34f, cy, cx - 12f, cy, crossPaint)
        canvas.drawLine(cx + 12f, cy, cx + 34f, cy, crossPaint)
        canvas.drawLine(cx, cy - 34f, cx, cy - 12f, crossPaint)
        canvas.drawLine(cx, cy + 12f, cx, cy + 34f, crossPaint)

        // HUD Telemetry overlay
        val hudBg = Paint().apply { color = Color.argb(170, 0, 0, 0) }
        canvas.drawRoundRect(RectF(20f, 18f, 340f, 84f), 10f, 10f, hudBg)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textSize = 18f
        }
        canvas.drawText("MATCH REC • SUS_PLAYER_99", 34f, 46f, textPaint)
        val sec = (frameIndex / 24f)
        canvas.drawText(String.format("T+ %05.2fs  |  PING 28ms", sec), 34f, 72f, accentPaint)
    }
}
