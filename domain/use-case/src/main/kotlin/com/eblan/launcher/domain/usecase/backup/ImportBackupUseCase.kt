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

import com.eblan.launcher.domain.common.Dispatcher
import com.eblan.launcher.domain.common.EblanDispatchers
import com.eblan.launcher.domain.model.backup.BackupSource
import com.eblan.launcher.domain.model.backup.ImportBackupResult
import com.eblan.launcher.domain.model.backup.LauncherData
import com.eblan.launcher.domain.model.grid.UNBOUND_APP_WIDGET_ID
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.platform.AppWidgetHostWrapper
import com.eblan.launcher.domain.platform.ContentResolverWrapper
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.platform.IconKeyGenerator
import com.eblan.launcher.domain.repository.BackupRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipException
import java.util.zip.ZipFile
import javax.inject.Inject
import kotlin.uuid.Uuid

class ImportBackupUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
    private val contentResolverWrapper: ContentResolverWrapper,
    private val fileManager: FileManager,
    private val iconKeyGenerator: IconKeyGenerator,
    private val appWidgetHostWrapper: AppWidgetHostWrapper,
    @param:Dispatcher(EblanDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * Replaces the current setup with the backup in [backupSource].
     *
     * The backup is read completely, and the current setup is saved, before anything is changed.
     */
    suspend operator fun invoke(backupSource: BackupSource): ImportBackupResult = withContext(ioDispatcher) {
        val stagingDirectory = File(
            fileManager.getFilesDirectory(FileManager.BACKUPS_DIR),
            "staging",
        )

        try {
            stagingDirectory.deleteRecursively()
            Files.createDirectories(stagingDirectory.toPath())

            val backupArchive = readBackupArchive(
                backupSource = backupSource,
                stagingDirectory = stagingDirectory,
            ) ?: return@withContext ImportBackupResult.InvalidFile

            if (getBackupVersion(backupArchive.json) > BACKUP_VERSION) {
                return@withContext ImportBackupResult.NewerVersion
            }

            val backup = backupJson.decodeFromString(Backup.serializer(), backupArchive.json)

            withContext(NonCancellable) {
                restoreBackup(
                    backup = backup,
                    restoreApiKeys = backupSource == BackupSource.PreviousSetup,
                    stagedIconFiles = backupArchive.iconFiles,
                    stagingDirectory = stagingDirectory,
                )
            }
        } catch (_: ZipException) {
            ImportBackupResult.InvalidFile
        } catch (_: IOException) {
            ImportBackupResult.Failed
        } catch (_: IllegalArgumentException) {
            ImportBackupResult.InvalidFile
        } finally {
            stagingDirectory.deleteRecursively()
        }
    }

    private suspend fun readBackupArchive(
        backupSource: BackupSource,
        stagingDirectory: File,
    ): BackupArchive? = when (backupSource) {
        is BackupSource.Document -> contentResolverWrapper.readFrom(backupSource.uri) { currentInputStream ->
            readBackupArchive(
                inputStream = currentInputStream,
                iconsDirectory = stagingDirectory,
            )
        }

        BackupSource.PreviousSetup -> getPreviousSetupFile(fileManager).inputStream().use { currentInputStream ->
            readBackupArchive(
                inputStream = currentInputStream,
                iconsDirectory = stagingDirectory,
            )
        }
    }

    private suspend fun restoreBackup(
        backup: Backup,
        restoreApiKeys: Boolean,
        stagedIconFiles: Map<String, File>,
        stagingDirectory: File,
    ): ImportBackupResult {
        val currentLauncherData = backupRepository.getLauncherData()

        val savedSetupFile = saveSetup(
            launcherData = currentLauncherData,
            directory = stagingDirectory,
        )

        val restoredLauncherData = restoreLauncherData(
            backup = backup,
            current = currentLauncherData,
            availableContent = backupRepository.getAvailableContent(),
            iconPaths = moveToCustomIcons(stagedIconFiles),
            restoreApiKeys = restoreApiKeys,
            isWidgetBound = { currentWidgetGridItem ->
                appWidgetHostWrapper.isAppWidgetIdBound(
                    appWidgetId = currentWidgetGridItem.appWidgetId,
                    componentName = currentWidgetGridItem.componentName,
                )
            },
        )
        val previousSetupFile = getPreviousSetupFile(fileManager)
        val undoableAppWidgetIds = readAppWidgetIds(previousSetupFile)

        backupRepository.replaceLauncherData(restoredLauncherData.launcherData)

        // Only now, so that a failed import does not lose the setup from before the last one.
        Files.move(
            savedSetupFile.toPath(),
            previousSetupFile.toPath(),
            StandardCopyOption.REPLACE_EXISTING,
        )

        val restoredAppWidgetIds = restoredLauncherData.launcherData.appWidgetIds()

        restoredAppWidgetIds.forEach(appWidgetHostWrapper::markAppWidgetSizeOutdated)

        // Replaced widgets stay alive as long as undoing this import can bring them back.
        (undoableAppWidgetIds - restoredAppWidgetIds - currentLauncherData.appWidgetIds())
            .forEach(appWidgetHostWrapper::deleteAppWidgetId)

        return ImportBackupResult.Success(restoredLauncherData.summary)
    }

    private fun saveSetup(
        launcherData: LauncherData,
        directory: File,
    ): File {
        val setupFile = File(directory, "setup.zip")

        setupFile.outputStream().use { currentOutputStream ->
            writeBackupArchive(
                outputStream = currentOutputStream,
                backupArchive = createBackupArchive(
                    launcherData = launcherData,
                    createdAt = System.currentTimeMillis(),
                    isPrivate = true,
                ),
            )
        }

        return setupFile
    }

    /** Reads the app widget ids that are only kept so that [previousSetupFile] can be restored. */
    private fun readAppWidgetIds(previousSetupFile: File): Set<Int> = try {
        ZipFile(previousSetupFile).use { currentZipFile ->
            val json = currentZipFile.getInputStream(currentZipFile.getEntry(BACKUP_ENTRY_NAME))
                .readBytes()
                .decodeToString()

            backupJson.decodeFromString(Backup.serializer(), json)
                .widgetGridItems.orEmpty()
                .mapNotNullTo(hashSetOf()) { currentJsonObject ->
                    currentJsonObject[WidgetGridItem::appWidgetId.name]?.jsonPrimitive?.intOrNull
                }
        }
    } catch (_: IOException) {
        emptySet()
    } catch (_: IllegalArgumentException) {
        emptySet()
    }

    /** Files that end up unused, such as after a failure, are removed by the cache cleanup. */
    private suspend fun moveToCustomIcons(iconFiles: Map<String, File>): Map<String, String> {
        val customIconsDirectory = fileManager.getFilesDirectory(FileManager.CUSTOM_ICONS_DIR)

        return iconFiles.mapValues { (_, iconFile) ->
            val customIconFile = File(
                customIconsDirectory,
                iconKeyGenerator.getHashedName(Uuid.random().toHexString()),
            )

            Files.move(iconFile.toPath(), customIconFile.toPath())

            customIconFile.absolutePath
        }
    }

    private fun getBackupVersion(json: String): Int = backupJson.parseToJsonElement(json)
        .jsonObject["version"]?.jsonPrimitive?.int
        ?: throw IllegalArgumentException("Missing version")
}

private fun LauncherData.appWidgetIds(): Set<Int> = gridItems.widgetGridItems
    .mapTo(hashSetOf(), WidgetGridItem::appWidgetId) - UNBOUND_APP_WIDGET_ID
