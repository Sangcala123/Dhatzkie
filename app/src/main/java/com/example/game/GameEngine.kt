package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BoostGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HealGreen
import com.example.ui.theme.SunGold
import com.example.ui.theme.ZoneCyan
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core real-time battle royale simulation engine.
 * Keeps mutable game world state for high-FPS zero-allocation rendering on Compose Canvas.
 */
class GameEngine(
    val soundEngine: SoundEngine,
    private val onMatchFinished: (MatchRecord) -> Unit,
    private val onHaptic: (HapticType) -> Unit,
) {
    enum class HapticType { SHOT, HIT, KILL, EXPLOSION, DAMAGE }

    var mode: GameMode = GameMode.SOLO
    var settings: GameSettings = GameSettings()
    var phase: MatchPhase = MatchPhase.PLANE
    var isPaused: Boolean = false
    var isMapExpanded: Boolean = false

    // World
    var map: MapGenerator.GeneratedMap = MapGenerator.generate(GameMode.SOLO)
    val survivors: MutableList<Survivor> = mutableListOf()
    val bullets: MutableList<Bullet> = mutableListOf()
    val grenades: MutableList<GrenadeProjectile> = mutableListOf()
    val particles: MutableList<Particle> = mutableListOf()
    val floatingTexts: MutableList<FloatingText> = mutableListOf()
    val killFeed: MutableList<KillFeedEntry> = mutableListOf()
    val airdrops: MutableList<Airdrop> = mutableListOf()
    val gunfirePings: MutableList<GunfirePing> = mutableListOf()

    var safeZone: SafeZone = SafeZone(
        phase = 1,
        currentX = MapGenerator.ISLAND_CENTER,
        currentY = MapGenerator.ISLAND_CENTER,
        currentRadius = MapGenerator.ISLAND_RADIUS + 140f,
        targetX = MapGenerator.ISLAND_CENTER,
        targetY = MapGenerator.ISLAND_CENTER,
        targetRadius = 680f,
        startX = MapGenerator.ISLAND_CENTER,
        startY = MapGenerator.ISLAND_CENTER,
        startRadius = MapGenerator.ISLAND_RADIUS + 140f,
        isShrinking = false,
        timerSec = 20f,
        phaseDurationSec = 20f,
        dps = 2.8f,
    )
    var worldTime: Float = 0f
    var survivalTimeSec: Float = 0f
    var finalRank: Int = 24
    var killerName: String = ""
    private var matchRecorded = false

    // Plane drop phase
    var planeStartX = 240f
    var planeStartY = 620f
    var planeEndX = 2160f
    var planeEndY = 1780f
    var planeProgress = 0f
    var parachuteAltitude = 1f
    private var airdropSpawnTimer = 26f
    private var airdropCount = 0
    var airdropWarningTimer = 0f

    // Camera & juice
    var camX = MapGenerator.ISLAND_CENTER
    var camY = MapGenerator.ISLAND_CENTER
    var shakeAmount = 0f
    var hitMarkerTimer = 0f
    var hitMarkerCrit = false
    var damageVignette = 0f

    // Player inputs (written by UI thread touch handlers)
    var moveInputX = 0f
    var moveInputY = 0f
    var aimInputX = 0f
    var aimInputY = 0f
    var isAimDragging = false
    var isManualFirePressed = false

    // Counters
    private var nextBulletId = 1
    private var nextGrenadeId = 1
    private var nextKillId = 1
    private var nextLootId = 10000
    private var nextAirdropId = 1
    private var zoneBeepCooldown = 0f

    val player: Survivor
        get() = survivors.first { it.isPlayer }

    private val botNames = listOf(
        "PinoySniper", "KuyaJoms", "AteMarga", "BaguioPro", "TondoKing",
        "AdoboBoss", "HaloHaloYT", "LodiPetmalu", "SinigangOP", "ManilaWolf",
        "CebuHawk", "DavaoClutch", "PalawanGhost", "JeepneyDrift", "BGC_Reaper",
        "BalutPower", "TapsilogGG", "MangKanor", "SisigRush", "UbeLegend",
        "KuboCamper", "IslaViper", "SikatBoy", "KalabawX", "BayanHero",
    )

    fun startNewMatch(
        selectedMode: GameMode,
        selectedSkin: OperatorSkin,
        selectedPerk: DropPerk,
        gameSettings: GameSettings,
    ) {
        mode = selectedMode
        settings = gameSettings
        soundEngine.enabled = settings.soundEnabled
        phase = MatchPhase.PLANE
        isPaused = false
        isMapExpanded = false
        matchRecorded = false
        worldTime = 0f
        survivalTimeSec = 0f
        killerName = ""
        finalRank = mode.totalSurvivors
        shakeAmount = 0f
        hitMarkerTimer = 0f
        damageVignette = 0f
        airdropWarningTimer = 0f
        airdropSpawnTimer = if (mode == GameMode.BLITZ) 16f else 28f
        airdropCount = 0

        bullets.clear()
        grenades.clear()
        particles.clear()
        floatingTexts.clear()
        killFeed.clear()
        airdrops.clear()
        gunfirePings.clear()
        survivors.clear()

        map = MapGenerator.generate(mode)

        // Random plane flight line across the island
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        planeStartX = MapGenerator.ISLAND_CENTER - cos(angle) * 1120f
        planeStartY = MapGenerator.ISLAND_CENTER - sin(angle) * 1120f
        planeEndX = MapGenerator.ISLAND_CENTER + cos(angle) * 1120f
        planeEndY = MapGenerator.ISLAND_CENTER + sin(angle) * 1120f
        planeProgress = 0.08f
        parachuteAltitude = 1f

        // Initial Safe Zone
        val firstOffsetX = (Random.nextFloat() - 0.5f) * 380f
        val firstOffsetY = (Random.nextFloat() - 0.5f) * 380f
        safeZone = SafeZone(
            phase = 1,
            currentX = MapGenerator.ISLAND_CENTER,
            currentY = MapGenerator.ISLAND_CENTER,
            currentRadius = MapGenerator.ISLAND_RADIUS + 140f,
            targetX = MapGenerator.ISLAND_CENTER + firstOffsetX,
            targetY = MapGenerator.ISLAND_CENTER + firstOffsetY,
            targetRadius = 680f,
            startX = MapGenerator.ISLAND_CENTER,
            startY = MapGenerator.ISLAND_CENTER,
            startRadius = MapGenerator.ISLAND_RADIUS + 140f,
            isShrinking = false,
            timerSec = 20f / mode.zoneSpeedMultiplier,
            phaseDurationSec = 20f / mode.zoneSpeedMultiplier,
            dps = 2.8f,
        )

        // Player survivor
        val startWeapon = if (mode.sniperOnly) WeaponId.AWM else WeaponId.M4A1
        val p = Survivor(
            id = 0,
            name = "KASAMA",
            isPlayer = true,
            x = planeStartX,
            y = planeStartY,
            skin = selectedSkin,
            medkits = if (selectedPerk == DropPerk.EXTRA_MEDKIT) 2 else 1,
            grenades = if (selectedPerk == DropPerk.FRAG_PACK) 3 else 1,
            armor = if (selectedPerk == DropPerk.VEST_LV1) 45f else 0f,
            maxArmor = if (selectedPerk == DropPerk.VEST_LV1) 45f else 0f,
            armorLevel = if (selectedPerk == DropPerk.VEST_LV1) 1 else 0,
            haloHaloCount = 1,
            ammoReserve = if (mode.sniperOnly) 25 else 75,
        )
        p.slots.clear()
        if (mode.sniperOnly) {
            p.slots.add(WeaponSlot(WeaponId.AWM, WeaponId.AWM.magSize))
            p.slots.add(WeaponSlot(WeaponId.S12K, WeaponId.S12K.magSize))
        } else {
            p.slots.add(WeaponSlot(WeaponId.PISTOL, WeaponId.PISTOL.magSize))
        }
        p.aiDropDelay = if (selectedPerk == DropPerk.FAST_SPRINT) 1f else 0f // reuse flag for sprint perk
        survivors.add(p)

        // Spawn AI bots around the island POIs
        val shuffledNames = botNames.shuffled()
        val botSkins = OperatorSkin.entries
        for (i in 1 until mode.totalSurvivors) {
            val poi = MapGenerator.poiList[i % MapGenerator.poiList.size]
            val bx = (poi.x + (Random.nextFloat() - 0.5f) * 320f).coerceIn(320f, MapGenerator.WORLD_SIZE - 320f)
            val by = (poi.y + (Random.nextFloat() - 0.5f) * 320f).coerceIn(320f, MapGenerator.WORLD_SIZE - 320f)
            val safePos = findNearestFreePoint(bx, by)
            val botWeapon = when {
                mode.sniperOnly -> if (Random.nextFloat() < 0.65f) WeaponId.AWM else WeaponId.S12K
                Random.nextFloat() < 0.35f -> WeaponId.MP5
                Random.nextFloat() < 0.7f -> WeaponId.M4A1
                else -> WeaponId.PISTOL
            }
            val bot = Survivor(
                id = i,
                name = shuffledNames[(i - 1) % shuffledNames.size],
                isPlayer = false,
                x = safePos.first,
                y = safePos.second,
                skin = botSkins[i % botSkins.size],
                armor = if (Random.nextFloat() < 0.35f) 35f else 0f,
                maxArmor = if (Random.nextFloat() < 0.35f) 35f else 0f,
                armorLevel = if (Random.nextFloat() < 0.35f) 1 else 0,
                aiTargetX = MapGenerator.ISLAND_CENTER + (Random.nextFloat() - 0.5f) * 700f,
                aiTargetY = MapGenerator.ISLAND_CENTER + (Random.nextFloat() - 0.5f) * 700f,
                aiThinkTimer = Random.nextFloat() * 1.2f,
            )
            bot.slots.clear()
            bot.slots.add(WeaponSlot(botWeapon, botWeapon.magSize))
            survivors.add(bot)
        }

        // Update camera immediately
        camX = planeStartX + (planeEndX - planeStartX) * planeProgress
        camY = planeStartY + (planeEndY - planeStartY) * planeProgress
        // Keep starter weapon referenced cleanly if needed
        startWeapon.ordinal
    }

    fun ejectFromPlane() {
        if (phase != MatchPhase.PLANE) return
        phase = MatchPhase.PARACHUTE
        val px = planeStartX + (planeEndX - planeStartX) * planeProgress
        val py = planeStartY + (planeEndY - planeStartY) * planeProgress
        player.x = px.coerceIn(320f, MapGenerator.WORLD_SIZE - 320f)
        player.y = py.coerceIn(320f, MapGenerator.WORLD_SIZE - 320f)
        parachuteAltitude = 1f
        soundEngine.playLoot()
    }

    fun tick(rawDt: Float) {
        if (isPaused) return
        val dt = rawDt.coerceIn(0f, 0.05f)
        worldTime += dt

        // Decay juice timers
        shakeAmount = (shakeAmount - dt * 28f).coerceAtLeast(0f)
        hitMarkerTimer = (hitMarkerTimer - dt).coerceAtLeast(0f)
        damageVignette = (damageVignette - dt * 1.8f).coerceAtLeast(0f)
        airdropWarningTimer = (airdropWarningTimer - dt).coerceAtLeast(0f)
        zoneBeepCooldown = (zoneBeepCooldown - dt).coerceAtLeast(0f)

        when (phase) {
            MatchPhase.PLANE -> updatePlanePhase(dt)
            MatchPhase.PARACHUTE -> updateParachutePhase(dt)
            MatchPhase.ACTIVE -> {
                survivalTimeSec += dt
                updateSafeZone(dt)
                updateAirdrops(dt)
                updatePlayer(dt)
                updateBots(dt)
                updateBullets(dt)
                updateGrenades(dt)
                checkMatchEnd()
            }
            MatchPhase.VICTORY, MatchPhase.ELIMINATED -> {
                // Keep particles drifting gently for dramatic finish
                updateBullets(dt)
                updateGrenades(dt)
            }
        }

        updateParticles(dt)
        updateFloatingTexts(dt)
        updateKillFeed(dt)
        updateGunfirePings(dt)
        updateCamera(dt)
    }

    private fun updatePlanePhase(dt: Float) {
        planeProgress += dt * 0.095f
        val px = planeStartX + (planeEndX - planeStartX) * planeProgress
        val py = planeStartY + (planeEndY - planeStartY) * planeProgress
        player.x = px
        player.y = py
        player.aimAngle = atan2(planeEndY - planeStartY, planeEndX - planeStartX)
        if (planeProgress >= 0.88f) {
            ejectFromPlane()
        }
    }

    private fun updateParachutePhase(dt: Float) {
        parachuteAltitude = (parachuteAltitude - dt * 0.38f).coerceAtLeast(0f)
        // Player can steer parachute smoothly across the island
        val steerSpeed = 320f
        player.x += moveInputX * steerSpeed * dt
        player.y += moveInputY * steerSpeed * dt
        clampToIsland(player)

        // Subtle wind trail particles
        if (Random.nextFloat() < 0.45f) {
            particles.add(
                Particle(
                    x = player.x + (Random.nextFloat() - 0.5f) * 24f,
                    y = player.y + (Random.nextFloat() - 0.5f) * 24f,
                    vx = -moveInputX * 30f,
                    vy = -moveInputY * 30f,
                    size = 4f + Random.nextFloat() * 4f,
                    color = Color(0x80FFFFFF),
                    life = 0.45f,
                    maxLife = 0.45f,
                ),
            )
        }

        if (parachuteAltitude <= 0f) {
            phase = MatchPhase.ACTIVE
            // Push out of any obstacle on landing
            resolveObstacleCollision(player)
            // Dust ring on touchdown
            particles.add(
                Particle(player.x, player.y, 0f, 0f, 44f, Color(0xAAD8C39A), 0.45f, 0.45f, isRing = true),
            )
            onHaptic(GameEngine.HapticType.HIT)
        }
    }

    private fun updateSafeZone(dt: Float) {
        safeZone = if (safeZone.isShrinking) {
            val newTimer = safeZone.timerSec - dt
            val progress = (1f - (newTimer / safeZone.phaseDurationSec)).coerceIn(0f, 1f)
            val cx = safeZone.startX + (safeZone.targetX - safeZone.startX) * progress
            val cy = safeZone.startY + (safeZone.targetY - safeZone.startY) * progress
            val cr = safeZone.startRadius + (safeZone.targetRadius - safeZone.startRadius) * progress

            if (newTimer <= 0f) {
                val nextPhase = safeZone.phase + 1
                val nextRadius = when (nextPhase) {
                    2 -> 420f
                    3 -> 240f
                    4 -> 110f
                    else -> 24f
                }
                val offsetDist = (cr - nextRadius).coerceAtLeast(0f) * 0.5f
                val ang = Random.nextFloat() * 2f * PI.toFloat()
                val nextX = (cx + cos(ang) * offsetDist).coerceIn(380f, MapGenerator.WORLD_SIZE - 380f)
                val nextY = (cy + sin(ang) * offsetDist).coerceIn(380f, MapGenerator.WORLD_SIZE - 380f)
                val waitDur = (if (nextPhase >= 4) 10f else 15f) / mode.zoneSpeedMultiplier
                SafeZone(
                    phase = nextPhase,
                    currentX = cx,
                    currentY = cy,
                    currentRadius = cr,
                    targetX = nextX,
                    targetY = nextY,
                    targetRadius = nextRadius,
                    startX = cx,
                    startY = cy,
                    startRadius = cr,
                    isShrinking = false,
                    timerSec = waitDur,
                    phaseDurationSec = waitDur,
                    dps = 2.8f + (nextPhase - 1) * 2.5f,
                )
            } else {
                safeZone.copy(currentX = cx, currentY = cy, currentRadius = cr, timerSec = newTimer)
            }
        } else {
            val newTimer = safeZone.timerSec - dt
            if (newTimer <= 0f) {
                val shrinkDur = (if (safeZone.phase >= 4) 12f else 18f) / mode.zoneSpeedMultiplier
                soundEngine.playZoneWarning()
                safeZone.copy(
                    isShrinking = true,
                    startX = safeZone.currentX,
                    startY = safeZone.currentY,
                    startRadius = safeZone.currentRadius,
                    timerSec = shrinkDur,
                    phaseDurationSec = shrinkDur,
                )
            } else {
                safeZone.copy(timerSec = newTimer)
            }
        }

        // Apply storm damage to survivors outside the blue zone
        for (s in survivors) {
            if (!s.alive) continue
            val d = hypot(s.x - safeZone.currentX, s.y - safeZone.currentY)
            if (d > safeZone.currentRadius) {
                val dmg = safeZone.dps * dt
                s.hp -= dmg
                if (s.isPlayer) {
                    damageVignette = maxOf(damageVignette, 0.35f)
                    if (zoneBeepCooldown <= 0f) {
                        zoneBeepCooldown = 1.6f
                        soundEngine.playZoneWarning()
                    }
                }
                if (s.hp <= 0f) {
                    eliminateSurvivor(s, null, "BLUE ZONE")
                }
            }
        }
    }

    private fun updateAirdrops(dt: Float) {
        airdropSpawnTimer -= dt
        if (airdropSpawnTimer <= 0f && airdropCount < 2) {
            airdropSpawnTimer = 38f
            airdropCount++
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val rad = Random.nextFloat() * (safeZone.targetRadius * 0.55f)
            val ax = (safeZone.targetX + cos(ang) * rad).coerceIn(420f, MapGenerator.WORLD_SIZE - 420f)
            val ay = (safeZone.targetY + sin(ang) * rad).coerceIn(420f, MapGenerator.WORLD_SIZE - 420f)
            val pos = findNearestFreePoint(ax, ay)
            airdrops.add(Airdrop(nextAirdropId++, pos.first, pos.second, altitude = 1f))
            airdropWarningTimer = 3.5f
            soundEngine.playZoneWarning()
        }

        for (i in airdrops.indices) {
            val drop = airdrops[i]
            val newAlt = (drop.altitude - dt * 0.2f).coerceAtLeast(0f)
            var smokeT = drop.smokeTimer - dt
            if (!drop.looted && newAlt <= 0f && smokeT <= 0f) {
                smokeT = 0.22f
                particles.add(
                    Particle(
                        x = drop.x + (Random.nextFloat() - 0.5f) * 14f,
                        y = drop.y - 8f,
                        vx = 18f + (Random.nextFloat() - 0.5f) * 14f,
                        vy = -34f,
                        size = 11f + Random.nextFloat() * 8f,
                        color = Color(0x99FFB300),
                        life = 1.1f,
                        maxLife = 1.1f,
                    ),
                )
            }
            airdrops[i] = drop.copy(altitude = newAlt, smokeTimer = smokeT)
        }
    }

    private fun updatePlayer(dt: Float) {
        if (!player.alive) return

        tickSurvivorCommonTimers(player, dt)

        // Speed with Halo-Halo energy boost + Fast Sprint perk
        val hasSprintPerk = player.aiDropDelay > 0.5f
        val boostMult = (if (player.energy > 10f) 1.16f else 1f) * (if (hasSprintPerk) 1.12f else 1f)
        val healSlow = if (player.healTimer > 0f) 0.55f else 1f
        val moveSpeed = 235f * boostMult * healSlow

        if (player.dashActiveTimer > 0f) {
            player.x += player.dashDirX * 560f * dt
            player.y += player.dashDirY * 560f * dt
            particles.add(
                Particle(player.x, player.y, 0f, 0f, 10f, Color(0x66FFFFFF), 0.2f, 0.2f),
            )
        } else {
            player.vx = moveInputX * moveSpeed
            player.vy = moveInputY * moveSpeed
            player.x += player.vx * dt
            player.y += player.vy * dt
        }

        val movingMag = hypot(moveInputX, moveInputY)
        if (movingMag > 0.12f) {
            player.walkAnim += dt * 11f * movingMag
            player.dustTimer -= dt
            if (player.dustTimer <= 0f) {
                player.dustTimer = 0.2f
                particles.add(
                    Particle(player.x, player.y + 8f, -moveInputX * 15f, -moveInputY * 15f, 5f, Color(0x55C9B68D), 0.35f, 0.35f),
                )
            }
        }

        resolveObstacleCollision(player)
        clampToIsland(player)

        // Aim logic: aim stick > aim assist to nearest enemy > move direction
        var lockedEnemy: Survivor? = null
        if (isAimDragging && hypot(aimInputX, aimInputY) > 0.15f) {
            val rawAngle = atan2(aimInputY, aimInputX)
            if (settings.aimAssist) {
                lockedEnemy = findBestAimAssistTarget(player, rawAngle, 0.34f, player.activeWeapon.range + 90f)
                player.aimAngle = if (lockedEnemy != null) {
                    atan2(lockedEnemy.y - player.y, lockedEnemy.x - player.x)
                } else {
                    rawAngle
                }
            } else {
                player.aimAngle = rawAngle
            }
        } else {
            val nearestEnemy = findNearestVisibleEnemy(player, player.activeWeapon.range * 0.9f)
            if (nearestEnemy != null && settings.aimAssist) {
                lockedEnemy = nearestEnemy
                player.aimAngle = atan2(nearestEnemy.y - player.y, nearestEnemy.x - player.x)
            } else if (movingMag > 0.2f) {
                player.aimAngle = atan2(moveInputY, moveInputX)
            }
        }

        // Firing logic
        val shouldFire = isManualFirePressed || (isAimDragging && settings.autoFire && hypot(aimInputX, aimInputY) > 0.35f) || (settings.autoFire && lockedEnemy != null && !isAimDragging && isManualFirePressed)
        if (shouldFire) {
            player.healTimer = 0f // shooting cancels healing
            tryFireWeapon(player)
        }

        // Auto-pickup consumables, ammo, and better armor
        autoPickupSupplies(player)
    }

    private fun updateBots(dt: Float) {
        for (bot in survivors) {
            if (!bot.alive || bot.isPlayer) continue
            tickSurvivorCommonTimers(bot, dt)

            bot.aiThinkTimer -= dt
            val distFromZone = hypot(bot.x - safeZone.currentX, bot.y - safeZone.currentY)
            val outsideZone = distFromZone > safeZone.currentRadius * 0.85f

            val enemy = findNearestVisibleEnemy(bot, 480f)
            if (enemy != null) {
                bot.aiAggroId = enemy.id
                val angToEnemy = atan2(enemy.y - bot.y, enemy.x - bot.x)
                // Smooth aim tracking
                bot.aimAngle = angToEnemy
                val d = hypot(enemy.x - bot.x, enemy.y - bot.y)

                if (bot.aiThinkTimer <= 0f) {
                    bot.aiThinkTimer = 0.7f + Random.nextFloat() * 0.7f
                    bot.aiStrafeDir = if (Random.nextBoolean()) 1f else -1f
                }

                // Strafe & keep optimal distance
                val desiredRange = when (bot.activeWeapon) {
                    WeaponId.S12K -> 140f
                    WeaponId.AWM -> 360f
                    WeaponId.MP5 -> 190f
                    else -> 250f
                }
                val forward = when {
                    d > desiredRange + 60f -> 0.8f
                    d < desiredRange - 50f -> -0.6f
                    else -> 0f
                }
                val strafeX = -sin(angToEnemy) * bot.aiStrafeDir * 0.75f + cos(angToEnemy) * forward
                val strafeY = cos(angToEnemy) * bot.aiStrafeDir * 0.75f + sin(angToEnemy) * forward
                val speed = 158f
                bot.x += strafeX * speed * dt
                bot.y += strafeY * speed * dt
                bot.walkAnim += dt * 8f

                // Heal if low HP and out of immediate lethal range
                if (bot.hp < 45f && bot.medkits > 0 && d > 240f && bot.healTimer <= 0f) {
                    startHeal(bot, isBoost = false)
                }

                // Fire bursts with realistic slight inaccuracy
                if (d < bot.activeWeapon.range * 0.92f && bot.healTimer <= 0f) {
                    if (Random.nextFloat() < 0.78f) {
                        tryFireWeapon(bot, extraSpread = 0.14f)
                    }
                }
            } else {
                // Move toward safe zone or loot
                if (bot.aiThinkTimer <= 0f || hypot(bot.aiTargetX - bot.x, bot.aiTargetY - bot.y) < 40f) {
                    bot.aiThinkTimer = 2.0f + Random.nextFloat() * 2.2f
                    if (outsideZone) {
                        val ang = Random.nextFloat() * 2f * PI.toFloat()
                        val r = Random.nextFloat() * safeZone.targetRadius * 0.6f
                        bot.aiTargetX = safeZone.targetX + cos(ang) * r
                        bot.aiTargetY = safeZone.targetY + sin(ang) * r
                    } else {
                        val nearWeapon = map.loot.firstOrNull {
                            it.type == LootType.WEAPON && hypot(it.x - bot.x, it.y - bot.y) < 280f &&
                                (bot.activeWeapon == WeaponId.PISTOL)
                        }
                        if (nearWeapon != null) {
                            bot.aiTargetX = nearWeapon.x
                            bot.aiTargetY = nearWeapon.y
                        } else {
                            val ang = Random.nextFloat() * 2f * PI.toFloat()
                            val r = Random.nextFloat() * safeZone.currentRadius * 0.72f
                            bot.aiTargetX = (safeZone.currentX + cos(ang) * r).coerceIn(320f, MapGenerator.WORLD_SIZE - 320f)
                            bot.aiTargetY = (safeZone.currentY + sin(ang) * r).coerceIn(320f, MapGenerator.WORLD_SIZE - 320f)
                        }
                    }
                }

                val dx = bot.aiTargetX - bot.x
                val dy = bot.aiTargetY - bot.y
                val dist = hypot(dx, dy)
                if (dist > 8f) {
                    val speed = if (outsideZone) 182f else 148f
                    bot.x += (dx / dist) * speed * dt
                    bot.y += (dy / dist) * speed * dt
                    bot.aimAngle = atan2(dy, dx)
                    bot.walkAnim += dt * 7f
                }

                if (bot.hp < 70f && bot.medkits > 0 && bot.healTimer <= 0f) {
                    startHeal(bot, isBoost = false)
                }
            }

            resolveObstacleCollision(bot)
            clampToIsland(bot)
            autoPickupSupplies(bot)
            // Bots also upgrade from pistol if walking over a better gun
            if (bot.activeWeapon == WeaponId.PISTOL) {
                val lootGun = map.loot.firstOrNull {
                    it.type == LootType.WEAPON && it.weaponId != null && hypot(it.x - bot.x, it.y - bot.y) < 36f
                }
                if (lootGun != null && lootGun.weaponId != null) {
                    bot.slots[0] = WeaponSlot(lootGun.weaponId, lootGun.weaponId.magSize)
                    map.loot.remove(lootGun)
                }
            }
        }
    }

    private fun tickSurvivorCommonTimers(s: Survivor, dt: Float) {
        s.fireCooldown = (s.fireCooldown - dt).coerceAtLeast(0f)
        s.muzzleFlashTimer = (s.muzzleFlashTimer - dt).coerceAtLeast(0f)
        s.hitFlashTimer = (s.hitFlashTimer - dt).coerceAtLeast(0f)
        s.dashCooldown = (s.dashCooldown - dt).coerceAtLeast(0f)
        s.dashActiveTimer = (s.dashActiveTimer - dt).coerceAtLeast(0f)

        // Energy boost passive heal & decay
        if (s.energy > 0f) {
            s.energy = (s.energy - dt * 2.8f).coerceAtLeast(0f)
            if (s.hp < s.maxHp) {
                s.hp = (s.hp + dt * 4.5f).coerceAtMost(s.maxHp)
            }
        }

        // Reload completion
        if (s.reloadTimer > 0f) {
            s.reloadTimer -= dt
            if (s.reloadTimer <= 0f) {
                val slot = s.activeWeaponSlot
                val needed = slot.weaponId.magSize - slot.ammoInMag
                val take = minOf(needed, s.ammoReserve)
                slot.ammoInMag += take
                s.ammoReserve -= take
                if (s.isPlayer) soundEngine.playReload()
            }
        }

        // Heal / Halo-Halo completion
        if (s.healTimer > 0f) {
            s.healTimer -= dt
            if (s.healTimer <= 0f) {
                if (s.healIsBoost) {
                    if (s.haloHaloCount > 0) {
                        s.haloHaloCount--
                        s.energy = 100f
                        s.hp = (s.hp + 25f).coerceAtMost(s.maxHp)
                        if (s.isPlayer) {
                            soundEngine.playHeal()
                            floatingTexts.add(FloatingText(s.x, s.y - 24f, "HALO-HALO +25 & BOOST!", BoostGold, 1.3f, 1.3f, true))
                        }
                    }
                } else {
                    if (s.medkits > 0) {
                        s.medkits--
                        s.hp = (s.hp + 60f).coerceAtMost(s.maxHp)
                        if (s.isPlayer) {
                            soundEngine.playHeal()
                            floatingTexts.add(FloatingText(s.x, s.y - 24f, "+60 HP", HealGreen, 1.1f, 1.1f))
                        }
                    }
                }
            }
        }
    }

    private fun tryFireWeapon(s: Survivor, extraSpread: Float = 0f) {
        if (s.fireCooldown > 0f || s.reloadTimer > 0f) return
        val slot = s.activeWeaponSlot
        if (slot.ammoInMag <= 0) {
            startReload(s)
            return
        }

        val w = slot.weaponId
        slot.ammoInMag--
        s.fireCooldown = 1f / w.fireRate
        s.muzzleFlashTimer = 0.075f
        s.shotsFired++

        val muzzleX = s.x + cos(s.aimAngle) * (w.barrelLength + 10f)
        val muzzleY = s.y + sin(s.aimAngle) * (w.barrelLength + 10f)

        repeat(w.pellets) {
            val spread = (Random.nextFloat() - 0.5f) * 2f * (w.spreadRad + extraSpread)
            val ang = s.aimAngle + spread
            bullets.add(
                Bullet(
                    id = nextBulletId++,
                    ownerId = s.id,
                    x = muzzleX,
                    y = muzzleY,
                    prevX = s.x,
                    prevY = s.y,
                    vx = cos(ang) * w.bulletSpeed,
                    vy = sin(ang) * w.bulletSpeed,
                    damage = w.damage,
                    maxDist = w.range,
                    color = w.tracerColor,
                    isSniper = w.idMatchesSniper(),
                ),
            )
        }

        // Muzzle spark particle
        particles.add(
            Particle(muzzleX, muzzleY, cos(s.aimAngle) * 90f, sin(s.aimAngle) * 90f, 8f, Color(0xFFFFD54F), 0.1f, 0.1f),
        )

        // Minimap ping for nearby gunshots
        if (hypot(s.x - player.x, s.y - player.y) < 920f) {
            gunfirePings.add(GunfirePing(s.x, s.y, life = 1.6f))
        }

        if (s.isPlayer) {
            soundEngine.playWeaponShot(w, 0.58f)
            shakeAmount = maxOf(shakeAmount, when (w) {
                WeaponId.AWM -> 9f
                WeaponId.S12K -> 7f
                WeaponId.AK47 -> 3.6f
                else -> 2.1f
            })
            onHaptic(GameEngine.HapticType.SHOT)
        } else {
            val dist = hypot(s.x - player.x, s.y - player.y)
            if (dist < 720f) {
                val vol = ((1f - dist / 720f) * 0.4f).coerceIn(0.05f, 0.4f)
                soundEngine.playWeaponShot(w, vol)
            }
        }

        if (slot.ammoInMag <= 0 && s.ammoReserve > 0) {
            startReload(s)
        }
    }

    private fun WeaponId.idMatchesSniper() = this == WeaponId.AWM

    private fun updateBullets(dt: Float) {
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            val nx = b.x + b.vx * dt
            val ny = b.y + b.vy * dt
            val step = hypot(nx - b.x, ny - b.y)
            val newDist = b.traveled + step

            if (newDist > b.maxDist || nx < 0f || ny < 0f || nx > MapGenerator.WORLD_SIZE || ny > MapGenerator.WORLD_SIZE) {
                iter.remove()
                continue
            }

            // Obstacle hit check
            val hitWall = map.obstacles.any { obs ->
                obs.blocksBullets && segmentIntersectsRect(b.x, b.y, nx, ny, obs.x, obs.y, obs.w, obs.h)
            }
            if (hitWall) {
                repeat(4) {
                    particles.add(
                        Particle(
                            nx, ny,
                            (Random.nextFloat() - 0.5f) * 140f,
                            (Random.nextFloat() - 0.5f) * 140f,
                            3.5f,
                            Color(0xFFFFE082),
                            0.2f,
                            0.2f,
                        ),
                    )
                }
                iter.remove()
                continue
            }

            // Survivor hit check
            var hitTarget: Survivor? = null
            for (s in survivors) {
                if (!s.alive || s.id == b.ownerId) continue
                if (pointToSegmentDistance(s.x, s.y, b.x, b.y, nx, ny) < 18f) {
                    hitTarget = s
                    break
                }
            }

            if (hitTarget != null) {
                val shooter = survivors.firstOrNull { it.id == b.ownerId }
                val isCrit = b.isSniper || Random.nextFloat() < 0.14f
                val dmg = if (isCrit && !b.isSniper) b.damage * 1.45f else b.damage
                applyDamage(hitTarget, shooter, dmg, shooter?.activeWeapon?.displayName ?: "BULLET", isCrit)
                shooter?.let { it.shotsHit++ }
                iter.remove()
                continue
            }

            val idx = bullets.indexOf(b)
            if (idx >= 0) {
                bullets[idx] = b.copy(prevX = b.x, prevY = b.y, x = nx, y = ny, traveled = newDist)
            }
        }
    }

    private fun updateGrenades(dt: Float) {
        val iter = grenades.iterator()
        while (iter.hasNext()) {
            val g = iter.next()
            val fuse = g.fuseSec - dt
            val nx = g.x + g.vx * dt
            val ny = g.y + g.vy * dt
            val drag = (1f - dt * 2.2f).coerceAtLeast(0.8f)
            val progress = 1f - (fuse / g.maxFuseSec)
            val h = sin(progress * PI.toFloat()).coerceAtLeast(0f) * 28f

            if (fuse <= 0f) {
                detonateGrenade(g)
                iter.remove()
            } else {
                val idx = grenades.indexOf(g)
                if (idx >= 0) {
                    val bouncedVx = if (map.obstacles.any { nx in it.x..it.x + it.w && ny in it.y..it.y + it.h }) -g.vx * 0.45f else g.vx * drag
                    val bouncedVy = if (map.obstacles.any { nx in it.x..it.x + it.w && ny in it.y..it.y + it.h }) -g.vy * 0.45f else g.vy * drag
                    grenades[idx] = g.copy(x = if (bouncedVx == g.vx * drag) nx else g.x, y = if (bouncedVy == g.vy * drag) ny else g.y, vx = bouncedVx, vy = bouncedVy, fuseSec = fuse, height = h)
                }
            }
        }
    }

    private fun detonateGrenade(g: GrenadeProjectile) {
        val radius = 155f
        val distToPlayer = hypot(g.x - player.x, g.y - player.y)
        val vol = (1f - (distToPlayer / 900f)).coerceIn(0.15f, 0.9f)
        soundEngine.playExplosion(vol)
        if (distToPlayer < 450f) {
            shakeAmount = maxOf(shakeAmount, 14f * (1f - distToPlayer / 450f))
            onHaptic(GameEngine.HapticType.EXPLOSION)
        }

        // Shockwave rings & fire burst
        particles.add(Particle(g.x, g.y, 0f, 0f, radius, Color(0xCCFF8F00), 0.48f, 0.48f, isRing = true))
        particles.add(Particle(g.x, g.y, 0f, 0f, radius * 0.65f, Color(0xEEFFE082), 0.35f, 0.35f, isRing = true))
        repeat(24) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 80f + Random.nextFloat() * 220f
            val color = if (it % 2 == 0) Color(0xFFFF6F00) else Color(0xFFFFCA28)
            particles.add(Particle(g.x, g.y, cos(ang) * spd, sin(ang) * spd, 8f + Random.nextFloat() * 10f, color, 0.55f, 0.55f))
        }

        val owner = survivors.firstOrNull { it.id == g.ownerId }
        for (s in survivors) {
            if (!s.alive) continue
            val d = hypot(s.x - g.x, s.y - g.y)
            if (d < radius) {
                val falloff = 1f - (d / radius) * 0.65f
                applyDamage(s, owner, 95f * falloff, "FRAG", isCrit = d < 60f)
            }
        }
    }

    private fun applyDamage(target: Survivor, attacker: Survivor?, rawAmount: Float, weaponName: String, isCrit: Boolean) {
        if (!target.alive) return
        var dmg = rawAmount

        // Armor absorbs 55% of incoming damage
        if (target.armor > 0f) {
            val absorbed = minOf(target.armor, dmg * 0.55f)
            target.armor -= absorbed
            dmg -= absorbed
        }
        target.hp -= dmg
        target.hitFlashTimer = 0.14f

        if (attacker != null && attacker.id != target.id) {
            attacker.damageDealt += rawAmount
            if (attacker.isPlayer) {
                hitMarkerTimer = 0.18f
                hitMarkerCrit = isCrit
                soundEngine.playHit(isCrit)
                onHaptic(GameEngine.HapticType.HIT)
                val label = if (isCrit) "CRIT -${rawAmount.toInt()}" else "-${rawAmount.toInt()}"
                floatingTexts.add(
                    FloatingText(
                        target.x + (Random.nextFloat() - 0.5f) * 16f,
                        target.y - 24f,
                        label,
                        if (isCrit) SunGold else Color(0xFFFFFFFF),
                        0.72f,
                        0.72f,
                        isCrit,
                    ),
                )
            }
        }

        if (target.isPlayer) {
            damageVignette = maxOf(damageVignette, 0.65f)
            shakeAmount = maxOf(shakeAmount, 5.5f)
            onHaptic(GameEngine.HapticType.DAMAGE)
        }

        repeat(6) {
            particles.add(
                Particle(
                    target.x,
                    target.y,
                    (Random.nextFloat() - 0.5f) * 130f,
                    (Random.nextFloat() - 0.5f) * 130f,
                    4.5f,
                    if (isCrit) SunGold else DangerRed,
                    0.28f,
                    0.28f,
                ),
            )
        }

        if (target.hp <= 0f) {
            eliminateSurvivor(target, attacker, weaponName)
        }
    }

    private fun eliminateSurvivor(victim: Survivor, killer: Survivor?, weaponName: String) {
        if (!victim.alive) return
        victim.alive = false
        victim.hp = 0f

        if (killer != null && killer.id != victim.id) {
            killer.kills++
            if (killer.isPlayer) {
                soundEngine.playKill()
                onHaptic(GameEngine.HapticType.KILL)
                floatingTexts.add(
                    FloatingText(victim.x, victim.y - 36f, "ELIMINATED! +1 KILL", SunGold, 1.4f, 1.4f, true),
                )
            }
        }

        // Drop loot crate from eliminated player/bot
        map.loot.add(LootItem(nextLootId++, LootType.WEAPON, victim.x - 14f, victim.y, weaponId = victim.activeWeapon))
        map.loot.add(LootItem(nextLootId++, LootType.AMMO, victim.x + 14f, victim.y, amount = 30))
        if (victim.medkits > 0) {
            map.loot.add(LootItem(nextLootId++, LootType.MEDKIT, victim.x, victim.y + 16f))
        }
        particles.add(Particle(victim.x, victim.y, 0f, 0f, 38f, DangerRed, 0.4f, 0.4f, isRing = true))

        killFeed.add(
            0,
            KillFeedEntry(
                id = nextKillId++,
                killer = killer?.name ?: "STORM",
                victim = victim.name,
                weaponName = weaponName,
                isPlayerInvolved = victim.isPlayer || killer?.isPlayer == true,
                isZoneKill = killer == null,
            ),
        )
        if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)

        if (victim.isPlayer) {
            killerName = killer?.name ?: "BLUE ZONE"
            finalRank = survivors.count { it.alive } + 1
            phase = MatchPhase.ELIMINATED
            recordCurrentMatch()
        }
    }

    private fun checkMatchEnd() {
        val aliveList = survivors.filter { it.alive }
        if (phase == MatchPhase.ACTIVE && player.alive && aliveList.size == 1) {
            finalRank = 1
            phase = MatchPhase.VICTORY
            soundEngine.playVictory()
            recordCurrentMatch()
        }
    }

    private fun recordCurrentMatch() {
        if (matchRecorded) return
        matchRecorded = true
        val record = MatchRecord(
            id = System.currentTimeMillis(),
            timestampMs = System.currentTimeMillis(),
            modeName = mode.title,
            rank = finalRank,
            totalSurvivors = mode.totalSurvivors,
            kills = player.kills,
            damage = player.damageDealt.toInt(),
            survivalSec = survivalTimeSec.toInt(),
            weaponUsed = player.activeWeapon.displayName,
        )
        onMatchFinished(record)
    }

    // --- Player Actions ---

    fun switchWeaponSlot(slotIndex: Int) {
        if (slotIndex in player.slots.indices && slotIndex != player.activeSlotIndex) {
            player.activeSlotIndex = slotIndex
            player.reloadTimer = 0f
            player.healTimer = 0f
            soundEngine.playReload()
        }
    }

    fun startReload(s: Survivor = player) {
        if (s.reloadTimer > 0f) return
        val slot = s.activeWeaponSlot
        if (slot.ammoInMag >= slot.weaponId.magSize || s.ammoReserve <= 0) return
        s.reloadDuration = slot.weaponId.reloadSec
        s.reloadTimer = slot.weaponId.reloadSec
        if (s.isPlayer) soundEngine.playReload()
    }

    fun startHeal(s: Survivor = player, isBoost: Boolean) {
        if (s.healTimer > 0f) return
        if (isBoost && s.haloHaloCount <= 0) return
        if (!isBoost && (s.medkits <= 0 || s.hp >= s.maxHp)) return
        s.healIsBoost = isBoost
        s.healDuration = if (isBoost) 1.5f else 2.2f
        s.healTimer = s.healDuration
    }

    fun triggerDash() {
        if (phase != MatchPhase.ACTIVE || !player.alive || player.dashCooldown > 0f) return
        val mag = hypot(moveInputX, moveInputY)
        val dx = if (mag > 0.1f) moveInputX / mag else cos(player.aimAngle)
        val dy = if (mag > 0.1f) moveInputY / mag else sin(player.aimAngle)
        player.dashDirX = dx
        player.dashDirY = dy
        player.dashActiveTimer = 0.22f
        player.dashCooldown = 3.2f
        particles.add(Particle(player.x, player.y, 0f, 0f, 30f, Color(0x99FFFFFF), 0.25f, 0.25f, isRing = true))
        onHaptic(GameEngine.HapticType.HIT)
    }

    fun throwGrenade() {
        if (phase != MatchPhase.ACTIVE || !player.alive || player.grenades <= 0) return
        player.grenades--
        grenades.add(
            GrenadeProjectile(
                id = nextGrenadeId++,
                ownerId = player.id,
                x = player.x + cos(player.aimAngle) * 16f,
                y = player.y + sin(player.aimAngle) * 16f,
                vx = cos(player.aimAngle) * 340f,
                vy = sin(player.aimAngle) * 340f,
            ),
        )
        soundEngine.playReload()
    }

    fun pickupNearbyLoot() {
        val drop = airdrops.firstOrNull { !it.looted && it.altitude <= 0f && hypot(it.x - player.x, it.y - player.y) < 76f }
        if (drop != null) {
            val idx = airdrops.indexOf(drop)
            airdrops[idx] = drop.copy(looted = true)
            player.armorLevel = 3
            player.maxArmor = 100f
            player.armor = 100f
            player.haloHaloCount += 2
            player.grenades += 2
            player.ammoReserve += 30
            equipWeapon(player, WeaponId.AWM)
            soundEngine.playLoot()
            floatingTexts.add(FloatingText(player.x, player.y - 30f, "AIRDROP: AWM + LV.3!", SunGold, 1.8f, 1.8f, true))
            return
        }

        val item = findNearestWeaponLoot(player, 68f) ?: return
        val wId = item.weaponId ?: return
        equipWeapon(player, wId)
        map.loot.remove(item)
        soundEngine.playLoot()
        floatingTexts.add(FloatingText(player.x, player.y - 26f, "EQUIPPED ${wId.displayName}", wId.rarityColor, 1.0f, 1.0f))
    }

    private fun equipWeapon(s: Survivor, weaponId: WeaponId) {
        if (s.slots.size < 2 && s.slots.none { it.weaponId == weaponId }) {
            s.slots.add(WeaponSlot(weaponId, weaponId.magSize))
            s.activeSlotIndex = s.slots.lastIndex
        } else {
            val existingIdx = s.slots.indexOfFirst { it.weaponId == weaponId }
            if (existingIdx >= 0) {
                s.activeSlotIndex = existingIdx
                s.ammoReserve += weaponId.magSize
            } else {
                s.slots[s.activeSlotIndex] = WeaponSlot(weaponId, weaponId.magSize)
            }
        }
        s.reloadTimer = 0f
    }

    private fun autoPickupSupplies(s: Survivor) {
        val iter = map.loot.iterator()
        while (iter.hasNext()) {
            val item = iter.next()
            if (item.type == LootType.WEAPON) continue
            if (hypot(item.x - s.x, item.y - s.y) < 38f) {
                var consumed = false
                when (item.type) {
                    LootType.AMMO -> {
                        s.ammoReserve += item.amount
                        consumed = true
                        if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "+${item.amount} AMMO", Color(0xFFFFF59D), 0.8f, 0.8f))
                    }
                    LootType.MEDKIT -> {
                        if (s.medkits < 5) {
                            s.medkits++
                            consumed = true
                            if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "+MEDKIT", HealGreen, 0.8f, 0.8f))
                        }
                    }
                    LootType.HALO_HALO -> {
                        if (s.haloHaloCount < 5) {
                            s.haloHaloCount++
                            consumed = true
                            if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "+HALO-HALO", BoostGold, 0.85f, 0.85f))
                        }
                    }
                    LootType.GRENADE -> {
                        if (s.grenades < 5) {
                            s.grenades += item.amount
                            consumed = true
                            if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "+FRAG", Color(0xFFFFAB40), 0.8f, 0.8f))
                        }
                    }
                    LootType.ARMOR_LV1 -> if (s.armorLevel < 1 || s.armor < 40f) {
                        s.armorLevel = maxOf(s.armorLevel, 1)
                        s.maxArmor = maxOf(s.maxArmor, 45f)
                        s.armor = s.maxArmor
                        consumed = true
                        if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "ARMOR LV.1", ZoneCyan, 0.9f, 0.9f))
                    }
                    LootType.ARMOR_LV2 -> if (s.armorLevel < 2 || s.armor < 65f) {
                        s.armorLevel = maxOf(s.armorLevel, 2)
                        s.maxArmor = maxOf(s.maxArmor, 75f)
                        s.armor = s.maxArmor
                        consumed = true
                        if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "ARMOR LV.2", ZoneCyan, 0.9f, 0.9f))
                    }
                    LootType.ARMOR_LV3 -> if (s.armorLevel < 3 || s.armor < 95f) {
                        s.armorLevel = 3
                        s.maxArmor = 100f
                        s.armor = 100f
                        consumed = true
                        if (s.isPlayer) floatingTexts.add(FloatingText(s.x, s.y - 20f, "ARMOR LV.3!", SunGold, 1.0f, 1.0f, true))
                    }
                    LootType.WEAPON -> {}
                }
                if (consumed) {
                    if (s.isPlayer) soundEngine.playLoot()
                    iter.remove()
                }
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            val nl = p.life - dt
            if (nl <= 0f) {
                iter.remove()
            } else {
                val idx = particles.indexOf(p)
                if (idx >= 0) {
                    particles[idx] = p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = nl)
                }
            }
        }
    }

    private fun updateFloatingTexts(dt: Float) {
        val iter = floatingTexts.iterator()
        while (iter.hasNext()) {
            val ft = iter.next()
            val nl = ft.life - dt
            if (nl <= 0f) iter.remove() else {
                val idx = floatingTexts.indexOf(ft)
                if (idx >= 0) floatingTexts[idx] = ft.copy(y = ft.y - 28f * dt, life = nl)
            }
        }
    }

    private fun updateKillFeed(dt: Float) {
        val iter = killFeed.iterator()
        while (iter.hasNext()) {
            val kf = iter.next()
            val nl = kf.life - dt
            if (nl <= 0f) iter.remove() else {
                val idx = killFeed.indexOf(kf)
                if (idx >= 0) killFeed[idx] = kf.copy(life = nl)
            }
        }
    }

    private fun updateGunfirePings(dt: Float) {
        val iter = gunfirePings.iterator()
        while (iter.hasNext()) {
            val gp = iter.next()
            val nl = gp.life - dt
            if (nl <= 0f) iter.remove() else {
                val idx = gunfirePings.indexOf(gp)
                if (idx >= 0) gunfirePings[idx] = gp.copy(life = nl)
            }
        }
    }

    private fun updateCamera(dt: Float) {
        val targetX = player.x + cos(player.aimAngle) * (if (phase == MatchPhase.ACTIVE) 36f else 0f)
        val targetY = player.y + sin(player.aimAngle) * (if (phase == MatchPhase.ACTIVE) 36f else 0f)
        val lerp = (dt * 7.5f).coerceIn(0f, 1f)
        camX += (targetX - camX) * lerp
        camY += (targetY - camY) * lerp
    }

    // --- Collision & Spatial Helpers ---

    private fun resolveObstacleCollision(s: Survivor) {
        val r = 16f
        for (obs in map.obstacles) {
            val nearestX = s.x.coerceIn(obs.x, obs.x + obs.w)
            val nearestY = s.y.coerceIn(obs.y, obs.y + obs.h)
            val dx = s.x - nearestX
            val dy = s.y - nearestY
            val dist = hypot(dx, dy)
            if (dist < r) {
                if (dist > 0.001f) {
                    val push = r - dist
                    s.x += (dx / dist) * push
                    s.y += (dy / dist) * push
                } else {
                    // Inside rect, push to closest edge
                    val leftDist = s.x - obs.x
                    val rightDist = obs.x + obs.w - s.x
                    val topDist = s.y - obs.y
                    val bottomDist = obs.y + obs.h - s.y
                    val m = minOf(leftDist, rightDist, topDist, bottomDist)
                    when (m) {
                        leftDist -> s.x = obs.x - r
                        rightDist -> s.x = obs.x + obs.w + r
                        topDist -> s.y = obs.y - r
                        else -> s.y = obs.y + obs.h + r
                    }
                }
            }
        }
    }

    private fun clampToIsland(s: Survivor) {
        val dx = s.x - MapGenerator.ISLAND_CENTER
        val dy = s.y - MapGenerator.ISLAND_CENTER
        val d = hypot(dx, dy)
        val maxR = MapGenerator.ISLAND_RADIUS - 22f
        if (d > maxR) {
            s.x = MapGenerator.ISLAND_CENTER + (dx / d) * maxR
            s.y = MapGenerator.ISLAND_CENTER + (dy / d) * maxR
        }
    }

    private fun findNearestFreePoint(x: Float, y: Float): Pair<Float, Float> {
        var cx = x
        var cy = y
        repeat(8) {
            val hit = map.obstacles.firstOrNull { cx > it.x - 24f && cx < it.x + it.w + 24f && cy > it.y - 24f && cy < it.y + it.h + 24f }
            if (hit == null) return cx to cy
            cx += 38f
            cy += 24f
        }
        return x to y
    }

    private fun findNearestVisibleEnemy(owner: Survivor, maxDist: Float): Survivor? {
        var best: Survivor? = null
        var bestDist = maxDist
        for (other in survivors) {
            if (!other.alive || other.id == owner.id) continue
            val d = hypot(other.x - owner.x, other.y - owner.y)
            if (d < bestDist && hasLineOfSight(owner.x, owner.y, other.x, other.y)) {
                bestDist = d
                best = other
            }
        }
        return best
    }

    private fun findBestAimAssistTarget(owner: Survivor, aimAngle: Float, maxConeRad: Float, maxDist: Float): Survivor? {
        var best: Survivor? = null
        var bestScore = Float.MAX_VALUE
        for (other in survivors) {
            if (!other.alive || other.id == owner.id) continue
            val d = hypot(other.x - owner.x, other.y - owner.y)
            if (d > maxDist || !hasLineOfSight(owner.x, owner.y, other.x, other.y)) continue
            val ang = atan2(other.y - owner.y, other.x - owner.x)
            var diff = ang - aimAngle
            while (diff > PI) diff -= (2 * PI).toFloat()
            while (diff < -PI) diff += (2 * PI).toFloat()
            if (kotlin.math.abs(diff) < maxConeRad) {
                val score = kotlin.math.abs(diff) * 400f + d
                if (score < bestScore) {
                    bestScore = score
                    best = other
                }
            }
        }
        return best
    }

    private fun hasLineOfSight(x1: Float, y1: Float, x2: Float, y2: Float): Boolean =
        map.obstacles.none { obs -> obs.blocksBullets && segmentIntersectsRect(x1, y1, x2, y2, obs.x, obs.y, obs.w, obs.h) }

    private fun segmentIntersectsRect(
        x1: Float, y1: Float, x2: Float, y2: Float,
        rx: Float, ry: Float, rw: Float, rh: Float,
    ): Boolean {
        val steps = 5
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val px = x1 + (x2 - x1) * t
            val py = y1 + (y2 - y1) * t
            if (px >= rx && px <= rx + rw && py >= ry && py <= ry + rh) return true
        }
        return false
    }

    private fun pointToSegmentDistance(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    private fun findNearestWeaponLoot(s: Survivor, radius: Float): LootItem? =
        map.loot
            .filter { it.type == LootType.WEAPON && hypot(it.x - s.x, it.y - s.y) < radius }
            .minByOrNull { hypot(it.x - s.x, it.y - s.y) }

    fun getCurrentPoiName(x: Float, y: Float): String {
        val nearest = MapGenerator.poiList.minByOrNull { hypot(it.x - x, it.y - y) }
        return if (nearest != null && hypot(nearest.x - x, nearest.y - y) < 380f) nearest.name else "ISLA WILDS"
    }

    fun buildHudSnapshot(): GameHudSnapshot {
        val p = player
        val nearDrop = airdrops.firstOrNull { !it.looted && it.altitude <= 0f && hypot(it.x - p.x, it.y - p.y) < 76f }
        val nearGun = if (nearDrop == null) findNearestWeaponLoot(p, 68f) else null
        val accuracy = if (p.shotsFired > 0) ((p.shotsHit.toFloat() / p.shotsFired) * 100f).toInt().coerceIn(0, 100) else 0
        val outside = hypot(p.x - safeZone.currentX, p.y - safeZone.currentY) > safeZone.currentRadius

        return GameHudSnapshot(
            phase = phase,
            mode = mode,
            aliveCount = survivors.count { it.alive },
            totalSurvivors = mode.totalSurvivors,
            playerKills = p.kills,
            playerHp = p.hp.coerceAtLeast(0f),
            playerMaxHp = p.maxHp,
            playerArmor = p.armor.coerceAtLeast(0f),
            playerMaxArmor = p.maxArmor,
            playerArmorLevel = p.armorLevel,
            playerEnergy = p.energy,
            activeSlotIndex = p.activeSlotIndex,
            slot0Weapon = p.slots[0].weaponId,
            slot0Ammo = p.slots[0].ammoInMag,
            slot1Weapon = p.slots.getOrNull(1)?.weaponId,
            slot1Ammo = p.slots.getOrNull(1)?.ammoInMag ?: 0,
            ammoReserve = p.ammoReserve,
            medkits = p.medkits,
            haloHaloCount = p.haloHaloCount,
            grenades = p.grenades,
            isReloading = p.reloadTimer > 0f,
            reloadProgress = if (p.reloadDuration > 0f) (1f - p.reloadTimer / p.reloadDuration).coerceIn(0f, 1f) else 0f,
            isHealing = p.healTimer > 0f,
            healProgress = if (p.healDuration > 0f) (1f - p.healTimer / p.healDuration).coerceIn(0f, 1f) else 0f,
            healIsBoost = p.healIsBoost,
            dashCooldownRatio = (p.dashCooldown / 3.2f).coerceIn(0f, 1f),
            zonePhase = safeZone.phase,
            zoneTimerSec = safeZone.timerSec.toInt().coerceAtLeast(0),
            zoneShrinking = safeZone.isShrinking,
            playerOutsideZone = outside,
            planeProgress = planeProgress,
            parachuteAltitude = parachuteAltitude,
            nearLootLabel = nearDrop?.let { "OPEN AIRDROP" } ?: nearGun?.weaponId?.let { "EQUIP ${it.displayName}" },
            nearLootId = nearGun?.id ?: -1,
            nearLootWeapon = nearGun?.weaponId,
            nearAirdropId = nearDrop?.id ?: -1,
            killFeed = killFeed.toList(),
            hitMarkerActive = hitMarkerTimer > 0f,
            hitMarkerCrit = hitMarkerCrit,
            damageVignette = damageVignette,
            survivalTimeSec = survivalTimeSec.toInt(),
            finalRank = finalRank,
            damageDealt = p.damageDealt.toInt(),
            accuracyPct = accuracy,
            killerName = killerName,
            currentPoi = getCurrentPoiName(p.x, p.y),
            isPaused = isPaused,
            isMapExpanded = isMapExpanded,
            airdropWarningTimer = airdropWarningTimer,
        )
    }
}
