package com.daguwar.planted.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SafBackupRepository(
    private val context: Context,
    private val backupRepository: BackupRepository
) {

    private val prefs = context.getSharedPreferences("backup", Context.MODE_PRIVATE)

    fun pickFolderIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
        addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        )
    }

    fun saveFolderUri(uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        prefs.edit().putString(KEY_FOLDER_URI, uri.toString()).apply()
    }

    fun getFolderUri(): Uri? = prefs.getString(KEY_FOLDER_URI, null)?.let { Uri.parse(it) }

    fun clearFolder() {
        getFolderUri()?.let {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        prefs.edit().remove(KEY_FOLDER_URI).apply()
    }

    fun folderDisplayName(): String? {
        val uri = getFolderUri() ?: return null
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME))
            } else {
                null
            }
        }
    }

    suspend fun saveBackupToFolder(): String? = withContext(Dispatchers.IO) {
        val treeUri = getFolderUri() ?: return@withContext null
        val file = backupRepository.exportJson()
        val resolver = context.contentResolver
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocumentId)
        val documentUri = DocumentsContract.createDocument(
            resolver,
            childrenUri,
            "application/json",
            file.name
        ) ?: return@withContext null
        resolver.openOutputStream(documentUri)?.use { output ->
            output.write(file.readBytes())
        }
        file.name
    }

    suspend fun listBackups(): List<Pair<String, Uri>> = withContext(Dispatchers.IO) {
        val treeUri = getFolderUri() ?: return@withContext emptyList()
        val treeDocumentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocumentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        val result = mutableListOf<Pair<String, Uri>>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val documentId = cursor.getString(0)
                val name = cursor.getString(1)
                if (name.startsWith("planted-backup")) {
                    result += name to DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                }
            }
        }
        result.sortedByDescending { it.first }
    }

    companion object {
        private const val KEY_FOLDER_URI = "folder_uri"
    }
}
