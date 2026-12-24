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
package com.eblan.launcher.domain.model.preview

/**
 * An item that the previews in the settings show.
 *
 * @property componentName The application of this item, or `null` when it is not an application.
 * @property icon The path of the icon that the home screen shows, or `null` when there is none.
 * @property badgeIcon The path of the icon of the application that a shortcut belongs to.
 * @property isAvailable Whether the item can be opened. The home screen fades the ones that cannot.
 */
data class PreviewItem(
    val id: String,
    val componentName: String?,
    val label: String,
    val icon: String?,
    val badgeIcon: String? = null,
    val isAvailable: Boolean = true,
)
