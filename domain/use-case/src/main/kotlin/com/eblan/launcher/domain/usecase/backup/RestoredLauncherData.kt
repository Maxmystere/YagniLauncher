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

import com.eblan.launcher.domain.grid.isGridItemSpanWithinBounds
import com.eblan.launcher.domain.grid.rectanglesOverlap
import com.eblan.launcher.domain.model.application.EblanApplicationInfo
import com.eblan.launcher.domain.model.application.EblanApplicationInfoTag
import com.eblan.launcher.domain.model.application.EblanApplicationInfoTagCrossRef
import com.eblan.launcher.domain.model.backup.AvailableContent
import com.eblan.launcher.domain.model.backup.ImportBackupSummary
import com.eblan.launcher.domain.model.backup.LauncherData
import com.eblan.launcher.domain.model.folder.FolderEblanApplicationInfo
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.Associate
import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemSettings
import com.eblan.launcher.domain.model.grid.GridItems
import com.eblan.launcher.domain.model.grid.ShortcutConfigGridItem
import com.eblan.launcher.domain.model.grid.ShortcutInfoGridItem
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.model.userdata.HomeSettings
import com.eblan.launcher.domain.model.userdata.IconSource
import com.eblan.launcher.domain.model.userdata.UserData
import com.eblan.launcher.domain.model.widget.EblanAppWidgetProviderInfo
import com.eblan.launcher.domain.usecase.util.PERSONAL_USER_SERIAL_NUMBER
import com.eblan.launcher.domain.usecase.util.asGridItem
import com.eblan.launcher.domain.usecase.util.emptyEblanAction
import com.eblan.launcher.domain.usecase.util.isTopLevel
import com.eblan.launcher.domain.usecase.util.toGridItems

internal data class RestoredLauncherData(
    val launcherData: LauncherData,
    val summary: ImportBackupSummary,
)

private data class ApplicationKey(
    val componentName: String,
    val serialNumber: Long,
)

private data class PackageKey(
    val packageName: String,
    val serialNumber: Long,
)

/**
 * Builds the setup that results from restoring [backup] over [current].
 *
 * Items whose application, shortcut, or widget is not on this device are left out.
 *
 * @param isWidgetBound Whether the app widget id of a widget still works on this device.
 * @param restoreApiKeys Whether to use the API keys of [backup] instead of the current ones.
 * @param iconPaths The path of each restored icon by archive entry name.
 */
internal fun restoreLauncherData(
    backup: Backup,
    current: LauncherData,
    availableContent: AvailableContent,
    iconPaths: Map<String, String>,
    restoreApiKeys: Boolean,
    isWidgetBound: (WidgetGridItem) -> Boolean,
): RestoredLauncherData {
    val installedApplications = current.eblanApplicationInfos.associateBy { currentEblanApplicationInfo ->
        ApplicationKey(
            componentName = currentEblanApplicationInfo.componentName,
            serialNumber = currentEblanApplicationInfo.serialNumber,
        )
    }
    val applicationIcons = current.eblanApplicationInfos.associate { currentEblanApplicationInfo ->
        PackageKey(
            packageName = currentEblanApplicationInfo.packageName,
            serialNumber = currentEblanApplicationInfo.serialNumber,
        ) to currentEblanApplicationInfo.icon
    }
    val skippedApplications = mutableListOf<String>()
    val skippedShortcuts = mutableListOf<String>()

    val restoredUserData = restoreUserData(
        backup = backup,
        currentUserData = current.userData,
    ).let { currentUserData ->
        if (restoreApiKeys) {
            currentUserData
        } else {
            currentUserData.withApiKeysOf(current.userData)
        }
    }
    val userData = restoredUserData.withAvailableIconSource(
        // Icon packs are only supported for the personal user.
        installedPackageNames = current.eblanApplicationInfos
            .filter { currentEblanApplicationInfo ->
                currentEblanApplicationInfo.serialNumber == PERSONAL_USER_SERIAL_NUMBER
            }
            .mapTo(hashSetOf()) { currentEblanApplicationInfo ->
                currentEblanApplicationInfo.packageName
            },
        aiIconsNames = availableContent.aiIconsNames,
    )
    val gridItemSettings = userData.homeSettings.gridItemSettings

    val folderGridItems = backup.folderGridItems.map { currentJsonObject ->
        backupJson.decodeOver(
            serializer = FolderGridItem.serializer(),
            base = emptyFolderGridItem(gridItemSettings),
            overlay = currentJsonObject,
        )
    }.parentsFirst(
        id = FolderGridItem::id,
        parentId = FolderGridItem::folderId,
    ).map { currentFolderGridItem ->
        currentFolderGridItem.copy(icon = iconPaths[currentFolderGridItem.icon])
    }
    val folderGridItemIds = folderGridItems.mapTo(hashSetOf<String?>(null)) { currentFolderGridItem ->
        currentFolderGridItem.id
    }

    val applicationInfoGridItems = backup.applicationInfoGridItems.map { currentJsonObject ->
        backupJson.decodeOver(
            serializer = ApplicationInfoGridItem.serializer(),
            base = emptyApplicationInfoGridItem(gridItemSettings),
            overlay = currentJsonObject,
        )
    }.filter { currentApplicationInfoGridItem ->
        currentApplicationInfoGridItem.id.isNotEmpty() && currentApplicationInfoGridItem.folderId in folderGridItemIds
    }.distinctBy(ApplicationInfoGridItem::id).mapNotNull { currentApplicationInfoGridItem ->
        val eblanApplicationInfo = installedApplications[
            ApplicationKey(
                componentName = currentApplicationInfoGridItem.componentName,
                serialNumber = currentApplicationInfoGridItem.serialNumber,
            ),
        ]

        if (eblanApplicationInfo == null) {
            skippedApplications.add(
                currentApplicationInfoGridItem.customLabel ?: currentApplicationInfoGridItem.label,
            )
            null
        } else {
            currentApplicationInfoGridItem.copy(
                icon = eblanApplicationInfo.icon,
                customIcon = iconPaths[currentApplicationInfoGridItem.customIcon],
            )
        }
    }

    val shortcutInfoGridItems = backup.shortcutInfoGridItems.map { currentJsonObject ->
        backupJson.decodeOver(
            serializer = ShortcutInfoGridItem.serializer(),
            base = emptyShortcutInfoGridItem(gridItemSettings),
            overlay = currentJsonObject,
        )
    }.filter { currentShortcutInfoGridItem ->
        currentShortcutInfoGridItem.id.isNotEmpty() && currentShortcutInfoGridItem.folderId in folderGridItemIds
    }.distinctBy(ShortcutInfoGridItem::id).mapNotNull { currentShortcutInfoGridItem ->
        val packageKey = PackageKey(
            packageName = currentShortcutInfoGridItem.packageName,
            serialNumber = currentShortcutInfoGridItem.serialNumber,
        )

        if (packageKey in applicationIcons && availableContent.hasShortcut(currentShortcutInfoGridItem)) {
            currentShortcutInfoGridItem.copy(
                icon = iconPaths[currentShortcutInfoGridItem.icon],
                eblanApplicationInfoIcon = applicationIcons[packageKey],
                customIcon = iconPaths[currentShortcutInfoGridItem.customIcon],
            )
        } else {
            skippedShortcuts.add(
                currentShortcutInfoGridItem.customShortLabel ?: currentShortcutInfoGridItem.shortLabel,
            )
            null
        }
    }

    val shortcutConfigGridItems = backup.shortcutConfigGridItems.map { currentJsonObject ->
        backupJson.decodeOver(
            serializer = ShortcutConfigGridItem.serializer(),
            base = emptyShortcutConfigGridItem(gridItemSettings),
            overlay = currentJsonObject,
        )
    }.filter { currentShortcutConfigGridItem ->
        currentShortcutConfigGridItem.id.isNotEmpty() && currentShortcutConfigGridItem.folderId in folderGridItemIds
    }.distinctBy(ShortcutConfigGridItem::id).mapNotNull { currentShortcutConfigGridItem ->
        val isAvailable = availableContent.eblanShortcutConfigs.any { currentEblanShortcutConfig ->
            currentEblanShortcutConfig.serialNumber == currentShortcutConfigGridItem.serialNumber &&
                currentEblanShortcutConfig.componentName == currentShortcutConfigGridItem.componentName
        }

        if (isAvailable) {
            currentShortcutConfigGridItem.copy(
                activityIcon = iconPaths[currentShortcutConfigGridItem.activityIcon],
                applicationIcon = applicationIcons[
                    PackageKey(
                        packageName = currentShortcutConfigGridItem.packageName,
                        serialNumber = currentShortcutConfigGridItem.serialNumber,
                    ),
                ],
                shortcutIntentIcon = iconPaths[currentShortcutConfigGridItem.shortcutIntentIcon],
                customIcon = iconPaths[currentShortcutConfigGridItem.customIcon],
            )
        } else {
            skippedShortcuts.add(
                currentShortcutConfigGridItem.customLabel
                    ?: currentShortcutConfigGridItem.shortcutIntentName
                    ?: currentShortcutConfigGridItem.activityLabel
                    ?: currentShortcutConfigGridItem.packageName,
            )
            null
        }
    }

    val gridItemsWithoutWidgets = GridItems(
        applicationInfoGridItems = applicationInfoGridItems,
        widgetGridItems = emptyList(),
        shortcutInfoGridItems = shortcutInfoGridItems,
        shortcutConfigGridItems = shortcutConfigGridItems,
        folderGridItems = folderGridItems,
    )
    val topLevelGridItems = gridItemsWithoutWidgets.toGridItems().filter { currentGridItem ->
        currentGridItem.isTopLevel()
    }
    val restoredWidgets = restoreWidgets(
        backup = backup,
        currentWidgetGridItems = current.gridItems.widgetGridItems,
        eblanAppWidgetProviderInfos = availableContent.eblanAppWidgetProviderInfos,
        homeSettings = userData.homeSettings,
        gridItems = topLevelGridItems,
        isWidgetBound = isWidgetBound,
    )

    val folderEblanApplicationInfos = backup.applicationFolders.parentsFirst(
        id = ApplicationFolderBackup::id,
        parentId = ApplicationFolderBackup::folderId,
    ).map { currentApplicationFolderBackup ->
        FolderEblanApplicationInfo(
            id = currentApplicationFolderBackup.id,
            icon = iconPaths[currentApplicationFolderBackup.icon],
            label = currentApplicationFolderBackup.label,
            index = currentApplicationFolderBackup.index,
            folderIndex = currentApplicationFolderBackup.folderIndex,
            folderId = currentApplicationFolderBackup.folderId,
        )
    }

    // Synthetic ids that only link the tags to their applications until they are stored.
    val tagBackupsById = backup.tags.withIndex().associate { (index, currentTagBackup) ->
        index + 1L to currentTagBackup
    }

    return RestoredLauncherData(
        launcherData = LauncherData(
            userData = userData,
            gridItems = gridItemsWithoutWidgets.copy(widgetGridItems = restoredWidgets.widgetGridItems),
            eblanApplicationInfos = restoreEblanApplicationInfos(
                backup = backup,
                eblanApplicationInfos = current.eblanApplicationInfos,
                folderEblanApplicationInfos = folderEblanApplicationInfos,
                iconPaths = iconPaths,
            ),
            folderEblanApplicationInfos = folderEblanApplicationInfos,
            eblanApplicationInfoTags = tagBackupsById.map { (id, currentTagBackup) ->
                EblanApplicationInfoTag(
                    id = id,
                    name = currentTagBackup.name,
                    index = currentTagBackup.index,
                )
            },
            eblanApplicationInfoTagCrossRefs = tagBackupsById.flatMap { (id, currentTagBackup) ->
                currentTagBackup.applications.filter { currentTaggedApplicationBackup ->
                    ApplicationKey(
                        componentName = currentTaggedApplicationBackup.componentName,
                        serialNumber = currentTaggedApplicationBackup.serialNumber,
                    ) in installedApplications
                }.map { currentTaggedApplicationBackup ->
                    EblanApplicationInfoTagCrossRef(
                        componentName = currentTaggedApplicationBackup.componentName,
                        serialNumber = currentTaggedApplicationBackup.serialNumber,
                        id = id,
                    )
                }.distinct()
            },
        ),
        summary = ImportBackupSummary(
            skippedApplications = skippedApplications.distinct(),
            skippedShortcuts = skippedShortcuts.distinct(),
            widgetsToSetUp = restoredWidgets.widgetGridItems.filter { currentWidgetGridItem ->
                currentWidgetGridItem.appWidgetId == UNBOUND_APP_WIDGET_ID
            }.map(WidgetGridItem::displayLabel),
            missingWidgets = restoredWidgets.missingWidgets,
            areApiKeysRemoved = !restoreApiKeys && current.userData.apiKeys().zip(userData.apiKeys())
                .any { (currentApiKey, restoredApiKey) ->
                    currentApiKey.isNotEmpty() && restoredApiKey.isEmpty()
                },
            isIconSourceMissing = userData.iconsSettings.iconSource != restoredUserData.iconsSettings.iconSource,
        ),
    )
}

private data class RestoredWidgets(
    val widgetGridItems: List<WidgetGridItem>,
    val missingWidgets: List<String>,
)

private fun restoreWidgets(
    backup: Backup,
    currentWidgetGridItems: List<WidgetGridItem>,
    eblanAppWidgetProviderInfos: List<EblanAppWidgetProviderInfo>,
    homeSettings: HomeSettings,
    gridItems: List<GridItem>,
    isWidgetBound: (WidgetGridItem) -> Boolean,
): RestoredWidgets {
    val backupWidgetGridItems = backup.widgetGridItems

    if (backupWidgetGridItems == null) {
        // The first backups cannot restore widgets, so keep the current ones that still fit.
        val keptWidgetGridItems = currentWidgetGridItems.filter { currentWidgetGridItem ->
            currentWidgetGridItem.asGridItem().fitsIn(
                homeSettings = homeSettings,
                gridItems = gridItems,
            )
        }

        return RestoredWidgets(
            widgetGridItems = keptWidgetGridItems,
            missingWidgets = backup.widgets.filterNot { currentWidgetBackup ->
                keptWidgetGridItems.any { currentWidgetGridItem ->
                    currentWidgetBackup.isSameAs(currentWidgetGridItem)
                }
            }.map(WidgetBackup::label),
        )
    }

    val occupyingGridItems = gridItems.toMutableList()
    val restorableWidgetGridItems = mutableListOf<WidgetGridItem>()
    val missingWidgets = mutableListOf<String>()

    decodeWidgetGridItems(
        widgetGridItems = backupWidgetGridItems,
        gridItemSettings = homeSettings.gridItemSettings,
    ).forEach { currentWidgetGridItem ->
        val eblanAppWidgetProviderInfo = eblanAppWidgetProviderInfos.find { currentEblanAppWidgetProviderInfo ->
            currentEblanAppWidgetProviderInfo.componentName == currentWidgetGridItem.componentName &&
                currentEblanAppWidgetProviderInfo.serialNumber == currentWidgetGridItem.serialNumber
        }
        val fits = currentWidgetGridItem.asGridItem().fitsIn(
            homeSettings = homeSettings,
            gridItems = occupyingGridItems,
        )

        if (eblanAppWidgetProviderInfo != null && fits) {
            occupyingGridItems.add(currentWidgetGridItem.asGridItem())
            restorableWidgetGridItems.add(currentWidgetGridItem.withProviderInfo(eblanAppWidgetProviderInfo))
        } else {
            missingWidgets.add(currentWidgetGridItem.displayLabel())
        }
    }

    return RestoredWidgets(
        widgetGridItems = reuseAppWidgetIds(
            widgetGridItems = restorableWidgetGridItems,
            currentWidgetGridItems = currentWidgetGridItems,
            isBound = isWidgetBound,
        ),
        missingWidgets = missingWidgets,
    )
}

private fun WidgetGridItem.displayLabel(): String = label ?: packageName

private fun restoreUserData(
    backup: Backup,
    currentUserData: UserData,
): UserData {
    val userData = backupJson.decodeOver(
        serializer = UserData.serializer(),
        base = currentUserData,
        overlay = backup.settings,
    )
    val homeSettings = userData.homeSettings
    val pageCount = homeSettings.pageCount.coerceAtLeast(1)
    val dockPageCount = homeSettings.dockPageCount.coerceAtLeast(1)
    val appDrawerSettings = userData.appDrawerSettings
    val folderSettings = userData.folderSettings

    return userData.copy(
        // The layout is divided by these counts, so a damaged backup must not set them to zero.
        homeSettings = homeSettings.copy(
            columns = homeSettings.columns.coerceAtLeast(1),
            rows = homeSettings.rows.coerceAtLeast(1),
            pageCount = pageCount,
            initialPage = homeSettings.initialPage.coerceIn(0, pageCount - 1),
            dockColumns = homeSettings.dockColumns.coerceAtLeast(1),
            dockRows = homeSettings.dockRows.coerceAtLeast(1),
            dockPageCount = dockPageCount,
            dockInitialPage = homeSettings.dockInitialPage.coerceIn(0, dockPageCount - 1),
        ),
        appDrawerSettings = appDrawerSettings.copy(
            appDrawerColumns = appDrawerSettings.appDrawerColumns.coerceAtLeast(1),
            horizontalAppDrawerColumns = appDrawerSettings.horizontalAppDrawerColumns.coerceAtLeast(1),
            horizontalAppDrawerRows = appDrawerSettings.horizontalAppDrawerRows.coerceAtLeast(1),
        ),
        folderSettings = folderSettings.copy(
            maxFolderColumns = folderSettings.maxFolderColumns.coerceAtLeast(1),
            maxFolderRows = folderSettings.maxFolderRows.coerceAtLeast(1),
            folderPreviewColumns = folderSettings.folderPreviewColumns.coerceAtLeast(1),
            folderPreviewRows = folderSettings.folderPreviewRows.coerceAtLeast(1),
        ),
        // The restored layout replaces the default one that the first launch would add.
        experimentalSettings = userData.experimentalSettings.copy(firstLaunch = false),
    )
}

/** Keeps each API key of [userData] unless its server changes, so that a backup cannot redirect it. */
private fun UserData.withApiKeysOf(userData: UserData): UserData {
    val aiIconsSettings = iconsSettings.aiIconsSettings
    val otherAiIconsSettings = userData.iconsSettings.aiIconsSettings
    val isSameAiOrganizerServer = aiOrganizerSettings.baseUrl == userData.aiOrganizerSettings.baseUrl
    val isSameAiIconsServer = aiIconsSettings.baseUrl == otherAiIconsSettings.baseUrl

    return copy(
        aiOrganizerSettings = aiOrganizerSettings.copy(
            apiKey = if (isSameAiOrganizerServer) userData.aiOrganizerSettings.apiKey else "",
        ),
        iconsSettings = iconsSettings.copy(
            aiIconsSettings = aiIconsSettings.copy(
                apiKey = if (isSameAiIconsServer) otherAiIconsSettings.apiKey else "",
            ),
        ),
    )
}

private fun UserData.apiKeys(): List<String> = listOf(
    aiOrganizerSettings.apiKey,
    iconsSettings.aiIconsSettings.apiKey,
)

private fun UserData.withAvailableIconSource(
    installedPackageNames: Set<String>,
    aiIconsNames: Set<String>,
): UserData {
    val isIconPackAvailable = iconsSettings.iconPackPackageName in installedPackageNames
    val isAiIconsAvailable = iconsSettings.aiIconsName in aiIconsNames
    val isIconSourceAvailable = when (iconsSettings.iconSource) {
        IconSource.Default -> true
        IconSource.IconPack -> isIconPackAvailable || iconsSettings.iconPackPackageName.isEmpty()
        IconSource.AiIcons -> isAiIconsAvailable || iconsSettings.aiIconsName.isEmpty()
    }

    return copy(
        iconsSettings = iconsSettings.copy(
            iconSource = if (isIconSourceAvailable) iconsSettings.iconSource else IconSource.Default,
            iconPackPackageName = if (isIconPackAvailable) iconsSettings.iconPackPackageName else "",
            aiIconsName = if (isAiIconsAvailable) iconsSettings.aiIconsName else "",
        ),
    )
}

private fun restoreEblanApplicationInfos(
    backup: Backup,
    eblanApplicationInfos: List<EblanApplicationInfo>,
    folderEblanApplicationInfos: List<FolderEblanApplicationInfo>,
    iconPaths: Map<String, String>,
): List<EblanApplicationInfo> {
    val folderIds = folderEblanApplicationInfos.mapTo(hashSetOf()) { currentFolderEblanApplicationInfo ->
        currentFolderEblanApplicationInfo.id
    }
    val applicationBackups = backup.applications.associateBy { currentApplicationBackup ->
        ApplicationKey(
            componentName = currentApplicationBackup.componentName,
            serialNumber = currentApplicationBackup.serialNumber,
        )
    }

    return eblanApplicationInfos.map { currentEblanApplicationInfo ->
        val applicationBackup = applicationBackups[
            ApplicationKey(
                componentName = currentEblanApplicationInfo.componentName,
                serialNumber = currentEblanApplicationInfo.serialNumber,
            ),
        ]
        val folderId = applicationBackup?.folderId?.takeIf { currentFolderId ->
            currentFolderId in folderIds
        }

        currentEblanApplicationInfo.copy(
            customIcon = iconPaths[applicationBackup?.customIcon],
            customLabel = applicationBackup?.customLabel,
            isHidden = applicationBackup?.isHidden ?: false,
            folderIndex = if (folderId != null) applicationBackup.folderIndex else -1,
            folderId = folderId,
        )
    }
}

/** Shortcuts can only be listed by the default launcher. Otherwise, assume they are available. */
private fun AvailableContent.hasShortcut(shortcutInfoGridItem: ShortcutInfoGridItem): Boolean = eblanShortcutInfos.isEmpty() ||
    eblanShortcutInfos.any { currentEblanShortcutInfo ->
        currentEblanShortcutInfo.serialNumber == shortcutInfoGridItem.serialNumber &&
            currentEblanShortcutInfo.packageName == shortcutInfoGridItem.packageName &&
            currentEblanShortcutInfo.shortcutId == shortcutInfoGridItem.shortcutId
    }

private fun GridItem.fitsIn(
    homeSettings: HomeSettings,
    gridItems: List<GridItem>,
): Boolean {
    val isWithinBounds = when (associate) {
        Associate.Grid -> page in 0 until homeSettings.pageCount && isGridItemSpanWithinBounds(
            gridItem = this,
            columns = homeSettings.columns,
            rows = homeSettings.rows,
        )

        Associate.Dock -> page in 0 until homeSettings.dockPageCount && isGridItemSpanWithinBounds(
            gridItem = this,
            columns = homeSettings.dockColumns,
            rows = homeSettings.dockRows,
        )
    }

    return isWithinBounds && gridItems.none { currentGridItem ->
        currentGridItem.associate == associate &&
            currentGridItem.page == page &&
            rectanglesOverlap(moving = this, other = currentGridItem)
    }
}

private fun WidgetBackup.isSameAs(widgetGridItem: WidgetGridItem): Boolean = componentName == widgetGridItem.componentName &&
    serialNumber == widgetGridItem.serialNumber &&
    associate == widgetGridItem.associate &&
    page == widgetGridItem.page &&
    startColumn == widgetGridItem.startColumn &&
    startRow == widgetGridItem.startRow

/** Orders folders so that each one follows its parent, and drops those whose parent is missing. */
private fun <T> List<T>.parentsFirst(
    id: (T) -> String,
    parentId: (T) -> String?,
): List<T> {
    val childrenByParentId = filter { currentFolder ->
        id(currentFolder).isNotEmpty()
    }.distinctBy(id).groupBy(parentId)
    val orderedFolders = childrenByParentId[null].orEmpty().toMutableList()
    var index = 0

    while (index < orderedFolders.size) {
        orderedFolders += childrenByParentId[id(orderedFolders[index])].orEmpty()
        index++
    }

    return orderedFolders
}

private fun emptyApplicationInfoGridItem(gridItemSettings: GridItemSettings) = ApplicationInfoGridItem(
    id = "",
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    componentName = "",
    packageName = "",
    icon = null,
    label = "",
    override = false,
    serialNumber = 0L,
    customIcon = null,
    customLabel = null,
    gridItemSettings = gridItemSettings,
    doubleTap = emptyEblanAction(),
    swipeUp = emptyEblanAction(),
    swipeDown = emptyEblanAction(),
    index = -1,
    folderId = null,
)

private fun emptyFolderGridItem(gridItemSettings: GridItemSettings) = FolderGridItem(
    id = "",
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    label = "",
    override = false,
    icon = null,
    gridItemSettings = gridItemSettings,
    doubleTap = emptyEblanAction(),
    swipeUp = emptyEblanAction(),
    swipeDown = emptyEblanAction(),
    index = -1,
    folderId = null,
)

private fun emptyShortcutInfoGridItem(gridItemSettings: GridItemSettings) = ShortcutInfoGridItem(
    id = "",
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    shortcutId = "",
    packageName = "",
    shortLabel = "",
    longLabel = "",
    icon = null,
    override = false,
    serialNumber = 0L,
    isEnabled = true,
    eblanApplicationInfoIcon = null,
    customIcon = null,
    customShortLabel = null,
    gridItemSettings = gridItemSettings,
    doubleTap = emptyEblanAction(),
    swipeUp = emptyEblanAction(),
    swipeDown = emptyEblanAction(),
    index = -1,
    folderId = null,
)

private fun emptyShortcutConfigGridItem(gridItemSettings: GridItemSettings) = ShortcutConfigGridItem(
    id = "",
    page = 0,
    startColumn = 0,
    startRow = 0,
    columnSpan = 1,
    rowSpan = 1,
    associate = Associate.Grid,
    componentName = "",
    packageName = "",
    activityIcon = null,
    activityLabel = null,
    applicationIcon = null,
    applicationLabel = null,
    override = false,
    serialNumber = 0L,
    shortcutIntentName = null,
    shortcutIntentIcon = null,
    shortcutIntentUri = null,
    customIcon = null,
    customLabel = null,
    gridItemSettings = gridItemSettings,
    doubleTap = emptyEblanAction(),
    swipeUp = emptyEblanAction(),
    swipeDown = emptyEblanAction(),
    index = -1,
    folderId = null,
)
