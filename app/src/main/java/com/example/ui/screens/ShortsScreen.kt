package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun ShortsScreen(
    editorConfig: VideoEditConfig,
    shortsConfig: ShortsConfig,
    isRendering: Boolean,
    onChooseVideos: () -> Unit,
    onLoadDemoClip: () -> Unit,
    onHookChange: (String) -> Unit,
    onCaptionChange: (String) -> Unit,
    onDurationPresetChange: (Int) -> Unit,
    onCropToFillChange: (Boolean) -> Unit,
    onMirrorChange: (Boolean) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onAccentColorChange: (androidx.compose.ui.graphics.Color) -> Unit,
    onSelectMusic: (BundledMusicTrack?) -> Unit,
    onRenderShort: () -> Unit
) {
    val activeTemplate = StudioCatalog.templateById(editorConfig.selectedTemplateId)
    val durationPresets = listOf(15 to "15s", 30 to "30s", 60 to "60s", 0 to "Full")
    val speedPresets = listOf(1.0f, 1.05f, 1.10f, 1.15f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Centered 9:16 Vertical Preview Card
        StudioCard(contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.ElectricBolt, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                    Text("9:16 Vertical Preview", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                }
                Text(
                    text = if (shortsConfig.durationPresetSec == 0) "Full Length" else "Max ${shortsConfig.durationPresetSec}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                FramedVideoPreview(
                    videoUri = editorConfig.selectedVideos.firstOrNull()?.uri,
                    template = activeTemplate,
                    config = editorConfig,
                    onLoadDemoClick = onLoadDemoClip,
                    isVerticalShort = true,
                    shortHookTitle = shortsConfig.hookTitle,
                    shortCaption = shortsConfig.captionText,
                    shortAccent = shortsConfig.accentColor,
                    shortCropToFill = shortsConfig.cropToFill,
                    shortMirror = shortsConfig.mirrorFlip,
                    modifier = Modifier
                        .width(190.dp)
                        .aspectRatio(9f / 16f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioGradientButton(
                    text = "Choose Source Clip",
                    icon = Icons.Rounded.VideoLibrary,
                    onClick = onChooseVideos,
                    modifier = Modifier.weight(1f),
                    testTag = "shorts_choose_video_btn"
                )
                if (editorConfig.selectedVideos.isEmpty()) {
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
        }

        // Hook & Caption Text Card
        StudioCard {
            Text("Hook & Caption Overlay", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = shortsConfig.hookTitle,
                onValueChange = onHookChange,
                label = { Text("Top Hook Headline") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioBgAlt,
                    unfocusedContainerColor = StudioBgAlt,
                    focusedBorderColor = NeonMagenta,
                    unfocusedBorderColor = StudioBorder
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shorts_hook_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = shortsConfig.captionText,
                onValueChange = onCaptionChange,
                label = { Text("Bottom Caption / Call to Action") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = StudioBgAlt,
                    unfocusedContainerColor = StudioBgAlt,
                    focusedBorderColor = NeonMagenta,
                    unfocusedBorderColor = StudioBorder
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shorts_caption_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text("Frame Accent Color", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf(NeonMagenta, CyanAccent, GoldAccent, BlockerGreen) + StudioCatalog.bandColorPresets).distinct().forEach { col ->
                    val selected = shortsConfig.accentColor == col
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) TextPrimary else StudioBorder,
                                shape = CircleShape
                            )
                            .clickable { onAccentColorChange(col) }
                    )
                }
            }
        }

        // Duration, Speed & Framing Card
        StudioCard {
            Text("Duration Limit", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                durationPresets.forEach { (sec, label) ->
                    val selected = shortsConfig.durationPresetSec == sec
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("shorts_dur_$label"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) NeonMagentaDeep else StudioSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) NeonMagenta else StudioBorder),
                        onClick = { onDurationPresetChange(sec) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                speedPresets.forEach { spd ->
                    val selected = shortsConfig.speed == spd
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) NeonViolet else StudioSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) NeonPurple else StudioBorder),
                        onClick = { onSpeedChange(spd) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                String.format(Locale.US, "%.2fx", spd),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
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
                Column {
                    Text("Crop to Fill 9:16", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("Zoom video edge-to-edge vertically", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Switch(
                    checked = shortsConfig.cropToFill,
                    onCheckedChange = onCropToFillChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = NeonMagenta)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Mirror Flip Video", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("Horizontal flip for transformative framing", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Switch(
                    checked = shortsConfig.mirrorFlip,
                    onCheckedChange = onMirrorChange,
                    colors = SwitchDefaults.colors(checkedThumbColor = TextPrimary, checkedTrackColor = NeonMagenta)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text("Background Bed Track", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (shortsConfig.bundledMusic == null) StudioSurfaceHighest else StudioSurfaceHigh,
                    border = BorderStroke(1.dp, if (shortsConfig.bundledMusic == null) TextPrimary else StudioBorder),
                    onClick = { onSelectMusic(null) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("None", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
                StudioCatalog.bundledMusicTracks.forEach { track ->
                    val selected = shortsConfig.bundledMusic?.id == track.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) NeonViolet else StudioSurfaceHigh,
                        border = BorderStroke(1.dp, if (selected) NeonMagenta else StudioBorder),
                        onClick = { onSelectMusic(track) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(track.title, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }
                }
            }
        }

        StudioGradientButton(
            text = if (isRendering) "RENDERING SHORT..." else "RENDER SHORT (9:16)",
            icon = Icons.Rounded.ElectricBolt,
            onClick = onRenderShort,
            enabled = !isRendering,
            brush = StudioRenderGradient,
            height = 54.dp,
            modifier = Modifier.fillMaxWidth(),
            testTag = "render_short_button"
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}
