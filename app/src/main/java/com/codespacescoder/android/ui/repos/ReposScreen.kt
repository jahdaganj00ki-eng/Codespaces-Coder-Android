package com.codespacescoder.android.ui.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.codespacescoder.android.ui.components.ErrorStateView
import com.codespacescoder.android.ui.components.LoadingView

@Composable
fun ReposScreen(
    onOpenCodespaces: (owner: String, repo: String) -> Unit = { _, _ -> },
    viewModel: ReposViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when {
        state.loading && state.repos.isEmpty() -> LoadingView()
        state.error != null && state.repos.isEmpty() -> ErrorStateView(
            message = state.error!!.message,
            onRetry = { viewModel.load() },
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.repos, key = { it.id }) { repo ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCodespaces(repo.owner, repo.name) }
                        .padding(vertical = 8.dp),
                ) {
                    Text(text = repo.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${repo.defaultBranch}${if (repo.private) " · privat" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                HorizontalDivider()
            }
        }
    }
}