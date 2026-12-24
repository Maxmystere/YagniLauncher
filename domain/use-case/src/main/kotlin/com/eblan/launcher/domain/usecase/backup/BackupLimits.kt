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
    // The layout is divided by these counts, so they must not be zero.
    val pageCount = pageCount.coerceAtLeast(1)
    val dockPageCount = dockPageCount.coerceAtLeast(1)

    return copy(
        columns = columns.coerceAtLeast(1),
        rows = rows.coerceAtLeast(1),
        pageCount = pageCount,
        initialPage = initialPage.coerceIn(0, pageCount - 1),
        gridItemSettings = gridItemSettings.withinLimits(),
        dockColumns = dockColumns.coerceAtLeast(1),
        dockRows = dockRows.coerceAtLeast(1),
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
    appDrawerColumns = appDrawerColumns.coerceAtLeast(1),
    appDrawerRowsHeight = appDrawerRowsHeight.coerceIn(appDrawerRowsHeightRange),
    gridItemSettings = gridItemSettings.withinLimits(),
    horizontalAppDrawerColumns = horizontalAppDrawerColumns.coerceAtLeast(1),
    horizontalAppDrawerRows = horizontalAppDrawerRows.coerceAtLeast(1),
)

private fun FolderSettings.withinLimits(): FolderSettings = copy(
    folderCellWidth = folderCellWidth.coerceIn(folderCellSizeRange),
    folderCellHeight = folderCellHeight.coerceIn(folderCellSizeRange),
    maxFolderColumns = maxFolderColumns.coerceAtLeast(1),
    maxFolderRows = maxFolderRows.coerceAtLeast(1),
    folderCornerRadius = folderCornerRadius.coerceIn(cornerRadiusRange),
    borderWidth = borderWidth.coerceIn(folderBorderWidthRange),
    folderPreviewColumns = folderPreviewColumns.coerceAtLeast(1),
    folderPreviewRows = folderPreviewRows.coerceAtLeast(1),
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
