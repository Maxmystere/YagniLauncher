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

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.userdata.BackgroundColor
import com.eblan.launcher.domain.model.userdata.TextColor
import com.eblan.launcher.ui.util.getGridItemTextColor
import com.eblan.launcher.ui.util.getGridItemTextColorFromBackgroundColor

/** Returns the text color of an item that is directly on the wallpaper. */
fun getPreviewTextColor(
    gridItemSettings: GridItemSettings,
    systemTextColor: TextColor,
    systemCustomTextColor: Int,
): Color = getGridItemTextColor(
    // Grid Item Text Colors
    gridItemTextColor = gridItemSettings.textColor,
    gridItemCustomTextColor = gridItemSettings.customTextColor,
    // System Text Colors
    systemTextColor = systemTextColor,
    systemCustomTextColor = systemCustomTextColor,
    // Background Color
    backgroundColor = gridItemSettings.backgroundColor,
    customBackgroundColor = gridItemSettings.customBackgroundColor,
)

/** Returns the text color of an item in the app drawer or in an open folder. */
@Composable
fun getPreviewTextColorOnBackground(
    backgroundColor: BackgroundColor,
    customBackgroundColor: Int,
    gridItemSettings: GridItemSettings,
    systemTextColor: TextColor,
    systemCustomTextColor: Int,
): Color = getGridItemTextColorFromBackgroundColor(
    // Container Background Color
    backgroundColor = backgroundColor,
    customBackgroundColor = customBackgroundColor,
    // Grid Item Colors
    gridItemTextColor = gridItemSettings.textColor,
    gridItemCustomTextColor = gridItemSettings.customTextColor,
    gridItemBackgroundColor = gridItemSettings.backgroundColor,
    gridItemCustomBackgroundColor = gridItemSettings.customBackgroundColor,
    // Text Color
    systemTextColor = systemTextColor,
    systemCustomTextColor = systemCustomTextColor,
    // Default Color
    defaultColor = MaterialTheme.colorScheme.onSurface,
)
