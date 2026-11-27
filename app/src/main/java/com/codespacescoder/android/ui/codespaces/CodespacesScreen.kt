package com.codespacescoder.android.ui.codespaces

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codespacescoder.android.domain.model.CodeSpace
import com.codespacescoder.android.ui.components.CodeSpaceCard
import com.codespacescoder.android.ui.components.ErrorStateView
import com.codespacescoder.android.ui.components.LoadingView

@Composable
fun CodespacesScreen(
    onOpenEditor: (name: String) -> Unit = {},
    viewModel: CodespacesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<CodeSpace?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }) {
                Text(text = "+")
            }
        },
    ) { padding ->
        when {
            state.loading && state.codespaces.isEmpty() -> LoadingView()
            state.error != null && state.codespaces.isEmpty() -> ErrorStateView(
                message = state.error!!.message,
                onRetry = { viewModel.load() },
            )
            state.codespaces.isEmpty() -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(text = "Keine Codespaces vorhanden.")
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.codespaces, key = { it.name }) { space ->
                    CodeSpaceCard(
                        space = space,
                        onStart = { viewModel.start(space.name) },
                        onStop = { viewModel.stop(space.name) },
                        onDelete = { deleteTarget = space },
                        onOpen = { onOpenEditor(space.name) },
                    )
                }
            }
        }
    }

    if (showCreate) {
        CreateCodespaceDialog(
            onDismiss = { showCreate = false },
            onConfirm = { owner, repo, ref ->
                viewModel.create(owner, repo, ref)
                showCreate = false
            },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(text = "Codespace löschen?") },
            text = { Text(text = "${target.name} wird dauerhaft gelöscht.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(target.name)
                    deleteTarget = null
                }) { Text(text = "Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(text = "Abbrechen") }
            },
        )
    }
}

@Composable
private fun CreateCodespaceDialog(
    onDismiss: () -> Unit,
    onConfirm: (owner: String, repo: String, ref: String?) -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf("") }
    val valid = fullName.trim().contains('/')
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Neuer Codespace") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(text = "Repository (owner/repo)") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = ref,
                    onValueChange = { ref = it },
                    label = { Text(text = "Branch (optional)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = {
                    val parts = fullName.trim().split('/')
                    onConfirm(parts[0], parts[1], ref.trim().ifBlank { null })
                },
            ) { Text(text = "Erstellen") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "Abbrechen") }
        },
    )
}