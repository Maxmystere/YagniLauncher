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

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

internal const val BACKUP_ENTRY_NAME = "backup.json"

internal const val ICON_ENTRY_PREFIX = "icons/"

private const val MAX_JSON_SIZE = 32L * 1024 * 1024

private const val MAX_ICONS_SIZE = 512L * 1024 * 1024

private const val MAX_ICON_COUNT = 10_000

private val iconEntryNameRegex = Regex("$ICON_ENTRY_PREFIX\\d{1,9}")

/**
 * The content of a backup file.
 *
 * @property json The content of [BACKUP_ENTRY_NAME].
 * @property iconFiles The extracted icons by archive entry name.
 */
internal data class BackupArchive(
    val json: String,
    val iconFiles: Map<String, File>,
)

/** Writes a backup archive to [outputStream] without closing it. */
internal fun writeBackupArchive(
    outputStream: OutputStream,
    backupArchive: BackupArchive,
) {
    val zipOutputStream = ZipOutputStream(outputStream.buffered())

    zipOutputStream.putNextEntry(ZipEntry(BACKUP_ENTRY_NAME))
    zipOutputStream.write(backupArchive.json.encodeToByteArray())
    zipOutputStream.closeEntry()

    backupArchive.iconFiles.forEach { (entryName, iconFile) ->
        zipOutputStream.putNextEntry(ZipEntry(entryName))
        iconFile.inputStream().use { currentInputStream ->
            currentInputStream.copyTo(zipOutputStream)
        }
        zipOutputStream.closeEntry()
    }

    zipOutputStream.finish()
    zipOutputStream.flush()
}

/**
 * Reads a backup archive and extracts its icons to [iconsDirectory].
 *
 * Extracted files are never named after the archive entries, so entries cannot escape the directory.
 *
 * @return The archive, or `null` if [inputStream] does not hold a backup.
 * @throws IOException if reading fails or the archive is unreasonably large.
 */
internal fun readBackupArchive(
    inputStream: InputStream,
    iconsDirectory: File,
): BackupArchive? {
    val zipInputStream = ZipInputStream(inputStream.buffered())
    val iconFiles = mutableMapOf<String, File>()
    var remainingIconsSize = MAX_ICONS_SIZE
    var json: String? = null

    generateSequence { zipInputStream.nextEntry }.forEach { currentZipEntry ->
        val entryName = currentZipEntry.name

        if (entryName == BACKUP_ENTRY_NAME) {
            val byteArrayOutputStream = ByteArrayOutputStream()
            zipInputStream.copyAtMost(byteArrayOutputStream, MAX_JSON_SIZE)
            json = byteArrayOutputStream.toByteArray().decodeToString()
        } else if (iconEntryNameRegex.matches(entryName)) {
            if (iconFiles.size >= MAX_ICON_COUNT) throw IOException("Too many icons")

            val iconFile = File(iconsDirectory, iconFiles.size.toString())
            remainingIconsSize -= iconFile.outputStream().use { currentOutputStream ->
                zipInputStream.copyAtMost(currentOutputStream, remainingIconsSize)
            }
            iconFiles[entryName] = iconFile
        }
    }

    return json?.let { currentJson ->
        BackupArchive(
            json = currentJson,
            iconFiles = iconFiles,
        )
    }
}

private fun InputStream.copyAtMost(
    outputStream: OutputStream,
    maxSize: Long,
): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var size = 0L

    while (true) {
        val count = read(buffer)
        if (count < 0) return size

        size += count
        if (size > maxSize) throw IOException("Entry is too large")

        outputStream.write(buffer, 0, count)
    }
}
