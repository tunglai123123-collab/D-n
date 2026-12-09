package vn.tung.player.library

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class GameRepositoryTest {
    private val uri = "content://vn.tung.player.test/tree/sample"

    @Test
    fun persistsMigrationAndSubsequentEdits() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        val firstJob = Job()
        val firstStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + firstJob),
            produceFile = { file },
        )
        try {
            val original = """[{"uri":"$uri","name":"Bản cũ","driver":"WineD3D","fps":"30","adaptive":false}]"""
            val repository = GameRepository(context.contentResolver, firstStore) { original }
            val graphics = GraphicsProfile(backend = "WineD3D", fps = "30", adaptive = false)
            assertEquals(
                LibraryEntry(Game(uri, "Bản cũ", graphics), FolderAccess.NEEDS_PERMISSION),
                repository.load().single(),
            )
            assertEquals(Game(uri, "Tên mới", graphics), repository.rename(uri, " Tên mới ").single().game)
        } finally {
            firstJob.cancelAndJoin()
        }

        val secondJob = Job()
        val secondStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + secondJob),
            produceFile = { file },
        )
        try {
            val reopened = GameRepository(context.contentResolver, secondStore) {
                error("Legacy data should only be read before migration")
            }
            assertEquals("Tên mới", reopened.load().single().game.name)
            assertEquals(emptyList<LibraryEntry>(), reopened.remove(uri))
            assertEquals(emptyList<LibraryEntry>(), reopened.load())
        } finally {
            secondJob.cancelAndJoin()
        }
    }

    @Test
    fun brokenLegacyDataCannotBeOverwrittenByLibraryMutations() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        val job = Job()
        val store = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file },
        )
        try {
            var legacy = """[{"uri":"$uri"}]"""
            val repository = GameRepository(context.contentResolver, store) { legacy }
            assertThrows(JSONException::class.java) { runBlocking { repository.load() } }
            assertThrows(JSONException::class.java) { runBlocking { repository.remove(uri) } }
            assertFalse(file.exists())

            legacy = """[{"uri":"$uri","name":"Đã phục hồi"}]"""
            assertEquals("Đã phục hồi", repository.load().single().game.name)
        } finally {
            job.cancelAndJoin()
        }
    }
}
