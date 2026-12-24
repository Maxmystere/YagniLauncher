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

import com.eblan.launcher.domain.model.application.DeleteEblanApplicationInfo
import com.eblan.launcher.domain.model.application.EblanApplicationInfo
import com.eblan.launcher.domain.model.application.EblanApplicationInfoTag
import com.eblan.launcher.domain.model.application.SyncEblanApplicationInfo
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.model.userdata.IconSource
import com.eblan.launcher.domain.model.userdata.IconsSettings
import com.eblan.launcher.domain.repository.EblanApplicationInfoRepository
import com.eblan.launcher.domain.repository.FakeGridRepository
import com.eblan.launcher.domain.repository.FakeUserDataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GetPreviewItemsUseCaseTest {
    @TempDir
    lateinit var filesDirectory: File

    @Test
    fun `shows the apps of the home screen first, in the order of the home screen`() = runTest {
        val previewItems = getPreviewItems(
            applicationInfoGridItems = listOf(
                getPreviewApplicationInfoGridItem(componentName = "dock", associate = Associate.Dock),
                getPreviewApplicationInfoGridItem(componentName = "secondPage", page = 1),
                getPreviewApplicationInfoGridItem(componentName = "secondRow", startRow = 1),
                getPreviewApplicationInfoGridItem(componentName = "secondColumn", startColumn = 1),
                getPreviewApplicationInfoGridItem(componentName = "first"),
            ),
            eblanApplicationInfos = listOf(getEblanApplicationInfo(componentName = "app drawer")),
        )

        assertEquals(
            listOf("first", "secondColumn", "secondRow", "secondPage", "dock", "app drawer"),
            previewItems.map(PreviewItem::label),
        )
    }

    @Test
    fun `completes with the apps of the app drawer by label, ignoring case`() = runTest {
        val previewItems = getPreviewItems(
            eblanApplicationInfos = listOf(
                getEblanApplicationInfo(componentName = "c", label = "Clock"),
                getEblanApplicationInfo(componentName = "b", label = "browser"),
                getEblanApplicationInfo(componentName = "a", label = "Zoo", customLabel = "Animals"),
            ),
        )

        assertEquals(listOf("Animals", "browser", "Clock"), previewItems.map(PreviewItem::label))
    }

    @Test
    fun `shows each app once`() = runTest {
        val previewItems = getPreviewItems(
            applicationInfoGridItems = listOf(
                getPreviewApplicationInfoGridItem(componentName = "camera"),
                getPreviewApplicationInfoGridItem(componentName = "camera", associate = Associate.Dock),
            ),
            eblanApplicationInfos = listOf(getEblanApplicationInfo(componentName = "camera")),
        )

        assertEquals(listOf("camera"), previewItems.map(PreviewItem::componentName))
    }

    @Test
    fun `leaves out hidden apps and apps of other profiles`() = runTest {
        val previewItems = getPreviewItems(
            applicationInfoGridItems = listOf(
                getPreviewApplicationInfoGridItem(componentName = "work home", serialNumber = 10L),
            ),
            eblanApplicationInfos = listOf(
                getEblanApplicationInfo(componentName = "visible"),
                getEblanApplicationInfo(componentName = "hidden", isHidden = true),
                getEblanApplicationInfo(componentName = "work", serialNumber = 10L),
            ),
        )

        assertEquals(listOf("visible"), previewItems.map(PreviewItem::componentName))
    }

    @Test
    fun `shows enough apps for the widest grid at most`() = runTest {
        val previewItems = getPreviewItems(
            eblanApplicationInfos = List(15) { index -> getEblanApplicationInfo(componentName = "app $index") },
        )

        assertEquals(12, previewItems.size)
    }

    @Test
    fun `prefers a custom icon, then the icon pack, then the icon of the app`() = runTest {
        val iconPackFilePath = filesDirectory.createIconPackFile(
            iconPackPackageName = "pack",
            componentName = "b",
        )
        filesDirectory.createIconPackFile(iconPackPackageName = "pack", componentName = "a")

        val previewItems = getPreviewItems(
            eblanApplicationInfos = listOf(
                getEblanApplicationInfo(componentName = "a", customIcon = "custom"),
                getEblanApplicationInfo(componentName = "b"),
                getEblanApplicationInfo(componentName = "c"),
            ),
            iconsSettings = IconsSettings(
                iconSource = IconSource.IconPack,
                iconPackPackageName = "pack",
            ),
        )

        assertEquals(listOf("custom", iconPackFilePath, "icon of c"), previewItems.map(PreviewItem::icon))
    }

    private suspend fun TestScope.getPreviewItems(
        applicationInfoGridItems: List<ApplicationInfoGridItem> = emptyList(),
        eblanApplicationInfos: List<EblanApplicationInfo> = emptyList(),
        iconsSettings: IconsSettings = IconsSettings(),
    ): List<PreviewItem> = GetPreviewItemsUseCase(
        userDataRepository = FakeUserDataRepository(getPreviewUserData(iconsSettings = iconsSettings)),
        gridRepository = FakeGridRepository(
            getPreviewGridItems(applicationInfoGridItems = applicationInfoGridItems),
        ),
        eblanApplicationInfoRepository = FakeEblanApplicationInfoRepository(eblanApplicationInfos),
        fileManager = TemporaryFileManager(filesDirectory),
        iconKeyGenerator = ComponentNameIconKeyGenerator(),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )().first()

    private fun getEblanApplicationInfo(
        componentName: String,
        label: String = componentName,
        customLabel: String? = null,
        customIcon: String? = null,
        isHidden: Boolean = false,
        serialNumber: Long = 0L,
    ): EblanApplicationInfo = EblanApplicationInfo(
        componentName = componentName,
        serialNumber = serialNumber,
        packageName = "com.example",
        icon = "icon of $componentName",
        label = label,
        customIcon = customIcon,
        customLabel = customLabel,
        isHidden = isHidden,
        firstInstallTime = 0L,
        lastUpdateTime = 0L,
        flags = 0,
        folderIndex = -1,
        folderId = null,
    )

    private class FakeEblanApplicationInfoRepository(
        apps: List<EblanApplicationInfo>,
    ) : EblanApplicationInfoRepository {
        private val flow = MutableStateFlow(apps)

        override val eblanApplicationInfosFlow: Flow<List<EblanApplicationInfo>> = flow

        override suspend fun getEblanApplicationInfos(): List<EblanApplicationInfo> = flow.value

        override suspend fun upsertEblanApplicationInfo(eblanApplicationInfo: EblanApplicationInfo) = Unit

        override suspend fun deleteEblanApplicationInfoByPackageName(
            serialNumber: Long,
            packageName: String,
        ) = Unit

        override suspend fun deleteEblanApplicationInfos(eblanApplicationInfos: List<EblanApplicationInfo>) = Unit

        override suspend fun upsertSyncEblanApplicationInfos(syncEblanApplicationInfos: List<SyncEblanApplicationInfo>) = Unit

        override suspend fun deleteSyncEblanApplicationInfos(deleteEblanApplicationInfos: List<DeleteEblanApplicationInfo>) = Unit

        override suspend fun updateEblanApplicationInfo(eblanApplicationInfo: EblanApplicationInfo) = Unit

        override suspend fun getEblanApplicationInfoByComponentName(
            serialNumber: Long,
            componentName: String,
        ): EblanApplicationInfo? = null

        override suspend fun getEblanApplicationInfosByPackageName(
            serialNumber: Long,
            packageName: String,
        ): List<EblanApplicationInfo> = emptyList()

        override fun getEblanApplicationInfoTagsFlow(
            serialNumber: Long,
            componentName: String,
        ): Flow<List<EblanApplicationInfoTag>> = flowOf(emptyList())

        override suspend fun getEblanApplicationInfosByTagId(id: Long): List<EblanApplicationInfo> = emptyList()

        override suspend fun getEblanApplicationInfosWithoutTag(): List<EblanApplicationInfo> = flow.value

        override suspend fun updateEblanApplicationInfos(eblanApplicationInfos: List<EblanApplicationInfo>) = Unit

        override suspend fun upsertEblanApplicationInfos(eblanApplicationInfos: List<EblanApplicationInfo>) = Unit
    }
}
