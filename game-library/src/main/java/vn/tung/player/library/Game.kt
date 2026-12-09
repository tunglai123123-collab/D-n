package vn.tung.player.library

data class GraphicsProfile(
    val backend: String = "DXVK",
    val fps: String = "60",
    val resolution: String = "1280x720",
    val adaptive: Boolean = true,
)

data class GameExecutable(val documentId: String, val displayName: String)

data class Game(
    val uri: String,
    val name: String,
    val graphics: GraphicsProfile = GraphicsProfile(),
    val executable: GameExecutable? = null,
)

enum class FolderAccess { AVAILABLE, NEEDS_PERMISSION, UNAVAILABLE }

data class LibraryEntry(val game: Game, val access: FolderAccess)
