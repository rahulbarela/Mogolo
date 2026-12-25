package com.example.data.model

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.*

enum class StudioTab(val label: String) {
    VIDEO_EDIT("VIDEO EDIT"),
    SHORTS("SHORTS"),
    MOVIE_CUT("MOVIE CUT"),
    LOGS("LOGS")
}

enum class BlockerOption(val label: String) {
    NONE("None"),
    ONE("Blocker One"),
    TWO("Blocker Two"),
    THREE("Blocker Three")
}

enum class BlockerPosition(val label: String) {
    START("Start"),
    MIDDLE("Middle"),
    END("End")
}

enum class ExportQuality(val label: String, val height: Int, val bitrateBps: Int) {
    SD_480("480p Fast", 480, 1_000_000),
    HD_720("720p HD", 720, 1_800_000),
    FHD_1080("1080p Pro", 1080, 3_500_000)
}

enum class RenderPhase {
    IDLE,
    PREPARING,
    RENDERING,
    SAVING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class SelectedMedia(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
)

data class BundledMusicTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    @param:RawRes val rawResId: Int
)

data class FrameTemplate(
    val id: String,
    val indexLabel: String,
    val name: String,
    val subtitle: String,
    val topBandColor: Color,
    val bottomBandColor: Color,
    val borderColor: Color,
    val bgStartColor: Color,
    val bgEndColor: Color,
    @param:DrawableRes val backgroundDrawableRes: Int? = null,
    @param:RawRes val backgroundVideoRes: Int? = null,
    val defaultTopTextColor: Color = BandYellow,
    val defaultBottomTextColor: Color = BandIce
)

data class CutSegment(
    val id: Int,
    val label: String,
    val startMs: Long,
    val endMs: Long,
    val isExported: Boolean = false,
    val outputUriString: String? = null
)

data class VideoEditConfig(
    val selectedVideos: List<SelectedMedia> = emptyList(),
    val personalVideo: SelectedMedia? = null,
    val personalJoinPercent: Int = 99,
    val customMusic: SelectedMedia? = null,
    val bundledMusic: BundledMusicTrack? = null,
    val musicVolume: Float = 0.25f,
    val selectedTemplateId: String = "royal_maroon",
    val topBandText: String = "Please Like & Follow for Next Episode!",
    val topTextColor: Color = BandYellow,
    val topTextBold: Boolean = true,
    val bottomBandText: String = "Creator • @YourChannel",
    val bottomTextColor: Color = BandIce,
    val bottomTextBold: Boolean = true,
    val blockerOption: BlockerOption = BlockerOption.NONE,
    val blockerPosition: BlockerPosition = BlockerPosition.END,
    val fullScreen: Boolean = true,
    val subtleMotionEffect: Boolean = true,
    val audioSafeShape: Boolean = true,
    val audioSpeed: Float = 1.0f,
    val stripMetadata: Boolean = true,
    val exportQuality: ExportQuality = ExportQuality.HD_720,
    val outputFolderLabel: String = "Movies / SafeCutStudio (default)",
    val outputTreeUri: Uri? = null
)

data class ShortsConfig(
    val hookTitle: String = "WAIT FOR THE END!",
    val captionText: String = "Follow for daily clips • Part 1",
    val durationPresetSec: Int = 30, // 0 = Full
    val cropToFill: Boolean = false,
    val speed: Float = 1.0f,
    val accentColor: Color = NeonMagenta,
    val topTextColor: Color = BandYellow,
    val bundledMusic: BundledMusicTrack? = StudioCatalog.bundledMusicTracks.firstOrNull(),
    val musicVolume: Float = 0.25f,
    val mirrorFlip: Boolean = false
)

data class RenderState(
    val phase: RenderPhase = RenderPhase.IDLE,
    val progressPercent: Int = 0,
    val statusMessage: String = "Engine ready.",
    val currentJobLabel: String = "",
    val lastOutputUri: Uri? = null,
    val lastOutputName: String? = null,
    val lastError: String? = null,
    val consoleLines: List<String> = listOf(
        "[INFO] SafeCut Studio Media3 engine initialized.",
        "[INFO] Built-in CTA blocker clip & 3 ambient music tracks ready.",
        "[INFO] Zero-permission Photo Picker & MediaStore export active."
    )
)

object StudioCatalog {
    val bandColorPresets: List<Color> = listOf(
        BandYellow,
        BandWhite,
        BandIce,
        BandCyan,
        BandPink,
        BandLime,
        BandOrange,
        BandRed
    )

    val bundledMusicTracks: List<BundledMusicTrack> = listOf(
        BundledMusicTrack(
            id = "piano_calm",
            title = "Piano Calm",
            subtitle = "Soft loop • Bg2 track",
            rawResId = R.raw.bgm_piano_calm
        ),
        BundledMusicTrack(
            id = "soft_keys",
            title = "Soft Keys",
            subtitle = "Melodic bed • Track 4",
            rawResId = R.raw.bgm_soft_keys
        ),
        BundledMusicTrack(
            id = "ambient_flow",
            title = "Ambient Flow",
            subtitle = "Warm keys • Bg3 track",
            rawResId = R.raw.bgm_ambient_flow
        )
    )

    val templates: List<FrameTemplate> = listOf(
        FrameTemplate(
            id = "retro_grid",
            indexLabel = "Template 1",
            name = "Retro Grid",
            subtitle = "3D Neon Wave",
            topBandColor = Color(0xFF141B41),
            bottomBandColor = Color(0xFF0E1330),
            borderColor = CyanAccent,
            bgStartColor = Color(0xFF0B102E),
            bgEndColor = Color(0xFF1B144A),
            backgroundDrawableRes = R.drawable.img_template_retro_grid,
            backgroundVideoRes = R.raw.template_retro_grid,
            defaultTopTextColor = BandYellow,
            defaultBottomTextColor = BandWhite
        ),
        FrameTemplate(
            id = "royal_maroon",
            indexLabel = "Template 2",
            name = "Royal Maroon",
            subtitle = "3D Gold Frame",
            topBandColor = Color(0xFF5A1023),
            bottomBandColor = Color(0xFF2D0916),
            borderColor = GoldAccent,
            bgStartColor = Color(0xFF3E0A18),
            bgEndColor = Color(0xFF1B0712),
            backgroundDrawableRes = R.drawable.img_template_royal_maroon,
            defaultTopTextColor = BandYellow,
            defaultBottomTextColor = BandIce
        ),
        FrameTemplate(
            id = "neon_magenta",
            indexLabel = "Template 3",
            name = "Neon Pulse",
            subtitle = "Cyber Magenta",
            topBandColor = Color(0xFF4A0E3F),
            bottomBandColor = Color(0xFF1E0B33),
            borderColor = NeonMagenta,
            bgStartColor = Color(0xFF2A092E),
            bgEndColor = Color(0xFF100826)
        ),
        FrameTemplate(
            id = "emerald_stage",
            indexLabel = "Template 4",
            name = "Emerald Live",
            subtitle = "Broadcast Dark",
            topBandColor = Color(0xFF064E3B),
            bottomBandColor = Color(0xFF052E28),
            borderColor = BlockerGreen,
            bgStartColor = Color(0xFF06342A),
            bgEndColor = Color(0xFF081B1D)
        ),
        FrameTemplate(
            id = "midnight_blue",
            indexLabel = "Template 5",
            name = "Midnight TV",
            subtitle = "Electric Slate",
            topBandColor = Color(0xFF172554),
            bottomBandColor = Color(0xFF0F172A),
            borderColor = BlockerBlueBright,
            bgStartColor = Color(0xFF0E1B3E),
            bgEndColor = Color(0xFF0B1120)
        ),
        FrameTemplate(
            id = "sunset_amber",
            indexLabel = "Template 6",
            name = "Sunset Strip",
            subtitle = "Warm Cinema",
            topBandColor = Color(0xFF7C2D12),
            bottomBandColor = Color(0xFF3B1510),
            borderColor = BandOrange,
            bgStartColor = Color(0xFF4E1B0E),
            bgEndColor = Color(0xFF1F0C12)
        ),
        FrameTemplate(
            id = "violet_glass",
            indexLabel = "Template 7",
            name = "Violet Studio",
            subtitle = "Soft Glow",
            topBandColor = Color(0xFF3B0764),
            bottomBandColor = Color(0xFF1E103B),
            borderColor = NeonPurple,
            bgStartColor = Color(0xFF270B4B),
            bgEndColor = Color(0xFF120A2A)
        ),
        FrameTemplate(
            id = "crimson_news",
            indexLabel = "Template 8",
            name = "Crimson Desk",
            subtitle = "Bold Alert",
            topBandColor = Color(0xFF7F1D1D),
            bottomBandColor = Color(0xFF2C0D12),
            borderColor = BlockerRose,
            bgStartColor = Color(0xFF4C1116),
            bgEndColor = Color(0xFF18090F)
        ),
        FrameTemplate(
            id = "obsidian_gold",
            indexLabel = "Template 9",
            name = "Obsidian Gold",
            subtitle = "Luxury Minimal",
            topBandColor = Color(0xFF1C1917),
            bottomBandColor = Color(0xFF0F0E0D),
            borderColor = GoldBright,
            bgStartColor = Color(0xFF1A1714),
            bgEndColor = Color(0xFF0C0B0C)
        ),
        FrameTemplate(
            id = "frost_cyan",
            indexLabel = "Template 10",
            name = "Arctic Frame",
            subtitle = "Crisp Cyan",
            topBandColor = Color(0xFF0C4A6E),
            bottomBandColor = Color(0xFF082F49),
            borderColor = BandCyan,
            bgStartColor = Color(0xFF08324E),
            bgEndColor = Color(0xFF08192B)
        )
    )

    fun templateById(id: String): FrameTemplate =
        templates.firstOrNull { it.id == id } ?: templates[1]
}
