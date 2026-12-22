package com.poggymane.vidyo.data.storage

import android.content.ContentResolver
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads folders and videos from the document trees granted through the system folder picker. */
class DocumentTreeRepository(private val contentResolver: ContentResolver) {

    suspend fun rootFolders(): List<FolderLocation> = withContext(Dispatchers.IO) {
        contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .mapNotNull { permission -> rootFolderOf(permission.uri) }
            .sortedWith(compareBy(NaturalOrderComparator) { it.displayName })
    }

    /** Returns false if the provider refused to persist access, e.g. because its grant limit was reached. */
    suspend fun addRoot(treeUri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /** Gives up access to the root's document tree. No files are deleted. */
    suspend fun removeRoot(root: FolderLocation) = withContext(Dispatchers.IO) {
        try {
            contentResolver.releasePersistableUriPermission(
                root.treeUri.toUri(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            // Access was already revoked, so there is nothing left to release.
        }
    }

    suspend fun listSubfolders(folder: FolderLocation): List<FolderLocation> =
        queryChildren(folder)
            .filter { it.mimeType == Document.MIME_TYPE_DIR }
            .map { FolderLocation(folder.treeUri, it.documentId, it.displayName) }

    suspend fun listVideos(folder: FolderLocation): List<VideoFile> {
        val treeUri = folder.treeUri.toUri()
        return queryChildren(folder)
            .filter { it.mimeType.startsWith("video/") }
            .map { entry ->
                val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.documentId)
                VideoFile(documentUri.toString(), entry.displayName)
            }
    }

    private fun rootFolderOf(treeUri: Uri): FolderLocation? {
        val documentId = DocumentsContract.getTreeDocumentId(treeUri)
        val documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
        val displayName = queryDocuments(documentUri).firstOrNull()?.displayName ?: return null
        return FolderLocation(treeUri.toString(), documentId, displayName)
    }

    private suspend fun queryChildren(folder: FolderLocation): List<DocumentEntry> =
        withContext(Dispatchers.IO) {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                folder.treeUri.toUri(),
                folder.documentId,
            )
            queryDocuments(childrenUri).sortedWith(compareBy(NaturalOrderComparator) { it.displayName })
        }

    private fun queryDocuments(uri: Uri): List<DocumentEntry> {
        val projection = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
        )
        // A folder that was deleted or whose access was revoked is treated as empty.
        val cursor = try {
            contentResolver.query(uri, projection, null, null, null)
        } catch (_: SecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } ?: return emptyList()

        return cursor.use { rows ->
            buildList {
                while (rows.moveToNext()) {
                    rows.toDocumentEntry()?.let(::add)
                }
            }
        }
    }

    /** Providers may leave columns null; such rows can't be shown or opened, so they are skipped. */
    private fun Cursor.toDocumentEntry(): DocumentEntry? {
        val documentId = getString(0) ?: return null
        val displayName = getString(1) ?: return null
        val mimeType = getString(2) ?: return null
        return DocumentEntry(documentId, displayName, mimeType)
    }

    private data class DocumentEntry(
        val documentId: String,
        val displayName: String,
        val mimeType: String,
    )
}
