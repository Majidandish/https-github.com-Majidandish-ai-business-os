package com.example.learning

import com.example.data.AiTelemetry
import com.example.data.MechBuild
import com.example.data.WeaponType
import kotlin.math.max

/**
 * Analytical adaptive AI challenge modifier and classifier.
 */
object AiLearningEngine {

    data class ProfileAnalysis(
        val playstyle: String = "PENDING CLASSIFICATION",
        val aggressionScore: Int = 50,  // 0 to 100
        val mobilityScore: Int = 50,    // 0 to 100
        val defenseScore: Int = 50,     // 0 to 100
        val tacticalComplexity: Float = 1.0f,
        val recommendedChallenge: String = "STANDARD TRIAL",
        val behaviorSummary: String = "Awaiting initial tactical simulations."
    )

    /**
     * Translates local telemetry logs into direct player profiles.
     */
    fun analyzeTelemetry(logs: List<AiTelemetry>, currentBuild: MechBuild): ProfileAnalysis {
        if (logs.isEmpty()) {
            // Deduce profile from current equipment configuration
            val mobility = if (currentBuild.legType.speedMultiplier > 1.2f) 80 else 40
            val defense = if (currentBuild.coreType.shieldRegenBonus > 1.4f) 85 else 45
            val firepower = if (currentBuild.leftWeapon.baseDamage > 50f || currentBuild.rightWeapon.baseDamage > 50f) 80 else 50

            val (playstyle, description) = matchCharacteristics(mobility, defense, firepower)
            return ProfileAnalysis(
                playstyle = playstyle,
                aggressionScore = firepower,
                mobilityScore = mobility,
                defenseScore = defense,
                tacticalComplexity = 1.0f,
                recommendedChallenge = "FIRST CONTACT",
                behaviorSummary = description
            )
        }

        // Aggregate telemetry points
        var shotsFired = 0
        var dashes = 0
        var healthLoss = 0f
        var shieldBreaks = 0
        val favoriteWeapons = mutableMapOf<String, Int>()

        for (log in logs) {
            shotsFired += log.totalShotsFired
            dashes += log.totalDashesTriggered
            healthLoss += log.healthLost
            shieldBreaks += log.shieldBreakCount
            favoriteWeapons[log.weaponSelectedId] = (favoriteWeapons[log.weaponSelectedId] ?: 0) + 1
        }

        val logCount = logs.size.toFloat()
        val avgShots = shotsFired / logCount
        val avgDashes = dashes / logCount
        val avgHealthLoss = healthLoss / logCount
        val avgShieldBreaks = shieldBreaks / logCount

        // Compute scores
        // High shots & high health loss implies aggressive, close-quarters combat
        val rawAggression = (avgShots * 0.4f + avgHealthLoss * 0.8f).coerceIn(10f, 100f)
        // High dashes and lightweight leg boosts implies mobility focus
        val rawMobility = (avgDashes * 12f + currentBuild.legType.speedMultiplier * 20f).coerceIn(10f, 100f)
        // Shield breaks vs shield regen boosts defines defensive stance
        val rawDefense = (100f - (avgShieldBreaks * 15f) + currentBuild.overallShieldRegen * 15f).coerceIn(10f, 100f)

        val aggression = rawAggression.toInt()
        val mobility = rawMobility.toInt()
        val defense = rawDefense.toInt()

        val (playstyle, description) = matchCharacteristics(mobility, defense, aggression)

        // Calculate a custom adaptive challenge modifier for the level
        val difficultyModifier = (1.0f + (aggression / 100f) * 0.3f - (defense / 100f) * 0.1f + (mobility / 100f) * 0.15f)
            .coerceIn(0.8f, 2.2f)

        val challengeLevel = when {
            difficultyModifier > 1.6f -> "APEX TERMINUS (CRITICAL CHIPS)"
            difficultyModifier > 1.3f -> "CYBER ASSAULT (ADVANCED)"
            difficultyModifier > 0.9f -> "TACTICAL RESPONSE (BALANCED)"
            else -> "SAFE PROTOCOL (EASY)"
        }

        return ProfileAnalysis(
            playstyle = playstyle,
            aggressionScore = aggression,
            mobilityScore = mobility,
            defenseScore = defense,
            tacticalComplexity = difficultyModifier,
            recommendedChallenge = challengeLevel,
            behaviorSummary = description
        )
    }

    private fun matchCharacteristics(mobility: Int, defense: Int, firepower: Int): Pair<String, String> {
        return when {
            mobility > 70 && firepower > 65 -> {
                "AGILE INTERCEPTOR" to "Favors high speed dashes, heavy thruster adjustments, and devastating weapon bursts. Keeps moving to bypass enemy artillery targets."
            }
            firepower > 75 && defense > 65 -> {
                "FORTRESS juggernaut" to "Stands firm to deliver extreme tactical payloads. Absorbs heavy incoming hits with fortified shielding while firing slow, massive caliber shells."
            }
            mobility > 70 && defense > 70 -> {
                "STEALTH RACER" to "Exquisite evasive maneuvering combined with dense defensive protocols. Excels in long kiting matches, leaving minimal direct heat signatures."
            }
            firepower > 75 -> {
                "COSMIC STORM-SLAYER" to "Unleashes unrestrained damage output. Fulfills high-risk structural strikes with zero concern for shield integrity."
            }
            mobility > 75 -> {
                "WIND-WALKER BLADE" to "Fast kinetic dashes dominate the navigation logs. Relying heavily on tactical timing and kiting maneuvers."
            }
            defense > 75 -> {
                "NANO-AEGIS SENTINEL" to "Prefers maximum containment zones, passive kinetic shield regeneration, and deep defense buffers."
            }
            else -> {
                "BALANCED CRUSADER" to "Displays adaptive structural versatility, shifting seamlessly between standard kiting maneuvers and direct kinetic assaults."
            }
        }
    }

    /**
     * Determines which enemy templates to spawn next based on classified player strengths
     */
    fun determineAdaptiveWeights(playstyle: String): Map<String, Float> {
        return when (playstyle) {
            "AGILE INTERCEPTOR" -> mapOf(
                "DRONE" to 0.40f,   // High-speed air drones to counter kiting
                "TANK" to 0.40f,    // Sturdy tanks that can survive rapid fire bursts
                "SPIDER" to 0.20f   // Slow crawler units
            )
            "FORTRESS juggernaut" -> mapOf(
                "DRONE" to 0.20f,
                "TANK" to 0.20f,
                "SPIDER" to 0.60f   // Slow area-denial crawler lasers to force movements
            )
            "STEALTH RACER" -> mapOf(
                "DRONE" to 0.50f,   // Tracking flyers
                "TANK" to 0.30f,
                "SPIDER" to 0.20f
            )
            "COSMIC STORM-SLAYER" -> mapOf(
                "DRONE" to 0.20f,
                "TANK" to 0.50f,    // Very heavily armored targets to absorb bursts
                "SPIDER" to 0.30f
            )
            else -> mapOf(
                "DRONE" to 0.33f,
                "TANK" to 0.33f,
                "SPIDER" to 0.34f
            )
        }
    }
}
