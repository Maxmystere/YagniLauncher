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

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

internal val backupJson = Json {
    encodeDefaults = true
    ignoreUnknownKeys = true
    coerceInputValues = true
}

internal fun <T> Json.encodeToJsonObject(
    serializer: KSerializer<T>,
    value: T,
): JsonObject = encodeToJsonElement(serializer, value).jsonObject

/**
 * Decodes [overlay] on top of [base], so that fields missing from [overlay] keep their [base] value.
 *
 * If [overlay] holds values this version does not know, such as a removed enum constant, only those
 * fields keep their [base] value.
 */
internal fun <T> Json.decodeOver(
    serializer: KSerializer<T>,
    base: T,
    overlay: JsonObject,
): T {
    val baseObject = encodeToJsonObject(serializer, base)

    return decodeOrNull(serializer, baseObject.mergedWith(overlay)) ?: decodeFromJsonElement(
        serializer,
        overlay.singleValueObjects().fold(baseObject) { currentObject, singleValueObject ->
            currentObject.mergedWith(singleValueObject).takeIf { candidateObject ->
                decodeOrNull(serializer, candidateObject) != null
            } ?: currentObject
        },
    )
}

private fun <T> Json.decodeOrNull(
    serializer: KSerializer<T>,
    jsonObject: JsonObject,
): T? = try {
    decodeFromJsonElement(serializer, jsonObject)
} catch (_: IllegalArgumentException) {
    null
}

private fun JsonObject.mergedWith(overlay: JsonObject): JsonObject = JsonObject(
    this + overlay.mapValues { (key, overlayElement) ->
        val baseElement = this[key]

        if (baseElement is JsonObject && overlayElement is JsonObject) {
            baseElement.mergedWith(overlayElement)
        } else {
            overlayElement
        }
    },
)

/** Splits this object into objects that each hold the path to exactly one of its values. */
private fun JsonObject.singleValueObjects(): List<JsonObject> = flatMap { (key, jsonElement) ->
    val children: List<JsonElement> = if (jsonElement is JsonObject) {
        jsonElement.singleValueObjects()
    } else {
        listOf(jsonElement)
    }

    children.map { currentChild ->
        JsonObject(mapOf(key to currentChild))
    }
}
