package com.rocket.racing

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

@Composable
fun RocketApp(context: Context) {
    // The UID is made once and stored on the phone. Later it will come from Firebase Auth.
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
            LinearProgressIndicator(
                modifier = Modifier.width(220.dp),
                color = Color(0xFFFFCC00)
            )
        }
    }
}

@Composable
fun LobbyScreen(uid: String, nickname: String) {
    var message by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0B1220), Color(0xFF1B2B45))))
    ) {
        // Centre: the 3D garage goes here in the next phase (SceneView + car model)
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "3D garage (phase 2)",
                color = Color(0x66FFFFFF),
                fontSize = 14.sp
            )
        }

        // Top-left: profile card
        Card(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xCC0E1622))
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3B5B86)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(nickname.take(1), fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(nickname, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Level 1", fontSize = 12.sp, color = Color(0xFFFFCC00))
                    Text("UID $uid", fontSize = 12.sp, color = Color(0xFFBFD4F2))
                }
            }
        }

        // Top-right: friends, mail, settings (left to right)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconChip("👥") { message = "UID search / friends: phase 3" }
            IconChip("✉") { message = "Mailbox: phase 3" }
            IconChip("⚙") { showSettings = true }
        }

        // Bottom: mode, map, inventory
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            OutlinedButton(onClick = { message = "Mode selection: next phase" }) { Text("MODE") }
            OutlinedButton(onClick = { message = "Map selection: next phase" }) { Text("MAP") }
            OutlinedButton(onClick = { message = "Inventory: next phase" }) { Text("INVENTORY") }
            Button(onClick = { message = "Start race: needs multiplayer (phase 3)" }) { Text("PLAY") }
        }

        if (message.isNotEmpty()) {
            Text(
                message,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 80.dp)
            )
        }
    }

    if (showSettings) SettingsDialog(onDismiss = { showSettings = false })
}

@Composable
fun IconChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xCC0E1622))
            .padding(0.dp),
        contentAlignment = Alignment.Center
    ) {
        TextButton(onClick = onClick) { Text(label, fontSize = 18.sp) }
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
                        FilterChip(
                            selected = quality == level,
                            onClick = { quality = level },
                            label = { Text(level) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("HUD layout editor: next phase", fontSize = 12.sp)
            }
        }
    )
}
