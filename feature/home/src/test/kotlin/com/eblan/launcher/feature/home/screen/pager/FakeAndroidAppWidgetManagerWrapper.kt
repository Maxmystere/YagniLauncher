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
package com.eblan.launcher.feature.home.screen.pager

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.UserHandle
import com.eblan.launcher.platform.widgetmanager.AndroidAppWidgetManagerWrapper

internal class FakeAndroidAppWidgetManagerWrapper : AndroidAppWidgetManagerWrapper {
    /** The width and height in dp that each widget was told. */
    val appWidgetSizes = mutableMapOf<Int, Pair<Int, Int>>()

    override fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? = null

    override fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        provider: ComponentName?,
    ): Boolean = true

    override fun bindAppWidgetIdIfAllowed(
        appWidgetId: Int,
        userHandle: UserHandle,
        provider: ComponentName?,
    ): Boolean = true

    override fun isAppWidgetSizeOutdated(appWidgetId: Int): Boolean = appWidgetId !in appWidgetSizes

    override fun updateAppWidgetSize(
        appWidgetId: Int,
        width: Int,
        height: Int,
    ) {
        appWidgetSizes[appWidgetId] = width to height
    }

    override suspend fun loadPreviewImageByteArray(
        appWidgetProviderInfo: AppWidgetProviderInfo,
        density: Int,
    ): ByteArray? = null
}
