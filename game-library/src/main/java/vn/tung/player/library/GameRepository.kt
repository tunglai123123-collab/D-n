package vn.tung.player.library

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

private val Context.libraryStore by preferencesDataStore("game_library")
private val gamesKey = stringPreferencesKey("games")
private val pendingReleaseKey = stringSetPreferencesKey("pending_release")
private val libraryLock = Mutex()

class GameRepository internal constructor(
    private val resolver: ContentResolver,
    private val store: DataStore<Preferences>,
    private val readLegacyJson: () -> String?,
) {
    constructor(context: Context) : this(
        context.applicationContext.contentResolver,
        context.applicationContext.libraryStore,
        {
            context.applicationContext.getSharedPreferences("library", Context.MODE_PRIVATE)
                .getString("games", "[]")
        },
    )

    suspend fun load(): List<LibraryEntry> = libraryTransaction {
        entries(readGames())
    }

    suspend fun add(uri: Uri): List<LibraryEntry> = libraryTransaction {
        val games = readGames()
        val name = takeReadableFolder(uri)
        val updated = if (games.any { it.uri == uri.toString() }) {
            games
        } else {
            games + Game(uri.toString(), name)
        }
        saveGames(updated, acquired = uri)
        entries(updated)
    }

    suspend fun reconnect(original: String, uri: Uri): List<LibraryEntry> =
        libraryTransaction {
            val games = readGames()
            val replacement = uri.toString()
            require(games.any { it.uri == original })
            require(replacement == original || games.none { it.uri == replacement })
            takeReadableFolder(uri)
            val updated = games.map { game ->
                if (game.uri == original && replacement != original) {
                    game.copy(uri = replacement, executable = null)
                } else {
                    game
                }
            }
            if (replacement == original) {
                saveGames(updated, acquired = uri)
            } else {
                saveGames(updated, release = original, acquired = uri)
            }
            entries(updated)
        }

    suspend fun rename(uri: String, name: String): List<LibraryEntry> = libraryTransaction {
        val normalized = name.trim()
        require(normalized.isNotEmpty() && normalized.length <= 120 && normalized.none(Char::isISOControl))
        val updated = readGames().map { game ->
            if (game.uri == uri) game.copy(name = normalized) else game
        }
        saveGames(updated)
        entries(updated)
    }

    suspend fun selectExecutable(uri: String, executable: GameExecutable): List<LibraryEntry> =
        libraryTransaction {
            require(executable.documentId.isNotBlank() && executable.documentId.length <= 4096)
            require(executable.displayName.endsWith(".exe", ignoreCase = true))
            require(executable.displayName.length <= 255 && executable.displayName.none(Char::isISOControl))
            val games = readGames()
            require(games.any { it.uri == uri } && hasReadGrant(Uri.parse(uri)))
            val updated = games.map { game ->
                if (game.uri == uri) game.copy(executable = executable) else game
            }
            saveGames(updated)
            entries(updated)
        }

    suspend fun remove(uri: String): List<LibraryEntry> = libraryTransaction {
        val updated = readGames().filterNot { it.uri == uri }
        saveGames(updated, release = uri)
        entries(updated)
    }

    private suspend fun <T> libraryTransaction(action: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            libraryLock.withLock { action() }
        }

    private suspend fun readGames(): List<Game> {
        val saved = store.data.first()[gamesKey]
        if (saved != null) {
            val games = decodeGames(saved)
            releasePending()
            return games
        }
        val games = decodeGames(readLegacyJson() ?: throw IOException())
        saveGames(games)
        return games
    }

    private suspend fun saveGames(
        games: List<Game>,
        release: String? = null,
        acquired: Uri? = null,
    ) {
        store.edit { values ->
            values[gamesKey] = encodeGames(games)
            var pending = values[pendingReleaseKey].orEmpty()
            if (release != null) pending = pending + release
            if (acquired != null) pending = pending - acquired.toString()
            values[pendingReleaseKey] = pending
        }
        releasePending()
    }

    private suspend fun takeReadableFolder(uri: Uri): String {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT && DocumentsContract.isTreeUri(uri))
        // Journal a new grant before acquiring it. If import is interrupted, the next
        // library transaction can release it without touching unrelated SAF grants.
        if (!hasReadGrant(uri)) {
            store.edit { values ->
                values[pendingReleaseKey] = values[pendingReleaseKey].orEmpty() + uri.toString()
            }
        }
        return try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            folderName(uri) ?: throw IOException()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            releasePending()
            throw error
        }
    }

    private suspend fun releasePending() {
        val pending = store.data.first()[pendingReleaseKey].orEmpty()
        if (pending.isEmpty()) return
        val active = decodeGames(store.data.first()[gamesKey] ?: "[]").mapTo(mutableSetOf()) { it.uri }
        val cleared = pending.filter { value ->
            if (value in active) return@filter true
            val uri = Uri.parse(value)
            if (!hasReadGrant(uri)) return@filter true
            try {
                resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                true
            } catch (_: SecurityException) {
                !hasReadGrant(uri)
            }
        }
        if (cleared.isNotEmpty()) {
            store.edit { it[pendingReleaseKey] = it[pendingReleaseKey].orEmpty() - cleared.toSet() }
        }
    }

    private fun hasReadGrant(uri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }

    private fun entries(games: List<Game>): List<LibraryEntry> {
        val grants = resolver.persistedUriPermissions.filter { it.isReadPermission }
            .mapTo(mutableSetOf()) { it.uri }
        return games.map { game ->
            val uri = Uri.parse(game.uri)
            val access = when {
                uri !in grants -> FolderAccess.NEEDS_PERMISSION
                canReadFolder(uri) -> FolderAccess.AVAILABLE
                else -> FolderAccess.UNAVAILABLE
            }
            LibraryEntry(game, access)
        }
    }

    private fun canReadFolder(uri: Uri): Boolean = try {
        folderName(uri) != null
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IllegalStateException) {
        false
    }

    private fun folderName(uri: Uri): String? {
        val document = DocumentsContract.buildDocumentUriUsingTree(
            uri,
            DocumentsContract.getTreeDocumentId(uri),
        )
        val nameColumn = DocumentsContract.Document.COLUMN_DISPLAY_NAME
        val typeColumn = DocumentsContract.Document.COLUMN_MIME_TYPE
        return resolver.query(document, arrayOf(nameColumn, typeColumn), null, null, null)
            ?.use { cursor ->
                if (!cursor.moveToFirst() ||
                    cursor.getString(cursor.getColumnIndexOrThrow(typeColumn)) !=
                    DocumentsContract.Document.MIME_TYPE_DIR
                ) return@use null
                cursor.getString(cursor.getColumnIndexOrThrow(nameColumn))
                    ?.trim()?.filterNot(Char::isISOControl)?.take(120)
                    ?.takeIf(String::isNotBlank) ?: "Game"
            }
    }
}

internal fun decodeGames(source: String): List<Game> {
    val tokens = JSONTokener(source)
    val array = tokens.nextValue() as? JSONArray ?: throw IOException()
    if (tokens.nextClean() != '\u0000') throw IOException()
    val games = List(array.length()) { index ->
        val item = array.getJSONObject(index)
        Game(
            uri = item.getString("uri"),
            name = item.getString("name"),
            executable = item.optJSONObject("executable")?.let {
                GameExecutable(it.getString("documentId"), it.getString("displayName"))
            },
            graphics = GraphicsProfile(
                backend = item.optString("driver", "DXVK"),
                fps = item.optString("fps", "60"),
                resolution = item.optString("resolution", "1280x720"),
                adaptive = item.optBoolean("adaptive", true),
            ),
        )
    }
    if (games.map { it.uri }.toSet().size != games.size) throw IOException()
    return games
}

internal fun encodeGames(games: List<Game>): String = JSONArray().apply {
    games.forEach { game ->
        put(JSONObject()
            .put("uri", game.uri)
            .put("name", game.name)
            .put("driver", game.graphics.backend)
            .put("fps", game.graphics.fps)
            .put("resolution", game.graphics.resolution)
            .put("adaptive", game.graphics.adaptive)
            .put("executable", game.executable?.let {
                JSONObject().put("documentId", it.documentId).put("displayName", it.displayName)
            }))
    }
}.toString()
