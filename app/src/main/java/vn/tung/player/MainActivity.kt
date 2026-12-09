package vn.tung.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import vn.tung.player.library.FolderAccess
import vn.tung.player.library.LibraryEntry

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val library = ViewModelProvider(this)[LibraryViewModel::class.java]
        setContent {
            TungPlayerTheme {
                LibraryScreen(library)
            }
        }
    }
}

@Composable
private fun TungPlayerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        android.os.Build.VERSION.SDK_INT >= 31 && dark -> dynamicDarkColorScheme(context)
        android.os.Build.VERSION.SDK_INT >= 31 -> dynamicLightColorScheme(context)
        dark -> darkColorScheme(primary = Color(0xFF80D8BF))
        else -> lightColorScheme(primary = Color(0xFF006B58))
    }
    MaterialTheme(colorScheme = colors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LibraryScreen(library: LibraryViewModel) {
    val state by library.state.collectAsStateWithLifecycle()
    val entries = state.entries
    var help by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var reconnect by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val original = reconnect
        reconnect = null
        if (uri != null) library.selectFolder(uri, original)
    }

    BackHandler(help || selected != null) {
        if (help) help = false else selected = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (help) "Hướng dẫn" else if (selected != null) "Chi tiết game" else "Tung Player") },
                navigationIcon = {
                    if (help || selected != null) {
                        TextButton(onClick = { if (help) help = false else selected = null }) {
                            Text("Quay lại")
                        }
                    }
                },
                actions = {
                    if (!help && selected == null) {
                        TextButton(onClick = { help = true }) { Text("Hướng dẫn") }
                    }
                },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.padding(insets).fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = library::refresh, enabled = !state.busy) { Text("Tải lại") }
            }
            val entry = entries?.find { it.game.uri == selected }
            when {
                help -> HelpScreen()
                entry != null -> GameDetails(
                    entry = entry,
                    enabled = !state.busy,
                    rename = { library.rename(entry.game.uri, it) },
                    remove = {
                        library.remove(entry.game.uri)
                        selected = null
                    },
                    reconnect = {
                        reconnect = entry.game.uri
                        selected = null
                        picker.launch(null)
                    },
                )
                entries != null -> {
                    Text("Thư viện game", style = MaterialTheme.typography.headlineMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            enabled = !state.busy,
                            onClick = {
                                reconnect = null
                                picker.launch(null)
                            },
                        ) { Text("Thêm thư mục") }
                        if (entries.isNotEmpty()) {
                            TextButton(onClick = library::refresh, enabled = !state.busy) {
                                Text("Kiểm tra thư mục")
                            }
                        }
                    }
                    if (entries.isEmpty()) {
                        Text("Chọn thư mục chứa game đã giải nén để thêm vào thư viện.")
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(240.dp),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(entries, key = { it.game.uri }) { item ->
                            Card(
                                onClick = { selected = item.game.uri },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(item.game.name, style = MaterialTheme.typography.titleLarge)
                                    Text(accessLabel(item.access), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HelpScreen() {
    Column(
        modifier = Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Thêm game có sẵn", style = MaterialTheme.typography.titleLarge)
        Text("Trong thư viện, chọn Thêm thư mục rồi chọn thư mục chứa game đã giải nén. Tung Player lưu quyền đọc thư mục trên điện thoại.")
        Text("Quản lý game", style = MaterialTheme.typography.titleLarge)
        Text("Mở thẻ game để đổi tên hoặc bỏ khỏi thư viện. Nếu thư mục bị di chuyển hay quyền đọc bị thu hồi, chọn lại thư mục trong phần chi tiết.")
        Text("Khả năng chạy game", style = MaterialTheme.typography.titleLarge)
        Text("Phiên bản này hỗ trợ thư viện thư mục. Giải nén ZIP, RAR, 7z và chạy game Windows cần được triển khai trong các giai đoạn tiếp theo.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameDetails(
    entry: LibraryEntry,
    enabled: Boolean,
    rename: (String) -> Unit,
    remove: () -> Unit,
    reconnect: () -> Unit,
) {
    var renaming by rememberSaveable(entry.game.uri) { mutableStateOf(false) }
    var removing by rememberSaveable(entry.game.uri) { mutableStateOf(false) }
    var name by rememberSaveable(entry.game.uri) { mutableStateOf(entry.game.name) }
    Column(
        modifier = Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(entry.game.name, style = MaterialTheme.typography.headlineMedium)
        Text(accessLabel(entry.access))
        Text("Runtime Windows đang chờ tích hợp.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = enabled,
                onClick = { name = entry.game.name; renaming = true },
            ) { Text("Đổi tên") }
            if (entry.access != FolderAccess.AVAILABLE) {
                TextButton(onClick = reconnect, enabled = enabled) { Text("Chọn lại thư mục") }
            }
            TextButton(onClick = { removing = true }, enabled = enabled) { Text("Bỏ khỏi thư viện") }
        }
    }
    if (renaming) {
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Đổi tên game") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Tên hiển thị") },
                    supportingText = { Text("Tối đa 120 ký tự") },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = enabled && name.isNotBlank() && name.trim().length <= 120 && name.none(Char::isISOControl),
                    onClick = { renaming = false; rename(name) },
                ) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Hủy") } },
        )
    }
    if (removing) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Bỏ game khỏi thư viện?") },
            text = { Text("Tệp game trên thiết bị sẽ được giữ lại.") },
            confirmButton = {
                TextButton(enabled = enabled, onClick = { removing = false; remove() }) { Text("Bỏ game") }
            },
            dismissButton = { TextButton(onClick = { removing = false }) { Text("Hủy") } },
        )
    }
}

private fun accessLabel(access: FolderAccess): String = when (access) {
    FolderAccess.AVAILABLE -> "Đã kết nối thư mục"
    FolderAccess.NEEDS_PERMISSION -> "Cần cấp lại quyền đọc"
    FolderAccess.UNAVAILABLE -> "Không đọc được thư mục"
}
