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
package com.eblan.launcher.domain.usecase.backup

import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.model.widget.EblanAppWidgetProviderInfo
import kotlinx.serialization.json.JsonObject

/** Decodes the widgets of a backup, leaving out the ones without an id. */
internal fun decodeWidgetGridItems(
    widgetGridItems: List<JsonObject>,
    gridItemSettings: GridItemSettings,
): List<WidgetGridItem> = widgetGridItems.map { currentJsonObject ->
    backupJson.decodeOver(
        serializer = WidgetGridItem.serializer(),
        base = emptyWidgetGridItem(gridItemSettings),
        overlay = currentJsonObject,
    )
}.filter { currentWidgetGridItem ->
    currentWidgetGridItem.id.isNotEmpty()
}.distinctBy(WidgetGridItem::id).map { currentWidgetGridItem ->
    currentWidgetGridItem.copy(
        columnSpan = currentWidgetGridItem.columnSpan.coerceAtLeast(1),
        rowSpan = currentWidgetGridItem.rowSpan.coerceAtLeast(1),
        gridItemSettings = currentWidgetGridItem.gridItemSettings.withinLimits(),
    )
}

/** Takes over what the installed version of the widget provides. */
internal fun WidgetGridItem.withProviderInfo(
    eblanAppWidgetProviderInfo: EblanAppWidgetProviderInfo,
): WidgetGridItem = copy(
    packageName = eblanAppWidgetProviderInfo.packageName,
    configure = eblanAppWidgetProviderInfo.configure,
    minWidth = eblanAppWidgetProviderInfo.minWidth,
    minHeight = eblanAppWidgetProviderInfo.minHeight,
    resizeMode = eblanAppWidgetProviderInfo.resizeMode,
    minResizeWidth = eblanAppWidgetProviderInfo.minResizeWidth,
    minResizeHeight = eblanAppWidgetProviderInfo.minResizeHeight,
    maxResizeWidth = eblanAppWidgetProviderInfo.maxResizeWidth,
    maxResizeHeight = eblanAppWidgetProviderInfo.maxResizeHeight,
    targetCellHeight = eblanAppWidgetProviderInfo.targetCellHeight,
    targetCellWidth = eblanAppWidgetProviderInfo.targetCellWidth,
    preview = eblanAppWidgetProviderInfo.preview,
    icon = eblanAppWidgetProviderInfo.applicationIcon,
)

/**
 * Gives each widget the app widget id of a matching widget that is already on this device.
 *
 * Such a widget works right away and keeps its own settings. The other ones have to be set up.
 *
 * @param widgetGridItems The widgets to restore. Only private backups hold their app widget ids.
 * @param currentWidgetGridItems The widgets that are currently on the home screen.
 * @param isBound Whether the app widget id of a widget still works.
 */
internal fun reuseAppWidgetIds(
    widgetGridItems: List<WidgetGridItem>,
    currentWidgetGridItems: List<WidgetGridItem>,
    isBound: (WidgetGridItem) -> Boolean,
): List<WidgetGridItem> {
    val appWidgetIds = mutableMapOf<String, Int>()
    val reusableWidgetGridItems = currentWidgetGridItems.filter(isBound)

    fun reuse(
        candidates: List<WidgetGridItem>,
        matches: (widgetGridItem: WidgetGridItem, candidate: WidgetGridItem) -> Boolean,
    ) {
        widgetGridItems.forEach { currentWidgetGridItem ->
            if (currentWidgetGridItem.id in appWidgetIds) return@forEach

            candidates.firstOrNull { currentCandidate ->
                currentCandidate.appWidgetId !in appWidgetIds.values &&
                    currentCandidate.componentName == currentWidgetGridItem.componentName &&
                    currentCandidate.serialNumber == currentWidgetGridItem.serialNumber &&
                    matches(currentWidgetGridItem, currentCandidate)
            }?.let { currentCandidate ->
                appWidgetIds[currentWidgetGridItem.id] = currentCandidate.appWidgetId
            }
        }
    }

    // Best matches first, so that several widgets of the same kind do not swap their settings.
    reuse(candidates = widgetGridItems.filter(isBound)) { widgetGridItem, candidate ->
        widgetGridItem.id == candidate.id
    }
    reuse(candidates = reusableWidgetGridItems) { widgetGridItem, candidate ->
        widgetGridItem.id == candidate.id
    }
    reuse(candidates = reusableWidgetGridItems) { _, _ ->
        true
    }

    return widgetGridItems.map { currentWidgetGridItem ->
        currentWidgetGridItem.copy(
            appWidgetId = appWidgetIds[currentWidgetGridItem.id] ?: UNBOUND_APP_WIDGET_ID,
        )
    }
}

private fun emptyWidgetGridItem(gridItemSettings: GridItemSettings) = WidgetGridItem(
    id = "",
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    appWidgetId = UNBOUND_APP_WIDGET_ID,
    packageName = "",
    serialNumber = 0L,
    componentName = "",
    configure = null,
    minWidth = 0,
    minHeight = 0,
    resizeMode = 0,
    minResizeWidth = 0,
    minResizeHeight = 0,
    maxResizeWidth = 0,
    maxResizeHeight = 0,
    targetCellHeight = 0,
    targetCellWidth = 0,
    preview = null,
    label = null,
    icon = null,
    override = false,
    gridItemSettings = gridItemSettings,
)
