package vn.tung.player.windows

import android.content.ContentResolver
import android.net.Uri
import android.os.CancellationSignal
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class WindowsExecutable(
    val documentId: String,
    val name: String,
    val architecture: WindowsArchitecture,
    val unityLayout: Boolean,
)

data class WindowsFolderReport(
    val executables: List<WindowsExecutable>,
    val incomplete: Boolean,
)

class WindowsFolderInspector(private val resolver: ContentResolver) {
    suspend fun inspect(tree: Uri): WindowsFolderReport = withContext(Dispatchers.IO) {
        require(tree.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(tree))
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(
            tree,
            DocumentsContract.getTreeDocumentId(tree),
        )
        val rows = readChildren(children)
        val directories = rows.items.filter { it.directory }.mapTo(mutableSetOf()) { it.name.lowercase() }
        val candidates = rows.items.filter { item ->
            !item.directory && item.name.endsWith(".exe", ignoreCase = true) &&
                item.id.isNotBlank() && item.id.length <= 4096 &&
                item.name.length <= 255 && item.name.none(Char::isISOControl)
        }
        var incomplete = rows.incomplete || candidates.size > MAX_EXECUTABLES
        val executables = candidates.take(MAX_EXECUTABLES).mapNotNull { item ->
            currentCoroutineContext().ensureActive()
            val document = DocumentsContract.buildDocumentUriUsingTree(tree, item.id)
            val architecture = try {
                val input = resolver.openInputStream(document) ?: throw IOException("Could not open document")
                input.use(PeHeader::read)
            } catch (_: IOException) {
                incomplete = true
                null
            }
            architecture?.let {
                val unityDirectory = item.name.dropLast(4).lowercase() + "_data"
                val unityLayout = unityDirectory in directories
                WindowsExecutable(item.id, item.name, it, unityLayout)
            }
        }
        WindowsFolderReport(executables.sortedWith(compareBy({ !it.unityLayout }, { it.name.lowercase() })), incomplete)
    }

    private suspend fun readChildren(children: Uri): DirectoryRows = suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        try {
            val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE)
            val rows = resolver.query(children, columns, null, null, null, signal)?.use { cursor ->
                val idIndex = cursor.getColumnIndexOrThrow(columns[0])
                val nameIndex = cursor.getColumnIndexOrThrow(columns[1])
                val mimeIndex = cursor.getColumnIndexOrThrow(columns[2])
                val entries = mutableListOf<DirectoryEntry>()
                var examined = 0
                while (examined < MAX_DIRECTORY_ENTRIES && cursor.moveToNext()) {
                    examined++
                    val id = cursor.getString(idIndex) ?: continue
                    val name = cursor.getString(nameIndex) ?: continue
                    entries.add(DirectoryEntry(id, name, cursor.getString(mimeIndex) == Document.MIME_TYPE_DIR))
                }
                DirectoryRows(entries, examined == MAX_DIRECTORY_ENTRIES && cursor.moveToNext())
            } ?: throw IOException("Could not read folder")
            continuation.resume(rows)
        } catch (error: Exception) {
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }

    private data class DirectoryRows(val items: List<DirectoryEntry>, val incomplete: Boolean)
    private data class DirectoryEntry(val id: String, val name: String, val directory: Boolean)

    private companion object {
        const val MAX_DIRECTORY_ENTRIES = 512
        const val MAX_EXECUTABLES = 24
    }
}
