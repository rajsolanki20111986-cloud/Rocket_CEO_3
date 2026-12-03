package com.rocket.racing

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                RocketApp(this)
            }
        }
    }
}

// ---------- Demo data (replaced by Firebase later) ----------
data class Rider(val name: String, val uid: String, val level: Int, val online: Boolean, val isFriend: Boolean)

val demoRiders = listOf(
    Rider("Kabir", "10293847", 12, true, true),
    Rider("Riya", "55661203", 9, false, true),
    Rider("Zoya", "70814432", 5, true, false),
    Rider("Mihir", "31908876", 20, false, false)
)

val maps = listOf("Mountain Drift", "Coastal Road", "Forest Loop")

@Composable
fun RocketApp(context: Context) {
    val prefs = context.getSharedPreferences("rocket", Context.MODE_PRIVATE)
    val uid = remember {
        prefs.getString("uid", null) ?: newUid().also { prefs.edit().putString("uid", it).apply() }
    }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(2200)
        ready = true
    }
    Crossfade(targetState = ready, label = "root") { isReady ->
        if (!isReady) LoadingScreen() else LobbyScreen(uid = uid, nickname = "Rider")
    }
}

@Composable
fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF05070B), Color(0xFF13233D)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ROCKET", fontSize = 52.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("RACING", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFCC00))
            Spacer(Modifier.height(24.dp))
            LinearProgressIndicator(modifier = Modifier.width(220.dp), color = Color(0xFFFFCC00))
        }
    }
}

@Composable
fun LobbyScreen(uid: String, nickname: String) {
    var showProfile by remember { mutableStateOf(false) }
    var showFriends by remember { mutableStateOf(false) }
    var showMaps by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedMap by remember { mutableStateOf(maps[0]) }
    var message by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1220), Color(0xFF1B2B45))))
    ) {
        // Centre: the 3D garage comes in the next phase
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("3D garage (next phase)", color = Color(0x66FFFFFF), fontSize = 14.sp)
        }

        // Top-left: profile card (tap to open the profile)
        Card(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clickable { showProfile = true },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC0E1622))
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(nickname, 44)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(nickname, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Level 1", fontSize = 12.sp, color = Color(0xFFFFCC00))
                    Text("UID $uid", fontSize = 12.sp, color = Color(0xFFBFD4F2))
                }
            }
        }

        // Top-right: friends, mail, settings
        Row(
            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconChip("👥") { showFriends = true }
            IconChip("✉") { message = "Mailbox: next phase" }
            IconChip("⚙") { showSettings = true }
        }

        // Bottom-right: RANK (choose map) above PLAY
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = { showMaps = true }) { Text("RANK · $selectedMap") }
            Button(
                onClick = { message = "Race starts after multiplayer (next phase)" },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFCC00)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 36.dp, vertical = 14.dp)
            ) { Text("PLAY", color = Color(0xFF111111), fontWeight = FontWeight.Black, fontSize = 18.sp) }
        }

        // Bottom-left: mode and inventory
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = { message = "Mode: next phase" }) { Text("MODE") }
            OutlinedButton(onClick = { message = "Inventory: next phase" }) { Text("INVENTORY") }
        }

        if (message.isNotEmpty()) {
            Text(
                message,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center).padding(top = 90.dp)
            )
        }

        // Friends side panel: slides in from the right
        AnimatedVisibility(
            visible = showFriends,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            FriendsPanel(onClose = { showFriends = false }, onMessage = { message = it })
        }
    }

    if (showProfile) ProfileScreen(uid = uid, nickname = nickname, onClose = { showProfile = false })
    if (showMaps) MapPicker(selected = selectedMap, onPick = { selectedMap = it; showMaps = false }, onClose = { showMaps = false })
    if (showSettings) SettingsDialog(onDismiss = { showSettings = false })
}

@Composable
fun Avatar(name: String, sizeDp: Int) {
    Box(
        modifier = Modifier.size(sizeDp.dp).clip(CircleShape).background(Color(0xFF3B5B86)),
        contentAlignment = Alignment.Center
    ) {
        Text(name.take(1), fontWeight = FontWeight.Bold, color = Color.White, fontSize = (sizeDp / 2.5).sp)
    }
}

@Composable
fun IconChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xCC0E1622)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(label, fontSize = 18.sp) }
}

@Composable
fun CloseX(onClose: () -> Unit) {
    Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xCC0E1622)).clickable { onClose() },
        contentAlignment = Alignment.Center
    ) { Text("✕", fontSize = 16.sp, color = Color.White, fontWeight = FontWeight.Bold) }
}

// Full-screen profile: avatar, name, level, UID, and a close button
@Composable
fun ProfileScreen(uid: String, nickname: String, onClose: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF05070B), Color(0xFF13233D))))
    ) {
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) { CloseX(onClose) }
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(nickname, 110)
            Spacer(Modifier.height(12.dp))
            Text(nickname, fontSize = 26.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Level 1", color = Color(0xFFFFCC00), fontWeight = FontWeight.Bold)
            Text("UID $uid", color = Color(0xFFBFD4F2))
            Spacer(Modifier.height(16.dp))
            Text("Car and character preview: next phase", color = Color(0x66FFFFFF), fontSize = 12.sp)
        }
    }
}

// Friends panel: 2 tabs on the left side, UID search on top right, rows with a request button
@Composable
fun FriendsPanel(onClose: () -> Unit, onMessage: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) } // 0 = my friends, 1 = all players
    var query by remember { mutableStateOf("") }
    val sent = remember { mutableStateOf(setOf<String>()) }

    Row(
        modifier = Modifier.fillMaxSize().padding(vertical = 0.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Card(
            modifier = Modifier.fillMaxSize().width(440.dp),
            shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xF20A1220))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left column: two buttons
                Column(
                    modifier = Modifier.width(120.dp).fillMaxSize().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CloseX(onClose)
                    Spacer(Modifier.height(8.dp))
                    TabButton("My friends", tab == 0) { tab = 0 }
                    TabButton("All players", tab == 1) { tab = 1 }
                }
                // Right column: search + list
                Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            label = { Text("UID") },
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { onMessage("UID search: needs Firebase (next phase)") }) { Text("Search") }
                    }
                    Spacer(Modifier.height(10.dp))
                    val list = if (tab == 0) demoRiders.filter { it.isFriend } else demoRiders
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(list) { r ->
                            PlayerRow(r, sent.value.contains(r.uid), onRequest = {
                                sent.value = sent.value + r.uid
                                onMessage("Request sent to ${r.name} (demo)")
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) Color(0xFFFFCC00) else Color(0xFF1E2C41))
    ) { Text(label, color = if (selected) Color(0xFF111111) else Color.White, fontSize = 12.sp) }
}

// One row: small avatar, name, online dot, and the request button
@Composable
fun PlayerRow(r: Rider, sent: Boolean, onRequest: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162237))
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(r.name, 38)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(r.name, color = Color.White, fontWeight = FontWeight.Bold)
                Text(if (r.online) "Online" else "Offline", fontSize = 11.sp,
                    color = if (r.online) Color(0xFF6EE7B7) else Color(0xFF8A96A8))
            }
            if (r.isFriend) {
                Text("Friend", fontSize = 11.sp, color = Color(0xFFFFCC00))
            } else {
                Button(onClick = onRequest, enabled = !sent) { Text(if (sent) "Sent" else "Request", fontSize = 12.sp) }
            }
        }
    }
}

// Map picker: a list of maps with Back and Select
@Composable
fun MapPicker(selected: String, onPick: (String) -> Unit, onClose: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF05070B), Color(0xFF13233D))))
    ) {
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)) { CloseX(onClose) }
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Text("Choose map", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White)
            Spacer(Modifier.height(12.dp))
            maps.forEach { m ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable { onPick(m) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (m == selected) Color(0xFFFFCC00) else Color(0xFF162237))
                ) {
                    Text(
                        m,
                        modifier = Modifier.padding(16.dp),
                        fontWeight = FontWeight.Bold,
                        color = if (m == selected) Color(0xFF111111) else Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(onDismiss: () -> Unit) {
    var quality by remember { mutableStateOf("Medium") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Settings") },
        text = {
            Column {
                Text("Graphics quality", fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Medium", "High").forEach { level ->
                        FilterChip(selected = quality == level, onClick = { quality = level }, label = { Text(level) })
                    }
                }
            }
        }
    )
}
