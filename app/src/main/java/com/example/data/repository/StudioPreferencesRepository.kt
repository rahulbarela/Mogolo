package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "safecut_preferences")

data class SavedStudioPrefs(
    val templateId: String = "royal_maroon",
    val topBandText: String = "Please Like & Follow for Next Episode!",
    val bottomBandText: String = "Creator • @YourChannel",
    val fullScreen: Boolean = true,
    val stripMetadata: Boolean = true,
    val audioSafeShape: Boolean = true,
    val subtleMotionEffect: Boolean = true,
    val qualityName: String = "HD_720",
    val outputFolderLabel: String = "Movies / SafeCutStudio (default)",
    val outputTreeUri: String? = null
)

class StudioPreferencesRepository(private val context: Context) {
    private object Keys {
        val TEMPLATE_ID = stringPreferencesKey("template_id")
        val TOP_BAND_TEXT = stringPreferencesKey("top_band_text")
        val BOTTOM_BAND_TEXT = stringPreferencesKey("bottom_band_text")
        val FULL_SCREEN = booleanPreferencesKey("full_screen")
        val STRIP_METADATA = booleanPreferencesKey("strip_metadata")
        val AUDIO_SAFE_SHAPE = booleanPreferencesKey("audio_safe_shape")
        val SUBTLE_MOTION = booleanPreferencesKey("subtle_motion")
        val QUALITY_NAME = stringPreferencesKey("quality_name")
        val OUTPUT_FOLDER_LABEL = stringPreferencesKey("output_folder_label")
        val OUTPUT_TREE_URI = stringPreferencesKey("output_tree_uri")
    }

    val prefsFlow: Flow<SavedStudioPrefs> = context.studioDataStore.data.map { prefs ->
        SavedStudioPrefs(
            templateId = prefs[Keys.TEMPLATE_ID] ?: "royal_maroon",
            topBandText = prefs[Keys.TOP_BAND_TEXT] ?: "Please Like & Follow for Next Episode!",
            bottomBandText = prefs[Keys.BOTTOM_BAND_TEXT] ?: "Creator • @YourChannel",
            fullScreen = prefs[Keys.FULL_SCREEN] ?: true,
            stripMetadata = prefs[Keys.STRIP_METADATA] ?: true,
            audioSafeShape = prefs[Keys.AUDIO_SAFE_SHAPE] ?: true,
            subtleMotionEffect = prefs[Keys.SUBTLE_MOTION] ?: true,
            qualityName = prefs[Keys.QUALITY_NAME] ?: "HD_720",
            outputFolderLabel = prefs[Keys.OUTPUT_FOLDER_LABEL] ?: "Movies / SafeCutStudio (default)",
            outputTreeUri = prefs[Keys.OUTPUT_TREE_URI]
        )
    }

    suspend fun saveTemplateId(id: String) {
        context.studioDataStore.edit { it[Keys.TEMPLATE_ID] = id }
    }

    suspend fun saveBandTexts(top: String, bottom: String) {
        context.studioDataStore.edit {
            it[Keys.TOP_BAND_TEXT] = top
            it[Keys.BOTTOM_BAND_TEXT] = bottom
        }
    }

    suspend fun saveToggles(
        fullScreen: Boolean,
        stripMetadata: Boolean,
        audioSafeShape: Boolean,
        subtleMotion: Boolean,
        qualityName: String
    ) {
        context.studioDataStore.edit {
            it[Keys.FULL_SCREEN] = fullScreen
            it[Keys.STRIP_METADATA] = stripMetadata
            it[Keys.AUDIO_SAFE_SHAPE] = audioSafeShape
            it[Keys.SUBTLE_MOTION] = subtleMotion
            it[Keys.QUALITY_NAME] = qualityName
        }
    }

    suspend fun saveOutputFolder(label: String, treeUri: String?) {
        context.studioDataStore.edit {
            it[Keys.OUTPUT_FOLDER_LABEL] = label
            if (treeUri != null) {
                it[Keys.OUTPUT_TREE_URI] = treeUri
            } else {
                it.remove(Keys.OUTPUT_TREE_URI)
            }
        }
    }
}
