package com.memento.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.memento.core.model.AppThemeMode
import com.memento.core.model.DeletionMode
import com.memento.core.model.OverlayTestMode
import com.memento.core.model.PillAlignment
import com.memento.core.model.PillPosition
import com.memento.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "memento_settings")

class DefaultSettingsRepository(
    private val context: Context,
) : SettingsRepository {

    private object Keys {
        val AUTO_DELETE_DURATION_MS = longPreferencesKey("auto_delete_duration_ms")
        val DELETION_MODE = stringPreferencesKey("deletion_mode")
        val AUTO_HIDE_DELAY_MS = longPreferencesKey("auto_hide_delay_ms")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PILL_POSITION = stringPreferencesKey("pill_position")
        val PILL_ALIGNMENT = stringPreferencesKey("pill_alignment")
        val BOTTOM_MARGIN = intPreferencesKey("bottom_margin")
        val PILL_WIDTH = intPreferencesKey("pill_width")
        val OVERLAY_TEST_MODE = stringPreferencesKey("overlay_test_mode")
    }

    override val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val duration = prefs[Keys.AUTO_DELETE_DURATION_MS] ?: (24 * 60 * 60_000L)
        val modeStr = prefs[Keys.DELETION_MODE] ?: DeletionMode.TRASH.name
        val mode = try {
            DeletionMode.valueOf(modeStr)
        } catch (_: Exception) {
            DeletionMode.TRASH
        }
        val autoHide = prefs[Keys.AUTO_HIDE_DELAY_MS]
        val haptics = prefs[Keys.HAPTICS_ENABLED] ?: true
        val themeStr = prefs[Keys.THEME_MODE] ?: AppThemeMode.SYSTEM.name
        val theme = try {
            AppThemeMode.valueOf(themeStr)
        } catch (_: Exception) {
            AppThemeMode.SYSTEM
        }
        val positionStr = prefs[Keys.PILL_POSITION] ?: PillPosition.BOTTOM.name
        val position = try {
            PillPosition.valueOf(positionStr)
        } catch (_: Exception) {
            PillPosition.BOTTOM
        }
        val alignmentStr = prefs[Keys.PILL_ALIGNMENT] ?: PillAlignment.CENTER.name
        val alignment = try {
            PillAlignment.valueOf(alignmentStr)
        } catch (_: Exception) {
            PillAlignment.CENTER
        }
        val bottomMargin = prefs[Keys.BOTTOM_MARGIN] ?: 64
        val pillWidth = prefs[Keys.PILL_WIDTH] ?: 332
        val testModeStr = prefs[Keys.OVERLAY_TEST_MODE] ?: OverlayTestMode.STANDARD_APPLICATION_OVERLAY.name
        val testMode = try {
            OverlayTestMode.valueOf(testModeStr)
        } catch (_: Exception) {
            OverlayTestMode.STANDARD_APPLICATION_OVERLAY
        }

        UserSettings(
            autoDeleteDurationMs = duration,
            deletionMode = mode,
            autoHideDelayMs = autoHide,
            hapticsEnabled = haptics,
            themeMode = theme,
            pillPosition = position,
            pillAlignment = alignment,
            bottomMarginDp = bottomMargin,
            pillWidthDp = pillWidth,
            overlayTestMode = testMode,
        )
    }

    override suspend fun getCurrent(): UserSettings = settings.first()

    override suspend fun setAutoDeleteDurationMs(durationMs: Long) {
        context.dataStore.edit { it[Keys.AUTO_DELETE_DURATION_MS] = durationMs }
    }

    override suspend fun setDeletionMode(mode: DeletionMode) {
        context.dataStore.edit { it[Keys.DELETION_MODE] = mode.name }
    }

    override suspend fun setAutoHideDelayMs(delayMs: Long?) {
        context.dataStore.edit {
            if (delayMs == null) {
                it.remove(Keys.AUTO_HIDE_DELAY_MS)
            } else {
                it[Keys.AUTO_HIDE_DELAY_MS] = delayMs
            }
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    override suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setPillPosition(position: PillPosition) {
        context.dataStore.edit { it[Keys.PILL_POSITION] = position.name }
    }

    override suspend fun setPillAlignment(alignment: PillAlignment) {
        context.dataStore.edit { it[Keys.PILL_ALIGNMENT] = alignment.name }
    }
    
    override suspend fun setBottomMargin(marginDp: Int) {
        context.dataStore.edit { it[Keys.BOTTOM_MARGIN] = marginDp }
    }
    
    override suspend fun setPillWidth(widthDp: Int) {
        context.dataStore.edit { it[Keys.PILL_WIDTH] = widthDp }
    }

    override suspend fun setOverlayTestMode(mode: OverlayTestMode) {
        context.dataStore.edit { it[Keys.OVERLAY_TEST_MODE] = mode.name }
    }
}
