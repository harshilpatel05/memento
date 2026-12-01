package com.memento.data.settings

import com.memento.core.model.AppThemeMode
import com.memento.core.model.DeletionMode
import com.memento.core.model.OverlayTestMode
import com.memento.core.model.PillAlignment
import com.memento.core.model.PillPosition
import com.memento.core.model.UserSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun getCurrent(): UserSettings
    suspend fun setAutoDeleteDurationMs(durationMs: Long)
    suspend fun setDeletionMode(mode: DeletionMode)
    suspend fun setAutoHideDelayMs(delayMs: Long?)
    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setPillPosition(position: PillPosition)
    suspend fun setPillAlignment(alignment: PillAlignment)
    suspend fun setBottomMargin(marginDp: Int)
    suspend fun setPillWidth(widthDp: Int)
    suspend fun setOverlayTestMode(mode: OverlayTestMode)
}
