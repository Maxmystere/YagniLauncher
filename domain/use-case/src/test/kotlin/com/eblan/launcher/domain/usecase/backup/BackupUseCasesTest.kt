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

import com.eblan.launcher.domain.model.backup.AvailableContent
import com.eblan.launcher.domain.model.backup.BackupSource
import com.eblan.launcher.domain.model.backup.ImportBackupResult
import com.eblan.launcher.domain.model.backup.ImportBackupSummary
import com.eblan.launcher.domain.model.backup.LauncherData
import com.eblan.launcher.domain.model.grid.WidgetGridItem
import com.eblan.launcher.domain.model.shortcutconfig.EblanShortcutConfig
import com.eblan.launcher.domain.model.userdata.AiOrganizerSettings
import com.eblan.launcher.domain.model.userdata.EblanActionType
import com.eblan.launcher.domain.model.userdata.IconSource
import com.eblan.launcher.domain.model.widget.EblanAppWidgetProviderInfo
import com.eblan.launcher.domain.platform.AppWidgetHostWrapper
import com.eblan.launcher.domain.platform.ContentResolverWrapper
import com.eblan.launcher.domain.platform.FileManager
import com.eblan.launcher.domain.platform.IconKeyGenerator
import com.eblan.launcher.domain.repository.BackupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class BackupUseCasesTest {

    @TempDir
    lateinit var tempDir: File

    private val backupFile get() = File(tempDir, "backup.zip")

    private val filesDirectory get() = File(tempDir, "files")

    private val deletedAppWidgetIds = mutableListOf<Int>()

    /** The app widget ids that work on the device. */
    private val boundAppWidgetIds = (1..10).toMutableSet()

    private val outdatedAppWidgetIds = mutableSetOf<Int>()

    @Test
    fun `restores everything except API keys and widget ids on another device`() = runTest {
        val exported = customizedLauncherData(File(tempDir, "old-device"))
        export(exported)
        File(tempDir, "old-device").deleteRecursively()
        val backupRepository = FakeBackupRepository(freshLauncherData(CAMERA, MAPS, MAIL))

        val summary = importSuccessfully(backupRepository)

        assertEquals(
            expectedOnAnotherDevice(customizedLauncherData(File(tempDir, "old-device"))),
            backupRepository.launcherData.withIconContents(),
        )
        assertEquals(emptySummary.copy(widgetsToSetUp = listOf("Clock")), summary)
        assertTrue(
            backupRepository.launcherData.iconPaths().all { currentPath ->
                File(currentPath).parentFile == File(filesDirectory, FileManager.CUSTOM_ICONS_DIR)
            },
        )
    }

    @Test
    fun `restores a backup made with the first version of the format`() = runTest {
        // Renaming a field or enum constant breaks existing backups. Do not update the sample to fix this.
        writeSample("/backup_v1.json")
        val backupRepository = FakeBackupRepository(freshLauncherData(CAMERA, MAPS, MAIL))

        val summary = importSuccessfully(backupRepository)

        val expected = expectedOnAnotherDevice(customizedLauncherData(File(tempDir, "expected")))
        assertEquals(
            expected.copy(gridItems = expected.gridItems.copy(widgetGridItems = emptyList())),
            backupRepository.launcherData.withIconContents(),
        )
        assertEquals(emptySummary.copy(missingWidgets = listOf("Clock")), summary)
    }

    @Test
    fun `restores a backup made with the first version that includes widgets`() = runTest {
        // Renaming a field or enum constant breaks existing backups. Do not update the sample to fix this.
        writeSample("/backup_v1_widgets.json")
        val backupRepository = FakeBackupRepository(freshLauncherData(CAMERA, MAPS, MAIL))

        importSuccessfully(backupRepository)

        assertEquals(
            expectedOnAnotherDevice(customizedLauncherData(File(tempDir, "expected"))),
            backupRepository.launcherData.withIconContents(),
        )
    }

    @Test
    fun `never exports API keys and keeps the ones on the device`() = runTest {
        val launcherData = customizedLauncherData(File(tempDir, "icons"))
        export(launcherData)
        val backupRepository = FakeBackupRepository(launcherData)

        val summary = importSuccessfully(backupRepository)

        assertFalse("secret" in readBackupJson())
        assertEquals(launcherData.userData, backupRepository.launcherData.userData)
        assertFalse(summary.areApiKeysRemoved)
    }

    @Test
    fun `removes an API key when the backup changes its server and brings it back on undo`() = runTest {
        export(customizedLauncherData(File(tempDir, "icons")))
        val current = freshLauncherData(CAMERA).let { currentLauncherData ->
            currentLauncherData.copy(
                userData = currentLauncherData.userData.copy(
                    aiOrganizerSettings = AiOrganizerSettings(
                        baseUrl = "https://mine.example",
                        apiKey = "my-key",
                    ),
                ),
            )
        }
        val backupRepository = FakeBackupRepository(current)

        val summary = importSuccessfully(backupRepository)

        assertEquals("", backupRepository.launcherData.userData.aiOrganizerSettings.apiKey)
        assertTrue(summary.areApiKeysRemoved)

        importSuccessfully(backupRepository, BackupSource.PreviousSetup)

        assertEquals(current, backupRepository.launcherData)
    }

    @Test
    fun `undo restores the previous setup and can be undone itself`() = runTest {
        export(freshLauncherData(CAMERA, MAPS, MAIL))
        val customized = customizedLauncherData(File(tempDir, "icons"))
        val backupRepository = FakeBackupRepository(customized)
        assertFalse(HasPreviousSetupUseCase(TestFileManager(filesDirectory), Dispatchers.Unconfined)())

        importSuccessfully(backupRepository)
        val imported = backupRepository.launcherData
        File(tempDir, "icons/custom").deleteRecursively()
        File(tempDir, "icons/shortcuts").deleteRecursively()

        assertTrue(HasPreviousSetupUseCase(TestFileManager(filesDirectory), Dispatchers.Unconfined)())
        importSuccessfully(backupRepository, BackupSource.PreviousSetup)

        assertEquals(
            normalized(customizedLauncherData(File(tempDir, "expected"))),
            backupRepository.launcherData.withIconContents(),
        )

        importSuccessfully(backupRepository, BackupSource.PreviousSetup)

        assertEquals(imported, backupRepository.launcherData)
    }

    @Test
    fun `leaves out applications and shortcuts that are not on this device`() = runTest {
        export(customizedLauncherData(File(tempDir, "icons")))
        val backupRepository = FakeBackupRepository(
            launcherData = freshLauncherData(MAPS),
            availableContent = availableContent.copy(eblanShortcutConfigs = emptyList()),
        )

        val summary = importSuccessfully(backupRepository)

        val launcherData = backupRepository.launcherData
        assertEquals(
            emptySummary.copy(
                skippedApplications = listOf("Photos"),
                skippedShortcuts = listOf("Compose", "Way home"),
                widgetsToSetUp = listOf("Clock"),
            ),
            summary,
        )
        assertEquals(listOf("maps"), launcherData.gridItems.applicationInfoGridItems.map { it.id })
        assertEquals(listOf(MAPS), launcherData.eblanApplicationInfos.map { it.componentName })
        assertEquals(listOf(MAPS), launcherData.eblanApplicationInfoTagCrossRefs.map { it.componentName })
    }

    @Test
    fun `resets drawer customizations of applications that are not in the backup`() = runTest {
        export(freshLauncherData(CAMERA))
        val backupRepository = FakeBackupRepository(customizedLauncherData(File(tempDir, "icons")))

        importSuccessfully(backupRepository)

        assertEquals(
            listOf(CAMERA, MAPS, MAIL).map(::eblanApplicationInfo),
            backupRepository.launcherData.eblanApplicationInfos,
        )
    }

    @Test
    fun `keeps the widgets that fit when the backup cannot restore any`() = runTest {
        val exported = freshLauncherData(CAMERA)
        export(
            exported.copy(
                gridItems = exported.gridItems.copy(
                    applicationInfoGridItems = listOf(applicationInfoGridItem("camera", CAMERA)),
                ),
            ),
        )
        writeZip(mapOf("backup.json" to readBackupJson().replaceOnce("\"widgetGridItems\":[],", "")))
        val backupRepository = FakeBackupRepository(
            launcherDataWithWidgets(
                widgetGridItem(id = "covered", appWidgetId = 1),
                widgetGridItem(id = "free", appWidgetId = 2).copy(startRow = 1),
                widgetGridItem(id = "outside", appWidgetId = 3).copy(startColumn = 4, startRow = 2),
                widgetGridItem(id = "removed page", appWidgetId = 4).copy(page = 1),
            ),
        )

        importSuccessfully(backupRepository)

        assertEquals(listOf("free" to 2), backupRepository.widgets())
    }

    @Test
    fun `moves current widgets to their place in the backup`() = runTest {
        val clock = widgetGridItem(id = "clock", appWidgetId = 1)
        val otherClock = widgetGridItem(id = "other clock", appWidgetId = 2).copy(startRow = 1)
        val newClock = widgetGridItem(id = "new clock", appWidgetId = 3).copy(startRow = 2)
        export(launcherDataWithWidgets(clock, otherClock, newClock))
        val backupRepository = FakeBackupRepository(
            launcherDataWithWidgets(
                widgetGridItem(id = "added later", appWidgetId = 5),
                otherClock.copy(startRow = 4, columnSpan = 4),
                clock.copy(startRow = 3),
            ),
        )

        val summary = importSuccessfully(backupRepository)

        assertEquals(
            listOf(clock, otherClock, newClock.copy(appWidgetId = 5)),
            backupRepository.launcherData.gridItems.widgetGridItems,
        )
        assertEquals(emptySummary, summary)
        assertEquals(setOf(1, 2, 5), outdatedAppWidgetIds)
    }

    @Test
    fun `does not reuse widgets that no longer work`() = runTest {
        val clock = widgetGridItem(id = "clock", appWidgetId = 1)
        export(launcherDataWithWidgets(clock))
        boundAppWidgetIds.remove(1)
        val backupRepository = FakeBackupRepository(launcherDataWithWidgets(clock))

        val summary = importSuccessfully(backupRepository)

        assertEquals(listOf("clock" to 0), backupRepository.widgets())
        assertEquals(emptySummary.copy(widgetsToSetUp = listOf("Clock")), summary)
    }

    @Test
    fun `leaves out widgets that are not installed or overlap`() = runTest {
        export(
            launcherDataWithWidgets(
                widgetGridItem(id = "clock", appWidgetId = 1),
                widgetGridItem(id = "overlap", appWidgetId = 2).copy(startColumn = 1, label = "Overlap"),
                widgetGridItem(id = "weather", appWidgetId = 3).copy(
                    startRow = 1,
                    componentName = "com.weather/.Widget",
                    label = "Weather",
                ),
            ),
        )
        val backupRepository = FakeBackupRepository(freshLauncherData(CAMERA))

        val summary = importSuccessfully(backupRepository)

        assertEquals(listOf("clock" to 0), backupRepository.widgets())
        assertEquals(
            emptySummary.copy(
                widgetsToSetUp = listOf("Clock"),
                missingWidgets = listOf("Overlap", "Weather"),
            ),
            summary,
        )
    }

    @Test
    fun `undo brings back replaced widgets and a later import deletes them`() = runTest {
        export(freshLauncherData(CAMERA))
        val current = launcherDataWithWidgets(widgetGridItem(id = "clock", appWidgetId = 1))
        val backupRepository = FakeBackupRepository(current)

        importSuccessfully(backupRepository)
        assertEquals(emptyList<Pair<String, Int>>(), backupRepository.widgets())
        assertEquals(emptyList<Int>(), deletedAppWidgetIds)

        importSuccessfully(backupRepository, BackupSource.PreviousSetup)
        assertEquals(current, backupRepository.launcherData)
        assertEquals(emptyList<Int>(), deletedAppWidgetIds)

        importSuccessfully(backupRepository)
        assertEquals(emptyList<Int>(), deletedAppWidgetIds)

        importSuccessfully(backupRepository)
        assertEquals(listOf(1), deletedAppWidgetIds)
    }

    @Test
    fun `undo asks to set up widgets that were deleted in the meantime`() = runTest {
        export(freshLauncherData(CAMERA))
        val backupRepository = FakeBackupRepository(
            launcherDataWithWidgets(widgetGridItem(id = "clock", appWidgetId = 1)),
        )
        importSuccessfully(backupRepository)
        boundAppWidgetIds.remove(1)

        val summary = importSuccessfully(backupRepository, BackupSource.PreviousSetup)

        assertEquals(listOf("clock" to 0), backupRepository.widgets())
        assertEquals(listOf("Clock"), summary.widgetsToSetUp)
    }

    @Test
    fun `keeps all widgets when nothing changed since the export`() = runTest {
        val launcherData = customizedLauncherData(File(tempDir, "icons"))
        export(launcherData)
        val backupRepository = FakeBackupRepository(launcherData)

        val summary = importSuccessfully(backupRepository)

        assertEquals(launcherData.gridItems.widgetGridItems, backupRepository.launcherData.gridItems.widgetGridItems)
        assertEquals(emptySummary, summary)
        assertEquals(emptyList<Int>(), deletedAppWidgetIds)
    }

    @Test
    fun `keeps current values for settings that are missing or unknown`() = runTest {
        export(customizedLauncherData(File(tempDir, "icons")))
        val json = readBackupJson()
            .replaceOnce("\"columns\":6,", "\"addedLater\":{\"value\":1},")
            .replaceOnce("\"theme\":\"System\"", "\"theme\":\"RemovedTheme\"")
            .replaceOnce("OpenNotificationPanelByReflection", "LockScreen")
        writeZip(mapOf("backup.json" to json))
        val backupRepository = FakeBackupRepository(freshLauncherData(CAMERA))

        importSuccessfully(backupRepository)

        val userData = backupRepository.launcherData.userData
        assertEquals(5, userData.homeSettings.columns)
        assertEquals(3, userData.homeSettings.pageCount)
        assertEquals(defaultUserData().generalSettings, userData.generalSettings)
        assertEquals(EblanActionType.None, userData.gestureSettings.swipeDown.eblanActionType)
        assertTrue(userData.iconsSettings.iconTint)
    }

    @Test
    fun `corrects grid sizes that would break the layout`() = runTest {
        export(customizedLauncherData(File(tempDir, "icons")))
        val json = readBackupJson()
            .replaceOnce("\"columns\":6,", "\"columns\":0,")
            .replaceOnce("\"pageCount\":3,", "\"pageCount\":-1,")
        writeZip(mapOf("backup.json" to json))
        val backupRepository = FakeBackupRepository(freshLauncherData(CAMERA))

        importSuccessfully(backupRepository)

        val homeSettings = backupRepository.launcherData.userData.homeSettings
        assertEquals(1, homeSettings.columns)
        assertEquals(1, homeSettings.pageCount)
        assertEquals(0, homeSettings.initialPage)
    }

    @Test
    fun `uses default icons when the icon pack is not installed`() = runTest {
        val exported = freshLauncherData()
        export(
            exported.copy(
                userData = exported.userData.copy(
                    iconsSettings = exported.userData.iconsSettings.copy(
                        iconSource = IconSource.IconPack,
                        iconPackPackageName = "com.camera",
                    ),
                ),
            ),
        )
        val withoutIconPack = FakeBackupRepository(freshLauncherData(MAPS))
        val withIconPack = FakeBackupRepository(freshLauncherData(CAMERA))

        assertTrue(importSuccessfully(withoutIconPack).isIconSourceMissing)
        assertFalse(importSuccessfully(withIconPack).isIconSourceMissing)

        assertEquals(exported.userData.iconsSettings, withoutIconPack.launcherData.userData.iconsSettings)
        assertEquals("com.camera", withIconPack.launcherData.userData.iconsSettings.iconPackPackageName)
    }

    @Test
    fun `rejects files that are not backups without changing anything`() = runTest {
        val launcherData = customizedLauncherData(File(tempDir, "icons"))
        export(launcherData)
        val backupBytes = backupFile.readBytes()

        val results = listOf<() -> Unit>(
            { backupFile.writeText("not a ZIP file") },
            { backupFile.writeBytes(ByteArray(0)) },
            { writeZip(mapOf("other.txt" to "text")) },
            { writeZip(mapOf("backup.json" to "{ broken")) },
            { writeZip(mapOf("backup.json" to "{}")) },
            { writeZip(mapOf("backup.json" to """{"version":1}""")) },
            { backupFile.writeBytes(backupBytes.copyOf(backupBytes.size / 4)) },
        ).map { writeFile ->
            writeFile()

            val backupRepository = FakeBackupRepository(launcherData)
            val importBackupResult = importBackupUseCase(backupRepository)(document)

            assertEquals(launcherData, backupRepository.launcherData)
            importBackupResult
        }

        assertEquals(List(6) { ImportBackupResult.InvalidFile }, results.dropLast(1))
        assertFalse(results.last() is ImportBackupResult.Success)
        assertFalse(HasPreviousSetupUseCase(TestFileManager(filesDirectory), Dispatchers.Unconfined)())
    }

    @Test
    fun `rejects backups from a newer version`() = runTest {
        writeZip(mapOf("backup.json" to """{"version":2,"settings":"changed"}"""))

        val importBackupResult = importBackupUseCase(FakeBackupRepository(freshLauncherData()))(document)

        assertEquals(ImportBackupResult.NewerVersion, importBackupResult)
    }

    @Test
    fun `never writes outside of the app directories`() = runTest {
        export(freshLauncherData(CAMERA))
        writeZip(
            mapOf(
                "backup.json" to readBackupJson(),
                "../../escaped" to "text",
                "icons/../../../escaped" to "text",
                "icons/1" to "icon",
            ),
        )

        importSuccessfully(FakeBackupRepository(freshLauncherData(CAMERA)))

        assertFalse(tempDir.walk().any { currentFile -> currentFile.name == "escaped" })
    }

    @Test
    fun `keeps the undo copy and the widgets when storing fails`() = runTest {
        export(freshLauncherData(CAMERA))
        val customized = customizedLauncherData(File(tempDir, "icons"))
        val backupRepository = FakeBackupRepository(customized)
        importSuccessfully(backupRepository)
        deletedAppWidgetIds.clear()
        val imported = backupRepository.launcherData
        backupRepository.failure = IOException("Disk is full")

        val importBackupResult = importBackupUseCase(backupRepository)(BackupSource.PreviousSetup)

        assertEquals(ImportBackupResult.Failed, importBackupResult)
        assertEquals(imported, backupRepository.launcherData)
        assertEquals(emptyList<Int>(), deletedAppWidgetIds)

        backupRepository.failure = null
        importSuccessfully(backupRepository, BackupSource.PreviousSetup)

        assertEquals(customized.userData, backupRepository.launcherData.userData)
    }

    @Test
    fun `reports when the backup cannot be written`() = runTest {
        val isExported = ExportBackupUseCase(
            backupRepository = FakeBackupRepository(freshLauncherData()),
            contentResolverWrapper = FileContentResolverWrapper(),
            ioDispatcher = Dispatchers.Unconfined,
        )(File(tempDir, "missing/backup.zip").path)

        assertFalse(isExported)
    }

    private val document get() = BackupSource.Document(backupFile.path)

    private suspend fun export(launcherData: LauncherData) {
        val isExported = ExportBackupUseCase(
            backupRepository = FakeBackupRepository(launcherData),
            contentResolverWrapper = FileContentResolverWrapper(),
            ioDispatcher = Dispatchers.Unconfined,
        )(backupFile.path)

        assertTrue(isExported)
    }

    private suspend fun importSuccessfully(
        backupRepository: BackupRepository,
        backupSource: BackupSource = document,
    ): ImportBackupSummary {
        val importBackupResult = importBackupUseCase(backupRepository)(backupSource)

        assertTrue(importBackupResult is ImportBackupResult.Success, importBackupResult.toString())

        return (importBackupResult as ImportBackupResult.Success).summary
    }

    private fun importBackupUseCase(backupRepository: BackupRepository) = ImportBackupUseCase(
        backupRepository = backupRepository,
        contentResolverWrapper = FileContentResolverWrapper(),
        fileManager = TestFileManager(filesDirectory),
        iconKeyGenerator = FakeIconKeyGenerator(),
        appWidgetHostWrapper = object : AppWidgetHostWrapper {
            override fun deleteAppWidgetId(appWidgetId: Int) {
                deletedAppWidgetIds.add(appWidgetId)
                boundAppWidgetIds.remove(appWidgetId)
            }

            override fun isAppWidgetIdBound(
                appWidgetId: Int,
                componentName: String,
            ): Boolean = appWidgetId in boundAppWidgetIds

            override fun markAppWidgetSizeOutdated(appWidgetId: Int) {
                outdatedAppWidgetIds.add(appWidgetId)
            }
        },
        ioDispatcher = Dispatchers.Unconfined,
    )

    private fun launcherDataWithWidgets(vararg widgetGridItems: WidgetGridItem): LauncherData {
        val launcherData = freshLauncherData(CAMERA)

        return launcherData.copy(
            gridItems = launcherData.gridItems.copy(widgetGridItems = widgetGridItems.toList()),
        )
    }

    private fun FakeBackupRepository.widgets(): List<Pair<String, Int>> = launcherData.gridItems.widgetGridItems
        .map { currentWidgetGridItem ->
            currentWidgetGridItem.id to currentWidgetGridItem.appWidgetId
        }

    /** Writes a backup file with a stored sample and the icons it refers to. */
    private fun writeSample(resourceName: String) {
        val json = checkNotNull(javaClass.getResource(resourceName)).readText()
        val icons = listOf(
            "custom/camera",
            "shortcuts/compose",
            "shortcuts/activity",
            "shortcuts/intent",
            "custom/folder",
            "custom/drawer-camera",
            "custom/drawer-folder",
        ).withIndex().associate { (index, name) ->
            "icons/$index" to "content of $name"
        }

        writeZip(mapOf("backup.json" to json) + icons)
    }

    private fun readBackupJson(): String = ZipFile(backupFile).use { currentZipFile ->
        currentZipFile.getInputStream(currentZipFile.getEntry("backup.json")).readBytes().decodeToString()
    }

    private fun writeZip(entries: Map<String, String>) {
        ZipOutputStream(backupFile.outputStream()).use { currentZipOutputStream ->
            entries.forEach { (name, text) ->
                currentZipOutputStream.putNextEntry(ZipEntry(name))
                currentZipOutputStream.write(text.encodeToByteArray())
                currentZipOutputStream.closeEntry()
            }
        }
    }

    private fun String.replaceOnce(
        oldValue: String,
        newValue: String,
    ): String {
        assertTrue(oldValue in this, "$oldValue is missing")

        return replaceFirst(oldValue, newValue)
    }

    /** What is left of [launcherData] on a device that never had its API keys, widget ids, and icon cache. */
    private fun expectedOnAnotherDevice(launcherData: LauncherData): LauncherData {
        val userData = launcherData.userData

        return normalized(
            launcherData.copy(
                userData = userData.copy(
                    aiOrganizerSettings = userData.aiOrganizerSettings.copy(apiKey = ""),
                    iconsSettings = userData.iconsSettings.copy(
                        aiIconsSettings = userData.iconsSettings.aiIconsSettings.copy(apiKey = ""),
                    ),
                ),
                gridItems = launcherData.gridItems.copy(
                    widgetGridItems = launcherData.gridItems.widgetGridItems.map { currentWidgetGridItem ->
                        currentWidgetGridItem.copy(appWidgetId = 0)
                    },
                ),
            ),
        )
    }

    /** Applies the order, tag ids, and application icons that a restore results in. */
    private fun normalized(launcherData: LauncherData): LauncherData {
        val newTagIds = launcherData.eblanApplicationInfoTags.withIndex().associate { (index, currentTag) ->
            currentTag.id to index + 1L
        }

        return launcherData.copy(
            gridItems = launcherData.gridItems.copy(
                applicationInfoGridItems = launcherData.gridItems.applicationInfoGridItems.map { currentGridItem ->
                    currentGridItem.copy(icon = null)
                },
                folderGridItems = launcherData.gridItems.folderGridItems.reversed(),
            ),
            folderEblanApplicationInfos = launcherData.folderEblanApplicationInfos.reversed(),
            eblanApplicationInfoTags = launcherData.eblanApplicationInfoTags.map { currentTag ->
                currentTag.copy(id = newTagIds.getValue(currentTag.id))
            },
            eblanApplicationInfoTagCrossRefs = launcherData.eblanApplicationInfoTagCrossRefs
                .map { currentCrossRef ->
                    currentCrossRef.copy(id = newTagIds.getValue(currentCrossRef.id))
                },
        ).withIconContents()
    }

    private fun LauncherData.iconPaths(): List<String> = buildList {
        mapIcons { currentPath ->
            currentPath.also(::add)
        }
    }

    private fun LauncherData.withIconContents(): LauncherData = mapIcons { currentPath ->
        File(currentPath).readText()
    }

    private fun LauncherData.mapIcons(transform: (String) -> String): LauncherData = copy(
        gridItems = gridItems.copy(
            applicationInfoGridItems = gridItems.applicationInfoGridItems.map { currentGridItem ->
                currentGridItem.copy(customIcon = currentGridItem.customIcon?.let(transform))
            },
            shortcutInfoGridItems = gridItems.shortcutInfoGridItems.map { currentGridItem ->
                currentGridItem.copy(icon = currentGridItem.icon?.let(transform))
            },
            shortcutConfigGridItems = gridItems.shortcutConfigGridItems.map { currentGridItem ->
                currentGridItem.copy(
                    activityIcon = currentGridItem.activityIcon?.let(transform),
                    shortcutIntentIcon = currentGridItem.shortcutIntentIcon?.let(transform),
                )
            },
            folderGridItems = gridItems.folderGridItems.map { currentGridItem ->
                currentGridItem.copy(icon = currentGridItem.icon?.let(transform))
            },
        ),
        eblanApplicationInfos = eblanApplicationInfos.map { currentEblanApplicationInfo ->
            currentEblanApplicationInfo.copy(customIcon = currentEblanApplicationInfo.customIcon?.let(transform))
        },
        folderEblanApplicationInfos = folderEblanApplicationInfos.map { currentFolder ->
            currentFolder.copy(icon = currentFolder.icon?.let(transform))
        },
    )

    private class FakeBackupRepository(
        var launcherData: LauncherData,
        private val availableContent: AvailableContent = Companion.availableContent,
    ) : BackupRepository {
        var failure: IOException? = null

        override suspend fun getLauncherData(): LauncherData = launcherData

        override suspend fun getAvailableContent(): AvailableContent = availableContent

        override suspend fun replaceLauncherData(launcherData: LauncherData) {
            failure?.let { currentFailure -> throw currentFailure }

            this.launcherData = launcherData
        }
    }

    private class FileContentResolverWrapper : ContentResolverWrapper {
        override suspend fun openInputStream(uri: String): ByteArray = File(uri).readBytes()

        override suspend fun <T> readFrom(
            uri: String,
            block: (InputStream) -> T,
        ): T = File(uri).inputStream().use(block)

        override suspend fun <T> writeTo(
            uri: String,
            block: (OutputStream) -> T,
        ): T = File(uri).outputStream().use(block)
    }

    private class TestFileManager(private val rootDirectory: File) : FileManager {
        override suspend fun getFilesDirectory(name: String): File = File(rootDirectory, name).apply { mkdirs() }

        override suspend fun updateAndGetFilePath(
            directory: File,
            name: String,
            byteArray: ByteArray,
        ): String = error("Not used")

        override suspend fun deleteDirectory(directory: File): Boolean = error("Not used")
    }

    private class FakeIconKeyGenerator : IconKeyGenerator {
        override suspend fun getActivityIconKey(
            serialNumber: Long,
            componentName: String,
        ): String = error("Not used")

        override suspend fun getShortcutIconKey(
            serialNumber: Long,
            packageName: String,
            id: String,
        ): String = error("Not used")

        override suspend fun getWidgetPreviewKey(
            serialNumber: Long,
            componentName: String,
        ): String = error("Not used")

        override suspend fun getHashedName(name: String): String = "hashed-$name"
    }

    private companion object {
        val emptySummary = ImportBackupSummary(
            skippedApplications = emptyList(),
            skippedShortcuts = emptyList(),
            widgetsToSetUp = emptyList(),
            missingWidgets = emptyList(),
            areApiKeysRemoved = false,
            isIconSourceMissing = false,
        )

        val availableContent = AvailableContent(
            eblanShortcutInfos = emptyList(),
            eblanShortcutConfigs = listOf(
                EblanShortcutConfig(
                    componentName = "com.maps/.Directions",
                    packageName = "com.maps",
                    serialNumber = 0L,
                    activityIcon = null,
                    activityLabel = null,
                    applicationIcon = null,
                    applicationLabel = null,
                ),
            ),
            eblanAppWidgetProviderInfos = listOf(
                EblanAppWidgetProviderInfo(
                    componentName = "com.clock/.Widget",
                    serialNumber = 0L,
                    configure = null,
                    packageName = "com.clock",
                    targetCellWidth = 2,
                    targetCellHeight = 1,
                    minWidth = 0,
                    minHeight = 0,
                    resizeMode = 0,
                    minResizeWidth = 0,
                    minResizeHeight = 0,
                    maxResizeWidth = 0,
                    maxResizeHeight = 0,
                    preview = null,
                    applicationIcon = null,
                    applicationLabel = null,
                    lastUpdateTime = 0L,
                    label = null,
                    description = null,
                ),
            ),
            aiIconsNames = emptySet(),
        )
    }
}
