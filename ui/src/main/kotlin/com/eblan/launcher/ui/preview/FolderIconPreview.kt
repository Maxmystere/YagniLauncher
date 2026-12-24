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
package com.eblan.launcher.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eblan.launcher.domain.grid.getGridDimension
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.model.userdata.FolderSettings
import com.eblan.launcher.ui.component.PreviewFolderGridLayout
import com.eblan.launcher.ui.util.getBackgroundColor
import com.eblan.launcher.ui.util.getFolderBorderColor

/**
 * Shows a closed folder that contains [previewItems], like the home screen does.
 *
 * @param folderTint The color of folders without an icon in this folder.
 */
@Composable
fun FolderIconPreview(
    previewItems: List<PreviewItem>,
    folderSettings: FolderSettings,
    modifier: Modifier = Modifier,
    folderTint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val (columns, rows) = getGridDimension(
        count = previewItems.size,
        maxFolderColumns = folderSettings.maxFolderColumns,
        maxFolderRows = folderSettings.maxFolderRows,
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(folderSettings.folderCornerRadius.dp),
        border = BorderStroke(
            width = folderSettings.borderWidth.dp,
            color = getFolderBorderColor(
                folderBorderColor = folderSettings.folderBorderColor,
                customFolderBorderColor = folderSettings.customFolderBorderColor,
            ),
        ),
        color = getBackgroundColor(
            backgroundColor = folderSettings.folderBackgroundColor,
            customBackgroundColor = folderSettings.customFolderBackgroundColor,
            defaultColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        PreviewFolderGridLayout(
            // Data
            gridItems = previewItems.take(columns * rows),
            columns = columns,
            rows = rows,
            // Preview Style
            folderPreviewStyle = folderSettings.folderPreviewStyle,
            folderPreviewColumns = folderSettings.folderPreviewColumns,
            folderPreviewRows = folderSettings.folderPreviewRows,
            folderPreviewItemCount = folderSettings.folderPreviewItemCount,
            // Layout
            modifier = Modifier.fillMaxSize(),
            // Callbacks
            slotId = PreviewItem::id,
            content = { currentPreviewItem ->
                PreviewItemIcon(
                    previewItem = currentPreviewItem,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(1.dp),
                    folderTint = folderTint,
                )
            },
        )
    }
}
