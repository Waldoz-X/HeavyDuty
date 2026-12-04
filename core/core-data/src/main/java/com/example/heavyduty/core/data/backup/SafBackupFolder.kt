package com.example.heavyduty.core.data.backup

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.system.ErrnoException
import android.system.OsConstants
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.repository.BackupFolder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The folder the user picked with the system's folder picker. The app keeps access to that folder
 * only — no storage permission, nothing else on the phone is visible — and works the same on
 * internal storage, an SD card or a cloud app that offers its folders there.
 */
@Singleton
class SafBackupFolder @Inject constructor(@param:ApplicationContext context: Context) : BackupFolder {

    private val resolver: ContentResolver = context.contentResolver

    override suspend fun adopt(folderUri: String): String = io {
        val tree = Uri.parse(folderUri)
        guarded { resolver.takePersistableUriPermission(tree, READ_WRITE) }
        guarded { displayName(tree) } ?: throw BackupFolderException(BackupFailureReason.FOLDER_MISSING)
    }

    override suspend fun release(folderUri: String) = io {
        runCatching { resolver.releasePersistableUriPermission(Uri.parse(folderUri), READ_WRITE) }
        Unit
    }

    override suspend fun list(folderUri: String): List<String> = io { children(usable(folderUri)).map { it.second } }

    override suspend fun write(folderUri: String, name: String, content: String) = io {
        val tree = usable(folderUri)
        val created = guarded { DocumentsContract.createDocument(resolver, folderDocument(tree), MIME_JSON, name) }
            ?: throw BackupFolderException(BackupFailureReason.FOLDER_MISSING)
        try {
            guarded {
                resolver.openOutputStream(created, "wt")?.use { it.write(content.toByteArray()) }
                    ?: throw FileNotFoundException(created.toString())
            }
        } catch (e: BackupFolderException) {
            // No half-written copy left behind to be mistaken for a good one.
            runCatching { DocumentsContract.deleteDocument(resolver, created) }
            throw e
        }
    }

    override suspend fun delete(folderUri: String, name: String) = io {
        val tree = usable(folderUri)
        children(tree).filter { it.second == name }.forEach { (documentId, _) ->
            guarded { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, documentId)) }
        }
    }

    /** The folder's tree, once it's known the app still has access to it. */
    private fun usable(folderUri: String): Uri {
        val tree = Uri.parse(folderUri)
        val granted = resolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission }
        if (!granted) throw BackupFolderException(BackupFailureReason.NO_PERMISSION)
        return tree
    }

    private fun folderDocument(tree: Uri): Uri =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    private fun displayName(tree: Uri): String? =
        resolver.query(folderDocument(tree), arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    /** (document id, name) of each file directly in the folder. */
    private fun children(tree: Uri): List<Pair<String, String>> = guarded {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        resolver.query(childrenUri, arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1)) } }
            ?: throw FileNotFoundException(tree.toString())
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    private companion object {
        const val MIME_JSON = "application/json"
        const val READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}

/**
 * What the storage throws, as a reason the user can act on. Providers differ: a deleted folder is
 * a FileNotFoundException on one and an IllegalArgumentException on another.
 */
private inline fun <T> guarded(block: () -> T): T = try {
    block()
} catch (e: SecurityException) {
    throw BackupFolderException(BackupFailureReason.NO_PERMISSION, e)
} catch (e: FileNotFoundException) {
    throw BackupFolderException(BackupFailureReason.FOLDER_MISSING, e)
} catch (e: IllegalArgumentException) {
    throw BackupFolderException(BackupFailureReason.FOLDER_MISSING, e)
} catch (e: IOException) {
    throw BackupFolderException(if (e.isNoSpace()) BackupFailureReason.NO_SPACE else BackupFailureReason.OTHER, e)
}

private fun Throwable.isNoSpace(): Boolean = generateSequence(this) { it.cause }.any { cause ->
    (cause as? ErrnoException)?.errno == OsConstants.ENOSPC || cause.message?.contains("ENOSPC") == true
}
