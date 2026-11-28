package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and offline zero permissions are verified`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ReportKit", appName)

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse("Must have zero INTERNET permission", permissions.contains(android.Manifest.permission.INTERNET))
        assertFalse(
            "Must have zero READ_EXTERNAL_STORAGE",
            permissions.contains(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        )
        assertFalse(
            "Must have zero READ_MEDIA_VIDEO",
            permissions.contains("android.permission.READ_MEDIA_VIDEO")
        )
    }

    @Test
    fun `discord preset keeps estimated output strictly under 20 MB`() {
        val sampleClip = SandboxMediaEntity(
            id = "clip-1",
            displayName = "sus_clip.mp4",
            mediaType = MediaKind.VIDEO.name,
            filePath = "/tmp/sus_clip.mp4",
            thumbnailPath = null,
            sizeBytes = 64_000_000L, // 64 MB original
            durationMs = 30_000L,   // 30s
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
        assertTrue(
            "Estimated bytes (${estimate.estimatedBytes}) must stay under 20 MB",
            estimate.estimatedBytes < 20_000_000L
        )
        assertTrue(estimate.reductionPercent > 50)
    }

    @Test
    fun `crop NDC coordinates and formatting utilities work accurately`() {
        val ndc = WatermarkRenderer.computeMedia3CropNdc(1920, 1080, CropMode.RATIO_1_1)
        assertNotNull(ndc)
        assertEquals(4, ndc!!.size)
        assertEquals("1.00 GB", FormatUtils.formatBytes(1_000_000_000L))
        assertEquals("18.5 MB", FormatUtils.formatBytes(18_500_000L))
        assertEquals("3d", FormatUtils.formatTimerHours(72))
        assertEquals("6h", FormatUtils.formatTimerHours(6))
    }

    @Test
    fun `formatted report text contains only clean required fields`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.ReportKitViewModel(app)
        vm.updateReporterName("RektNinja#1337")
        vm.updateOffenderName("SusPlayer_99")
        vm.toggleReportReason("Mixpack")
        vm.updateCustomReason("kos")
        vm.updateGameName("The Cursed Dinosaur Isle")

        val outputWithGame = vm.buildFormattedReportText()
        assertEquals(
            "My Name: RektNinja#1337\nOffender: SusPlayer_99\nReason: Mixpack, kos\nGame: The Cursed Dinosaur Isle",
            outputWithGame
        )
        assertFalse(outputWithGame.contains("ReportKit"))
        assertFalse(outputWithGame.contains("PLAYER REPORT BUNDLE"))
        assertFalse(outputWithGame.contains("Timestamp:"))
        assertFalse(outputWithGame.contains("Proof Attached:"))

        vm.updateGameName("")
        val outputWithoutGame = vm.buildFormattedReportText()
        assertEquals(
            "My Name: RektNinja#1337\nOffender: SusPlayer_99\nReason: Mixpack, kos",
            outputWithoutGame
        )
    }
}
