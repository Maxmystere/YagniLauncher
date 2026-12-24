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

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eblan.launcher.domain.grid.getDockHeight
import com.eblan.launcher.domain.grid.getPageIndicatorHeight
import com.eblan.launcher.domain.model.userdata.HomeSettings

/**
 * The size of a single cell on the home screen.
 *
 * @property dock The size in the dock, which is empty when the dock is disabled.
 */
data class HomeCellSizes(
    val grid: DpSize,
    val dock: DpSize,
)

/** Calculates the size of the cells on the home screen for the current window. */
@Composable
fun getHomeCellSizes(homeSettings: HomeSettings): HomeCellSizes {
    val density = LocalDensity.current

    val layoutDirection = LocalLayoutDirection.current

    val windowSize = LocalWindowInfo.current.containerSize

    val windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    return with(density) {
        val width = windowSize.width - windowInsets.getLeft(density, layoutDirection) -
            windowInsets.getRight(density, layoutDirection)

        val height = windowSize.height - windowInsets.getTop(density) - windowInsets.getBottom(density) -
            getPageIndicatorHeight(homeSettings.pageIndicatorType).dp.roundToPx()

        val dockHeight = getDockHeight(
            enableDock = homeSettings.enableDock,
            rows = homeSettings.rows,
            dockRows = homeSettings.dockRows,
            availableHeight = height,
        )

        HomeCellSizes(
            grid = DpSize(
                width = (width / homeSettings.columns).toDp(),
                height = ((height - dockHeight) / homeSettings.rows).toDp(),
            ),
            dock = DpSize(
                width = (width / homeSettings.dockColumns).toDp(),
                height = (dockHeight / homeSettings.dockRows).toDp(),
            ),
        )
    }
}
