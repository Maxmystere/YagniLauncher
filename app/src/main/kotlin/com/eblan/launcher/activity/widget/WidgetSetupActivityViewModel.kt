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
package com.eblan.launcher.activity.widget

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.repository.WidgetGridItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Keeps track of which restored widgets the user was already asked about. */
@HiltViewModel
internal class WidgetSetupActivityViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val widgetGridItemRepository: WidgetGridItemRepository,
) : ViewModel() {
    /** The app widget id that is being set up, or [UNBOUND_APP_WIDGET_ID]. */
    var appWidgetId: Int
        get() = savedStateHandle[APP_WIDGET_ID_KEY] ?: UNBOUND_APP_WIDGET_ID
        set(value) {
            savedStateHandle[APP_WIDGET_ID_KEY] = value
        }

    /** Returns [appWidgetId] and resets it, so that the caller alone decides whether to keep the widget. */
    fun takeAppWidgetId(): Int = appWidgetId.also {
        appWidgetId = UNBOUND_APP_WIDGET_ID
    }

    private var askedGridItemIds: ArrayList<String>
        get() = savedStateHandle[ASKED_GRID_ITEM_IDS_KEY] ?: arrayListOf()
        set(value) {
            savedStateHandle[ASKED_GRID_ITEM_IDS_KEY] = value
        }

    /** Returns the next widget to set up. Each one is returned only once, even if the user declines it. */
    suspend fun nextWidgetGridItem(): WidgetGridItem? {
        val requestedGridItemId = savedStateHandle.get<String>(EXTRA_GRID_ITEM_ID)
        val widgetGridItem = widgetGridItemRepository.getWidgetGridItems().firstOrNull { currentWidgetGridItem ->
            currentWidgetGridItem.appWidgetId == UNBOUND_APP_WIDGET_ID &&
                currentWidgetGridItem.id !in askedGridItemIds &&
                (requestedGridItemId == null || currentWidgetGridItem.id == requestedGridItemId)
        }

        if (widgetGridItem != null) {
            askedGridItemIds = ArrayList(askedGridItemIds + widgetGridItem.id)
        }

        return widgetGridItem
    }

    /**
     * Makes the current widget use [appWidgetId].
     *
     * @return `false` if the widget was removed or set up in the meantime.
     */
    suspend fun saveAppWidgetId(appWidgetId: Int): Boolean {
        val gridItemId = askedGridItemIds.lastOrNull()
        val widgetGridItem = widgetGridItemRepository.getWidgetGridItems().find { currentWidgetGridItem ->
            currentWidgetGridItem.id == gridItemId && currentWidgetGridItem.appWidgetId == UNBOUND_APP_WIDGET_ID
        } ?: return false

        widgetGridItemRepository.updateWidgetGridItem(widgetGridItem.copy(appWidgetId = appWidgetId))

        return true
    }

    companion object {
        const val EXTRA_GRID_ITEM_ID = "gridItemId"

        private const val APP_WIDGET_ID_KEY = "appWidgetId"

        private const val ASKED_GRID_ITEM_IDS_KEY = "askedGridItemIds"
    }
}
