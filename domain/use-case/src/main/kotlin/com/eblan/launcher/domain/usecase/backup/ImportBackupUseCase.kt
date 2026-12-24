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
import com.eblan.launcher.domain.platform.AppWidgetHostWrapper
import com.eblan.launcher.domain.platform.ContentResolverWrapper
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.platform.IconKeyGenerator
import com.eblan.launcher.domain.platform.LauncherAppsWrapper
import com.eblan.launcher.domain.platform.ShortcutIntentWrapper
import com.eblan.launcher.domain.repository.BackupRepository
import com.eblan.launcher.domain.usecase.util.LauncherDataLock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.zip.ZipException
import javax.inject.Inject
import kotlin.uuid.Uuid

class ImportBackupUseCase @Inject constructor(
    private val backupRepository: BackupRepository,
    private val contentResolverWrapper: ContentResolverWrapper,
    private val fileManager: FileManager,
    private val iconKeyGenerator: IconKeyGenerator,
    private val appWidgetHostWrapper: AppWidgetHostWrapper,
    private val launcherAppsWrapper: LauncherAppsWrapper,
    private val previousSetupStore: PreviousSetupStore,
    private val shortcutIntentWrapper: ShortcutIntentWrapper,
    private val launcherDataLock: LauncherDataLock,
    @param:Dispatcher(EblanDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    /**
     * Replaces the current setup with the backup in [backupSource].
     *
     * The backup is read completely, and the current setup is saved, before anything is changed. Only one
     * import runs at a time.
     *
     * @param beforeRestore Called once the backup is read, as access to the file can end when the user leaves the
     * screen that opened it.
     */
    suspend operator fun invoke(
        backupSource: BackupSource,
        beforeRestore: suspend () -> Unit = {},
    ): ImportBackupResult = withContext(ioDispatcher) {
        previousSetupStore.mutex.withLock {
            importBackup(
                backupSource = backupSource,
                beforeRestore = beforeRestore,
            )
        }
    }

    private suspend fun importBackup(
        backupSource: BackupSource,
        beforeRestore: suspend () -> Unit,
    ): ImportBackupResult {
        val stagingDirectory = File(
            fileManager.getFilesDirectory(FileManager.BACKUPS_DIR),
            "staging",
        )

        return try {
            // Otherwise, this import would overwrite the setup that an interrupted one saved.
            previousSetupStore.finishPending()

            stagingDirectory.deleteRecursively()
            Files.createDirectories(stagingDirectory.toPath())

            val backupArchive = readBackupArchive(
                backupSource = backupSource,
                stagingDirectory = stagingDirectory,
            ) ?: return ImportBackupResult.InvalidFile

            if (getBackupVersion(backupArchive.json) > BACKUP_VERSION) {
                return ImportBackupResult.NewerVersion
            }

            val backup = backupJson.decodeFromString(Backup.serializer(), backupArchive.json)

            beforeRestore()

            launcherDataLock.mutex.withLock {
                withContext(NonCancellable) {
                    restoreBackup(
                        backup = backup,
                        isPreviousSetup = backupSource == BackupSource.PreviousSetup,
                        stagedIconFiles = backupArchive.iconFiles,
                        stagingDirectory = stagingDirectory,
                    )
                }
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

        BackupSource.PreviousSetup -> previousSetupStore.getFile().inputStream().use { currentInputStream ->
            readBackupArchive(
                inputStream = currentInputStream,
                iconsDirectory = stagingDirectory,
            )
        }
    }

    private suspend fun restoreBackup(
        backup: Backup,
        isPreviousSetup: Boolean,
        stagedIconFiles: Map<String, File>,
        stagingDirectory: File,
    ): ImportBackupResult {
        val currentLauncherData = backupRepository.getLauncherData()
        val profiles = launcherAppsWrapper.getProfiles(currentLauncherData.eblanApplicationInfos)

        val savedSetupFile = saveSetup(
            launcherData = currentLauncherData,
            profiles = profiles,
            directory = stagingDirectory,
        )

        val restoredLauncherData = restoreLauncherData(
            backup = backup.withSerialNumbersOf(profiles),
            current = currentLauncherData,
            availableContent = backupRepository.getAvailableContent(),
            iconPaths = moveToCustomIcons(stagedIconFiles),
            restoreApiKeys = isPreviousSetup,
            withSafeIntent = { currentShortcutIntentUri ->
                // Anyone can make a backup file, but the previous setup never leaves the launcher.
                if (isPreviousSetup) {
                    currentShortcutIntentUri
                } else {
                    shortcutIntentWrapper.withoutDirectCall(currentShortcutIntentUri)
                }
            },
            isWidgetBound = { currentWidgetGridItem ->
                appWidgetHostWrapper.isAppWidgetIdBound(
                    appWidgetId = currentWidgetGridItem.appWidgetId,
                    componentName = currentWidgetGridItem.componentName,
                )
            },
        )

        previousSetupStore.addPending(savedSetupFile)

        // If this fails, the pending setup is dropped the next time the store is used.
        backupRepository.replaceLauncherData(restoredLauncherData.launcherData)

        val restoredAppWidgetIds = restoredLauncherData.launcherData.appWidgetIds()

        restoredAppWidgetIds.forEach(appWidgetHostWrapper::markAppWidgetSizeOutdated)

        try {
            previousSetupStore.replaceWithPending(restoredAppWidgetIds)
        } catch (_: IOException) {
            // The setup is replaced already. The store tries again the next time it is used.
        }

        return ImportBackupResult.Success(restoredLauncherData.summary)
    }

    private fun saveSetup(
        launcherData: LauncherData,
        profiles: List<ProfileBackup>,
        directory: File,
    ): File {
        val setupFile = File(directory, "setup.zip")

        setupFile.outputStream().use { currentOutputStream ->
            writeBackupArchive(
                outputStream = currentOutputStream,
                backupArchive = createBackupArchive(
                    launcherData = launcherData,
                    createdAt = System.currentTimeMillis(),
                    profiles = profiles,
                    isPrivate = true,
                ),
            )
        }

        return setupFile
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
