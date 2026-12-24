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

import com.eblan.launcher.domain.model.backup.LauncherData
import com.eblan.launcher.domain.model.grid.ApplicationInfoGridItem
import com.eblan.launcher.domain.model.grid.FolderGridItem
import com.eblan.launcher.domain.model.grid.ShortcutConfigGridItem
import com.eblan.launcher.domain.model.grid.ShortcutInfoGridItem
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.model.userdata.UserData
import java.io.File

/** Assigns an archive entry name to every icon file that still exists. */
private class IconEntries {
    private val entryNamesByPath = mutableMapOf<String, String>()

    val iconFiles: Map<String, File>
        get() = entryNamesByPath.entries.associate { (path, entryName) ->
            entryName to File(path)
        }

    fun add(path: String?): String? {
        if (path == null || !File(path).isFile) return null

        return entryNamesByPath.getOrPut(path) {
            "$ICON_ENTRY_PREFIX${entryNamesByPath.size}"
        }
    }
}

/**
 * Icons that belong to an application are left out, as the installed application provides them.
 *
 * @param profiles The profiles that the serial numbers in [launcherData] belong to.
 * @param isPrivate Whether to include API keys and the ids that widgets have on this device. Must only be
 * `true` for archives that never leave the private app storage.
 */
internal fun createBackupArchive(
    launcherData: LauncherData,
    createdAt: Long,
    profiles: List<ProfileBackup>,
    isPrivate: Boolean,
): BackupArchive {
    val iconEntries = IconEntries()
    val gridItems = launcherData.gridItems

    val backup = Backup(
        version = BACKUP_VERSION,
        createdAt = createdAt,
        profiles = profiles,
        settings = backupJson.encodeToJsonObject(
            serializer = UserData.serializer(),
            value = if (isPrivate) {
                launcherData.userData
            } else {
                launcherData.userData.withoutApiKeys()
            },
        ),
        applicationInfoGridItems = gridItems.applicationInfoGridItems.map { currentApplicationInfoGridItem ->
            backupJson.encodeToJsonObject(
                serializer = ApplicationInfoGridItem.serializer(),
                value = currentApplicationInfoGridItem.copy(
                    icon = null,
                    customIcon = iconEntries.add(currentApplicationInfoGridItem.customIcon),
                ),
            )
        },
        shortcutInfoGridItems = gridItems.shortcutInfoGridItems.map { currentShortcutInfoGridItem ->
            backupJson.encodeToJsonObject(
                serializer = ShortcutInfoGridItem.serializer(),
                value = currentShortcutInfoGridItem.copy(
                    icon = iconEntries.add(currentShortcutInfoGridItem.icon),
                    eblanApplicationInfoIcon = null,
                    customIcon = iconEntries.add(currentShortcutInfoGridItem.customIcon),
                ),
            )
        },
        shortcutConfigGridItems = gridItems.shortcutConfigGridItems.map { currentShortcutConfigGridItem ->
            backupJson.encodeToJsonObject(
                serializer = ShortcutConfigGridItem.serializer(),
                value = currentShortcutConfigGridItem.copy(
                    activityIcon = iconEntries.add(currentShortcutConfigGridItem.activityIcon),
                    applicationIcon = null,
                    shortcutIntentIcon = iconEntries.add(currentShortcutConfigGridItem.shortcutIntentIcon),
                    customIcon = iconEntries.add(currentShortcutConfigGridItem.customIcon),
                ),
            )
        },
        folderGridItems = gridItems.folderGridItems.map { currentFolderGridItem ->
            backupJson.encodeToJsonObject(
                serializer = FolderGridItem.serializer(),
                value = currentFolderGridItem.copy(icon = iconEntries.add(currentFolderGridItem.icon)),
            )
        },
        widgetGridItems = gridItems.widgetGridItems.map { currentWidgetGridItem ->
            backupJson.encodeToJsonObject(
                serializer = WidgetGridItem.serializer(),
                value = currentWidgetGridItem.copy(
                    appWidgetId = if (isPrivate) currentWidgetGridItem.appWidgetId else UNBOUND_APP_WIDGET_ID,
                    preview = null,
                    icon = null,
                ),
            )
        },
        applications = launcherData.eblanApplicationInfos.map { currentEblanApplicationInfo ->
            ApplicationBackup(
                componentName = currentEblanApplicationInfo.componentName,
                serialNumber = currentEblanApplicationInfo.serialNumber,
                customIcon = iconEntries.add(currentEblanApplicationInfo.customIcon),
                customLabel = currentEblanApplicationInfo.customLabel,
                isHidden = currentEblanApplicationInfo.isHidden,
                folderIndex = currentEblanApplicationInfo.folderIndex,
                folderId = currentEblanApplicationInfo.folderId,
            )
        },
        applicationFolders = launcherData.folderEblanApplicationInfos.map { currentFolderEblanApplicationInfo ->
            ApplicationFolderBackup(
                id = currentFolderEblanApplicationInfo.id,
                label = currentFolderEblanApplicationInfo.label,
                icon = iconEntries.add(currentFolderEblanApplicationInfo.icon),
                index = currentFolderEblanApplicationInfo.index,
                folderIndex = currentFolderEblanApplicationInfo.folderIndex,
                folderId = currentFolderEblanApplicationInfo.folderId,
            )
        },
        tags = launcherData.eblanApplicationInfoTags.map { currentEblanApplicationInfoTag ->
            TagBackup(
                name = currentEblanApplicationInfoTag.name,
                index = currentEblanApplicationInfoTag.index,
                applications = launcherData.eblanApplicationInfoTagCrossRefs
                    .filter { currentEblanApplicationInfoTagCrossRef ->
                        currentEblanApplicationInfoTagCrossRef.id == currentEblanApplicationInfoTag.id
                    }
                    .map { currentEblanApplicationInfoTagCrossRef ->
                        TaggedApplicationBackup(
                            componentName = currentEblanApplicationInfoTagCrossRef.componentName,
                            serialNumber = currentEblanApplicationInfoTagCrossRef.serialNumber,
                        )
                    },
            )
        },
    )

    return BackupArchive(
        json = backupJson.encodeToString(Backup.serializer(), backup),
        iconFiles = iconEntries.iconFiles,
    )
}

private fun UserData.withoutApiKeys(): UserData = copy(
    aiOrganizerSettings = aiOrganizerSettings.copy(apiKey = ""),
    iconsSettings = iconsSettings.copy(
        aiIconsSettings = iconsSettings.aiIconsSettings.copy(apiKey = ""),
    ),
)
