package com.codespacescoder.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.codespacescoder.android.domain.model.CodeSpaceState

@Composable
fun StatusChip(state: CodeSpaceState, modifier: Modifier = Modifier) {
    val background = when (state) {
        CodeSpaceState.RUNNING, CodeSpaceState.AVAILABLE -> Color(0xFF2E7D32)
        CodeSpaceState.STARTING, CodeSpaceState.CREATED -> Color(0xFFF9A825)
        CodeSpaceState.STOPPING, CodeSpaceState.SHUTTING_DOWN, CodeSpaceState.DELETING -> Color(0xFFEF6C00)
        CodeSpaceState.STOPPED, CodeSpaceState.DELETED -> Color(0xFF616161)
        CodeSpaceState.FAILED -> Color(0xFFC62828)
        CodeSpaceState.UNKNOWN -> Color(0xFF9E9E9E)
    }
    Text(
        text = state.name,
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .background(background, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}