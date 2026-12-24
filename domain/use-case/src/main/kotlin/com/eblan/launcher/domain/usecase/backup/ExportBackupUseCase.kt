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
package com.eblan.launcher.domain.usecase.backup

import com.eblan.launcher.domain.common.Dispatcher
import com.eblan.launcher.domain.common.EblanDispatchers
import com.eblan.launcher.domain.platform.ContentResolverWrapper
import com.eblan.launcher.domain.platform.LauncherAppsWrapper
import com.eblan.launcher.domain.repository.BackupRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

class ExportBackupUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
    private val contentResolverWrapper: ContentResolverWrapper,
    private val launcherAppsWrapper: LauncherAppsWrapper,
    @param:Dispatcher(EblanDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * Writes the current setup to [uri]. API keys are never included.
     *
     * @return `true` if the backup was written completely.
     */
    suspend operator fun invoke(uri: String): Boolean = withContext(ioDispatcher) {
        try {
            val launcherData = backupRepository.getLauncherData()
            val backupArchive = createBackupArchive(
                launcherData = launcherData,
                createdAt = System.currentTimeMillis(),
                profiles = launcherAppsWrapper.getProfiles(launcherData.eblanApplicationInfos),
                isPrivate = false,
            )

            contentResolverWrapper.writeTo(uri) { currentOutputStream ->
                writeBackupArchive(
                    outputStream = currentOutputStream,
                    backupArchive = backupArchive,
                )
            } != null
        } catch (_: IOException) {
            false
        }
    }
}
