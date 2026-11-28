package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed class ImportResult {
    data class Success(val item: SandboxMediaEntity) : ImportResult()
    data class SandboxFull(val usedBytes: Long, val incomingBytes: Long) : ImportResult()
    data class Error(val message: String) : ImportResult()
}

class SandboxRepository(private val context: Context) {

    private val db = SandboxDatabase.getInstance(context)
    private val mediaDao = db.mediaDao()
    private val bundleDao = db.bundleDao()

    private val sandboxDir: File by lazy {
        File(context.filesDir, "sandbox").apply { mkdirs() }
    }
    private val thumbsDir: File by lazy {
        File(context.filesDir, "thumbs").apply { mkdirs() }
    }
    private val bundlesDir: File by lazy {
        File(context.filesDir, "bundles").apply { mkdirs() }
    }

    val allMediaFlow: Flow<List<SandboxMediaEntity>> = mediaDao.observeAllMedia()
    val allBundlesFlow: Flow<List<ReportBundleEntity>> = bundleDao.observeAllBundles()

    suspend fun getMediaById(id: String): SandboxMediaEntity? = mediaDao.getById(id)

    suspend fun currentSandboxUsedBytes(): Long = withContext(Dispatchers.IO) {
        val mediaBytes = mediaDao.getAllMediaOldestFirst().sumOf { item ->
            File(item.filePath).takeIf { it.exists() }?.length() ?: item.sizeBytes
        }
        val bundleBytes = bundlesDir.listFiles()?.sumOf { it.length() } ?: 0L
        mediaBytes + bundleBytes
    }

    suspend fun importFromPhotoPicker(
        uri: Uri,
        kind: MediaKind,
        timerHours: Int
    ): ImportResult = withContext(Dispatchers.IO) {
        try {
            purgeExpiredItems()
            val (displayName, queriedSize) = queryUriMetadata(uri, kind)
            val usedBytes = currentSandboxUsedBytes()
            if (queriedSize > 0L && usedBytes + queriedSize > CompressionCalculator.SANDBOX_LIMIT_BYTES) {
                return@withContext ImportResult.SandboxFull(usedBytes, queriedSize)
            }

            val id = UUID.randomUUID().toString()
            val ext = if (kind == MediaKind.VIDEO) "mp4" else "jpg"
            val destFile = File(sandboxDir, "${id}.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var totalCopied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalCopied += read
                        if (usedBytes + totalCopied > CompressionCalculator.SANDBOX_LIMIT_BYTES) {
                            destFile.delete()
                            return@withContext ImportResult.SandboxFull(usedBytes, totalCopied)
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext ImportResult.Error("Unable to open selected file stream.")

            val finalSize = destFile.length()
            if (finalSize <= 0L) {
                destFile.delete()
                return@withContext ImportResult.Error("Selected media file is empty.")
            }

            val item = buildEntityFromFile(
                id = id,
                displayName = displayName,
                kind = kind,
                file = destFile,
                timerHours = timerHours,
                isEdited = false,
                sourceParentId = null,
                compressionSummary = null
            )
            mediaDao.upsertMedia(item)
            ImportResult.Success(item)
        } catch (e: Exception) {
            ImportResult.Error(e.localizedMessage ?: "Failed to import selected media.")
        }
    }

    suspend fun importDemoMedia(kind: MediaKind, timerHours: Int): ImportResult = withContext(Dispatchers.IO) {
        purgeExpiredItems()
        val usedBytes = currentSandboxUsedBytes()
        val estimatedDemoSize = if (kind == MediaKind.VIDEO) 1_100_000L else 220_000L
        if (usedBytes + estimatedDemoSize > CompressionCalculator.SANDBOX_LIMIT_BYTES) {
            return@withContext ImportResult.SandboxFull(usedBytes, estimatedDemoSize)
        }

        val id = UUID.randomUUID().toString()
        val ext = if (kind == MediaKind.VIDEO) "mp4" else "png"
        val destFile = File(sandboxDir, "$id.$ext")
        val genResult = if (kind == MediaKind.VIDEO) {
            DemoMediaGenerator.createTestVideo(destFile)
        } else {
            DemoMediaGenerator.createTestScreenshot(destFile)
        }

        if (genResult.isFailure || !destFile.exists()) {
            destFile.delete()
            return@withContext ImportResult.Error(
                genResult.exceptionOrNull()?.localizedMessage ?: "Failed to create test clip."
            )
        }

        val name = if (kind == MediaKind.VIDEO) "MatchClip_Demo.mp4" else "Scoreboard_Demo.png"
        val entity = buildEntityFromFile(
            id = id,
            displayName = name,
            kind = kind,
            file = destFile,
            timerHours = timerHours,
            isEdited = false,
            sourceParentId = null,
            compressionSummary = null
        )
        mediaDao.upsertMedia(entity)
        ImportResult.Success(entity)
    }

    suspend fun registerProcessedFile(
        id: String,
        displayName: String,
        kind: MediaKind,
        file: File,
        timerHours: Int,
        sourceParentId: String?,
        compressionSummary: String?,
        deleteSourceIfRequested: Boolean
    ): ImportResult = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 0L) {
            return@withContext ImportResult.Error("Processed output file was not written.")
        }
        val entity = buildEntityFromFile(
            id = id,
            displayName = displayName,
            kind = kind,
            file = file,
            timerHours = timerHours,
            isEdited = true,
            sourceParentId = sourceParentId,
            compressionSummary = compressionSummary
        )
        mediaDao.upsertMedia(entity)
        if (deleteSourceIfRequested && sourceParentId != null) {
            deleteMediaById(sourceParentId)
        }
        ImportResult.Success(entity)
    }

    fun createSandboxOutputFile(id: String, extension: String): File {
        return File(sandboxDir, "$id.$extension")
    }

    suspend fun saveToGallery(
        file: File,
        kind: MediaKind,
        displayName: String
    ): Boolean = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext false
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            return@withContext false
        }
        runCatching {
            val resolver = context.contentResolver
            val mimeType = if (kind == MediaKind.VIDEO) "video/mp4" else "image/jpeg"
            val relativePath = if (kind == MediaKind.VIDEO) {
                "${android.os.Environment.DIRECTORY_MOVIES}/ReportKit"
            } else {
                "${android.os.Environment.DIRECTORY_PICTURES}/ReportKit"
            }
            val collection = if (kind == MediaKind.VIDEO) {
                android.provider.MediaStore.Video.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                android.provider.MediaStore.Images.Media.getContentUri(android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(android.provider.MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(android.provider.MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(android.provider.MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    suspend fun createReportBundle(
        reporterName: String,
        offenderName: String,
        reasons: List<String>,
        matchInfo: String,
        notes: String,
        attachedMedia: List<SandboxMediaEntity>,
        formattedText: String,
        timerHours: Int
    ): ReportBundleEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val summaryFile = File(bundlesDir, "Report_${id.take(8)}.txt")
        summaryFile.writeText(formattedText)
        val totalMediaBytes = attachedMedia.sumOf { it.sizeBytes } + summaryFile.length()

        val bundle = ReportBundleEntity(
            id = id,
            title = if (offenderName.isNotBlank()) "Report: $offenderName" else "Proof Bundle ${id.take(6)}",
            reporterName = reporterName,
            offenderName = offenderName,
            reasonsCsv = reasons.joinToString(", "),
            matchInfo = matchInfo,
            notes = notes,
            mediaIdsCsv = attachedMedia.joinToString(",") { it.id },
            summaryFilePath = summaryFile.absolutePath,
            totalSizeBytes = totalMediaBytes,
            createdAtMillis = now,
            expiresAtMillis = now + timerHours.coerceIn(1, 72) * 3_600_000L
        )
        bundleDao.insertBundle(bundle)
        bundle
    }

    suspend fun purgeExpiredItems(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var deletedCount = 0
        val expiredMedia = mediaDao.getExpiredMedia(now)
        for (item in expiredMedia) {
            deleteFilesForMedia(item)
            mediaDao.deleteMediaById(item.id)
            deletedCount++
        }
        val expiredBundles = bundleDao.getExpiredBundles(now)
        for (bundle in expiredBundles) {
            runCatching { File(bundle.summaryFilePath).delete() }
            bundleDao.deleteBundleById(bundle.id)
            deletedCount++
        }
        deletedCount
    }

    suspend fun purgeOldestItem(): SandboxMediaEntity? = withContext(Dispatchers.IO) {
        val oldest = mediaDao.getAllMediaOldestFirst().firstOrNull() ?: return@withContext null
        deleteFilesForMedia(oldest)
        mediaDao.deleteMediaById(oldest.id)
        oldest
    }

    suspend fun deleteMediaById(id: String) = withContext(Dispatchers.IO) {
        val item = mediaDao.getById(id)
        if (item != null) {
            deleteFilesForMedia(item)
            mediaDao.deleteMediaById(id)
        }
    }

    suspend fun wipeAllSandboxMedia() = withContext(Dispatchers.IO) {
        mediaDao.deleteAllMedia()
        bundleDao.deleteAllBundles()
        sandboxDir.listFiles()?.forEach { it.delete() }
        thumbsDir.listFiles()?.forEach { it.delete() }
        bundlesDir.listFiles()?.forEach { it.delete() }
    }

    private fun deleteFilesForMedia(item: SandboxMediaEntity) {
        runCatching { File(item.filePath).delete() }
        item.thumbnailPath?.let { path -> runCatching { File(path).delete() } }
    }

    private fun buildEntityFromFile(
        id: String,
        displayName: String,
        kind: MediaKind,
        file: File,
        timerHours: Int,
        isEdited: Boolean,
        sourceParentId: String?,
        compressionSummary: String?
    ): SandboxMediaEntity {
        val now = System.currentTimeMillis()
        var width = 0
        var height = 0
        var durationMs = 0L
        var thumbPath: String? = null

        if (kind == MediaKind.VIDEO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
                val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    val thumbFile = File(thumbsDir, "${id}_thumb.jpg")
                    FileOutputStream(thumbFile).use { fos ->
                        frame.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                    }
                    thumbPath = thumbFile.absolutePath
                    frame.recycle()
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            width = opts.outWidth.coerceAtLeast(0)
            height = opts.outHeight.coerceAtLeast(0)
            thumbPath = file.absolutePath
        }

        return SandboxMediaEntity(
            id = id,
            displayName = displayName,
            mediaType = kind.name,
            filePath = file.absolutePath,
            thumbnailPath = thumbPath,
            sizeBytes = file.length(),
            durationMs = durationMs,
            width = width,
            height = height,
            importedAtMillis = now,
            expiresAtMillis = now + timerHours.coerceIn(1, 72) * 3_600_000L,
            isEdited = isEdited,
            sourceParentId = sourceParentId,
            compressionSummary = compressionSummary
        )
    }

    private fun queryUriMetadata(uri: Uri, kind: MediaKind): Pair<String, Long> {
        var name = if (kind == MediaKind.VIDEO) "Clip_${System.currentTimeMillis() % 10000}.mp4"
        else "Shot_${System.currentTimeMillis() % 10000}.jpg"
        var size = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                }
                if (sizeIdx >= 0) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }
}
