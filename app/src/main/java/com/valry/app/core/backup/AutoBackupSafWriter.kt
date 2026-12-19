package com.valry.app.core.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import com.valry.app.domain.backup.AutoBackupPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoBackupSafWriter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun hasPersistedWritePermission(treeUriString: String): Boolean {
        if (treeUriString.isBlank()) return false
        val targetUri = treeUriString.toUri()
        return context.contentResolver.persistedUriPermissions.any { perm ->
            perm.uri == targetUri && perm.isReadPermission && perm.isWritePermission
        }
    }

    fun persistFolderPermission(uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
    }

    fun writeRollingBackup(
        treeUriString: String,
        jsonContent: String,
    ): Result<Int> = runCatching {
        require(treeUriString.isNotBlank()) { "Folder backup belum dipilih." }
        if (!hasPersistedWritePermission(treeUriString)) {
            throw SecurityException("Izin folder backup sudah dicabut. Pilih ulang folder backup.")
        }

        val resolver = context.contentResolver
        val treeUri = treeUriString.toUri()
        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        val bytes = jsonContent.toByteArray(Charsets.UTF_8)

        val children = listDirectChildren(treeUri, parentDocId)
        val plan = AutoBackupPolicy.buildRotationPlan(children.keys)

        // Remove any leftover temp file from an interrupted prior run.
        plan.staleTempFilesToDelete.forEach { name ->
            children[name]?.let { docId ->
                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                runCatching { DocumentsContract.deleteDocument(resolver, uri) }
            }
        }

        val tempUri = DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            "application/octet-stream",
            plan.tempFileName,
        ) ?: throw IOException("Gagal membuat berkas sementara di folder backup.")

        try {
            resolver.openOutputStream(tempUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IOException("Gagal menulis isi backup ke folder yang dipilih.")
        } catch (err: Throwable) {
            runCatching { DocumentsContract.deleteDocument(resolver, tempUri) }
            throw err
        }

        // Rotate existing latest -> prev only after the new snapshot finished writing cleanly.
        val refreshed = listDirectChildren(treeUri, parentDocId)
        val latestDocId = refreshed[plan.latestFileName]
        val prevDocId = refreshed[plan.prevFileName]
        if (plan.deletePrevBeforeRotate && prevDocId != null) {
            val prevUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, prevDocId)
            runCatching { DocumentsContract.deleteDocument(resolver, prevUri) }
        }
        if (plan.renameLatestToPrev && latestDocId != null) {
            val latestUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, latestDocId)
            val renamedPrev = runCatching {
                DocumentsContract.renameDocument(resolver, latestUri, plan.prevFileName)
            }.getOrNull()
            if (renamedPrev == null) {
                // Fallback if provider forbids renaming existing JSON files: remove old latest after writing prev.
                runCatching {
                    val prevBytes = resolver.openInputStream(latestUri)?.use { it.readBytes() }
                    if (prevBytes != null && prevBytes.isNotEmpty()) {
                        val recreatedPrev = DocumentsContract.createDocument(
                            resolver,
                            parentDocUri,
                            "application/json",
                            plan.prevFileName,
                        )
                        if (recreatedPrev != null) {
                            resolver.openOutputStream(recreatedPrev, "wt")?.use { out ->
                                out.write(prevBytes)
                                out.flush()
                            }
                        }
                    }
                    DocumentsContract.deleteDocument(resolver, latestUri)
                }
            }
        }

        val renamedLatest = runCatching {
            DocumentsContract.renameDocument(resolver, tempUri, plan.latestFileName)
        }.getOrNull()
        if (renamedLatest == null) {
            // Fallback for providers that disallow renaming .tmp -> .json.
            val finalUri = DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                "application/json",
                plan.latestFileName,
            ) ?: throw IOException("Gagal menyimpan berkas backup terbaru.")
            resolver.openOutputStream(finalUri, "wt")?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IOException("Gagal menyelesaikan penulisan backup terbaru.")
            runCatching { DocumentsContract.deleteDocument(resolver, tempUri) }
        }

        bytes.size
    }

    private fun listDirectChildren(treeUri: Uri, parentDocId: String): Map<String, String> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        )
        val map = LinkedHashMap<String, String>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (idIdx >= 0 && nameIdx >= 0) {
                    val docId = cursor.getString(idIdx)
                    val displayName = cursor.getString(nameIdx)
                    if (!docId.isNullOrBlank() && !displayName.isNullOrBlank()) {
                        map[displayName] = docId
                    }
                }
            }
        }
        return map
    }
}
