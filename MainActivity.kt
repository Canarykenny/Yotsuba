package com.yotsuba

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*

data class Board(val id: String, val title: String, val description: String)
data class ThreadItem(val id: Int, val board: String, val title: String, val replies: Int, val preview: String)

private val boards = listOf(
    Board("g", "Technology", "Computers, hardware and software"),
    Board("sci", "Science & Math", "Science, mathematics and discovery"),
    Board("mu", "Music", "Music discussion and recommendations"),
    Board("lit", "Literature", "Books, writing and reading"),
    Board("wg", "Wallpapers / General", "Desktop and mobile wallpapers")
)
private val sampleThreads = listOf(
    ThreadItem(1042, "g", "What are you building this week?", 38, "Share projects, experiments and things you've learned."),
    ThreadItem(2081, "sci", "Space exploration discussion", 24, "Recent missions, astronomy and big questions."),
    ThreadItem(3307, "mu", "Albums you've had on repeat", 61, "Talk about records, artists and new discoveries."),
    ThreadItem(4410, "lit", "What are you reading lately?", 17, "Recommendations, reviews and reading notes.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { YotsubaApp() }
    }
}

@Composable
fun YotsubaApp() {
    var dark by remember { mutableStateOf(false) }
    val colorScheme = if (dark) dynamicDarkColorSchemeOrFallback() else dynamicLightColorSchemeOrFallback()
    MaterialTheme(colorScheme = colorScheme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val nav = rememberNavController()
            Scaffold(
                bottomBar = { BottomNav(nav) }
            ) { padding ->
                NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
                    composable("home") { HomeScreen(nav) }
                    composable("boards") { BoardsScreen(nav) }
                    composable("saved") { SavedScreen(nav) }
                    composable("settings") { SettingsScreen(dark) { dark = it } }
                    composable("thread/{id}") { entry ->
                        val id = entry.arguments?.getString("id")?.toIntOrNull() ?: 1042
                        ThreadScreen(id, nav)
                    }
                    composable("board/{id}") { entry ->
                        val id = entry.arguments?.getString("id") ?: "g"
                        BoardScreen(id, nav)
                    }
                }
            }
        }
    }
}

@Composable
private fun dynamicLightColorSchemeOrFallback(): ColorScheme =
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        val context = androidx.compose.ui.platform.LocalContext.current
        dynamicLightColorScheme(context)
    } else lightColorScheme()

@Composable
private fun dynamicDarkColorSchemeOrFallback(): ColorScheme =
    if (android.os.Build.VERSION.SDK_INT >= 31) {
        val context = androidx.compose.ui.platform.LocalContext.current
        dynamicDarkColorScheme(context)
    } else darkColorScheme()

@Composable
fun BottomNav(nav: NavHostController) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    NavigationBar {
        val items = listOf(
            Triple("home", "Home", Icons.Rounded.Home),
            Triple("boards", "Boards", Icons.Rounded.Dashboard),
            Triple("saved", "Saved", Icons.Rounded.Bookmark),
            Triple("settings", "Settings", Icons.Rounded.Settings)
        )
        items.forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = current == route,
                onClick = { nav.navigate(route) { launchSingleTop = true; popUpTo("home") } },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
fun HomeScreen(nav: NavHostController) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Yotsuba", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Your imageboard reader", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { SectionTitle("Recently active") }
        items(sampleThreads) { thread -> ThreadCard(thread) { nav.navigate("thread/${thread.id}") } }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("A calmer way to browse", style = MaterialTheme.typography.titleMedium)
                    Text("This starter build uses sample content. Live board access and moderation filters are not connected yet.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun BoardsScreen(nav: NavHostController) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Boards", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold) }
        item { Text("A curated starter directory", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(boards) { board ->
            ElevatedCard(Modifier.fillMaxWidth().clickable { nav.navigate("board/${board.id}") }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text("/${board.id}/", Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(board.title, style = MaterialTheme.typography.titleMedium)
                        Text(board.description, style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronRight, null)
                }
            }
        }
    }
}

@Composable
fun BoardScreen(id: String, nav: NavHostController) {
    val board = boards.find { it.id == id } ?: boards.first()
    val threads = sampleThreads.filter { it.board == id }
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("/${board.id}/", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(board.title, style = MaterialTheme.typography.titleLarge)
            Text(board.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (threads.isEmpty()) item { Text("No sample threads on this board yet.") }
        items(threads) { ThreadCard(it) { nav.navigate("thread/${it.id}") } }
    }
}

@Composable
fun ThreadCard(thread: ThreadItem, onClick: () -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("/${thread.board}/") })
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.Forum, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("${thread.replies}", style = MaterialTheme.typography.labelLarge)
            }
            Text(thread.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(thread.preview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Open thread  →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun ThreadScreen(id: Int, nav: NavHostController) {
    var saved by remember { mutableStateOf(false) }
    val thread = sampleThreads.find { it.id == id } ?: sampleThreads.first()
    Scaffold(
        topBar = {
            TopAppBarCompat(
                title = "Thread",
                onBack = { nav.popBackStack() },
                action = {
                    IconButton(onClick = { saved = !saved }) {
                        Icon(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "Save thread")
                    }
                }
            )
        }
    ) { pad ->
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(thread.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("/${thread.board}/ · ${thread.replies} replies", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(8) { index ->
                ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Anonymous  ·  No.${id + index}", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Text(if (index == 0) thread.preview else listOf(
                            "Interesting point. I hadn't considered that perspective.",
                            "Does anyone have a good resource to learn more?",
                            "I tried this recently and found it surprisingly useful."
                        )[index % 3], style = MaterialTheme.typography.bodyMedium)
                        Text("Reply  ·  Quote", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
fun SavedScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Saved", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Threads you bookmark will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        ThreadCard(sampleThreads.first()) { nav.navigate("thread/${sampleThreads.first().id}") }
    }
}

@Composable
fun SettingsScreen(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        ElevatedCard {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Dark theme", style = MaterialTheme.typography.titleMedium)
                    Text("Use a dark Material You palette", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = dark, onCheckedChange = onDarkChange)
            }
        }
        ElevatedCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("About Yotsuba", style = MaterialTheme.typography.titleMedium)
                Text("Version 0.1.0 · Material 3 prototype",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarCompat(title: String, onBack: () -> Unit, action: @Composable () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, "Back") } },
        actions = { action() }
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
}
