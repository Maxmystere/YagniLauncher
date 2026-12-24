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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eblan.launcher.domain.model.backup.BackupSource
import com.eblan.launcher.feature.settings.backup.model.BackupSettingsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class BackupSettingsViewModel @Inject constructor(
    private val backupActionRunner: BackupActionRunner,
) : ViewModel() {
    val backupSettingsUiState: StateFlow<BackupSettingsUiState> = backupActionRunner.backupSettingsUiState

    init {
        viewModelScope.launch {
            backupActionRunner.updateHasPreviousSetup()
        }
    }

    fun exportBackup(uri: String) {
        backupActionRunner.exportBackup(uri)
    }

    fun importBackup(backupSource: BackupSource) {
        backupActionRunner.importBackup(backupSource)
    }

    fun dismissOutcome() {
        backupActionRunner.dismissOutcome()
    }
}
