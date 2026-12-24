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
package com.eblan.launcher.feature.settings.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eblan.launcher.designsystem.component.EblanDialog
import com.eblan.launcher.designsystem.icon.EblanLauncherIcons
import com.eblan.launcher.designsystem.theme.EblanShapes
import com.eblan.launcher.designsystem.theme.EblanSpacing
import com.eblan.launcher.domain.model.backup.BackupSource
import com.eblan.launcher.domain.model.backup.ImportBackupResult
import com.eblan.launcher.domain.model.backup.ImportBackupSummary
import com.eblan.launcher.feature.settings.backup.model.BackupOutcome
import com.eblan.launcher.feature.settings.backup.model.BackupSettingsUiState
import com.eblan.launcher.ui.local.LocalWidgetSetup
import com.eblan.launcher.ui.settings.SettingsColumnItem
import java.time.LocalDate
import com.eblan.launcher.common.R as commonR

private const val BACKUP_MIME_TYPE = "application/zip"

@Composable
internal fun BackupSettingsRoute(
    modifier: Modifier = Modifier,
    viewModel: BackupSettingsViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit,
) {
    val backupSettingsUiState by viewModel.backupSettingsUiState.collectAsStateWithLifecycle()

    BackupSettingsScreen(
        modifier = modifier,
        backupSettingsUiState = backupSettingsUiState,
        onNavigateUp = onNavigateUp,
        onExportBackup = viewModel::exportBackup,
        onImportBackup = viewModel::importBackup,
        onDismissOutcome = viewModel::dismissOutcome,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupSettingsScreen(
    modifier: Modifier = Modifier,
    backupSettingsUiState: BackupSettingsUiState,
    onNavigateUp: () -> Unit,
    onExportBackup: (String) -> Unit,
    onImportBackup: (BackupSource) -> Unit,
    onDismissOutcome: () -> Unit,
) {
    var pendingImportUri by rememberSaveable { mutableStateOf<String?>(null) }

    var showUndoDialog by rememberSaveable { mutableStateOf(false) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri ->
        uri?.let { currentUri ->
            onExportBackup(currentUri.toString())
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        pendingImportUri = uri?.toString()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(text = stringResource(commonR.string.backup_and_restore))
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = EblanLauncherIcons.ArrowBack,
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
        ) {
            if (backupSettingsUiState.isRunning) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            BackupActions(
                hasPreviousSetup = backupSettingsUiState.hasPreviousSetup,
                onExport = {
                    if (!backupSettingsUiState.isRunning) {
                        createDocumentLauncher.launch("yagni-launcher-backup-${LocalDate.now()}.zip")
                    }
                },
                onImport = {
                    if (!backupSettingsUiState.isRunning) {
                        // File managers do not agree on the type of ZIP files, so allow all of them.
                        openDocumentLauncher.launch(arrayOf("*/*"))
                    }
                },
                onUndo = {
                    if (!backupSettingsUiState.isRunning) {
                        showUndoDialog = true
                    }
                },
            )
        }
    }

    pendingImportUri?.let { currentPendingImportUri ->
        ReplaceSetupDialog(
            text = stringResource(R.string.import_confirmation),
            onDismissRequest = {
                pendingImportUri = null
            },
            onReplace = {
                pendingImportUri = null
                onImportBackup(BackupSource.Document(currentPendingImportUri))
            },
        )
    }

    if (showUndoDialog) {
        ReplaceSetupDialog(
            text = stringResource(R.string.undo_confirmation),
            onDismissRequest = {
                showUndoDialog = false
            },
            onReplace = {
                showUndoDialog = false
                onImportBackup(BackupSource.PreviousSetup)
            },
        )
    }

    backupSettingsUiState.outcome?.let { currentOutcome ->
        OutcomeDialog(
            outcome = currentOutcome,
            onDismissRequest = onDismissOutcome,
        )
    }
}

@Composable
private fun BackupActions(
    modifier: Modifier = Modifier,
    hasPreviousSetup: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onUndo: () -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .fillMaxSize()
            .padding(EblanSpacing.large),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        SettingsColumnItem(
            // Content
            title = stringResource(R.string.export_backup),
            subtitle = stringResource(R.string.export_backup_subtitle),
            // Layout
            shape = EblanShapes.first,
            // Actions
            onClick = onExport,
        )

        SettingsColumnItem(
            // Content
            title = stringResource(R.string.import_backup),
            subtitle = stringResource(R.string.import_backup_subtitle),
            // Layout
            shape = if (hasPreviousSetup) EblanShapes.middle else EblanShapes.last,
            // Actions
            onClick = onImport,
        )

        if (hasPreviousSetup) {
            SettingsColumnItem(
                // Content
                title = stringResource(R.string.undo_last_import),
                subtitle = stringResource(R.string.undo_last_import_subtitle),
                // Layout
                shape = EblanShapes.last,
                // Actions
                onClick = onUndo,
            )
        }

        Text(
            modifier = Modifier.padding(EblanSpacing.large),
            text = stringResource(R.string.backup_description),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ReplaceSetupDialog(
    text: String,
    onDismissRequest: () -> Unit,
    onReplace: () -> Unit,
) {
    EblanDialog(onDismissRequest = onDismissRequest) {
        Text(
            text = stringResource(R.string.replace_current_setup),
            style = MaterialTheme.typography.titleLarge,
        )

        Text(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )

        Row(modifier = Modifier.align(Alignment.End)) {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(commonR.string.cancel))
            }

            TextButton(onClick = onReplace) {
                Text(text = stringResource(R.string.replace))
            }
        }
    }
}

@Composable
private fun OutcomeDialog(
    outcome: BackupOutcome,
    onDismissRequest: () -> Unit,
) {
    val importBackupResult = (outcome as? BackupOutcome.Imported)?.importBackupResult

    val hasWidgetsToSetUp = importBackupResult is ImportBackupResult.Success &&
        importBackupResult.summary.widgetsToSetUp.isNotEmpty()

    val widgetSetup = LocalWidgetSetup.current

    EblanDialog(onDismissRequest = onDismissRequest) {
        Text(
            text = when {
                importBackupResult is ImportBackupResult.Success -> stringResource(R.string.import_succeeded)
                importBackupResult != null -> stringResource(R.string.import_backup)
                else -> stringResource(R.string.export_backup)
            },
            style = MaterialTheme.typography.titleLarge,
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(EblanSpacing.medium),
        ) {
            outcome.messages().forEach { currentMessage ->
                Text(
                    text = currentMessage,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Row(modifier = Modifier.align(Alignment.End)) {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(commonR.string.okay))
            }

            if (hasWidgetsToSetUp) {
                TextButton(
                    onClick = {
                        onDismissRequest()
                        widgetSetup(null)
                    },
                ) {
                    Text(text = stringResource(R.string.set_up_widgets))
                }
            }
        }
    }
}

@Composable
private fun BackupOutcome.messages(): List<String> = when (this) {
    is BackupOutcome.Exported -> listOf(
        stringResource(if (isSuccessful) R.string.export_succeeded else R.string.export_failed),
    )

    is BackupOutcome.Imported -> when (importBackupResult) {
        is ImportBackupResult.Success -> importBackupResult.summary.messages()
        ImportBackupResult.InvalidFile -> listOf(stringResource(R.string.invalid_backup))
        ImportBackupResult.NewerVersion -> listOf(stringResource(R.string.newer_backup))
        ImportBackupResult.Failed -> listOf(stringResource(R.string.import_failed))
    }
}

@Composable
private fun ImportBackupSummary.messages(): List<String> = listOfNotNull(
    labelList(
        title = stringResource(R.string.skipped_applications),
        labels = skippedApplications,
    ),
    labelList(
        title = stringResource(R.string.skipped_shortcuts),
        labels = skippedShortcuts,
    ),
    labelList(
        title = stringResource(R.string.widgets_to_set_up),
        labels = widgetsToSetUp,
    ),
    labelList(
        title = stringResource(R.string.missing_widgets),
        labels = missingWidgets,
    ),
    stringResource(R.string.api_keys_removed).takeIf { areApiKeysRemoved },
    stringResource(R.string.icon_source_missing).takeIf { isIconSourceMissing },
).ifEmpty {
    listOf(stringResource(R.string.everything_restored))
}

private fun labelList(
    title: String,
    labels: List<String>,
): String? = if (labels.isEmpty()) {
    null
} else {
    labels.joinToString(
        separator = "\n",
        prefix = "$title\n",
    ) { currentLabel ->
        "• $currentLabel"
    }
}
