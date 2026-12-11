package com.example.taskplanner.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun ScreenLink(
    @StringRes label: Int,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(stringResource(label))
    }
}

@Composable
fun ScreenMessage(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        modifier = Modifier.padding(24.dp),
        style = MaterialTheme.typography.bodyLarge
    )
}
