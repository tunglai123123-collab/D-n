package vn.tung.player.library

import java.io.IOException
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Test

class GameCodecTest {
    private val uri = "content://example.documents/tree/game"

    @Test
    fun preservesLegacySettingsAndCustomName() {
        val legacy = """
            [{"uri":"$uri","name":"Trò chơi","driver":"WineD3D","fps":"30",
              "resolution":"960x540","adaptive":false}]
        """.trimIndent()
        val expected = listOf(Game(uri, "Trò chơi", GraphicsProfile("WineD3D", "30", "960x540", false)))

        assertEquals(expected, decodeGames(legacy))
        assertEquals(expected, decodeGames(encodeGames(expected)))
    }

    @Test
    fun suppliesLegacyDefaultsForOptionalFields() {
        assertEquals(listOf(Game(uri, "Game")), decodeGames("""[{"uri":"$uri","name":"Game"}]"""))
    }

    @Test
    fun preservesSelectedExecutableAcrossSaveAndLoad() {
        val executable = GameExecutable("primary:Games/Sample/Game.exe", "Game.exe")
        val games = listOf(Game(uri, "Game", executable = executable))

        assertEquals(games, decodeGames(encodeGames(games)))
    }

    @Test(expected = JSONException::class)
    fun rejectsIncompleteLegacyData() {
        decodeGames("""[{"uri":"$uri"}]""")
    }

    @Test(expected = IOException::class)
    fun rejectsBytesAfterValidArray() {
        decodeGames("[] trailing")
    }

    @Test(expected = IOException::class)
    fun rejectsDuplicateTreeReferences() {
        decodeGames("""[{"uri":"$uri","name":"A"},{"uri":"$uri","name":"B"}]""")
    }
}
