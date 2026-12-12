package com.example.taskplanner.ui.projects

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.taskplanner.R
import com.example.taskplanner.ui.components.DeleteButton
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
            ScreenMessage(errorMessage, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), isError = true)
        }
        when {
            projects == null && errorMessage == null -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(24.dp)
            )
            projects?.isEmpty() == true -> ScreenMessage(R.string.projects_empty, Modifier.padding(16.dp))
            projects != null -> LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(projects, key = { it.id }) { project ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.openEditor(project) }, enabled = !state.isWorking) {
                                    Text(stringResource(R.string.action_edit))
                                }
                                DeleteButton(
                                    onClick = { viewModel.requestDeletion(project) },
                                    enabled = !state.isWorking
                                )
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = viewModel::changeName,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        label = { Text(stringResource(R.string.project_name)) },
                        enabled = !state.isWorking,
                        isError = state.showNameError,
                        supportingText = if (state.showNameError) {
                            { Text(stringResource(R.string.project_name_required)) }
                        } else null
                    )
                    if (errorMessage != null) {
                        ScreenMessage(errorMessage, isError = true)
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
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.project_delete_confirmation, project.name))
                    if (errorMessage != null) {
                        ScreenMessage(errorMessage, isError = true)
                    }
                }
            },
            confirmButton = {
                DeleteButton(onClick = viewModel::confirmDeletion, enabled = !state.isWorking)
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialog, enabled = !state.isWorking) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            }
        )
    }
}
