package com.poggymane.vidyo.data.storage

import kotlinx.serialization.Serializable

/** A folder inside a document tree the user granted access to through the system folder picker. */
@Serializable
data class FolderLocation(
    val treeUri: String,
    val documentId: String,
    val displayName: String,
)
