package com.poggymane.vidyo.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.poggymane.vidyo.R

data class LongPressMenuItem(val label: String, val onClick: () -> Unit)

/** Clickable content that opens a menu of further actions when held. */
@Composable
fun LongPressMenuBox(
    onClick: () -> Unit,
    menuItems: List<LongPressMenuItem>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.combinedClickable(
            onLongClickLabel = stringResource(R.string.show_more_actions),
            onLongClick = { isMenuOpen = true },
            onClick = onClick,
        ),
    ) {
        content()
        DropdownMenu(
            expanded = isMenuOpen,
            onDismissRequest = { isMenuOpen = false },
            offset = MENU_OFFSET,
        ) {
            menuItems.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label) },
                    onClick = {
                        isMenuOpen = false
                        item.onClick()
                    },
                )
            }
        }
    }
}

/** Lines the menu up with the row content instead of the screen edge. */
private val MENU_OFFSET = DpOffset(x = 16.dp, y = 0.dp)
