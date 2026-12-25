package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.R
import com.example.data.model.BlockerOption
import com.example.data.model.BlockerPosition
import com.example.data.model.CutSegment
import com.example.data.model.ShortsConfig
import com.example.data.model.StudioCatalog
import com.example.data.model.VideoEditConfig
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.sin

data class RenderCallbacks(
    val onLog: (String) -> Unit,
    val onProgress: (Int, String) -> Unit,
    val onCompleted: (outputUri: Uri, outputName: String, durationMs: Long, sizeBytes: Long) -> Unit,
    val onError: (String) -> Unit
)

@UnstableApi
class VideoRenderEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    fun cancel() {
        mainHandler.post {
            stopProgressPolling()
            activeTransformer?.cancel()
            activeTransformer = null
        }
    }

    fun renderVideoEdit(
        config: VideoEditConfig,
        callbacks: RenderCallbacks
    ) {
        if (config.selectedVideos.isEmpty()) {
            callbacks.onError("Please choose at least one video first.")
            return
        }

        val template = StudioCatalog.templateById(config.selectedTemplateId)
        val outWidth = (config.exportQuality.height * 16) / 9
        val outHeight = config.exportQuality.height
        val fileName = "SafeCut_${template.id}_${System.currentTimeMillis() / 1000}.mp4"

        callbacks.onLog("[JOB] Mode: VIDEO EDIT • Template: ${template.name} (${if (config.fullScreen) "Full Screen" else "Half Screen"})")
        callbacks.onLog("[JOB] Output: ${outWidth}x${outHeight} @ ${config.exportQuality.bitrateBps / 1000} kbps • Speed ${config.audioSpeed}x")

        val videoEffects = mutableListOf<Effect>()
        val layoutMode = if (config.fullScreen) {
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        } else {
            Presentation.LAYOUT_SCALE_TO_FIT
        }
        videoEffects.add(Presentation.createForWidthAndHeight(outWidth, outHeight, layoutMode))

        if (config.subtleMotionEffect) {
            callbacks.onLog("[FX] Subtle anti-fingerprint zoom/pan motion enabled.")
            videoEffects.add(
                MatrixTransformation { presentationTimeUs ->
                    val tSec = presentationTimeUs / 1_000_000f
                    val zoom = if (config.fullScreen) {
                        1.02f + 0.03f * sin(tSec * 0.5).toFloat()
                    } else {
                        0.76f + 0.015f * sin(tSec * 0.4).toFloat()
                    }
                    Matrix().apply {
                        setScale(zoom, zoom)
                    }
                }
            )
        } else if (!config.fullScreen) {
            videoEffects.add(
                MatrixTransformation { _ ->
                    Matrix().apply { setScale(0.76f, 0.76f) }
                }
            )
        }

        val overlayBitmap = OverlayBitmapFactory.createEditorOverlayBitmap(
            width = outWidth,
            height = outHeight,
            template = template,
            config = config
        )
        videoEffects.add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap))))

        val audioProcessors = buildAudioProcessors(
            speed = config.audioSpeed,
            audioSafeShape = config.audioSafeShape
        )
        if (config.audioSafeShape) {
            callbacks.onLog("[AUDIO] Safe EQ stereo shaping + pitch/speed processor active.")
        }

        val mainEffects = Effects(audioProcessors, videoEffects)
        val sequenceItems = mutableListOf<EditedMediaItem>()

        val mainClips = config.selectedVideos.map { media ->
            EditedMediaItem.Builder(MediaItem.fromUri(media.uri))
                .setEffects(mainEffects)
                .build()
        }

        val blockerItem = buildBlockerItem(config.blockerOption, outWidth, outHeight, callbacks)
        val personalItem = config.personalVideo?.let { personal ->
            callbacks.onLog("[CLIP] Personal video attached: ${personal.displayName} (joins at ${config.personalJoinPercent}%)")
            EditedMediaItem.Builder(MediaItem.fromUri(personal.uri))
                .setEffects(
                    Effects(
                        emptyList(),
                        listOf(
                            Presentation.createForWidthAndHeight(
                                outWidth,
                                outHeight,
                                Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                            )
                        )
                    )
                )
                .build()
        }

        // Assemble primary video sequence honoring blocker position & personal join %
        if (blockerItem != null && config.blockerPosition == BlockerPosition.START) {
            sequenceItems.add(blockerItem)
        }

        if (personalItem != null && config.personalJoinPercent <= 5) {
            sequenceItems.add(personalItem)
        }

        if (config.selectedVideos.size == 1 &&
            personalItem != null &&
            config.personalJoinPercent in 6..94 &&
            config.selectedVideos.first().durationMs > 3000L
        ) {
            val sole = config.selectedVideos.first()
            val joinMs = (sole.durationMs * config.personalJoinPercent) / 100L
            val part1 = MediaItem.Builder()
                .setUri(sole.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(joinMs)
                        .build()
                )
                .build()
            val part2 = MediaItem.Builder()
                .setUri(sole.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(joinMs)
                        .setEndPositionMs(sole.durationMs)
                        .build()
                )
                .build()
            sequenceItems.add(EditedMediaItem.Builder(part1).setEffects(mainEffects).build())
            sequenceItems.add(personalItem)
            sequenceItems.add(EditedMediaItem.Builder(part2).setEffects(mainEffects).build())
        } else {
            mainClips.forEachIndexed { idx, clip ->
                sequenceItems.add(clip)
                if (blockerItem != null &&
                    config.blockerPosition == BlockerPosition.MIDDLE &&
                    idx == (mainClips.size - 1) / 2
                ) {
                    sequenceItems.add(blockerItem)
                }
            }
            if (personalItem != null && config.personalJoinPercent > 5) {
                sequenceItems.add(personalItem)
            }
        }

        if (blockerItem != null && config.blockerPosition == BlockerPosition.END) {
            sequenceItems.add(blockerItem)
        }

        val videoSequence = EditedMediaItemSequence.Builder(sequenceItems).build()
        val bgmSequence = buildBackgroundMusicSequence(
            customMusicUri = config.customMusic?.uri,
            bundledResId = config.bundledMusic?.rawResId,
            bundledFileName = config.bundledMusic?.let { "${it.id}.mp4" },
            volume = config.musicVolume,
            callbacks = callbacks
        )

        val sequences = if (bgmSequence != null) {
            listOf(videoSequence, bgmSequence)
        } else {
            listOf(videoSequence)
        }

        val composition = Composition.Builder(sequences).build()
        startExport(
            composition = composition,
            fileName = fileName,
            bitrateBps = config.exportQuality.bitrateBps,
            outputTreeUri = config.outputTreeUri,
            callbacks = callbacks
        )
    }

    fun renderShort(
        sourceVideo: Uri,
        sourceDurationMs: Long,
        shortsConfig: ShortsConfig,
        outputTreeUri: Uri?,
        callbacks: RenderCallbacks
    ) {
        val outWidth = 720
        val outHeight = 1280
        val fileName = "SafeCut_Short_${System.currentTimeMillis() / 1000}.mp4"

        val clipBuilder = MediaItem.Builder().setUri(sourceVideo)
        if (shortsConfig.durationPresetSec > 0 && sourceDurationMs > 0L) {
            val endMs = (shortsConfig.durationPresetSec * 1000L).coerceAtMost(sourceDurationMs)
            clipBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(0L)
                    .setEndPositionMs(endMs)
                    .build()
            )
            callbacks.onLog("[SHORTS] Trimming to ${shortsConfig.durationPresetSec}s vertical 9:16.")
        }

        val overlayBitmap = OverlayBitmapFactory.createShortsOverlayBitmap(outWidth, outHeight, shortsConfig)
        val layoutMode = if (shortsConfig.cropToFill) {
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        } else {
            Presentation.LAYOUT_SCALE_TO_FIT
        }
        val videoEffects = mutableListOf<Effect>(
            Presentation.createForWidthAndHeight(outWidth, outHeight, layoutMode)
        )
        if (shortsConfig.mirrorFlip) {
            videoEffects.add(
                MatrixTransformation { _ ->
                    Matrix().apply { setScale(-1f, 1f) }
                }
            )
            callbacks.onLog("[FX] Horizontal mirror flip enabled.")
        }
        videoEffects.add(OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap))))

        val audioProcessors = buildAudioProcessors(
            speed = shortsConfig.speed,
            audioSafeShape = true
        )
        val mainItem = EditedMediaItem.Builder(clipBuilder.build())
            .setEffects(Effects(audioProcessors, videoEffects))
            .build()

        val videoSequence = EditedMediaItemSequence.Builder(listOf(mainItem)).build()
        val bgmSequence = buildBackgroundMusicSequence(
            customMusicUri = null,
            bundledResId = shortsConfig.bundledMusic?.rawResId,
            bundledFileName = shortsConfig.bundledMusic?.let { "${it.id}.mp4" },
            volume = shortsConfig.musicVolume,
            callbacks = callbacks
        )

        val sequences = if (bgmSequence != null) listOf(videoSequence, bgmSequence) else listOf(videoSequence)
        val composition = Composition.Builder(sequences).build()

        startExport(
            composition = composition,
            fileName = fileName,
            bitrateBps = 2_200_000,
            outputTreeUri = outputTreeUri,
            callbacks = callbacks
        )
    }

    fun renderCutSegment(
        sourceVideo: Uri,
        segment: CutSegment,
        applyTemplate: Boolean,
        editorConfig: VideoEditConfig,
        callbacks: RenderCallbacks
    ) {
        val safeLabel = segment.label.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileName = "SafeCut_${safeLabel}_${System.currentTimeMillis() / 1000}.mp4"
        callbacks.onLog("[CUT] Exporting ${segment.label}: ${MediaMetadataHelper.formatDuration(segment.startMs)} → ${MediaMetadataHelper.formatDuration(segment.endMs)}")

        val mediaItem = MediaItem.Builder()
            .setUri(sourceVideo)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(segment.startMs)
                    .setEndPositionMs(segment.endMs)
                    .build()
            )
            .build()

        val outWidth = (editorConfig.exportQuality.height * 16) / 9
        val outHeight = editorConfig.exportQuality.height

        val effects = if (applyTemplate) {
            val template = StudioCatalog.templateById(editorConfig.selectedTemplateId)
            val overlayBitmap = OverlayBitmapFactory.createEditorOverlayBitmap(
                outWidth, outHeight, template, editorConfig
            )
            Effects(
                buildAudioProcessors(editorConfig.audioSpeed, editorConfig.audioSafeShape),
                listOf(
                    Presentation.createForWidthAndHeight(
                        outWidth,
                        outHeight,
                        if (editorConfig.fullScreen) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                        else Presentation.LAYOUT_SCALE_TO_FIT
                    ),
                    OverlayEffect(listOf(BitmapOverlay.createStaticBitmapOverlay(overlayBitmap)))
                )
            )
        } else {
            Effects.EMPTY
        }

        val item = EditedMediaItem.Builder(mediaItem).setEffects(effects).build()
        val composition = Composition.Builder(
            listOf(EditedMediaItemSequence.Builder(listOf(item)).build())
        ).build()

        startExport(
            composition = composition,
            fileName = fileName,
            bitrateBps = editorConfig.exportQuality.bitrateBps,
            outputTreeUri = editorConfig.outputTreeUri,
            callbacks = callbacks
        )
    }

    private fun buildBlockerItem(
        option: BlockerOption,
        outWidth: Int,
        outHeight: Int,
        callbacks: RenderCallbacks
    ): EditedMediaItem? {
        if (option == BlockerOption.NONE) return null

        val presentationEffect = Presentation.createForWidthAndHeight(
            outWidth, outHeight, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        )

        return if (option == BlockerOption.ONE) {
            val file = MediaMetadataHelper.ensureRawAssetCached(
                context,
                R.raw.blocker_cta_one,
                "blocker_cta_one.mp4"
            )
            callbacks.onLog("[BLOCKER] Inserted built-in Blocker One (CTA Subscribe clip).")
            EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(file)))
                .setEffects(Effects(emptyList(), listOf(presentationEffect)))
                .build()
        } else {
            val slateFile = OverlayBitmapFactory.createBlockerSlateFile(context, option)
            callbacks.onLog("[BLOCKER] Inserted built-in ${option.label} (3s animated slate).")
            val imageItem = MediaItem.Builder()
                .setUri(Uri.fromFile(slateFile))
                .setImageDurationMs(3000L)
                .build()
            EditedMediaItem.Builder(imageItem)
                .setFrameRate(30)
                .setEffects(Effects(emptyList(), listOf(presentationEffect)))
                .build()
        }
    }

    private fun buildBackgroundMusicSequence(
        customMusicUri: Uri?,
        bundledResId: Int?,
        bundledFileName: String?,
        volume: Float,
        callbacks: RenderCallbacks
    ): EditedMediaItemSequence? {
        val audioUri: Uri? = when {
            customMusicUri != null -> {
                callbacks.onLog("[BGM] Mixing custom audio track at ${(volume * 100).toInt()}% volume.")
                customMusicUri
            }
            bundledResId != null && bundledFileName != null -> {
                val cached = MediaMetadataHelper.ensureRawAssetCached(context, bundledResId, bundledFileName)
                callbacks.onLog("[BGM] Mixing bundled track '$bundledFileName' at ${(volume * 100).toInt()}% volume.")
                Uri.fromFile(cached)
            }
            else -> null
        }
        if (audioUri == null) return null

        val gainMatrix = ChannelMixingAudioProcessor().apply {
            val v = volume.coerceIn(0.05f, 1.0f)
            putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(2, 2).scaleBy(v))
            putChannelMixingMatrix(ChannelMixingMatrix.createForConstantGain(1, 2).scaleBy(v))
        }
        val bgmItem = EditedMediaItem.Builder(MediaItem.fromUri(audioUri))
            .setRemoveVideo(true)
            .setEffects(Effects(listOf(gainMatrix), emptyList()))
            .build()

        return EditedMediaItemSequence.Builder(listOf(bgmItem))
            .setIsLooping(true)
            .build()
    }

    private fun buildAudioProcessors(speed: Float, audioSafeShape: Boolean): List<AudioProcessor> {
        val list = mutableListOf<AudioProcessor>()
        val clampedSpeed = speed.coerceIn(0.85f, 1.25f)
        if (clampedSpeed != 1.0f || audioSafeShape) {
            val sonic = SonicAudioProcessor()
            sonic.setSpeed(clampedSpeed)
            if (audioSafeShape) {
                sonic.setPitch(1.02f)
            }
            list.add(sonic)
        }
        if (audioSafeShape) {
            // Subtle stereo imbalance shaping inspired by studio EQ script
            val stereo = ChannelMixingAudioProcessor().apply {
                putChannelMixingMatrix(
                    ChannelMixingMatrix(
                        2,
                        2,
                        floatArrayOf(0.92f, 0.08f, 0.10f, 0.96f)
                    )
                )
            }
            list.add(stereo)
        }
        return list
    }

    private fun startExport(
        composition: Composition,
        fileName: String,
        bitrateBps: Int,
        outputTreeUri: Uri?,
        callbacks: RenderCallbacks
    ) {
        val renderDir = File(context.cacheDir, "renders").apply { mkdirs() }
        val tempOutFile = File(renderDir, fileName)
        if (tempOutFile.exists()) tempOutFile.delete()

        mainHandler.post {
            stopProgressPolling()
            callbacks.onProgress(5, "Starting Media3 encoder...")
            callbacks.onLog("[ENGINE] Encoding to H.264 MP4 ($fileName)...")

            val encoderSettings = VideoEncoderSettings.Builder()
                .setBitrate(bitrateBps)
                .build()

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .setEncoderFactory(
                    androidx.media3.transformer.DefaultEncoderFactory.Builder(context)
                        .setRequestedVideoEncoderSettings(encoderSettings)
                        .build()
                )
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        stopProgressPolling()
                        activeTransformer = null
                        callbacks.onProgress(95, "Saving to gallery...")
                        callbacks.onLog("[SAVE] Video encoded (${MediaMetadataHelper.formatFileSize(tempOutFile.length())}). Exporting to storage...")
                        val finalUri = saveToDestination(tempOutFile, fileName, outputTreeUri, callbacks)
                        callbacks.onProgress(100, "Render complete!")
                        callbacks.onCompleted(
                            finalUri,
                            fileName,
                            exportResult.durationMs,
                            tempOutFile.length()
                        )
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        stopProgressPolling()
                        activeTransformer = null
                        val message = exportException.localizedMessage ?: "Export failed (${exportException.errorCodeName})"
                        callbacks.onLog("[ERROR] $message")
                        callbacks.onError(message)
                    }
                })
                .build()

            activeTransformer = transformer
            try {
                transformer.start(composition, tempOutFile.absolutePath)
                startProgressPolling(transformer, callbacks)
            } catch (e: Exception) {
                activeTransformer = null
                val msg = e.localizedMessage ?: "Unable to start render."
                callbacks.onLog("[ERROR] $msg")
                callbacks.onError(msg)
            }
        }
    }

    private fun startProgressPolling(transformer: Transformer, callbacks: RenderCallbacks) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    val pct = holder.progress.coerceIn(5, 94)
                    callbacks.onProgress(pct, "Rendering video... $pct%")
                }
                if (activeTransformer === transformer) {
                    mainHandler.postDelayed(this, 350L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 350L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun saveToDestination(
        tempFile: File,
        fileName: String,
        treeUri: Uri?,
        callbacks: RenderCallbacks
    ): Uri {
        // 1. Try user-selected SAF tree folder first
        if (treeUri != null) {
            try {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val created = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    "video/mp4",
                    fileName
                )
                if (created != null) {
                    context.contentResolver.openOutputStream(created)?.use { out ->
                        FileInputStream(tempFile).use { input -> input.copyTo(out) }
                    }
                    callbacks.onLog("[SAVE] Saved to selected folder: $fileName")
                    return created
                }
            } catch (e: Exception) {
                callbacks.onLog("[WARN] Folder write fallback: ${e.localizedMessage}")
            }
        }

        // 2. Try zero-permission MediaStore Movies/SafeCutStudio on API 29+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/SafeCutStudio")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (itemUri != null) {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        FileInputStream(tempFile).use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(itemUri, values, null, null)
                    callbacks.onLog("[SAVE] Saved to Movies/SafeCutStudio/$fileName")
                    return itemUri
                }
            } catch (e: Exception) {
                callbacks.onLog("[WARN] MediaStore fallback: ${e.localizedMessage}")
            }
        }

        // 3. Fallback FileProvider URI pointing to app cache render
        return try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                tempFile
            )
        } catch (_: Exception) {
            Uri.fromFile(tempFile)
        }
    }
}
