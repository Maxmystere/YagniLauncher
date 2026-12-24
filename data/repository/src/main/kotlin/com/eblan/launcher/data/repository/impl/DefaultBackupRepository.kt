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
package com.eblan.launcher.data.repository.impl

import android.database.SQLException
import com.eblan.launcher.data.datastore.UserDataStore
import com.eblan.launcher.data.room.transaction.GridTransaction
import com.eblan.launcher.domain.model.backup.AvailableContent
import com.eblan.launcher.domain.model.backup.LauncherData
import com.eblan.launcher.domain.model.grid.GridItems
import com.eblan.launcher.domain.repository.AiIconsRepository
import com.eblan.launcher.domain.repository.ApplicationInfoGridItemRepository
import com.eblan.launcher.domain.repository.BackupRepository
import com.eblan.launcher.domain.repository.EblanAppWidgetProviderInfoRepository
import com.eblan.launcher.domain.repository.EblanApplicationInfoRepository
import com.eblan.launcher.domain.repository.EblanApplicationInfoTagCrossRefRepository
import com.eblan.launcher.domain.repository.EblanApplicationInfoTagRepository
import com.eblan.launcher.domain.repository.EblanShortcutConfigRepository
import com.eblan.launcher.domain.repository.EblanShortcutInfoRepository
import com.eblan.launcher.domain.repository.FolderEblanApplicationInfoRepository
import com.eblan.launcher.domain.repository.FolderGridItemRepository
import com.eblan.launcher.domain.repository.GridRepository
import com.eblan.launcher.domain.repository.ShortcutConfigGridItemRepository
import com.eblan.launcher.domain.repository.ShortcutInfoGridItemRepository
import com.eblan.launcher.domain.repository.WidgetGridItemRepository
import kotlinx.coroutines.flow.first
import java.io.IOException
import javax.inject.Inject

internal class DefaultBackupRepository @Inject constructor(
    private val gridTransaction: GridTransaction,
    private val userDataStore: UserDataStore,
    private val gridRepository: GridRepository,
    private val applicationInfoGridItemRepository: ApplicationInfoGridItemRepository,
    private val widgetGridItemRepository: WidgetGridItemRepository,
    private val shortcutInfoGridItemRepository: ShortcutInfoGridItemRepository,
    private val shortcutConfigGridItemRepository: ShortcutConfigGridItemRepository,
    private val folderGridItemRepository: FolderGridItemRepository,
    private val eblanApplicationInfoRepository: EblanApplicationInfoRepository,
    private val folderEblanApplicationInfoRepository: FolderEblanApplicationInfoRepository,
    private val eblanApplicationInfoTagRepository: EblanApplicationInfoTagRepository,
    private val eblanApplicationInfoTagCrossRefRepository: EblanApplicationInfoTagCrossRefRepository,
    private val eblanShortcutInfoRepository: EblanShortcutInfoRepository,
    private val eblanShortcutConfigRepository: EblanShortcutConfigRepository,
    private val eblanAppWidgetProviderInfoRepository: EblanAppWidgetProviderInfoRepository,
    private val aiIconsRepository: AiIconsRepository,
) : BackupRepository {
    override suspend fun getLauncherData(): LauncherData {
        val userData = userDataStore.userDataFlow.first()

        return gridTransaction.withTransaction {
            LauncherData(
                userData = userData,
                gridItems = gridRepository.getGridItems(),
                eblanApplicationInfos = eblanApplicationInfoRepository.getEblanApplicationInfos(),
                folderEblanApplicationInfos = folderEblanApplicationInfoRepository.getFolderEblanApplicationInfos(),
                eblanApplicationInfoTags = eblanApplicationInfoTagRepository.getEblanApplicationInfoTags(),
                eblanApplicationInfoTagCrossRefs = eblanApplicationInfoTagCrossRefRepository.getEblanApplicationInfoTagCrossRefs(),
            )
        }
    }

    override suspend fun getAvailableContent(): AvailableContent = AvailableContent(
        eblanShortcutInfos = eblanShortcutInfoRepository.getEblanShortcutInfos(),
        eblanShortcutConfigs = eblanShortcutConfigRepository.getEblanShortcutConfigs(),
        eblanAppWidgetProviderInfos = eblanAppWidgetProviderInfoRepository.getEblanAppWidgetProviderInfos(),
        aiIconsNames = aiIconsRepository.getAiIcons().mapTo(hashSetOf()) { currentAiIcons ->
            currentAiIcons.name
        },
    )

    override suspend fun replaceLauncherData(launcherData: LauncherData) {
        try {
            gridTransaction.withTransaction {
                replaceGridItems(launcherData.gridItems)

                replaceApplicationInfos(launcherData)

                replaceTags(launcherData)

                // Last, so that a failure here still rolls back the database.
                userDataStore.replaceUserData(launcherData.userData)
            }
        } catch (sqlException: SQLException) {
            throw IOException(sqlException)
        }
    }

    private suspend fun replaceGridItems(gridItems: GridItems) {
        val oldGridItems = gridRepository.getGridItems()

        applicationInfoGridItemRepository.deleteApplicationInfoGridItems(oldGridItems.applicationInfoGridItems)
        widgetGridItemRepository.deleteWidgetGridItems(oldGridItems.widgetGridItems)
        shortcutInfoGridItemRepository.deleteShortcutInfoGridItems(oldGridItems.shortcutInfoGridItems)
        shortcutConfigGridItemRepository.deleteShortcutConfigGridItems(oldGridItems.shortcutConfigGridItems)
        folderGridItemRepository.deleteFolderGridItems(oldGridItems.folderGridItems)

        // Folders first, as the other items refer to them.
        folderGridItemRepository.upsertFolderGridItems(gridItems.folderGridItems)
        applicationInfoGridItemRepository.upsertApplicationInfoGridItems(gridItems.applicationInfoGridItems)
        widgetGridItemRepository.upsertWidgetGridItems(gridItems.widgetGridItems)
        shortcutInfoGridItemRepository.upsertShortcutInfoGridItems(gridItems.shortcutInfoGridItems)
        shortcutConfigGridItemRepository.upsertShortcutConfigGridItems(gridItems.shortcutConfigGridItems)
    }

    private suspend fun replaceApplicationInfos(launcherData: LauncherData) {
        // Deleting a folder also deletes the applications in it, so take them out first.
        eblanApplicationInfoRepository.updateEblanApplicationInfos(
            eblanApplicationInfoRepository.getEblanApplicationInfos().map { currentEblanApplicationInfo ->
                currentEblanApplicationInfo.copy(
                    folderIndex = -1,
                    folderId = null,
                )
            },
        )

        folderEblanApplicationInfoRepository.deleteFolderEblanApplicationInfos(
            folderEblanApplicationInfoRepository.getFolderEblanApplicationInfos(),
        )

        folderEblanApplicationInfoRepository.upsertFolderEblanApplicationInfos(launcherData.folderEblanApplicationInfos)

        eblanApplicationInfoRepository.updateEblanApplicationInfos(launcherData.eblanApplicationInfos)
    }

    private suspend fun replaceTags(launcherData: LauncherData) {
        eblanApplicationInfoTagRepository.deleteAllEblanApplicationInfoTags()

        val newTagIds = launcherData.eblanApplicationInfoTags.associate { currentEblanApplicationInfoTag ->
            currentEblanApplicationInfoTag.id to eblanApplicationInfoTagRepository.insertEblanApplicationInfoTag(
                currentEblanApplicationInfoTag.copy(id = 0L),
            )
        }

        eblanApplicationInfoTagCrossRefRepository.insertEblanApplicationInfoTagCrossRefs(
            launcherData.eblanApplicationInfoTagCrossRefs.mapNotNull { currentEblanApplicationInfoTagCrossRef ->
                newTagIds[currentEblanApplicationInfoTagCrossRef.id]?.let { newTagId ->
                    currentEblanApplicationInfoTagCrossRef.copy(id = newTagId)
                }
            },
        )
    }
}
