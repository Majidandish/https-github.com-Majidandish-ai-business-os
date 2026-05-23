package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.learning.AiLearningEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MechViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MechDatabase.getDatabase(application)
    private val repository = MechRepository(database.mechDao())

    // Expose Data Streams directly from SQLite Room Database
    val mechBuildState: StateFlow<MechBuild> = repository.mechBuild
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = MechBuild()
        )

    val sandboxConfigState: StateFlow<SandboxConfig> = repository.sandboxConfig
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SandboxConfig()
        )

    val playProgressState: StateFlow<PlayerProgress> = repository.playerProgress
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PlayerProgress()
        )

    val telemetryLogs: StateFlow<List<AiTelemetry>> = repository.telemetryHistory
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Compute live AI profile analysis from telemetry history and active build
    val aiProfileState: StateFlow<AiLearningEngine.ProfileAnalysis> = combine(
        telemetryLogs,
        mechBuildState
    ) { logs, build ->
        AiLearningEngine.analyzeTelemetry(logs, build)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AiLearningEngine.ProfileAnalysis()
    )

    init {
        // Hydrate default data rows on startup
        viewModelScope.launch(Dispatchers.IO) {
            repository.verifyAndHydrateDefaults()
        }
    }

    // Mech Assembler Actions
    fun changeWeapon(isLeft: Boolean, type: WeaponType) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = mechBuildState.value
            val updated = if (isLeft) {
                current.copy(leftWeapon = type)
            } else {
                current.copy(rightWeapon = type)
            }
            repository.updateMechBuild(updated)
        }
    }

    fun changeLegType(type: LegType) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = mechBuildState.value.copy(legType = type)
            repository.updateMechBuild(updated)
        }
    }

    fun changeCoreType(type: CoreType) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = mechBuildState.value.copy(coreType = type)
            repository.updateMechBuild(updated)
        }
    }

    fun changeCustomColors(primary: String, secondary: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = mechBuildState.value.copy(
                primaryColorHex = primary,
                secondaryColorHex = secondary
            )
            repository.updateMechBuild(updated)
        }
    }

    // Upgrade System Mechanics
    fun upgradeModule(moduleType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val progress = playProgressState.value
            val build = mechBuildState.value

            val level = when (moduleType) {
                "ENGINE" -> build.engineCoreLevel
                "WEAPON" -> build.weaponsGradeLevel
                "CHASSIS" -> build.chassisArmorLevel
                else -> 1
            }

            val cost = level * 150
            if (progress.credits >= cost) {
                // Spend credits
                val updatedProgress = progress.copy(credits = progress.credits - cost)
                repository.updatePlayerProgress(updatedProgress)

                // Level up build module
                val updatedBuild = when (moduleType) {
                    "ENGINE" -> build.copy(engineCoreLevel = build.engineCoreLevel + 1)
                    "WEAPON" -> build.copy(weaponsGradeLevel = build.weaponsGradeLevel + 1)
                    "CHASSIS" -> build.copy(chassisArmorLevel = build.chassisArmorLevel + 1)
                    else -> build
                }
                repository.updateMechBuild(updatedBuild)
            }
        }
    }

    // Progression Unlock Store
    fun purchaseStoreUnlock(category: String, itemCode: String, cost: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val progress = playProgressState.value
            if (progress.credits >= cost) {
                val spentProgress = progress.copy(credits = progress.credits - cost)
                val unlockedProgress = when (category) {
                    "WEAPON" -> {
                        val csv = spentProgress.unlockedWeaponsCsv
                        if (!csv.split(",").contains(itemCode)) {
                            spentProgress.copy(unlockedWeaponsCsv = "$csv,$itemCode")
                        } else spentProgress
                    }
                    "LEG" -> {
                        val csv = spentProgress.unlockedLegsCsv
                        if (!csv.split(",").contains(itemCode)) {
                            spentProgress.copy(unlockedLegsCsv = "$csv,$itemCode")
                        } else spentProgress
                    }
                    "CORE" -> {
                        val csv = spentProgress.unlockedCoresCsv
                        if (!csv.split(",").contains(itemCode)) {
                            spentProgress.copy(unlockedCoresCsv = "$csv,$itemCode")
                        } else spentProgress
                    }
                    else -> spentProgress
                }
                repository.updatePlayerProgress(unlockedProgress)
            }
        }
    }

    // Complete Tactical Combat Session: updates points, rewards, and telemetry behavior
    fun completeCombatSession(
        score: Int,
        enemiesDefeated: Int,
        activeWeaponId: String,
        shotsCount: Int,
        dashesTriggered: Int,
        damageHealthIncurred: Float,
        shieldBreakTally: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val progress = playProgressState.value
            val build = mechBuildState.value

            // Compute Rewards
            val earnedCredits = (enemiesDefeated * 25) + (score / 15)
            val gainedXp = (enemiesDefeated * 35) + (score / 10)

            // Update Level-up Logic
            var newLvl = progress.currentLevel
            var currentXp = progress.experiencePoints + gainedXp
            var neededXp = newLvl * 1000

            while (currentXp >= neededXp) {
                currentXp -= neededXp
                newLvl++
                neededXp = newLvl * 1000
            }

            // Battle Pass progression
            var tier = progress.battlePassTier
            var bpXp = progress.battlePassXp + gainedXp / 2
            val tierNeeded = 500

            while (bpXp >= tierNeeded) {
                bpXp -= tierNeeded
                tier++
                // Give a neat bonus on Battle Pass Level Up
                val bonus = tier * 100
                // We add it to state transaction below
            }

            val finalProgress = progress.copy(
                credits = progress.credits + earnedCredits + (if (tier > progress.battlePassTier) tier * 100 else 0),
                currentLevel = newLvl,
                experiencePoints = currentXp,
                highCombatScore = if (score > progress.highCombatScore) score else progress.highCombatScore,
                totalEnemiesDefeated = progress.totalEnemiesDefeated + enemiesDefeated,
                battlePassTier = tier,
                battlePassXp = bpXp
            )

            repository.updatePlayerProgress(finalProgress)

            // Calculate playstyle for this session
            val playstyle = analyzeCurrentTrack(shotsCount, dashesTriggered, damageHealthIncurred, build)

            // Log Telemetry Behavior
            val telemetryRecord = AiTelemetry(
                weaponSelectedId = activeWeaponId,
                totalShotsFired = shotsCount,
                totalDashesTriggered = dashesTriggered,
                healthLost = damageHealthIncurred,
                shieldBreakCount = shieldBreakTally,
                playstyleClassified = playstyle
            )

            repository.recordTelemetry(telemetryRecord)
        }
    }

    private fun analyzeCurrentTrack(shots: Int, dashes: Int, healthLost: Float, build: MechBuild): String {
        return when {
            dashes > 6 && shots > 15 -> "AGGRESSIVE_KITER"
            shots > 35 -> "STATIONARY_GUNNER"
            dashes > 8 -> "SPEED_SKATER"
            healthLost > 60f -> "CRITICAL_BERSERK"
            else -> "BALANCED_OPERATIVE"
        }
    }

    // Sandbox lab updates
    fun updateSandboxSettings(config: SandboxConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateSandboxConfig(config)
        }
    }

    fun clearTelemetryHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearTelemetry()
        }
    }
}
