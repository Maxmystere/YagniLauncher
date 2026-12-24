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
package com.eblan.launcher.domain.usecase.preview

import com.eblan.launcher.domain.model.getEblanAction
import com.eblan.launcher.domain.model.getGridItemSettings
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.grid.GridItems
import com.eblan.launcher.domain.model.grid.ShortcutInfoGridItem
import com.eblan.launcher.domain.model.userdata.AppDrawerSettings
import com.eblan.launcher.domain.model.userdata.AppDrawerSortBy
import com.eblan.launcher.domain.model.userdata.AppDrawerSortOrder
import com.eblan.launcher.domain.model.userdata.AppDrawerType
import com.eblan.launcher.domain.model.userdata.BackgroundColor
import com.eblan.launcher.domain.model.userdata.ColorSource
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
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.platform.IconKeyGenerator
import java.io.File

internal fun getPreviewUserData(
    iconsSettings: IconsSettings = IconsSettings(),
    gridItemSettings: GridItemSettings = getGridItemSettings(),
    dockGridItemSettings: GridItemSettings = getGridItemSettings(),
): UserData = UserData(
    homeSettings = HomeSettings(
        columns = 5,
        rows = 5,
        pageCount = 1,
        infiniteScroll = false,
        dockColumns = 5,
        dockRows = 1,
        initialPage = 0,
        wallpaperScroll = false,
        gridItemSettings = gridItemSettings,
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
        dockGridItemSettings = dockGridItemSettings,
    ),
    appDrawerSettings = AppDrawerSettings(
        appDrawerColumns = 5,
        appDrawerRowsHeight = 100,
        gridItemSettings = gridItemSettings,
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
        folderFirst = false,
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
    iconsSettings = iconsSettings,
)

/** Stores an empty icon file of the icon pack and returns its path. */
internal fun File.createIconPackFile(
    iconPackPackageName: String,
    componentName: String,
): String = File(this, "${FileManager.ICON_PACKS_DIR}/$iconPackPackageName/$componentName").apply {
    parentFile.mkdirs()
    createNewFile()
}.absolutePath

internal fun getPreviewGridItems(
    applicationInfoGridItems: List<ApplicationInfoGridItem> = emptyList(),
    shortcutInfoGridItems: List<ShortcutInfoGridItem> = emptyList(),
    folderGridItems: List<FolderGridItem> = emptyList(),
): GridItems = GridItems(
    applicationInfoGridItems = applicationInfoGridItems,
    widgetGridItems = emptyList(),
    shortcutInfoGridItems = shortcutInfoGridItems,
    shortcutConfigGridItems = emptyList(),
    folderGridItems = folderGridItems,
)

internal fun getPreviewApplicationInfoGridItem(
    componentName: String,
    associate: Associate = Associate.Grid,
    page: Int = 0,
    startColumn: Int = 0,
    startRow: Int = 0,
    icon: String? = null,
    customIcon: String? = null,
    customLabel: String? = null,
    serialNumber: Long = 0L,
    index: Int = -1,
    folderId: String? = null,
    override: Boolean = false,
    gridItemSettings: GridItemSettings = getGridItemSettings(),
): ApplicationInfoGridItem = ApplicationInfoGridItem(
    id = "id-$componentName",
    page = page,
    startColumn = startColumn,
    startRow = startRow,
    columnSpan = 1,
    rowSpan = 1,
    associate = associate,
    componentName = componentName,
    packageName = "com.example",
    icon = icon,
    label = componentName,
    override = override,
    serialNumber = serialNumber,
    customIcon = customIcon,
    customLabel = customLabel,
    gridItemSettings = gridItemSettings,
    doubleTap = getEblanAction(),
    swipeUp = getEblanAction(),
    swipeDown = getEblanAction(),
    index = index,
    folderId = folderId,
)

internal class TemporaryFileManager(private val rootDirectory: File) : FileManager {
    override suspend fun getFilesDirectory(name: String): File = File(rootDirectory, name)

    override suspend fun updateAndGetFilePath(
        directory: File,
        name: String,
        byteArray: ByteArray,
    ): String? = null

    override suspend fun deleteDirectory(directory: File): Boolean = true
}

internal class ComponentNameIconKeyGenerator : IconKeyGenerator {
    override suspend fun getActivityIconKey(serialNumber: Long, componentName: String): String = "${serialNumber}_$componentName"

    override suspend fun getShortcutIconKey(
        serialNumber: Long,
        packageName: String,
        id: String,
    ): String = "${serialNumber}_${packageName}_$id"

    override suspend fun getWidgetPreviewKey(
        serialNumber: Long,
        componentName: String,
    ): String = "${serialNumber}_$componentName"

    override suspend fun getHashedName(name: String): String = name
}
