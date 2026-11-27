package com.codespacescoder.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.domain.model.CodeSpaceState

@Composable
fun CodeSpaceCard(
    space: CodeSpace,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = space.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = space.repoFullName ?: "unbekanntes Repository",
                style = MaterialTheme.typography.bodySmall,
            )
            StatusChip(state = space.state, modifier = Modifier.padding(top = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (space.state.canStart) {
                    OutlinedButton(onClick = onStart) { Text(text = "Start") }
                }
                if (space.state.canStop) {
                    OutlinedButton(onClick = onStop) { Text(text = "Stop") }
                }
                TextButton(onClick = onOpen) { Text(text = "Öffnen") }
                TextButton(onClick = onDelete) { Text(text = "Löschen") }
            }
        }
    }
}

private val CodeSpaceState.canStart: Boolean
    get() = this == CodeSpaceState.STOPPED || this == CodeSpaceState.FAILED ||
        this == CodeSpaceState.UNKNOWN || this == CodeSpaceState.DELETED

private val CodeSpaceState.canStop: Boolean
    get() = this == CodeSpaceState.RUNNING || this == CodeSpaceState.AVAILABLE ||
        this == CodeSpaceState.STARTING || this == CodeSpaceState.CREATED