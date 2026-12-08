package com.example.data

enum class ReloadStyle {
    PISTOL_SLIDE,
    RIFLE_MAG,
    SHOTGUN_PUMP,
    SMG_QUICK_MAG,
    SNIPER_BOLT_MAG
}

enum class WeaponType(
    val id: String,
    val displayName: String,
    val category: String,
    val damage: Int,
    val bossHeadshotDamage: Int,
    val fireIntervalMs: Long,
    val magSize: Int,
    val reserveMax: Int,
    val reloadDurationMs: Long,
    val baseSpread: Float,
    val pelletCount: Int,
    val isAutomatic: Boolean,
    val adsFov: Float,
    val rangeMeters: Float,
    val unlockLevel: Int,
    val creditUnlockCost: Int,
    val reloadStyle: ReloadStyle,
    val description: String
) {
    PISTOL(
        id = "pistol",
        displayName = "M9 TACTICAL",
        category = "SIDEARM",
        damage = 45,
        bossHeadshotDamage = 85,
        fireIntervalMs = 210L,
        magSize = 12,
        reserveMax = 84,
        reloadDurationMs = 1250L,
        baseSpread = 0.008f,
        pelletCount = 1,
        isAutomatic = false,
        adsFov = 54f,
        rangeMeters = 130f,
        unlockLevel = 1,
        creditUnlockCost = 0,
        reloadStyle = ReloadStyle.PISTOL_SLIDE,
        description = "Precision 9mm sidearm with rapid slide-rack reload and crisp ADS handling."
    ),
    ASSAULT_RIFLE(
        id = "assault_rifle",
        displayName = "VX-47 CARBINE",
        category = "ASSAULT RIFLE",
        damage = 55,
        bossHeadshotDamage = 110,
        fireIntervalMs = 115L,
        magSize = 30,
        reserveMax = 180,
        reloadDurationMs = 1850L,
        baseSpread = 0.013f,
        pelletCount = 1,
        isAutomatic = true,
        adsFov = 44f,
        rangeMeters = 190f,
        unlockLevel = 1,
        creditUnlockCost = 0,
        reloadStyle = ReloadStyle.RIFLE_MAG,
        description = "Balanced full-auto urban carbine built for sustained street-to-rooftop headshots."
    ),
    SHOTGUN(
        id = "shotgun",
        displayName = "M12 BREACHER",
        category = "SHOTGUN",
        damage = 38,
        bossHeadshotDamage = 48,
        fireIntervalMs = 760L,
        magSize = 8,
        reserveMax = 48,
        reloadDurationMs = 2100L,
        baseSpread = 0.052f,
        pelletCount = 8,
        isAutomatic = false,
        adsFov = 56f,
        rangeMeters = 65f,
        unlockLevel = 2,
        creditUnlockCost = 250,
        reloadStyle = ReloadStyle.SHOTGUN_PUMP,
        description = "Close-quarters 12-gauge breacher firing 8 lethal tungsten pellets per pump."
    ),
    SMG(
        id = "smg",
        displayName = "K7 SPECTRE SMG",
        category = "SUBMACHINE GUN",
        damage = 36,
        bossHeadshotDamage = 75,
        fireIntervalMs = 78L,
        magSize = 40,
        reserveMax = 240,
        reloadDurationMs = 1550L,
        baseSpread = 0.019f,
        pelletCount = 1,
        isAutomatic = true,
        adsFov = 48f,
        rangeMeters = 120f,
        unlockLevel = 3,
        creditUnlockCost = 450,
        reloadStyle = ReloadStyle.SMG_QUICK_MAG,
        description = "High-RPM compact SMG for aggressive alley flanking and rapid target sweeps."
    ),
    SNIPER_RIFLE(
        id = "sniper_rifle",
        displayName = "AW-90 LONGSHOT",
        category = "SNIPER RIFLE",
        damage = 220,
        bossHeadshotDamage = 360,
        fireIntervalMs = 1150L,
        magSize = 5,
        reserveMax = 35,
        reloadDurationMs = 2400L,
        baseSpread = 0.0015f,
        pelletCount = 1,
        isAutomatic = false,
        adsFov = 22f,
        rangeMeters = 420f,
        unlockLevel = 4,
        creditUnlockCost = 700,
        reloadStyle = ReloadStyle.SNIPER_BOLT_MAG,
        description = "Long-range bolt-action rifle with 3.2x tactical scope and massive boss headshot damage."
    );

    companion object {
        fun fromId(id: String?): WeaponType =
            entries.firstOrNull { it.id == id } ?: ASSAULT_RIFLE
    }
}

enum class GraphicsQuality(
    val label: String,
    val drawDistance: Float,
    val renderShadows: Boolean,
    val propDensity: Int,
    val maxParticles: Int
) {
    LOW("LOW", 135f, false, 1, 24),
    MEDIUM("MEDIUM", 190f, true, 2, 48),
    HIGH("HIGH", 260f, true, 3, 80),
    ULTRA("ULTRA", 360f, true, 4, 120);

    companion object {
        fun fromName(name: String?): GraphicsQuality =
            entries.firstOrNull { it.name == name } ?: HIGH
    }
}

enum class EnvironmentTime(val label: String) {
    DAY("DAYLIGHT"),
    NIGHT("NIGHT OPS");

    companion object {
        fun fromName(name: String?): EnvironmentTime =
            entries.firstOrNull { it.name == name } ?: DAY
    }
}

data class GameSettings(
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val sensitivity: Float = 1.0f,
    val soundVolume: Float = 0.85f,
    val environmentTime: EnvironmentTime = EnvironmentTime.DAY,
    val invertY: Boolean = false
)

data class PlayerProgress(
    val highestUnlockedLevel: Int = 1,
    val selectedLevel: Int = 1,
    val credits: Int = 0,
    val totalKills: Int = 0,
    val totalHeadshots: Int = 0,
    val unlockedWeaponIds: Set<String> = setOf(WeaponType.PISTOL.id, WeaponType.ASSAULT_RIFLE.id),
    val slot1WeaponId: String = WeaponType.ASSAULT_RIFLE.id,
    val slot2WeaponId: String = WeaponType.PISTOL.id
) {
    val slot1Weapon: WeaponType get() = WeaponType.fromId(slot1WeaponId)
    val slot2Weapon: WeaponType get() = WeaponType.fromId(slot2WeaponId)
}

fun isBossLevel(level: Int): Boolean = level >= 3 && level % 3 == 0

fun enemyCountForLevel(level: Int): Int {
    if (isBossLevel(level)) {
        // Boss plus optional tactical escorts on higher boss tiers
        val bossTier = level / 3
        return 1 + (bossTier - 1).coerceAtMost(3)
    }
    return level.coerceAtLeast(1)
}
