package com.example.sandbox

import com.example.data.SandboxConfig

/**
 * Validates sandbox specifications input in real-time, delivering strict safety assertions.
 */
object SandboxValidationEngine {

    sealed class ValidationResult {
        object Success : ValidationResult()
        data class Error(val fieldName: String, val message: String) : ValidationResult()
        data class Warning(val fieldName: String, val message: String) : ValidationResult()
    }

    /**
     * Inspects proposed sandbox values and provides error messages or safe fallbacks.
     */
    fun validateConfig(
        gravityStr: String,
        baseDamageStr: String,
        spawnRateStr: String,
        playerSpeedStr: String,
        enemySpeedStr: String
    ): Pair<SandboxConfig?, List<ValidationResult>> {
        val results = mutableListOf<ValidationResult>()

        val gravity = gravityStr.toFloatOrNull() ?: -1f
        val baseDamage = baseDamageStr.toFloatOrNull() ?: -1f
        val spawnRate = spawnRateStr.toFloatOrNull() ?: -1f
        val playerSpeed = playerSpeedStr.toFloatOrNull() ?: -1f
        val enemySpeed = enemySpeedStr.toFloatOrNull() ?: -1f

        // Validate Gravity
        when {
            gravity <= 0f -> {
                results.add(ValidationResult.Error("Gravity", "Gravity index must be positive. Static floating environments break physics."))
            }
            gravity < 0.1f -> {
                results.add(ValidationResult.Warning("Gravity", "Low Gravity detected (< 0.1). Mechs will glide endlessly in the atmosphere."))
            }
            gravity > 2.5f -> {
                results.add(ValidationResult.Error("Gravity", "Extreme Gravity (> 2.5). Superconductive chassis weight will prevent thruster ascension."))
            }
            else -> results.add(ValidationResult.Success)
        }

        // Validate Base Damage
        when {
            baseDamage < 1f -> {
                results.add(ValidationResult.Error("Base Damage", "Base damage must be at least 1. Zero-point energy weapons are clinically ineffective."))
            }
            baseDamage > 1000f -> {
                results.add(ValidationResult.Error("Base Damage", "Maximum safe threshold is 1000. Weapon overcharge values exceed reactor specs."))
            }
            baseDamage > 400f -> {
                results.add(ValidationResult.Warning("Base Damage", "Critical Overpower warning (> 400). Enemy units will likely vaporize in a single tic."))
            }
            else -> results.add(ValidationResult.Success)
        }

        // Validate Enemy Spawn Rate
        when {
            spawnRate < 0.1f -> {
                results.add(ValidationResult.Error("Spawn Rate", "Spawn rate must be at least 0.1. A completely empty grid represents null training."))
            }
            spawnRate > 5.0f -> {
                results.add(ValidationResult.Error("Spawn Rate", "Rate exceeds 5.0. Threat ratios of this density trigger memory buffers overflows."))
            }
            spawnRate > 2.5f -> {
                results.add(ValidationResult.Warning("Spawn Rate", "Heavy Threat warning (> 2.5). Continuous enemy kiting needed for survival."))
            }
            else -> results.add(ValidationResult.Success)
        }

        // Validate Player Speed
        when {
            playerSpeed < 2.0f -> {
                results.add(ValidationResult.Error("Player Speed", "Player velocity must be >= 2.0. Unresponsive chassis represent inert scrap metal."))
            }
            playerSpeed > 25.0f -> {
                results.add(ValidationResult.Error("Player Speed", "Velocity caps at 25.0. Extreme speed triggers position micro-warps outside arena fences."))
            }
            playerSpeed > 15.0f -> {
                results.add(ValidationResult.Warning("Player Speed", "High-Velocity Warning (> 15.0). Evasive responses require rapid camera compensation."))
            }
            else -> results.add(ValidationResult.Success)
        }

        // Validate Enemy Speed
        when {
            enemySpeed < 1.0f -> {
                results.add(ValidationResult.Error("Enemy Speed", "Enemy speed must be >= 1.0. Stationary practice drones are deactivated in this simulation."))
            }
            enemySpeed > 15.0f -> {
                results.add(ValidationResult.Error("Enemy Speed", "Enemy speed caps at 15.0. Opponent units exceed visual lock velocity."))
            }
            enemySpeed > playerSpeed -> {
                results.add(ValidationResult.Warning("Enemy Speed", "Hostile Units speed is faster than Player Mech speed. Kiting runs become mandatory."))
            }
            else -> results.add(ValidationResult.Success)
        }

        val hasError = results.any { it is ValidationResult.Error }

        val compiledConfig = if (!hasError) {
            SandboxConfig(
                customGravity = gravity,
                customBaseDamage = baseDamage,
                customEnemyRate = spawnRate,
                customPlayerSpeed = playerSpeed,
                customEnemySpeed = enemySpeed
            )
        } else {
            null
        }

        return Pair(compiledConfig, results)
    }
}
