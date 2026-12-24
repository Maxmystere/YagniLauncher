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
import com.eblan.launcher.domain.platform.LauncherAppsWrapper
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

private const val SERIAL_NUMBER_KEY = "serialNumber"

/** Never belongs to a profile, so items that use it count as not installed. */
private const val UNKNOWN_SERIAL_NUMBER = -1L

/** Returns the profiles that [eblanApplicationInfos] are installed in. */
internal suspend fun LauncherAppsWrapper.getProfiles(
    eblanApplicationInfos: List<EblanApplicationInfo>,
): List<ProfileBackup> = eblanApplicationInfos.map { currentEblanApplicationInfo ->
    currentEblanApplicationInfo.serialNumber
}.distinct().sorted().map { currentSerialNumber ->
    ProfileBackup(
        serialNumber = currentSerialNumber,
        type = getUser(currentSerialNumber).eblanUserType,
    )
}

/** Replaces the serial numbers in this backup with those that the same [profiles] have on this device. */
internal fun Backup.withSerialNumbersOf(profiles: List<ProfileBackup>): Backup {
    val serialNumbers = matchSerialNumbers(
        backupProfiles = this.profiles,
        profiles = profiles,
    )

    if (serialNumbers.all { (backupSerialNumber, serialNumber) -> backupSerialNumber == serialNumber }) return this

    fun convert(serialNumber: Long): Long = serialNumbers[serialNumber]
        // Do not mix the items of an unmatched profile with those of another one.
        ?: if (serialNumber in serialNumbers.values) UNKNOWN_SERIAL_NUMBER else serialNumber

    fun convert(jsonObjects: List<JsonObject>): List<JsonObject> = jsonObjects.map { currentJsonObject ->
        currentJsonObject.convertSerialNumbers(::convert)
    }

    return copy(
        settings = settings.convertSerialNumbers(::convert),
        applicationInfoGridItems = convert(applicationInfoGridItems),
        shortcutInfoGridItems = convert(shortcutInfoGridItems),
        shortcutConfigGridItems = convert(shortcutConfigGridItems),
        folderGridItems = convert(folderGridItems),
        widgetGridItems = widgetGridItems?.let(::convert),
        widgets = widgets.map { currentWidgetBackup ->
            currentWidgetBackup.copy(serialNumber = convert(currentWidgetBackup.serialNumber))
        },
        applications = applications.map { currentApplicationBackup ->
            currentApplicationBackup.copy(serialNumber = convert(currentApplicationBackup.serialNumber))
        },
        tags = tags.map { currentTagBackup ->
            currentTagBackup.copy(
                applications = currentTagBackup.applications.map { currentTaggedApplicationBackup ->
                    currentTaggedApplicationBackup.copy(
                        serialNumber = convert(currentTaggedApplicationBackup.serialNumber),
                    )
                },
            )
        },
    )
}

/** Finds a different profile on this device for each of [backupProfiles], by serial number in the backup. */
private fun matchSerialNumbers(
    backupProfiles: List<ProfileBackup>,
    profiles: List<ProfileBackup>,
): Map<Long, Long> {
    val serialNumbers = mutableMapOf<Long, Long>()

    fun match(matches: (backupProfile: ProfileBackup, profile: ProfileBackup) -> Boolean) {
        backupProfiles.forEach { currentBackupProfile ->
            if (currentBackupProfile.serialNumber in serialNumbers) return@forEach

            profiles.firstOrNull { currentProfile ->
                currentProfile.serialNumber !in serialNumbers.values &&
                    matches(currentBackupProfile, currentProfile)
            }?.let { currentProfile ->
                serialNumbers[currentBackupProfile.serialNumber] = currentProfile.serialNumber
            }
        }
    }

    // Best matches first, so that several profiles of the same type do not swap on the same device.
    match { backupProfile, profile ->
        backupProfile == profile
    }
    match { backupProfile, profile ->
        backupProfile.type != null && backupProfile.type == profile.type
    }
    // Android versions before 15 do not tell all types apart, so the type can change with an update.
    match { backupProfile, profile ->
        backupProfile.serialNumber == profile.serialNumber
    }

    return serialNumbers
}

private fun JsonObject.convertSerialNumbers(convert: (Long) -> Long): JsonObject = JsonObject(
    mapValues { (key, jsonElement) ->
        val serialNumber = (jsonElement as? JsonPrimitive)?.longOrNull

        if (key == SERIAL_NUMBER_KEY && serialNumber != null) {
            JsonPrimitive(convert(serialNumber))
        } else {
            jsonElement.convertSerialNumbers(convert)
        }
    },
)

private fun JsonElement.convertSerialNumbers(convert: (Long) -> Long): JsonElement = when (this) {
    is JsonObject -> convertSerialNumbers(convert)

    is JsonArray -> JsonArray(
        map { currentJsonElement ->
            currentJsonElement.convertSerialNumbers(convert)
        },
    )

    is JsonPrimitive -> this
}
