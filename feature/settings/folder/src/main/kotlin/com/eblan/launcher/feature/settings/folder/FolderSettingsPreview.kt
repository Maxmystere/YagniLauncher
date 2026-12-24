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
package com.eblan.launcher.feature.settings.folder

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.eblan.launcher.designsystem.theme.EblanSpacing
import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.model.userdata.FolderSettings
import com.eblan.launcher.ui.preview.FolderIconPreview

/** Shows a folder of the home screen, enlarged so that the corners and the border are easy to see. */
@Composable
internal fun FolderSettingsPreview(
    previewItems: List<PreviewItem>,
    folderSettings: FolderSettings,
    gridItemSettings: GridItemSettings,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier.padding(EblanSpacing.large),
        contentAlignment = Alignment.Center,
    ) {
        val scale = minOf(FOLDER_PREVIEW_SIZE, maxHeight) / gridItemSettings.iconSize.coerceAtLeast(1).dp

        CompositionLocalProvider(
            LocalDensity provides Density(
                density = density.density * scale,
                fontScale = density.fontScale,
            ),
        ) {
            FolderIconPreview(
                previewItems = previewItems.take(MAX_FOLDER_PREVIEW_ITEMS),
                folderSettings = folderSettings,
                modifier = Modifier
                    .size(gridItemSettings.iconSize.dp)
                    .padding(gridItemSettings.iconPadding.dp),
            )
        }
    }
}

private val FOLDER_PREVIEW_SIZE = 120.dp

private const val MAX_FOLDER_PREVIEW_ITEMS = 9
