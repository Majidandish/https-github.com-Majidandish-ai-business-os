package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Supported Weapon Types for Core Modules in MECH//CORE: ASCENSION
 */
enum class WeaponType(
    val id: String,
    val displayName: String,
    val baseDamage: Float,
    val baseFireDelayMs: Long,
    val bulletSpeed: Float,
    val heatPerShot: Float,
    val hexColor: String,
    val iconChar: String,
    val description: String
) {
    MINIGUN("minigun", "Gatling-IX Minigun", 12f, 90L, 16f, 4f, "#00FF66", "▤", "Extreme high rate of fire, subject to thermal overheating limits."),
    LASER("laser", "Vapor-Z Laser Ray", 6f, 30L, 25f, 2f, "#00FFFF", "⚡", "Generates continuous cutting ray at extreme speeds."),
    PLASMA("plasma", "Stardust Plasma Cannons", 35f, 450L, 9f, 15f, "#FF00FF", "◉", "Fires dynamic heavy splash energetic plasma orbs."),
    MISSILE("missile", "Spectre-IV Micro Missiles", 60f, 900L, 7f, 25f, "#FF3300", "▲", "Fires homing smart-navigation micro missiles."),
    RAILGUN("railgun", "Hyperion-V Charged Railgun", 110f, 1500L, 30f, 50f, "#FFFF00", "➤", "Launches extreme-velocity solid penetrator rounds.")
}

/**
 * Chassis / Movement Modes
 */
enum class LegType(
    val id: String,
    val displayName: String,
    val speedMultiplier: Float,
    val weight: Int,
    val dodgeDistanceMultiplier: Float,
    val designName: String
) {
    BIPEDAL("bipedal", "Titan-V Bipedal Gears", 1.0f, 40, 1.0f, "Orthogonal Hydraulic Legs"),
    TREADS("treads", "Crawler-X Heavy Treads", 0.75f, 85, 0.4f, "All-Terrain Magnetic Tracks"),
    HOVER("hover", "Spectre Plasma Jets", 1.35f, 30, 1.8f, "Magnetic Hover Induction")
}

/**
 * Power Core CPU Chips
 */
enum class CoreType(
    val id: String,
    val displayName: String,
    val shieldRegenBonus: Float,
    val energyCapacityBonus: Int,
    val damageMultiplier: Float,
    val specialization: String
) {
    SHIELD_BOOST("shield_boost", "Aegis Nano-Regenerator", 1.8f, 100, 1.0f, "Defense-Oriented Core Protection"),
    FOCUS_MATRIX("focus_matrix", "Cybernetic Neural Focus CPU", 1.0f, 150, 1.25f, "Precision Targeting & Tactical Analysis"),
    OVERCHARGE("overcharge", "Cosmic Core Overcharger", 0.8f, 80, 1.5f, "Raw Firepower & Thermal Overload Capacity")
}

/**
 * Represents the current active configuration of the player's Modular Mech
 */
@Entity(tableName = "mech_build")
data class MechBuild(
    @PrimaryKey val id: Int = 1, // Single active build
    val leftWeapon: WeaponType = WeaponType.MINIGUN,
    val rightWeapon: WeaponType = WeaponType.PLASMA,
    val legType: LegType = LegType.BIPEDAL,
    val coreType: CoreType = CoreType.SHIELD_BOOST,
    val primaryColorHex: String = "#00FF66", // Neon Green
    val secondaryColorHex: String = "#1A1A24", // Cosmic Obsidian
    val engineCoreLevel: Int = 1,
    val weaponsGradeLevel: Int = 1,
    val chassisArmorLevel: Int = 1
) {
    // Dynamically computed stats
    val totalWeight: Int get() = 100 + legType.weight
    val maxShield: Float get() = 100f + (coreType.energyCapacityBonus * 0.5f) + (chassisArmorLevel * 20f)
    val maxArmor: Float get() = 120f + (legType.weight * 1.5f) + (chassisArmorLevel * 30f)
    val movementSpeed: Float get() = 6.5f * legType.speedMultiplier * (1f + (chassisArmorLevel * 0.05f))
    val overallShieldRegen: Float get() = 1.2f * coreType.shieldRegenBonus
    val damageCoefficient: Float get() = coreType.damageMultiplier * (1f + (weaponsGradeLevel * 0.08f))
}

/**
 * Sandbox Modifying Configuration
 */
@Entity(tableName = "sandbox_config")
data class SandboxConfig(
    @PrimaryKey val id: Int = 1,
    val customGravity: Float = 0.4f,        // Dynamic gravitational index
    val customBaseDamage: Float = 25f,      // Global damage multiplier
    val customEnemyRate: Float = 1.0f,      // Enemy spawn frequency scalar
    val customPlayerSpeed: Float = 7f,      // Custom player base speed
    val customEnemySpeed: Float = 4f,      // Enemy movement velocity
    val endlessLevelIndex: Int = 1,         // Starting combat complexity
    val collisionSparks: Boolean = true     // Advanced graphics settings
)

/**
 * Local Battle Pass & Progression File
 */
@Entity(tableName = "player_progress")
data class PlayerProgress(
    @PrimaryKey val id: Int = 1,
    val credits: Int = 500,
    val currentLevel: Int = 1,
    val experiencePoints: Int = 0,
    val highCombatScore: Int = 0,
    val simulationTimerMs: Long = 0,
    val totalEnemiesDefeated: Int = 0,
    val battlePassTier: Int = 1,
    val battlePassXp: Int = 0,
    val unlockedWeaponsCsv: String = "minigun,plasma",
    val unlockedLegsCsv: String = "bipedal",
    val unlockedCoresCsv: String = "shield_boost"
) {
    val nextLevelXpRequired: Int get() = currentLevel * 1000
    val nextTierXpRequired: Int get() = 500

    fun isWeaponUnlocked(type: WeaponType): Boolean {
        return unlockedWeaponsCsv.split(",").contains(type.id)
    }

    fun isLegUnlocked(type: LegType): Boolean {
        return unlockedLegsCsv.split(",").contains(type.id)
    }

    fun isCoreUnlocked(type: CoreType): Boolean {
        return unlockedCoresCsv.split(",").contains(type.id)
    }
}

/**
 * AI Local Telemetry Logs for Behavior Tracking
 */
@Entity(tableName = "ai_telemetry")
data class AiTelemetry(
    @PrimaryKey(autoGenerate = true) val entryId: Int = 0,
    val weaponSelectedId: String,
    val totalShotsFired: Int,
    val totalDashesTriggered: Int,
    val healthLost: Float,
    val shieldBreakCount: Int,
    val playstyleClassified: String, // "AGGRESSIVE", "KITER", "SNIPER", "STATIONARY"
    val timestamp: Long = System.currentTimeMillis()
)
