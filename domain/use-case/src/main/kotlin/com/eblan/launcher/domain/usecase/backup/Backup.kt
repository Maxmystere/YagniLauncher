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
import com.eblan.launcher.domain.model.launcherapps.EblanUserType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** Raise this when an older app could no longer restore the new format correctly. */
internal const val BACKUP_VERSION = 1

/**
 * The content of [BACKUP_ENTRY_NAME] in a backup archive.
 *
 * Settings and grid items are kept as raw JSON objects, so that fields added to them later can fall
 * back to a default when an older backup is restored. Icon fields hold the name of an archive entry.
 *
 * @property widgetGridItems The widgets, or `null` in the first backups, which only have [widgets].
 * @property widgets What the first backups hold about widgets. It is not enough to restore them.
 */
@Serializable
internal data class Backup(
    val version: Int,
    val createdAt: Long,
    val profiles: List<ProfileBackup> = emptyList(),
    val settings: JsonObject,
    val applicationInfoGridItems: List<JsonObject> = emptyList(),
    val shortcutInfoGridItems: List<JsonObject> = emptyList(),
    val shortcutConfigGridItems: List<JsonObject> = emptyList(),
    val folderGridItems: List<JsonObject> = emptyList(),
    val widgetGridItems: List<JsonObject>? = null,
    val widgets: List<WidgetBackup> = emptyList(),
    val applications: List<ApplicationBackup> = emptyList(),
    val applicationFolders: List<ApplicationFolderBackup> = emptyList(),
    val tags: List<TagBackup> = emptyList(),
)

/**
 * Describes a serial number that the backup uses, as each device assigns its own.
 *
 * @property type The type of the profile, or `null` if this version of the app does not know it.
 */
@Serializable
internal data class ProfileBackup(
    val serialNumber: Long,
    val type: EblanUserType? = null,
)

/** Identifies a widget the user has to add again, as its size is unknown. */
@Serializable
internal data class WidgetBackup(
    val componentName: String,
    val serialNumber: Long,
    val label: String,
    val associate: Associate,
    val page: Int,
    val startColumn: Int,
    val startRow: Int,
)

/** The customizations of an application in the app drawer. */
@Serializable
internal data class ApplicationBackup(
    val componentName: String,
    val serialNumber: Long,
    val customIcon: String? = null,
    val customLabel: String? = null,
    val isHidden: Boolean = false,
    val folderIndex: Int = -1,
    val folderId: String? = null,
)

@Serializable
internal data class ApplicationFolderBackup(
    val id: String,
    val label: String,
    val icon: String? = null,
    val index: Int = 0,
    val folderIndex: Int = -1,
    val folderId: String? = null,
)

@Serializable
internal data class TagBackup(
    val name: String,
    val index: Int = 0,
    val applications: List<TaggedApplicationBackup> = emptyList(),
)

@Serializable
internal data class TaggedApplicationBackup(
    val componentName: String,
    val serialNumber: Long,
)
