package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.ui.theme.BeachSand
import com.example.ui.theme.BeachWet
import com.example.ui.theme.BoostGold
import com.example.ui.theme.ConcreteFloor
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DirtRoad
import com.example.ui.theme.DirtRoadEdge
import com.example.ui.theme.FoamWhite
import com.example.ui.theme.GrassBase
import com.example.ui.theme.GrassDark
import com.example.ui.theme.GrassLush
import com.example.ui.theme.HealGreen
import com.example.ui.theme.NipaRoof
import com.example.ui.theme.NipaRoofDark
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.OceanShallow
import com.example.ui.theme.SunGold
import com.example.ui.theme.ZoneCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameWorldCanvas(
    engine: GameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier,
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Read frameTick so Compose invalidates every frame
        val _tick = frameTick
        if (engine.survivors.isEmpty()) {
            drawRect(color = OceanDeep)
            return@Canvas
        }
        val w = size.width
        val h = size.height
        val t = engine.worldTime

        // Camera zoom adapts fluidly to screen size & phase
        val baseZoom = (minOf(w, h) / 620f).coerceIn(0.68f, 1.32f)
        val zoom = when (engine.phase) {
            MatchPhase.PLANE -> baseZoom * 0.48f
            MatchPhase.PARACHUTE -> baseZoom * (0.58f + (1f - engine.parachuteAltitude) * 0.42f)
            else -> baseZoom
        }

        val shakeX = if (engine.shakeAmount > 0.1f) (Random.nextFloat() - 0.5f) * engine.shakeAmount * 2f else 0f
        val shakeY = if (engine.shakeAmount > 0.1f) (Random.nextFloat() - 0.5f) * engine.shakeAmount * 2f else 0f

        val camX = engine.camX + shakeX
        val camY = engine.camY + shakeY

        // Background Ocean
        drawRect(color = OceanDeep)

        translate(left = w / 2f, top = h / 2f) {
            scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero) {
                translate(left = -camX, top = -camY) {
                    drawIslandTerrain(t)
                    drawRoads(engine)
                    drawFloors(engine)
                    drawLoot(engine, t)
                    drawAirdrops(engine, t)
                    drawObstacles(engine)
                    drawGrenades(engine, t)
                    drawSurvivors(engine, labelPaint)
                    drawBullets(engine)
                    drawParticles(engine)
                    drawTrees(engine, t)
                    drawBuildingRoofs(engine)
                    drawSafeZone(engine, t)
                    if (engine.phase == MatchPhase.PLANE) {
                        drawPlaneAndPath(engine)
                    } else if (engine.phase == MatchPhase.PARACHUTE) {
                        drawParachutePlayer(engine)
                    }
                    drawFloatingTexts(engine, labelPaint)
                }
            }
        }

        // Crosshair hitmarker feedback at center if player just landed a shot
        if (engine.hitMarkerTimer > 0f) {
            val alpha = (engine.hitMarkerTimer / 0.18f).coerceIn(0f, 1f)
            val color = if (engine.hitMarkerCrit) SunGold.copy(alpha = alpha) else Color.White.copy(alpha = alpha)
            val c = Offset(w / 2f, h / 2f)
            val inner = 8f
            val outer = 20f
            drawLine(color, Offset(c.x - outer, c.y - outer), Offset(c.x - inner, c.y - inner), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(c.x + outer, c.y - outer), Offset(c.x + inner, c.y - inner), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(c.x - outer, c.y + outer), Offset(c.x - inner, c.y + inner), strokeWidth = 4f, cap = StrokeCap.Round)
            drawLine(color, Offset(c.x + outer, c.y + outer), Offset(c.x + inner, c.y + inner), strokeWidth = 4f, cap = StrokeCap.Round)
        }

        // Damage / Storm Red Vignette
        if (engine.damageVignette > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, DangerRed.copy(alpha = engine.damageVignette * 0.55f)),
                    center = Offset(w / 2f, h / 2f),
                    radius = maxOf(w, h) * 0.62f,
                ),
            )
        }
    }
}

private fun DrawScope.drawIslandTerrain(t: Float) {
    val cx = MapGenerator.ISLAND_CENTER
    val cy = MapGenerator.ISLAND_CENTER
    val r = MapGenerator.ISLAND_RADIUS

    // Shallow turquoise water halo
    val wavePulse = sin(t * 2.0f) * 14f
    drawCircle(OceanShallow, radius = r + 150f + wavePulse * 0.6f, center = Offset(cx, cy))
    // Shimmering foam ring
    drawCircle(
        color = FoamWhite,
        radius = r + 26f + wavePulse * 0.45f,
        center = Offset(cx, cy),
        style = Stroke(width = 12f),
    )
    // Wet beach sand
    drawCircle(BeachWet, radius = r + 16f, center = Offset(cx, cy))
    // Dry warm sand
    drawCircle(BeachSand, radius = r - 18f, center = Offset(cx, cy))
    // Main lush tropical grass island
    drawCircle(GrassBase, radius = r - 82f, center = Offset(cx, cy))
    // Highland Baguio grass patch (upper right)
    drawCircle(GrassLush, radius = 360f, center = Offset(1720f, 700f))
    // Central clearing ring
    drawCircle(GrassDark, radius = 290f, center = Offset(cx, cy))

    // Decorative grass grid texture lines for speed/motion perception
    val step = 160f
    for (x in 320..2080 step step.toInt()) {
        drawLine(
            color = Color(0x14FFFFFF),
            start = Offset(x.toFloat(), 320f),
            end = Offset(x.toFloat(), 2080f),
            strokeWidth = 1.5f,
        )
    }
    for (y in 320..2080 step step.toInt()) {
        drawLine(
            color = Color(0x14FFFFFF),
            start = Offset(320f, y.toFloat()),
            end = Offset(2080f, y.toFloat()),
            strokeWidth = 1.5f,
        )
    }
}

private fun DrawScope.drawRoads(engine: GameEngine) {
    for ((start, end) in engine.map.roadSegments) {
        drawLine(
            color = DirtRoadEdge,
            start = Offset(start.first, start.second),
            end = Offset(end.first, end.second),
            strokeWidth = 54f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = DirtRoad,
            start = Offset(start.first, start.second),
            end = Offset(end.first, end.second),
            strokeWidth = 42f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawFloors(engine: GameEngine) {
    for (f in engine.map.floorPatches) {
        val color = if (f.isBamboo) Color(0xFFB58E5C) else ConcreteFloor
        drawRect(color = color, topLeft = Offset(f.x, f.y), size = Size(f.w, f.h))
        if (f.isBamboo) {
            var y = f.y + 14f
            while (y < f.y + f.h) {
                drawLine(Color(0x33000000), Offset(f.x, y), Offset(f.x + f.w, y), strokeWidth = 1.5f)
                y += 14f
            }
        }
    }
}

private fun DrawScope.drawObstacles(engine: GameEngine) {
    for (obs in engine.map.obstacles) {
        // Soft drop shadow
        drawRoundRect(
            color = Color(0x45000000),
            topLeft = Offset(obs.x + 6f, obs.y + 7f),
            size = Size(obs.w, obs.h),
            cornerRadius = CornerRadius(if (obs.kind == ObstacleKind.ROCK) 12f else 4f),
        )
        when (obs.kind) {
            ObstacleKind.JEEPNEY -> {
                drawRoundRect(obs.tintColor, Offset(obs.x, obs.y), Size(obs.w, obs.h), CornerRadius(9f))
                // Chrome roof rail & Filipino twin racing stripes!
                drawRoundRect(Color(0xFFF5F5F5), Offset(obs.x + 8f, obs.y + 6f), Size(obs.w - 16f, obs.h - 12f), CornerRadius(5f))
                drawRect(SunGold, Offset(obs.x + 12f, obs.y + obs.h / 2f - 4f), Size(obs.w - 24f, 8f))
                // Windshield
                val horiz = obs.w > obs.h
                if (horiz) {
                    drawRect(Color(0xFF263238), Offset(obs.x + obs.w - 18f, obs.y + 8f), Size(8f, obs.h - 16f))
                } else {
                    drawRect(Color(0xFF263238), Offset(obs.x + 8f, obs.y + obs.h - 18f), Size(obs.w - 16f, 8f))
                }
            }
            ObstacleKind.CONTAINER -> {
                drawRect(obs.tintColor, Offset(obs.x, obs.y), Size(obs.w, obs.h))
                drawRect(Color(0x40000000), Offset(obs.x, obs.y), Size(obs.w, obs.h), style = Stroke(3f))
                val horiz = obs.w > obs.h
                if (horiz) {
                    var rx = obs.x + 12f
                    while (rx < obs.x + obs.w - 6f) {
                        drawLine(Color(0x33FFFFFF), Offset(rx, obs.y + 3f), Offset(rx, obs.y + obs.h - 3f), 3f)
                        rx += 12f
                    }
                } else {
                    var ry = obs.y + 12f
                    while (ry < obs.y + obs.h - 6f) {
                        drawLine(Color(0x33FFFFFF), Offset(obs.x + 3f, ry), Offset(obs.x + obs.w - 3f, ry), 3f)
                        ry += 12f
                    }
                }
            }
            ObstacleKind.ROCK -> {
                drawRoundRect(obs.tintColor, Offset(obs.x, obs.y), Size(obs.w, obs.h), CornerRadius(16f))
                drawRoundRect(Color(0x33FFFFFF), Offset(obs.x + 6f, obs.y + 6f), Size(obs.w * 0.5f, obs.h * 0.4f), CornerRadius(10f))
            }
            ObstacleKind.WOOD_CRATE -> {
                drawRect(obs.tintColor, Offset(obs.x, obs.y), Size(obs.w, obs.h))
                drawRect(Color(0xFF5D4037), Offset(obs.x, obs.y), Size(obs.w, obs.h), style = Stroke(3f))
                drawLine(Color(0xFF5D4037), Offset(obs.x, obs.y), Offset(obs.x + obs.w, obs.y + obs.h), 2.5f)
            }
            else -> {
                drawRect(obs.tintColor, Offset(obs.x, obs.y), Size(obs.w, obs.h))
                drawRect(Color(0x40000000), Offset(obs.x, obs.y), Size(obs.w, obs.h), style = Stroke(2f))
            }
        }
    }
}

private fun DrawScope.drawBuildingRoofs(engine: GameEngine) {
    val px = engine.player.x
    val py = engine.player.y
    for (f in engine.map.floorPatches) {
        val playerInside = px > f.x - 10f && px < f.x + f.w + 10f && py > f.y - 10f && py < f.y + f.h + 10f
        if (playerInside) continue // Hide roof smoothly so interior & loot are clearly visible!
        if (f.isBamboo) {
            // Iconic thatched Nipa Hut roof ridge
            drawRect(NipaRoof, Offset(f.x - 4f, f.y - 4f), Size(f.w + 8f, f.h + 8f))
            drawRect(NipaRoofDark, Offset(f.x - 4f, f.y + f.h / 2f - 4f), Size(f.w + 8f, 8f))
            drawRect(Color(0x44000000), Offset(f.x - 4f, f.y - 4f), Size(f.w + 8f, f.h + 8f), style = Stroke(3f))
        } else {
            drawRect(Color(0xCC5B6260), Offset(f.x, f.y), Size(f.w, f.h))
            drawRect(Color(0xFF3E4442), Offset(f.x + 8f, f.y + 8f), Size(f.w - 16f, f.h - 16f), style = Stroke(3f))
        }
    }
}

private fun DrawScope.drawLoot(engine: GameEngine, t: Float) {
    val pulse = 0.85f + 0.15f * sin(t * 5f)
    for (item in engine.map.loot) {
        val ringColor = when (item.type) {
            LootType.WEAPON -> item.weaponId?.rarityColor ?: SunGold
            LootType.ARMOR_LV3 -> SunGold
            LootType.ARMOR_LV2 -> ZoneCyan
            LootType.ARMOR_LV1 -> Color(0xFF90CAF9)
            LootType.MEDKIT -> HealGreen
            LootType.HALO_HALO -> BoostGold
            LootType.GRENADE -> Color(0xFFFF8A65)
            LootType.AMMO -> Color(0xFFFFF59D)
        }
        drawCircle(ringColor.copy(alpha = 0.24f), radius = 18f * pulse, center = Offset(item.x, item.y))
        drawCircle(ringColor.copy(alpha = 0.85f), radius = 13f, center = Offset(item.x, item.y), style = Stroke(2f))

        when (item.type) {
            LootType.WEAPON -> {
                // Stylized rifle icon
                drawLine(Color.White, Offset(item.x - 9f, item.y + 2f), Offset(item.x + 10f, item.y - 3f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawRect(ringColor, Offset(item.x - 4f, item.y - 2f), Size(8f, 5f))
            }
            LootType.MEDKIT -> {
                drawRoundRect(Color.White, Offset(item.x - 7f, item.y - 6f), Size(14f, 12f), CornerRadius(3f))
                drawLine(HealGreen, Offset(item.x, item.y - 4f), Offset(item.x, item.y + 4f), 3f)
                drawLine(HealGreen, Offset(item.x - 4f, item.y), Offset(item.x + 4f, item.y), 3f)
            }
            LootType.HALO_HALO -> {
                // Golden tropical halo-halo cup
                drawCircle(Color(0xFFAB47BC), radius = 6f, center = Offset(item.x, item.y - 2f))
                drawRect(BoostGold, Offset(item.x - 5f, item.y - 1f), Size(10f, 8f))
            }
            LootType.AMMO -> {
                drawRect(Color(0xFF5D4037), Offset(item.x - 7f, item.y - 5f), Size(14f, 10f))
                drawRect(Color(0xFFFFD54F), Offset(item.x - 4f, item.y - 3f), Size(8f, 3f))
            }
            LootType.GRENADE -> {
                drawCircle(Color(0xFF33691E), radius = 6f, center = Offset(item.x, item.y + 1f))
                drawRect(Color(0xFFFFB300), Offset(item.x - 2f, item.y - 7f), Size(4f, 4f))
            }
            else -> {
                // Armor vest icon
                drawRoundRect(ringColor, Offset(item.x - 7f, item.y - 7f), Size(14f, 14f), CornerRadius(4f))
                drawCircle(Color.White, radius = 3f, center = Offset(item.x, item.y))
            }
        }
    }
}

private fun DrawScope.drawAirdrops(engine: GameEngine, t: Float) {
    for (drop in engine.airdrops) {
        val shadowScale = 1f + drop.altitude * 1.4f
        drawCircle(Color(0x55000000), radius = 22f * shadowScale, center = Offset(drop.x + 8f, drop.y + 10f))
        if (drop.altitude > 0f) {
            // Descending golden crate + parachute
            val lift = drop.altitude * 140f
            drawLine(Color(0xAAFFFFFF), Offset(drop.x - 16f, drop.y - lift), Offset(drop.x - 24f, drop.y - lift - 36f), 2f)
            drawLine(Color(0xAAFFFFFF), Offset(drop.x + 16f, drop.y - lift), Offset(drop.x + 24f, drop.y - lift - 36f), 2f)
            drawArc(
                color = SunGold,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(drop.x - 32f, drop.y - lift - 58f),
                size = Size(64f, 44f),
            )
            drawRoundRect(SunGold, Offset(drop.x - 16f, drop.y - lift - 16f), Size(32f, 32f), CornerRadius(5f))
        } else {
            val baseColor = if (drop.looted) Color(0xFF5D6660) else Color(0xFFD84315)
            drawRoundRect(baseColor, Offset(drop.x - 19f, drop.y - 19f), Size(38f, 38f), CornerRadius(6f))
            drawRoundRect(SunGold, Offset(drop.x - 19f, drop.y - 19f), Size(38f, 38f), CornerRadius(6f), style = Stroke(3.5f))
            if (!drop.looted) {
                val pulse = 24f + sin(t * 6f) * 6f
                drawCircle(SunGold.copy(alpha = 0.4f), radius = pulse, center = Offset(drop.x, drop.y), style = Stroke(2.5f))
            }
        }
    }
}

private fun DrawScope.drawSurvivors(engine: GameEngine, labelPaint: Paint) {
    for (s in engine.survivors) {
        if (!s.alive) continue
        if (s.isPlayer && (engine.phase == MatchPhase.PLANE || engine.phase == MatchPhase.PARACHUTE)) continue

        // Drop shadow
        drawCircle(Color(0x55000000), radius = 17f, center = Offset(s.x + 3f, s.y + 5f))

        // Halo-Halo golden aura if boosted
        if (s.energy > 10f) {
            drawCircle(BoostGold.copy(alpha = 0.25f), radius = 24f, center = Offset(s.x, s.y), style = Stroke(2.5f))
        }

        // Rotate operator body & weapon toward aimAngle
        val deg = Math.toDegrees(s.aimAngle.toDouble()).toFloat()
        rotate(degrees = deg, pivot = Offset(s.x, s.y)) {
            // Feet bob
            val stride = sin(s.walkAnim) * 4f
            drawCircle(Color(0xFF212121), radius = 5.5f, center = Offset(s.x + stride, s.y - 11f))
            drawCircle(Color(0xFF212121), radius = 5.5f, center = Offset(s.x - stride, s.y + 11f))

            // Shoulders / Tactical vest
            val suit = if (s.hitFlashTimer > 0f) Color.White else s.skin.suitColor
            drawRoundRect(suit, Offset(s.x - 10f, s.y - 14f), Size(20f, 28f), CornerRadius(9f))
            drawRoundRect(Color(0x33000000), Offset(s.x - 10f, s.y - 14f), Size(20f, 28f), CornerRadius(9f), style = Stroke(2f))

            // Weapon
            val w = s.activeWeapon
            drawLine(
                color = Color(0xFF1F2421),
                start = Offset(s.x + 4f, s.y + 7f),
                end = Offset(s.x + w.barrelLength + 8f, s.y + 7f),
                strokeWidth = if (w == WeaponId.AWM) 5.5f else 6.5f,
                cap = StrokeCap.Round,
            )
            // Muzzle flash
            if (s.muzzleFlashTimer > 0f) {
                drawCircle(
                    color = Color(0xFFFFE082),
                    radius = if (w == WeaponId.S12K) 14f else 9f,
                    center = Offset(s.x + w.barrelLength + 14f, s.y + 7f),
                )
            }

            // Helmet & glowing visor goggles
            val helm = if (s.hitFlashTimer > 0f) Color.White else s.skin.helmetColor
            drawCircle(helm, radius = 11.5f, center = Offset(s.x, s.y))
            drawRoundRect(s.skin.visorColor, Offset(s.x + 4f, s.y - 6.5f), Size(7f, 13f), CornerRadius(3f))
        }

        // Player highlight ring & reload/heal progress arc
        if (s.isPlayer) {
            drawCircle(SunGold.copy(alpha = 0.45f), radius = 23f, center = Offset(s.x, s.y), style = Stroke(2f))
            if (s.reloadTimer > 0f) {
                val prog = (1f - s.reloadTimer / s.reloadDuration).coerceIn(0f, 1f)
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * prog,
                    useCenter = false,
                    topLeft = Offset(s.x - 27f, s.y - 27f),
                    size = Size(54f, 54f),
                    style = Stroke(4f, cap = StrokeCap.Round),
                )
            } else if (s.healTimer > 0f) {
                val prog = (1f - s.healTimer / s.healDuration).coerceIn(0f, 1f)
                drawArc(
                    color = if (s.healIsBoost) BoostGold else HealGreen,
                    startAngle = -90f,
                    sweepAngle = 360f * prog,
                    useCenter = false,
                    topLeft = Offset(s.x - 27f, s.y - 27f),
                    size = Size(54f, 54f),
                    style = Stroke(4.5f, cap = StrokeCap.Round),
                )
            }
        } else {
            // Enemy mini HP bar when damaged or close
            if (s.hp < s.maxHp || hypot(s.x - engine.player.x, s.y - engine.player.y) < 360f) {
                val bw = 34f
                val bx = s.x - bw / 2f
                val by = s.y - 28f
                drawRect(Color(0xAA000000), Offset(bx, by), Size(bw, 5f))
                drawRect(DangerRed, Offset(bx, by), Size(bw * (s.hp / s.maxHp).coerceIn(0f, 1f), 5f))
                if (s.armor > 0f && s.maxArmor > 0f) {
                    drawRect(ZoneCyan, Offset(bx, by - 4f), Size(bw * (s.armor / s.maxArmor).coerceIn(0f, 1f), 3f))
                }
            }
            labelPaint.textSize = 11f
            labelPaint.color = android.graphics.Color.argb(180, 240, 240, 240)
            drawContext.canvas.nativeCanvas.drawText(s.name, s.x, s.y - 34f, labelPaint)
        }
    }
}

private fun DrawScope.drawBullets(engine: GameEngine) {
    for (b in engine.bullets) {
        val trailX = b.x - b.vx * 0.022f
        val trailY = b.y - b.vy * 0.022f
        drawLine(
            color = b.color,
            start = Offset(trailX, trailY),
            end = Offset(b.x, b.y),
            strokeWidth = if (b.isSniper) 4.5f else 3f,
            cap = StrokeCap.Round,
        )
        drawCircle(Color.White, radius = if (b.isSniper) 3f else 2f, center = Offset(b.x, b.y))
    }
}

private fun DrawScope.drawGrenades(engine: GameEngine, t: Float) {
    for (g in engine.grenades) {
        val pulse = (sin(t * 24f) > 0f)
        drawCircle(Color(0x55000000), radius = 8f, center = Offset(g.x, g.y))
        drawCircle(
            color = DangerRed.copy(alpha = 0.25f),
            radius = 30f + (1f - g.fuseSec / g.maxFuseSec) * 110f,
            center = Offset(g.x, g.y),
            style = Stroke(2f),
        )
        drawCircle(if (pulse) SunGold else Color(0xFF33691E), radius = 6.5f, center = Offset(g.x, g.y - g.height))
    }
}

private fun DrawScope.drawParticles(engine: GameEngine) {
    for (p in engine.particles) {
        val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
        if (p.isRing) {
            val r = p.size * (1f - frac * 0.55f)
            drawCircle(p.color.copy(alpha = p.color.alpha * frac), radius = r, center = Offset(p.x, p.y), style = Stroke(4.5f * frac + 1f))
        } else {
            drawCircle(p.color.copy(alpha = p.color.alpha * frac), radius = p.size * frac, center = Offset(p.x, p.y))
        }
    }
}

private fun DrawScope.drawTrees(engine: GameEngine, t: Float) {
    val px = engine.player.x
    val py = engine.player.y
    for (tree in engine.map.trees) {
        val sway = sin(t * 1.4f + tree.seed) * 3f
        val distPlayer = hypot(px - tree.x, py - tree.y)
        val alpha = if (distPlayer < tree.canopyRadius + 16f) 0.42f else 0.94f

        drawCircle(Color(0x38000000), radius = tree.canopyRadius * 0.92f, center = Offset(tree.x + 8f, tree.y + 10f))
        if (tree.isPalm) {
            // Tropical palm star fronds
            val frondColor = Color(0xFF2E7D32).copy(alpha = alpha)
            for (i in 0 until 6) {
                val ang = (i * 60f) + sway * 2f
                rotate(degrees = ang, pivot = Offset(tree.x, tree.y)) {
                    drawRoundRect(
                        color = frondColor,
                        topLeft = Offset(tree.x, tree.y - 7f),
                        size = Size(tree.canopyRadius * 1.05f, 14f),
                        cornerRadius = CornerRadius(7f),
                    )
                }
            }
            drawCircle(Color(0xFF5D4037).copy(alpha = alpha), radius = 7f, center = Offset(tree.x, tree.y))
        } else {
            // Baguio pine layered circles
            drawCircle(Color(0xFF1B4332).copy(alpha = alpha), radius = tree.canopyRadius, center = Offset(tree.x + sway, tree.y))
            drawCircle(Color(0xFF2D6A4F).copy(alpha = alpha), radius = tree.canopyRadius * 0.7f, center = Offset(tree.x - 4f + sway, tree.y - 4f))
            drawCircle(Color(0xFF40916C).copy(alpha = alpha), radius = tree.canopyRadius * 0.35f, center = Offset(tree.x - 6f + sway, tree.y - 6f))
        }
    }
}

private fun DrawScope.drawSafeZone(engine: GameEngine, t: Float) {
    val z = engine.safeZone
    // Next white safe circle indicator
    drawCircle(
        color = Color(0xBBFFFFFF),
        radius = z.targetRadius,
        center = Offset(z.targetX, z.targetY),
        style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))),
    )
    // Shaded electric storm outside current circle using huge stroke ring trick
    val outerWallThickness = 2600f
    drawCircle(
        color = ZoneCyan.copy(alpha = 0.24f),
        radius = z.currentRadius + outerWallThickness / 2f,
        center = Offset(z.currentX, z.currentY),
        style = Stroke(width = outerWallThickness),
    )
    // Glowing blue boundary edge
    drawCircle(
        color = ZoneCyan.copy(alpha = 0.78f + 0.18f * sin(t * 6f)),
        radius = z.currentRadius,
        center = Offset(z.currentX, z.currentY),
        style = Stroke(width = 8f),
    )
}

private fun DrawScope.drawPlaneAndPath(engine: GameEngine) {
    // Flight path dotted line
    drawLine(
        color = Color(0xAAFFFFFF),
        start = Offset(engine.planeStartX, engine.planeStartY),
        end = Offset(engine.planeEndX, engine.planeEndY),
        strokeWidth = 6f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 18f)),
    )
    val px = engine.player.x
    val py = engine.player.y
    val deg = Math.toDegrees(engine.player.aimAngle.toDouble()).toFloat()

    // Shadow on island
    rotate(degrees = deg, pivot = Offset(px + 65f, py + 75f)) {
        drawOval(Color(0x45000000), Offset(px + 20f, py + 60f), Size(95f, 28f))
    }
    // Tactical C-130 Cargo Plane silhouette
    rotate(degrees = deg, pivot = Offset(px, py)) {
        // Wings
        drawRoundRect(Color(0xFF455A64), Offset(px - 14f, py - 74f), Size(32f, 148f), CornerRadius(10f))
        // Fuselage
        drawRoundRect(Color(0xFF607D8B), Offset(px - 56f, py - 16f), Size(116f, 32f), CornerRadius(16f))
        // Tail
        drawRoundRect(Color(0xFF37474F), Offset(px - 56f, py - 32f), Size(18f, 64f), CornerRadius(6f))
        // SunGold stripe
        drawRect(SunGold, Offset(px - 42f, py - 5f), Size(72f, 10f))
        // Cockpit
        drawOval(Color(0xFF29B6F6), Offset(px + 38f, py - 9f), Size(16f, 18f))
    }
}

private fun DrawScope.drawParachutePlayer(engine: GameEngine) {
    val px = engine.player.x
    val py = engine.player.y
    val alt = engine.parachuteAltitude
    drawCircle(Color(0x45000000), radius = 16f + alt * 18f, center = Offset(px + 12f, py + 18f))
    // Drop target ring on ground
    drawCircle(SunGold.copy(alpha = 0.7f), radius = 26f, center = Offset(px, py), style = Stroke(3f))
    // Parachute canopy above player
    val lift = alt * 85f
    val chutePath = Path().apply {
        moveTo(px - 42f, py - lift - 20f)
        quadraticTo(px, py - lift - 72f, px + 42f, py - lift - 20f)
        quadraticTo(px, py - lift - 32f, px - 42f, py - lift - 20f)
    }
    drawPath(chutePath, color = SunGold)
    drawPath(chutePath, color = Color(0xFF121A14), style = Stroke(3f))
    drawLine(Color.White, Offset(px - 36f, py - lift - 20f), Offset(px - 8f, py - lift * 0.35f), 2f)
    drawLine(Color.White, Offset(px + 36f, py - lift - 20f), Offset(px + 8f, py - lift * 0.35f), 2f)
    // Player hanging under chute
    drawCircle(engine.player.skin.helmetColor, radius = 12f, center = Offset(px, py - lift * 0.35f))
    drawCircle(engine.player.skin.visorColor, radius = 5f, center = Offset(px, py - lift * 0.35f))
}

private fun DrawScope.drawFloatingTexts(engine: GameEngine, labelPaint: Paint) {
    for (ft in engine.floatingTexts) {
        val alpha = ((ft.life / ft.maxLife) * 255f).toInt().coerceIn(0, 255)
        labelPaint.textSize = if (ft.isCrit) 19f else 15f
        val c = ft.color
        labelPaint.color = android.graphics.Color.argb(
            alpha,
            (c.red * 255).toInt(),
            (c.green * 255).toInt(),
            (c.blue * 255).toInt(),
        )
        drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, labelPaint)
    }
}

@Composable
fun MinimapCanvas(
    engine: GameEngine,
    frameTick: Long,
    showPoiLabels: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            color = android.graphics.Color.argb(230, 255, 255, 255)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier) {
        val _tick = frameTick
        if (engine.survivors.isEmpty()) {
            drawRect(OceanDeep)
            return@Canvas
        }
        val s = minOf(size.width, size.height)
        val sc = s / MapGenerator.WORLD_SIZE

        drawRect(OceanDeep)
        // Island landmass
        drawCircle(BeachSand, radius = MapGenerator.ISLAND_RADIUS * sc, center = Offset(MapGenerator.ISLAND_CENTER * sc, MapGenerator.ISLAND_CENTER * sc))
        drawCircle(GrassBase, radius = (MapGenerator.ISLAND_RADIUS - 82f) * sc, center = Offset(MapGenerator.ISLAND_CENTER * sc, MapGenerator.ISLAND_CENTER * sc))

        // Roads
        for ((a, b) in engine.map.roadSegments) {
            drawLine(DirtRoad, Offset(a.first * sc, a.second * sc), Offset(b.first * sc, b.second * sc), strokeWidth = if (showPoiLabels) 4f else 1.8f)
        }

        // Buildings
        for (f in engine.map.floorPatches) {
            drawRect(
                color = if (f.isBamboo) NipaRoof else Color(0xFFB0BEC5),
                topLeft = Offset(f.x * sc, f.y * sc),
                size = Size(maxOf(2f, f.w * sc), maxOf(2f, f.h * sc)),
            )
        }

        // POI labels when expanded
        if (showPoiLabels) {
            labelPaint.textSize = s * 0.036f
            for (poi in MapGenerator.poiList) {
                drawContext.canvas.nativeCanvas.drawText(poi.name, poi.x * sc, poi.y * sc - 4f, labelPaint)
            }
        }

        // Safe zone & next circle
        val z = engine.safeZone
        drawCircle(ZoneCyan, radius = z.currentRadius * sc, center = Offset(z.currentX * sc, z.currentY * sc), style = Stroke(2.5f))
        drawCircle(Color.White, radius = z.targetRadius * sc, center = Offset(z.targetX * sc, z.targetY * sc), style = Stroke(1.5f))

        // Plane line during drop
        if (engine.phase == MatchPhase.PLANE) {
            drawLine(SunGold, Offset(engine.planeStartX * sc, engine.planeStartY * sc), Offset(engine.planeEndX * sc, engine.planeEndY * sc), strokeWidth = 2.5f)
        }

        // Gunfire pings (red enemy fire dots!)
        for (gp in engine.gunfirePings) {
            val alpha = (gp.life / gp.maxLife).coerceIn(0f, 1f)
            drawCircle(DangerRed.copy(alpha = alpha), radius = if (showPoiLabels) 8f else 4.5f, center = Offset(gp.x * sc, gp.y * sc))
        }

        // Airdrops
        for (drop in engine.airdrops) {
            if (!drop.looted) {
                drawCircle(SunGold, radius = if (showPoiLabels) 7f else 4f, center = Offset(drop.x * sc, drop.y * sc))
            }
        }

        // Player chevron
        val px = engine.player.x * sc
        val py = engine.player.y * sc
        drawCircle(Color.White, radius = if (showPoiLabels) 7f else 4.5f, center = Offset(px, py))
        drawCircle(SunGold, radius = if (showPoiLabels) 4.5f else 2.8f, center = Offset(px, py))
    }
}
