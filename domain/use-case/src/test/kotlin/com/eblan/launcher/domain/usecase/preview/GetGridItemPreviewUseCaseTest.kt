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

import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.ShortcutInfoGridItem
import com.eblan.launcher.domain.model.preview.GridItemPreview
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.repository.FakeGridRepository
import com.eblan.launcher.domain.repository.FakeUserDataRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GetGridItemPreviewUseCaseTest {
    @TempDir
    lateinit var filesDirectory: File

    @Test
    fun `an app shows its own label and icon`() = runTest {
        val gridItemPreview = getGridItemPreview(
            id = "id-camera",
            applicationInfoGridItems = listOf(
                getPreviewApplicationInfoGridItem(
                    componentName = "camera",
                    icon = "icon",
                    customLabel = "Photos",
                ),
            ),
        )

        assertEquals("Photos", gridItemPreview?.previewItem?.label)
        assertEquals("icon", gridItemPreview?.previewItem?.icon)
        assertNull(gridItemPreview?.folderPreviewItems)
    }

    @Test
    fun `a folder shows its label and what it contains in order`() = runTest {
        val gridItemPreview = getGridItemPreview(
            folderGridItems = listOf(getFolderGridItem()),
        )

        assertEquals("Folder", gridItemPreview?.previewItem?.label)
        assertEquals(listOf("first", "second"), gridItemPreview?.folderPreviewItems?.map(PreviewItem::label))
    }

    @Test
    fun `a folder with an icon only shows its icon`() = runTest {
        val gridItemPreview = getGridItemPreview(
            folderGridItems = listOf(getFolderGridItem(icon = "folder icon")),
        )

        assertEquals("folder icon", gridItemPreview?.previewItem?.icon)
        assertNull(gridItemPreview?.folderPreviewItems)
    }

    @Test
    fun `an app folder looks like its first item`() = runTest {
        val gridItemPreview = getGridItemPreview(
            folderGridItems = listOf(getFolderGridItem(icon = "folder icon", isAppFolder = true)),
        )

        assertEquals("first", gridItemPreview?.previewItem?.label)
        assertEquals("icon of first", gridItemPreview?.previewItem?.icon)
        assertNull(gridItemPreview?.folderPreviewItems)
    }

    @Test
    fun `an app folder in a folder looks like its first item`() = runTest {
        val gridItemPreview = getGridItemPreview(
            applicationInfoGridItems = listOf(
                getPreviewApplicationInfoGridItem(
                    componentName = "nested",
                    icon = "icon of nested",
                    index = 0,
                    folderId = NESTED_FOLDER_ID,
                ),
            ),
            folderGridItems = listOf(
                getFolderGridItem(),
                getFolderGridItem(isAppFolder = true).copy(
                    id = NESTED_FOLDER_ID,
                    index = 0,
                    folderId = FOLDER_ID,
                ),
            ),
        )

        assertEquals(listOf("icon of nested"), gridItemPreview?.folderPreviewItems?.map(PreviewItem::icon))
    }

    @Test
    fun `a shortcut shows the app it belongs to and whether it can be opened`() = runTest {
        val previewItem = getGridItemPreview(
            id = "shortcut",
            shortcutInfoGridItems = listOf(getShortcutInfoGridItem(isEnabled = false)),
        )?.previewItem

        assertEquals("app icon", previewItem?.badgeIcon)
        assertEquals(false, previewItem?.isAvailable)
    }

    @Test
    fun `an item on the home screen uses the settings of the home screen`() = runTest {
        assertEquals(HOME_ICON_SIZE, getApplicationInfoGridItemPreview().gridItemSettings.iconSize)
    }

    @Test
    fun `an item in the dock uses the settings of the dock`() = runTest {
        val gridItemPreview = getApplicationInfoGridItemPreview(associate = Associate.Dock)

        assertEquals(DOCK_ICON_SIZE, gridItemPreview.gridItemSettings.iconSize)
    }

    @Test
    fun `an item in a folder of the dock uses the settings of the home screen`() = runTest {
        val gridItemPreview = getApplicationInfoGridItemPreview(
            associate = Associate.Dock,
            folderId = FOLDER_ID,
        )

        assertEquals(HOME_ICON_SIZE, gridItemPreview.gridItemSettings.iconSize)
        assertTrue(gridItemPreview.isInFolder)
    }

    @Test
    fun `an item that overrides the settings uses its own settings`() = runTest {
        val gridItemPreview = getApplicationInfoGridItemPreview(override = true)

        assertEquals(OWN_ICON_SIZE, gridItemPreview.gridItemSettings.iconSize)
        assertFalse(gridItemPreview.isInFolder)
    }

    @Test
    fun `a missing item has no preview`() = runTest {
        assertNull(getGridItemPreview(id = "missing"))
    }

    private suspend fun TestScope.getApplicationInfoGridItemPreview(
        associate: Associate = Associate.Grid,
        folderId: String? = null,
        override: Boolean = false,
    ): GridItemPreview = getGridItemPreview(
        id = "id-camera",
        applicationInfoGridItems = listOf(
            getPreviewApplicationInfoGridItem(
                componentName = "camera",
                associate = associate,
                folderId = folderId,
                override = override,
                gridItemSettings = getGridItemSettings().copy(iconSize = OWN_ICON_SIZE),
            ),
        ),
    ) ?: error("No preview")

    private suspend fun TestScope.getGridItemPreview(
        id: String = FOLDER_ID,
        applicationInfoGridItems: List<ApplicationInfoGridItem> = listOf(
            getPreviewApplicationInfoGridItem(componentName = "second", index = 1, folderId = FOLDER_ID),
            getPreviewApplicationInfoGridItem(
                componentName = "first",
                icon = "icon of first",
                index = 0,
                folderId = FOLDER_ID,
            ),
        ),
        shortcutInfoGridItems: List<ShortcutInfoGridItem> = emptyList(),
        folderGridItems: List<FolderGridItem> = emptyList(),
    ): GridItemPreview? = GetGridItemPreviewUseCase(
        userDataRepository = FakeUserDataRepository(
            getPreviewUserData(
                gridItemSettings = getGridItemSettings().copy(iconSize = HOME_ICON_SIZE),
                dockGridItemSettings = getGridItemSettings().copy(iconSize = DOCK_ICON_SIZE),
            ),
        ),
        gridRepository = FakeGridRepository(
            getPreviewGridItems(
                applicationInfoGridItems = applicationInfoGridItems,
                shortcutInfoGridItems = shortcutInfoGridItems,
                folderGridItems = folderGridItems,
            ),
        ),
        fileManager = TemporaryFileManager(filesDirectory),
        iconKeyGenerator = ComponentNameIconKeyGenerator(),
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )(id).first()

    private fun getFolderGridItem(
        icon: String? = null,
        isAppFolder: Boolean = false,
    ) = FolderGridItem(
        id = FOLDER_ID,
        page = 0,
        startColumn = 0,
        startRow = 0,
        columnSpan = 1,
        rowSpan = 1,
        associate = Associate.Grid,
        label = "Folder",
        override = false,
        icon = icon,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
        index = -1,
        folderId = null,
        isAppFolder = isAppFolder,
    )

    private fun getShortcutInfoGridItem(isEnabled: Boolean) = ShortcutInfoGridItem(
        id = "shortcut",
        page = 0,
        startColumn = 0,
        startRow = 0,
        columnSpan = 1,
        rowSpan = 1,
        associate = Associate.Grid,
        shortcutId = "shortcut",
        packageName = "com.example",
        shortLabel = "Shortcut",
        longLabel = "Shortcut",
        icon = "shortcut icon",
        override = false,
        serialNumber = 0L,
        isEnabled = isEnabled,
        eblanApplicationInfoIcon = "app icon",
        customIcon = null,
        customShortLabel = null,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
        index = -1,
        folderId = null,
    )

    private companion object {
        const val FOLDER_ID = "folder"
        const val NESTED_FOLDER_ID = "nested folder"
        const val HOME_ICON_SIZE = 41
        const val DOCK_ICON_SIZE = 42
        const val OWN_ICON_SIZE = 43
    }
}
