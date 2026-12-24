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
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.platform.AppWidgetHostWrapper
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.repository.BackupRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the setup from before the last import, so that the import can be undone.
 *
 * An import first adds the current setup as pending, and lets it replace the previous one only after the
 * import is stored. If the app is closed in between, [finishPending] completes this later.
 */
@Singleton
class PreviousSetupStore @Inject constructor(
    private val backupRepository: BackupRepository,
    private val fileManager: FileManager,
    private val appWidgetHostWrapper: AppWidgetHostWrapper,
) {
    /** Has to be held during a whole import and while calling any function of this class. */
    internal val mutex = Mutex()

    internal suspend fun getFile(): File = getBackupsFile("previous_setup.zip")

    /** Moves [setupFile] here without replacing the previous setup yet. */
    internal suspend fun addPending(setupFile: File) {
        setupFile.moveTo(getPendingFile())
    }

    /**
     * Makes the pending setup the previous one, and deletes the widgets that nothing can bring back anymore.
     *
     * @throws IOException if the file cannot be moved. Nothing was changed in this case.
     */
    internal suspend fun replaceWithPending(currentAppWidgetIds: Set<Int>) {
        val previousSetupFile = getFile()
        val pendingFile = getPendingFile()
        val undoableAppWidgetIds = readSetup(previousSetupFile)?.appWidgetIds().orEmpty()
        val pendingAppWidgetIds = readSetup(pendingFile)?.appWidgetIds().orEmpty()

        pendingFile.moveTo(previousSetupFile)

        // Replaced widgets stay alive as long as undoing the last import can bring them back.
        (undoableAppWidgetIds - pendingAppWidgetIds - currentAppWidgetIds)
            .forEach(appWidgetHostWrapper::deleteAppWidgetId)
    }

    /**
     * Completes or drops what an interrupted or failed import left behind.
     *
     * @throws IOException if the files cannot be changed.
     */
    internal suspend fun finishPending() {
        val pendingFile = getPendingFile()

        if (!pendingFile.isFile) return

        val pendingJson = readSetup(pendingFile)
        val launcherData = backupRepository.getLauncherData()

        // If the setup is still the same, the import was never stored.
        if (pendingJson == null || launcherData.isSameAs(pendingJson)) {
            Files.delete(pendingFile.toPath())
        } else {
            replaceWithPending(launcherData.appWidgetIds())
        }
    }

    private suspend fun getPendingFile(): File = getBackupsFile("pending_setup.zip")

    private suspend fun getBackupsFile(name: String): File = File(
        fileManager.getFilesDirectory(FileManager.BACKUPS_DIR),
        name,
    )

    private fun File.moveTo(file: File) {
        Files.move(
            toPath(),
            file.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )
    }

    private fun readSetup(setupFile: File): Backup? = try {
        ZipFile(setupFile).use { currentZipFile ->
            currentZipFile.getEntry(BACKUP_ENTRY_NAME)?.let { currentZipEntry ->
                backupJson.decodeFromString(
                    Backup.serializer(),
                    currentZipFile.getInputStream(currentZipEntry).readBytes().decodeToString(),
                )
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun LauncherData.isSameAs(backup: Backup): Boolean {
        val backupArchive = createBackupArchive(
            launcherData = this,
            createdAt = backup.createdAt,
            profiles = backup.profiles,
            isPrivate = true,
        )

        return backupJson.decodeFromString(Backup.serializer(), backupArchive.json) == backup
    }

    private fun Backup.appWidgetIds(): Set<Int> = widgetGridItems.orEmpty()
        .mapNotNullTo(hashSetOf()) { currentJsonObject ->
            currentJsonObject[WidgetGridItem::appWidgetId.name]?.jsonPrimitive?.intOrNull
        } - UNBOUND_APP_WIDGET_ID
}

internal fun LauncherData.appWidgetIds(): Set<Int> = gridItems.widgetGridItems
    .mapTo(hashSetOf(), WidgetGridItem::appWidgetId) - UNBOUND_APP_WIDGET_ID
