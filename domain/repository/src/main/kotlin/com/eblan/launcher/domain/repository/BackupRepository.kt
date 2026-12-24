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
package com.eblan.launcher.domain.repository

import com.eblan.launcher.domain.model.backup.AvailableContent
import com.eblan.launcher.domain.model.backup.LauncherData

interface BackupRepository {
    suspend fun getLauncherData(): LauncherData

    suspend fun getAvailableContent(): AvailableContent

    /**
     * Replaces the whole setup with [launcherData], or changes nothing if any step fails.
     *
     * Tag ids only link tags to their applications here. New ids are generated when they are stored.
     *
     * @throws java.io.IOException if storing the setup fails.
     */
    suspend fun replaceLauncherData(launcherData: LauncherData)
}
