package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.RenderLogEntity
import com.example.data.model.RenderState
import com.example.data.model.VideoEditConfig
import com.example.engine.FfmpegScriptGenerator
import com.example.ui.components.StudioCard
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(
    renderState: RenderState,
    editorConfig: VideoEditConfig,
    logs: List<RenderLogEntity>,
    onPlayUri: (Uri) -> Unit,
    onShareUri: (Uri) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onClearAllLogs: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var showScriptTab by remember { mutableIntStateOf(0) } // 0 = Full Screen, 1 = Half Screen, 2 = Termux Setup
    val dateFormat = remember { SimpleDateFormat("MMM dd • hh:mm a", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // LIVE ENGINE CONSOLE
        item {
            StudioCard(contentPadding = PaddingValues(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null, tint = BlockerGreen, modifier = Modifier.size(18.dp))
                        Text("Engine Console", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    TextButton(
                        onClick = onClearAllLogs,
                        modifier = Modifier.testTag("clear_all_logs_btn")
                    ) {
                        Text("Clear All", color = BlockerRose, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 90.dp, max = 160.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioBg)
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        renderState.consoleLines.takeLast(8).forEach { line ->
                            val lineColor = when {
                                line.startsWith("[ERROR]") -> BlockerRose
                                line.startsWith("[WARN]") || line.startsWith("[CANCEL]") -> GoldBright
                                line.startsWith("[SAVE]") -> BlockerGreen
                                line.startsWith("[MEDIA]") || line.startsWith("[BGM]") -> CyanAccent
                                else -> TextSecondary
                            }
                            Text(
                                text = line,
                                style = MaterialTheme.typography.labelSmall,
                                color = lineColor,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // DYNAMIC FFMPEG COMMAND & TERMUX SETUP GENERATOR (from user's attached .txt scripts!)
        item {
            StudioCard(contentPadding = PaddingValues(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Text("FFmpeg Command Export", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Text(
                    text = "Live scripts synced with your selected video, template, music & speed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Full Screen", "Half Screen", "Termux Setup").forEachIndexed { idx, label ->
                        val selected = showScriptTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("ffmpeg_tab_$idx"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NeonViolet else StudioSurfaceHigh,
                            border = BorderStroke(1.dp, if (selected) NeonMagenta else StudioBorder),
                            onClick = { showScriptTab = idx }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val scriptText = remember(showScriptTab, editorConfig) {
                    when (showScriptTab) {
                        0 -> FfmpegScriptGenerator.generateFullScreenCommand(editorConfig)
                        1 -> FfmpegScriptGenerator.generateHalfScreenCommand(editorConfig)
                        else -> FfmpegScriptGenerator.termuxSetupCommand
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioBg)
                        .padding(10.dp)
                ) {
                    Text(
                        text = scriptText,
                        style = MaterialTheme.typography.labelSmall,
                        color = BandLime,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(scriptText))
                        onShowMessage("FFmpeg command copied to clipboard")
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonMagenta),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("copy_ffmpeg_btn")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Command", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // RENDER HISTORY HEADER
        item {
            Text(
                text = "Render History (${logs.size})",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        if (logs.isEmpty()) {
            item {
                StudioCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No renders yet", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                        Text(
                            "Processed videos, Shorts, and cut parts will be saved here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            items(logs, key = { it.id }) { entry ->
                val statusColor = when (entry.status) {
                    "COMPLETED" -> BlockerGreen
                    "FAILED" -> BlockerRose
                    else -> GoldBright
                }
                StudioCard(contentPadding = PaddingValues(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (entry.status) {
                                "COMPLETED" -> Icons.Rounded.CheckCircle
                                "FAILED" -> Icons.Rounded.Error
                                else -> Icons.Rounded.Cancel
                            },
                            contentDescription = entry.status,
                            tint = statusColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.mode} • ${entry.templateName} • ${dateFormat.format(Date(entry.timestampMs))}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteLog(entry.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete log", tint = TextMuted)
                        }
                    }

                    if (entry.outputUri != null && entry.status == "COMPLETED") {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { onPlayUri(Uri.parse(entry.outputUri)) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BlockerGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BlockerGreen, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onShareUri(Uri.parse(entry.outputUri)) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CyanAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", color = TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
