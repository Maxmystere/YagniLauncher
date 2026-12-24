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

import com.eblan.launcher.domain.model.application.EblanApplicationInfo
import com.eblan.launcher.domain.model.application.EblanApplicationInfoTag
import com.eblan.launcher.domain.model.application.EblanApplicationInfoTagCrossRef
import com.eblan.launcher.domain.model.backup.LauncherData
import com.eblan.launcher.domain.model.folder.FolderEblanApplicationInfo
import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.GridItems
import com.eblan.launcher.domain.model.grid.ShortcutConfigGridItem
import com.eblan.launcher.domain.model.grid.ShortcutInfoGridItem
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.model.userdata.AiIconsSettings
import com.eblan.launcher.domain.model.userdata.AiOrganizerSettings
import com.eblan.launcher.domain.model.userdata.AppDrawerSettings
import com.eblan.launcher.domain.model.userdata.AppDrawerSortBy
import com.eblan.launcher.domain.model.userdata.AppDrawerSortOrder
import com.eblan.launcher.domain.model.userdata.AppDrawerType
import com.eblan.launcher.domain.model.userdata.BackgroundColor
import com.eblan.launcher.domain.model.userdata.ColorSource
import com.eblan.launcher.domain.model.userdata.EblanAction
import com.eblan.launcher.domain.model.userdata.EblanActionType
import com.eblan.launcher.domain.model.userdata.ExperimentalSettings
import com.eblan.launcher.domain.model.userdata.FolderSettings
import com.eblan.launcher.domain.model.userdata.GeneralSettings
import com.eblan.launcher.domain.model.userdata.GestureSettings
import com.eblan.launcher.domain.model.userdata.HomeSettings
import com.eblan.launcher.domain.model.userdata.IconsSettings
import com.eblan.launcher.domain.model.userdata.PageIndicatorType
import com.eblan.launcher.domain.model.userdata.PagerTransitionEffect
import com.eblan.launcher.domain.model.userdata.ScreenOrientation
import com.eblan.launcher.domain.model.userdata.SearchBarPosition
import com.eblan.launcher.domain.model.userdata.SearchSettings
import com.eblan.launcher.domain.model.userdata.Theme
import com.eblan.launcher.domain.model.userdata.UserData
import com.eblan.launcher.domain.model.userdata.WebSearchProviderType
import java.io.File

internal const val CAMERA = "com.camera/.Main"
internal const val MAPS = "com.maps/.Main"
internal const val MAIL = "com.mail/.Main"

/** A setup that uses every kind of customization, with its icons stored in [iconsDirectory]. */
internal fun customizedLauncherData(iconsDirectory: File): LauncherData {
    fun icon(name: String): String = File(iconsDirectory, name).apply {
        parentFile.mkdirs()
        writeText("content of $name")
    }.absolutePath

    return LauncherData(
        userData = defaultUserData().let { currentUserData ->
            currentUserData.copy(
                homeSettings = currentUserData.homeSettings.copy(
                    columns = 6,
                    pageCount = 3,
                    initialPage = 1,
                    dockGridItemSettings = getGridItemSettings().copy(iconSize = 60),
                ),
                gestureSettings = currentUserData.gestureSettings.copy(
                    swipeDown = EblanAction(
                        eblanActionType = EblanActionType.OpenNotificationPanelByReflection,
                        serialNumber = 0L,
                        componentName = "",
                    ),
                ),
                aiOrganizerSettings = AiOrganizerSettings(
                    baseUrl = "https://ai.example",
                    model = "model",
                    apiKey = "organizer-secret",
                ),
                iconsSettings = IconsSettings(
                    iconTint = true,
                    aiIconsSettings = AiIconsSettings(
                        baseUrl = "https://icons.example",
                        apiKey = "icons-secret",
                    ),
                ),
            )
        },
        gridItems = GridItems(
            applicationInfoGridItems = listOf(
                applicationInfoGridItem(id = "camera", componentName = CAMERA).copy(
                    icon = icon("icons/$CAMERA".replace("/.", ".")),
                    customIcon = icon("custom/camera"),
                    customLabel = "Photos",
                ),
                applicationInfoGridItem(id = "maps", componentName = MAPS).copy(
                    index = 0,
                    folderId = "inner",
                ),
            ),
            widgetGridItems = listOf(
                widgetGridItem(id = "clock", appWidgetId = 7).copy(startRow = 3),
            ),
            shortcutInfoGridItems = listOf(
                shortcutInfoGridItem(id = "shortcut").copy(
                    startColumn = 2,
                    icon = icon("shortcuts/compose"),
                ),
            ),
            shortcutConfigGridItems = listOf(
                shortcutConfigGridItem(id = "config").copy(
                    startColumn = 3,
                    activityIcon = icon("shortcuts/activity"),
                    shortcutIntentIcon = icon("shortcuts/intent"),
                ),
            ),
            // The child comes first, although it can only be stored after its parent.
            folderGridItems = listOf(
                folderGridItem(id = "inner").copy(folderId = "outer", index = 0),
                folderGridItem(id = "outer").copy(
                    startColumn = 1,
                    icon = icon("custom/folder"),
                ),
            ),
        ),
        eblanApplicationInfos = listOf(
            eblanApplicationInfo(CAMERA).copy(
                customIcon = icon("custom/drawer-camera"),
                customLabel = "Drawer camera",
            ),
            eblanApplicationInfo(MAPS).copy(folderIndex = 2, folderId = "drawer-inner"),
            eblanApplicationInfo(MAIL).copy(isHidden = true),
        ),
        folderEblanApplicationInfos = listOf(
            FolderEblanApplicationInfo(
                id = "drawer-inner",
                icon = null,
                label = "Inner",
                index = 0,
                folderIndex = 1,
                folderId = "drawer-outer",
            ),
            FolderEblanApplicationInfo(
                id = "drawer-outer",
                icon = icon("custom/drawer-folder"),
                label = "Outer",
                index = 4,
                folderIndex = -1,
                folderId = null,
            ),
        ),
        eblanApplicationInfoTags = listOf(
            EblanApplicationInfoTag(id = 12L, name = "Work", index = 0),
            EblanApplicationInfoTag(id = 30L, name = "Travel", index = 1),
        ),
        eblanApplicationInfoTagCrossRefs = listOf(
            EblanApplicationInfoTagCrossRef(componentName = MAIL, serialNumber = 0L, id = 12L),
            EblanApplicationInfoTagCrossRef(componentName = MAPS, serialNumber = 0L, id = 30L),
        ),
    )
}

/** A setup without customizations and with the given installed applications. */
internal fun freshLauncherData(vararg componentNames: String): LauncherData = LauncherData(
    userData = defaultUserData(),
    gridItems = GridItems(
        applicationInfoGridItems = emptyList(),
        widgetGridItems = emptyList(),
        shortcutInfoGridItems = emptyList(),
        shortcutConfigGridItems = emptyList(),
        folderGridItems = emptyList(),
    ),
    eblanApplicationInfos = componentNames.map(::eblanApplicationInfo),
    folderEblanApplicationInfos = emptyList(),
    eblanApplicationInfoTags = emptyList(),
    eblanApplicationInfoTagCrossRefs = emptyList(),
)

internal fun eblanApplicationInfo(componentName: String) = EblanApplicationInfo(
    componentName = componentName,
    serialNumber = 0L,
    packageName = componentName.substringBefore("/"),
    icon = null,
    label = componentName.substringBefore("/"),
    customIcon = null,
    customLabel = null,
    isHidden = false,
    firstInstallTime = 0L,
    lastUpdateTime = 0L,
    flags = 0,
    folderIndex = -1,
    folderId = null,
)

internal fun applicationInfoGridItem(
    id: String,
    componentName: String,
) = ApplicationInfoGridItem(
    id = id,
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    componentName = componentName,
    packageName = componentName.substringBefore("/"),
    icon = null,
    label = componentName.substringBefore("/"),
    override = true,
    serialNumber = 0L,
    customIcon = null,
    customLabel = null,
    gridItemSettings = getGridItemSettings(),
    doubleTap = getEblanAction(),
    swipeUp = getEblanAction(),
    swipeDown = getEblanAction(),
    index = -1,
    folderId = null,
)

internal fun widgetGridItem(
    id: String,
    appWidgetId: Int,
) = WidgetGridItem(
    id = id,
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 2,
    rowSpan = 1,
    associate = Associate.Grid,
    appWidgetId = appWidgetId,
    packageName = "com.clock",
    serialNumber = 0L,
    componentName = "com.clock/.Widget",
    configure = null,
    minWidth = 0,
    minHeight = 0,
    resizeMode = 0,
    minResizeWidth = 0,
    minResizeHeight = 0,
    maxResizeWidth = 0,
    maxResizeHeight = 0,
    targetCellHeight = 1,
    targetCellWidth = 2,
    preview = null,
    label = "Clock",
    icon = null,
    override = false,
    gridItemSettings = getGridItemSettings(),
)

internal fun shortcutInfoGridItem(id: String) = ShortcutInfoGridItem(
    id = id,
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    shortcutId = "compose",
    packageName = "com.mail",
    shortLabel = "Compose",
    longLabel = "Compose a mail",
    icon = null,
    override = false,
    serialNumber = 0L,
    isEnabled = true,
    eblanApplicationInfoIcon = null,
    customIcon = null,
    customShortLabel = null,
    gridItemSettings = getGridItemSettings(),
    doubleTap = getEblanAction(),
    swipeUp = getEblanAction(),
    swipeDown = getEblanAction(),
    index = -1,
    folderId = null,
)

internal fun shortcutConfigGridItem(id: String) = ShortcutConfigGridItem(
    id = id,
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    componentName = "com.maps/.Directions",
    packageName = "com.maps",
    activityIcon = null,
    activityLabel = "Directions",
    applicationIcon = null,
    applicationLabel = "Maps",
    override = false,
    serialNumber = 0L,
    shortcutIntentName = "Way home",
    shortcutIntentIcon = null,
    shortcutIntentUri = "intent:#Intent;end",
    customIcon = null,
    customLabel = null,
    gridItemSettings = getGridItemSettings(),
    doubleTap = getEblanAction(),
    swipeUp = getEblanAction(),
    swipeDown = getEblanAction(),
    index = -1,
    folderId = null,
)

internal fun folderGridItem(id: String) = FolderGridItem(
    id = id,
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    label = id,
    override = false,
    icon = null,
    gridItemSettings = getGridItemSettings(),
    doubleTap = getEblanAction(),
    swipeUp = getEblanAction(),
    swipeDown = getEblanAction(),
    index = -1,
    folderId = null,
)

internal fun defaultUserData(): UserData = UserData(
    homeSettings = HomeSettings(
        columns = 5,
        rows = 5,
        pageCount = 1,
        infiniteScroll = false,
        dockColumns = 5,
        dockRows = 1,
        initialPage = 0,
        wallpaperScroll = false,
        gridItemSettings = getGridItemSettings(),
        screenOrientation = ScreenOrientation.System,
        dockPageCount = 1,
        dockInfiniteScroll = false,
        dockInitialPage = 0,
        addNewAppsToHomeScreen = false,
        pageIndicatorType = PageIndicatorType.Dots,
        dockBackgroundColor = BackgroundColor.System,
        dockCustomBackgroundColor = 0,
        dockPadding = 0,
        dockTopStartCornerRadius = 0,
        dockTopEndCornerRadius = 0,
        dockBottomStartCornerRadius = 0,
        dockBottomEndCornerRadius = 0,
        addDockBottomPadding = false,
        pagerTransitionEffect = PagerTransitionEffect.None,
        showStatusBar = true,
        showNavigationBar = true,
        enableDock = true,
        dockGridItemSettings = getGridItemSettings(),
    ),
    appDrawerSettings = AppDrawerSettings(
        appDrawerColumns = 5,
        appDrawerRowsHeight = 100,
        gridItemSettings = getGridItemSettings(),
        backgroundColor = BackgroundColor.System,
        customBackgroundColor = 0,
        appDrawerType = AppDrawerType.Vertical,
        horizontalAppDrawerColumns = 5,
        horizontalAppDrawerRows = 5,
        excludeTaggedApps = false,
        showKeyboard = false,
        fuzzySearch = false,
        blurBehind = false,
        searchBarPosition = SearchBarPosition.Top,
        appDrawerSortBy = AppDrawerSortBy.Name,
        appDrawerSortOrder = AppDrawerSortOrder.Ascending,
        folderFirst = true,
    ),
    gestureSettings = GestureSettings(
        doubleTap = getEblanAction(),
        swipeUp = getEblanAction(),
        swipeDown = getEblanAction(),
    ),
    generalSettings = GeneralSettings(
        theme = Theme.System,
        systemBarsTheme = Theme.System,
        colorSource = ColorSource.None,
        customSeedColor = 0,
    ),
    experimentalSettings = ExperimentalSettings(
        syncData = false,
        firstLaunch = false,
        lockMovement = false,
        animations = false,
        cleanCache = false,
    ),
    folderSettings = FolderSettings(
        folderCellWidth = 64,
        folderCellHeight = 96,
        maxFolderColumns = 5,
        maxFolderRows = 4,
        folderCornerRadius = 5,
        folderBackgroundColor = BackgroundColor.System,
        customFolderBackgroundColor = 0,
        folderBorderColor = BackgroundColor.System,
        customFolderBorderColor = 0,
        borderWidth = 0,
    ),
    searchSettings = SearchSettings(
        enableAppsAndShortcuts = true,
        enableShortcuts = true,
        maxAppResults = 10,
        quickLaunchOnEnter = true,
        enableWebSuggestions = false,
        webSearchProviderType = WebSearchProviderType.DuckDuckGo,
        customWebSearchName = "",
        customWebSearchUrl = "",
        customWebSuggestionsUrl = "",
        maxWebSuggestionResults = 5,
        webSuggestionTimeoutMillis = 1500,
        enablePeople = false,
        maxPeopleResults = 5,
        enableFiles = false,
        maxFileResults = 5,
        enableAndroidSettings = true,
        maxAndroidSettingsResults = 5,
        enableRecentApps = true,
        enableSearchHistory = true,
        maxSearchHistoryItems = 5,
    ),
)
