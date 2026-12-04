package com.example.heavyduty.core.data.backup

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.BackupFailure
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Kept out of Android's own backup (res/xml): the folder permission belongs to this phone. */
private val Context.autoBackupDataStore: DataStore<Preferences> by preferencesDataStore(name = "auto_backup")

@Singleton
class AutoBackupRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val schedule: AutoBackupSchedule
) : AutoBackupRepository {

    override val state: Flow<AutoBackupState> = context.autoBackupDataStore.data.map { it.toState() }

    override suspend fun update(change: (AutoBackupState) -> AutoBackupState) {
        context.autoBackupDataStore.edit { prefs -> prefs.write(change(prefs.toState())) }
    }

    override fun scheduleChecks(enabled: Boolean) = if (enabled) schedule.start() else schedule.stop()

    private fun Preferences.toState() = AutoBackupState(
        folderUri = this[FOLDER_URI],
        folderName = this[FOLDER_NAME],
        lastSuccessAt = this[LAST_SUCCESS_AT],
        lastFailure = this[FAILURE_AT]?.let { at ->
            BackupFailure(at, BackupFailureReason.entries.firstOrNull { it.name == this[FAILURE_REASON] } ?: BackupFailureReason.OTHER)
        },
        failureNoticeDismissed = this[FAILURE_NOTICE_DISMISSED] ?: false,
        suggestionDismissed = this[SUGGESTION_DISMISSED] ?: false
    )

    private fun androidx.datastore.preferences.core.MutablePreferences.write(state: AutoBackupState) {
        setOrRemove(FOLDER_URI, state.folderUri)
        setOrRemove(FOLDER_NAME, state.folderName)
        setOrRemove(LAST_SUCCESS_AT, state.lastSuccessAt)
        setOrRemove(FAILURE_AT, state.lastFailure?.at)
        setOrRemove(FAILURE_REASON, state.lastFailure?.reason?.name)
        this[FAILURE_NOTICE_DISMISSED] = state.failureNoticeDismissed
        this[SUGGESTION_DISMISSED] = state.suggestionDismissed
    }

    private fun <T> androidx.datastore.preferences.core.MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }

    private companion object {
        val FOLDER_URI = stringPreferencesKey("folderUri")
        val FOLDER_NAME = stringPreferencesKey("folderName")
        val LAST_SUCCESS_AT = longPreferencesKey("lastSuccessAt")
        val FAILURE_AT = longPreferencesKey("failureAt")
        val FAILURE_REASON = stringPreferencesKey("failureReason")
        val FAILURE_NOTICE_DISMISSED = booleanPreferencesKey("failureNoticeDismissed")
        val SUGGESTION_DISMISSED = booleanPreferencesKey("suggestionDismissed")
    }
}
