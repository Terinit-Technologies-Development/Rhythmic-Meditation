package com.terinit.rhythmicmeditation.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.terinit.rhythmicmeditation.BuildConfig
import com.terinit.rhythmicmeditation.app.RhythmicMeditationApp
import com.terinit.rhythmicmeditation.data.export.ResearchExporter
import com.terinit.rhythmicmeditation.data.local.db.MeditationDatabase
import com.terinit.rhythmicmeditation.data.local.prefs.AppPreferences
import com.terinit.rhythmicmeditation.data.local.prefs.AppPreferencesStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State holder for the Settings screen. Preferences are persisted in
 * DataStore; session evidence stays in Room and is exported on user request.
 */
class SettingsViewModel(
    private val preferencesStore: AppPreferencesStore,
    private val database: MeditationDatabase,
) : ViewModel() {

    val uiState: StateFlow<AppPreferences> = preferencesStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences()
        )

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun setSessionSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setSessionSoundEnabled(enabled) }
    }

    fun setSubtleHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setSubtleHapticsEnabled(enabled) }
    }

    fun exportToUri(context: Context, uri: Uri, format: String) {
        viewModelScope.launch {
            _exportStatus.value = "Exporting…"
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val sessions = database.meditationSessionDao().observeAll().first()
                    val evening = database.eveningMeditationDao().observeAll().first()
                    val content = if (format == "csv") {
                        ResearchExporter.toCsv(sessions)
                    } else {
                        ResearchExporter.toJson(
                            appVersion = BuildConfig.VERSION_NAME,
                            exportedAtEpochMs = System.currentTimeMillis(),
                            sessions = sessions,
                            eveningRecords = evening,
                        )
                    }
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open destination file")
                    sessions.size
                }
            }
            _exportStatus.value = result.fold(
                onSuccess = { count -> "Exported $count session(s) as ${format.uppercase()}." },
                onFailure = { "Export failed. Please choose another location." },
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as RhythmicMeditationApp
                SettingsViewModel(
                    preferencesStore = app.container.preferencesStore,
                    database = MeditationDatabase.getInstance(app),
                )
            }
        }
    }
}
