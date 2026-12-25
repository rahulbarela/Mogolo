package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.ExportQuality
import com.example.data.model.StudioCatalog
import com.example.data.model.VideoEditConfig
import com.example.engine.FfmpegScriptGenerator
import com.example.ui.theme.*

@Composable
fun ColorPickerDialog(
    title: String,
    currentColor: Color,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StudioCatalog.bandColorPresets.take(4).forEach { col ->
                        ColorCircleItem(col, col == currentColor) {
                            onColorSelected(col)
                            onDismiss()
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StudioCatalog.bandColorPresets.drop(4).forEach { col ->
                        ColorCircleItem(col, col == currentColor) {
                            onColorSelected(col)
                            onDismiss()
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Close", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun ColorCircleItem(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.5.dp,
                color = if (selected) Color.White else StudioBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected color",
                tint = Color.Black,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun StudioSettingsDialog(
    config: VideoEditConfig,
    onSelectQuality: (ExportQuality) -> Unit,
    onToggleMetadata: (Boolean) -> Unit,
    onResetFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = NeonMagenta)
                    Text("Export Settings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }

                Text("Output Resolution & Bitrate", style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportQuality.entries.forEach { q ->
                        val selected = config.exportQuality == q
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) NeonViolet.copy(alpha = 0.35f) else StudioSurfaceHigh,
                            border = BorderStroke(1.dp, if (selected) NeonMagenta else StudioBorder),
                            onClick = { onSelectQuality(q) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(q.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "${(q.height * 16) / 9}×${q.height} • ${q.bitrateBps / 1000} kbps H.264",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = NeonMagenta)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = StudioBorderSoft)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Strip Metadata Tags", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                        Text("Clears title, encoder, artist & source tags", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Switch(
                        checked = config.stripMetadata,
                        onCheckedChange = onToggleMetadata,
                        colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = NeonMagenta)
                    )
                }

                OutlinedButton(
                    onClick = onResetFolder,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StudioBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Output Folder to Default", color = TextPrimary)
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagentaDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Done", color = TextPrimary)
                }
            }
        }
    }
}

@Composable
fun StudioInfoDialog(
    onCopySetup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = CyanAccent)
                    Text("SafeCut Studio Guide", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }

                Text(
                    "Built-in Processing Pipeline",
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldBright
                )
                Text(
                    "SafeCut Studio processes videos directly on your device using Jetpack Media3 hardware encoding — no external Termux install required for normal exports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Text(
                    "Included Assets",
                    style = MaterialTheme.typography.titleSmall,
                    color = BlockerGreen
                )
                Text(
                    "• Blocker One: Built-in Like & Subscribe CTA clip\n• Blocker Two & Three: Animated CTA end-slates\n• 3 Ambient Music Beds: Piano Calm, Soft Keys, Ambient Flow\n• 10 Frame Templates including Retro Grid & Royal Maroon 3D",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 19.sp
                )

                Text(
                    "Optional Termux FFmpeg Setup",
                    style = MaterialTheme.typography.titleSmall,
                    color = CyanAccent
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(StudioBg)
                        .padding(10.dp)
                ) {
                    Text(
                        text = FfmpegScriptGenerator.termuxSetupCommand,
                        style = MaterialTheme.typography.labelSmall,
                        color = BandLime,
                        fontSize = 10.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(FfmpegScriptGenerator.termuxSetupCommand))
                            onCopySetup("Termux setup copied")
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CyanAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Setup", color = TextPrimary)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMagentaDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Got it", color = TextPrimary)
                    }
                }
            }
        }
    }
}
