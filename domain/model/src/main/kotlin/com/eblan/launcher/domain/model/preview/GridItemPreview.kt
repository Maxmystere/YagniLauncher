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
package com.eblan.launcher.domain.model.preview

import com.eblan.launcher.domain.model.grid.GridItemSettings

/**
 * What a grid item looks like on the home screen.
 *
 * @property previewItem The label and icon of the grid item.
 * @property gridItemSettings The settings that the grid item is shown with.
 * @property isInFolder Whether the grid item is shown in an open folder.
 * @property folderPreviewItems What the icon of a folder shows, or `null` when the grid item only shows its icon.
 */
data class GridItemPreview(
    val previewItem: PreviewItem,
    val gridItemSettings: GridItemSettings,
    val isInFolder: Boolean,
    val folderPreviewItems: List<PreviewItem>?,
)
