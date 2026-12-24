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
package com.eblan.launcher.domain.model.folder

import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData

data class FolderPopup(
    val folderGridItem: FolderGridItem,
    val folderGridItems: List<GridItem>,
    val folderGridItemsByPage: Map<Int, List<GridItem>>,
    val columns: Int,
    val rows: Int,
) {
    /**
     * The item that this folder looks and opens like, or null when it is a normal folder.
     *
     * A folder cannot stand in for another folder, so an app folder that starts with one stays a normal folder.
     */
    val appFolderGridItem: GridItem?
        get() = folderGridItems.firstOrNull()?.takeIf { firstGridItem ->
            folderGridItem.isAppFolder && firstGridItem.data !is GridItemData.Folder
        }
}
