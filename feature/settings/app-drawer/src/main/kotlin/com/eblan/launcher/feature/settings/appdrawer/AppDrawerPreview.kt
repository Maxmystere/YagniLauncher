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
package com.eblan.launcher.feature.settings.appdrawer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.eblan.launcher.domain.model.preview.PreviewItem
import com.eblan.launcher.domain.model.userdata.AppDrawerSettings
import com.eblan.launcher.domain.model.userdata.AppDrawerType
import com.eblan.launcher.domain.model.userdata.HomeSettings
import com.eblan.launcher.domain.model.userdata.Theme
import com.eblan.launcher.ui.preview.GridItemPreviewRow
import com.eblan.launcher.ui.preview.getPreviewTextColorOnBackground
import com.eblan.launcher.ui.util.getBackgroundColor
import com.eblan.launcher.ui.util.produceHomeTextColorState

/** Shows applications like the app drawer does. */
@Composable
internal fun AppDrawerPreview(
    previewItems: List<PreviewItem>,
    appDrawerSettings: AppDrawerSettings,
    homeSettings: HomeSettings,
    theme: Theme,
    modifier: Modifier = Modifier,
) {
    val systemTextColor by produceHomeTextColorState(theme)

    val windowSize = LocalWindowInfo.current.containerSize

    val windowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    val cellSize = with(LocalDensity.current) {
        val pageHeight = windowSize.height - windowInsets.getTop(this) - windowInsets.getBottom(this) -
            SEARCH_BAR_HEIGHT.roundToPx()

        when (appDrawerSettings.appDrawerType) {
            AppDrawerType.Vertical -> DpSize(
                width = (windowSize.width / appDrawerSettings.appDrawerColumns).toDp(),
                height = appDrawerSettings.appDrawerRowsHeight.dp,
            )

            AppDrawerType.Horizontal -> DpSize(
                width = (windowSize.width / appDrawerSettings.horizontalAppDrawerColumns).toDp(),
                height = (pageHeight / appDrawerSettings.horizontalAppDrawerRows).toDp(),
            )
        }
    }

    GridItemPreviewRow(
        // Item Data
        previewItems = previewItems,
        gridItemSettings = appDrawerSettings.gridItemSettings,
        // Appearance
        textColor = getPreviewTextColorOnBackground(
            backgroundColor = appDrawerSettings.backgroundColor,
            customBackgroundColor = appDrawerSettings.customBackgroundColor,
            gridItemSettings = appDrawerSettings.gridItemSettings,
            systemTextColor = systemTextColor,
            systemCustomTextColor = homeSettings.gridItemSettings.customTextColor,
        ),
        cellSize = cellSize,
        // Layout
        modifier = modifier
            .fillMaxWidth()
            .background(
                getBackgroundColor(
                    backgroundColor = appDrawerSettings.backgroundColor,
                    customBackgroundColor = appDrawerSettings.customBackgroundColor,
                    defaultColor = MaterialTheme.colorScheme.surface,
                ),
            ),
    )
}

/** About the height of the search bar and the space around it. */
private val SEARCH_BAR_HEIGHT = 80.dp
