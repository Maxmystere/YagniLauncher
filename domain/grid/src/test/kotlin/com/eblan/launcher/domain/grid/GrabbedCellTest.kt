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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GrabbedCellTest {
    @Test
    fun `finds the cell under the finger`() {
        val result = listOf(0, 99, 100, 250, 399).map { position ->
            getGrabbedCell(position = position, size = 400, span = 4)
        }

        assertEquals(listOf(0, 0, 1, 2, 3), result)
    }

    @Test
    fun `stays within the item when the finger is outside`() {
        assertEquals(0, getGrabbedCell(position = -20, size = 400, span = 4))
        assertEquals(3, getGrabbedCell(position = 420, size = 400, span = 4))
    }

    @Test
    fun `uses the first cell for an item without a size or with one cell`() {
        assertEquals(0, getGrabbedCell(position = 50, size = 0, span = 4))
        assertEquals(0, getGrabbedCell(position = 99, size = 100, span = 1))
    }
}
