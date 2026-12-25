package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.StudioTab
import com.example.ui.components.RenderStatusFooter
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SafeCutStudioTheme {
                SafeCutStudioApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SafeCutStudioApp(viewModel: StudioViewModel) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val editorConfig by viewModel.editorConfig.collectAsStateWithLifecycle()
    val shortsConfig by viewModel.shortsConfig.collectAsStateWithLifecycle()
    val cutSourceVideo by viewModel.cutSourceVideo.collectAsStateWithLifecycle()
    val cutSegments by viewModel.cutSegments.collectAsStateWithLifecycle()
    val cutApplyTemplate by viewModel.cutApplyTemplate.collectAsStateWithLifecycle()
    val renderState by viewModel.renderState.collectAsStateWithLifecycle()
    val renderLogs by viewModel.renderLogs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showSettings by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var colorPickerTarget by remember { mutableStateOf<String?>(null) } // "top" or "bottom"

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Back handler returns secondary tabs to Video Edit tab
    BackHandler(enabled = selectedTab != StudioTab.VIDEO_EDIT) {
        viewModel.selectTab(StudioTab.VIDEO_EDIT)
    }

    // Zero-permission Android Photo Picker launchers (Play Policy compliant!)
    val multiVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.onVideosPicked(uris)
    }

    val personalVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onPersonalVideoPicked(uri)
    }

    val cutVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onCutVideoPicked(uri)
    }

    val customMusicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.onCustomMusicPicked(uri)
        }
    }

    val outputFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            viewModel.onOutputFolderPicked(treeUri)
        }
    }

    val openVideoIntent: (Uri) -> Unit = { uri ->
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Play Video"))
        } catch (_: Exception) {
            viewModel.selectTab(StudioTab.LOGS)
        }
    }

    val shareVideoIntent: (Uri) -> Unit = { uri ->
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Rendered Video"))
        } catch (_: Exception) {
        }
    }

    Scaffold(
        containerColor = StudioBg,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = StudioSurfaceHighest,
                    contentColor = TextPrimary,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        bottomBar = {
            RenderStatusFooter(
                renderState = renderState,
                onCancel = { viewModel.cancelRender() },
                onOpenOutput = { renderState.lastOutputUri?.let(openVideoIntent) },
                onShareOutput = { renderState.lastOutputUri?.let(shareVideoIntent) }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF151230), StudioBg, Color(0xFF0A0914))
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter)
            ) {
                // APP HEADER (Matches reference screenshot!)
                StudioHeaderBar(
                    onSettingsClick = { showSettings = true },
                    onInfoClick = { showInfo = true }
                )

                // LICENSED / LOCAL ENGINE PILL
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = StudioSurface,
                    border = BorderStroke(1.dp, StudioBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "SafeCut Engine • Local Media3 Ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // 4 PRIMARY TABS (VIDEO EDIT | SHORTS | MOVIE CUT | LOGS)
                StudioTabRow(
                    selectedTab = selectedTab,
                    onSelectTab = { viewModel.selectTab(it) }
                )

                // SCREEN CONTENT
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "studio_tab_content",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        StudioTab.VIDEO_EDIT -> VideoEditScreen(
                            config = editorConfig,
                            isRendering = viewModel.isRendering(),
                            onChooseVideos = {
                                multiVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onClearVideos = { viewModel.clearVideos() },
                            onLoadDemoClip = { viewModel.loadDemoClip() },
                            onChoosePersonalVideo = {
                                personalVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onClearPersonalVideo = { viewModel.clearPersonalVideo() },
                            onPersonalJoinPercentChange = { viewModel.updatePersonalJoinPercent(it) },
                            onChooseCustomMusic = { customMusicPicker.launch(arrayOf("audio/*")) },
                            onSelectBundledMusic = { viewModel.selectBundledMusic(it) },
                            onClearMusic = { viewModel.clearMusic() },
                            onMusicVolumeChange = { viewModel.updateMusicVolume(it) },
                            onSelectTemplate = { viewModel.selectTemplate(it) },
                            onTopTextChange = { viewModel.updateTopBandText(it) },
                            onBottomTextChange = { viewModel.updateBottomBandText(it) },
                            onOpenTopColorPicker = { colorPickerTarget = "top" },
                            onOpenBottomColorPicker = { colorPickerTarget = "bottom" },
                            onTopBoldChange = { viewModel.toggleTopTextBold(it) },
                            onBottomBoldChange = { viewModel.toggleBottomTextBold(it) },
                            onSelectBlocker = { viewModel.selectBlocker(it) },
                            onSelectBlockerPosition = { viewModel.selectBlockerPosition(it) },
                            onToggleFullScreen = { viewModel.toggleFullScreen(it) },
                            onToggleSubtleMotion = { viewModel.toggleSubtleMotion(it) },
                            onToggleAudioSafeShape = { viewModel.toggleAudioSafeShape(it) },
                            onAudioSpeedChange = { viewModel.updateAudioSpeed(it) },
                            onToggleStripMetadata = { viewModel.toggleStripMetadata(it) },
                            onChooseOutputFolder = { outputFolderPicker.launch(null) },
                            onRenderClick = { viewModel.startVideoEditRender() }
                        )

                        StudioTab.SHORTS -> ShortsScreen(
                            editorConfig = editorConfig,
                            shortsConfig = shortsConfig,
                            isRendering = viewModel.isRendering(),
                            onChooseVideos = {
                                multiVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onLoadDemoClip = { viewModel.loadDemoClip() },
                            onHookChange = { viewModel.updateShortsHook(it) },
                            onCaptionChange = { viewModel.updateShortsCaption(it) },
                            onDurationPresetChange = { viewModel.updateShortsDuration(it) },
                            onCropToFillChange = { viewModel.toggleShortsCropToFill(it) },
                            onMirrorChange = { viewModel.toggleShortsMirror(it) },
                            onSpeedChange = { viewModel.updateShortsSpeed(it) },
                            onAccentColorChange = { viewModel.updateShortsAccent(it) },
                            onSelectMusic = { viewModel.selectShortsMusic(it) },
                            onRenderShort = { viewModel.startShortsRender() }
                        )

                        StudioTab.MOVIE_CUT -> MovieCutScreen(
                            sourceVideo = cutSourceVideo,
                            editorConfig = editorConfig,
                            segments = cutSegments,
                            applyTemplate = cutApplyTemplate,
                            isRendering = viewModel.isRendering(),
                            onChooseCutVideo = {
                                cutVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onLoadDemoClip = { viewModel.loadDemoClip() },
                            onToggleApplyTemplate = { viewModel.toggleCutApplyTemplate(it) },
                            onRangeChange = { s, e -> viewModel.updateCustomTrimRange(s, e) },
                            onGenerateSplitParts = { viewModel.generateSplitParts(it) },
                            onExportSegment = { viewModel.exportCutSegment(it) },
                            onRemoveSegment = { viewModel.removeCutSegment(it) }
                        )

                        StudioTab.LOGS -> LogsScreen(
                            renderState = renderState,
                            editorConfig = editorConfig,
                            logs = renderLogs,
                            onPlayUri = openVideoIntent,
                            onShareUri = shareVideoIntent,
                            onDeleteLog = { viewModel.deleteLog(it) },
                            onClearAllLogs = { viewModel.clearAllLogs() },
                            onShowMessage = { msg -> viewModel.showToast(msg) }
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        StudioSettingsDialog(
            config = editorConfig,
            onSelectQuality = { viewModel.selectExportQuality(it) },
            onToggleMetadata = { viewModel.toggleStripMetadata(it) },
            onResetFolder = { viewModel.resetOutputFolder() },
            onDismiss = { showSettings = false }
        )
    }

    if (showInfo) {
        StudioInfoDialog(
            onCopySetup = { msg -> viewModel.showToast(msg) },
            onDismiss = { showInfo = false }
        )
    }

    colorPickerTarget?.let { target ->
        ColorPickerDialog(
            title = if (target == "top") "Top Band Text Color" else "Bottom Band Text Color",
            currentColor = if (target == "top") editorConfig.topTextColor else editorConfig.bottomTextColor,
            onColorSelected = { col ->
                if (target == "top") viewModel.updateTopTextColor(col)
                else viewModel.updateBottomTextColor(col)
            },
            onDismiss = { colorPickerTarget = null }
        )
    }
}

@Composable
private fun StudioHeaderBar(
    onSettingsClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(listOf(NeonMagenta, NeonViolet))
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.VideoSettings,
                contentDescription = "SafeCut Studio",
                tint = TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "SafeCut Studio",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Video Processing & Copyright Safe Tools",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onSettingsClick, modifier = Modifier.testTag("settings_button")) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextSecondary)
        }
        IconButton(onClick = onInfoClick, modifier = Modifier.testTag("info_button")) {
            Icon(Icons.Rounded.Info, contentDescription = "Guide and Info", tint = TextSecondary)
        }
    }
}

@Composable
private fun StudioTabRow(
    selectedTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StudioTabItem(StudioTab.VIDEO_EDIT, Icons.Rounded.MovieCreation, selectedTab == StudioTab.VIDEO_EDIT, { onSelectTab(StudioTab.VIDEO_EDIT) }, Modifier.weight(1f))
        StudioTabItem(StudioTab.SHORTS, Icons.Rounded.ElectricBolt, selectedTab == StudioTab.SHORTS, { onSelectTab(StudioTab.SHORTS) }, Modifier.weight(1f))
        StudioTabItem(StudioTab.MOVIE_CUT, Icons.Rounded.Videocam, selectedTab == StudioTab.MOVIE_CUT, { onSelectTab(StudioTab.MOVIE_CUT) }, Modifier.weight(1f))
        StudioTabItem(StudioTab.LOGS, Icons.AutoMirrored.Rounded.ListAlt, selectedTab == StudioTab.LOGS, { onSelectTab(StudioTab.LOGS) }, Modifier.weight(1f))
    }
}

@Composable
private fun StudioTabItem(
    tab: StudioTab,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .height(54.dp)
            .testTag("tab_${tab.name.lowercase()}"),
        shape = shape,
        color = if (selected) Color.Transparent else StudioSurface,
        border = BorderStroke(1.dp, if (selected) NeonMagenta.copy(alpha = 0.8f) else StudioBorder),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (selected) Modifier.background(
                        Brush.verticalGradient(listOf(NeonMagenta, NeonViolet))
                    ) else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = if (selected) TextPrimary else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) TextPrimary else TextSecondary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
