package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.EditorState
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.SandboxMediaEntity
import com.example.ui.MainUiState
import com.example.ui.ReportDraftState
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedGray
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import java.io.File

private val REPORT_REASONS = listOf(
    "Mixpack",
    "kos",
    "Killing for no reason",
    "Toxicity",
    "Griefing",
    "Teaming"
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    uiState: MainUiState,
    editorState: EditorState,
    draft: ReportDraftState,
    previewText: String,
    onOpenOfflineWarning: () -> Unit,
    onReporterChange: (String) -> Unit,
    onOffenderChange: (String) -> Unit,
    onGameChange: (String) -> Unit,
    onToggleReason: (String) -> Unit,
    onCustomReasonChange: (String) -> Unit,
    onToggleAttachMedia: (String) -> Unit,
    onShareBundle: () -> Unit,
    onCopyConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val attachedItems = uiState.mediaItems.filter { it.id in draft.attachedMediaIds }
    val totalBundleBytes = attachedItems.sumOf { it.sizeBytes }
    val exceedsDiscord20Mb = totalBundleBytes > 20_000_000L

    var showAttachPicker by remember { mutableStateOf(false) }
    var showCustomReasonField by remember { mutableStateOf(draft.customReason.isNotBlank()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("report_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top Bar: "Report" (left) + subtle monochrome OFFLINE pill (right)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Report",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = PureWhite
                )

                Surface(
                    onClick = onOpenOfflineWarning,
                    shape = RoundedCornerShape(20.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.testTag("report_offline_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Offline Info",
                            tint = PureWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "OFFLINE",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Top Attached Proof Strip (or "Getting ready..." while exporting)
        item {
            if (editorState.isExporting) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .testTag("report_getting_ready_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Getting ready...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            )
                            Text(
                                text = "Preparing compressed proof (${(editorState.exportProgress * 100).toInt()}%)",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGray
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_proof_strip")
                ) {
                    items(attachedItems, key = { it.id }) { item ->
                        AttachedProofTile(
                            item = item,
                            onRemove = { onToggleAttachMedia(item.id) }
                        )
                    }
                    item {
                        Surface(
                            onClick = { showAttachPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .size(width = 104.dp, height = 76.dp)
                                .testTag("report_add_proof_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Proof",
                                    tint = PureWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite
                                )
                            }
                        }
                    }
                }
            }
        }

        if (exceedsDiscord20Mb) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Attached proof (${FormatUtils.formatBytesCompact(totalBundleBytes)}) exceeds 20 MB Discord cap. Compress in Editor.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftWhite
                        )
                    }
                }
            }
        }

        // Inputs: My Name, Offender Name, Game
        item {
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PureWhite,
                unfocusedBorderColor = BorderSubtle,
                focusedContainerColor = SurfaceCard,
                unfocusedContainerColor = SurfaceCard,
                focusedLabelColor = PureWhite,
                unfocusedLabelColor = MutedGray,
                focusedPlaceholderColor = MutedGray,
                unfocusedPlaceholderColor = MutedGray,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.reporterName,
                    onValueChange = onReporterChange,
                    placeholder = { Text("My Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_reporter_input")
                )

                OutlinedTextField(
                    value = draft.offenderName,
                    onValueChange = onOffenderChange,
                    placeholder = { Text("Offender Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_offender_input")
                )

                OutlinedTextField(
                    value = draft.gameName,
                    onValueChange = onGameChange,
                    placeholder = { Text("Game") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("report_game_input")
                )
            }
        }

        // Violation Reason Chips (Solid #FFFFFF with #000000 text when selected)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    REPORT_REASONS.forEach { reason ->
                        val selected = reason in draft.selectedReasons
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleReason(reason) },
                            label = {
                                Text(
                                    text = reason,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureWhite,
                                selectedLabelColor = AmoledBlack,
                                containerColor = SurfaceElevated,
                                labelColor = SoftWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = BorderSubtle,
                                selectedBorderColor = PureWhite
                            ),
                            modifier = Modifier.testTag("reason_chip_${reason.replace(" ", "_")}")
                        )
                    }

                    val customActive = showCustomReasonField || draft.customReason.isNotBlank()
                    FilterChip(
                        selected = customActive,
                        onClick = {
                            if (customActive) {
                                showCustomReasonField = false
                                onCustomReasonChange("")
                            } else {
                                showCustomReasonField = true
                            }
                        },
                        label = {
                            Text(
                                text = "Custom",
                                fontWeight = if (customActive) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PureWhite,
                            selectedLabelColor = AmoledBlack,
                            containerColor = SurfaceElevated,
                            labelColor = SoftWhite
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = customActive,
                            borderColor = BorderSubtle,
                            selectedBorderColor = PureWhite
                        ),
                        modifier = Modifier.testTag("reason_chip_Custom")
                    )
                }

                AnimatedVisibility(visible = showCustomReasonField || draft.customReason.isNotBlank()) {
                    OutlinedTextField(
                        value = draft.customReason,
                        onValueChange = onCustomReasonChange,
                        placeholder = { Text("Custom violation reason") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PureWhite,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = SurfaceCard,
                            unfocusedContainerColor = SurfaceCard,
                            focusedPlaceholderColor = MutedGray,
                            unfocusedPlaceholderColor = MutedGray,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_custom_reason_input")
                    )
                }
            }
        }

        // Clean Live Preview Card (#0D0D0D surface, #262626 hairline border)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftWhite,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 42.dp)
                            .testTag("report_preview_text")
                    )

                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(previewText))
                            onCopyConfirmed()
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(48.dp)
                            .testTag("copy_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Report Text",
                            tint = MutedGray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Solid White "Share Bundle" Pill Button
        item {
            Button(
                onClick = onShareBundle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("share_bundle_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PureWhite,
                    contentColor = AmoledBlack
                )
            ) {
                Text(
                    text = "Share Bundle",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        // Recent Local Bundles
        if (uiState.bundles.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Local Bundles (${uiState.bundles.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedGray,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(uiState.bundles, key = { it.id }) { bundle ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bundle.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text(
                                text = "${bundle.reasonsCsv.ifBlank { "General" }} • ${FormatUtils.formatBytesCompact(bundle.totalSizeBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = MutedGray, modifier = Modifier.size(14.dp))
                            Text(
                                text = FormatUtils.formatRemainingTime(bundle.expiresAtMillis, uiState.nowMillis),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedGray
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAttachPicker) {
        ModalBottomSheet(
            onDismissRequest = { showAttachPicker = false },
            containerColor = SurfaceCard,
            contentColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Attach Proof from Vault", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                if (uiState.mediaItems.isEmpty()) {
                    Text(
                        text = "Your Vault is empty. Import a clip or screenshot in Vault, or capture a frame in Editor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedGray,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    uiState.mediaItems.forEach { item ->
                        val selected = item.id in draft.attachedMediaIds
                        Surface(
                            onClick = { onToggleAttachMedia(item.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) PureWhite else BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attach_media_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val thumbFile = item.thumbnailPath?.let { File(it) }
                                if (thumbFile != null && thumbFile.exists()) {
                                    AsyncImage(
                                        model = thumbFile,
                                        contentDescription = item.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 56.dp, height = 40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FormatUtils.formatBytesCompact(item.sizeBytes),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedGray
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Attached",
                                        tint = PureWhite
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun AttachedProofTile(
    item: SandboxMediaEntity,
    onRemove: () -> Unit
) {
    val isVideo = item.mediaType == MediaKind.VIDEO.name
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.5.dp, PureWhite),
        modifier = Modifier
            .size(width = 104.dp, height = 76.dp)
            .testTag("attached_proof_tile_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val thumbFile = item.thumbnailPath?.let { File(it) }
            if (thumbFile != null && thumbFile.exists()) {
                AsyncImage(
                    model = thumbFile,
                    contentDescription = item.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SurfaceHighest)
                )
            }

            // Bottom gradient / size badge like reference UI ("▶ 14.2 MB")
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AmoledBlack.copy(alpha = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (isVideo) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = FormatUtils.formatBytesCompact(item.sizeBytes),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite
                    )
                }
            }

            // Remove button
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(AmoledBlack.copy(alpha = 0.8f))
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Detach Proof",
                    tint = PureWhite,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
