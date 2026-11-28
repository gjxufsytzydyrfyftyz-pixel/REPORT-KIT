package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.CropMode
import com.example.data.WatermarkConfig
import com.example.data.WatermarkCorner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

object WatermarkRenderer {

    fun buildWatermarkOverlayBitmap(
        context: Context,
        config: WatermarkConfig,
        referenceShortSidePx: Int = 720
    ): Bitmap? {
        if (!config.enabled) return null
        val userBitmap = config.imageUriString?.let { uriStr ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
        val text = config.textTag.trim()
        if (userBitmap == null && text.isEmpty()) return null

        val scale = config.sizeScale.coerceIn(0.5f, 2.0f)
        val padding = (14f * scale).roundToInt()
        val gap = if (userBitmap != null && text.isNotEmpty()) (10f * scale).roundToInt() else 0

        val iconTargetH = ((referenceShortSidePx * 0.08f) * scale).roundToInt().coerceIn(28, 220)
        val scaledUserBitmap = userBitmap?.let { bmp ->
            val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            val w = (iconTargetH * ratio).roundToInt().coerceAtLeast(20)
            Bitmap.createScaledBitmap(bmp, w, iconTargetH, true).also {
                if (it !== bmp) bmp.recycle()
            }
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (referenceShortSidePx * 0.036f) * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1.5f, Color.argb(200, 0, 0, 0))
        }
        val textBounds = Rect()
        if (text.isNotEmpty()) {
            textPaint.getTextBounds(text, 0, text.length, textBounds)
        }

        val contentW = (scaledUserBitmap?.width ?: 0) + gap + (if (text.isNotEmpty()) textBounds.width() + 8 else 0)
        val contentH = maxOf(scaledUserBitmap?.height ?: 0, textBounds.height() + 8)
        val totalW = (contentW + padding * 2).coerceAtLeast(32)
        val totalH = (contentH + padding * 2).coerceAtLeast(32)

        val result = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        val alphaInt = (config.opacity.coerceIn(0.15f, 1.0f) * 255f).roundToInt()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((alphaInt * 0.65f).roundToInt(), 13, 13, 13)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb((alphaInt * 0.55f).roundToInt(), 255, 255, 255)
        }
        val rect = RectF(1f, 1f, totalW - 1f, totalH - 1f)
        canvas.drawRoundRect(rect, 12f * scale, 12f * scale, bgPaint)
        canvas.drawRoundRect(rect, 12f * scale, 12f * scale, borderPaint)

        var cursorX = padding.toFloat()
        if (scaledUserBitmap != null) {
            val iconTop = (totalH - scaledUserBitmap.height) / 2f
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = alphaInt }
            canvas.drawBitmap(scaledUserBitmap, cursorX, iconTop, bmpPaint)
            cursorX += scaledUserBitmap.width + gap
            scaledUserBitmap.recycle()
        }

        if (text.isNotEmpty()) {
            textPaint.alpha = alphaInt
            val fm = textPaint.fontMetrics
            val baseline = (totalH - (fm.bottom + fm.top)) / 2f
            canvas.drawText(text, cursorX, baseline, textPaint)
        }

        return result
    }

    fun computeCropRect(width: Int, height: Int, cropMode: CropMode): Rect {
        return when (cropMode) {
            CropMode.ORIGINAL -> Rect(0, 0, width, height)
            CropMode.CENTER_80 -> {
                val cw = (width * 0.8f).roundToInt()
                val ch = (height * 0.8f).roundToInt()
                val left = (width - cw) / 2
                val top = (height - ch) / 2
                Rect(left, top, left + cw, top + ch)
            }
            CropMode.RATIO_16_9 -> aspectCropRect(width, height, 16f / 9f)
            CropMode.RATIO_4_3 -> aspectCropRect(width, height, 4f / 3f)
            CropMode.RATIO_1_1 -> aspectCropRect(width, height, 1f)
        }
    }

    private fun aspectCropRect(width: Int, height: Int, targetRatio: Float): Rect {
        val currentRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
        return if (currentRatio > targetRatio) {
            val newW = (height * targetRatio).roundToInt().coerceAtMost(width)
            val left = (width - newW) / 2
            Rect(left, 0, left + newW, height)
        } else {
            val newH = (width / targetRatio).roundToInt().coerceAtMost(height)
            val top = (height - newH) / 2
            Rect(0, top, width, top + newH)
        }
    }

    fun computeMedia3CropNdc(width: Int, height: Int, cropMode: CropMode): FloatArray? {
        if (cropMode == CropMode.ORIGINAL || width <= 0 || height <= 0) return null
        val rect = computeCropRect(width, height, cropMode)
        val left = (rect.left.toFloat() / width) * 2f - 1f
        val right = (rect.right.toFloat() / width) * 2f - 1f
        val topNdc = 1f - (rect.top.toFloat() / height) * 2f
        val bottomNdc = 1f - (rect.bottom.toFloat() / height) * 2f
        return floatArrayOf(left, right, bottomNdc, topNdc)
    }

    suspend fun captureVideoFrame(
        context: Context,
        sourceFile: File,
        playheadMs: Long,
        outputFile: File,
        cropMode: CropMode,
        watermark: WatermarkConfig,
        qualityPercent: Int = 92
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            val rawFrame = try {
                retriever.setDataSource(sourceFile.absolutePath)
                val timeUs = playheadMs.coerceAtLeast(0L) * 1000L
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                    ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: error("Unable to extract video frame at playhead.")
            } finally {
                runCatching { retriever.release() }
            }

            saveBitmapWithCropAndWatermark(
                context = context,
                original = rawFrame,
                outputFile = outputFile,
                cropMode = cropMode,
                watermark = watermark,
                qualityPercent = qualityPercent
            )
        }
    }

    suspend fun processAndSaveImage(
        context: Context,
        sourceFile: File,
        outputFile: File,
        cropMode: CropMode,
        watermark: WatermarkConfig,
        qualityPercent: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val original = BitmapFactory.decodeFile(sourceFile.absolutePath)
                ?: error("Unable to decode screenshot file.")
            saveBitmapWithCropAndWatermark(
                context = context,
                original = original,
                outputFile = outputFile,
                cropMode = cropMode,
                watermark = watermark,
                qualityPercent = qualityPercent
            )
        }
    }

    private fun saveBitmapWithCropAndWatermark(
        context: Context,
        original: Bitmap,
        outputFile: File,
        cropMode: CropMode,
        watermark: WatermarkConfig,
        qualityPercent: Int
    ) {
        val cropRect = computeCropRect(original.width, original.height, cropMode)
        val cropped = Bitmap.createBitmap(
            original,
            cropRect.left.coerceIn(0, original.width - 1),
            cropRect.top.coerceIn(0, original.height - 1),
            cropRect.width().coerceAtLeast(1),
            cropRect.height().coerceAtLeast(1)
        ).copy(Bitmap.Config.ARGB_8888, true)

        if (original !== cropped) {
            original.recycle()
        }

        val overlay = buildWatermarkOverlayBitmap(
            context = context,
            config = watermark,
            referenceShortSidePx = min(cropped.width, cropped.height)
        )
        if (overlay != null) {
            val canvas = Canvas(cropped)
            val margin = (min(cropped.width, cropped.height) * 0.03f).coerceAtLeast(12f)
            val x = when (watermark.corner) {
                WatermarkCorner.TOP_LEFT, WatermarkCorner.BOTTOM_LEFT -> margin
                WatermarkCorner.TOP_RIGHT, WatermarkCorner.BOTTOM_RIGHT ->
                    (cropped.width - overlay.width - margin).coerceAtLeast(0f)
            }
            val y = when (watermark.corner) {
                WatermarkCorner.TOP_LEFT, WatermarkCorner.TOP_RIGHT -> margin
                WatermarkCorner.BOTTOM_LEFT, WatermarkCorner.BOTTOM_RIGHT ->
                    (cropped.height - overlay.height - margin).coerceAtLeast(0f)
            }
            canvas.drawBitmap(overlay, x, y, null)
            overlay.recycle()
        }

        FileOutputStream(outputFile).use { fos ->
            cropped.compress(Bitmap.CompressFormat.JPEG, qualityPercent.coerceIn(30, 100), fos)
        }
        cropped.recycle()
    }
}
