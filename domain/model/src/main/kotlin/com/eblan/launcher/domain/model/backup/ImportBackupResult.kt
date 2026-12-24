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
package com.eblan.launcher.domain.model.backup

sealed interface ImportBackupResult {
    data class Success(val summary: ImportBackupSummary) : ImportBackupResult

    /** The file is not a readable backup. Nothing was changed. */
    data object InvalidFile : ImportBackupResult

    /** The backup was made by a newer version of the app. Nothing was changed. */
    data object NewerVersion : ImportBackupResult

    /** Reading, saving the previous setup, or restoring failed. Nothing was changed. */
    data object Failed : ImportBackupResult
}

/**
 * What a successful import could not restore.
 *
 * @property skippedApplications Labels of home screen applications that are not installed.
 * @property skippedShortcuts Labels of shortcuts that are not available on this device.
 * @property missingWidgets Labels of widgets from the backup that have to be added again.
 * @property areApiKeysRemoved Whether an API key was removed because the backup uses another server.
 * @property isIconSourceMissing Whether the icon pack or AI icons of the backup are not available.
 */
data class ImportBackupSummary(
    val skippedApplications: List<String>,
    val skippedShortcuts: List<String>,
    val missingWidgets: List<String>,
    val areApiKeysRemoved: Boolean,
    val isIconSourceMissing: Boolean,
)
