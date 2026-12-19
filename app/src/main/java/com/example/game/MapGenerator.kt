package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BambooWall
import com.example.ui.theme.ConcreteWall
import com.example.ui.theme.WoodCrate
import kotlin.math.hypot
import kotlin.random.Random

object MapGenerator {
    const val WORLD_SIZE = 2400f
    const val ISLAND_MARGIN = 190f
    const val ISLAND_CENTER = WORLD_SIZE / 2f
    const val ISLAND_RADIUS = 1020f

    val poiList = listOf(
        PoiZone("BAHAY KUBO", 1200f, 1180f),
        PoiZone("MAYNILA BAY", 680f, 700f),
        PoiZone("BAGUIO PINES", 1720f, 680f),
        PoiZone("JEEPNEY YARD", 720f, 1660f),
        PoiZone("BGC RUINS", 1690f, 1620f),
        PoiZone("PALAWAN COVE", 1200f, 520f),
    )

    data class GeneratedMap(
        val obstacles: List<RectObstacle>,
        val floorPatches: List<FloorPatch>,
        val trees: List<TreeProp>,
        val loot: MutableList<LootItem>,
        val roadSegments: List<Pair<Pair<Float, Float>, Pair<Float, Float>>>,
    )

    fun generate(mode: GameMode, seed: Int = Random.nextInt()): GeneratedMap {
        val rng = Random(seed)
        val obstacles = mutableListOf<RectObstacle>()
        val floorPatches = mutableListOf<FloorPatch>()
        val trees = mutableListOf<TreeProp>()
        val loot = mutableListOf<LootItem>()
        var nextLootId = 1

        fun addBuilding(
            cx: Float,
            cy: Float,
            w: Float,
            h: Float,
            isBamboo: Boolean,
            doorSide: Int,
        ) {
            val left = cx - w / 2f
            val top = cy - h / 2f
            val wallT = 14f
            val doorGap = 58f
            val wallColor = if (isBamboo) BambooWall else ConcreteWall
            val kind = if (isBamboo) ObstacleKind.BAMBOO_WALL else ObstacleKind.CONCRETE_WALL

            floorPatches.add(FloorPatch(left, top, w, h, isBamboo))

            // Top wall (0)
            if (doorSide == 0) {
                val seg = (w - doorGap) / 2f
                obstacles.add(RectObstacle(left, top, seg, wallT, kind, wallColor))
                obstacles.add(RectObstacle(left + seg + doorGap, top, seg, wallT, kind, wallColor))
            } else {
                obstacles.add(RectObstacle(left, top, w, wallT, kind, wallColor))
            }
            // Bottom wall (1)
            if (doorSide == 1) {
                val seg = (w - doorGap) / 2f
                obstacles.add(RectObstacle(left, top + h - wallT, seg, wallT, kind, wallColor))
                obstacles.add(RectObstacle(left + seg + doorGap, top + h - wallT, seg, wallT, kind, wallColor))
            } else {
                obstacles.add(RectObstacle(left, top + h - wallT, w, wallT, kind, wallColor))
            }
            // Left wall (2)
            if (doorSide == 2) {
                val seg = (h - doorGap) / 2f
                obstacles.add(RectObstacle(left, top, wallT, seg, kind, wallColor))
                obstacles.add(RectObstacle(left, top + seg + doorGap, wallT, seg, kind, wallColor))
            } else {
                obstacles.add(RectObstacle(left, top, wallT, h, kind, wallColor))
            }
            // Right wall (3)
            if (doorSide == 3) {
                val seg = (h - doorGap) / 2f
                obstacles.add(RectObstacle(left + w - wallT, top, wallT, seg, kind, wallColor))
                obstacles.add(RectObstacle(left + w - wallT, top + seg + doorGap, wallT, seg, kind, wallColor))
            } else {
                obstacles.add(RectObstacle(left + w - wallT, top, wallT, h, kind, wallColor))
            }

            // Guarantee high-quality interior loot
            loot.add(spawnWeaponLoot(nextLootId++, cx - 22f, cy - 12f, mode, rng, highTier = !isBamboo))
            loot.add(spawnSupplyLoot(nextLootId++, cx + 26f, cy + 16f, rng))
        }

        // 1. BAHAY KUBO (Center village hub)
        addBuilding(1090f, 1080f, 130f, 105f, isBamboo = true, doorSide = 1)
        addBuilding(1310f, 1080f, 130f, 105f, isBamboo = true, doorSide = 1)
        addBuilding(1090f, 1290f, 125f, 105f, isBamboo = true, doorSide = 0)
        addBuilding(1315f, 1295f, 135f, 105f, isBamboo = true, doorSide = 2)
        obstacles.add(RectObstacle(1182f, 1162f, 36f, 36f, ObstacleKind.WOOD_CRATE, WoodCrate))
        loot.add(spawnWeaponLoot(nextLootId++, 1200f, 1218f, mode, rng, highTier = true))
        loot.add(LootItem(nextLootId++, LootType.HALO_HALO, 1200f, 1140f))

        // 2. MAYNILA BAY (Shipping containers & warehouse)
        val containerColors = listOf(Color(0xFFC62828), Color(0xFF1565C0), Color(0xFFEF6C00), Color(0xFF2E7D32))
        addBuilding(610f, 610f, 170f, 110f, isBamboo = false, doorSide = 1)
        obstacles.add(RectObstacle(560f, 770f, 120f, 44f, ObstacleKind.CONTAINER, containerColors[0]))
        obstacles.add(RectObstacle(720f, 750f, 44f, 120f, ObstacleKind.CONTAINER, containerColors[1]))
        obstacles.add(RectObstacle(780f, 590f, 110f, 44f, ObstacleKind.CONTAINER, containerColors[2]))
        obstacles.add(RectObstacle(580f, 855f, 120f, 44f, ObstacleKind.CONTAINER, containerColors[3]))
        loot.add(spawnWeaponLoot(nextLootId++, 700f, 715f, mode, rng, highTier = true))
        loot.add(LootItem(nextLootId++, LootType.ARMOR_LV2, 790f, 665f))
        loot.add(LootItem(nextLootId++, LootType.GRENADE, 635f, 830f, amount = 2))

        // 3. BAGUIO PINES (Highland lodge & cabins)
        addBuilding(1680f, 620f, 160f, 115f, isBamboo = true, doorSide = 1)
        addBuilding(1810f, 770f, 120f, 95f, isBamboo = true, doorSide = 2)
        obstacles.add(RectObstacle(1560f, 740f, 52f, 38f, ObstacleKind.WOOD_CRATE, WoodCrate))
        loot.add(spawnWeaponLoot(nextLootId++, 1585f, 700f, mode, rng, highTier = true))
        loot.add(LootItem(nextLootId++, LootType.HALO_HALO, 1720f, 740f))

        // 4. JEEPNEY YARD (Colorful iconic Jeepney cover!)
        val jeepColors = listOf(Color(0xFFD32F2F), Color(0xFFFFB300), Color(0xFF1976D2), Color(0xFF388E3C))
        obstacles.add(RectObstacle(600f, 1580f, 96f, 46f, ObstacleKind.JEEPNEY, jeepColors[0]))
        obstacles.add(RectObstacle(755f, 1595f, 96f, 46f, ObstacleKind.JEEPNEY, jeepColors[1]))
        obstacles.add(RectObstacle(630f, 1705f, 96f, 46f, ObstacleKind.JEEPNEY, jeepColors[2]))
        obstacles.add(RectObstacle(785f, 1715f, 46f, 96f, ObstacleKind.JEEPNEY, jeepColors[3]))
        addBuilding(560f, 1460f, 125f, 95f, isBamboo = false, doorSide = 3)
        loot.add(spawnWeaponLoot(nextLootId++, 710f, 1655f, mode, rng, highTier = true))
        loot.add(LootItem(nextLootId++, LootType.ARMOR_LV2, 665f, 1665f))
        loot.add(LootItem(nextLootId++, LootType.AMMO, 760f, 1680f, amount = 45))

        // 5. BGC RUINS (Concrete tactical arena)
        addBuilding(1610f, 1540f, 145f, 115f, isBamboo = false, doorSide = 1)
        addBuilding(1775f, 1690f, 140f, 110f, isBamboo = false, doorSide = 0)
        obstacles.add(RectObstacle(1520f, 1700f, 90f, 20f, ObstacleKind.CONCRETE_WALL, ConcreteWall))
        obstacles.add(RectObstacle(1790f, 1520f, 20f, 90f, ObstacleKind.CONCRETE_WALL, ConcreteWall))
        loot.add(spawnWeaponLoot(nextLootId++, 1690f, 1660f, mode, rng, highTier = true))
        loot.add(LootItem(nextLootId++, LootType.ARMOR_LV3, 1690f, 1615f))
        loot.add(LootItem(nextLootId++, LootType.MEDKIT, 1570f, 1740f))

        // 6. PALAWAN COVE (Beach camp)
        addBuilding(1200f, 520f, 140f, 95f, isBamboo = true, doorSide = 1)
        obstacles.add(RectObstacle(1080f, 560f, 44f, 44f, ObstacleKind.ROCK, Color(0xFF7B827E)))
        obstacles.add(RectObstacle(1310f, 550f, 48f, 42f, ObstacleKind.WOOD_CRATE, WoodCrate))
        loot.add(spawnWeaponLoot(nextLootId++, 1200f, 620f, mode, rng, highTier = true))
        loot.add(LootItem(nextLootId++, LootType.HALO_HALO, 1265f, 610f))

        // Extra southern beach outpost for balanced drops
        addBuilding(1200f, 1870f, 130f, 95f, isBamboo = true, doorSide = 0)
        obstacles.add(RectObstacle(1110f, 1820f, 88f, 42f, ObstacleKind.JEEPNEY, Color(0xFFF57C00)))
        loot.add(spawnWeaponLoot(nextLootId++, 1200f, 1790f, mode, rng, highTier = false))

        // Scatter natural cover rocks & crates
        repeat(28) {
            val rx = rng.nextFloat() * (ISLAND_RADIUS * 1.65f) + (ISLAND_CENTER - ISLAND_RADIUS * 0.82f)
            val ry = rng.nextFloat() * (ISLAND_RADIUS * 1.65f) + (ISLAND_CENTER - ISLAND_RADIUS * 0.82f)
            if (isInsideIsland(rx, ry, 70f) && !overlapsExisting(rx - 22f, ry - 22f, 44f, 44f, obstacles, floorPatches)) {
                val isRock = rng.nextFloat() < 0.65f
                obstacles.add(
                    RectObstacle(
                        rx - 20f,
                        ry - 18f,
                        if (isRock) 44f else 34f,
                        if (isRock) 38f else 34f,
                        if (isRock) ObstacleKind.ROCK else ObstacleKind.WOOD_CRATE,
                        if (isRock) Color(0xFF747D78) else WoodCrate,
                    ),
                )
            }
        }

        // Scatter extra field loot
        repeat(42) {
            val lx = rng.nextFloat() * (ISLAND_RADIUS * 1.6f) + (ISLAND_CENTER - ISLAND_RADIUS * 0.8f)
            val ly = rng.nextFloat() * (ISLAND_RADIUS * 1.6f) + (ISLAND_CENTER - ISLAND_RADIUS * 0.8f)
            if (isInsideIsland(lx, ly, 60f) && !isPointInsideObstacle(lx, ly, 20f, obstacles)) {
                if (rng.nextFloat() < 0.42f) {
                    loot.add(spawnWeaponLoot(nextLootId++, lx, ly, mode, rng, highTier = false))
                } else {
                    loot.add(spawnSupplyLoot(nextLootId++, lx, ly, rng))
                }
            }
        }

        // Trees (palm near beach/south, lush pine in Baguio Pines north-east)
        repeat(95) {
            val tx = rng.nextFloat() * (ISLAND_RADIUS * 1.75f) + (ISLAND_CENTER - ISLAND_RADIUS * 0.87f)
            val ty = rng.nextFloat() * (ISLAND_RADIUS * 1.75f) + (ISLAND_CENTER - ISLAND_RADIUS * 0.87f)
            if (isInsideIsland(tx, ty, 38f) && !isPointInsideFloor(tx, ty, 35f, floorPatches)) {
                val nearOther = trees.any { hypot(it.x - tx, it.y - ty) < 76f }
                val onObstacle = isPointInsideObstacle(tx, ty, 30f, obstacles)
                if (!nearOther && !onObstacle) {
                    val distCenter = hypot(tx - ISLAND_CENTER, ty - ISLAND_CENTER)
                    val isBaguio = tx > 1400f && ty < 1050f
                    val isPalm = !isBaguio && (distCenter > 680f || rng.nextFloat() < 0.45f)
                    trees.add(
                        TreeProp(
                            x = tx,
                            y = ty,
                            canopyRadius = 36f + rng.nextFloat() * 20f,
                            isPalm = isPalm,
                            seed = rng.nextFloat() * 100f,
                        ),
                    )
                }
            }
        }

        val roads = listOf(
            Pair(Pair(680f, 700f), Pair(1200f, 1180f)),
            Pair(Pair(1720f, 680f), Pair(1200f, 1180f)),
            Pair(Pair(720f, 1660f), Pair(1200f, 1180f)),
            Pair(Pair(1690f, 1620f), Pair(1200f, 1180f)),
            Pair(Pair(1200f, 520f), Pair(1200f, 1180f)),
            Pair(Pair(1200f, 1180f), Pair(1200f, 1870f)),
        )

        return GeneratedMap(obstacles, floorPatches, trees, loot, roads)
    }

    private fun spawnWeaponLoot(
        id: Int,
        x: Float,
        y: Float,
        mode: GameMode,
        rng: Random,
        highTier: Boolean,
    ): LootItem {
        val weapon = if (mode.sniperOnly) {
            if (rng.nextFloat() < 0.6f) WeaponId.AWM else WeaponId.S12K
        } else if (highTier) {
            when (rng.nextFloat()) {
                in 0f..0.34f -> WeaponId.M4A1
                in 0.34f..0.64f -> WeaponId.AK47
                in 0.64f..0.82f -> WeaponId.S12K
                in 0.82f..0.93f -> WeaponId.MP5
                else -> WeaponId.AWM
            }
        } else {
            when (rng.nextFloat()) {
                in 0f..0.32f -> WeaponId.MP5
                in 0.32f..0.60f -> WeaponId.M4A1
                in 0.60f..0.80f -> WeaponId.S12K
                else -> WeaponId.AK47
            }
        }
        return LootItem(id = id, type = LootType.WEAPON, x = x, y = y, weaponId = weapon)
    }

    private fun spawnSupplyLoot(id: Int, x: Float, y: Float, rng: Random): LootItem {
        return when (rng.nextFloat()) {
            in 0f..0.28f -> LootItem(id, LootType.AMMO, x, y, amount = 30)
            in 0.28f..0.50f -> LootItem(id, LootType.MEDKIT, x, y, amount = 1)
            in 0.50f..0.65f -> LootItem(id, LootType.HALO_HALO, x, y, amount = 1)
            in 0.65f..0.80f -> LootItem(id, LootType.ARMOR_LV1, x, y, amount = 1)
            in 0.80f..0.92f -> LootItem(id, LootType.ARMOR_LV2, x, y, amount = 1)
            else -> LootItem(id, LootType.GRENADE, x, y, amount = 1)
        }
    }

    fun isInsideIsland(x: Float, y: Float, margin: Float = 0f): Boolean {
        val d = hypot(x - ISLAND_CENTER, y - ISLAND_CENTER)
        return d < ISLAND_RADIUS - margin
    }

    private fun overlapsExisting(
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        obstacles: List<RectObstacle>,
        floors: List<FloorPatch>,
    ): Boolean {
        val pad = 34f
        if (floors.any { x < it.x + it.w + pad && x + w + pad > it.x && y < it.y + it.h + pad && y + h + pad > it.y }) {
            return true
        }
        return obstacles.any { x < it.x + it.w + pad && x + w + pad > it.x && y < it.y + it.h + pad && y + h + pad > it.y }
    }

    private fun isPointInsideFloor(x: Float, y: Float, pad: Float, floors: List<FloorPatch>): Boolean =
        floors.any { x > it.x - pad && x < it.x + it.w + pad && y > it.y - pad && y < it.y + it.h + pad }

    private fun isPointInsideObstacle(x: Float, y: Float, pad: Float, obstacles: List<RectObstacle>): Boolean =
        obstacles.any { x > it.x - pad && x < it.x + it.w + pad && y > it.y - pad && y < it.y + it.h + pad }
}
