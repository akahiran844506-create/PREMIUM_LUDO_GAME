package com.premiumludo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.premiumludo.game.*
import com.premiumludo.ui.GameViewModel
import com.premiumludo.ui.UiState
import kotlin.math.hypot

private val Ink = Color(0xFF111522)
private val Panel = Color(0xFF1B2232)
private val Gold = Color(0xFFEBC777)
private val Muted = Color(0xFF9AA5B7)
private val colors = mapOf(ColorId.RED to Color(0xFFDA5262), ColorId.GREEN to Color(0xFF42A987), ColorId.YELLOW to Color(0xFFE7B84F), ColorId.BLUE to Color(0xFF5D83D8))

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { PremiumLudo(vm) } }
}

@Composable private fun PremiumLudo(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val scheme = if (state.settings.dark) darkColorScheme(primary = Gold, background = Ink, surface = Panel, onBackground = Color(0xFFF5F2EA), onSurface = Color(0xFFF5F2EA)) else lightColorScheme(primary = Color(0xFF8E6E32), background = Color(0xFFF6F2E9), surface = Color.White, onBackground = Color(0xFF20232B), onSurface = Color(0xFF20232B))
    MaterialTheme(colorScheme = scheme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (state.page) {
                "splash" -> Splash { vm.page("onboarding") }
                "onboarding" -> Onboarding { vm.page("home") }
                "home" -> Home(state, vm)
                "mode" -> ModeScreen(vm)
                "players" -> PlayerScreen(vm)
                "difficulty" -> DifficultyScreen(vm)
                "game" -> state.game?.let { GameScreen(it, state.notice, vm) } ?: Home(state, vm)
                "settings" -> SettingsScreen(state, vm)
                "rules" -> InfoPage("How to play", "Roll a six to bring a token onto its start square. Move clockwise by the number shown. Land on an opponent outside a safe square to send that token home. Finish your route with an exact roll. A six, capture, or reaching home earns another turn. Three consecutive sixes pass your turn.", vm)
                "profile" -> InfoPage("Player profile", "Local profile · Guest player\nMatches are played on this device. No account is required.", vm)
                "leaderboard" -> InfoPage("Leaderboard", "Local matches only\nComplete a game to see its winner here. Match history storage is not yet enabled.", vm)
                "privacy" -> InfoPage("Privacy", "PREMIUM LUDO runs offline. This build does not request network access or collect personal data. Preferences and the current match are stored on this device.", vm)
                else -> InfoPage("About PREMIUM LUDO", "An original local Ludo game built for Android. Version 1.0.0 · Standard rules · Offline play", vm)
            }
        }
    }
}

@Composable private fun Splash(next: () -> Unit) { LaunchedEffect(Unit) { kotlinx.coroutines.delay(500); next() }; Column(Modifier.fillMaxSize().background(Ink), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { DiceMark(88); Text("PREMIUM", color = Gold, fontSize = 16.sp, letterSpacing = 5.sp, modifier = Modifier.padding(top = 18.dp)); Text("LUDO", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Black, letterSpacing = 7.sp) } }
@Composable private fun Onboarding(next: () -> Unit) { Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { DiceMark(84); Text("A timeless game,\nmade for your table.", fontSize = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 28.dp)); Text("Play together on one phone or challenge three levels of computer opponents.", color = Muted, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 18.dp)); PrimaryButton("Let’s play", next) } }
@Composable private fun Home(s: UiState, vm: GameViewModel) { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text("PREMIUM", color = Gold, letterSpacing = 3.sp, fontSize = 12.sp); Text("LUDO", fontWeight = FontWeight.Black, fontSize = 32.sp, letterSpacing = 4.sp) }; IconButton(onClick = { vm.page("settings") }) { Icon(Icons.Default.Settings, "Settings") } }
    Spacer(Modifier.height(16.dp)); Text("Your next move awaits.", color = Muted, fontSize = 16.sp)
    Spacer(Modifier.height(22.dp)); Surface(color = Panel, shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) { Column(Modifier.padding(22.dp)) { Text("THE CLASSIC, REIMAGINED", color = Gold, fontSize = 11.sp, letterSpacing = 1.4.sp); Text("Gather round.\nRoll for glory.", fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)); PrimaryButton("Start a match", { vm.page("mode") }) } }
    s.game?.let { g -> Spacer(Modifier.height(12.dp)); SecondaryButton("Resume match · ${g.current.name} to play", { vm.resume() }) }
    Spacer(Modifier.height(22.dp)); Text("YOUR GAME", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { HomeTile("How to play", "Rules", Icons.Default.Casino) { vm.page("rules") }; HomeTile("Your profile", "Local", Icons.Default.Person) { vm.page("profile") } }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) { HomeTile("Standings", "Scores", Icons.Default.EmojiEvents) { vm.page("leaderboard") }; HomeTile("Preferences", "Sound & theme", Icons.Default.Palette) { vm.page("settings") } }
    Spacer(Modifier.height(18.dp)); Text("Local play · No account required", color = Muted, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
} }
@Composable private fun RowScope.HomeTile(title: String, detail: String, icon: androidx.compose.ui.graphics.vector.ImageVector, click: () -> Unit) { Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).height(104.dp).clickable(onClick = click)) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) { Icon(icon, null, tint = Gold, modifier = Modifier.size(20.dp)); Column { Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(detail, color = Muted, fontSize = 11.sp) } } } }

@Composable private fun ModeScreen(vm: GameViewModel) { PageShell("Choose your table", vm) { Text("Play together or take on the house.", color = Muted); Spacer(Modifier.height(18.dp)); ActionCard("Local multiplayer", "2 to 4 players · Pass the phone", { vm.page("players") }); Spacer(Modifier.height(12.dp)); ActionCard("Play vs computer", "Three AI opponents · Choose difficulty", { vm.page("difficulty") }); Spacer(Modifier.height(14.dp)); Text("Both modes use the same standard rules.", color = Muted, fontSize = 12.sp) } }
@Composable private fun PlayerScreen(vm: GameViewModel) { PageShell("Player selection", vm) { Text("How many are playing?", color = Muted); Spacer(Modifier.height(18.dp)); (2..4).forEach { n -> ActionCard("$n players", "${n - 1} ${if (n == 2) "opponent" else "opponents"} at this device", { vm.startLocal(n) }); Spacer(Modifier.height(10.dp)) } } }
@Composable private fun DifficultyScreen(vm: GameViewModel) { PageShell("Choose a rival", vm) { Text("Three computer players join your table.", color = Muted); Spacer(Modifier.height(16.dp)); Difficulty.entries.forEach { d -> ActionCard(d.name.lowercase().replaceFirstChar { it.uppercase() }, when(d) { Difficulty.EASY -> "A relaxed, unpredictable game"; Difficulty.MEDIUM -> "Looks for captures and safety"; Difficulty.HARD -> "Prioritizes captures, safety and finishing" }, { vm.startLocal(4, true, d) }); Spacer(Modifier.height(10.dp)) } } }
@Composable private fun SettingsScreen(s: UiState, vm: GameViewModel) { PageShell("Settings", vm) { ToggleRow("Dark theme", Icons.Default.Palette, s.settings.dark) { vm.setting("dark", it) }; ToggleRow("Sound effects", Icons.Default.VolumeUp, s.settings.sound) { vm.setting("sound", it) }; ToggleRow("Vibration", Icons.Default.Vibration, s.settings.vibration) { vm.setting("vibration", it) }; Spacer(Modifier.height(16.dp)); Text("Language", fontWeight = FontWeight.SemiBold); Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) { listOf("en" to "English", "hi" to "हिन्दी").forEach { (code, label) -> FilterChip(selected = s.settings.language == code, onClick = { vm.language(code) }, label = { Text(label) }) } }; Text("Language selection is saved; translations are not included in this build.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)); Spacer(Modifier.height(18.dp)); listOf("Rules & help" to "rules", "Leaderboard" to "leaderboard", "Privacy policy" to "privacy", "About" to "about").forEach { (label, page) -> TextButton(onClick = { vm.page(page) }, modifier = Modifier.fillMaxWidth()) { Text(label, modifier = Modifier.fillMaxWidth()) } } } }
@Composable private fun ToggleRow(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, checked: Boolean, onChange: (Boolean) -> Unit) { Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Gold); Text(title, modifier = Modifier.weight(1f).padding(start = 12.dp)); Switch(checked, onChange) } }

@Composable private fun GameScreen(g: GameState, notice: String?, vm: GameViewModel) {
    if (g.winner != null) { Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text("MATCH COMPLETE", color = Gold, letterSpacing = 2.sp); Text("${g.players[g.winner].name} wins!", fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(16.dp)); PrimaryButton("Play again", { vm.page("mode") }); TextButton(onClick = { vm.page("home") }) { Text("Back to home") } }; return }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = { vm.page("home") }) { Icon(Icons.Default.ArrowBack, "Back") }; Column(Modifier.weight(1f)) { Text("PREMIUM LUDO", color = Gold, letterSpacing = 2.sp, fontSize = 11.sp); Text("${g.current.name}'s turn", fontSize = 19.sp, fontWeight = FontWeight.Bold) }; Surface(color = colors.getValue(g.current.color), shape = CircleShape) { Text("${g.current.color.name.first()}", color = Color.White, modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold) } }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) { g.players.forEachIndexed { i, p -> Surface(color = if (i == g.currentPlayer) colors.getValue(p.color).copy(alpha = .24f) else Panel, shape = RoundedCornerShape(12.dp)) { Row(Modifier.padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(8.dp).clip(CircleShape).background(colors.getValue(p.color))); Text(" ${p.name}", fontSize = 11.sp, fontWeight = if (i == g.currentPlayer) FontWeight.Bold else FontWeight.Normal) } } } }
        Board(g, vm::move, Modifier.fillMaxWidth().aspectRatio(1f))
        val diceRotation by animateFloatAsState((g.dice ?: 0) * 360f, animationSpec = tween(450), label = "dice-roll")
        Spacer(Modifier.height(7.dp)); Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) { Surface(color = Color(0xFF2A3040), shape = RoundedCornerShape(12.dp), modifier = Modifier.size(56.dp).clickable(enabled = g.dice == null && !g.current.isComputer) { vm.roll() }) { Box(contentAlignment = Alignment.Center, modifier = Modifier.graphicsLayer { rotationZ = diceRotation }) { Text(g.dice?.toString() ?: "ROLL", fontSize = if (g.dice == null) 13.sp else 28.sp, fontWeight = FontWeight.Bold, color = if (g.dice == null) Gold else Color.White) } }; Column(Modifier.weight(1f).padding(start = 14.dp)) { Text(notice ?: g.lastMessage, fontSize = 13.sp, fontWeight = FontWeight.Medium); Text("${g.tokens[g.currentPlayer].count { it.isFinished }} / 4 home", fontSize = 11.sp, color = Muted) }; Button(onClick = vm::roll, enabled = g.dice == null && !g.current.isComputer) { Text(if (g.dice == null) "Roll dice" else "Choose token") } } }
        if (g.dice != null && !g.current.isComputer) Text("Tap one of your highlighted tokens on the board", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

private val ring = listOf(6 to 1,6 to 2,6 to 3,6 to 4,6 to 5,5 to 6,4 to 6,3 to 6,2 to 6,1 to 6,0 to 6,0 to 7,0 to 8,1 to 8,2 to 8,3 to 8,4 to 8,5 to 8,6 to 9,6 to 10,6 to 11,6 to 12,6 to 13,6 to 14,7 to 14,8 to 14,8 to 13,8 to 12,8 to 11,8 to 10,8 to 9,9 to 8,10 to 8,11 to 8,12 to 8,13 to 8,14 to 8,14 to 7,14 to 6,13 to 6,12 to 6,11 to 6,10 to 6,9 to 6,8 to 5,8 to 4,8 to 3,8 to 2,8 to 1,8 to 0,7 to 0,6 to 0)
private fun startIndex(c: ColorId) = when(c) { ColorId.RED -> 0; ColorId.GREEN -> 13; ColorId.YELLOW -> 26; ColorId.BLUE -> 39 }
private fun point(c: ColorId, progress: Int): Pair<Float,Float> { if (progress in 0..51) { val (r,col) = ring[(startIndex(c) + progress) % 52]; return r + .5f to col + .5f }; val lane = progress - 52; return when(c) { ColorId.RED -> 7.5f to (1.5f + lane); ColorId.GREEN -> (1.5f + lane) to 7.5f; ColorId.YELLOW -> 7.5f to (13.5f - lane); ColorId.BLUE -> (13.5f - lane) to 7.5f } }
private val house = mapOf(ColorId.RED to (2.5f to 2.5f), ColorId.GREEN to (2.5f to 12.5f), ColorId.YELLOW to (12.5f to 12.5f), ColorId.BLUE to (12.5f to 2.5f))

@Composable private fun Board(g: GameState, onMove: (Int) -> Unit, modifier: Modifier = Modifier) {
    val legal = remember(g) { LudoEngine.legalMoves(g).toSet() }
    val targets = remember(g.tokens, g.players) { g.players.flatMapIndexed { pi, player -> g.tokens[pi].mapIndexed { ti, token ->
        if (token.isHome) { val (hx,hy)=house.getValue(player.color); (hx+(ti%2-.5f)*1.15f) to (hy+(ti/2-.5f)*1.15f) } else point(player.color,token.progress)
    } } }
    val animated = targets.map { (tx,ty) ->
        val x by animateFloatAsState(tx, tween(360), label = "token-x")
        val y by animateFloatAsState(ty, tween(360), label = "token-y")
        x to y
    }
    Canvas(modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFFF3EBDC)).pointerInput(g) { detectTapGestures { tap ->
        val unit = size.width / 15f; val px = tap.x / unit; val py = tap.y / unit
        var best: Pair<Int,Float>? = null
        g.tokens[g.currentPlayer].forEachIndexed { index, token ->
            val (x,y) = if (token.isHome) { val (hx,hy) = house.getValue(g.current.color); (hx + (index % 2 - .5f) * 1.25f) to (hy + (index / 2 - .5f) * 1.25f) } else point(g.current.color, token.progress)
            val d = hypot(px - x, py - y); if (d < .65f && (best == null || d < best!!.second)) best = index to d
        }
        best?.first?.let { if (it in legal) onMove(it) }
    } }) {
        val u = size.width / 15f
        fun rect(r: Int, c: Int, spanR: Int, spanC: Int, color: Color) { drawRect(color, androidx.compose.ui.geometry.Offset(c*u,r*u), androidx.compose.ui.geometry.Size(spanC*u,spanR*u)) }
        val base = Color(0xFFFFFCF6); drawRect(base)
        rect(0,0,6,6,colors.getValue(ColorId.RED)); rect(0,9,6,6,colors.getValue(ColorId.GREEN)); rect(9,9,6,6,colors.getValue(ColorId.YELLOW)); rect(9,0,6,6,colors.getValue(ColorId.BLUE))
        ring.forEachIndexed { i,(r,c) -> rect(r,c,1,1, if (i in setOf(0,8,13,21,26,34,39,47)) Color(0xFFE5DCCB) else base) }
        (1..5).forEach { i -> rect(7,i,1,1,colors.getValue(ColorId.RED).copy(alpha=.8f)); rect(i,7,1,1,colors.getValue(ColorId.GREEN).copy(alpha=.8f)); rect(7,14-i,1,1,colors.getValue(ColorId.YELLOW).copy(alpha=.8f)); rect(14-i,7,1,1,colors.getValue(ColorId.BLUE).copy(alpha=.8f)) }
        // Four clean wedges form the destination centre.
        val cx=7.5f*u; val cy=7.5f*u
        listOf(ColorId.RED to listOf(6f to 6f,7.5f to 7.5f,6f to 9f), ColorId.GREEN to listOf(6f to 9f,7.5f to 7.5f,9f to 9f), ColorId.YELLOW to listOf(9f to 9f,7.5f to 7.5f,9f to 6f), ColorId.BLUE to listOf(9f to 6f,7.5f to 7.5f,6f to 6f)).forEach { (color,pts) -> val path=Path().apply { moveTo(pts[0].second*u,pts[0].first*u); lineTo(cx,cy); lineTo(pts[2].second*u,pts[2].first*u); close() }; drawPath(path,colors.getValue(color)) }
        // Home pads and four token sockets.
        g.players.forEach { player -> val (hx,hy)=house.getValue(player.color); val col=colors.getValue(player.color); drawCircle(base, 1.9f*u, androidx.compose.ui.geometry.Offset(hy*u,hx*u)); repeat(4) { idx -> val x=(hx+(idx%2-.5f)*1.15f)*u; val y=(hy+(idx/2-.5f)*1.15f)*u; drawCircle(col.copy(alpha=.18f),.29f*u,androidx.compose.ui.geometry.Offset(x,y)) } }
        // Tokens, with small offsets when tokens share a square.
        var drawIndex = 0
        g.players.forEachIndexed { pi, player -> g.tokens[pi].forEachIndexed { ti, token ->
            val (x,y) = animated[drawIndex++]
            val same = g.tokens[pi].withIndex().filter { it.value.progress == token.progress && !token.isHome }
            val offset = if (same.size > 1) ((same.indexOfFirst { it.index == ti } - (same.size-1)/2f)*.25f) else 0f
            val radius = if (token.isHome) .17f else .24f
            drawCircle(Color(0x77000000), radius*u, androidx.compose.ui.geometry.Offset((x+.025f+offset)*u,(y+.035f)*u))
            drawCircle(colors.getValue(player.color), radius*u, androidx.compose.ui.geometry.Offset((x+offset)*u,y*u))
            drawCircle(Color.White.copy(alpha=.75f),radius*u,androidx.compose.ui.geometry.Offset((x+offset)*u,y*u),style=Stroke(1.6f))
            if (pi == g.currentPlayer && ti in legal) drawCircle(Gold,radius*1.35f*u,androidx.compose.ui.geometry.Offset((x+offset)*u,y*u),style=Stroke(2.5f))
        } }
    }
}

@Composable private fun PageShell(title: String, vm: GameViewModel, content: @Composable ColumnScope.() -> Unit) { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = { vm.page("home") }) { Icon(Icons.Default.ArrowBack, "Back") }; Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(14.dp)); content } }
@Composable private fun InfoPage(title: String, body: String, vm: GameViewModel) = PageShell(title, vm) { Text(body, color = Muted, fontSize = 16.sp, lineHeight = 25.sp); if (title == "Leaderboard") { Spacer(Modifier.height(18.dp)); Button(onClick = { vm.page("mode") }) { Text("Play a match") } } }
@Composable private fun ActionCard(title: String, subtitle: String, onClick: () -> Unit) { Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) { Column(Modifier.padding(18.dp)) { Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) } } }
@Composable private fun PrimaryButton(label: String, onClick: () -> Unit) { Button(onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(15.dp)) { Text(label, fontWeight = FontWeight.Bold) } }
@Composable private fun SecondaryButton(label: String, onClick: () -> Unit) { OutlinedButton(onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(15.dp)) { Text(label) } }
@Composable private fun DiceMark(size: Int) { Surface(color = Gold, shape = RoundedCornerShape(22.dp), modifier = Modifier.size(size.dp)) { Box(contentAlignment = Alignment.Center) { Text("⚄", fontSize = (size*.68).sp, color = Ink, fontWeight = FontWeight.Black) } } }
