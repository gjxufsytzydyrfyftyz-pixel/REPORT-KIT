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
import kotlin.math.max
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
            val frameDurationUs = 1_000_000L / fps
            val bitRate = 1_400_000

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
            var emittedFrames = 0L
            var lastPtsUs = -1L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drain(endOfStream: Boolean) {
                val timeoutUs = if (endOfStream) 20_000L else 2_000L
                val maxLoops = if (endOfStream) 300 else 60
                var loops = 0
                while (loops < maxLoops) {
                    loops++
                    val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
                    when {
                        outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                val newFormat = encoder.outputFormat
                                trackIndex = muxer.addTrack(newFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outputBufferIndex >= 0 -> {
                            val encodedData: ByteBuffer? = encoder.getOutputBuffer(outputBufferIndex)
                            val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (encodedData != null && !isConfig && bufferInfo.size > 0 && muxerStarted) {
                                val computedPts = emittedFrames * frameDurationUs
                                val monotonicPts = max(lastPtsUs + frameDurationUs, computedPts)
                                lastPtsUs = monotonicPts
                                emittedFrames++

                                val writeInfo = MediaCodec.BufferInfo().apply {
                                    offset = bufferInfo.offset
                                    size = bufferInfo.size
                                    presentationTimeUs = monotonicPts
                                    flags = bufferInfo.flags
                                }
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, encodedData, writeInfo)
                            }
                            encoder.releaseOutputBuffer(outputBufferIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            try {
                for (frameIndex in 0 until totalFrames) {
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        drawTacticalFrame(canvas, width, height, frameIndex, totalFrames)
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drain(endOfStream = false)
                }

                encoder.signalEndOfInputStream()
                drain(endOfStream = true)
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

    private fun drawTacticalFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        frameIndex: Int,
        totalFrames: Int
    ) {
        val progress = frameIndex.toFloat() / totalFrames.coerceAtLeast(1).toFloat()
        canvas.drawColor(Color.rgb(8, 8, 10))

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(32, 255, 255, 255)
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

        val arenaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 24)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, height * 0.56f, width.toFloat(), height.toFloat(), arenaPaint)

        val targetX = width * (0.22f + 0.56f * (0.5f + 0.5f * sin(progress * 6.28f)))
        val targetY = height * (0.46f + 0.08f * cos(progress * 12.56f))
        val targetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 245, 247)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(targetX - 18f, targetY - 34f, targetX + 18f, targetY + 34f),
            8f,
            8f,
            targetPaint
        )

        val cx = width / 2f
        val cy = height / 2f
        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = 3f
            style = Paint.Style.STROKE
        }
        canvas.drawCircle(cx, cy, 22f, crossPaint)
        canvas.drawLine(cx - 34f, cy, cx - 12f, cy, crossPaint)
        canvas.drawLine(cx + 12f, cy, cx + 34f, cy, crossPaint)
        canvas.drawLine(cx, cy - 34f, cx, cy - 12f, crossPaint)
        canvas.drawLine(cx, cy + 12f, cx, cy + 34f, crossPaint)

        val hudBg = Paint().apply { color = Color.argb(185, 0, 0, 0) }
        canvas.drawRoundRect(RectF(20f, 18f, 340f, 84f), 10f, 10f, hudBg)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 160, 168)
            textSize = 18f
        }
        canvas.drawText("MATCH REC • SUS_PLAYER_99", 34f, 46f, textPaint)
        val sec = frameIndex / 24f
        canvas.drawText(String.format("T+ %05.2fs  |  PING 28ms", sec), 34f, 72f, subPaint)
    }
}
