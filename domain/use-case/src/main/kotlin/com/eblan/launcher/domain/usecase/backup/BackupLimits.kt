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

import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.userdata.AppDrawerSettings
import com.eblan.launcher.domain.model.userdata.FolderSettings
import com.eblan.launcher.domain.model.userdata.HomeSettings
import com.eblan.launcher.domain.model.userdata.SearchSettings
import com.eblan.launcher.domain.model.userdata.UserData

// The ranges of the sliders in the settings. Values outside of them can make the home screen crash.
private val gridRange = 1..12
private val dockRowsRange = 1..4
private val horizontalAppDrawerGridRange = 3..12
private val folderMaxGridRange = 1..10
private val folderPreviewGridRange = 1..5
private val iconSizeRange = 24..120
private val textSizeRange = 6..32
private val paddingRange = 0..32
private val cornerRadiusRange = 0..50
private val dockPaddingRange = 0..48
private val appDrawerRowsHeightRange = 48..200
private val folderCellSizeRange = 40..160
private val folderBorderWidthRange = 0..16
private val folderPreviewItemCountRange = 2..6
private val appResultsRange = 2..20
private val resultsRange = 2..10

// The settings do not limit the pages, this is only more than anyone needs.
private val pageCountRange = 1..100
private val webSuggestionTimeoutMillisRange =
    SearchSettings.MIN_WEB_SUGGESTION_TIMEOUT_MILLIS..SearchSettings.MAX_WEB_SUGGESTION_TIMEOUT_MILLIS

/** Corrects the values that a damaged backup could break the layout with. */
internal fun UserData.withinLimits(): UserData = copy(
    homeSettings = homeSettings.withinLimits(),
    appDrawerSettings = appDrawerSettings.withinLimits(),
    folderSettings = folderSettings.withinLimits(),
    searchSettings = searchSettings.withinLimits(),
)

internal fun GridItemSettings.withinLimits(): GridItemSettings = copy(
    iconSize = iconSize.coerceIn(iconSizeRange),
    textSize = textSize.coerceIn(textSizeRange),
    padding = padding.coerceIn(paddingRange),
    cornerRadius = cornerRadius.coerceIn(cornerRadiusRange),
    iconPadding = iconPadding.coerceIn(paddingRange),
    textPadding = textPadding.coerceIn(paddingRange),
)

private fun HomeSettings.withinLimits(): HomeSettings {
    val pageCount = pageCount.coerceIn(pageCountRange)
    val dockPageCount = dockPageCount.coerceIn(pageCountRange)

    return copy(
        columns = columns.coerceIn(gridRange),
        rows = rows.coerceIn(gridRange),
        pageCount = pageCount,
        initialPage = initialPage.coerceIn(0, pageCount - 1),
        gridItemSettings = gridItemSettings.withinLimits(),
        dockColumns = dockColumns.coerceIn(gridRange),
        dockRows = dockRows.coerceIn(dockRowsRange),
        dockPageCount = dockPageCount,
        dockInitialPage = dockInitialPage.coerceIn(0, dockPageCount - 1),
        dockPadding = dockPadding.coerceIn(dockPaddingRange),
        dockTopStartCornerRadius = dockTopStartCornerRadius.coerceIn(cornerRadiusRange),
        dockTopEndCornerRadius = dockTopEndCornerRadius.coerceIn(cornerRadiusRange),
        dockBottomStartCornerRadius = dockBottomStartCornerRadius.coerceIn(cornerRadiusRange),
        dockBottomEndCornerRadius = dockBottomEndCornerRadius.coerceIn(cornerRadiusRange),
        dockGridItemSettings = dockGridItemSettings.withinLimits(),
    )
}

private fun AppDrawerSettings.withinLimits(): AppDrawerSettings = copy(
    appDrawerColumns = appDrawerColumns.coerceIn(gridRange),
    appDrawerRowsHeight = appDrawerRowsHeight.coerceIn(appDrawerRowsHeightRange),
    gridItemSettings = gridItemSettings.withinLimits(),
    horizontalAppDrawerColumns = horizontalAppDrawerColumns.coerceIn(horizontalAppDrawerGridRange),
    horizontalAppDrawerRows = horizontalAppDrawerRows.coerceIn(horizontalAppDrawerGridRange),
)

private fun FolderSettings.withinLimits(): FolderSettings = copy(
    folderCellWidth = folderCellWidth.coerceIn(folderCellSizeRange),
    folderCellHeight = folderCellHeight.coerceIn(folderCellSizeRange),
    maxFolderColumns = maxFolderColumns.coerceIn(folderMaxGridRange),
    maxFolderRows = maxFolderRows.coerceIn(folderMaxGridRange),
    folderCornerRadius = folderCornerRadius.coerceIn(cornerRadiusRange),
    borderWidth = borderWidth.coerceIn(folderBorderWidthRange),
    folderPreviewColumns = folderPreviewColumns.coerceIn(folderPreviewGridRange),
    folderPreviewRows = folderPreviewRows.coerceIn(folderPreviewGridRange),
    folderPreviewItemCount = folderPreviewItemCount.coerceIn(folderPreviewItemCountRange),
)

private fun SearchSettings.withinLimits(): SearchSettings = copy(
    maxAppResults = maxAppResults.coerceIn(appResultsRange),
    maxWebSuggestionResults = maxWebSuggestionResults.coerceIn(resultsRange),
    webSuggestionTimeoutMillis = webSuggestionTimeoutMillis.coerceIn(webSuggestionTimeoutMillisRange),
    maxPeopleResults = maxPeopleResults.coerceIn(resultsRange),
    maxFileResults = maxFileResults.coerceIn(resultsRange),
    maxAndroidSettingsResults = maxAndroidSettingsResults.coerceIn(resultsRange),
    maxSearchHistoryItems = maxSearchHistoryItems.coerceIn(resultsRange),
)
