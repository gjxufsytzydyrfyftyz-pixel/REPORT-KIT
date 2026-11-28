package com.example

import com.example.data.CompressionCalculator
import com.example.data.CompressionPreset
import com.example.data.CropMode
import com.example.data.EditorState
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.SandboxMediaEntity
import com.example.data.VideoResolutionOption
import com.example.media.WatermarkRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun discordPresetStaysStrictlyUnder20Mb() {
        val sampleClip = SandboxMediaEntity(
            id = "clip-1",
            displayName = "sus_clip.mp4",
            mediaType = MediaKind.VIDEO.name,
            filePath = "/tmp/sus_clip.mp4",
            thumbnailPath = null,
            sizeBytes = 64_000_000L,
            durationMs = 30_000L,
            width = 1920,
            height = 1080,
            importedAtMillis = 1000L,
            expiresAtMillis = 86_401_000L
        )
        val state = EditorState(
            selectedItemId = sampleClip.id,
            trimStartMs = 0L,
            trimEndMs = 30_000L,
            compressionPreset = CompressionPreset.DISCORD_20MB,
            resolution = VideoResolutionOption.RES_720P
        )
        val estimate = CompressionCalculator.estimateVideoCompression(sampleClip, state)
        assertTrue(estimate.estimatedBytes < 20_000_000L)
        assertTrue(estimate.reductionPercent > 50)
    }

    @Test
    fun timecodeAndStorageFormattingWorkAccurately() {
        assertEquals("0:00.13", FormatUtils.formatTimecodeMs(130L))
        assertEquals("0:22.53", FormatUtils.formatTimecodeMs(22_530L))
        assertEquals("142 MB", FormatUtils.formatBytesCompact(142_000_000L))
        assertEquals("14.2 MB", FormatUtils.formatBytesCompact(14_200_000L))
        assertEquals("1d", FormatUtils.formatTimerHours(24))
        assertEquals("3d", FormatUtils.formatTimerHours(72))
    }

    @Test
    fun editorSnapshotRoundTripPreservesEdits() {
        val initial = EditorState(
            trimStartMs = 1_000L,
            trimEndMs = 12_000L,
            playbackSpeed = 1.5f,
            isMuted = true,
            cropMode = CropMode.RATIO_1_1
        )
        val snapshot = initial.toSnapshot()
        val modified = initial.copy(trimStartMs = 3_000L, playbackSpeed = 2.0f, isMuted = false)
        val restored = modified.applySnapshot(snapshot)
        assertEquals(1_000L, restored.trimStartMs)
        assertEquals(12_000L, restored.trimEndMs)
        assertEquals(1.5f, restored.playbackSpeed)
        assertTrue(restored.isMuted)
        assertEquals(CropMode.RATIO_1_1, restored.cropMode)

        val ndc = WatermarkRenderer.computeMedia3CropNdc(1920, 1080, CropMode.RATIO_1_1)
        assertNotNull(ndc)
        assertEquals(4, ndc!!.size)
    }
}
