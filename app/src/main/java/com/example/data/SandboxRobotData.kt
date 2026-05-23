package com.example.data

import android.content.Context
import android.util.Log
import java.io.File

/**
 * Custom Armor Plating choices in the Sandbox Workshop
 */
enum class ArmorPlatingType(
    val id: String,
    val displayName: String,
    val hpBonus: Float,
    val shieldBonus: Float,
    val speedModifier: Float,
    val description: String
) {
    GRAPHENE_COMPOSITE("graphene", "Graphene Nano-Mesh", 40f, 25f, 1.25f, "Ultra-light composite. Maximizes pilot sprint speed and energy agility."),
    TITANIUM_ALLOY("titanium", "Titanium Reactive Layer", 90f, 60f, 1.0f, "Standard military grade. Provides balanced protection with normal inertia."),
    PLATED_OBSIDIAN("plated_obsidian", "Reinforced Plated Obsidian", 180f, 110f, 0.70f, "Super-heavy high-density shielding. Slow but nearly unbreakable.")
}

/**
 * Custom AI Logic CPU modules choice
 */
enum class AIBehaviorChip(
    val id: String,
    val displayName: String,
    val focusCoefficient: Float,
    val strategyText: String,
    val description: String
) {
    RAIDER("raider", "Raider Aggression Chip", 1.3f, "CLOSE RANGE STRIKE", "Forces the Mech to aggressively close distance and maintain non-stop barrage."),
    DEFENDER("defender", "Aegis Guard Protocol CPU", 0.95f, "MID RANGE DEFENSIVE KITE", "Senses incoming projectiles, schedules proactive side-dashing maneuvers."),
    SHADOW_SNIPER("shadow_sniper", "Sniper Precision Matrix", 1.2f, "STATIONARY SNIPE FOCUS", "Maintains dynamic maximum distance while discharging high-integrity single payloads."),
    STATIONARY_TURRET("stationary_turret", "Inertial Fortress Logic", 1.5f, "IMMOBILE AUTO-FIRE", "Locks position. Expands projectile damage and thermal cooling rates by 50%.")
}

/**
 * High-precision modular design data specification.
 */
data class ModularMechBuild(
    val filenameId: String,
    val buildName: String = "SABRE-V",
    val coreType: CoreType = CoreType.SHIELD_BOOST,
    val legType: LegType = LegType.BIPEDAL,
    val leftWeapon: WeaponType = WeaponType.MINIGUN,
    val rightWeapon: WeaponType = WeaponType.PLASMA,
    val armorPlating: ArmorPlatingType = ArmorPlatingType.TITANIUM_ALLOY,
    val aiBehaviorChip: AIBehaviorChip = AIBehaviorChip.DEFENDER,
    val primaryColorHex: String = "#22D3EE", // Cyber Cyan
    val secondaryColorHex: String = "#111418", // Dark Slate
    val lastSavedTimestamp: Long = System.currentTimeMillis()
) {
    // Dynamic physics performance attributes
    val calculatedMaxHp: Float
        get() = 120f + (legType.weight * 1.4f) + armorPlating.hpBonus

    val calculatedMaxShield: Float
        get() = 100f + (coreType.energyCapacityBonus * 0.5f) + armorPlating.shieldBonus

    val calculatedSpeed: Float
        get() = 6.0f * legType.speedMultiplier * armorPlating.speedModifier

    val calculatedDamageMultiplier: Float
        get() = coreType.damageMultiplier * if (aiBehaviorChip == AIBehaviorChip.STATIONARY_TURRET) 1.5f else 1.0f

    val calculatedWeightTons: Int
        get() = 100 + legType.weight + (armorPlating.hpBonus * 0.4f).toInt()

    val calculatedShieldRegen: Float
        get() = 1.3f * coreType.shieldRegenBonus
}

/**
 * Offline secure local file storage manager.
 * Serializes ModularMechBuild objects safely without external parser crash hazards.
 */
object SandboxSaveSystem {
    private const val DIRECRORY_NAME = "sandbox_mechs"
    private const val TAG = "SandboxSaveSystem"

    private fun getStorageDir(context: Context): File {
        val dir = File(context.filesDir, DIRECRORY_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Sourced manually to avoid any reflection/obfuscation crash at runtime.
     */
    fun serializeBuild(build: ModularMechBuild): String {
        return """
            {
              "filenameId": "${build.filenameId}",
              "buildName": "${build.buildName.replace("\"", "\\\"")}",
              "coreType": "${build.coreType.name}",
              "legType": "${build.legType.name}",
              "leftWeapon": "${build.leftWeapon.name}",
              "rightWeapon": "${build.rightWeapon.name}",
              "armorPlating": "${build.armorPlating.name}",
              "aiBehaviorChip": "${build.aiBehaviorChip.name}",
              "primaryColorHex": "${build.primaryColorHex}",
              "secondaryColorHex": "${build.secondaryColorHex}",
              "lastSavedTimestamp": ${build.lastSavedTimestamp}
            }
        """.trimIndent()
    }

    fun deserializeBuild(jsonString: String): ModularMechBuild? {
        try {
            val cleanJson = jsonString.trim().replace("\n", "").replace("\r", "")
            
            fun extractField(field: String): String {
                val index = cleanJson.indexOf("\"$field\"")
                if (index == -1) return ""
                val start = cleanJson.indexOf(":", index) + 1
                val firstQuote = cleanJson.indexOf("\"", start)
                if (firstQuote == -1 || firstQuote > cleanJson.indexOf(",", index) && cleanJson.indexOf(",", index) != -1) {
                    // Number fallback
                    val comma = cleanJson.indexOf(",", start)
                    val bracket = cleanJson.indexOf("}", start)
                    val endIdx = when {
                        comma != -1 && bracket != -1 -> Math.min(comma, bracket)
                        comma != -1 -> comma
                        else -> bracket
                    }
                    return cleanJson.substring(start, endIdx).trim().replace("\"", "")
                }
                val secondQuote = cleanJson.indexOf("\"", firstQuote + 1)
                return cleanJson.substring(firstQuote + 1, secondQuote)
            }

            val filenameId = extractField("filenameId")
            val buildName = extractField("buildName").ifEmpty { "SABRE-V" }
            
            val coreStr = extractField("coreType")
            val legStr = extractField("legType")
            val leftWeaponStr = extractField("leftWeapon")
            val rightWeaponStr = extractField("rightWeapon")
            val armorStr = extractField("armorPlating")
            val aiChipStr = extractField("aiBehaviorChip")
            val primaryColorHex = extractField("primaryColorHex").ifEmpty { "#22D3EE" }
            val secondaryColorHex = extractField("secondaryColorHex").ifEmpty { "#111418" }

            val core = try { CoreType.valueOf(coreStr) } catch(_: Exception) { CoreType.SHIELD_BOOST }
            val leg = try { LegType.valueOf(legStr) } catch(_: Exception) { LegType.BIPEDAL }
            val leftW = try { WeaponType.valueOf(leftWeaponStr) } catch(_: Exception) { WeaponType.MINIGUN }
            val rightW = try { WeaponType.valueOf(rightWeaponStr) } catch(_: Exception) { WeaponType.PLASMA }
            val armor = try { ArmorPlatingType.valueOf(armorStr) } catch(_: Exception) { ArmorPlatingType.TITANIUM_ALLOY }
            val aiChip = try { AIBehaviorChip.valueOf(aiChipStr) } catch(_: Exception) { AIBehaviorChip.DEFENDER }

            return ModularMechBuild(
                filenameId = filenameId,
                buildName = buildName,
                coreType = core,
                legType = leg,
                leftWeapon = leftW,
                rightWeapon = rightW,
                armorPlating = armor,
                aiBehaviorChip = aiChip,
                primaryColorHex = primaryColorHex,
                secondaryColorHex = secondaryColorHex
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error deserializing design: ", e)
            return null
        }
    }

    /**
     * Saves specified custom robot built locally.
     */
    fun saveBuild(context: Context, build: ModularMechBuild): Boolean {
        return try {
            val dir = getStorageDir(context)
            val file = File(dir, "${build.filenameId}.json")
            val json = serializeBuild(build)
            file.writeText(json)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed writing design to file system", e)
            false
        }
    }

    /**
     * Loads saved mechs list.
     */
    fun loadAllSavedBuilds(context: Context): List<ModularMechBuild> {
        val list = mutableListOf<ModularMechBuild>()
        val dir = getStorageDir(context)
        val files = dir.listFiles { _, name -> name.endsWith(".json") } ?: emptyArray()
        
        for (file in files) {
            try {
                val json = file.readText()
                val parsed = deserializeBuild(json)
                if (parsed != null) {
                    list.add(parsed)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed reading build from file: ${file.name}", e)
            }
        }

        // Sort by timestamp
        list.sortByDescending { it.lastSavedTimestamp }

        // If list is completely empty, initialize default presets
        if (list.isEmpty()) {
            val preset1 = ModularMechBuild(
                filenameId = "preset_hyperion",
                buildName = "HYPERION-ALPHA",
                coreType = CoreType.OVERCHARGE,
                legType = LegType.HOVER,
                leftWeapon = WeaponType.RAILGUN,
                rightWeapon = WeaponType.RAILGUN,
                armorPlating = ArmorPlatingType.GRAPHENE_COMPOSITE,
                aiBehaviorChip = AIBehaviorChip.SHADOW_SNIPER
            )
            val preset2 = ModularMechBuild(
                filenameId = "preset_colossus",
                buildName = "COLOSSUS-TANK-Z",
                coreType = CoreType.SHIELD_BOOST,
                legType = LegType.TREADS,
                leftWeapon = WeaponType.MISSILE,
                rightWeapon = WeaponType.PLASMA,
                armorPlating = ArmorPlatingType.PLATED_OBSIDIAN,
                aiBehaviorChip = AIBehaviorChip.STATIONARY_TURRET
            )
            saveBuild(context, preset1)
            saveBuild(context, preset2)
            list.add(preset1)
            list.add(preset2)
        }

        return list
    }

    /**
     * Deletes a custom design file.
     */
    fun deleteBuild(context: Context, filenameId: String): Boolean {
        return try {
            val file = File(getStorageDir(context), "$filenameId.json")
            if (file.exists()) {
                file.delete()
            } else true
        } catch (e: Exception) {
            false
        }
    }
}
