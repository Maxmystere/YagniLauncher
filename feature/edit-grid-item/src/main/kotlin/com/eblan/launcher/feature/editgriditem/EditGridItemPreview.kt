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
package com.eblan.launcher.feature.editgriditem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.LayoutType
import com.eblan.launcher.domain.model.preview.GridItemPreview
import com.eblan.launcher.domain.model.userdata.FolderSettings
import com.eblan.launcher.domain.model.userdata.HomeSettings
import com.eblan.launcher.domain.model.userdata.Theme
import com.eblan.launcher.ui.preview.FolderIconPreview
import com.eblan.launcher.ui.preview.PreviewGridItem
import com.eblan.launcher.ui.preview.PreviewItemIcon
import com.eblan.launcher.ui.preview.getHomeCellSizes
import com.eblan.launcher.ui.preview.getPreviewTextColor
import com.eblan.launcher.ui.preview.getPreviewTextColorOnBackground
import com.eblan.launcher.ui.util.getBackgroundColor
import com.eblan.launcher.ui.util.getTextColorFromBackgroundColor
import com.eblan.launcher.ui.util.produceHomeTextColorState

/** Shows the edited item like the home screen does, or like the open folder that contains it. */
@Composable
internal fun EditGridItemPreview(
    gridItem: GridItem,
    gridItemPreview: GridItemPreview?,
    homeSettings: HomeSettings,
    folderSettings: FolderSettings,
    theme: Theme,
    modifier: Modifier = Modifier,
) {
    val systemTextColor by produceHomeTextColorState(theme)

    val systemCustomTextColor = homeSettings.gridItemSettings.customTextColor

    val homeCellSizes = getHomeCellSizes(homeSettings)

    val isInFolder = gridItemPreview?.isInFolder == true

    val size = when {
        isInFolder -> DpSize(
            width = folderSettings.folderCellWidth.dp,
            height = folderSettings.folderCellHeight.dp,
        )

        gridItem.associate == Associate.Dock -> homeCellSizes.dock * gridItem

        else -> homeCellSizes.grid * gridItem
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (isInFolder) {
                    getBackgroundColor(
                        backgroundColor = folderSettings.folderBackgroundColor,
                        customBackgroundColor = folderSettings.customFolderBackgroundColor,
                        defaultColor = MaterialTheme.colorScheme.surface,
                    )
                } else {
                    Color.Transparent
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Keeps the height while the preview loads
        Box(modifier = Modifier.size(size)) {
            if (gridItemPreview != null) {
                PreviewGridItem(
                    // Item Data
                    label = gridItemPreview.previewItem.label,
                    gridItemSettings = if (isInFolder) {
                        // Open folders always show the label below the icon
                        gridItemPreview.gridItemSettings.copy(layoutType = LayoutType.TopIconBottomLabel)
                    } else {
                        gridItemPreview.gridItemSettings
                    },
                    // Appearance
                    textColor = if (isInFolder) {
                        getPreviewTextColorOnBackground(
                            backgroundColor = folderSettings.folderBackgroundColor,
                            customBackgroundColor = folderSettings.customFolderBackgroundColor,
                            gridItemSettings = gridItemPreview.gridItemSettings,
                            systemTextColor = systemTextColor,
                            systemCustomTextColor = systemCustomTextColor,
                        )
                    } else {
                        getPreviewTextColor(
                            gridItemSettings = gridItemPreview.gridItemSettings,
                            systemTextColor = systemTextColor,
                            systemCustomTextColor = systemCustomTextColor,
                        )
                    },
                    // Layout
                    modifier = Modifier.matchParentSize(),
                ) { currentModifier ->
                    val folderPreviewItems = gridItemPreview.folderPreviewItems

                    if (folderPreviewItems != null) {
                        FolderIconPreview(
                            previewItems = folderPreviewItems,
                            folderSettings = folderSettings,
                            modifier = currentModifier,
                            folderTint = getTextColorFromBackgroundColor(
                                // Background Color
                                backgroundColor = folderSettings.folderBackgroundColor,
                                customBackgroundColor = folderSettings.customFolderBackgroundColor,
                                // Text Color
                                textColor = gridItemPreview.gridItemSettings.textColor,
                                customTextColor = gridItemPreview.gridItemSettings.customTextColor,
                                systemCustomTextColor = systemCustomTextColor,
                                systemTextColor = systemTextColor,
                                // Default Color
                                defaultColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                    } else {
                        PreviewItemIcon(
                            previewItem = gridItemPreview.previewItem,
                            modifier = currentModifier,
                            badgeSize = (gridItemPreview.gridItemSettings.iconSize * 0.25f).dp,
                        )
                    }
                }
            }
        }
    }
}

private operator fun DpSize.times(gridItem: GridItem): DpSize = DpSize(
    width = width * gridItem.columnSpan,
    height = height * gridItem.rowSpan,
)
