package com.example.sandbox

import com.example.data.*

/**
 * Validates custom sandbox robot builds for regulatory mechanical limits,
 * reactor power bounds, and tactical synergy calculations before spawning into play.
 */
object ModularRobotValidationEngine {

    sealed class RobotValidationResult {
        data class Success(val message: String, val synergyBonusText: String? = null) : RobotValidationResult()
        data class Warning(val field: String, val message: String) : RobotValidationResult()
        data class Error(val field: String, val message: String) : RobotValidationResult()
    }

    data class ValidationPack(
        val isValid: Boolean,
        val results: List<RobotValidationResult>,
        val synergyDamageBonus: Float = 1.0f,
        val synergySpeedBonus: Float = 1.0f
    )

    fun validateModularBuild(build: ModularMechBuild): ValidationPack {
        val results = mutableListOf<RobotValidationResult>()
        var synergyDamage = 1.0f
        var synergySpeed = 1.0f
        var synergyText: String? = null

        // 1. Core / Power limits check
        // Railguns and Orbs take extreme power. Let's see if player has too many heavy weapons.
        val heavyWeaponsCount = listOf(build.leftWeapon, build.rightWeapon).count { 
            it == WeaponType.RAILGUN || it == WeaponType.PLASMA || it == WeaponType.MISSILE 
        }

        if (heavyWeaponsCount == 2 && build.coreType == CoreType.OVERCHARGE) {
            results.add(
                RobotValidationResult.Warning(
                    "Reactor Load",
                    "Dual high-yield armaments coupled with OVERCHARGE Core may cause rapid heat-venting lockouts."
                )
            )
        }

        // 2. Leg Carrying Capacity and Mechanics match
        val armorType = build.armorPlating
        if (build.legType == LegType.HOVER && armorType == ArmorPlatingType.PLATED_OBSIDIAN) {
            results.add(
                RobotValidationResult.Error(
                    "Weight Limit",
                    "Spectre Plasma Jets cannot support Plated Obsidian. Excessive hull ballast prevents takeoff."
                )
            )
        } else if (build.legType == LegType.HOVER && heavyWeaponsCount == 2) {
            results.add(
                RobotValidationResult.Warning(
                    "Stability",
                    "Dual heavy weapons on Hover modules lowers flight stabilizer controls. High recoil kickback."
                )
            )
            synergySpeed *= 0.85f
        }

        // 3. Armor and AI behavioral profile synergies
        if (build.aiBehaviorChip == AIBehaviorChip.RAIDER && armorType == ArmorPlatingType.GRAPHENE_COMPOSITE) {
            // High speed assault bonus
            synergySpeed *= 1.15f
            synergyText = "STRIKER PROTOCOL: Raider Logic + Graphene Frame awards +15% Speed bonus!"
        }

        if (build.aiBehaviorChip == AIBehaviorChip.STATIONARY_TURRET && armorType == ArmorPlatingType.PLATED_OBSIDIAN) {
            // Ultimate tank synergy
            synergyDamage *= 1.20f
            synergyText = "IRON FORTRESS: Stationary Turret + Obsidian Plating awards +20% Firepower density!"
        }

        // 4. Weapon Synergies
        if (build.leftWeapon == WeaponType.LASER && build.rightWeapon == WeaponType.LASER) {
            // Double Continuous beam synergy
            synergyDamage *= 1.15f
            synergyText = "SYNCHRONIZED PHASERS: Dual Lasers award +15% cutting amplification!"
        } else if (build.leftWeapon == WeaponType.RAILGUN && build.rightWeapon == WeaponType.RAILGUN) {
            // Double solid kinetic blast
            synergyDamage *= 1.25f
            results.add(
                RobotValidationResult.Warning(
                    "Mega Rebound",
                    "Dual Railguns cause massive kinetic recoil. Re-calibration recommended."
                )
            )
        }

        // Check if build is completely viable to spawn
        val hasErrors = results.any { it is RobotValidationResult.Error }

        if (!hasErrors) {
            results.add(0, RobotValidationResult.Success("Assembly compliant. Ready for deployment.", synergyText))
        }

        return ValidationPack(
            isValid = !hasErrors,
            results = results,
            synergyDamageBonus = synergyDamage,
            synergySpeedBonus = synergySpeed
        )
    }
}
