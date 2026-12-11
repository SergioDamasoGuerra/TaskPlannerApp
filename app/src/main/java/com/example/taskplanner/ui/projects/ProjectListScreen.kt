package com.example.taskplanner.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.ui.components.ScreenMessage

@Composable
fun ProjectListScreen(state: ProjectListState, viewModel: ProjectListViewModel) {
    val projects = state.projects
    val errorMessage = when (state.error) {
        ProjectError.LOAD -> R.string.projects_load_failed
        ProjectError.SAVE -> R.string.project_save_failed
        ProjectError.DELETE -> R.string.project_delete_failed
        ProjectError.MISSING -> R.string.project_missing
        null -> null
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Button(
            onClick = { viewModel.openEditor() },
            enabled = projects != null && !state.isWorking,
            modifier = Modifier.align(Alignment.End).padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(stringResource(R.string.project_new))
        }

        if (errorMessage != null && state.draft == null && state.pendingDeletion == null) {
            ScreenMessage(errorMessage)
        }
        when {
            projects == null && errorMessage == null -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(24.dp)
            )
            projects?.isEmpty() == true -> ScreenMessage(R.string.projects_empty)
            projects != null -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects, key = { it.id }) { project ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            Row {
                                TextButton(onClick = { viewModel.openEditor(project) }, enabled = !state.isWorking) {
                                    Text(stringResource(R.string.action_edit))
                                }
                                TextButton(onClick = { viewModel.requestDeletion(project) }, enabled = !state.isWorking) {
                                    Text(stringResource(R.string.action_delete))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.draft?.let { draft ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(stringResource(if (draft.id == null) R.string.project_new else R.string.project_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = viewModel::changeName,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.project_name)) },
                        enabled = !state.isWorking,
                        isError = state.showNameError,
                        supportingText = if (state.showNameError) {
                            { Text(stringResource(R.string.project_name_required)) }
                        } else null
                    )
                    if (errorMessage != null) {
                        Text(stringResource(errorMessage), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::save, enabled = !state.isWorking) {
                    Text(stringResource(R.string.project_save))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog, enabled = !state.isWorking) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }

    state.pendingDeletion?.let { project ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDialog,
            title = { Text(stringResource(R.string.project_delete_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.project_delete_confirmation, project.name))
                    if (errorMessage != null) {
                        Text(stringResource(errorMessage), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeletion, enabled = !state.isWorking) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog, enabled = !state.isWorking) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}
