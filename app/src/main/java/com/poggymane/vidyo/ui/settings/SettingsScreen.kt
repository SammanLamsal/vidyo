package com.poggymane.vidyo.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.poggymane.vidyo.R

/** The top of settings: lists the settings pages to choose from. */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    onOpenPlayerSettings: () -> Unit,
) {
    SettingsPage(title = stringResource(R.string.settings), onNavigateBack = onNavigateBack) {
        SettingsPageLink(
            icon = Icons.Outlined.Tune,
            title = stringResource(R.string.settings_general),
            summary = stringResource(R.string.settings_general_summary),
            onClick = onOpenGeneralSettings,
        )
        SettingsPageLink(
            icon = Icons.Outlined.PlayCircle,
            title = stringResource(R.string.settings_player),
            summary = stringResource(R.string.settings_player_summary),
            onClick = onOpenPlayerSettings,
        )
    }
}

@Composable
private fun SettingsPageLink(icon: ImageVector, title: String, summary: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        leadingContent = { Icon(imageVector = icon, contentDescription = null) },
        trailingContent = {
            Icon(imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
