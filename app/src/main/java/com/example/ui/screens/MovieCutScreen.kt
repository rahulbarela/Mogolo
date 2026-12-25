package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CutSegment
import com.example.data.model.SelectedMedia
import com.example.data.model.StudioCatalog
import com.example.data.model.VideoEditConfig
import com.example.engine.MediaMetadataHelper
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun MovieCutScreen(
    sourceVideo: SelectedMedia?,
    editorConfig: VideoEditConfig,
    segments: List<CutSegment>,
    applyTemplate: Boolean,
    isRendering: Boolean,
    onChooseCutVideo: () -> Unit,
    onLoadDemoClip: () -> Unit,
    onToggleApplyTemplate: (Boolean) -> Unit,
    onRangeChange: (Long, Long) -> Unit,
    onGenerateSplitParts: (Int) -> Unit,
    onExportSegment: (CutSegment) -> Unit,
    onRemoveSegment: (Int) -> Unit
) {
    val activeSource = sourceVideo ?: editorConfig.selectedVideos.firstOrNull()
    val totalMs = (activeSource?.durationMs ?: 60_000L).coerceAtLeast(10_000L)
    val activeTemplate = StudioCatalog.templateById(editorConfig.selectedTemplateId)

    var sliderRange by remember(activeSource?.uri, totalMs) {
        mutableStateOf(0f..totalMs.toFloat().coerceAtMost(60_000f))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Source Player Card
        StudioCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                    Text("Movie Clipper & Splitter", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                if (activeSource != null) {
                    Text(
                        text = MediaMetadataHelper.formatDuration(activeSource.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FramedVideoPreview(
                videoUri = activeSource?.uri,
                template = activeTemplate,
                config = editorConfig.copy(fullScreen = true),
                onLoadDemoClick = onLoadDemoClip,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioGradientButton(
                    text = activeSource?.let { "Change Movie" } ?: "Pick Movie / Clip",
                    icon = Icons.Rounded.VideoFile,
                    onClick = onChooseCutVideo,
                    modifier = Modifier.weight(1f),
                    testTag = "cut_pick_video_btn"
                )
                if (activeSource == null) {
                    OutlinedButton(
                        onClick = onLoadDemoClip,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonMagenta),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Demo", color = TextPrimary)
                    }
                }
            }

            if (activeSource != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${activeSource.displayName}  •  ${MediaMetadataHelper.formatFileSize(activeSource.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Precision Trim Range Card
        StudioCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Custom Trim Range", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(
                    text = "${MediaMetadataHelper.formatDuration(sliderRange.start.toLong())} → ${MediaMetadataHelper.formatDuration(sliderRange.endInclusive.toLong())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            RangeSlider(
                value = sliderRange,
                onValueChange = { next ->
                    if (next.endInclusive - next.start >= 1000f) {
                        sliderRange = next
                        onRangeChange(next.start.toLong(), next.endInclusive.toLong())
                    }
                },
                valueRange = 0f..totalMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimary,
                    activeTrackColor = NeonMagenta,
                    inactiveTrackColor = StudioSurfaceHighest
                ),
                modifier = Modifier.testTag("cut_range_slider")
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text("Auto-Split into Parts", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            val splitOptions = listOf(15 to "15s", 30 to "30s", 60 to "1 min", 120 to "2 min", 300 to "5 min")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                splitOptions.forEach { (sec, label) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceHigh,
                        border = BorderStroke(1.dp, StudioBorder),
                        onClick = { onGenerateSplitParts(sec) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("split_${sec}s")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesomeMotion, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Apply Template & Bands", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("Overlay your Video Edit frame onto cut parts", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Switch(
                    checked = applyTemplate,
                    onCheckedChange = onToggleApplyTemplate,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = NeonMagenta)
                )
            }
        }

        // Queued Cut Segments List
        StudioCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cut Parts (${segments.size})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                if (segments.any { it.isExported }) {
                    Text(
                        "${segments.count { it.isExported }} exported",
                        style = MaterialTheme.typography.labelSmall,
                        color = BlockerGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (segments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Pick a video and tap a split interval above to queue parts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    segments.forEach { seg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = StudioSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (seg.isExported) BlockerGreen else StudioBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (seg.isExported) Icons.Rounded.CheckCircle else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = if (seg.isExported) BlockerGreen else NeonPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(seg.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "${MediaMetadataHelper.formatDuration(seg.startMs)} → ${MediaMetadataHelper.formatDuration(seg.endMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                TextButton(
                                    onClick = { onExportSegment(seg) },
                                    enabled = !isRendering,
                                    modifier = Modifier.testTag("export_segment_${seg.id}")
                                ) {
                                    Text(
                                        if (seg.isExported) "Re-export" else "Export",
                                        color = if (isRendering) TextDisabled else NeonMagenta,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                IconButton(onClick = { onRemoveSegment(seg.id) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove segment",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
