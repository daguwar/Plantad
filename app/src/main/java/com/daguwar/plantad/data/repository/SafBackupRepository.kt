package com.daguwar.plantad.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.daguwar.plantad.data.photo.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class SafBackupRepository(
    private val context: Context,
    private val backupRepository: BackupRepository,
    private val plantRepository: PlantRepository,
    private val photoStore: PhotoStore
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
        val childrenUri = childrenUri(treeUri)
        val documentUri = DocumentsContract.createDocument(
            resolver,
            childrenUri,
            "application/json",
            file.name
        ) ?: return@withContext null
        resolver.openOutputStream(documentUri)?.use { output ->
            output.write(file.readBytes())
        }
        savePhotos(treeUri)
        file.name
    }

    private suspend fun savePhotos(treeUri: Uri) {
        val photosDirUri = findChild(treeUri, PHOTOS_DIR, DocumentsContract.Document.MIME_TYPE_DIR)
            ?: createChildDir(treeUri, PHOTOS_DIR)
            ?: return
        val plants = plantRepository.getAllPlants()
        for (plant in plants) {
            val fileName = plant.photoFileName ?: continue
            val source = photoStore.photoFile(fileName)
            if (!source.exists()) continue
            val target = DocumentsContract.createDocument(
                context.contentResolver,
                photosDirUri,
                "image/jpeg",
                sanitize(plant.name) + ".jpg"
            ) ?: continue
            context.contentResolver.openOutputStream(target)?.use { out ->
                out.write(source.readBytes())
            }
        }
    }

    suspend fun restoreLatest(): String = withContext(Dispatchers.IO) {
        val treeUri = getFolderUri() ?: return@withContext "No backup folder chosen yet."
        val latest = listBackups().firstOrNull()
            ?: return@withContext "No backup found in the chosen folder."
        val imported = backupRepository.importJson(latest.second)
        val photosDirUri = findChild(treeUri, PHOTOS_DIR, DocumentsContract.Document.MIME_TYPE_DIR)
        if (photosDirUri != null) {
            val targetDir = File(context.filesDir, "photos").apply { mkdirs() }
            for ((name, newId) in imported) {
                val photoDoc = findChildIn(photosDirUri, sanitize(name) + ".jpg") ?: continue
                val bytes = context.contentResolver.openInputStream(photoDoc)?.readBytes() ?: continue
                val fileName = "$newId.jpg"
                File(targetDir, fileName).writeBytes(bytes)
                plantRepository.setPhotoFileName(newId, fileName)
            }
        }
        "Restored ${imported.size} plant(s)."
    }

    suspend fun listBackups(): List<Pair<String, Uri>> = withContext(Dispatchers.IO) {
        val treeUri = getFolderUri() ?: return@withContext emptyList()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        val result = mutableListOf<Pair<String, Uri>>()
        context.contentResolver.query(childrenUri(treeUri), projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val documentId = cursor.getString(0)
                val name = cursor.getString(1)
                if (name.startsWith("plantad-backup")) {
                    result += name to DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                }
            }
        }
        result.sortedByDescending { it.first }
    }

    private fun childrenUri(treeUri: Uri): Uri =
        DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )

    private fun findChild(treeUri: Uri, name: String, mimeType: String): Uri? {
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val selection = "${DocumentsContract.Document.COLUMN_DISPLAY_NAME} = ? AND ${DocumentsContract.Document.COLUMN_MIME_TYPE} = ?"
        context.contentResolver.query(
            childrenUri(treeUri),
            projection,
            selection,
            arrayOf(name, mimeType),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(0))
            }
        }
        return null
    }

    private fun findChildIn(dirUri: Uri, name: String): Uri? {
        val dirDocId = DocumentsContract.getDocumentId(dirUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(dirUri, dirDocId)
        val projection = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val selection = "${DocumentsContract.Document.COLUMN_DISPLAY_NAME} = ?"
        context.contentResolver.query(childrenUri, projection, selection, arrayOf(name), null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                return DocumentsContract.buildDocumentUriUsingTree(dirUri, cursor.getString(0))
            }
        }
        return null
    }

    private fun createChildDir(treeUri: Uri, name: String): Uri? =
        DocumentsContract.createDocument(
            context.contentResolver,
            childrenUri(treeUri),
            DocumentsContract.Document.MIME_TYPE_DIR,
            name
        )

    private fun sanitize(name: String): String =
        name.replace(Regex("[^A-Za-z0-9-_]"), "_")

    companion object {
        private const val KEY_FOLDER_URI = "folder_uri"
        private const val PHOTOS_DIR = "photos"
    }
}
