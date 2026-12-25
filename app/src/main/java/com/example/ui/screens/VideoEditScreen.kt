package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun VideoEditScreen(
    config: VideoEditConfig,
    isRendering: Boolean,
    onChooseVideos: () -> Unit,
    onClearVideos: () -> Unit,
    onLoadDemoClip: () -> Unit,
    onChoosePersonalVideo: () -> Unit,
    onClearPersonalVideo: () -> Unit,
    onPersonalJoinPercentChange: (Int) -> Unit,
    onChooseCustomMusic: () -> Unit,
    onSelectBundledMusic: (BundledMusicTrack?) -> Unit,
    onClearMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSelectTemplate: (FrameTemplate) -> Unit,
    onTopTextChange: (String) -> Unit,
    onBottomTextChange: (String) -> Unit,
    onOpenTopColorPicker: () -> Unit,
    onOpenBottomColorPicker: () -> Unit,
    onTopBoldChange: (Boolean) -> Unit,
    onBottomBoldChange: (Boolean) -> Unit,
    onSelectBlocker: (BlockerOption) -> Unit,
    onSelectBlockerPosition: (BlockerPosition) -> Unit,
    onToggleFullScreen: (Boolean) -> Unit,
    onToggleSubtleMotion: (Boolean) -> Unit,
    onToggleAudioSafeShape: (Boolean) -> Unit,
    onAudioSpeedChange: (Float) -> Unit,
    onToggleStripMetadata: (Boolean) -> Unit,
    onChooseOutputFolder: () -> Unit,
    onRenderClick: () -> Unit
) {
    val activeTemplate = remember(config.selectedTemplateId) {
        StudioCatalog.templateById(config.selectedTemplateId)
    }
    val scrollState = rememberScrollState()
    var showSafetyDetails by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // TOP ROW: PREVIEW + TEMPLATES (Matches reference screenshot side-by-side studio deck!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // PREVIEW Card
            StudioCard(
                modifier = Modifier.weight(1.06f),
                contentPadding = PaddingValues(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MovieFilter,
                        contentDescription = null,
                        tint = NeonMagenta,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "PREVIEW",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }

                FramedVideoPreview(
                    videoUri = config.selectedVideos.firstOrNull()?.uri,
                    template = activeTemplate,
                    config = config,
                    onLoadDemoClick = onLoadDemoClip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                )
            }

            // TEMPLATES Card
            StudioCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = NeonMagenta,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "TEMPLATES",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }

                Text(
                    text = "${activeTemplate.indexLabel} • ${activeTemplate.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                val row1 = StudioCatalog.templates.take(5)
                val row2 = StudioCatalog.templates.drop(5)
                val tplScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(tplScroll),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row1.forEach { tpl ->
                            TemplateThumbnailCard(
                                template = tpl,
                                selected = tpl.id == config.selectedTemplateId,
                                onClick = { onSelectTemplate(tpl) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row2.forEach { tpl ->
                            TemplateThumbnailCard(
                                template = tpl,
                                selected = tpl.id == config.selectedTemplateId,
                                onClick = { onSelectTemplate(tpl) }
                            )
                        }
                    }
                }
            }
        }

        // CHOOSE VIDEO(S) ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioGradientButton(
                text = "Choose video(s)",
                icon = Icons.Rounded.VideoLibrary,
                onClick = onChooseVideos,
                modifier = Modifier.weight(1.1f),
                testTag = "choose_videos_button"
            )

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable(onClick = { if (config.selectedVideos.isEmpty()) onLoadDemoClip() else onChooseVideos() }),
                shape = RoundedCornerShape(10.dp),
                color = StudioSurface,
                border = BorderStroke(1.dp, StudioBorder)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val label = when (config.selectedVideos.size) {
                        0 -> "No clip (tap demo)"
                        1 -> config.selectedVideos.first().displayName
                        else -> "${config.selectedVideos.size} videos queued"
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (config.selectedVideos.isEmpty()) TextMuted else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            StudioSquareIconButton(
                icon = Icons.Rounded.FolderOpen,
                contentDescription = "Choose video file",
                onClick = onChooseVideos,
                tint = TextSecondary,
                testTag = "folder_pick_video_btn"
            )

            StudioSquareIconButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = "Clear selected videos",
                onClick = onClearVideos,
                tint = if (config.selectedVideos.isNotEmpty()) BlockerRose else TextDisabled,
                testTag = "clear_videos_btn"
            )
        }

        // CHOOSE PERSONAL VIDEO + JOIN AT % SLIDER
        StudioCard(contentPadding = PaddingValues(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioGradientButton(
                    text = "Choose personal video",
                    icon = Icons.Rounded.Videocam,
                    onClick = onChoosePersonalVideo,
                    modifier = Modifier.weight(1f),
                    testTag = "choose_personal_video_btn"
                )
                StudioSquareIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear personal video",
                    onClick = onClearPersonalVideo,
                    tint = if (config.personalVideo != null) BlockerRose else TextDisabled,
                    testTag = "clear_personal_video_btn"
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = config.personalVideo?.let { "Selected: ${it.displayName}" }
                    ?: "None — the video will play whole",
                style = MaterialTheme.typography.bodySmall,
                color = if (config.personalVideo != null) BlockerGreen else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Personal video joins at",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Slider(
                    value = config.personalJoinPercent.toFloat(),
                    onValueChange = { onPersonalJoinPercentChange(it.toInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimary,
                        activeTrackColor = NeonMagenta,
                        inactiveTrackColor = StudioSurfaceHighest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("personal_join_slider")
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonMagentaDeep
                ) {
                    Text(
                        text = "${config.personalJoinPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // CHOOSE MUSIC (Device Audio + 3 Bundled Ambient Tracks!)
        StudioCard(contentPadding = PaddingValues(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioGradientButton(
                    text = "Choose music",
                    icon = Icons.Rounded.MusicNote,
                    onClick = onChooseCustomMusic,
                    modifier = Modifier.weight(1f),
                    testTag = "choose_music_btn"
                )
                Text(
                    text = config.customMusic?.displayName
                        ?: config.bundledMusic?.title
                        ?: "No music",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (config.customMusic != null || config.bundledMusic != null) CyanAccent else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.7f)
                )
                StudioSquareIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear music",
                    onClick = onClearMusic,
                    tint = if (config.customMusic != null || config.bundledMusic != null) BlockerRose else TextDisabled,
                    testTag = "clear_music_btn"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick chips for the user's bundled music tracks!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioCatalog.bundledMusicTracks.forEach { track ->
                    val isSelected = config.bundledMusic?.id == track.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) NeonViolet else StudioSurfaceHigh,
                        border = BorderStroke(1.dp, if (isSelected) NeonMagenta else StudioBorder),
                        onClick = { onSelectBundledMusic(if (isSelected) null else track) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bgm_${track.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.GraphicEq else Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = if (isSelected) GoldBright else TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            if (config.bundledMusic != null || config.customMusic != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeDown,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("BGM Vol", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Slider(
                        value = config.musicVolume,
                        onValueChange = onMusicVolumeChange,
                        valueRange = 0.05f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = NeonPurple,
                            inactiveTrackColor = StudioSurfaceHighest
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(config.musicVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }
            }
        }

        // TOP & BOTTOM BAND TEXT
        StudioCard(contentPadding = PaddingValues(10.dp)) {
            BandTextEditorRow(
                label = "Top band text",
                value = config.topBandText,
                onValueChange = onTopTextChange,
                selectedColor = config.topTextColor,
                onColorClick = onOpenTopColorPicker,
                isBold = config.topTextBold,
                onBoldChange = onTopBoldChange,
                inputTag = "top_band_input"
            )
            Spacer(modifier = Modifier.height(6.dp))
            BandTextEditorRow(
                label = "Bottom band text",
                value = config.bottomBandText,
                onValueChange = onBottomTextChange,
                selectedColor = config.bottomTextColor,
                onColorClick = onOpenBottomColorPicker,
                isBold = config.bottomTextBold,
                onBoldChange = onBottomBoldChange,
                inputTag = "bottom_band_input"
            )
        }

        // BLOCKER VIDEO (BUILT-IN)
        BlockerSelectorCard(
            selectedOption = config.blockerOption,
            selectedPosition = config.blockerPosition,
            onSelectOption = onSelectBlocker,
            onSelectPosition = onSelectBlockerPosition
        )

        // FULL SCREEN + SAFETY FILTERS (FFmpeg Script Parity!)
        StudioCard(contentPadding = PaddingValues(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleFullScreen(!config.fullScreen) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = config.fullScreen,
                    onCheckedChange = onToggleFullScreen,
                    colors = CheckboxDefaults.colors(
                        checkedColor = NeonMagenta,
                        uncheckedColor = StudioBorder,
                        checkmarkColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("full_screen_checkbox")
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Full Screen",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = if (config.fullScreen) {
                            "The video fills the whole middle band"
                        } else {
                            "Half-screen framed mode inside template border"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                TextButton(
                    onClick = { showSafetyDetails = !showSafetyDetails },
                    modifier = Modifier.testTag("toggle_safety_fx_btn")
                ) {
                    Text(
                        text = if (showSafetyDetails) "Hide FX" else "Safe FX",
                        color = CyanAccent,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Icon(
                        imageVector = if (showSafetyDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (showSafetyDetails) {
                HorizontalDivider(color = StudioBorderSoft, modifier = Modifier.padding(vertical = 8.dp))

                FilterToggleRow(
                    title = "Anti-Fingerprint Motion Pan",
                    subtitle = "Subtle sinusoidal zoom & framing shift",
                    checked = config.subtleMotionEffect,
                    onCheckedChange = onToggleSubtleMotion
                )
                FilterToggleRow(
                    title = "Safe Audio EQ & Stereo Shift",
                    subtitle = "Slight pitch shift + L/R channel balancing",
                    checked = config.audioSafeShape,
                    onCheckedChange = onToggleAudioSafeShape
                )
                FilterToggleRow(
                    title = "Strip Export Metadata",
                    subtitle = "Removes title, encoder & source tags",
                    checked = config.stripMetadata,
                    onCheckedChange = onToggleStripMetadata
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Audio Speed",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Slider(
                        value = config.audioSpeed,
                        onValueChange = onAudioSpeedChange,
                        valueRange = 0.9f..1.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = CyanAccent,
                            inactiveTrackColor = StudioSurfaceHighest
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.2fx", config.audioSpeed),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright
                    )
                }
            }
        }

        // OUTPUT FOLDER ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = config.outputFolderLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onChooseOutputFolder,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, StudioBorder),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("choose_folder_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Choose folder",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
            }
        }

        // BIG RENDER CTA (Matches screenshot!)
        StudioGradientButton(
            text = if (isRendering) "RENDERING..." else "RENDER",
            icon = if (isRendering) Icons.Rounded.Autorenew else Icons.Rounded.PlayArrow,
            onClick = onRenderClick,
            enabled = !isRendering,
            brush = StudioRenderGradient,
            height = 54.dp,
            modifier = Modifier.fillMaxWidth(),
            testTag = "render_button"
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun FilterToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                fontSize = 11.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = NeonMagenta,
                uncheckedTrackColor = StudioSurfaceHighest
            )
        )
    }
}
