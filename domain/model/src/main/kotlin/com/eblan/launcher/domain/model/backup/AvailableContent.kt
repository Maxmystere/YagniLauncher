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
package com.eblan.launcher.domain.model.backup

import com.eblan.launcher.domain.model.shortcutconfig.EblanShortcutConfig
import com.eblan.launcher.domain.model.shortcutinfo.EblanShortcutInfo
import com.eblan.launcher.domain.model.widget.EblanAppWidgetProviderInfo

/** Content on this device that restored items can refer to, besides the installed applications. */
data class AvailableContent(
    val eblanShortcutInfos: List<EblanShortcutInfo>,
    val eblanShortcutConfigs: List<EblanShortcutConfig>,
    val eblanAppWidgetProviderInfos: List<EblanAppWidgetProviderInfo>,
    val aiIconsNames: Set<String>,
)
