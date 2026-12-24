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
package com.eblan.launcher.domain.usecase.util

import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.FolderGridItemWrapper
import com.eblan.launcher.domain.model.grid.GridItemData
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppFolderTest {
    @Test
    fun `an app folder follows the first item inside`() = runTest {
        val appFolderGridItem = getAppFolderGridItem(
            isAppFolder = true,
            applicationInfoGridItems = listOf(
                getApplicationInfoGridItem(id = "second", index = 1),
                getApplicationInfoGridItem(id = "first", index = 0),
            ),
        )

        assertEquals("first", appFolderGridItem?.id)
    }

    @Test
    fun `a normal folder does not follow any item`() = runTest {
        val appFolderGridItem = getAppFolderGridItem(
            isAppFolder = false,
            applicationInfoGridItems = listOf(getApplicationInfoGridItem(id = "first", index = 0)),
        )

        assertNull(appFolderGridItem)
    }

    @Test
    fun `an app folder that starts with a folder stays a normal folder`() = runTest {
        val appFolderGridItem = getAppFolderGridItem(
            isAppFolder = true,
            applicationInfoGridItems = listOf(getApplicationInfoGridItem(id = "second", index = 1)),
            folderGridItems = listOf(getFolderGridItem(id = "first", index = 0)),
        )

        assertNull(appFolderGridItem)
    }

    @Test
    fun `an empty app folder stays a normal folder`() = runTest {
        assertNull(getAppFolderGridItem(isAppFolder = true))
    }

    @Test
    fun `an app folder can be recognized when editing it`() {
        val gridItem = getFolderGridItem(id = FOLDER_ID, isAppFolder = true).asGridItem()

        assertTrue((gridItem.data as GridItemData.Folder).isAppFolder)
    }

    private suspend fun getAppFolderGridItem(
        isAppFolder: Boolean,
        applicationInfoGridItems: List<ApplicationInfoGridItem> = emptyList(),
        folderGridItems: List<FolderGridItem> = emptyList(),
    ) = listOf(
        FolderGridItemWrapper(
            folderGridItem = getFolderGridItem(id = FOLDER_ID, isAppFolder = isAppFolder),
            applicationInfoGridItems = applicationInfoGridItems,
            shortcutInfoGridItems = emptyList(),
            shortcutConfigGridItems = emptyList(),
            folderGridItems = folderGridItems,
        ),
    ).asPreviewFolders(
        maxFolderColumns = 4,
        maxFolderRows = 4,
    ).getValue(FOLDER_ID).appFolderGridItem

    private fun getFolderGridItem(
        id: String,
        index: Int = -1,
        isAppFolder: Boolean = false,
    ) = FolderGridItem(
        id = id,
        page = 0,
        startColumn = 0,
        startRow = 0,
        columnSpan = 1,
        rowSpan = 1,
        associate = Associate.Grid,
        label = id,
        override = false,
        icon = null,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
        index = index,
        folderId = null,
        isAppFolder = isAppFolder,
    )

    private fun getApplicationInfoGridItem(
        id: String,
        index: Int,
    ) = ApplicationInfoGridItem(
        id = id,
        page = 0,
        startColumn = -1,
        startRow = -1,
        columnSpan = 1,
        rowSpan = 1,
        associate = Associate.Grid,
        componentName = "com.example/.Main",
        packageName = "com.example",
        icon = null,
        label = id,
        override = false,
        serialNumber = 0L,
        customIcon = null,
        customLabel = null,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
        index = index,
        folderId = FOLDER_ID,
    )

    private companion object {
        const val FOLDER_ID = "folder"
    }
}
