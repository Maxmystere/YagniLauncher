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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.addLastModifiedToFileCacheKey
import com.eblan.launcher.designsystem.icon.EblanLauncherIcons
import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.ui.component.GridItemLayoutType
import com.eblan.launcher.ui.util.getGridItemBackgroundColor
import com.eblan.launcher.ui.util.getHorizontalAlignment
import com.eblan.launcher.ui.util.getHorizontalArrangement
import com.eblan.launcher.ui.util.getVerticalAlignment
import com.eblan.launcher.ui.util.getVerticalArrangement

/** Shows as many of [previewItems] as fit next to each other in cells of [cellSize], up to three. */
@Composable
fun GridItemPreviewRow(
    // Item Data
    previewItems: List<PreviewItem>,
    gridItemSettings: GridItemSettings,
    // Appearance
    textColor: Color,
    cellSize: DpSize,
    // Layout
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(cellSize.height),
    ) {
        val count = (maxWidth / cellSize.width).toInt().coerceIn(1, 3)

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
        ) {
            previewItems.take(count).forEach { currentPreviewItem ->
                PreviewGridItem(
                    label = currentPreviewItem.label,
                    gridItemSettings = gridItemSettings,
                    textColor = textColor,
                    modifier = Modifier.size(cellSize),
                ) { currentModifier ->
                    PreviewItemIcon(
                        previewItem = currentPreviewItem,
                        modifier = currentModifier,
                    )
                }
            }
        }
    }
}

/** Shows an item like the home screen and the app drawer do. */
@Composable
fun PreviewGridItem(
    // Item Data
    label: String,
    gridItemSettings: GridItemSettings,
    // Appearance
    textColor: Color,
    // Layout
    modifier: Modifier = Modifier,
    // Content
    icon: @Composable (Modifier) -> Unit,
) {
    val labelContent: @Composable () -> Unit = {
        Text(
            modifier = Modifier.padding(gridItemSettings.textPadding.dp),
            text = label,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = if (gridItemSettings.singleLineLabel) 1 else Int.MAX_VALUE,
            fontSize = gridItemSettings.textSize.sp,
            overflow = TextOverflow.Ellipsis,
        )
    }

    GridItemLayoutType(
        // Layout and Modifier
        layoutType = gridItemSettings.layoutType,
        modifier = modifier
            .padding(gridItemSettings.padding.dp)
            .background(
                color = getGridItemBackgroundColor(
                    backgroundColor = gridItemSettings.backgroundColor,
                    customBackgroundColor = gridItemSettings.customBackgroundColor,
                ),
                shape = RoundedCornerShape(gridItemSettings.cornerRadius.dp),
            ),
        // Alignment and Arrangement
        horizontalAlignment = getHorizontalAlignment(gridItemSettings.horizontalAlignment),
        verticalAlignment = getVerticalAlignment(gridItemSettings.verticalAlignment),
        horizontalArrangement = getHorizontalArrangement(gridItemSettings.horizontalArrangement),
        verticalArrangement = getVerticalArrangement(gridItemSettings.verticalArrangement),
        // Content
        iconContent = {
            icon(
                Modifier
                    .size(gridItemSettings.iconSize.dp)
                    .padding(gridItemSettings.iconPadding.dp),
            )
        },
        labelContent = labelContent,
        labelOnlyContent = labelContent,
    )
}

/**
 * Shows the icon of [previewItem], or a folder when it has none.
 *
 * @param badgeSize The size of the badge that shortcuts have, or `null` to leave it out.
 */
@Composable
fun PreviewItemIcon(
    previewItem: PreviewItem,
    modifier: Modifier = Modifier,
    badgeSize: Dp? = null,
    folderTint: Color = LocalContentColor.current,
) {
    Box(modifier = modifier.alpha(if (previewItem.isAvailable) 1f else 0.3f)) {
        if (previewItem.icon == null && previewItem.componentName == null) {
            Icon(
                modifier = Modifier.matchParentSize(),
                imageVector = EblanLauncherIcons.Folder,
                contentDescription = null,
                tint = folderTint,
            )
        } else {
            FileIcon(
                path = previewItem.icon,
                modifier = Modifier.matchParentSize(),
            )
        }

        if (badgeSize != null && previewItem.badgeIcon != null) {
            FileIcon(
                path = previewItem.badgeIcon,
                modifier = Modifier
                    .size(badgeSize)
                    .align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun FileIcon(
    path: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val imageRequest = remember(
        key1 = context,
        key2 = path,
    ) {
        ImageRequest.Builder(context)
            .data(path)
            .addLastModifiedToFileCacheKey(true)
            .build()
    }

    AsyncImage(
        model = imageRequest,
        contentDescription = null,
        modifier = modifier,
    )
}
