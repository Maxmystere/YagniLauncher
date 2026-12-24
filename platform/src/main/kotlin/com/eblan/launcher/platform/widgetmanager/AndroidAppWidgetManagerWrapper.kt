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
package com.eblan.launcher.platform.widgetmanager

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.UserHandle

interface AndroidAppWidgetManagerWrapper {
    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo?

    fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        provider: ComponentName?,
    ): Boolean

    fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        userHandle: UserHandle,
        provider: ComponentName?,
    ): Boolean

    /** Returns whether the widget does not know its size yet, or was marked to be told again. */
    fun isAppWidgetSizeOutdated(appWidgetId: Int): Boolean

    /**
     * Tells the widget how much space its content has.
     *
     * [width] and [height] are the size in dp that the widget is shown with, including the padding that
     * Android adds around the content.
     */
    fun updateAppWidgetSize(
        appWidgetId: Int,
        width: Int,
        height: Int,
    )

    suspend fun loadPreviewImageByteArray(
        appWidgetProviderInfo: AppWidgetProviderInfo,
        density: Int = 0,
    ): ByteArray?
}
