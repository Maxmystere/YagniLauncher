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

import android.app.Activity
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import com.eblan.launcher.platform.widgetmanager.AndroidAppWidgetHostWrapper

internal class FakeAndroidAppWidgetHostWrapper(
    private val nextAppWidgetId: Int,
) : AndroidAppWidgetHostWrapper {
    override fun startListening() = Unit

    override fun stopListening() = Unit

    override fun allocateAppWidgetId(): Int = nextAppWidgetId

    override fun createView(
        appWidgetId: Int,
        appWidgetProviderInfo: AppWidgetProviderInfo,
    ): AppWidgetHostView = error("Not needed to drop a widget")

    override fun startAppWidgetConfigureActivityForResult(
        activity: Activity,
        appWidgetId: Int,
        intentFlags: Int,
        requestCode: Int,
        bundle: Bundle?,
    ) = Unit
}
