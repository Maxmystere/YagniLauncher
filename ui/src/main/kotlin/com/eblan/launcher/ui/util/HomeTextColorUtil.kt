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
package com.eblan.launcher.ui.util

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import com.eblan.launcher.domain.model.userdata.TextColor
import com.eblan.launcher.domain.model.userdata.Theme
import com.eblan.launcher.ui.local.LocalWallpaperManager

/** Provides the text color that is readable on the wallpaper. */
@Composable
fun produceHomeTextColorState(
    theme: Theme,
): State<TextColor> {
    val wallpaperManager = LocalWallpaperManager.current
    val isSystemDarkTheme = isSystemInDarkTheme()

    return produceState(
        TextColor.System,
        theme,
        wallpaperManager,
        isSystemDarkTheme,
    ) {
        wallpaperManager.getColorsChanged().collect { colorHints ->
            value = if (colorHints != null) {
                if (colorHints and wallpaperManager.hintSupportsDarkText != 0) {
                    TextColor.Dark
                } else {
                    TextColor.Light
                }
            } else {
                when (theme) {
                    Theme.Light -> TextColor.Light

                    Theme.Dark -> TextColor.Dark

                    Theme.System,
                    Theme.Wallpaper,
                    -> if (isSystemDarkTheme) TextColor.Dark else TextColor.Light
                }
            }
        }
    }
}
