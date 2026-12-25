package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.example.R
import com.example.data.db.AppDatabase
import com.example.data.db.RenderLogEntity
import com.example.data.model.*
import com.example.data.repository.RenderLogRepository
import com.example.data.repository.StudioPreferencesRepository
import com.example.engine.MediaMetadataHelper
import com.example.engine.RenderCallbacks
import com.example.engine.VideoRenderEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val logRepository = RenderLogRepository(AppDatabase.getInstance(appContext).renderLogDao())
    private val prefsRepository = StudioPreferencesRepository(appContext)
    private val renderEngine = VideoRenderEngine(appContext)

    private val _selectedTab = MutableStateFlow(StudioTab.VIDEO_EDIT)
    val selectedTab: StateFlow<StudioTab> = _selectedTab.asStateFlow()

    private val _editorConfig = MutableStateFlow(VideoEditConfig())
    val editorConfig: StateFlow<VideoEditConfig> = _editorConfig.asStateFlow()

    private val _shortsConfig = MutableStateFlow(ShortsConfig())
    val shortsConfig: StateFlow<ShortsConfig> = _shortsConfig.asStateFlow()

    private val _cutSourceVideo = MutableStateFlow<SelectedMedia?>(null)
    val cutSourceVideo: StateFlow<SelectedMedia?> = _cutSourceVideo.asStateFlow()

    private val _cutSegments = MutableStateFlow<List<CutSegment>>(emptyList())
    val cutSegments: StateFlow<List<CutSegment>> = _cutSegments.asStateFlow()

    private val _cutApplyTemplate = MutableStateFlow(true)
    val cutApplyTemplate: StateFlow<Boolean> = _cutApplyTemplate.asStateFlow()

    private val _renderState = MutableStateFlow(RenderState())
    val renderState: StateFlow<RenderState> = _renderState.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    val renderLogs: StateFlow<List<RenderLogEntity>> = logRepository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            prefsRepository.prefsFlow.first().let { saved ->
                val quality = ExportQuality.entries.firstOrNull { it.name == saved.qualityName }
                    ?: ExportQuality.HD_720
                _editorConfig.update { current ->
                    current.copy(
                        selectedTemplateId = saved.templateId,
                        topBandText = saved.topBandText,
                        bottomBandText = saved.bottomBandText,
                        fullScreen = saved.fullScreen,
                        stripMetadata = saved.stripMetadata,
                        audioSafeShape = saved.audioSafeShape,
                        subtleMotionEffect = saved.subtleMotionEffect,
                        exportQuality = quality,
                        outputFolderLabel = saved.outputFolderLabel,
                        outputTreeUri = saved.outputTreeUri?.let(Uri::parse)
                    )
                }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _selectedTab.value = tab
    }

    fun showToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun onVideosPicked(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = withContext(Dispatchers.IO) {
                uris.map { MediaMetadataHelper.inspectMedia(appContext, it) }
            }
            _editorConfig.update { it.copy(selectedVideos = inspected) }
            if (_cutSourceVideo.value == null) {
                setCutSourceMedia(inspected.first())
            }
            appendLog("[MEDIA] Loaded ${inspected.size} video(s): ${inspected.first().displayName}")
            _toastMessage.tryEmit("Loaded ${inspected.size} video(s)")
        }
    }

    fun loadDemoClip() {
        viewModelScope.launch {
            val demoMedia = withContext(Dispatchers.IO) {
                val file = MediaMetadataHelper.ensureRawAssetCached(
                    appContext,
                    R.raw.template_retro_grid,
                    "sample_retro_grid.mp4"
                )
                MediaMetadataHelper.inspectMedia(appContext, Uri.fromFile(file))
            }
            val cleaned = demoMedia.copy(displayName = "Sample_Retro_Studio.mp4")
            _editorConfig.update { it.copy(selectedVideos = listOf(cleaned)) }
            setCutSourceMedia(cleaned)
            appendLog("[MEDIA] Loaded built-in demo video clip.")
            _toastMessage.tryEmit("Demo clip loaded — ready to preview & render")
        }
    }

    fun clearVideos() {
        _editorConfig.update { it.copy(selectedVideos = emptyList()) }
        appendLog("[MEDIA] Cleared video selection.")
    }

    fun onPersonalVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val media = withContext(Dispatchers.IO) {
                MediaMetadataHelper.inspectMedia(appContext, uri)
            }
            _editorConfig.update { it.copy(personalVideo = media) }
            appendLog("[CLIP] Personal video set: ${media.displayName}")
        }
    }

    fun clearPersonalVideo() {
        _editorConfig.update { it.copy(personalVideo = null) }
    }

    fun updatePersonalJoinPercent(percent: Int) {
        _editorConfig.update { it.copy(personalJoinPercent = percent.coerceIn(0, 100)) }
    }

    fun onCustomMusicPicked(uri: Uri) {
        viewModelScope.launch {
            val media = withContext(Dispatchers.IO) {
                MediaMetadataHelper.inspectMedia(appContext, uri)
            }
            _editorConfig.update { it.copy(customMusic = media, bundledMusic = null) }
            appendLog("[BGM] Selected custom audio: ${media.displayName}")
        }
    }

    fun selectBundledMusic(track: BundledMusicTrack?) {
        _editorConfig.update { it.copy(bundledMusic = track, customMusic = null) }
        if (track != null) {
            appendLog("[BGM] Selected built-in track: ${track.title}")
        }
    }

    fun clearMusic() {
        _editorConfig.update { it.copy(customMusic = null, bundledMusic = null) }
    }

    fun updateMusicVolume(vol: Float) {
        _editorConfig.update { it.copy(musicVolume = vol.coerceIn(0.05f, 1f)) }
    }

    fun selectTemplate(template: FrameTemplate) {
        _editorConfig.update {
            it.copy(
                selectedTemplateId = template.id,
                topTextColor = template.defaultTopTextColor,
                bottomTextColor = template.defaultBottomTextColor
            )
        }
        viewModelScope.launch { prefsRepository.saveTemplateId(template.id) }
    }

    fun updateTopBandText(text: String) {
        _editorConfig.update { it.copy(topBandText = text) }
        saveBandTexts()
    }

    fun updateBottomBandText(text: String) {
        _editorConfig.update { it.copy(bottomBandText = text) }
        saveBandTexts()
    }

    fun updateTopTextColor(color: Color) {
        _editorConfig.update { it.copy(topTextColor = color) }
    }

    fun updateBottomTextColor(color: Color) {
        _editorConfig.update { it.copy(bottomTextColor = color) }
    }

    fun toggleTopTextBold(bold: Boolean) {
        _editorConfig.update { it.copy(topTextBold = bold) }
    }

    fun toggleBottomTextBold(bold: Boolean) {
        _editorConfig.update { it.copy(bottomTextBold = bold) }
    }

    fun selectBlocker(option: BlockerOption) {
        _editorConfig.update { it.copy(blockerOption = option) }
    }

    fun selectBlockerPosition(position: BlockerPosition) {
        _editorConfig.update { it.copy(blockerPosition = position) }
    }

    fun toggleFullScreen(enabled: Boolean) {
        _editorConfig.update { it.copy(fullScreen = enabled) }
        persistToggles()
    }

    fun toggleSubtleMotion(enabled: Boolean) {
        _editorConfig.update { it.copy(subtleMotionEffect = enabled) }
        persistToggles()
    }

    fun toggleAudioSafeShape(enabled: Boolean) {
        _editorConfig.update { it.copy(audioSafeShape = enabled) }
        persistToggles()
    }

    fun updateAudioSpeed(speed: Float) {
        _editorConfig.update { it.copy(audioSpeed = speed.coerceIn(0.9f, 1.2f)) }
    }

    fun toggleStripMetadata(enabled: Boolean) {
        _editorConfig.update { it.copy(stripMetadata = enabled) }
        persistToggles()
    }

    fun selectExportQuality(quality: ExportQuality) {
        _editorConfig.update { it.copy(exportQuality = quality) }
        persistToggles()
    }

    fun onOutputFolderPicked(treeUri: Uri) {
        val segment = treeUri.lastPathSegment?.substringAfterLast(':') ?: "Custom Folder"
        val label = "Storage / $segment"
        _editorConfig.update { it.copy(outputFolderLabel = label, outputTreeUri = treeUri) }
        viewModelScope.launch { prefsRepository.saveOutputFolder(label, treeUri.toString()) }
        appendLog("[SAVE] Output folder set to $label")
    }

    fun resetOutputFolder() {
        val defaultLabel = "Movies / SafeCutStudio (default)"
        _editorConfig.update { it.copy(outputFolderLabel = defaultLabel, outputTreeUri = null) }
        viewModelScope.launch { prefsRepository.saveOutputFolder(defaultLabel, null) }
    }

    // --- Shorts Config ---
    fun updateShortsHook(text: String) {
        _shortsConfig.update { it.copy(hookTitle = text) }
    }

    fun updateShortsCaption(text: String) {
        _shortsConfig.update { it.copy(captionText = text) }
    }

    fun updateShortsDuration(sec: Int) {
        _shortsConfig.update { it.copy(durationPresetSec = sec) }
    }

    fun toggleShortsCropToFill(crop: Boolean) {
        _shortsConfig.update { it.copy(cropToFill = crop) }
    }

    fun toggleShortsMirror(mirror: Boolean) {
        _shortsConfig.update { it.copy(mirrorFlip = mirror) }
    }

    fun updateShortsSpeed(speed: Float) {
        _shortsConfig.update { it.copy(speed = speed) }
    }

    fun updateShortsAccent(color: Color) {
        _shortsConfig.update { it.copy(accentColor = color) }
    }

    fun selectShortsMusic(track: BundledMusicTrack?) {
        _shortsConfig.update { it.copy(bundledMusic = track) }
    }

    // --- Movie Cut ---
    fun onCutVideoPicked(uri: Uri) {
        viewModelScope.launch {
            val media = withContext(Dispatchers.IO) {
                MediaMetadataHelper.inspectMedia(appContext, uri)
            }
            setCutSourceMedia(media)
            appendLog("[CUT] Loaded source clip: ${media.displayName} (${MediaMetadataHelper.formatDuration(media.durationMs)})")
        }
    }

    private fun setCutSourceMedia(media: SelectedMedia) {
        _cutSourceVideo.value = media
        val dur = media.durationMs.coerceAtLeast(10_000L)
        _cutSegments.value = listOf(
            CutSegment(
                id = 1,
                label = "Part 1",
                startMs = 0L,
                endMs = dur.coerceAtMost(60_000L)
            )
        )
    }

    fun toggleCutApplyTemplate(apply: Boolean) {
        _cutApplyTemplate.value = apply
    }

    fun generateSplitParts(chunkSeconds: Int) {
        val source = _cutSourceVideo.value ?: _editorConfig.value.selectedVideos.firstOrNull() ?: return
        val totalMs = source.durationMs.coerceAtLeast(10_000L)
        val chunkMs = (chunkSeconds * 1000L).coerceAtLeast(5_000L)
        val parts = mutableListOf<CutSegment>()
        var cursor = 0L
        var index = 1
        while (cursor < totalMs && index <= 20) {
            val end = (cursor + chunkMs).coerceAtMost(totalMs)
            if (end - cursor >= 1000L) {
                parts.add(
                    CutSegment(
                        id = index,
                        label = "Part $index",
                        startMs = cursor,
                        endMs = end
                    )
                )
            }
            cursor = end
            index++
        }
        _cutSegments.value = parts
        _toastMessage.tryEmit("Generated ${parts.size} clip parts")
    }

    fun updateCustomTrimRange(startMs: Long, endMs: Long) {
        val current = _cutSegments.value
        val validEnd = endMs.coerceAtLeast(startMs + 1000L)
        if (current.isEmpty()) {
            _cutSegments.value = listOf(CutSegment(1, "Trim Clip", startMs, validEnd))
        } else {
            val updated = current.toMutableList()
            updated[0] = updated[0].copy(startMs = startMs, endMs = validEnd, isExported = false)
            _cutSegments.value = updated
        }
    }

    fun removeCutSegment(segmentId: Int) {
        _cutSegments.update { list -> list.filterNot { it.id == segmentId } }
    }

    // --- Real Rendering Actions ---
    fun startVideoEditRender() {
        val cfg = _editorConfig.value
        if (cfg.selectedVideos.isEmpty()) {
            _toastMessage.tryEmit("Please tap Choose video(s) or Load Demo first")
            return
        }
        if (isRendering()) return

        val template = StudioCatalog.templateById(cfg.selectedTemplateId)
        _renderState.update {
            it.copy(
                phase = RenderPhase.PREPARING,
                progressPercent = 2,
                statusMessage = "Preparing timeline...",
                currentJobLabel = "${template.name} • ${cfg.selectedVideos.first().displayName}",
                lastError = null
            )
        }

        renderEngine.renderVideoEdit(
            config = cfg,
            callbacks = createCallbacks(
                mode = "VIDEO EDIT",
                title = cfg.selectedVideos.first().displayName,
                templateName = template.name,
                summary = "${if (cfg.fullScreen) "Full Screen" else "Half Screen"} • ${cfg.blockerOption.label} • ${cfg.exportQuality.label}"
            )
        )
    }

    fun startShortsRender() {
        val source = _editorConfig.value.selectedVideos.firstOrNull()
        if (source == null) {
            _toastMessage.tryEmit("Choose a video first (or load demo clip)")
            return
        }
        if (isRendering()) return

        val sCfg = _shortsConfig.value
        _renderState.update {
            it.copy(
                phase = RenderPhase.PREPARING,
                progressPercent = 2,
                statusMessage = "Preparing 9:16 Short...",
                currentJobLabel = "Short • ${source.displayName}",
                lastError = null
            )
        }

        renderEngine.renderShort(
            sourceVideo = source.uri,
            sourceDurationMs = source.durationMs,
            shortsConfig = sCfg,
            outputTreeUri = _editorConfig.value.outputTreeUri,
            callbacks = createCallbacks(
                mode = "SHORTS",
                title = source.displayName,
                templateName = "Vertical 9:16",
                summary = "${if (sCfg.durationPresetSec == 0) "Full" else "${sCfg.durationPresetSec}s"} • ${if (sCfg.cropToFill) "Crop Fill" else "Fit Band"} • ${sCfg.speed}x"
            )
        )
    }

    fun exportCutSegment(segment: CutSegment) {
        val source = _cutSourceVideo.value ?: _editorConfig.value.selectedVideos.firstOrNull()
        if (source == null) {
            _toastMessage.tryEmit("Load a video in Movie Cut first")
            return
        }
        if (isRendering()) return

        _renderState.update {
            it.copy(
                phase = RenderPhase.PREPARING,
                progressPercent = 2,
                statusMessage = "Cutting ${segment.label}...",
                currentJobLabel = "${segment.label} • ${source.displayName}",
                lastError = null
            )
        }

        renderEngine.renderCutSegment(
            sourceVideo = source.uri,
            segment = segment,
            applyTemplate = _cutApplyTemplate.value,
            editorConfig = _editorConfig.value,
            callbacks = createCallbacks(
                mode = "MOVIE CUT",
                title = "${source.displayName} (${segment.label})",
                templateName = if (_cutApplyTemplate.value) StudioCatalog.templateById(_editorConfig.value.selectedTemplateId).name else "Clean Cut",
                summary = "${MediaMetadataHelper.formatDuration(segment.startMs)} → ${MediaMetadataHelper.formatDuration(segment.endMs)}",
                onFinishedSegmentId = segment.id
            )
        )
    }

    fun cancelRender() {
        renderEngine.cancel()
        appendLog("[CANCEL] Render stopped by user.")
        _renderState.update {
            it.copy(
                phase = RenderPhase.CANCELLED,
                statusMessage = "Render cancelled.",
                progressPercent = 0
            )
        }
        viewModelScope.launch {
            logRepository.recordLog(
                RenderLogEntity(
                    title = _renderState.value.currentJobLabel.ifBlank { "Render Job" },
                    mode = _selectedTab.value.label,
                    templateName = StudioCatalog.templateById(_editorConfig.value.selectedTemplateId).name,
                    status = "CANCELLED",
                    outputName = "-",
                    outputUri = null,
                    durationLabel = "00:00",
                    summary = "Cancelled by user"
                )
            )
        }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch { logRepository.deleteById(id) }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            logRepository.clearAll()
            _renderState.update {
                it.copy(consoleLines = listOf("[INFO] Logs cleared. Engine ready."))
            }
        }
    }

    fun isRendering(): Boolean {
        val phase = _renderState.value.phase
        return phase == RenderPhase.PREPARING || phase == RenderPhase.RENDERING || phase == RenderPhase.SAVING
    }

    private fun createCallbacks(
        mode: String,
        title: String,
        templateName: String,
        summary: String,
        onFinishedSegmentId: Int? = null
    ) = RenderCallbacks(
        onLog = { line -> appendLog(line) },
        onProgress = { pct, msg ->
            _renderState.update {
                it.copy(
                    phase = if (pct >= 95) RenderPhase.SAVING else RenderPhase.RENDERING,
                    progressPercent = pct,
                    statusMessage = msg
                )
            }
        },
        onCompleted = { outputUri, outputName, durationMs, sizeBytes ->
            val sizeText = MediaMetadataHelper.formatFileSize(sizeBytes)
            val durText = MediaMetadataHelper.formatDuration(durationMs)
            _renderState.update {
                it.copy(
                    phase = RenderPhase.COMPLETED,
                    progressPercent = 100,
                    statusMessage = "Saved $outputName ($sizeText)",
                    lastOutputUri = outputUri,
                    lastOutputName = outputName
                )
            }
            if (onFinishedSegmentId != null) {
                _cutSegments.update { list ->
                    list.map { seg ->
                        if (seg.id == onFinishedSegmentId) {
                            seg.copy(isExported = true, outputUriString = outputUri.toString())
                        } else seg
                    }
                }
            }
            _toastMessage.tryEmit("Saved: $outputName")
            viewModelScope.launch {
                logRepository.recordLog(
                    RenderLogEntity(
                        title = title,
                        mode = mode,
                        templateName = templateName,
                        status = "COMPLETED",
                        outputName = outputName,
                        outputUri = outputUri.toString(),
                        durationLabel = durText,
                        summary = "$summary • $sizeText"
                    )
                )
            }
        },
        onError = { errorMsg ->
            _renderState.update {
                it.copy(
                    phase = RenderPhase.FAILED,
                    progressPercent = 0,
                    statusMessage = "Failed: $errorMsg",
                    lastError = errorMsg
                )
            }
            _toastMessage.tryEmit("Render failed: $errorMsg")
            viewModelScope.launch {
                logRepository.recordLog(
                    RenderLogEntity(
                        title = title,
                        mode = mode,
                        templateName = templateName,
                        status = "FAILED",
                        outputName = "-",
                        outputUri = null,
                        durationLabel = "00:00",
                        summary = errorMsg
                    )
                )
            }
        }
    )

    private fun appendLog(line: String) {
        _renderState.update { current ->
            val next = (current.consoleLines + line).takeLast(120)
            current.copy(consoleLines = next)
        }
    }

    private fun saveBandTexts() {
        val cfg = _editorConfig.value
        viewModelScope.launch {
            prefsRepository.saveBandTexts(cfg.topBandText, cfg.bottomBandText)
        }
    }

    private fun persistToggles() {
        val cfg = _editorConfig.value
        viewModelScope.launch {
            prefsRepository.saveToggles(
                fullScreen = cfg.fullScreen,
                stripMetadata = cfg.stripMetadata,
                audioSafeShape = cfg.audioSafeShape,
                subtleMotion = cfg.subtleMotionEffect,
                qualityName = cfg.exportQuality.name
            )
        }
    }
}
