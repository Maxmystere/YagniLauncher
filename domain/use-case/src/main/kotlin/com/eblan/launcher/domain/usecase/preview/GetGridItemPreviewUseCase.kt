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
package com.eblan.launcher.domain.usecase.preview

import com.eblan.launcher.domain.common.Dispatcher
import com.eblan.launcher.domain.common.EblanDispatchers
import com.eblan.launcher.domain.grid.getGridItemIconPath
import com.eblan.launcher.domain.grid.getGridItemLabel
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData
import com.eblan.launcher.domain.model.preview.GridItemPreview
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.platform.IconKeyGenerator
import com.eblan.launcher.domain.repository.GridRepository
import com.eblan.launcher.domain.repository.UserDataRepository
import com.eblan.launcher.domain.usecase.util.asPreviewFolders
import com.eblan.launcher.domain.usecase.util.getIconPackFilePaths
import com.eblan.launcher.domain.usecase.util.isTopLevel
import com.eblan.launcher.domain.usecase.util.toGridItems
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject

/** Provides what a grid item looks like on the home screen. */
class GetGridItemPreviewUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val gridRepository: GridRepository,
    private val fileManager: FileManager,
    private val iconKeyGenerator: IconKeyGenerator,
    @param:Dispatcher(EblanDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * Emits the preview of the grid item with the given [id], or `null` while there is no such item.
     *
     * An app folder looks like its first item. Items in a folder follow the settings of the home screen,
     * even when the folder is in the dock.
     */
    operator fun invoke(id: String): Flow<GridItemPreview?> = combine(
        userDataRepository.userDataFlow,
        gridRepository.gridItemsFlow,
    ) { userData, gridItems ->
        val gridItem = gridItems.toGridItems().firstOrNull { currentGridItem ->
            currentGridItem.id == id
        } ?: return@combine null

        val folderPopups = gridItems.asPreviewFolders(
            maxFolderColumns = userData.folderSettings.maxFolderColumns,
            maxFolderRows = userData.folderSettings.maxFolderRows,
        )

        val folderPopup = folderPopups[id]

        val appFolderGridItem = folderPopup?.appFolderGridItem

        // App folders in this folder look like their first item too
        val folderGridItems = folderPopup?.folderGridItems.orEmpty().map { currentGridItem ->
            folderPopups[currentGridItem.id]?.appFolderGridItem ?: currentGridItem
        }

        val iconPackFilePaths = getIconPackFilePaths(
            activeIconSource = userData.iconsSettings.activeIconSource,
            componentNames = (folderGridItems + gridItem).mapNotNull { currentGridItem ->
                (currentGridItem.data as? GridItemData.ApplicationInfo)?.componentName
            },
            fileManager = fileManager,
            iconKeyGenerator = iconKeyGenerator,
        )

        GridItemPreview(
            previewItem = (appFolderGridItem ?: gridItem).asPreviewItem(iconPackFilePaths),
            gridItemSettings = when {
                gridItem.override -> gridItem.gridItemSettings
                gridItem.associate == Associate.Dock && gridItem.isTopLevel() -> userData.homeSettings.dockGridItemSettings
                else -> userData.homeSettings.gridItemSettings
            },
            isInFolder = !gridItem.isTopLevel(),
            folderPreviewItems = folderGridItems.takeIf {
                folderPopup != null && appFolderGridItem == null && folderPopup.folderGridItem.icon == null
            }?.map { currentGridItem ->
                currentGridItem.asPreviewItem(iconPackFilePaths)
            },
        )
    }.distinctUntilChanged().flowOn(ioDispatcher)
}

private fun GridItem.asPreviewItem(iconPackFilePaths: Map<String, String?>): PreviewItem {
    val componentName = (data as? GridItemData.ApplicationInfo)?.componentName

    val shortcutInfo = data as? GridItemData.ShortcutInfo

    return PreviewItem(
        id = id,
        componentName = componentName,
        label = getGridItemLabel(data).orEmpty(),
        icon = getGridItemIconPath(
            data = data,
            iconPackFilePath = iconPackFilePaths[componentName],
        ),
        badgeIcon = shortcutInfo?.eblanApplicationInfoIcon,
        isAvailable = shortcutInfo?.isEnabled ?: true,
    )
}
