package com.poggymane.vidyo.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A bottom sheet with a scrolling list of [PickerOption]s, opened at [initialOptionIndex].
 * With [opensFully], a tall sheet skips the half-open stage, which fits only a row or two in landscape.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickerSheet(
    title: String,
    onDismiss: () -> Unit,
    initialOptionIndex: Int = 0,
    opensFully: Boolean = false,
    options: LazyListScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = opensFully),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = initialOptionIndex),
            content = options,
        )
    }
}

@Composable
internal fun PickerOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    supportingText: String? = null,
) {
    ListItem(
        headlineContent = { Text(label) },
        supportingContent = supportingText?.let { text -> { Text(text) } },
        trailingContent = {
            if (isSelected) {
                Icon(Icons.Filled.Check, contentDescription = null)
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
