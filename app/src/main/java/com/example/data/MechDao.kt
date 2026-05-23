package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MechDao {
    // Mech Build Queries
    @Query("SELECT * FROM mech_build WHERE id = 1")
    fun getMechBuildFlow(): Flow<MechBuild?>

    @Query("SELECT * FROM mech_build WHERE id = 1")
    suspend fun getMechBuildDirect(): MechBuild?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMechBuild(build: MechBuild)

    // Sandbox Configurations
    @Query("SELECT * FROM sandbox_config WHERE id = 1")
    fun getSandboxConfigFlow(): Flow<SandboxConfig?>

    @Query("SELECT * FROM sandbox_config WHERE id = 1")
    suspend fun getSandboxConfigDirect(): SandboxConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSandboxConfig(config: SandboxConfig)

    // Player Progressions
    @Query("SELECT * FROM player_progress WHERE id = 1")
    fun getPlayerProgressFlow(): Flow<PlayerProgress?>

    @Query("SELECT * FROM player_progress WHERE id = 1")
    suspend fun getPlayerProgressDirect(): PlayerProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayerProgress(progress: PlayerProgress)

    // AI Behaviors or Diagnostics
    @Query("SELECT * FROM ai_telemetry ORDER BY timestamp DESC LIMIT 50")
    fun getTelemetryHistoryFlow(): Flow<List<AiTelemetry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordTelemetry(telemetry: AiTelemetry)

    @Query("DELETE FROM ai_telemetry")
    suspend fun clearTelemetryLog()
}
