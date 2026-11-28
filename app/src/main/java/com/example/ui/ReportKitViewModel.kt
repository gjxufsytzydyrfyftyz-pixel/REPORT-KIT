package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CompressionCalculator
import com.example.data.CompressionPreset
import com.example.data.CropMode
import com.example.data.EditorSnapshot
import com.example.data.EditorState
import com.example.data.EditorTool
import com.example.data.FormatUtils
import com.example.data.ImportResult
import com.example.data.MediaKind
import com.example.data.QualityTier
import com.example.data.ReportBundleEntity
import com.example.data.SandboxMediaEntity
import com.example.data.SandboxRepository
import com.example.data.SaveDestinationMode
import com.example.data.SettingsRepository
import com.example.data.StaticSplashStyle
import com.example.data.UserSettings
import com.example.data.VideoResolutionOption
import com.example.data.WatermarkCorner
import com.example.media.MediaExporter
import com.example.media.WatermarkRenderer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class ReportDraftState(
    val reporterName: String = "",
    val offenderName: String = "",
    val gameName: String = "",
    val selectedReasons: Set<String> = emptySet(),
    val customReason: String = "",
    val attachedMediaIds: Set<String> = emptySet()
)

data class SandboxFullAlert(
    val usedBytes: Long,
    val incomingBytes: Long
)

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val mediaItems: List<SandboxMediaEntity> = emptyList(),
    val bundles: List<ReportBundleEntity> = emptyList(),
    val usedBytes: Long = 0L,
    val nowMillis: Long = System.currentTimeMillis(),
    val showSplash: Boolean = true,
    val showWarningModal: Boolean = false,
    val isFirstLaunchWarning: Boolean = false,
    val sandboxFullAlert: SandboxFullAlert? = null,
    val statusMessage: String? = null,
    val isImporting: Boolean = false
) {
    val usageFraction: Float
        get() = (usedBytes.toFloat() / CompressionCalculator.SANDBOX_LIMIT_BYTES.toFloat()).coerceIn(0f, 1f)

    val isNearStorageLimit: Boolean
        get() = usageFraction >= CompressionCalculator.NEAR_LIMIT_THRESHOLD

    val expiringSoonCount: Int
        get() = mediaItems.count { item ->
            val remaining = item.expiresAtMillis - nowMillis
            remaining in 1L..CompressionCalculator.EXPIRING_SOON_MS
        }
}

class ReportKitViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val sandboxRepo = SandboxRepository(application)

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _showSplash = MutableStateFlow(true)
    private val _showWarningModal = MutableStateFlow(false)
    private val _isFirstLaunchWarning = MutableStateFlow(false)
    private val _sandboxFullAlert = MutableStateFlow<SandboxFullAlert?>(null)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isImporting = MutableStateFlow(false)

    private val _editorState = MutableStateFlow(EditorState())
    val editorState: StateFlow<EditorState> = _editorState.asStateFlow()

    private val _reportDraft = MutableStateFlow(ReportDraftState())
    val reportDraft: StateFlow<ReportDraftState> = _reportDraft.asStateFlow()

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()

    private var hasCheckedInitialWarning = false
    private var hasSeededReporterName = false

    val uiState: StateFlow<MainUiState> = combine(
        settingsRepo.settingsFlow,
        sandboxRepo.allMediaFlow,
        sandboxRepo.allBundlesFlow,
        _nowMillis,
        _showSplash
    ) { settings, media, bundles, now, showSplash ->
        if (!hasSeededReporterName && settings.defaultReporterId.isNotBlank()) {
            hasSeededReporterName = true
            _reportDraft.update { draft ->
                if (draft.reporterName.isBlank()) draft.copy(reporterName = settings.defaultReporterId) else draft
            }
        }
        val validMedia = media.filter { File(it.filePath).exists() }
        val used = validMedia.sumOf { File(it.filePath).length() }

        MainUiState(
            settings = settings,
            mediaItems = validMedia,
            bundles = bundles,
            usedBytes = used.coerceAtMost(CompressionCalculator.SANDBOX_LIMIT_BYTES * 2),
            nowMillis = now,
            showSplash = showSplash,
            showWarningModal = _showWarningModal.value,
            isFirstLaunchWarning = _isFirstLaunchWarning.value,
            sandboxFullAlert = _sandboxFullAlert.value,
            statusMessage = _statusMessage.value,
            isImporting = _isImporting.value
        )
    }.combine(_showWarningModal) { state, showWarn ->
        state.copy(showWarningModal = showWarn, isFirstLaunchWarning = _isFirstLaunchWarning.value)
    }.combine(_sandboxFullAlert) { state, fullAlert ->
        state.copy(sandboxFullAlert = fullAlert)
    }.combine(_statusMessage) { state, msg ->
        state.copy(statusMessage = msg)
    }.combine(_isImporting) { state, importing ->
        state.copy(isImporting = importing)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            sandboxRepo.purgeExpiredItems()
        }
        viewModelScope.launch {
            while (isActive) {
                delay(20_000L)
                val deleted = sandboxRepo.purgeExpiredItems()
                _nowMillis.value = System.currentTimeMillis()
                if (deleted > 0) {
                    _statusMessage.value = "Auto-deleted $deleted expired sandbox item(s)."
                }
            }
        }
    }

    fun onAppResumed() {
        viewModelScope.launch {
            val deleted = sandboxRepo.purgeExpiredItems()
            _nowMillis.value = System.currentTimeMillis()
            if (deleted > 0) {
                _statusMessage.value = "Auto-deleted $deleted expired sandbox item(s)."
            }
        }
    }

    fun onSplashFinished() {
        _showSplash.value = false
        if (!hasCheckedInitialWarning) {
            hasCheckedInitialWarning = true
            val settings = uiState.value.settings
            if (!settings.firstLaunchWarningAcknowledged) {
                _isFirstLaunchWarning.value = true
                _showWarningModal.value = true
            }
        }
    }

    fun replaySplash() {
        _showSplash.value = true
    }

    fun openWarningModal(firstLaunch: Boolean = false) {
        _isFirstLaunchWarning.value = firstLaunch
        _showWarningModal.value = true
    }

    fun dismissWarningModal() {
        _showWarningModal.value = false
        if (_isFirstLaunchWarning.value) {
            _isFirstLaunchWarning.value = false
            viewModelScope.launch {
                settingsRepo.acknowledgeFirstLaunchWarning()
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun dismissSandboxFullAlert() {
        _sandboxFullAlert.value = null
    }

    fun importMediaFromPicker(uri: Uri, kind: MediaKind) {
        viewModelScope.launch {
            _isImporting.value = true
            val timerHours = uiState.value.settings.defaultTimerHours
            when (val res = sandboxRepo.importFromPhotoPicker(uri, kind, timerHours)) {
                is ImportResult.Success -> {
                    _statusMessage.value = "Imported ${res.item.displayName} (${FormatUtils.formatBytes(res.item.sizeBytes)})"
                }
                is ImportResult.SandboxFull -> {
                    _sandboxFullAlert.value = SandboxFullAlert(res.usedBytes, res.incomingBytes)
                }
                is ImportResult.Error -> {
                    _statusMessage.value = res.message
                }
            }
            _isImporting.value = false
        }
    }

    fun importDemoMedia(kind: MediaKind) {
        viewModelScope.launch {
            _isImporting.value = true
            val timerHours = uiState.value.settings.defaultTimerHours
            when (val res = sandboxRepo.importDemoMedia(kind, timerHours)) {
                is ImportResult.Success -> {
                    _statusMessage.value = "Added ${res.item.displayName} to sandbox."
                }
                is ImportResult.SandboxFull -> {
                    _sandboxFullAlert.value = SandboxFullAlert(res.usedBytes, res.incomingBytes)
                }
                is ImportResult.Error -> {
                    _statusMessage.value = res.message
                }
            }
            _isImporting.value = false
        }
    }

    fun deleteMediaItem(id: String) {
        viewModelScope.launch {
            sandboxRepo.deleteMediaById(id)
            if (_editorState.value.selectedItemId == id) {
                undoStack.clear()
                redoStack.clear()
                _editorState.value = EditorState(overrideTimerHours = uiState.value.settings.defaultTimerHours)
            }
            _reportDraft.update { it.copy(attachedMediaIds = it.attachedMediaIds - id) }
            _statusMessage.value = "Removed proof from local sandbox."
        }
    }

    fun purgeOldestItem() {
        viewModelScope.launch {
            val removed = sandboxRepo.purgeOldestItem()
            _sandboxFullAlert.value = null
            if (removed != null) {
                _reportDraft.update { it.copy(attachedMediaIds = it.attachedMediaIds - removed.id) }
                if (_editorState.value.selectedItemId == removed.id) {
                    undoStack.clear()
                    redoStack.clear()
                    _editorState.value = EditorState(overrideTimerHours = uiState.value.settings.defaultTimerHours)
                }
                _statusMessage.value = "Purged oldest item: ${removed.displayName} (${FormatUtils.formatBytes(removed.sizeBytes)})"
            } else {
                _statusMessage.value = "Sandbox is already empty."
            }
        }
    }

    fun wipeAllSandboxMedia() {
        viewModelScope.launch {
            sandboxRepo.wipeAllSandboxMedia()
            undoStack.clear()
            redoStack.clear()
            _editorState.value = EditorState(overrideTimerHours = uiState.value.settings.defaultTimerHours)
            _reportDraft.update { it.copy(attachedMediaIds = emptySet()) }
            _statusMessage.value = "Wiped all local sandbox clips and bundles."
        }
    }

    // --- Refined Editor Selection, Undo/Redo & Tools ---

    fun selectMediaForEditor(item: SandboxMediaEntity) {
        undoStack.clear()
        redoStack.clear()
        val defaultHours = uiState.value.settings.defaultTimerHours
        _editorState.value = EditorState(
            selectedItemId = item.id,
            activeTool = null,
            trimStartMs = 0L,
            trimEndMs = item.durationMs.coerceAtLeast(1000L),
            playheadMs = 0L,
            playbackSpeed = 1.0f,
            isMuted = false,
            cropMode = CropMode.ORIGINAL,
            watermark = _editorState.value.watermark,
            compressionPreset = CompressionPreset.DISCORD_20MB,
            resolution = VideoResolutionOption.RES_720P,
            qualityTier = QualityTier.STANDARD,
            customTargetMb = 12f,
            imageQualityPercent = 85,
            overrideTimerHours = defaultHours,
            canUndo = false,
            canRedo = false
        )
    }

    fun toggleEditorTool(tool: EditorTool) {
        _editorState.update { state ->
            state.copy(activeTool = if (state.activeTool == tool) null else tool)
        }
    }

    fun updatePlayheadMs(ms: Long) {
        _editorState.update { it.copy(playheadMs = ms.coerceAtLeast(0L)) }
    }

    private fun recordSnapshotAndUpdate(transform: (EditorState) -> EditorState) {
        _editorState.update { current ->
            val snapshot = current.toSnapshot()
            if (undoStack.lastOrNull() != snapshot) {
                undoStack.addLast(snapshot)
                if (undoStack.size > 30) undoStack.removeFirst()
                redoStack.clear()
            }
            transform(current).copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun undoEditorEdit() {
        val prev = undoStack.removeLastOrNull() ?: return
        _editorState.update { current ->
            redoStack.addLast(current.toSnapshot())
            current.applySnapshot(prev).copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun redoEditorEdit() {
        val next = redoStack.removeLastOrNull() ?: return
        _editorState.update { current ->
            undoStack.addLast(current.toSnapshot())
            current.applySnapshot(next).copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        recordSnapshotAndUpdate {
            it.copy(trimStartMs = startMs, trimEndMs = endMs.coerceAtLeast(startMs + 250L))
        }
    }

    fun updatePlaybackSpeed(speed: Float) {
        recordSnapshotAndUpdate { it.copy(playbackSpeed = speed) }
    }

    fun toggleMute(muted: Boolean) {
        recordSnapshotAndUpdate { it.copy(isMuted = muted) }
    }

    fun updateCropMode(cropMode: CropMode) {
        recordSnapshotAndUpdate { it.copy(cropMode = cropMode) }
    }

    fun updateWatermarkEnabled(enabled: Boolean) {
        recordSnapshotAndUpdate { it.copy(watermark = it.watermark.copy(enabled = enabled)) }
    }

    fun updateWatermarkImage(uri: Uri?) {
        recordSnapshotAndUpdate {
            it.copy(
                watermark = it.watermark.copy(
                    enabled = if (uri != null) true else it.watermark.enabled,
                    imageUriString = uri?.toString()
                )
            )
        }
    }

    fun updateWatermarkText(text: String) {
        recordSnapshotAndUpdate { it.copy(watermark = it.watermark.copy(textTag = text)) }
    }

    fun updateWatermarkCorner(corner: WatermarkCorner) {
        recordSnapshotAndUpdate { it.copy(watermark = it.watermark.copy(corner = corner)) }
    }

    fun updateWatermarkSize(scale: Float) {
        recordSnapshotAndUpdate { it.copy(watermark = it.watermark.copy(sizeScale = scale)) }
    }

    fun updateWatermarkOpacity(opacity: Float) {
        recordSnapshotAndUpdate { it.copy(watermark = it.watermark.copy(opacity = opacity)) }
    }

    fun updateCompressionPreset(preset: CompressionPreset) {
        recordSnapshotAndUpdate {
            val updatedRes = when (preset) {
                CompressionPreset.CHAT_16MB -> VideoResolutionOption.RES_480P
                CompressionPreset.BALANCED_720P, CompressionPreset.DISCORD_20MB -> VideoResolutionOption.RES_720P
                CompressionPreset.CUSTOM_MB -> it.resolution
            }
            it.copy(compressionPreset = preset, resolution = updatedRes)
        }
    }

    fun updateResolution(option: VideoResolutionOption) {
        recordSnapshotAndUpdate { it.copy(resolution = option) }
    }

    fun updateQualityTier(tier: QualityTier) {
        recordSnapshotAndUpdate { it.copy(qualityTier = tier) }
    }

    fun updateCustomTargetMb(mb: Float) {
        recordSnapshotAndUpdate { it.copy(customTargetMb = mb.coerceIn(2f, 100f)) }
    }

    fun updateImageQuality(percent: Int) {
        recordSnapshotAndUpdate { it.copy(imageQualityPercent = percent.coerceIn(30, 100)) }
    }

    fun updateEditorTimerHours(hours: Int) {
        _editorState.update { it.copy(overrideTimerHours = hours.coerceIn(1, 72)) }
    }

    fun captureFrameAtPlayhead() {
        val state = _editorState.value
        val source = uiState.value.mediaItems.firstOrNull { it.id == state.selectedItemId } ?: return
        if (state.isCapturingFrame) return

        viewModelScope.launch {
            val currentUsed = sandboxRepo.currentSandboxUsedBytes()
            val estimatedFrameBytes = 350_000L
            if (currentUsed + estimatedFrameBytes > CompressionCalculator.SANDBOX_LIMIT_BYTES) {
                _sandboxFullAlert.value = SandboxFullAlert(currentUsed, estimatedFrameBytes)
                return@launch
            }

            _editorState.update { it.copy(isCapturingFrame = true) }
            val outId = UUID.randomUUID().toString()
            val outFile = sandboxRepo.createSandboxOutputFile(outId, "jpg")
            val captureResult = if (source.mediaType == MediaKind.VIDEO.name) {
                WatermarkRenderer.captureVideoFrame(
                    context = getApplication(),
                    sourceFile = File(source.filePath),
                    playheadMs = state.playheadMs,
                    outputFile = outFile,
                    cropMode = state.cropMode,
                    watermark = state.watermark
                )
            } else {
                WatermarkRenderer.processAndSaveImage(
                    context = getApplication(),
                    sourceFile = File(source.filePath),
                    outputFile = outFile,
                    cropMode = state.cropMode,
                    watermark = state.watermark,
                    qualityPercent = state.imageQualityPercent
                )
            }

            if (captureResult.isSuccess) {
                val baseName = source.displayName.substringBeforeLast(".")
                val timeTag = FormatUtils.formatDurationMs(state.playheadMs).replace(":", "-")
                val shotName = "${baseName}_frame_${timeTag}.jpg"
                when (val reg = sandboxRepo.registerProcessedFile(
                    id = outId,
                    displayName = shotName,
                    kind = MediaKind.IMAGE,
                    file = outFile,
                    timerHours = state.overrideTimerHours,
                    sourceParentId = null,
                    compressionSummary = "Frame @ ${FormatUtils.formatDurationMs(state.playheadMs)}",
                    deleteSourceIfRequested = false
                )) {
                    is ImportResult.Success -> {
                        attachSingleMediaToReport(reg.item.id)
                        _statusMessage.value = "Captured frame @ ${FormatUtils.formatDurationMs(state.playheadMs)} & attached to Report."
                    }
                    is ImportResult.SandboxFull -> {
                        outFile.delete()
                        _sandboxFullAlert.value = SandboxFullAlert(reg.usedBytes, reg.incomingBytes)
                    }
                    is ImportResult.Error -> {
                        outFile.delete()
                        _statusMessage.value = reg.message
                    }
                }
            } else {
                outFile.delete()
                _statusMessage.value = captureResult.exceptionOrNull()?.localizedMessage ?: "Frame capture failed."
            }
            _editorState.update { it.copy(isCapturingFrame = false) }
        }
    }

    fun saveEditedProof(
        exportToGallery: Boolean = true,
        onSavedAndAttach: ((SandboxMediaEntity) -> Unit)? = null
    ) {
        val state = _editorState.value
        val source = uiState.value.mediaItems.firstOrNull { it.id == state.selectedItemId } ?: return
        if (state.isExporting) return

        viewModelScope.launch {
            val currentUsed = sandboxRepo.currentSandboxUsedBytes()
            val estimatedOut = if (source.mediaType == MediaKind.VIDEO.name) {
                CompressionCalculator.estimateVideoCompression(source, state).estimatedBytes
            } else {
                CompressionCalculator.estimateImageBytes(source, state)
            }

            if (currentUsed + estimatedOut > CompressionCalculator.SANDBOX_LIMIT_BYTES) {
                _sandboxFullAlert.value = SandboxFullAlert(currentUsed, estimatedOut)
                return@launch
            }

            _editorState.update { it.copy(isExporting = true, exportProgress = 0.05f, exportError = null) }
            val outId = UUID.randomUUID().toString()
            val deleteSource = uiState.value.settings.deleteSourceAfterExport

            if (source.mediaType == MediaKind.VIDEO.name) {
                val estimate = CompressionCalculator.estimateVideoCompression(source, state)
                val outFile = sandboxRepo.createSandboxOutputFile(outId, "mp4")
                val exportRes = MediaExporter.exportVideo(
                    context = getApplication(),
                    sourceItem = source,
                    outputFile = outFile,
                    editorState = state,
                    estimate = estimate,
                    onProgress = { pct ->
                        _editorState.update { it.copy(exportProgress = pct) }
                    }
                )
                if (exportRes.isSuccess) {
                    val baseName = source.displayName.substringBeforeLast(".")
                    val newName = "${baseName}_edited.mp4"
                    val summary = MediaExporter.buildCompressionSummaryLabel(source, state, outFile.length())
                    when (val reg = sandboxRepo.registerProcessedFile(
                        id = outId,
                        displayName = newName,
                        kind = MediaKind.VIDEO,
                        file = outFile,
                        timerHours = state.overrideTimerHours,
                        sourceParentId = source.id,
                        compressionSummary = summary,
                        deleteSourceIfRequested = deleteSource
                    )) {
                        is ImportResult.Success -> {
                            val savedToGallery = if (exportToGallery) {
                                sandboxRepo.saveToGallery(outFile, MediaKind.VIDEO, newName)
                            } else false
                            _editorState.update {
                                it.copy(isExporting = false, exportProgress = 1f, selectedItemId = reg.item.id)
                            }
                            _reportDraft.update { draft ->
                                draft.copy(attachedMediaIds = (draft.attachedMediaIds - source.id) + reg.item.id)
                            }
                            _statusMessage.value = if (savedToGallery) {
                                "Saved ${reg.item.displayName} (${FormatUtils.formatBytes(reg.item.sizeBytes)}) to Gallery & Vault."
                            } else {
                                "Saved ${reg.item.displayName} (${FormatUtils.formatBytes(reg.item.sizeBytes)}) to Vault."
                            }
                            onSavedAndAttach?.invoke(reg.item)
                        }
                        is ImportResult.Error -> {
                            _editorState.update { it.copy(isExporting = false, exportError = reg.message) }
                        }
                        is ImportResult.SandboxFull -> {
                            outFile.delete()
                            _editorState.update { it.copy(isExporting = false) }
                            _sandboxFullAlert.value = SandboxFullAlert(reg.usedBytes, reg.incomingBytes)
                        }
                    }
                } else {
                    val err = exportRes.exceptionOrNull()?.localizedMessage ?: "Video export failed."
                    _editorState.update { it.copy(isExporting = false, exportError = err) }
                    _statusMessage.value = err
                }
            } else {
                val outFile = sandboxRepo.createSandboxOutputFile(outId, "jpg")
                val imgRes = WatermarkRenderer.processAndSaveImage(
                    context = getApplication(),
                    sourceFile = File(source.filePath),
                    outputFile = outFile,
                    cropMode = state.cropMode,
                    watermark = state.watermark,
                    qualityPercent = state.imageQualityPercent
                )
                if (imgRes.isSuccess) {
                    val baseName = source.displayName.substringBeforeLast(".")
                    val newName = "${baseName}_edited.jpg"
                    val summary = MediaExporter.buildCompressionSummaryLabel(source, state, outFile.length())
                    when (val reg = sandboxRepo.registerProcessedFile(
                        id = outId,
                        displayName = newName,
                        kind = MediaKind.IMAGE,
                        file = outFile,
                        timerHours = state.overrideTimerHours,
                        sourceParentId = source.id,
                        compressionSummary = summary,
                        deleteSourceIfRequested = deleteSource
                    )) {
                        is ImportResult.Success -> {
                            val savedToGallery = if (exportToGallery) {
                                sandboxRepo.saveToGallery(outFile, MediaKind.IMAGE, newName)
                            } else false
                            _editorState.update {
                                it.copy(isExporting = false, exportProgress = 1f, selectedItemId = reg.item.id)
                            }
                            _reportDraft.update { draft ->
                                draft.copy(attachedMediaIds = (draft.attachedMediaIds - source.id) + reg.item.id)
                            }
                            _statusMessage.value = if (savedToGallery) {
                                "Saved ${reg.item.displayName} (${FormatUtils.formatBytes(reg.item.sizeBytes)}) to Gallery & Vault."
                            } else {
                                "Saved ${reg.item.displayName} (${FormatUtils.formatBytes(reg.item.sizeBytes)}) to Vault."
                            }
                            onSavedAndAttach?.invoke(reg.item)
                        }
                        is ImportResult.Error -> {
                            _editorState.update { it.copy(isExporting = false, exportError = reg.message) }
                        }
                        is ImportResult.SandboxFull -> {
                            outFile.delete()
                            _editorState.update { it.copy(isExporting = false) }
                            _sandboxFullAlert.value = SandboxFullAlert(reg.usedBytes, reg.incomingBytes)
                        }
                    }
                } else {
                    val err = imgRes.exceptionOrNull()?.localizedMessage ?: "Screenshot edit failed."
                    _editorState.update { it.copy(isExporting = false, exportError = err) }
                    _statusMessage.value = err
                }
            }
        }
    }

    // --- Report Builder & Share Bundle ---

    fun updateReporterName(value: String) {
        _reportDraft.update { it.copy(reporterName = value) }
    }

    fun updateOffenderName(value: String) {
        _reportDraft.update { it.copy(offenderName = value) }
    }

    fun updateGameName(value: String) {
        _reportDraft.update { it.copy(gameName = value) }
    }

    fun toggleReportReason(reason: String) {
        _reportDraft.update { draft ->
            val updated = if (reason in draft.selectedReasons) {
                draft.selectedReasons - reason
            } else {
                draft.selectedReasons + reason
            }
            draft.copy(selectedReasons = updated)
        }
    }

    fun updateCustomReason(value: String) {
        _reportDraft.update { it.copy(customReason = value) }
    }

    fun toggleMediaAttachment(mediaId: String) {
        _reportDraft.update { draft ->
            val updated = if (mediaId in draft.attachedMediaIds) {
                draft.attachedMediaIds - mediaId
            } else {
                draft.attachedMediaIds + mediaId
            }
            draft.copy(attachedMediaIds = updated)
        }
    }

    fun attachSingleMediaToReport(mediaId: String) {
        _reportDraft.update { it.copy(attachedMediaIds = it.attachedMediaIds + mediaId) }
    }

    fun buildFormattedReportText(): String {
        val draft = _reportDraft.value
        val reasonsList = draft.selectedReasons.toMutableList()
        if (draft.customReason.isNotBlank()) {
            reasonsList.add(draft.customReason.trim())
        }
        val reasonsText = if (reasonsList.isEmpty()) "Unspecified" else reasonsList.joinToString(", ")
        val reporter = draft.reporterName.trim()
        val offender = draft.offenderName.trim()
        val game = draft.gameName.trim()

        return buildString {
            appendLine("My Name: $reporter")
            appendLine("Offender: $offender")
            append("Reason: $reasonsText")
            if (game.isNotEmpty()) {
                appendLine()
                append("Game: $game")
            }
        }
    }

    fun shareBundle(context: Context) {
        viewModelScope.launch {
            val allMedia = uiState.value.mediaItems
            val draft = _reportDraft.value
            val attached = allMedia.filter { it.id in draft.attachedMediaIds }
            val formattedText = buildFormattedReportText()
            val reasons = draft.selectedReasons.toMutableList().apply {
                if (draft.customReason.isNotBlank()) add(draft.customReason.trim())
            }

            sandboxRepo.createReportBundle(
                reporterName = draft.reporterName,
                offenderName = draft.offenderName,
                reasons = reasons,
                matchInfo = draft.gameName,
                notes = "",
                attachedMedia = attached,
                formattedText = formattedText,
                timerHours = uiState.value.settings.defaultTimerHours
            )

            val authority = "${context.packageName}.fileprovider"
            val uris = ArrayList<Uri>()
            attached.forEach { item ->
                val f = File(item.filePath)
                if (f.exists()) {
                    uris.add(FileProvider.getUriForFile(context, authority, f))
                }
            }

            val intent = if (uris.size <= 1) {
                val singleItem = attached.firstOrNull()
                val singleMime = when {
                    uris.isEmpty() -> "text/plain"
                    singleItem?.mediaType == MediaKind.VIDEO.name -> "video/mp4"
                    singleItem?.mediaType == MediaKind.IMAGE.name -> "image/*"
                    else -> "*/*"
                }
                Intent(Intent.ACTION_SEND).apply {
                    type = singleMime
                    putExtra(Intent.EXTRA_TEXT, formattedText)
                    uris.firstOrNull()?.let { putExtra(Intent.EXTRA_STREAM, it) }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_TEXT, formattedText)
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }

            val chooser = Intent.createChooser(intent, "Share Bundle").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun shareSingleMediaItem(context: Context, item: SandboxMediaEntity) {
        val file = File(item.filePath)
        if (!file.exists()) return
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val mime = if (item.mediaType == MediaKind.VIDEO.name) "video/mp4" else "image/*"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Share ${item.displayName}")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // --- Settings Updates ---

    fun setSplashAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSplashAnimationEnabled(enabled) }
    }

    fun setStaticSplashStyle(style: StaticSplashStyle) {
        viewModelScope.launch { settingsRepo.setStaticSplashStyle(style) }
    }

    fun setDefaultTimerHours(hours: Int) {
        viewModelScope.launch { settingsRepo.setDefaultTimerHours(hours) }
    }

    fun setDefaultReporterId(reporterId: String) {
        viewModelScope.launch {
            settingsRepo.setDefaultReporterId(reporterId)
            _reportDraft.update { it.copy(reporterName = reporterId) }
        }
    }

    fun setDeleteSourceAfterExport(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setDeleteSourceAfterExport(enabled) }
    }

    fun setSaveDestinationMode(mode: SaveDestinationMode) {
        viewModelScope.launch { settingsRepo.setSaveDestinationMode(mode) }
    }

    fun exportItemToGallery(item: SandboxMediaEntity) {
        viewModelScope.launch {
            val file = File(item.filePath)
            val kind = if (item.mediaType == MediaKind.VIDEO.name) MediaKind.VIDEO else MediaKind.IMAGE
            val saved = sandboxRepo.saveToGallery(file, kind, item.displayName)
            _statusMessage.value = if (saved) {
                "Saved ${item.displayName} to Gallery."
            } else {
                "Unable to save ${item.displayName} to Gallery."
            }
        }
    }
}
