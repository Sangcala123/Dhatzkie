package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BoostGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HealGreen
import com.example.ui.theme.OliveBg
import com.example.ui.theme.OliveBorder
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.OliveSurfaceHigh
import com.example.ui.theme.OliveVoid
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan

@Composable
fun LobbyScreen(
    stats: CareerStats,
    selectedMode: GameMode,
    selectedSkin: OperatorSkin,
    selectedPerk: DropPerk,
    settings: GameSettings,
    onSelectMode: (GameMode) -> Unit,
    onToggleSound: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onDropIn: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OliveBg),
    ) {
        // Full-bleed tropical airdrop hero background art
        Image(
            painter = painterResource(id = R.drawable.img_lobby_hero),
            contentDescription = "Ros Pinasarap Tropical Island Key Art",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Tactical olive gradient scrim for ultra-crisp legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to OliveVoid.copy(alpha = 0.72f),
                        0.38f to OliveVoid.copy(alpha = 0.35f),
                        0.68f to OliveBg.copy(alpha = 0.88f),
                        1.0f to OliveVoid.copy(alpha = 0.98f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // --- TOP OPERATOR HEADER ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_operator_avatar),
                        contentDescription = "Operator Avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, SunGold, RoundedCornerShape(12.dp)),
                    )
                    Column {
                        Text("KASAMA", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${stats.wins} WINS",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunGold,
                            )
                            Text(
                                "• ${stats.totalKills} KILLS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = OliveVoid.copy(alpha = 0.72f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, OliveBorder, CircleShape),
                    ) {
                        IconButton(onClick = onToggleSound, modifier = Modifier.testTag("toggle_sound_button")) {
                            Icon(
                                imageVector = if (settings.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = "Toggle Sound",
                                tint = if (settings.soundEnabled) SunGold else TextMuted,
                            )
                        }
                    }
                    Surface(
                        color = OliveVoid.copy(alpha = 0.72f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, OliveBorder, CircleShape),
                    ) {
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("settings_button")) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = TextPrimary)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // --- BRAND TITLE EMBLEM ---
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .background(SunGold, RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "ROS PINASARAP",
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary,
                    fontSize = 40.sp,
                )
                Text(
                    text = "ISLA SURVIVAL • BATTLE ROYALE",
                    style = MaterialTheme.typography.labelLarge,
                    color = SunGold,
                    letterSpacing = 2.sp,
                )
            }

            Spacer(Modifier.height(14.dp))

            // --- FEATURED AIRDROP CALLOUT CARD ---
            Surface(
                color = OliveSurface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SunGold.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                    .clickable { onOpenArmory() },
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_airdrop_art),
                        contentDescription = "Supply Airdrop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(88.dp)
                            .height(62.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LOADOUT: ${selectedSkin.title} • ${selectedPerk.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SunGold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Drop into Bahay Kubo, Jeepney Yard & grab Airdrop AWM + Halo-Halo Boost.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // --- MODE SELECTOR CHIPS ---
            Text("SELECT DROP MODE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GameMode.entries.forEach { mode ->
                    val selected = mode == selectedMode
                    Surface(
                        color = if (selected) SunGold.copy(alpha = 0.18f) else OliveSurface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) SunGold else OliveBorder,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_${mode.name.lowercase()}"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) SunGold else TextPrimary,
                                fontSize = 14.sp,
                            )
                            Text(
                                text = "${mode.totalSurvivors} Players",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) TextPrimary else TextMuted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // --- BOTTOM ACTIONS: ARMORY, CAREER, DROP IN ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(58.dp)
                        .border(1.dp, OliveBorder, RoundedCornerShape(14.dp))
                        .clickable { onOpenArmory() }
                        .testTag("armory_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = "Armory", tint = TextPrimary, modifier = Modifier.size(20.dp))
                        Text("ARMORY", style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontSize = 9.sp)
                    }
                }
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(58.dp)
                        .border(1.dp, OliveBorder, RoundedCornerShape(14.dp))
                        .clickable { onOpenStats() }
                        .testTag("career_button"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.BarChart, contentDescription = "Career Stats", tint = TextPrimary, modifier = Modifier.size(20.dp))
                        Text("CAREER", style = MaterialTheme.typography.labelSmall, color = TextSecondary, fontSize = 9.sp)
                    }
                }
                Button(
                    onClick = onDropIn,
                    colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = OliveVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("drop_in_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("DROP IN", style = MaterialTheme.typography.headlineMedium, fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
fun ArmoryScreen(
    selectedSkin: OperatorSkin,
    selectedPerk: DropPerk,
    onSelectSkin: (OperatorSkin) -> Unit,
    onSelectPerk: (DropPerk) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OliveBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubScreenTopBar(title = "ARMORY & LOADOUT", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live Operator Skin Preview
            item {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SunGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .background(OliveVoid, RoundedCornerShape(14.dp))
                                .border(1.5.dp, selectedSkin.visorColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawCircle(selectedSkin.accentColor.copy(alpha = 0.16f), radius = 36f, center = Offset(cx, cy))
                                drawRoundRect(selectedSkin.suitColor, Offset(cx - 18f, cy - 22f), Size(36f, 44f), CornerRadius(14f))
                                drawLine(Color(0xFF1F2421), Offset(cx + 8f, cy + 8f), Offset(cx + 36f, cy + 8f), 7f, cap = StrokeCap.Round)
                                drawCircle(selectedSkin.helmetColor, radius = 19f, center = Offset(cx, cy))
                                drawRoundRect(selectedSkin.visorColor, Offset(cx + 6f, cy - 10f), Size(11f, 20f), CornerRadius(5f))
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("OPERATOR OUTFIT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(selectedSkin.title, style = MaterialTheme.typography.displayMedium, color = SunGold)
                            Text(selectedSkin.subtitle, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                        }
                    }
                }
            }

            // Skin selector grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OperatorSkin.entries.forEach { skin ->
                        val active = skin == selectedSkin
                        Surface(
                            color = if (active) OliveSurfaceHigh else OliveSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) SunGold else OliveBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectSkin(skin) },
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(skin.helmetColor, CircleShape)
                                        .border(2.dp, skin.visorColor, CircleShape),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(skin.title, style = MaterialTheme.typography.labelLarge, color = if (active) SunGold else TextPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Drop Perks
            item {
                Spacer(Modifier.height(4.dp))
                Text("STARTING DROP PERK", style = MaterialTheme.typography.labelLarge, color = SunGold)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropPerk.entries.forEach { perk ->
                        val active = perk == selectedPerk
                        Surface(
                            color = if (active) SunGold.copy(alpha = 0.14f) else OliveSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) SunGold else OliveBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { onSelectPerk(perk) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(perk.title, style = MaterialTheme.typography.titleMedium, color = if (active) SunGold else TextPrimary)
                                    Text(perk.shortDesc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                if (active) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = SunGold)
                                }
                            }
                        }
                    }
                }
            }

            // Weapon Catalog
            item {
                Spacer(Modifier.height(4.dp))
                Text("ISLAND ARSENAL", style = MaterialTheme.typography.labelLarge, color = SunGold)
            }

            items(WeaponId.entries.filter { it != WeaponId.PISTOL }) { w ->
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, w.rarityColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(w.displayName, style = MaterialTheme.typography.headlineMedium, color = w.rarityColor)
                            Surface(color = w.rarityColor.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = w.shortTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = w.rarityColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(w.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        WeaponStatRow("DMG", (w.damage * w.pellets / 95f).coerceIn(0f, 1f), DangerRed)
                        WeaponStatRow("RATE", (w.fireRate / 11f).coerceIn(0f, 1f), SunGold)
                        WeaponStatRow("RANGE", (w.range / 950f).coerceIn(0f, 1f), ZoneCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponStatRow(label: String, value: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.width(48.dp))
        LinearProgressIndicator(
            progress = { value },
            color = color,
            trackColor = Color(0x22FFFFFF),
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
fun StatsScreen(
    stats: CareerStats,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val winRate = if (stats.matchesPlayed > 0) ((stats.wins.toFloat() / stats.matchesPlayed) * 100f).toInt() else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OliveBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubScreenTopBar(title = "CAREER STATS", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CareerKpiCard("PANANAIG", stats.wins.toString(), Icons.Rounded.EmojiEvents, SunGold, Modifier.weight(1f))
                    CareerKpiCard("ELIMINATIONS", stats.totalKills.toString(), Icons.Rounded.GpsFixed, DangerRed, Modifier.weight(1f))
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CareerKpiCard("WIN RATE", "$winRate%", Icons.Rounded.MilitaryTech, HealGreen, Modifier.weight(1f))
                    CareerKpiCard("BEST KILLS", stats.bestKillsInMatch.toString(), Icons.Rounded.BarChart, ZoneCyan, Modifier.weight(1f))
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text("RECENT MATCHES", style = MaterialTheme.typography.labelLarge, color = SunGold)
            }

            if (stats.recentMatches.isEmpty()) {
                item {
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, OliveBorder, RoundedCornerShape(16.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No matches played yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Drop onto Isla Pinasarap to log your first Pananaig!", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                    }
                }
            } else {
                items(stats.recentMatches) { m ->
                    val won = m.rank == 1
                    Surface(
                        color = OliveSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (won) SunGold.copy(alpha = 0.7f) else OliveBorder, RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = if (won) "#1 PANANAIG!" else "RANK #${m.rank} / ${m.totalSurvivors}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (won) SunGold else TextPrimary,
                                )
                                Text(
                                    text = "${m.modeName} • ${m.weaponUsed} • ${m.survivalSec / 60}:${(m.survivalSec % 60).toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${m.kills} KILLS", style = MaterialTheme.typography.labelLarge, color = BoostGold)
                                Text("${m.damage} DMG", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerKpiCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = OliveSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, OliveBorder, RoundedCornerShape(14.dp)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.displayMedium, color = accent, fontSize = 26.sp)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    var showConfirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OliveBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        SubScreenTopBar(title = "SETTINGS", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingToggleRow(
                title = "Sound Effects",
                subtitle = "Synthesized gunfire, explosions, and victory audio",
                checked = settings.soundEnabled,
                onChecked = { onUpdateSettings(settings.copy(soundEnabled = it)) },
            )
            SettingToggleRow(
                title = "Haptic Feedback",
                subtitle = "Tactile vibration on shots, hits, and eliminations",
                checked = settings.hapticsEnabled,
                onChecked = { onUpdateSettings(settings.copy(hapticsEnabled = it)) },
            )
            SettingToggleRow(
                title = "Auto-Fire on Aim Stick",
                subtitle = "Fire automatically when dragging the right aim pad",
                checked = settings.autoFire,
                onChecked = { onUpdateSettings(settings.copy(autoFire = it)) },
            )
            SettingToggleRow(
                title = "Smart Aim Assist",
                subtitle = "Gently snap aim toward visible nearby enemies",
                checked = settings.aimAssist,
                onChecked = { onUpdateSettings(settings.copy(aimAssist = it)) },
            )
            SettingToggleRow(
                title = "Large Joysticks",
                subtitle = "Increase thumbstick touch radius for comfort",
                checked = settings.largeControls,
                onChecked = { onUpdateSettings(settings.copy(largeControls = it)) },
            )

            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = { showConfirmReset = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerRed)
                Spacer(Modifier.width(8.dp))
                Text("RESET CAREER STATS", color = DangerRed, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showConfirmReset) {
        AlertDialog(
            onDismissRequest = { showConfirmReset = false },
            containerColor = OliveSurface,
            title = { Text("Reset Career Stats?", color = TextPrimary) },
            text = { Text("All wins, kills, and match history will be cleared from this device.", color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetStats()
                        showConfirmReset = false
                    },
                ) {
                    Text("RESET", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmReset = false }) {
                    Text("CANCEL", color = TextPrimary)
                }
            },
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    Surface(
        color = OliveSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, OliveBorder, RoundedCornerShape(14.dp)),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
            Switch(
                checked = checked,
                onCheckedChange = onChecked,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OliveVoid,
                    checkedTrackColor = SunGold,
                ),
            )
        }
    }
}

@Composable
private fun SubScreenTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = SunGold)
        }
        Spacer(Modifier.width(4.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
    }
}
