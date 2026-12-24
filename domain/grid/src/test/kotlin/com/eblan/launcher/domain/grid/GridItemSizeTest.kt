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
package com.eblan.launcher.domain.grid

import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GridItemSizeTest {
    @Test
    fun `gives the size of the cells in dp`() {
        val result = getGridItemSizeInDp(
            gridItem = getGridItem(columnSpan = 4, rowSpan = 2),
            columns = 5,
            rows = 6,
            gridWidth = 1_080,
            gridHeight = 1_980,
            density = 3f,
        )

        assertEquals(288 to 220, result)
    }

    @Test
    fun `rounds to the nearest dp`() {
        val result = getGridItemSizeInDp(
            gridItem = getGridItem(columnSpan = 1, rowSpan = 1),
            columns = 4,
            rows = 5,
            gridWidth = 1_080,
            gridHeight = 1_500,
            density = 2.625f,
        )

        assertEquals(103 to 114, result)
    }

    private fun getGridItem(
        columnSpan: Int,
        rowSpan: Int,
    ) = GridItem(
        id = "item",
        page = 0,
        startColumn = 0,
        startRow = 0,
        columnSpan = columnSpan,
        rowSpan = rowSpan,
        data = GridItemData.Folder(
            label = "Folder",
            icon = null,
            index = -1,
            folderId = null,
        ),
        associate = Associate.Grid,
        override = false,
        gridItemSettings = getGridItemSettings(),
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
    )
}
