/*
 *
 *   Copyright 2023 Einstein Blanco
 *
 *   Licensed under the GNU General Public License v3.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       https://www.gnu.org/licenses/gpl-3.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 *
 */
package com.eblan.launcher.feature.settings.backup

import com.eblan.launcher.domain.common.ApplicationScope
import com.eblan.launcher.domain.model.backup.BackupSource
import com.eblan.launcher.domain.model.backup.ImportBackupResult
import com.eblan.launcher.domain.usecase.backup.ExportBackupUseCase
import com.eblan.launcher.domain.usecase.backup.HasPreviousSetupUseCase
import com.eblan.launcher.domain.usecase.backup.ImportBackupUseCase
import com.eblan.launcher.domain.usecase.launcherapps.SyncDataUseCase
import com.eblan.launcher.feature.settings.backup.model.BackupOutcome
import com.eblan.launcher.feature.settings.backup.model.BackupSettingsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Runs one export or import at a time, independent of the backup screen.
 *
 * If the user leaves the screen, the action still finishes, and its outcome is shown once they come back.
 */
@Singleton
internal class BackupActionRunner @Inject constructor(
    private val exportBackupUseCase: ExportBackupUseCase,
    private val importBackupUseCase: ImportBackupUseCase,
    private val hasPreviousSetupUseCase: HasPreviousSetupUseCase,
    private val syncDataUseCase: SyncDataUseCase,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) {
    private val _backupSettingsUiState = MutableStateFlow(BackupSettingsUiState())

    val backupSettingsUiState: StateFlow<BackupSettingsUiState> = _backupSettingsUiState.asStateFlow()

    suspend fun updateHasPreviousSetup() {
        val hasPreviousSetup = hasPreviousSetupUseCase()

        _backupSettingsUiState.update { currentUiState ->
            currentUiState.copy(hasPreviousSetup = hasPreviousSetup)
        }
    }

    fun exportBackup(uri: String) {
        launchAction(failedOutcome = BackupOutcome.Exported(isSuccessful = false)) {
            BackupOutcome.Exported(isSuccessful = exportBackupUseCase(uri))
        }
    }

    fun importBackup(backupSource: BackupSource) {
        launchAction(failedOutcome = BackupOutcome.Imported(ImportBackupResult.Failed)) {
            val importBackupResult = importBackupUseCase(
                backupSource = backupSource,
                // On a new device, the installed applications may not be known yet.
                beforeRestore = { syncDataUseCase() },
            )

            if (importBackupResult is ImportBackupResult.Success) {
                // Loads the icons that the restored settings need. The home screen tries again if this fails.
                getOrElse(fallback = Unit) { syncDataUseCase() }
            }

            BackupOutcome.Imported(importBackupResult)
        }
    }

    fun dismissOutcome() {
        _backupSettingsUiState.update { currentUiState ->
            currentUiState.copy(outcome = null)
        }
    }

    private fun launchAction(
        failedOutcome: BackupOutcome,
        action: suspend () -> BackupOutcome,
    ) {
        val previousUiState = _backupSettingsUiState.getAndUpdate { currentUiState ->
            currentUiState.copy(isRunning = true)
        }

        if (previousUiState.isRunning) return

        applicationScope.launch {
            val outcome = getOrElse(
                fallback = failedOutcome,
                block = action,
            )
            val hasPreviousSetup = getOrElse(fallback = previousUiState.hasPreviousSetup) {
                hasPreviousSetupUseCase()
            }

            _backupSettingsUiState.update {
                BackupSettingsUiState(
                    isRunning = false,
                    hasPreviousSetup = hasPreviousSetup,
                    outcome = outcome,
                )
            }
        }
    }

    /** Nothing else handles exceptions in the application scope, so they would close the launcher. */
    private suspend fun <T> getOrElse(
        fallback: T,
        block: suspend () -> T,
    ): T = try {
        block()
    } catch (cancellationException: CancellationException) {
        throw cancellationException
    } catch (_: Exception) {
        fallback
    }
}
