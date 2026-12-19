package com.example.game

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BoostGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HealGreen
import com.example.ui.theme.OliveBg
import com.example.ui.theme.OliveBorder
import com.example.ui.theme.OliveSurface
import com.example.ui.theme.OliveVoid
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.ZoneCyan
import kotlin.math.hypot

@Composable
fun GameScreen(
    mode: GameMode,
    skin: OperatorSkin,
    perk: DropPerk,
    settings: GameSettings,
    soundEngine: SoundEngine,
    onMatchFinished: (MatchRecord) -> Unit,
    onExitToLobby: () -> Unit,
) {
    val view = LocalView.current
    val engine = remember {
        GameEngine(
            soundEngine = soundEngine,
            onMatchFinished = onMatchFinished,
            onHaptic = { type ->
                if (settings.hapticsEnabled) {
                    val code = when (type) {
                        GameEngine.HapticType.SHOT -> HapticFeedbackConstants.CLOCK_TICK
                        GameEngine.HapticType.HIT -> HapticFeedbackConstants.KEYBOARD_TAP
                        GameEngine.HapticType.KILL -> HapticFeedbackConstants.LONG_PRESS
                        GameEngine.HapticType.EXPLOSION -> HapticFeedbackConstants.LONG_PRESS
                        GameEngine.HapticType.DAMAGE -> HapticFeedbackConstants.VIRTUAL_KEY
                    }
                    view.performHapticFeedback(code)
                }
            },
        )
    }

    var frameTick by remember { mutableLongStateOf(0L) }
    var hud by remember { mutableStateOf(GameHudSnapshot()) }
    var matchToken by remember { mutableLongStateOf(1L) }

    LaunchedEffect(matchToken) {
        engine.startNewMatch(mode, skin, perk, settings)
        hud = engine.buildHudSnapshot()
        var lastNanos = 0L
        var hudAccum = 0f
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) lastNanos = nanos
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                engine.tick(dt)
                frameTick++
                hudAccum += dt
                if (hudAccum >= 0.06f) {
                    hudAccum = 0f
                    hud = engine.buildHudSnapshot()
                }
            }
        }
    }

    BackHandler {
        when {
            engine.isMapExpanded -> {
                engine.isMapExpanded = false
                hud = engine.buildHudSnapshot()
            }
            hud.phase == MatchPhase.VICTORY || hud.phase == MatchPhase.ELIMINATED -> onExitToLobby()
            else -> {
                engine.isPaused = !engine.isPaused
                hud = engine.buildHudSnapshot()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OliveVoid),
    ) {
        val joystickSize = if (settings.largeControls) 136.dp else 116.dp
        val isCompactWidth = maxWidth < 460.dp

        // Full-bleed live Battle Royale Canvas
        GameWorldCanvas(
            engine = engine,
            frameTick = frameTick,
            modifier = Modifier.fillMaxSize(),
        )

        // Safe-area HUD overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // --- TOP BAR: Minimap (Left), Kill Feed (Center), Alive/Kills/Pause (Right) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                // Minimap button
                Column(horizontalAlignment = Alignment.Start) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OliveVoid.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(if (isCompactWidth) 92.dp else 112.dp)
                            .border(1.5.dp, SunGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                            .clickable {
                                engine.isMapExpanded = true
                                hud = engine.buildHudSnapshot()
                            }
                            .testTag("minimap_button"),
                    ) {
                        MinimapCanvas(engine = engine, frameTick = frameTick, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = OliveVoid.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = hud.currentPoi,
                            style = MaterialTheme.typography.labelSmall,
                            color = SunGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Kill Feed & Zone warning (center)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (hud.airdropWarningTimer > 0f) {
                        Surface(
                            color = SunGold.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            Text(
                                text = "AIRDROP INBOUND",
                                style = MaterialTheme.typography.labelLarge,
                                color = OliveVoid,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    if (hud.playerOutsideZone && hud.phase == MatchPhase.ACTIVE) {
                        Surface(
                            color = DangerRed.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            Text(
                                text = "OUTSIDE SAFE ZONE!",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    hud.killFeed.take(2).forEach { entry ->
                        Surface(
                            color = if (entry.isPlayerInvolved) SunGold.copy(alpha = 0.25f) else OliveVoid.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .border(
                                    width = if (entry.isPlayerInvolved) 1.dp else 0.dp,
                                    color = if (entry.isPlayerInvolved) SunGold else Color.Transparent,
                                    shape = RoundedCornerShape(6.dp),
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.killer,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entry.isZoneKill) ZoneCyan else SunGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = " [${entry.weaponName}] ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                                Text(
                                    text = entry.victim,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Right Stats & Pause
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudBadge(
                            icon = Icons.Rounded.Group,
                            label = "ALIVE",
                            value = hud.aliveCount.toString(),
                            accent = TextPrimary,
                        )
                        HudBadge(
                            icon = Icons.Rounded.GpsFixed,
                            label = "KILLS",
                            value = hud.playerKills.toString(),
                            accent = SunGold,
                        )
                        Surface(
                            color = OliveVoid.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(1.dp, OliveBorder, RoundedCornerShape(8.dp)),
                        ) {
                            IconButton(
                                onClick = {
                                    engine.isPaused = true
                                    hud = engine.buildHudSnapshot()
                                },
                                modifier = Modifier.testTag("pause_button"),
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = TextPrimary)
                            }
                        }
                    }

                    // Zone timer chip
                    Surface(
                        color = if (hud.zoneShrinking) ZoneCyan.copy(alpha = 0.28f) else OliveVoid.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.border(1.dp, ZoneCyan.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = ZoneCyan, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Z${hud.zonePhase} ${if (hud.zoneShrinking) "CLOSING" else "WAIT"} ${hud.zoneTimerSec}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = ZoneCyan,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            // --- PLANE DROP PROMPT ---
            if (hud.phase == MatchPhase.PLANE) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        color = OliveVoid.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(1.dp, SunGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AirplanemodeActive, contentDescription = null, tint = SunGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "SELECT YOUR DROP ZONE",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { engine.ejectFromPlane() },
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = OliveVoid),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .width(210.dp)
                            .testTag("eject_button"),
                    ) {
                        Text(
                            text = "EJECT NOW",
                            style = MaterialTheme.typography.headlineMedium,
                            fontSize = 18.sp,
                        )
                    }
                }
            }

            // --- PARACHUTE STEER HINT ---
            if (hud.phase == MatchPhase.PARACHUTE) {
                Surface(
                    color = OliveVoid.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 74.dp)
                        .border(1.dp, SunGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                ) {
                    Text(
                        text = "STEER TO LAND • ${(hud.parachuteAltitude * 320).toInt()}m",
                        style = MaterialTheme.typography.labelLarge,
                        color = SunGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            // --- ACTIVE CONTROLS ---
            if (hud.phase == MatchPhase.ACTIVE || hud.phase == MatchPhase.PARACHUTE) {
                // Loot / Airdrop Prompt above bottom bars
                if (hud.nearLootLabel != null && hud.phase == MatchPhase.ACTIVE) {
                    Surface(
                        color = SunGold,
                        shape = RoundedCornerShape(24.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = if (isCompactWidth) 172.dp else 132.dp)
                            .clickable { engine.pickupNearbyLoot() }
                            .testTag("pickup_loot_button"),
                    ) {
                        Text(
                            text = hud.nearLootLabel!!,
                            style = MaterialTheme.typography.labelLarge,
                            color = OliveVoid,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        )
                    }
                }

                // Bottom Left: Virtual Movement Joystick
                VirtualJoystick(
                    sizeDp = joystickSize,
                    accentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 14.dp, start = 4.dp)
                        .testTag("move_joystick"),
                    onMove = { dx, dy, _ ->
                        engine.moveInputX = dx
                        engine.moveInputY = dy
                    },
                )

                // Bottom Center: HP / Armor / Weapon Slots
                if (!isCompactWidth) {
                    BottomStatusBar(
                        hud = hud,
                        onSelectSlot = { engine.switchWeaponSlot(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                    )
                } else {
                    // Compact phone layout: put HP & weapons neatly above the joysticks
                    BottomStatusBar(
                        hud = hud,
                        onSelectSlot = { engine.switchWeaponSlot(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 114.dp),
                    )
                }

                // Bottom Right: Aim/Fire Stick + Utility Action Buttons
                if (hud.phase == MatchPhase.ACTIVE) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 10.dp, end = 4.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Row of utility buttons: Halo-Halo, Medkit, Frag, Dash
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActionIconPill(
                                icon = Icons.Rounded.LocalCafe,
                                count = hud.haloHaloCount,
                                tint = BoostGold,
                                contentDesc = "Use Halo-Halo Boost",
                                tag = "boost_button",
                                onClick = { engine.startHeal(isBoost = true) },
                            )
                            ActionIconPill(
                                icon = Icons.Rounded.MedicalServices,
                                count = hud.medkits,
                                tint = HealGreen,
                                contentDesc = "Use Medkit",
                                tag = "medkit_button",
                                onClick = { engine.startHeal(isBoost = false) },
                            )
                            ActionIconPill(
                                icon = Icons.Rounded.Whatshot,
                                count = hud.grenades,
                                tint = Color(0xFFFF8A65),
                                contentDesc = "Throw Frag Grenade",
                                tag = "grenade_button",
                                onClick = { engine.throwGrenade() },
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActionIconPill(
                                    icon = Icons.Rounded.DirectionsRun,
                                    count = -1,
                                    tint = if (hud.dashCooldownRatio <= 0f) ZoneCyan else TextMuted,
                                    contentDesc = "Dash",
                                    tag = "dash_button",
                                    onClick = { engine.triggerDash() },
                                )
                                ActionIconPill(
                                    icon = Icons.Rounded.Refresh,
                                    count = -1,
                                    tint = if (hud.isReloading) SunGold else TextPrimary,
                                    contentDesc = "Reload",
                                    tag = "reload_button",
                                    onClick = { engine.startReload() },
                                )
                            }
                            // Aim & Fire Dual-Stick Pad
                            VirtualJoystick(
                                sizeDp = joystickSize,
                                accentColor = SunGold,
                                isFirePad = true,
                                modifier = Modifier.testTag("aim_fire_joystick"),
                                onMove = { dx, dy, dragging ->
                                    engine.aimInputX = dx
                                    engine.aimInputY = dy
                                    engine.isAimDragging = dragging
                                    engine.isManualFirePressed = dragging && hypot(dx, dy) > 0.25f
                                },
                            )
                        }
                    }
                }
            }
        }

        // --- EXPANDED TACTICAL MAP MODAL ---
        AnimatedVisibility(visible = engine.isMapExpanded, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC0A100C))
                    .clickable {
                        engine.isMapExpanded = false
                        hud = engine.buildHudSnapshot()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("ISLA PINASARAP • TACTICAL MAP", style = MaterialTheme.typography.headlineMedium, color = SunGold)
                        IconButton(onClick = {
                            engine.isMapExpanded = false
                            hud = engine.buildHudSnapshot()
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close map", tint = TextPrimary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .size(340.dp)
                            .border(2.dp, SunGold, RoundedCornerShape(16.dp)),
                    ) {
                        MinimapCanvas(engine = engine, frameTick = frameTick, showPoiLabels = true, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }

        // --- PAUSE OVERLAY ---
        AnimatedVisibility(visible = hud.isPaused && hud.phase != MatchPhase.VICTORY && hud.phase != MatchPhase.ELIMINATED, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC0E1510)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = OliveSurface,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .padding(24.dp)
                        .border(1.5.dp, SunGold.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = SunGold)
                        Text(
                            "Alive: ${hud.aliveCount} • Kills: ${hud.playerKills}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                engine.isPaused = false
                                hud = engine.buildHudSnapshot()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = OliveVoid),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { matchToken++ },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("RESTART MATCH", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExitToLobby,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text("EXIT TO LOBBY", color = DangerRed, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // --- VICTORY / ELIMINATED RESULTS OVERLAY ---
        AnimatedVisibility(
            visible = hud.phase == MatchPhase.VICTORY || hud.phase == MatchPhase.ELIMINATED,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            MatchResultOverlay(
                hud = hud,
                onPlayAgain = { matchToken++ },
                onBackToLobby = onExitToLobby,
            )
        }
    }
}

@Composable
private fun HudBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
) {
    Surface(
        color = OliveVoid.copy(alpha = 0.8f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(1.dp, OliveBorder, RoundedCornerShape(8.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, fontSize = 8.sp)
                Text(value, style = MaterialTheme.typography.labelMedium, color = accent, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun BottomStatusBar(
    hud: GameHudSnapshot,
    onSelectSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // HP + Armor + Energy Boost bars
        Surface(
            color = OliveVoid.copy(alpha = 0.82f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .width(230.dp)
                .border(1.dp, OliveBorder, RoundedCornerShape(10.dp)),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (hud.playerArmor > 0f && hud.playerMaxArmor > 0f) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = ZoneCyan, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        LinearProgressIndicator(
                            progress = { (hud.playerArmor / hud.playerMaxArmor).coerceIn(0f, 1f) },
                            color = ZoneCyan,
                            trackColor = Color(0x33FFFFFF),
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("LV${hud.playerArmorLevel}", style = MaterialTheme.typography.labelSmall, color = ZoneCyan, fontSize = 9.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { (hud.playerHp / hud.playerMaxHp).coerceIn(0f, 1f) },
                        color = if (hud.playerHp < 35f) DangerRed else HealGreen,
                        trackColor = Color(0x33FFFFFF),
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${hud.playerHp.toInt()}", style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontSize = 11.sp)
                }
                if (hud.playerEnergy > 1f) {
                    LinearProgressIndicator(
                        progress = { (hud.playerEnergy / 100f).coerceIn(0f, 1f) },
                        color = BoostGold,
                        trackColor = Color(0x22FFFFFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                }
            }
        }

        // Weapon Slots
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WeaponSlotPill(
                weapon = hud.slot0Weapon,
                ammo = hud.slot0Ammo,
                reserve = hud.ammoReserve,
                selected = hud.activeSlotIndex == 0,
                onClick = { onSelectSlot(0) },
                tag = "weapon_slot_0",
            )
            if (hud.slot1Weapon != null) {
                WeaponSlotPill(
                    weapon = hud.slot1Weapon,
                    ammo = hud.slot1Ammo,
                    reserve = hud.ammoReserve,
                    selected = hud.activeSlotIndex == 1,
                    onClick = { onSelectSlot(1) },
                    tag = "weapon_slot_1",
                )
            }
        }
    }
}

@Composable
private fun WeaponSlotPill(
    weapon: WeaponId,
    ammo: Int,
    reserve: Int,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        color = if (selected) OliveSurface else OliveVoid.copy(alpha = 0.72f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) SunGold else OliveBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .clickable { onClick() }
            .testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(weapon.rarityColor, CircleShape),
            )
            Column {
                Text(weapon.displayName, style = MaterialTheme.typography.labelLarge, color = if (selected) SunGold else TextSecondary, fontSize = 12.sp)
                Text("$ammo / $reserve", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ActionIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Int,
    tint: Color,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = OliveVoid.copy(alpha = 0.85f),
        modifier = Modifier
            .size(48.dp)
            .border(1.5.dp, tint.copy(alpha = 0.7f), CircleShape)
            .clickable { onClick() }
            .testTag(tag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(22.dp))
            if (count >= 0) {
                Surface(
                    shape = CircleShape,
                    color = tint,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp),
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = OliveVoid,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    sizeDp: Dp,
    accentColor: Color,
    isFirePad: Boolean = false,
    modifier: Modifier = Modifier,
    onMove: (Float, Float, Boolean) -> Unit,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .pointerInput(Unit) {
                val maxRadius = size.width / 2f * 0.72f
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun update(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxRadius) delta * (maxRadius / dist) else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxRadius, clamped.y / maxRadius, true)
                    }
                    update(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed) {
                            change.consume()
                            update(change.position)
                        } else {
                            break
                        }
                    } while (true)
                    active = false
                    knobOffset = Offset.Zero
                    onMove(0f, 0f, false)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(r, r)
            // Outer ring
            drawCircle(
                color = if (active) accentColor.copy(alpha = 0.24f) else OliveVoid.copy(alpha = 0.45f),
                radius = r - 4f,
                center = center,
            )
            drawCircle(
                color = accentColor.copy(alpha = if (active) 0.85f else 0.4f),
                radius = r - 4f,
                center = center,
                style = Stroke(width = if (isFirePad) 4f else 2.5f),
            )
            // Inner draggable thumb knob
            val knobPos = center + knobOffset
            drawCircle(
                color = accentColor.copy(alpha = if (active) 0.9f else 0.65f),
                radius = r * 0.36f,
                center = knobPos,
            )
            if (isFirePad) {
                drawCircle(color = OliveVoid, radius = r * 0.14f, center = knobPos, style = Stroke(3f))
            }
        }
        if (isFirePad && !active) {
            Text(
                text = "FIRE",
                style = MaterialTheme.typography.labelLarge,
                color = OliveVoid,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun MatchResultOverlay(
    hud: GameHudSnapshot,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit,
) {
    val isVictory = hud.phase == MatchPhase.VICTORY
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (isVictory) Color(0xDD1A220D) else Color(0xDD220E0E),
                        Color(0xF00B100C),
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = OliveSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    color = if (isVictory) SunGold else DangerRed,
                    shape = RoundedCornerShape(22.dp),
                ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (isVictory) "PANANAIG!" else "ELIMINATED",
                    style = MaterialTheme.typography.displayLarge,
                    color = if (isVictory) SunGold else DangerRed,
                )
                Text(
                    text = if (isVictory) "#1 CHAMPION • ROS PINASARAP" else "RANK #${hud.finalRank} OF ${hud.totalSurvivors} • BY ${hud.killerName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ResultStat("KILLS", hud.playerKills.toString(), SunGold)
                    ResultStat("DAMAGE", hud.damageDealt.toString(), TextPrimary)
                    ResultStat("ACCURACY", "${hud.accuracyPct}%", ZoneCyan)
                    ResultStat("TIME", "${hud.survivalTimeSec / 60}:${(hud.survivalTimeSec % 60).toString().padStart(2, '0')}", HealGreen)
                }
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = OliveVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_again_button"),
                ) {
                    Text("LARO ULIT", style = MaterialTheme.typography.headlineMedium, fontSize = 18.sp)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onBackToLobby,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("return_lobby_button"),
                ) {
                    Text("BACK TO LOBBY", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
