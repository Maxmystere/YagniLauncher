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

import com.eblan.launcher.domain.model.grid.GridItem
import kotlin.math.roundToInt

/**
 * Calculates the size that an item is shown with, from the cells it takes up.
 *
 * @param gridItem The item on the grid.
 * @param columns The number of columns in the grid.
 * @param rows The number of rows in the grid.
 * @param gridWidth The grid width in pixels.
 * @param gridHeight The grid height in pixels.
 * @param density The number of pixels per dp.
 * @return The size as a pair of width followed by height in dp.
 */
fun getGridItemSizeInDp(
    gridItem: GridItem,
    columns: Int,
    rows: Int,
    gridWidth: Int,
    gridHeight: Int,
    density: Float,
): Pair<Int, Int> {
    val width = gridItem.columnSpan * (gridWidth / columns)

    val height = gridItem.rowSpan * (gridHeight / rows)

    return (width / density).roundToInt() to (height / density).roundToInt()
}
