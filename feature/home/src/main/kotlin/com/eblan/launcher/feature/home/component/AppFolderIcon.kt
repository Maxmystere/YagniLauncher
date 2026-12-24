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
package com.eblan.launcher.feature.home.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.addLastModifiedToFileCacheKey
import coil3.size.Size
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData
import com.eblan.launcher.feature.home.util.getAppFolderAlpha
import com.eblan.launcher.feature.home.util.getGridItemIconPath

/** Shows an app folder with the icon of its first item. */
@Composable
internal fun AppFolderIcon(
    // Item Data
    appFolderGridItem: GridItem,
    iconPackFilePaths: Map<String, String?>,
    hasShortcutHostPermission: Boolean,
    // Layout
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    val data = appFolderGridItem.data

    val iconPath = getGridItemIconPath(
        data = data,
        iconPackFilePath = (data as? GridItemData.ApplicationInfo)?.componentName?.let(iconPackFilePaths::get),
    )

    val alpha = getAppFolderAlpha(
        appFolderGridItem = appFolderGridItem,
        hasShortcutHostPermission = hasShortcutHostPermission,
    )

    Box(modifier = modifier) {
        AsyncImage(
            model = rememberIconImageRequest(iconPath),
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .alpha(alpha),
        )

        if (data is GridItemData.ShortcutInfo) {
            AsyncImage(
                model = rememberIconImageRequest(data.eblanApplicationInfoIcon),
                contentDescription = null,
                modifier = Modifier
                    .size(iconSize * 0.25f)
                    .alpha(alpha)
                    .align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun rememberIconImageRequest(iconPath: String?): ImageRequest {
    val context = LocalContext.current

    return remember(context, iconPath) {
        ImageRequest.Builder(context)
            .data(iconPath)
            .addLastModifiedToFileCacheKey(true)
            .size(Size.ORIGINAL)
            .build()
    }
}
