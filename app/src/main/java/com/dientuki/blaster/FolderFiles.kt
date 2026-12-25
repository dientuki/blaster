package com.dientuki.blaster

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.dientuki.blaster.tags.songFormatOf

class Listing(val files: List<ScanFile>, val failed: List<Subfolder>)

private val columns = arrayOf(
    Document.COLUMN_DOCUMENT_ID,
    Document.COLUMN_DISPLAY_NAME,
    Document.COLUMN_MIME_TYPE,
    Document.COLUMN_SIZE,
    Document.COLUMN_LAST_MODIFIED,
)

// Spec 007, REQ-9
fun addressOf(folder: String, path: String): Uri = DocumentsContract.buildDocumentUriUsingTree(Uri.parse(folder), path)

// Spec 006, REQ-4 NFR-5 NFR-6
class FolderFiles(context: Context) {
    private val resolver = context.contentResolver

    fun list(folder: Uri): Listing {
        val address = folder.toString()
        val files = mutableListOf<ScanFile>()
        val failed = mutableListOf<Subfolder>()
        val pending = ArrayDeque(listOf(DocumentsContract.getTreeDocumentId(folder)))
        while (pending.isNotEmpty()) {
            val directory = pending.removeLast()
            val listed = query(folder, directory) { row ->
                val id = row.getString(0)
                val name = row.getString(1).orEmpty()
                when {
                    name.startsWith('.') -> Unit
                    row.getString(2) == Document.MIME_TYPE_DIR -> pending.addLast(id)
                    songFormatOf(name) != null ->
                        files += ScanFile(address, id, row.getLong(3), row.getLong(4))
                }
            }
            if (!listed) failed += Subfolder(address, directory)
        }
        return Listing(files, failed)
    }

    fun open(file: ScanFile): ParcelFileDescriptor? =
        resolver.openFileDescriptor(addressOf(file.folder, file.path), "r")

    private fun query(folder: Uri, directory: String, onRow: (Cursor) -> Unit): Boolean =
        try {
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(folder, directory)
            resolver.query(children, columns, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) onRow(cursor)
                true
            } == true
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
}
