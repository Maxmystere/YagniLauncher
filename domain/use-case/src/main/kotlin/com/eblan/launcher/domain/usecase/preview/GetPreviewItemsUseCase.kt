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
import com.eblan.launcher.domain.grid.getIconPath
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.platform.IconKeyGenerator
import com.eblan.launcher.domain.repository.EblanApplicationInfoRepository
import com.eblan.launcher.domain.repository.GridRepository
import com.eblan.launcher.domain.repository.UserDataRepository
import com.eblan.launcher.domain.usecase.util.PERSONAL_USER_SERIAL_NUMBER
import com.eblan.launcher.domain.usecase.util.getIconPackFilePaths
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Provides the applications that the previews in the settings show. */
class GetPreviewItemsUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val gridRepository: GridRepository,
    private val eblanApplicationInfoRepository: EblanApplicationInfoRepository,
    private val fileManager: FileManager,
    private val iconKeyGenerator: IconKeyGenerator,
    @param:Dispatcher(EblanDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * Emits up to [MAX_PREVIEW_ITEMS] applications of the personal profile, each of them once.
     *
     * The ones on the home screen come first, in the order of the home screen. Visible applications of the
     * app drawer follow by label.
     */
    operator fun invoke(): Flow<List<PreviewItem>> = combine(
        userDataRepository.userDataFlow.map { currentUserData ->
            currentUserData.iconsSettings.activeIconSource
        }.distinctUntilChanged(),
        gridRepository.gridItemsFlow,
        eblanApplicationInfoRepository.eblanApplicationInfosFlow,
    ) { activeIconSource, gridItems, eblanApplicationInfos ->
        val homePreviewApplications = gridItems.applicationInfoGridItems.filter { currentApplicationInfoGridItem ->
            currentApplicationInfoGridItem.serialNumber == PERSONAL_USER_SERIAL_NUMBER &&
                currentApplicationInfoGridItem.folderId == null
        }.sortedWith(
            compareBy(
                { currentApplicationInfoGridItem -> currentApplicationInfoGridItem.associate != Associate.Grid },
                { currentApplicationInfoGridItem -> currentApplicationInfoGridItem.page },
                { currentApplicationInfoGridItem -> currentApplicationInfoGridItem.startRow },
                { currentApplicationInfoGridItem -> currentApplicationInfoGridItem.startColumn },
            ),
        ).map { currentApplicationInfoGridItem ->
            PreviewApplication(
                componentName = currentApplicationInfoGridItem.componentName,
                label = currentApplicationInfoGridItem.customLabel ?: currentApplicationInfoGridItem.label,
                icon = currentApplicationInfoGridItem.icon,
                customIcon = currentApplicationInfoGridItem.customIcon,
            )
        }

        val drawerPreviewApplications = eblanApplicationInfos.filter { currentEblanApplicationInfo ->
            currentEblanApplicationInfo.serialNumber == PERSONAL_USER_SERIAL_NUMBER &&
                !currentEblanApplicationInfo.isHidden
        }.map { currentEblanApplicationInfo ->
            PreviewApplication(
                componentName = currentEblanApplicationInfo.componentName,
                label = currentEblanApplicationInfo.customLabel ?: currentEblanApplicationInfo.label,
                icon = currentEblanApplicationInfo.icon,
                customIcon = currentEblanApplicationInfo.customIcon,
            )
        }.sortedBy { currentPreviewApplication ->
            currentPreviewApplication.label.lowercase()
        }

        val previewApplications = (homePreviewApplications + drawerPreviewApplications)
            .distinctBy(PreviewApplication::componentName)
            .take(MAX_PREVIEW_ITEMS)

        val iconPackFilePaths = getIconPackFilePaths(
            activeIconSource = activeIconSource,
            componentNames = previewApplications.map(PreviewApplication::componentName),
            fileManager = fileManager,
            iconKeyGenerator = iconKeyGenerator,
        )

        previewApplications.map { currentPreviewApplication ->
            PreviewItem(
                id = currentPreviewApplication.componentName,
                componentName = currentPreviewApplication.componentName,
                label = currentPreviewApplication.label,
                icon = getIconPath(
                    iconPackFilePath = iconPackFilePaths[currentPreviewApplication.componentName],
                    customIcon = currentPreviewApplication.customIcon,
                    icon = currentPreviewApplication.icon,
                ),
            )
        }
    }.distinctUntilChanged().flowOn(ioDispatcher)

    private data class PreviewApplication(
        val componentName: String,
        val label: String,
        val icon: String?,
        val customIcon: String?,
    )

    private companion object {
        /** The number of columns that a grid can have. */
        const val MAX_PREVIEW_ITEMS = 12
    }
}
