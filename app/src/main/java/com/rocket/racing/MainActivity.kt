package com.rocket.racing

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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

// ---------- Game Data Models ----------
data class Rider(
    val name: String,
    val uid: String,
    val level: Int,
    val online: Boolean,
    val isFriend: Boolean,
    val badgeColor: Color,
    val roleTag: String = ""
)

data class MailItem(
    val id: Int,
    val title: String,
    val body: String,
    val reward: String,
    val claimed: Boolean = false
)

val initialRiders = listOf(
    Rider("Riya_Racer", "55661203", 62, true, true, Color(0xFFE11D48), "DRIFTER"),
    Rider("Axel.Speed", "70814432", 70, true, true, Color(0xFFF59E0B), "TURBO"),
    Rider("Turbo_Kid", "31908876", 55, false, true, Color(0xFF3B82F6), "PRO"),
    Rider("Zoya_Nitro", "90441128", 48, true, false, Color(0xFF10B981), "ROOKIE"),
    Rider("Mihir_GT", "64209915", 81, true, false, Color(0xFF8B5CF6), "ACE")
)

val gameMaps = listOf("Neo City", "Solar Canyon", "Cyber Harbor", "Apex Ridge")
val gameModes = listOf("Squad Race · Ranked", "Duo Drift · Casual", "Solo Time Trial")

val carFleet = listOf(
    Triple("NEBULA GT", "S-TIER · HYPER", Color(0xFF38BDF8)),
    Triple("VIPER APEX", "A-TIER · DRIFT", Color(0xFFF43F5E)),
    Triple("TITAN V8", "S-TIER · HEAVY", Color(0xFFFACC15))
)

val racerRoster = listOf(
    Triple("KABIR", "HOST · STREET ACE", Color(0xFFEF4444)),
    Triple("RIYA", "NITRO SPECIALIST", Color(0xFFEC4899)),
    Triple("AXEL", "TECH MECHANIC", Color(0xFFF97316))
)

@Composable
fun RocketApp(context: Context) {
    val prefs = context.getSharedPreferences("rocket", Context.MODE_PRIVATE)
    val uid = remember {
        prefs.getString("uid", null) ?: newUid().also { prefs.edit().putString("uid", it).apply() }
    }
    var nickname by remember {
        mutableStateOf(prefs.getString("nickname", "KABIR") ?: "KABIR")
    }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1800)
        ready = true
    }
    Crossfade(targetState = ready, label = "root") { isReady ->
        if (!isReady) {
            LoadingScreen()
        } else {
            LobbyScreen(
                uid = uid,
                nickname = nickname,
                onNicknameChange = { newName ->
                    nickname = newName
                    prefs.edit().putString("nickname", newName).apply()
                }
            )
        }
    }
}

@Composable
fun LoadingScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glow"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF172A46), Color(0xFF070B12)),
                    radius = 1200f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "ROCKET RACING",
                fontSize = 44.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp,
                color = Color.White
            )
            Text(
                "AAA GARAGE ENGINE · LOADING ASSETS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = Color(0xFFFACC15).copy(alpha = glowAlpha)
            )
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(260.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = Color(0xFFFACC15),
                trackColor = Color(0xFF1E293B)
            )
        }
    }
}

@Composable
fun LobbyScreen(uid: String, nickname: String, onNicknameChange: (String) -> Unit) {
    // Active states matching every element in the reference lobby design
    var activeTab by remember { mutableStateOf("LOBBY") }
    var selectedMap by remember { mutableStateOf(gameMaps[0]) }
    var selectedMode by remember { mutableStateOf(gameModes[0]) }
    var selectedCarIdx by remember { mutableStateOf(0) }
    var selectedCharIdx by remember { mutableStateOf(0) }

    // Squad members standing in the center garage (Host + invited squadmates)
    var squadMembers by remember { mutableStateOf(listOf(nickname, "RIYA_RACER", "AXEL.SPEED")) }
    var invitedUids by remember { mutableStateOf(setOf<String>()) }

    // Popups & Drawers
    var showFullProfile by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showMailDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showMapModeDialog by remember { mutableStateOf(false) }
    var rightPanelCollapsed by remember { mutableStateOf(false) }
    var micOn by remember { mutableStateOf(true) }
    var speakerOn by remember { mutableStateOf(true) }
    var toastText by remember { mutableStateOf("") }

    var mailList by remember {
        mutableStateOf(
            listOf(
                MailItem(1, "Season Launch Gift", "Welcome to Rocket Racing Garage! Claim 500 Nitro Coins.", "500 COINS"),
                MailItem(2, "Squad Bonus Ready", "Play 1 Ranked Match with Riya_Racer for extra XP.", "2X XP CARD")
            )
        )
    }

    LaunchedEffect(nickname) {
        squadMembers = listOf(nickname) + squadMembers.drop(1)
    }

    LaunchedEffect(toastText) {
        if (toastText.isNotEmpty()) {
            delay(2400)
            toastText = ""
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. RICH HIGH-DETAIL GARAGE & SKYLINE STAGE BACKGROUND (Replaces plain black screen)
        GarageStageCanvas(
            selectedCarIndex = selectedCarIdx,
            selectedCharIndex = selectedCharIdx,
            squadNames = squadMembers
        )

        // 2. TOP-LEFT: COMPACT PROFILE BAR + EXPANDED ROCKET STAR BANNER CARD
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top bar: Avatar + Name + Lv. 68 + UID
            Row(
                modifier = Modifier
                    .width(235.dp)
                    .clip(CutCornerShape(topStart = 8.dp, bottomEnd = 12.dp))
                    .background(Color(0xE6111827))
                    .border(1.dp, Color(0x6694A3B8), CutCornerShape(topStart = 8.dp, bottomEnd = 12.dp))
                    .clickable { showFullProfile = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RacerAvatar(nickname, 38.dp, Color(0xFFEF4444))
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            nickname.uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Lv. 68",
                            color = Color(0xFFFACC15),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        "Gfx UID: $uid",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Expanded Banner Card (Rocket Star + Wins 412 | KD 3.8 | Style Aggressive)
            Column(
                modifier = Modifier
                    .width(235.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xD90F172A))
                    .border(1.dp, Color(0x5564748B), RoundedCornerShape(8.dp))
                    .clickable { showFullProfile = true }
                    .padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RacerAvatar(nickname, 44.dp, Color(0xFF3B82F6))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF6D28D9), Color(0xFFEC4899))
                                    )
                                )
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "★ Rocket Star",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "UID : $uid",
                            color = Color(0xFFCBD5E1),
                            fontSize = 10.sp
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Divider(color = Color(0x3394A3B8))
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StatColumn("Wins", "412")
                    StatColumn("KD", "3.8")
                    StatColumn("Style", "Aggressive")
                }
            }
        }

        // 3. TOP-RIGHT: MIC/SPEAKER + UID SEARCH + MAILBOX (WITH BADGE) + SETTINGS
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 14.dp, top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopActionBox(
                icon = if (micOn) "🎙️" else "🔇",
                active = micOn,
                onClick = {
                    micOn = !micOn
                    toastText = if (micOn) "Squad Mic ON" else "Squad Mic MUTED"
                }
            )
            TopActionBox(
                icon = if (speakerOn) "🔊" else "🔈",
                active = speakerOn,
                onClick = {
                    speakerOn = !speakerOn
                    toastText = if (speakerOn) "Voice Speaker ON" else "Voice Speaker OFF"
                }
            )
            TopActionBox(icon = "🔍", active = false, onClick = { showSearchDialog = true })
            Box {
                TopActionBox(icon = "✉️", active = false, onClick = { showMailDialog = true })
                val unreadCount = mailList.count { !it.claimed }
                if (unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 3.dp, y = (-3).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$unreadCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            TopActionBox(icon = "⚙️", active = false, onClick = { showSettingsDialog = true })
        }

        // 4. RIGHT SIDEBAR: TEAM / FRIENDS REQUEST LIST (ONLINE / OFFLINE + INVITE)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp, top = 28.dp)
                .width(210.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xE00D131F))
                .border(1.dp, Color(0x5564748B), RoundedCornerShape(10.dp))
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { rightPanelCollapsed = !rightPanelCollapsed },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Team/Friends Request List",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (rightPanelCollapsed) "▲" else "▼",
                    color = Color(0xFFFACC15),
                    fontSize = 11.sp
                )
            }

            if (!rightPanelCollapsed) {
                Spacer(Modifier.height(6.dp))
                Text("ONLINE", color = Color(0xFF22C55E), fontSize = 10.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                initialRiders.filter { it.online && it.isFriend }.forEach { friend ->
                    val isInvited = invitedUids.contains(friend.uid)
                    FriendCardRow(
                        rider = friend,
                        invited = isInvited,
                        onInvite = {
                            invitedUids = invitedUids + friend.uid
                            toastText = "Squad Invite sent to ${friend.name}!"
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text("OFFLINE", color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                initialRiders.filter { !it.online && it.isFriend }.forEach { friend ->
                    FriendCardRow(
                        rider = friend,
                        invited = false,
                        onInvite = { toastText = "${friend.name} is currently Offline" }
                    )
                }
            }
        }

        // 5. BOTTOM-LEFT: MAP & MODE BOX + BRIGHT YELLOW "START" BUTTON
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Map & Mode Selector Card
            Column(
                modifier = Modifier
                    .width(185.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE6111827))
                    .border(1.dp, Color(0x6694A3B8), RoundedCornerShape(6.dp))
                    .clickable { showMapModeDialog = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Map:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Text(selectedMap, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mode:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Text(selectedMode.substringBefore(" ·"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Type:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    Text("Ranked Match", color = Color(0xFFFACC15), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }

            // Iconic Yellow START Button
            Button(
                onClick = {
                    toastText = "Matchmaking in $selectedMap ($selectedMode)..."
                },
                modifier = Modifier
                    .width(185.dp)
                    .height(48.dp)
                    .shadow(8.dp, RoundedCornerShape(6.dp)),
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15))
            ) {
                Text(
                    "START",
                    color = Color(0xFF0F172A),
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                    letterSpacing = 1.5.sp
                )
            }
        }

        // 6. BOTTOM-CENTER/RIGHT: NAVIGATION BAR (LOBBY | CARS | CHARACTER | INVENTORY | SOCIAL | >>)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xE60F172A))
                .border(1.dp, Color(0x5564748B), RoundedCornerShape(6.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val navItems = listOf(
                "LOBBY" to "🖥️",
                "CARS" to "🏎️",
                "CHARACTER" to "👤",
                "INVENTORY" to "🎒",
                "SOCIAL" to "👥"
            )
            navItems.forEach { (tabName, icon) ->
                val isSelected = activeTab == tabName
                Row(
                    modifier = Modifier
                        .background(if (isSelected) Color.White else Color.Transparent)
                        .clickable {
                            activeTab = tabName
                            if (tabName == "SOCIAL") showSearchDialog = true
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(icon, fontSize = 12.sp)
                    Text(
                        tabName,
                        color = if (isSelected) Color(0xFF0F172A) else Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clickable {
                        selectedCarIdx = (selectedCarIdx + 1) % carFleet.size
                        toastText = "Switched Garage Car: ${carFleet[selectedCarIdx].first}"
                    }
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Text("»", color = Color(0xFFFACC15), fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }

        // 7. FLOATING SUB-PANELS WHEN CARS / CHARACTER / INVENTORY TAB IS ACTIVE
        if (activeTab == "CARS" || activeTab == "CHARACTER" || activeTab == "INVENTORY") {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 58.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xEB0F172A))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (activeTab) {
                        "CARS" -> {
                            carFleet.forEachIndexed { idx, (carName, tier, accent) ->
                                SelectorPill(
                                    title = carName,
                                    subtitle = tier,
                                    selected = selectedCarIdx == idx,
                                    accent = accent,
                                    onClick = { selectedCarIdx = idx }
                                )
                            }
                        }
                        "CHARACTER" -> {
                            racerRoster.forEachIndexed { idx, (charName, role, accent) ->
                                SelectorPill(
                                    title = charName,
                                    subtitle = role,
                                    selected = selectedCharIdx == idx,
                                    accent = accent,
                                    onClick = { selectedCharIdx = idx }
                                )
                            }
                        }
                        "INVENTORY" -> {
                            SelectorPill("NEON NITRO", "EQUIPPED", true, Color(0xFF38BDF8)) {}
                            SelectorPill("CARBON SPOILER", "EQUIPPED", true, Color(0xFFFACC15)) {}
                            SelectorPill("APEX WHEELS", "UNLOCKED", false, Color(0xFF22C55E)) {}
                        }
                    }
                    TextButton(onClick = { activeTab = "LOBBY" }) {
                        Text("✕", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 8. LIVE ACTION TOAST FEEDBACK
        AnimatedVisibility(
            visible = toastText.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xE60F172A))
                    .border(1.dp, Color(0xFFFACC15), RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(toastText, color = Color(0xFFFACC15), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    // ---------- INTERACTIVE DIALOGS ----------
    if (showFullProfile) {
        FullProfileModal(
            uid = uid,
            nickname = nickname,
            onSaveName = {
                onNicknameChange(it)
                toastText = "Nickname updated to $it"
            },
            onClose = { showFullProfile = false }
        )
    }

    if (showSearchDialog) {
        UidSearchModal(
            onSendRequest = { targetName ->
                toastText = "Friend request sent to $targetName!"
            },
            onClose = { showSearchDialog = false }
        )
    }

    if (showMailDialog) {
        MailboxModal(
            mails = mailList,
            onClaim = { id ->
                mailList = mailList.map { if (it.id == id) it.copy(claimed = true) else it }
                toastText = "Reward claimed to Inventory!"
            },
            onClose = { showMailDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsModal(
            onClose = { showSettingsDialog = false },
            onApply = { gfx, fps ->
                toastText = "Applied $gfx Graphics · $fps"
                showSettingsDialog = false
            }
        )
    }

    if (showMapModeDialog) {
        MapModeModal(
            currentMap = selectedMap,
            currentMode = selectedMode,
            onConfirm = { m, mode ->
                selectedMap = m
                selectedMode = mode
                showMapModeDialog = false
            },
            onClose = { showMapModeDialog = false }
        )
    }
}

// =========================================================================
// CUSTOM 3D-STYLED GARAGE STAGE CANVAS (SKYLINE, OVERPASS, CARS, SQUAD)
// =========================================================================
@Composable
fun GarageStageCanvas(
    selectedCarIndex: Int,
    selectedCharIndex: Int,
    squadNames: List<String>
) {
    val carAccent = carFleet[selectedCarIndex].third
    val charAccent = racerRoster[selectedCharIndex].third

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Sky & futuristic daylight city gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E3A5F), Color(0xFF60A5FA), Color(0xFFDBEAFE)),
                    startY = 0f,
                    endY = h * 0.58f
                ),
                size = Size(w, h * 0.6f)
            )

            // Distant city skyscrapers silhouette
            val buildingHeights = listOf(0.28f, 0.36f, 0.24f, 0.42f, 0.31f, 0.38f, 0.26f)
            val bWidth = w * 0.055f
            buildingHeights.forEachIndexed { i, bh ->
                val bx = w * 0.14f + i * (bWidth + 6f)
                val by = h * (0.56f - bh * 0.6f)
                drawRect(
                    color = Color(0xFF475569).copy(alpha = 0.55f),
                    topLeft = Offset(bx, by),
                    size = Size(bWidth, h * 0.56f - by)
                )
            }

            // Diagonal elevated highway overpass with racing cars
            val overpassPath = Path().apply {
                moveTo(0f, h * 0.04f)
                lineTo(w * 0.85f, h * 0.26f)
                lineTo(w * 0.85f, h * 0.31f)
                lineTo(0f, h * 0.10f)
                close()
            }
            drawPath(overpassPath, color = Color(0xFF334155))

            // Garage ceiling & steel beams
            drawRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(w * 0.48f, 0f),
                size = Size(w * 0.52f, h * 0.56f)
            )
            // Neon garage ceiling light strips
            drawLine(
                color = Color(0xFF93C5FD),
                start = Offset(w * 0.55f, h * 0.14f),
                end = Offset(w * 0.78f, h * 0.18f),
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF93C5FD),
                start = Offset(w * 0.55f, h * 0.21f),
                end = Offset(w * 0.78f, h * 0.24f),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )

            // Garage concrete floor with reflective sheen
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A)),
                    startY = h * 0.55f,
                    endY = h
                ),
                topLeft = Offset(0f, h * 0.55f),
                size = Size(w, h * 0.45f)
            )

            // Yellow hazard stripe on garage floor
            drawLine(
                color = Color(0xFFFACC15).copy(alpha = 0.65f),
                start = Offset(w * 0.12f, h * 0.76f),
                end = Offset(w * 0.88f, h * 0.76f),
                strokeWidth = 5f
            )

            // Left Supercar Silhouette + Glowing Rim Highlights
            drawSupercarSilhouette(
                centerX = w * 0.32f,
                groundY = h * 0.74f,
                scale = 1.0f,
                bodyColor = Color(0xFF94A3B8),
                accentColor = carAccent
            )

            // Right Supercar Silhouette
            drawSupercarSilhouette(
                centerX = w * 0.70f,
                groundY = h * 0.75f,
                scale = 1.08f,
                bodyColor = Color(0xFF64748B),
                accentColor = Color(0xFFF97316)
            )
        }

        // Wall Sign "ROCKET RACING" inside garage
        Text(
            "ROCKET
RACING",
            color = Color.White.copy(alpha = 0.32f),
            fontWeight = FontWeight.Black,
            fontSize = 24.sp,
            lineHeight = 24.sp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 235.dp, bottom = 55.dp)
        )

        // CENTER STAGE: 3 SQUAD RACERS STANDING IN THE GARAGE WITH FLOATING NAMEPLATES
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 42.dp, end = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(26.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Racer (Host)
            SquadRacerStand(
                tag = "${squadNames.getOrElse(0) { "KABIR" }} (Host)",
                tagIcon = "👤",
                jacketColor = charAccent,
                heightDp = 158.dp
            )
            // Center Female Racer (Riya)
            SquadRacerStand(
                tag = squadNames.getOrElse(1) { "RIYA_RACER" },
                tagIcon = "🦊",
                jacketColor = Color(0xFFE11D48),
                heightDp = 148.dp
            )
            // Right Racer (Axel)
            SquadRacerStand(
                tag = squadNames.getOrElse(2) { "AXEL.SPEED" },
                tagIcon = "🐸",
                jacketColor = Color(0xFFF97316),
                heightDp = 162.dp
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSupercarSilhouette(
    centerX: Float,
    groundY: Float,
    scale: Float,
    bodyColor: Color,
    accentColor: Color
) {
    val carW = 240f * scale
    val carH = 68f * scale
    val left = centerX - carW / 2f

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.55f),
        topLeft = Offset(left - 10f, groundY - 10f),
        size = Size(carW + 20f, 22f)
    )

    // Sleek aerodynamic body
    val bodyPath = Path().apply {
        moveTo(left, groundY - 12f)
        lineTo(left + carW * 0.12f, groundY - carH * 0.65f)
        lineTo(left + carW * 0.36f, groundY - carH)
        lineTo(left + carW * 0.68f, groundY - carH)
        lineTo(left + carW * 0.92f, groundY - carH * 0.55f)
        lineTo(left + carW, groundY - 12f)
        close()
    }
    drawPath(bodyPath, color = bodyColor)
    drawPath(bodyPath, color = accentColor, style = Stroke(width = 3f))

    // Wheels
    val wheelR = 22f * scale
    listOf(left + carW * 0.22f, left + carW * 0.78f).forEach { wx ->
        drawCircle(Color(0xFF0F172A), radius = wheelR, center = Offset(wx, groundY - 12f))
        drawCircle(accentColor, radius = wheelR * 0.62f, center = Offset(wx, groundY - 12f), style = Stroke(3f))
    }
}

@Composable
fun SquadRacerStand(tag: String, tagIcon: String, jacketColor: Color, heightDp: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Floating Name Tag Pill (like in the reference image)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xCC0F172A))
                .border(1.dp, Color(0x5594A3B8), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(tagIcon, fontSize = 10.sp)
            Text(tag, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))

        // Stylized 3D-shaded Racer Character Silhouette
        Column(
            modifier = Modifier.height(heightDp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Head
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE2A784))
                    .border(1.5.dp, Color(0xFF1E293B), CircleShape)
            )
            Spacer(Modifier.height(2.dp))
            // Racing Jacket Torso
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(54.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(
                        Brush.verticalGradient(listOf(jacketColor, Color(0xFF1E293B)))
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            )
            // Legs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .width(15.dp)
                        .height(62.dp)
                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(Color(0xFF1E293B))
                )
                Box(
                    modifier = Modifier
                        .width(15.dp)
                        .height(62.dp)
                        .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(Color(0xFF1E293B))
                )
            }
        }
    }
}

// =========================================================================
// REUSABLE UI WIDGETS & MODALS
// =========================================================================
@Composable
fun RacerAvatar(name: String, size: Dp, accent: Color) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.linearGradient(listOf(accent, Color(0xFF1E293B))))
            .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.take(1).uppercase(),
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.45f).sp
        )
    }
}

@Composable
fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF94A3B8), fontSize = 10.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
    }
}

@Composable
fun TopActionBox(icon: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) Color(0xFF1E3A8A) else Color(0xE0111827))
            .border(1.dp, if (active) Color(0xFF38BDF8) else Color(0x5564748B), RoundedCornerShape(6.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(icon, fontSize = 16.sp)
    }
}

@Composable
fun FriendCardRow(rider: Rider, invited: Boolean, onInvite: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1E293B).copy(alpha = 0.85f))
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RacerAvatar(rider.name, 30.dp, rider.badgeColor)
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                rider.name,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text("Lv. ${rider.level}", color = Color(0xFF94A3B8), fontSize = 9.sp)
        }
        if (rider.online) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (invited) Color(0xFF334155) else Color(0xFFFACC15))
                    .clickable(enabled = !invited) { onInvite() }
                    .padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Text(
                    if (invited) "SENT" else "INVITE",
                    color = if (invited) Color(0xFF94A3B8) else Color(0xFF0F172A),
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                )
            }
        }
    }
}

@Composable
fun SelectorPill(title: String, subtitle: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.25f) else Color(0xFF1E293B))
            .border(1.5.dp, if (selected) accent else Color(0xFF334155), RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
        Text(subtitle, color = accent, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
fun FullProfileModal(uid: String, nickname: String, onSaveName: (String) -> Unit, onClose: () -> Unit) {
    var editName by remember { mutableStateOf(nickname) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFF0F172A),
        title = { Text("RACER PROFILE · UID $uid", color = Color(0xFFFACC15), fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Rank: Rocket Star (Lv. 68) · Wins: 412 · K/D: 3.8", color = Color.White, fontSize = 13.sp)
                OutlinedTextField(
                    value = editName,
                    onValueChange = { if (it.length <= 14) editName = it },
                    label = { Text("Edit Racer Nickname") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (editName.isNotBlank()) onSaveName(editName.trim())
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15))
            ) { Text("SAVE", color = Color.Black, fontWeight = FontWeight.Black) }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("CLOSE", color = Color.White) }
        }
    )
}

@Composable
fun UidSearchModal(onSendRequest: (String) -> Unit, onClose: () -> Unit) {
    var searchUid by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFF0F172A),
        title = { Text("ADD FRIEND BY 8-DIGIT UID", color = Color.White, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchUid,
                    onValueChange = { if (it.length <= 8) searchUid = it },
                    label = { Text("Enter 8-Digit UID (e.g. 90441128)") },
                    singleLine = true
                )
                val matches = initialRiders.filter {
                    searchUid.isBlank() || it.uid.contains(searchUid) || it.name.contains(searchUid, true)
                }
                LazyColumn(modifier = Modifier.height(140.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(matches) { r ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1E293B))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(r.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("UID: ${r.uid} · Lv.${r.level}", color = Color(0xFF94A3B8), fontSize = 10.sp)
                            }
                            Button(
                                onClick = { onSendRequest(r.name) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) { Text("ADD", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Black) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("DONE", color = Color(0xFFFACC15)) } }
    )
}

@Composable
fun MailboxModal(mails: List<MailItem>, onClaim: (Int) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFF0F172A),
        title = { Text("IN-GAME MAILBOX", color = Color.White, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mails.forEach { m ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.title, color = Color(0xFFFACC15), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(m.body, color = Color.White, fontSize = 11.sp)
                        }
                        Button(
                            onClick = { onClaim(m.id) },
                            enabled = !m.claimed,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                        ) { Text(if (m.claimed) "CLAIMED" else "CLAIM", fontSize = 10.sp, color = Color.Black) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("CLOSE", color = Color.White) } }
    )
}

@Composable
fun SettingsModal(onClose: () -> Unit, onApply: (String, String) -> Unit) {
    var gfx by remember { mutableStateOf("ULTRA HD") }
    var fps by remember { mutableStateOf("60 FPS") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFF0F172A),
        title = { Text("GRAPHICS & HUD SETTINGS", color = Color.White, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Graphics Preset", color = Color(0xFF94A3B8), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("SMOOTH", "HD", "ULTRA HD").forEach { item ->
                        FilterChip(selected = gfx == item, onClick = { gfx = item }, label = { Text(item, fontSize = 11.sp) })
                    }
                }
                Text("Frame Rate", color = Color(0xFF94A3B8), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("30 FPS", "60 FPS", "90 FPS").forEach { item ->
                        FilterChip(selected = fps == item, onClick = { fps = item }, label = { Text(item, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(gfx, fps) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15))
            ) { Text("APPLY", color = Color.Black, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("CANCEL", color = Color.White) } }
    )
}

@Composable
fun MapModeModal(currentMap: String, currentMode: String, onConfirm: (String, String) -> Unit, onClose: () -> Unit) {
    var tempMap by remember { mutableStateOf(currentMap) }
    var tempMode by remember { mutableStateOf(currentMode) }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFF0F172A),
        title = { Text("SELECT MAP & RACE MODE", color = Color(0xFFFACC15), fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tracks", color = Color(0xFF94A3B8), fontSize = 11.sp)
                gameMaps.forEach { m ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (tempMap == m) Color(0xFFFACC15) else Color(0xFF1E293B))
                            .clickable { tempMap = m }
                            .padding(8.dp)
                    ) {
                        Text(m, color = if (tempMap == m) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Text("Match Mode", color = Color(0xFF94A3B8), fontSize = 11.sp)
                gameModes.forEach { md ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (tempMode == md) Color(0xFF38BDF8) else Color(0xFF1E293B))
                            .clickable { tempMode = md }
                            .padding(8.dp)
                    ) {
                        Text(md, color = if (tempMode == md) Color.Black else Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(tempMap, tempMode) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFACC15))
            ) { Text("CONFIRM", color = Color.Black, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("CANCEL", color = Color.White) } }
    )
}
