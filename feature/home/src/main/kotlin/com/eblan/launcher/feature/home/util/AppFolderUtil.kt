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
package com.eblan.launcher.feature.home.util

import android.content.Context
import android.content.Intent.parseUri
import android.graphics.Rect
import com.eblan.launcher.domain.model.folder.FolderEntry
import com.eblan.launcher.domain.model.folder.FolderPopup
import com.eblan.launcher.domain.model.grid.GridItem
import com.eblan.launcher.domain.model.grid.GridItemData
import com.eblan.launcher.feature.home.component.LayoutCoordinatesHolder
import com.eblan.launcher.platform.launcherapps.AndroidLauncherAppsWrapper

/** Opens the first item of an app folder and returns whether it could be opened. */
internal fun openAppFolderGridItem(
    // Item Data
    appFolderGridItem: GridItem,
    hasShortcutHostPermission: Boolean,
    sourceBounds: Rect,
    // Android Context and Wrappers
    context: Context,
    launcherApps: AndroidLauncherAppsWrapper,
    // Callbacks
    onRecordAppLaunch: (serialNumber: Long, componentName: String) -> Unit,
): Boolean = when (val data = appFolderGridItem.data) {
    is GridItemData.ApplicationInfo -> {
        val isStarted = launcherApps.startMainActivity(
            serialNumber = data.serialNumber,
            componentName = data.componentName,
            sourceBounds = sourceBounds,
        )

        if (isStarted) {
            onRecordAppLaunch(data.serialNumber, data.componentName)
        }

        isStarted
    }

    is GridItemData.ShortcutInfo -> {
        val isAvailable = hasShortcutHostPermission && data.isEnabled

        if (isAvailable) {
            launcherApps.startShortcut(
                serialNumber = data.serialNumber,
                packageName = data.packageName,
                id = data.shortcutId,
                sourceBounds = sourceBounds,
            )
        }

        isAvailable
    }

    is GridItemData.ShortcutConfig -> {
        val shortcutIntentUri = data.shortcutIntentUri

        if (shortcutIntentUri != null) {
            context.startActivity(parseUri(shortcutIntentUri, 0))
        }

        shortcutIntentUri != null
    }

    is GridItemData.Folder, is GridItemData.Widget -> false
}

/** Creates the entry that opens the folder shown at the position of [coordinatesHolder]. */
internal fun getOpenFolderEntry(
    id: String,
    coordinatesHolder: LayoutCoordinatesHolder,
): FolderEntry {
    val intOffset = coordinatesHolder.positionInRootOrZero()
    val intSize = coordinatesHolder.sizeOrZero()

    return FolderEntry(
        id = id,
        x = intOffset.x,
        y = intOffset.y,
        width = intSize.width,
        height = intSize.height,
        isCloseFolder = false,
    )
}

/** Shortcuts that cannot be opened are faded. */
internal fun getAppFolderAlpha(
    appFolderGridItem: GridItem?,
    hasShortcutHostPermission: Boolean,
): Float {
    val data = appFolderGridItem?.data as? GridItemData.ShortcutInfo ?: return 1f

    return if (hasShortcutHostPermission && data.isEnabled) 1f else 0.3f
}

/** Makes the app folders in this folder preview look like their first item. */
internal fun List<GridItem>.withAppFolderVisuals(folderPopups: Map<String, FolderPopup>): List<GridItem> = map { currentGridItem ->
    val appFolderGridItem = folderPopups[currentGridItem.id]?.appFolderGridItem

    if (appFolderGridItem != null) {
        currentGridItem.copy(data = appFolderGridItem.data)
    } else {
        currentGridItem
    }
}
