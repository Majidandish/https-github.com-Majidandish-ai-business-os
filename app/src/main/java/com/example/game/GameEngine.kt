package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.data.MechBuild
import com.example.data.WeaponType
import com.example.data.SandboxConfig
import kotlin.math.*
import kotlin.random.Random

/**
 * Game states of MECH//CORE: ASCENSION
 */
enum class GameState {
    MENU,
    PLAYING,
    PAUSED,
    VICTORY_SUMMARY,
    GAME_OVER
}

/**
 * Combat Actor entity in the simulation.
 * Optimized with active flags for optional entity recycling.
 */
data class CombatActor(
    val id: String,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Float,
    var maxHp: Float,
    val type: String, // "PLAYER", "DRONE", "TANK", "SPIDER"
    var stateTimer: Int = 0,
    val height: Float = 48f,
    val width: Float = 48f,
    var isActive: Boolean = true,
    var lastShotTime: Long = 0L,
    var patrolDirection: Float = 1.0f
)

/**
 * Projectile with an active status flag for Object Pooling.
 */
data class Projectile(
    var id: Int = -1,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var isPlayer: Boolean = false,
    var damage: Float = 0f,
    var colorHex: String = "#FFFFFF",
    var radius: Float = 8f,
    var weaponType: WeaponType? = null,
    var isActive: Boolean = false
)

/**
 * Graphic Particle with an active status flag for Object Pooling (Avoids Garbage Collector overhead).
 */
data class Particle(
    var id: Int = -1,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var color: Color = Color.White,
    var alpha: Float = 1.0f,
    var size: Float = 4f,
    var life: Int = 0,
    var maxLife: Int = 30,
    var isActive: Boolean = false
)

/**
 * Damage Floating Numbers overlay indicator.
 */
data class PopText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Int = 45,
    var maxLife: Int = 45
)

/**
 * Static Arena Platfrom boundaries.
 */
data class Platform(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

/**
 * High-performance Object Pools to eliminate dynamic garbage allocations during gameplay loop.
 * Avoids stuttering frame drops on mid-spec mobile devices.
 */
class GameObjectPools {
    companion object {
        const val MAX_PROJECTILES = 120
        const val MAX_PARTICLES = 350
    }

    // Fixed-size bullet arrays pre-allocated on game entry
    private val projectilePool = Array(MAX_PROJECTILES) { i -> Projectile(id = i) }
    private val particlePool = Array(MAX_PARTICLES) { i -> Particle(id = i) }

    fun obtainProjectile(): Projectile? {
        for (i in 0 until MAX_PROJECTILES) {
            if (!projectilePool[i].isActive) {
                return projectilePool[i]
            }
        }
        return null // Pool exhausted
    }

    fun obtainParticle(): Particle? {
        for (i in 0 until MAX_PARTICLES) {
            if (!particlePool[i].isActive) {
                return particlePool[i]
            }
        }
        // Force recycle the oldest particle if pool is exhausted
        var oldestIdx = 0
        var maxRatio = -1f
        for (i in 0 until MAX_PARTICLES) {
            if (particlePool[i].isActive) {
                val ratio = particlePool[i].life.toFloat() / particlePool[i].maxLife.toFloat()
                if (ratio > maxRatio) {
                    maxRatio = ratio
                    oldestIdx = i
                }
            }
        }
        return particlePool[oldestIdx]
    }

    fun getActiveProjectiles(): List<Projectile> {
        val activeList = ArrayList<Projectile>(MAX_PROJECTILES)
        for (i in 0 until MAX_PROJECTILES) {
            if (projectilePool[i].isActive) {
                activeList.add(projectilePool[i])
            }
        }
        return activeList
    }

    fun getActiveParticles(): List<Particle> {
        val activeList = ArrayList<Particle>(MAX_PARTICLES)
        for (i in 0 until MAX_PARTICLES) {
            if (particlePool[i].isActive) {
                activeList.add(particlePool[i])
            }
        }
        return activeList
    }

    fun clearAll() {
        for (i in 0 until MAX_PROJECTILES) {
            projectilePool[i].isActive = false
        }
        for (i in 0 until MAX_PARTICLES) {
            particlePool[i].isActive = false
        }
    }
}

/**
 * Dedicated Input Tracking and Virtual Analog Joystick.
 */
class VirtualJoystick {
    var isDragging: Boolean = false
    var baseCenter: Offset = Offset.Zero
    var activePointer: Offset = Offset.Zero
    var horizontalInput: Float = 0f // -1f (left) to +1f (right)
    var verticalInput: Float = 0f   // -1f (upper thrust) to +1f (soft landing)

    fun onStart(center: Offset) {
        baseCenter = center
        activePointer = center
        isDragging = true
        horizontalInput = 0f
        verticalInput = 0f
    }

    fun onDrag(pointer: Offset, maxDragRadius: Float = 120f) {
        if (!isDragging) return
        activePointer = pointer
        val dx = pointer.x - baseCenter.x
        val dy = pointer.y - baseCenter.y
        val distance = sqrt(dx * dx + dy * dy)

        if (distance == 0f) {
            horizontalInput = 0f
            verticalInput = 0f
            return
        }

        // Clip vector inside Max Drag Radius
        val clampedDistance = min(maxDragRadius, distance)
        val ratio = clampedDistance / maxDragRadius
        val angle = atan2(dy, dx)

        horizontalInput = cos(angle) * ratio
        verticalInput = sin(angle) * ratio
    }

    fun onRelease() {
        isDragging = false
        baseCenter = Offset.Zero
        activePointer = Offset.Zero
        horizontalInput = 0f
        verticalInput = 0f
    }
}

/**
 * Offline AI steering and adaptive behavioral logic.
 */
object EnemyAISystem {
    /**
     * Updates AI velocities and tracks firing behaviors based on sandbox configuration constraints.
     */
    fun updateEnemyActor(
        enemy: CombatActor,
        player: CombatActor?,
        sandbox: SandboxConfig,
        platforms: List<Platform>,
        currentTime: Long,
        pool: GameObjectPools,
        arenaWidth: Float,
        arenaHeight: Float
    ) {
        if (!enemy.isActive || enemy.type == "PLAYER" || player == null) return

        enemy.stateTimer++
        val enemyBaseSpeed = sandbox.customEnemySpeed

        when (enemy.type) {
            "DRONE" -> {
                // Drone is a floating unit. It follows the player in a sinusoidal hover path above
                val hoverHeightOffset = -140f + sin(enemy.stateTimer * 0.05f) * 20f
                val targetX = player.x
                val targetY = player.y + hoverHeightOffset

                val dx = targetX - enemy.x
                val dy = targetY - enemy.y
                val dist = sqrt(dx * dx + dy * dy)

                if (dist > 15f) {
                    enemy.vx = (dx / dist) * enemyBaseSpeed * 0.85f
                    enemy.vy = (dy / dist) * enemyBaseSpeed * 0.85f
                } else {
                    enemy.vx = enemy.vx * 0.9f
                    enemy.vy = enemy.vy * 0.9f
                }

                // Fire cybernetic plasma bolts continuously
                if (enemy.stateTimer % 90 == 0) {
                    val angle = atan2(player.y + 24f - enemy.y, player.x + 24f - enemy.x)
                    val p = pool.obtainProjectile()
                    if (p != null) {
                        p.x = enemy.x + 16f
                        p.y = enemy.y + 24f
                        p.vx = cos(angle) * 6.5f
                        p.vy = sin(angle) * 6.5f
                        p.isPlayer = false
                        p.damage = sandbox.customBaseDamage * 0.45f
                        p.colorHex = "#22D3EE" // Teal cyan energy bolt
                        p.radius = 6f
                        p.isActive = true
                    }
                }
            }
            "TANK" -> {
                // Tank units walk back and forth on platforms, defending sector zones
                val currentPlat = platforms.find { plat ->
                    enemy.x + 24f >= plat.x && enemy.x + 24f <= plat.x + plat.width &&
                            abs((enemy.y + enemy.height) - plat.y) <= 15f
                }

                if (currentPlat != null) {
                    // Check edge limit turning
                    val reachedLeftEdge = (enemy.x <= currentPlat.x + 10f)
                    val reachedRightEdge = (enemy.x + enemy.width >= currentPlat.x + currentPlat.width - 10f)

                    if (reachedLeftEdge) enemy.patrolDirection = 1.0f
                    if (reachedRightEdge) enemy.patrolDirection = -1.0f

                    enemy.vx = enemy.patrolDirection * enemyBaseSpeed * 0.5f
                } else {
                    // Not grounded, apply gravity falls
                    enemy.vx = enemy.patrolDirection * enemyBaseSpeed * 0.35f
                }

                // Fire heavy tactical orange artillery
                if (enemy.stateTimer % 130 == 0) {
                    val angle = atan2(player.y + 20f - enemy.y, player.x + 20f - enemy.x)
                    val p = pool.obtainProjectile()
                    if (p != null) {
                        p.x = enemy.x + 16f
                        p.y = enemy.y + 20f
                        p.vx = cos(angle) * 4.0f
                        p.vy = sin(angle) * 4.0f
                        p.isPlayer = false
                        p.damage = sandbox.customBaseDamage * 0.85f
                        p.colorHex = "#FBBF24" // Amber artillery charge
                        p.radius = 11f
                        p.isActive = true
                    }
                }
            }
            "SPIDER" -> {
                // Spider crawlers move fast. They will leap/lunge when close to the player
                val dx = player.x - enemy.x
                if (abs(dx) > 100f) {
                    enemy.vx = dx.sign * enemyBaseSpeed * 1.1f
                } else {
                    // Close range. Lunge thrust
                    if (enemy.stateTimer % 100 == 0) {
                        enemy.vx = dx.sign * enemyBaseSpeed * 2.2f
                        enemy.vy = -6.0f // Hop
                    } else {
                        enemy.vx = enemy.vx * 0.93f // Decelerate lunge
                    }
                }

                // Shoot toxic tracking beams
                if (enemy.stateTimer % 160 == 0) {
                    val directionSign = if (dx >= 0) 1f else -1f
                    val p = pool.obtainProjectile()
                    if (p != null) {
                        p.x = enemy.x + 24f
                        p.y = enemy.y + 16f
                        p.vx = directionSign * 8.0f
                        p.vy = 0f
                        p.isPlayer = false
                        p.damage = sandbox.customBaseDamage * 0.60f
                        p.colorHex = "#EC4899" // Pink plasma beam
                        p.radius = 7f
                        p.isActive = true
                    }
                }
            }
        }
    }
}
