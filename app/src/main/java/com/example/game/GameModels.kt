package com.example.game

import androidx.compose.ui.graphics.Color

enum class AppScreen {
    LOBBY,
    ARMORY,
    STATS,
    SETTINGS,
    GAME,
}

enum class GameMode(
    val title: String,
    val subtitle: String,
    val totalSurvivors: Int,
    val zoneSpeedMultiplier: Float,
    val sniperOnly: Boolean = false,
) {
    SOLO("SOLO", "24 Survivors • Classic", 24, 1.0f),
    BLITZ("BLITZ", "16 Survivors • Fast Zone", 16, 1.65f),
    SNIPER("SNIPER", "16 Survivors • AWM & S12K", 16, 1.35f, sniperOnly = true),
}

enum class OperatorSkin(
    val title: String,
    val subtitle: String,
    val suitColor: Color,
    val helmetColor: Color,
    val visorColor: Color,
    val accentColor: Color,
) {
    SCOUT_OLIVE(
        "SCOUT",
        "Jungle Ops",
        Color(0xFF4A6B47),
        Color(0xFF2D3F2B),
        Color(0xFFFFB300),
        Color(0xFF26A69A),
    ),
    SUN_GOLD(
        "SOLAR",
        "Manila Gold",
        Color(0xFF3E3524),
        Color(0xFFFFB300),
        Color(0xFF29B6F6),
        Color(0xFFFF6F00),
    ),
    MIDNIGHT_OPS(
        "ANINO",
        "Night Watch",
        Color(0xFF263238),
        Color(0xFF161D21),
        Color(0xFF4FC3F7),
        Color(0xFFEF5350),
    ),
    BARRIO_RED(
        "SIKAT",
        "Crimson Force",
        Color(0xFF5D2A2C),
        Color(0xFF8E2424),
        Color(0xFFFFCA28),
        Color(0xFFFFB300),
    ),
}

enum class DropPerk(
    val title: String,
    val shortDesc: String,
) {
    EXTRA_MEDKIT("MEDKIT+", "Start with 2 Medkits"),
    FAST_SPRINT("LAKAD+", "+12% Move Speed"),
    VEST_LV1("KEVLAR", "Start with Armor Lv.1"),
    FRAG_PACK("BOMBA+", "Start with 3 Frag Grenades"),
}

enum class WeaponId(
    val displayName: String,
    val shortTag: String,
    val description: String,
    val damage: Float,
    val fireRate: Float, // shots per second
    val bulletSpeed: Float,
    val range: Float,
    val spreadRad: Float,
    val magSize: Int,
    val reloadSec: Float,
    val pellets: Int,
    val rarityColor: Color,
    val tracerColor: Color,
    val soundPitch: Float,
    val barrelLength: Float,
    val bodyLength: Float,
) {
    PISTOL(
        displayName = "P1911",
        shortTag = "SIDEARM",
        description = "Reliable starter pistol when you drop in.",
        damage = 19f,
        fireRate = 4.2f,
        bulletSpeed = 980f,
        range = 430f,
        spreadRad = 0.055f,
        magSize = 12,
        reloadSec = 1.25f,
        pellets = 1,
        rarityColor = Color(0xFFB0BEC5),
        tracerColor = Color(0xFFFFE082),
        soundPitch = 1.15f,
        barrelLength = 16f,
        bodyLength = 14f,
    ),
    MP5(
        displayName = "MP5K",
        shortTag = "SMG",
        description = "Rapid-fire street sweeper for Bahay Kubo ambushes.",
        damage = 16f,
        fireRate = 10.5f,
        bulletSpeed = 1040f,
        range = 420f,
        spreadRad = 0.095f,
        magSize = 32,
        reloadSec = 1.5f,
        pellets = 1,
        rarityColor = Color(0xFF66BB6A),
        tracerColor = Color(0xFFA5D6A7),
        soundPitch = 1.35f,
        barrelLength = 22f,
        bodyLength = 18f,
    ),
    S12K(
        displayName = "S12K",
        shortTag = "SHOTGUN",
        description = "Devastating 6-pellet spread at close range.",
        damage = 15f,
        fireRate = 1.45f,
        bulletSpeed = 920f,
        range = 250f,
        spreadRad = 0.24f,
        magSize = 6,
        reloadSec = 1.9f,
        pellets = 6,
        rarityColor = Color(0xFF42A5F5),
        tracerColor = Color(0xFFFFAB40),
        soundPitch = 0.65f,
        barrelLength = 26f,
        bodyLength = 22f,
    ),
    M4A1(
        displayName = "M4A1",
        shortTag = "AR",
        description = "Balanced island workhorse with crisp accuracy.",
        damage = 25f,
        fireRate = 6.8f,
        bulletSpeed = 1280f,
        range = 620f,
        spreadRad = 0.042f,
        magSize = 30,
        reloadSec = 1.75f,
        pellets = 1,
        rarityColor = Color(0xFF42A5F5),
        tracerColor = Color(0xFFFFD54F),
        soundPitch = 1.0f,
        barrelLength = 28f,
        bodyLength = 22f,
    ),
    AK47(
        displayName = "AK-47",
        shortTag = "AR • HEAVY",
        description = "High punch per round with spicy recoil.",
        damage = 33f,
        fireRate = 5.1f,
        bulletSpeed = 1200f,
        range = 590f,
        spreadRad = 0.07f,
        magSize = 28,
        reloadSec = 1.95f,
        pellets = 1,
        rarityColor = Color(0xFFAB47BC),
        tracerColor = Color(0xFFFF8A65),
        soundPitch = 0.82f,
        barrelLength = 29f,
        bodyLength = 23f,
    ),
    AWM(
        displayName = "AWM",
        shortTag = "SNIPER",
        description = "Airdrop legend. Shatters helmets across the cove.",
        damage = 84f,
        fireRate = 0.85f,
        bulletSpeed = 1750f,
        range = 920f,
        spreadRad = 0.012f,
        magSize = 5,
        reloadSec = 2.2f,
        pellets = 1,
        rarityColor = Color(0xFFFFB300),
        tracerColor = Color(0xFF4FC3F7),
        soundPitch = 0.52f,
        barrelLength = 38f,
        bodyLength = 26f,
    ),
}

enum class LootType {
    WEAPON,
    ARMOR_LV1,
    ARMOR_LV2,
    ARMOR_LV3,
    MEDKIT,
    HALO_HALO,
    AMMO,
    GRENADE,
}

data class LootItem(
    val id: Int,
    val type: LootType,
    val x: Float,
    val y: Float,
    val weaponId: WeaponId? = null,
    val amount: Int = 1,
    val fromAirdrop: Boolean = false,
)

data class WeaponSlot(
    val weaponId: WeaponId,
    var ammoInMag: Int,
)

data class RectObstacle(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val kind: ObstacleKind,
    val tintColor: Color = Color(0xFF6E7573),
    val blocksBullets: Boolean = true,
)

enum class ObstacleKind {
    BAMBOO_WALL,
    CONCRETE_WALL,
    CONTAINER,
    WOOD_CRATE,
    JEEPNEY,
    ROCK,
}

data class FloorPatch(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val isBamboo: Boolean,
    val roofVisible: Boolean = true,
)

data class TreeProp(
    val x: Float,
    val y: Float,
    val canopyRadius: Float,
    val isPalm: Boolean,
    val seed: Float,
)

data class PoiZone(
    val name: String,
    val x: Float,
    val y: Float,
)

data class SafeZone(
    val phase: Int,
    val currentX: Float,
    val currentY: Float,
    val currentRadius: Float,
    val targetX: Float,
    val targetY: Float,
    val targetRadius: Float,
    val startX: Float,
    val startY: Float,
    val startRadius: Float,
    val isShrinking: Boolean,
    val timerSec: Float,
    val phaseDurationSec: Float,
    val dps: Float,
)

data class Airdrop(
    val id: Int,
    val x: Float,
    val y: Float,
    val altitude: Float, // 1f high -> 0f landed
    val looted: Boolean = false,
    val smokeTimer: Float = 0f,
)

data class Bullet(
    val id: Int,
    val ownerId: Int,
    val x: Float,
    val y: Float,
    val prevX: Float,
    val prevY: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val maxDist: Float,
    val traveled: Float = 0f,
    val color: Color,
    val isSniper: Boolean = false,
)

data class GrenadeProjectile(
    val id: Int,
    val ownerId: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val fuseSec: Float = 1.65f,
    val maxFuseSec: Float = 1.65f,
    val height: Float = 0f,
)

data class Particle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isRing: Boolean = false,
)

data class FloatingText(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val isCrit: Boolean = false,
)

data class GunfirePing(
    val x: Float,
    val y: Float,
    val life: Float,
    val maxLife: Float = 1.8f,
)

data class KillFeedEntry(
    val id: Int,
    val killer: String,
    val victim: String,
    val weaponName: String,
    val isPlayerInvolved: Boolean,
    val isZoneKill: Boolean,
    val life: Float = 5.5f,
)

data class Survivor(
    val id: Int,
    val name: String,
    val isPlayer: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var aimAngle: Float = 0f,
    var hp: Float = 100f,
    val maxHp: Float = 100f,
    var armor: Float = 0f,
    var maxArmor: Float = 0f,
    var armorLevel: Int = 0,
    var energy: Float = 0f, // Halo-Halo speed + passive regen boost
    var alive: Boolean = true,
    var kills: Int = 0,
    var damageDealt: Float = 0f,
    var shotsFired: Int = 0,
    var shotsHit: Int = 0,
    val slots: MutableList<WeaponSlot> = mutableListOf(WeaponSlot(WeaponId.PISTOL, WeaponId.PISTOL.magSize)),
    var activeSlotIndex: Int = 0,
    var ammoReserve: Int = 90,
    var medkits: Int = 1,
    var haloHaloCount: Int = 0,
    var grenades: Int = 1,
    var fireCooldown: Float = 0f,
    var reloadTimer: Float = 0f,
    var reloadDuration: Float = 0f,
    var healTimer: Float = 0f,
    var healDuration: Float = 0f,
    var healIsBoost: Boolean = false,
    var dashCooldown: Float = 0f,
    var dashActiveTimer: Float = 0f,
    var dashDirX: Float = 0f,
    var dashDirY: Float = 0f,
    var muzzleFlashTimer: Float = 0f,
    var hitFlashTimer: Float = 0f,
    var walkAnim: Float = 0f,
    var dustTimer: Float = 0f,
    val skin: OperatorSkin = OperatorSkin.SCOUT_OLIVE,
    // AI-specific state
    var aiThinkTimer: Float = 0f,
    var aiTargetX: Float = 1200f,
    var aiTargetY: Float = 1200f,
    var aiStrafeDir: Float = 1f,
    var aiAggroId: Int = -1,
    var aiLootTargetId: Int = -1,
    var aiHasDropped: Boolean = true,
    var aiDropDelay: Float = 0f,
) {
    val activeWeaponSlot: WeaponSlot
        get() = slots[activeSlotIndex.coerceIn(0, slots.lastIndex)]
    val activeWeapon: WeaponId
        get() = activeWeaponSlot.weaponId
}

enum class MatchPhase {
    PLANE,
    PARACHUTE,
    ACTIVE,
    VICTORY,
    ELIMINATED,
}

data class GameHudSnapshot(
    val phase: MatchPhase = MatchPhase.PLANE,
    val mode: GameMode = GameMode.SOLO,
    val aliveCount: Int = 24,
    val totalSurvivors: Int = 24,
    val playerKills: Int = 0,
    val playerHp: Float = 100f,
    val playerMaxHp: Float = 100f,
    val playerArmor: Float = 0f,
    val playerMaxArmor: Float = 0f,
    val playerArmorLevel: Int = 0,
    val playerEnergy: Float = 0f,
    val activeSlotIndex: Int = 0,
    val slot0Weapon: WeaponId = WeaponId.PISTOL,
    val slot0Ammo: Int = 12,
    val slot1Weapon: WeaponId? = null,
    val slot1Ammo: Int = 0,
    val ammoReserve: Int = 90,
    val medkits: Int = 1,
    val haloHaloCount: Int = 0,
    val grenades: Int = 1,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val isHealing: Boolean = false,
    val healProgress: Float = 0f,
    val healIsBoost: Boolean = false,
    val dashCooldownRatio: Float = 0f,
    val zonePhase: Int = 1,
    val zoneTimerSec: Int = 20,
    val zoneShrinking: Boolean = false,
    val playerOutsideZone: Boolean = false,
    val planeProgress: Float = 0f,
    val parachuteAltitude: Float = 1f,
    val nearLootLabel: String? = null,
    val nearLootId: Int = -1,
    val nearLootWeapon: WeaponId? = null,
    val nearAirdropId: Int = -1,
    val killFeed: List<KillFeedEntry> = emptyList(),
    val hitMarkerActive: Boolean = false,
    val hitMarkerCrit: Boolean = false,
    val damageVignette: Float = 0f,
    val survivalTimeSec: Int = 0,
    val finalRank: Int = 24,
    val damageDealt: Int = 0,
    val accuracyPct: Int = 0,
    val killerName: String = "",
    val currentPoi: String = "BAHAY KUBO",
    val isPaused: Boolean = false,
    val isMapExpanded: Boolean = false,
    val airdropWarningTimer: Float = 0f,
)

data class MatchRecord(
    val id: Long,
    val timestampMs: Long,
    val modeName: String,
    val rank: Int,
    val totalSurvivors: Int,
    val kills: Int,
    val damage: Int,
    val survivalSec: Int,
    val weaponUsed: String,
)

data class CareerStats(
    val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val totalKills: Int = 0,
    val totalDamage: Int = 0,
    val bestRank: Int = 0,
    val bestKillsInMatch: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val recentMatches: List<MatchRecord> = emptyList(),
)

data class GameSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoFire: Boolean = true,
    val aimAssist: Boolean = true,
    val largeControls: Boolean = false,
)
