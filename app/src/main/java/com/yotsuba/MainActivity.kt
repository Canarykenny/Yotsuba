package com.yotsuba

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { YotsubaApp() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YotsubaApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("yotsuba", 0) }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf("home") }
    var boards by remember { mutableStateOf<List<Board>>(emptyList()) }
    var boardQuery by remember { mutableStateOf("") }
    var selectedBoard by remember { mutableStateOf("g") }
    var selectedThread by remember { mutableStateOf<ThreadItem?>(null) }
    var threads by remember { mutableStateOf<List<ThreadItem>>(emptyList()) }
    var posts by remember { mutableStateOf<List<ChanPost>>(emptyList()) }
    var saved by remember { mutableStateOf(loadSaved(prefs)) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }

    fun loadBoards() { scope.launch {
        loading = true; error = null
        try { boards = FourChanApi.boards() } catch (e: Exception) { error = e.message ?: "Couldn't load boards" }
        loading = false
    } }
    fun loadThreads(board: String) { selectedBoard = board; screen = "board"; scope.launch {
        loading = true; error = null
        try { threads = FourChanApi.catalog(board) } catch (e: Exception) { error = e.message ?: "Couldn't load catalog" }
        loading = false
    } }
    fun openThread(item: ThreadItem) { selectedThread = item; screen = "thread"; scope.launch {
        loading = true; error = null
        try { posts = FourChanApi.thread(item.board, item.id) } catch (e: Exception) { error = e.message ?: "Couldn't load thread" }
        loading = false
    } }
    fun toggleSaved(item: ThreadItem) {
        saved = if (saved.any { it.board == item.board && it.id == item.id }) saved.filterNot { it.board == item.board && it.id == item.id } else saved + item
        storeSaved(prefs, saved)
    }

    LaunchedEffect(Unit) { loadBoards() }
    BackHandler(enabled = screen != "home") { screen = when (screen) { "thread" -> "board"; "board" -> "boards"; else -> "home" } }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(when (screen) { "board" -> "/" + selectedBoard + "/"; "thread" -> "Thread"; "saved" -> "Saved"; "settings" -> "Settings"; else -> "Yotsuba" }, fontWeight = FontWeight.Bold) },
                    navigationIcon = { if (screen == "board" || screen == "thread") IconButton(onClick = { screen = if (screen == "thread") "board" else "boards" }) { Icon(Icons.Rounded.ArrowBack, "Back") } },
                    actions = {
                        if (screen == "board") IconButton(onClick = { loadThreads(selectedBoard) }) { Icon(Icons.Rounded.Refresh, "Refresh") }
                        if (screen == "home" || screen == "boards") IconButton(onClick = { loadBoards() }) { Icon(Icons.Rounded.Refresh, "Refresh") }
                    }
                )
            },
            bottomBar = {
                if (screen != "thread") NavigationBar {
                    NavigationBarItem(selected = screen == "home", onClick = { screen = "home" }, icon = { Icon(Icons.Rounded.Home, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = screen == "boards" || screen == "board", onClick = { screen = "boards"; if (boards.isEmpty()) loadBoards() }, icon = { Icon(Icons.Rounded.Dashboard, null) }, label = { Text("Boards") })
                    NavigationBarItem(selected = screen == "saved", onClick = { screen = "saved" }, icon = { Icon(Icons.Rounded.Bookmark, null) }, label = { Text("Saved") })
                    NavigationBarItem(selected = screen == "settings", onClick = { screen = "settings" }, icon = { Icon(Icons.Rounded.Settings, null) }, label = { Text("Settings") })
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { msg ->
                    Text(msg, Modifier.fillMaxWidth().padding(12.dp), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { error = null; when (screen) { "home", "boards" -> loadBoards(); "board" -> loadThreads(selectedBoard); "thread" -> selectedThread?.let { openThread(it) } } }) { Text("Retry") }
                }
                when (screen) {
                    "home" -> HomeContent(boards, loading, { loadThreads(it.id) }, { screen = "boards" })
                    "boards" -> BoardsContent(boards, boardQuery, { boardQuery = it }, { loadThreads(it.id) })
                    "board" -> ThreadListContent(threads, { openThread(it) }, { toggleSaved(it) }, saved)
                    "thread" -> selectedThread?.let { ThreadContent(it, posts, loading, saved.any { s -> s.board == it.board && s.id == it.id }, { toggleSaved(it) }) }
                    "saved" -> SavedContent(saved, { openThread(it) }, { toggleSaved(it) })
                    "settings" -> Column(Modifier.padding(20.dp)) {
                        Text("Content filtering", style = MaterialTheme.typography.titleLarge)
                        Text("Only boards marked SFW by 4chan are shown. User posts can still contain material that should be skipped.", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(20.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Dark theme", Modifier.weight(1f))
                            Switch(checked = dark, onCheckedChange = { dark = it; prefs.edit().putBoolean("dark", it).apply() })
                        }
                        Text("Yotsuba 0.2 · Unofficial 4chan reader", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContent(boards: List<Board>, loading: Boolean, onBoard: (Board) -> Unit, onBrowse: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Browse 4chan", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text("Live boards and threads. SFW boards only by default.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        item { Button(onClick = onBrowse, modifier = Modifier.fillMaxWidth()) { Text("Explore boards") } }
        item { Text("Boards", style = MaterialTheme.typography.titleLarge) }
        items(boards.take(12)) { BoardRow(it) { onBoard(it) } }
        if (boards.isEmpty() && !loading) item { Text("No boards loaded. Check your connection and tap refresh.") }
    }
}

@Composable
private fun BoardsContent(boards: List<Board>, query: String, onQuery: (String) -> Unit, onBoard: (Board) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().padding(horizontal = 16.dp), label = { Text("Search boards") }, singleLine = true)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(boards.filter { it.id.contains(query, true) || it.title.contains(query, true) }) { BoardRow(it) { onBoard(it) } }
        }
    }
}

@Composable
private fun BoardRow(board: Board, onClick: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                Text("/" + board.id + "/", Modifier.padding(10.dp), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(board.title, style = MaterialTheme.typography.titleMedium)
                Text(board.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            Icon(Icons.Rounded.ChevronRight, null)
        }
    }
}

@Composable
private fun ThreadListContent(threads: List<ThreadItem>, onThread: (ThreadItem) -> Unit, onSave: (ThreadItem) -> Unit, saved: List<ThreadItem>) {
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(threads) { item ->
            ElevatedCard(Modifier.fillMaxWidth().clickable { onThread(item) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    item.thumbnailUrl?.let { AsyncImage(model = it, contentDescription = "Thread thumbnail", modifier = Modifier.size(76.dp)) }
                    Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 3)
                        Text(item.preview, maxLines = 3, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(item.replies.toString() + " replies · " + item.imageCount + " images · No." + item.id, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onSave(item) }) { Icon(if (saved.any { it.board == item.board && it.id == item.id }) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "Bookmark") }
                }
            }
        }
        if (threads.isEmpty()) item { Text("No threads found on this board.") }
    }
}

@Composable
private fun ThreadContent(item: ThreadItem, posts: List<ChanPost>, loading: Boolean, isSaved: Boolean, onSave: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("/" + item.board + "/ · No." + item.id, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = onSave) { Icon(if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "Bookmark thread") }
        }
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(posts) { post ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text((if (post.subject.isNotBlank()) post.subject + " · " else "") + post.name + " · No." + post.id, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        post.thumbnailUrl?.let { AsyncImage(model = it, contentDescription = "Post image thumbnail", modifier = Modifier.heightIn(max = 220.dp).fillMaxWidth()) }
                        if (post.comment.isNotBlank()) Text(post.comment, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (posts.isEmpty() && !loading) item { Text("No posts loaded. The thread may have expired or the connection failed.") }
        }
    }
}

@Composable
private fun SavedContent(saved: List<ThreadItem>, onOpen: (ThreadItem) -> Unit, onRemove: (ThreadItem) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(saved) { item ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { onOpen(item) }) {
                        Text(item.title, fontWeight = FontWeight.SemiBold)
                        Text("/" + item.board + "/ · No." + item.id, style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(onClick = { onRemove(item) }) { Icon(Icons.Rounded.BookmarkRemove, "Remove bookmark") }
                }
            }
        }
        if (saved.isEmpty()) item { Text("No saved threads yet. Bookmark a thread to keep it here.") }
    }
}

private fun loadSaved(prefs: android.content.SharedPreferences): List<ThreadItem> {
    return try {
        val array = JSONArray(prefs.getString("saved_threads", "[]") ?: "[]")
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            ThreadItem(o.getString("board"), o.getInt("id"), o.getString("title"), o.optString("preview"), o.optInt("replies"), o.optInt("images"), o.optString("thumb").ifBlank { null })
        }
    } catch (_: Exception) { emptyList() }
}
private fun storeSaved(prefs: android.content.SharedPreferences, saved: List<ThreadItem>) {
    val array = JSONArray()
    saved.forEach { item -> array.put(JSONObject().put("board", item.board).put("id", item.id).put("title", item.title).put("preview", item.preview).put("replies", item.replies).put("images", item.imageCount).put("thumb", item.thumbnailUrl ?: "")) }
    prefs.edit().putString("saved_threads", array.toString()).apply()
}
