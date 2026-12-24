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

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.eblan.launcher.designsystem.theme.EblanSpacing
import kotlin.math.roundToInt

/**
 * Shows related settings below a preview of what they change.
 *
 * The preview stays at the top of the screen while the settings of this group scroll below it, and leaves with
 * the last one. It shows the wallpaper of the device behind [preview], which needs an activity whose window shows
 * the wallpaper and a [scrollState] without overscroll effect, because the effect would hide the wallpaper.
 *
 * This is a direct child of the column that scrolls with [scrollState] and has a padding of [EblanSpacing.large].
 */
@Composable
fun SettingsPreviewGroup(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    preview: @Composable BoxScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            WallpaperBox(content = preview)

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        },
    ) { (previewMeasurable, contentMeasurable), constraints ->
        val previewPlaceable = previewMeasurable.measure(constraints)

        val contentPlaceable = contentMeasurable.measure(constraints)

        val height = previewPlaceable.height + contentPlaceable.height

        layout(
            width = constraints.maxWidth,
            height = height,
        ) {
            val top = EblanSpacing.large.roundToPx() + (coordinates?.positionInParent()?.y?.roundToInt() ?: 0)

            contentPlaceable.placeRelative(
                x = 0,
                y = previewPlaceable.height,
            )

            previewPlaceable.placeRelative(
                x = 0,
                y = (scrollState.value - top).coerceIn(0, height - previewPlaceable.height),
                zIndex = 1f,
            )
        }
    }
}

/** Shows the wallpaper of the device behind [content]. */
@Composable
private fun WallpaperBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val windowHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            // Keeps touches away from the settings that scroll below the preview
            .pointerInput(Unit) {}
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = EblanSpacing.small)
            .clearAndSetSemantics {}
            .clip(RoundedCornerShape(28.dp))
            // Makes the window transparent
            .drawBehind {
                drawRect(
                    color = Color.Black,
                    blendMode = BlendMode.Clear,
                )
            }
            .heightIn(max = minOf(MAX_PREVIEW_HEIGHT, windowHeight * MAX_PREVIEW_WINDOW_FRACTION)),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private val MAX_PREVIEW_HEIGHT = 200.dp

private const val MAX_PREVIEW_WINDOW_FRACTION = 0.35f
