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
package com.eblan.launcher.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ParentDataModifierNode
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import com.eblan.launcher.domain.model.userdata.FolderPreviewStyle
import com.eblan.launcher.ui.util.calculateFolderPreviewSlot
import com.eblan.launcher.ui.util.isVisibleInClosedFolderPreview
import kotlin.math.roundToInt

@Composable
fun <T> PreviewFolderGridLayout(
    // Data
    gridItems: List<T>?,
    columns: Int,
    rows: Int,
    // Preview Style
    folderPreviewStyle: FolderPreviewStyle,
    folderPreviewColumns: Int,
    folderPreviewRows: Int,
    folderPreviewItemCount: Int,
    // Layout
    modifier: Modifier = Modifier,
    // Callbacks
    slotId: (T) -> String,
    content: @Composable BoxScope.(T) -> Unit,
) {
    val itemCount = gridItems?.size ?: 0
    val visibleItems = remember(
        gridItems,
        columns,
        folderPreviewStyle,
        folderPreviewColumns,
        folderPreviewRows,
        folderPreviewItemCount,
    ) {
        gridItems?.mapIndexedNotNull { index, item ->
            if (isVisibleInClosedFolderPreview(
                    folderPreviewStyle = folderPreviewStyle,
                    folderPreviewColumns = folderPreviewColumns,
                    folderPreviewRows = folderPreviewRows,
                    folderPreviewItemCount = folderPreviewItemCount,
                    columns = columns,
                    index = index,
                )
            ) {
                index to item
            } else {
                null
            }
        }.orEmpty()
    }

    Layout(
        modifier = modifier,
        content = {
            visibleItems.forEach { (index, gridItem) ->
                key(slotId(gridItem)) {
                    Box(modifier = Modifier.previewFolderItemIndex(index)) {
                        content(gridItem)
                    }
                }
            }
        },
    ) { measurables, constraints ->
        val placedSlots = measurables.map { measurable ->
            val originalIndex = measurable.parentData as Int

            val slot = calculateFolderPreviewSlot(
                folderPreviewStyle = folderPreviewStyle,
                folderPreviewColumns = folderPreviewColumns,
                folderPreviewRows = folderPreviewRows,
                folderPreviewItemCount = folderPreviewItemCount,
                columns = columns,
                rows = rows,
                itemCount = itemCount,
                index = originalIndex,
                containerWidth = constraints.maxWidth.toFloat(),
                containerHeight = constraints.maxHeight.toFloat(),
            )

            val placeable = measurable.measure(
                Constraints.fixed(
                    width = slot.width.roundToInt().coerceAtLeast(0),
                    height = slot.height.roundToInt().coerceAtLeast(0),
                ),
            )
            placeable to slot
        }

        layout(
            width = constraints.maxWidth,
            height = constraints.maxHeight,
        ) {
            placedSlots.forEach { (placeable, slot) ->
                placeable.placeRelativeWithLayer(
                    x = slot.x.roundToInt(),
                    y = slot.y.roundToInt(),
                    zIndex = slot.zIndex,
                ) {
                    alpha = slot.alpha
                    rotationZ = slot.rotationZ
                }
            }
        }
    }
}

private fun Modifier.previewFolderItemIndex(index: Int): Modifier = then(
    PreviewFolderItemIndexElement(index = index),
)

private data class PreviewFolderItemIndexElement(
    val index: Int,
) : ModifierNodeElement<PreviewFolderItemIndexNode>() {
    override fun create() = PreviewFolderItemIndexNode(index = index)

    override fun update(node: PreviewFolderItemIndexNode) {
        node.index = index
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "previewFolderItemIndex"
    }
}

private class PreviewFolderItemIndexNode(
    var index: Int,
) : Modifier.Node(),
    ParentDataModifierNode {
    override fun Density.modifyParentData(parentData: Any?): Any = index
}
