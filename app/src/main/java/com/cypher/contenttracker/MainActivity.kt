package com.cypher.contenttracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF0B0D12)
private val Surface = Color(0xFF151923)
private val Surface2 = Color(0xFF1D2330)
private val Accent = Color(0xFF9B8CFF)
private val Mint = Color(0xFF67E3C0)
private val Muted = Color(0xFF929AAA)

data class ContentItem(val id: Long, val title: String, val platform: String, val date: String, val status: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("content_tracker", MODE_PRIVATE)
        setContent {
            var items by remember {
                mutableStateOf(loadItems(prefs.getString("items", null)))
            }
            fun persist(next: List<ContentItem>) {
                items = next
                prefs.edit().putString("items", JSONArray().apply {
                    next.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id); put("title", item.title); put("platform", item.platform)
                            put("date", item.date); put("status", item.status)
                        })
                    }
                }.toString()).apply()
            }
            TrackerScreen(items = items, onAdd = { title, platform, date ->
                persist(listOf(ContentItem(System.currentTimeMillis(), title, platform, date, "Idea")) + items)
            }, onStatus = { item ->
                val next = when(item.status) { "Idea" -> "Planning"; "Planning" -> "In Progress"; "In Progress" -> "Published"; else -> "Idea" }
                persist(items.map { if (it.id == item.id) it.copy(status = next) else it })
            }, onDelete = { item -> persist(items.filterNot { it.id == item.id }) })
        }
    }
}

private fun loadItems(raw: String?): List<ContentItem> {
    if (raw.isNullOrBlank()) return listOf(
        ContentItem(1, "The beginning of something new", "YouTube", "Today", "In Progress"),
        ContentItem(2, "A lesson I learned this week", "TikTok", "Tomorrow", "Planning"),
        ContentItem(3, "Small progress still counts", "Instagram", "Dec 28", "Idea")
    )
    return try {
        val arr = JSONArray(raw)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ContentItem(o.getLong("id"), o.getString("title"), o.getString("platform"), o.getString("date"), o.getString("status"))
        }
    } catch (_: Exception) { emptyList() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    items: List<ContentItem>,
    onAdd: (String, String, String) -> Unit,
    onStatus: (ContentItem) -> Unit,
    onDelete: (ContentItem) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("All") }
    val filtered = if (selectedTab == "All") items else items.filter { it.status == selectedTab }
    val published = items.count { it.status == "Published" }
    val progress = if (items.isEmpty()) 0f else published.toFloat() / items.size
    val animatedProgress by animateFloatAsState(progress, label = "progress")

    MaterialTheme(colorScheme = darkColorScheme(
        background = Bg, surface = Surface, primary = Accent, onBackground = Color.White,
        onSurface = Color.White, secondary = Mint
    )) {
        Scaffold(containerColor = Bg, floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = Accent, contentColor = Bg) {
                Icon(Icons.Default.Add, contentDescription = "Add content")
            }
        }) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text("CONTENT STUDIO", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                            Text("Your ideas, in motion.", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.size(42.dp).clip(CircleShape).background(Surface2), contentAlignment = Alignment.Center) {
                            Text("✦", color = Accent, fontSize = 22.sp)
                        }
                    }
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("THIS WORKSPACE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                    Text("Publishing overview", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = Muted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard("TOTAL IDEAS", items.size.toString(), Modifier.weight(1f))
                                MetricCard("PUBLISHED", published.toString(), Modifier.weight(1f))
                                MetricCard("IN MOTION", items.count { it.status == "In Progress" || it.status == "Planning" }.toString(), Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Publishing progress", color = Muted, fontSize = 12.sp)
                                Text("${(animatedProgress * 100).toInt()}%", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape), color = Mint, trackColor = Surface2)
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Your content", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("${items.size} items", color = Muted, fontSize = 12.sp)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Idea", "Planning", "In Progress", "Published").forEach { tab ->
                            FilterChip(selected = selectedTab == tab, onClick = { selectedTab = tab }, label = { Text(tab, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Accent, selectedLabelColor = Bg, labelColor = Muted))
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface).padding(28.dp), contentAlignment = Alignment.Center) {
                            Text("Nothing here yet. Add your next idea.", color = Muted)
                        }
                    }
                }
                items(filtered, key = { it.id }) { item ->
                    AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
                        ContentCard(item, onStatus = { onStatus(item) }, onDelete = { onDelete(item) })
                    }
                }
                item {
                    Text("Tap a card's status to move it through your workflow.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (showAdd) AddContentDialog(onDismiss = { showAdd = false }, onSave = { title, platform, date ->
            onAdd(title, platform, date); showAdd = false
        })
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(15.dp)).background(Surface2).padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 8.sp, color = Muted, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, maxLines = 1)
    }
}

@Composable
private fun ContentCard(item: ContentItem, onStatus: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(item.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${item.platform}  •  ${item.date}", color = Muted, fontSize = 11.sp)
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.MoreHoriz, contentDescription = "More", tint = Muted) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Delete") }, onClick = { menu = false; onDelete() })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AssistChip(onClick = onStatus, label = { Text(item.status, fontSize = 11.sp) },
                    leadingIcon = { Icon(if (item.status == "Published") Icons.Default.CheckCircle else Icons.Default.Schedule, null, modifier = Modifier.size(15.dp)) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = Surface2, labelColor = if (item.status == "Published") Mint else Accent, leadingIconContentColor = Accent))
                Text("Tap status to advance →", color = Muted, fontSize = 10.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddContentDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf("YouTube") }
    var date by remember { mutableStateOf("Today") }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Surface,
        title = { Text("Add a content idea", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title or idea") }, singleLine = true)
                Text("Platform", color = Muted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("YouTube", "TikTok", "Instagram").forEach {
                        FilterChip(selected = platform == it, onClick = { platform = it }, label = { Text(it, fontSize = 10.sp) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Publish date") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { if (title.isNotBlank()) onSave(title.trim(), platform, date.ifBlank { "Unscheduled" }) }) { Text("Add idea") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
