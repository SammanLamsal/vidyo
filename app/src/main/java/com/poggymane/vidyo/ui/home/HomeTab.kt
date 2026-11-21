package com.poggymane.vidyo.ui.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.ui.graphics.vector.ImageVector
import com.poggymane.vidyo.R

enum class HomeTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    Browse(R.string.tab_browse, Icons.Outlined.Folder),
    Recent(R.string.tab_recent, Icons.Outlined.History),
}
