package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class MechRepository(private val mechDao: MechDao) {

    // Streams of local data
    val mechBuild: Flow<MechBuild?> = mechDao.getMechBuildFlow()
    val sandboxConfig: Flow<SandboxConfig?> = mechDao.getSandboxConfigFlow()
    val playerProgress: Flow<PlayerProgress?> = mechDao.getPlayerProgressFlow()
    val telemetryHistory: Flow<List<AiTelemetry>> = mechDao.getTelemetryHistoryFlow()

    // Seeds default configurations into the Room Database if not present
    suspend fun verifyAndHydrateDefaults() {
        val currentBuild = mechDao.getMechBuildDirect()
        if (currentBuild == null) {
            mechDao.saveMechBuild(MechBuild())
        }

        val currentSandbox = mechDao.getSandboxConfigDirect()
        if (currentSandbox == null) {
            mechDao.saveSandboxConfig(SandboxConfig())
        }

        val currentProgress = mechDao.getPlayerProgressDirect()
        if (currentProgress == null) {
            mechDao.savePlayerProgress(PlayerProgress())
        }
    }

    // Interactive operations
    suspend fun updateMechBuild(build: MechBuild) {
        mechDao.saveMechBuild(build)
    }

    suspend fun updateSandboxConfig(config: SandboxConfig) {
        mechDao.saveSandboxConfig(config)
    }

    suspend fun updatePlayerProgress(progress: PlayerProgress) {
        mechDao.savePlayerProgress(progress)
    }

    suspend fun recordTelemetry(telemetry: AiTelemetry) {
        mechDao.recordTelemetry(telemetry)
    }

    suspend fun clearTelemetry() {
        mechDao.clearTelemetryLog()
    }

    // Direct access helper
    suspend fun getDirectProgress(): PlayerProgress {
        return mechDao.getPlayerProgressDirect() ?: PlayerProgress().also {
            mechDao.savePlayerProgress(it)
        }
    }

    suspend fun getDirectBuild(): MechBuild {
        return mechDao.getMechBuildDirect() ?: MechBuild().also {
            mechDao.saveMechBuild(it)
        }
    }

    suspend fun getDirectSandbox(): SandboxConfig {
        return mechDao.getSandboxConfigDirect() ?: SandboxConfig().also {
            mechDao.saveSandboxConfig(it)
        }
    }
}
