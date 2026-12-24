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
        launchAction {
            BackupOutcome.Exported(isSuccessful = exportBackupUseCase(uri))
        }
    }

    fun importBackup(backupSource: BackupSource) {
        launchAction {
            // On a new device, the installed applications may not be known yet.
            syncDataUseCase()

            val importBackupResult = importBackupUseCase(backupSource)

            if (importBackupResult is ImportBackupResult.Success) {
                // Loads the icons that the restored settings need.
                syncDataUseCase()
            }

            BackupOutcome.Imported(importBackupResult)
        }
    }

    fun dismissOutcome() {
        _backupSettingsUiState.update { currentUiState ->
            currentUiState.copy(outcome = null)
        }
    }

    private fun launchAction(action: suspend () -> BackupOutcome) {
        val previousUiState = _backupSettingsUiState.getAndUpdate { currentUiState ->
            currentUiState.copy(isRunning = true)
        }

        if (previousUiState.isRunning) return

        applicationScope.launch {
            val outcome = action()
            val hasPreviousSetup = hasPreviousSetupUseCase()

            _backupSettingsUiState.update {
                BackupSettingsUiState(
                    isRunning = false,
                    hasPreviousSetup = hasPreviousSetup,
                    outcome = outcome,
                )
            }
        }
    }
}
