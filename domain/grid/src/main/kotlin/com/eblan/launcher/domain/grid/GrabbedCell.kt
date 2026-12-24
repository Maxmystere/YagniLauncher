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

/**
 * Finds which cell of an item is under the finger, so that the item can be moved without jumping to it.
 *
 * @param position The distance in pixels between the start of the item and the finger.
 * @param size The size of the item in pixels.
 * @param span The number of cells that the item takes up.
 * @return The index of the cell, counted from the start of the item.
 */
fun getGrabbedCell(
    position: Int,
    size: Int,
    span: Int,
): Int = if (size > 0 && span > 1) {
    (position * span / size).coerceIn(0, span - 1)
} else {
    0
}
