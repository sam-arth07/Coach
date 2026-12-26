package com.example.coach.designsystem.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.example.coach.designsystem.theme.CoachTheme

/** Searches the list below it while typing. */
@Composable
fun CoachSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    CoachTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = placeholder,
        leadingIcon = {
            Icon(imageVector = Lucide.Search, contentDescription = null, tint = CoachTheme.colors.textSecondary)
        },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(imageVector = Lucide.X, contentDescription = "Clear search", tint = CoachTheme.colors.textSecondary)
                }
            }
        },
        modifier = modifier.fillMaxWidth()
    )
}
