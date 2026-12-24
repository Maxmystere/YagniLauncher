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
package com.eblan.launcher.domain.platform

interface AppWidgetHostWrapper {
    fun deleteAppWidgetId(appWidgetId: Int)

    /** Returns whether [appWidgetId] still belongs to the widget with [componentName]. */
    fun isAppWidgetIdBound(
        appWidgetId: Int,
        componentName: String,
    ): Boolean

    /** Makes the home screen tell the widget its size again the next time it is shown. */
    fun markAppWidgetSizeOutdated(appWidgetId: Int)
}
