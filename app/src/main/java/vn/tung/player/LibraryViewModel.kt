package vn.tung.player

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import vn.tung.player.library.GameExecutable
import vn.tung.player.library.GameRepository
import vn.tung.player.library.LibraryEntry

data class LibraryUiState(
    val entries: List<LibraryEntry>? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GameRepository(application)
    private val current = MutableStateFlow(LibraryUiState())
    val state = current.asStateFlow()
    private val operations = Mutex()
    private var pending = 0

    init {
        refresh()
    }

    fun refresh() = updateLibrary("Không thể đọc thư viện. Dữ liệu hiện có được giữ lại.") {
        repository.load()
    }

    fun selectFolder(uri: Uri, original: String?) =
        updateLibrary("Không thể dùng thư mục này. Hãy chọn thư mục có quyền đọc và chưa thuộc game khác.") {
            if (original == null) repository.add(uri) else repository.reconnect(original, uri)
        }

    fun rename(uri: String, name: String) = updateLibrary("Không thể đổi tên game.") {
        repository.rename(uri, name)
    }

    fun selectExecutable(uri: String, executable: GameExecutable) =
        updateLibrary("Không lưu được tệp chạy. Hãy kiểm tra lại quyền đọc thư mục.") {
            repository.selectExecutable(uri, executable)
        }

    fun remove(uri: String) = updateLibrary("Không thể cập nhật thư viện. Hãy tải lại để kiểm tra.") {
        repository.remove(uri)
    }

    private fun updateLibrary(error: String, operation: suspend () -> List<LibraryEntry>) {
        pending++
        current.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                operations.withLock {
                    try {
                        current.value = LibraryUiState(entries = operation(), busy = true)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        current.update { it.copy(error = error) }
                    }
                }
            } finally {
                pending--
                current.update { it.copy(busy = pending > 0) }
            }
        }
    }
}
