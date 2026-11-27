package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.FormatUtils
import com.example.data.MediaKind
import com.example.data.SandboxMediaEntity
import com.example.ui.MainUiState
import com.example.ui.ReportDraftState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceHighest
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

private val REPORT_REASONS = listOf(
    "Speedhack",
    "Wallhack / ESP",
    "Aimbot",
    "Bug Abuse",
    "Toxicity",
    "Griefing",
    "Teaming"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    uiState: MainUiState,
    draft: ReportDraftState,
    previewText: String,
    onReporterChange: (String) -> Unit,
    onOffenderChange: (String) -> Unit,
    onMatchInfoChange: (String) -> Unit,
    onToggleReason: (String) -> Unit,
    onCustomReasonChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleAttachMedia: (String) -> Unit,
    onShareBundle: () -> Unit,
    onCopyConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val attachedItems = uiState.mediaItems.filter { it.id in draft.attachedMediaIds }
    val totalBundleBytes = attachedItems.sumOf { it.sizeBytes }
    val exceedsDiscord20Mb = totalBundleBytes > 20_000_000L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .testTag("report_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Structured Report Fields Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Build Report", style = MaterialTheme.typography.titleLarge, color = TextPrimary)

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = BorderSubtle,
                        focusedLabelColor = CyanAccent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )

                    OutlinedTextField(
                        value = draft.reporterName,
                        onValueChange = onReporterChange,
                        label = { Text("My Name / ID") },
                        placeholder = { Text("e.g. RektNinja#1337") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_reporter_input")
                    )

                    OutlinedTextField(
                        value = draft.offenderName,
                        onValueChange = onOffenderChange,
                        label = { Text("Offender Name / ID") },
                        placeholder = { Text("e.g. SusPlayer_99") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_offender_input")
                    )

                    OutlinedTextField(
                        value = draft.matchInfo,
                        onValueChange = onMatchInfoChange,
                        label = { Text("Match / Server ID (optional)") },
                        placeholder = { Text("e.g. EU-Ranked #88412 • Round 9") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Violation Reason", style = MaterialTheme.typography.titleSmall, color = TextPrimary)

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        REPORT_REASONS.forEach { reason ->
                            val selected = reason in draft.selectedReasons
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleReason(reason) },
                                label = { Text(reason) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent,
                                    selectedLabelColor = AmoledBlack,
                                    containerColor = SurfaceElevated,
                                    labelColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("reason_chip_${reason.replace(" ", "_")}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.customReason,
                        onValueChange = onCustomReasonChange,
                        label = { Text("Custom Reason (optional)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = draft.notes,
                        onValueChange = onNotesChange,
                        label = { Text("Incident Notes / Timestamps") },
                        placeholder = { Text("e.g. 0:14 snapped behind smoke") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_notes_input")
                    )
                }
            }
        }

        // Attached Media Selector Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Attach Vault Proof", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = "${attachedItems.size} selected • ${FormatUtils.formatBytes(totalBundleBytes)}",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (exceedsDiscord20Mb) AmberWarn else CyanAccent
                        )
                    }

                    if (uiState.mediaItems.isEmpty()) {
                        Text(
                            text = "No clips or screenshots in Vault yet. Import media in the Vault tab to attach.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(uiState.mediaItems, key = { it.id }) { item ->
                                AttachmentThumbCard(
                                    item = item,
                                    selected = item.id in draft.attachedMediaIds,
                                    onClick = { onToggleAttachMedia(item.id) }
                                )
                            }
                        }
                    }

                    if (exceedsDiscord20Mb) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AmberContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Bundle exceeds 20 MB Discord limit. Compress clips in Editor first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberWarn
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Formatted Preview + Copy & Share Bundle Actions
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Report Bundle Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = previewText,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("report_preview_text")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(previewText))
                                onCopyConfirmed()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("copy_report_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Report", color = TextPrimary)
                        }

                        Button(
                            onClick = onShareBundle,
                            modifier = Modifier
                                .weight(1.15f)
                                .height(50.dp)
                                .testTag("share_bundle_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = AmoledBlack)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Bundle", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Recent Bundle History
        if (uiState.bundles.isNotEmpty()) {
            item {
                Text(
                    text = "Recent Local Bundles (${uiState.bundles.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(uiState.bundles, key = { it.id }) { bundle ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bundle.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "${bundle.reasonsCsv.ifBlank { "General" }} • ${FormatUtils.formatBytes(bundle.totalSizeBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoDelete, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                            Text(
                                text = FormatUtils.formatRemainingTime(bundle.expiresAtMillis, uiState.nowMillis),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentThumbCard(
    item: SandboxMediaEntity,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.5.dp, if (selected) CyanAccent else BorderSubtle),
        modifier = Modifier
            .width(126.dp)
            .clickable(onClick = onClick)
            .testTag("attach_media_${item.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .background(SurfaceHighest)
            ) {
                val thumbFile = item.thumbnailPath?.let { File(it) }
                if (thumbFile != null && thumbFile.exists()) {
                    AsyncImage(
                        model = thumbFile,
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(AmoledBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Attached",
                            tint = EmeraldSafe,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AmoledBlack.copy(alpha = 0.78f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                ) {
                    Text(
                        text = if (item.mediaType == MediaKind.VIDEO.name) "CLIP" else "SHOT",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(7.dp)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = FormatUtils.formatBytes(item.sizeBytes),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}
