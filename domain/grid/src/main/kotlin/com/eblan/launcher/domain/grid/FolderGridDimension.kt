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

import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Chooses a compact grid dimension that can contain [count] items without exceeding either limit.
 *
 * @return The selected column count followed by the row count, or `0 to 0` for an empty grid.
 */
fun getGridDimension(
    count: Int,
    maxFolderColumns: Int,
    maxFolderRows: Int,
): Pair<Int, Int> {
    if (count <= 0) return 0 to 0

    val columns = min(maxFolderColumns, ceil(sqrt(count.toDouble())).toInt())
    val rows = min(maxFolderRows, ceil(count / columns.toDouble()).toInt())

    return columns to rows
}
