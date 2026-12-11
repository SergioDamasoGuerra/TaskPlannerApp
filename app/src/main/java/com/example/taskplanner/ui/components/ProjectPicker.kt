package com.example.taskplanner.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.taskplanner.R
import com.example.taskplanner.data.local.ProjectEntity

@Composable
fun ProjectPicker(
    label: String,
    noneLabel: String,
    projects: List<ProjectEntity>?,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = projects?.firstOrNull { it.id == selectedId }?.name ?: noneLabel
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = enabled && !projects.isNullOrEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (projects == null) stringResource(R.string.projects_loading) else selectedName)
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text(noneLabel) },
                    onClick = {
                        expanded = false
                        onSelect(null)
                    }
                )
                projects.orEmpty().forEach { project ->
                    DropdownMenuItem(
                        text = { Text(project.name) },
                        onClick = {
                            expanded = false
                            onSelect(project.id)
                        }
                    )
                }
            }
        }
    }
}
