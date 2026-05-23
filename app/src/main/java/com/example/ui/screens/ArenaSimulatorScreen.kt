package com.example.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.game.*
import com.example.game.CombatActor
import com.example.game.Projectile
import com.example.game.Particle
import com.example.game.Platform
import com.example.learning.AiLearningEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

// Audio feedback synthesizer
class GameSynth {
    private var toneGen: ToneGenerator? = null
    init {
        try {
            toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Exception) {}
    }

    fun playTone(type: Int, duration: Int) {
        try {
            toneGen?.startTone(type, duration)
        } catch (_: Exception) {}
    }

    fun playShoot() {
        playTone(ToneGenerator.TONE_PROP_BEEP, 40)
    }

    fun playExplode() {
        playTone(ToneGenerator.TONE_PROP_PROMPT, 140)
    }

    fun playAlert() {
        playTone(ToneGenerator.TONE_CDMA_PIP, 60)
    }

    fun playVictory() {
        playTone(ToneGenerator.TONE_PROP_ACK, 250)
    }
}

@Composable
fun ArenaSimulatorScreen(
    build: MechBuild,
    sandbox: SandboxConfig,
    aiProfile: AiLearningEngine.ProfileAnalysis,
    onSessionComplete: (score: Int, kills: Int, totalShots: Int, dashes: Int, hpLost: Float, breaks: Int) -> Unit
) {
    val synth = remember { GameSynth() }

    // Multi-Wave Game Simulation variables
    var gameState by remember { mutableStateOf(GameState.MENU) }
    var currentWave by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var killsTally by remember { mutableIntStateOf(0) }
    var timeElapsedMs by remember { mutableLongStateOf(0L) }

    // Metrics for analytical learning engine logs
    var totalShotsFired by remember { mutableIntStateOf(0) }
    var totalDashes by remember { mutableIntStateOf(0) }
    var healthLostAccrued by remember { mutableFloatStateOf(0f) }
    var shieldBreaksCount by remember { mutableIntStateOf(0) }
    var hitFlashActive by remember { mutableStateOf(false) }

    // Object Pools tracking
    val pool = remember { GameObjectPools() }
    val actors = remember { mutableStateListOf<CombatActor>() }
    val indicators = remember { mutableStateListOf<PopText>() }

    // Player Core Stats
    var playerShield by remember { mutableStateOf(build.maxShield) }
    var playerHp by remember { mutableStateOf(build.maxArmor) }
    var playerHeat by remember { mutableStateOf(0f) }
    val maxHeat = 100f
    var weaponCooldownActive by remember { mutableStateOf(false) }

    // Joystick & Control adjustments
    var moveDirection by remember { mutableFloatStateOf(0f) } // -1f (left) to 1f (right)
    var isJumping by remember { mutableStateOf(false) }
    var isFiringLeftWeapon by remember { mutableStateOf(false) }
    var isFiringRightWeapon by remember { mutableStateOf(false) }
    var joystickOffset by remember { mutableStateOf(Offset.Zero) }
    val joystick = remember { VirtualJoystick() }

    // Layout dimensions (Virtual coordinates on 800 x 500 Canvas)
    val arenaWidth = 800f
    val arenaHeight = 500f

    val platforms = remember {
        listOf(
            Platform(0f, arenaHeight - 65f, arenaWidth, 65f), // Ground level
            Platform(80f, arenaHeight - 170f, 190f, 15f),   // Mid Left platform
            Platform(530f, arenaHeight - 170f, 190f, 15f),   // Mid Right platform
            Platform(280f, arenaHeight - 280f, 240f, 15f)    // High Center platform
        )
    }

    // Interactive Wave Spawn Manager
    fun spawnWave(waveNumber: Int) {
        // Keep player actor intact, clear other enemy actors
        val player = actors.find { it.type == "PLAYER" }
        actors.clear()
        if (player != null) {
            actors.add(player)
        } else {
            actors.add(
                CombatActor(
                    id = "player",
                    x = 400f,
                    y = arenaHeight - 115f,
                    hp = build.maxArmor,
                    maxHp = build.maxArmor,
                    type = "PLAYER"
                )
            )
        }

        val aiWeights = AiLearningEngine.determineAdaptiveWeights(aiProfile.playstyle)
        val droneWeight = aiWeights["DRONE"] ?: 0.33f
        val tankWeight = aiWeights["TANK"] ?: 0.33f

        if (waveNumber < 3) {
            // Spawn normal wave configurations
            val enemyCount = 3 + waveNumber * 2
            for (i in 1..enemyCount) {
                val typeRoll = Random.nextFloat()
                val (enemyType, hp, maxVal) = when {
                    typeRoll < droneWeight -> Triple("DRONE", 60f + waveNumber * 10f, 60f + waveNumber * 10f)
                    typeRoll < (droneWeight + tankWeight) -> Triple("TANK", 140f + waveNumber * 20f, 140f + waveNumber * 20f)
                    else -> Triple("SPIDER", 100f + waveNumber * 15f, 100f + waveNumber * 15f)
                }

                actors.add(
                    CombatActor(
                        id = "enemy_${waveNumber}_$i",
                        x = Random.nextFloat() * (arenaWidth - 250f) + 120f,
                        y = if (enemyType == "DRONE") 80f else (arenaHeight - 115f),
                        hp = hp,
                        maxHp = maxVal,
                        type = enemyType
                    )
                )
            }
        } else {
            // Wave 3: BOSS FIGHT!
            // Spawn Boss Heavy mech + 2 flyer escorts
            actors.add(
                CombatActor(
                    id = "mech_boss",
                    x = 600f,
                    y = arenaHeight - 145f,
                    hp = 600f,
                    maxHp = 600f,
                    type = "TANK",
                    height = 80f,
                    width = 80f,
                    patrolDirection = -1.0f
                )
            )
            // Escorts
            actors.add(
                CombatActor(
                    id = "boss_escort_1",
                    x = 200f,
                    y = 100f,
                    hp = 90f,
                    maxHp = 90f,
                    type = "DRONE"
                )
            )
            actors.add(
                CombatActor(
                    id = "boss_escort_2",
                    x = 600f,
                    y = 100f,
                    hp = 90f,
                    maxHp = 90f,
                    type = "DRONE"
                )
            )
            indicators.add(PopText(400f, 180f, "BOSS DETECTED: OMNI-REACTOR", Color(0xFFFBBF24)))
        }
    }

    // Initialize/Launch Game Campaign
    fun resetAndStartGame() {
        pool.clearAll()
        actors.clear()
        indicators.clear()

        score = 0
        killsTally = 0
        currentWave = 1
        timeElapsedMs = 0L

        playerHp = build.maxArmor
        playerShield = build.maxShield
        playerHeat = 0f
        weaponCooldownActive = false

        totalShotsFired = 0
        totalDashes = 0
        healthLostAccrued = 0f
        shieldBreaksCount = 0

        // Add player core
        actors.add(
            CombatActor(
                id = "player",
                x = 150f,
                y = arenaHeight - 115f,
                hp = build.maxArmor,
                maxHp = build.maxArmor,
                type = "PLAYER"
            )
        )

        spawnWave(1)
        gameState = GameState.PLAYING
    }

    // Heat decay updates
    LaunchedEffect(gameState, playerHeat) {
        if (gameState != GameState.PLAYING) return@LaunchedEffect
        if (playerHeat > 0f) {
            delay(100)
            playerHeat = max(0f, playerHeat - 4.0f)
            if (playerHeat <= 5f) {
                weaponCooldownActive = false
            }
        }
    }

    // Passive Shield Regeneration Interval
    LaunchedEffect(gameState) {
        while (gameState == GameState.PLAYING) {
            delay(350)
            val maxS = build.maxShield
            if (playerShield < maxS) {
                playerShield = min(maxS, playerShield + build.overallShieldRegen * 1.5f)
            }
        }
    }

    // Canvas Frame Loop Tick Scheduler (~60 FPS lock)
    LaunchedEffect(gameState) {
        if (gameState != GameState.PLAYING) return@LaunchedEffect
        var lastTime = System.currentTimeMillis()

        while (gameState == GameState.PLAYING) {
            val now = System.currentTimeMillis()
            val delta = (now - lastTime) / 1000f
            lastTime = now
            timeElapsedMs += (delta * 1000f).toLong()

            // 1. Check player status
            val playerRef = actors.find { it.type == "PLAYER" }
            if (playerRef == null || playerHp <= 0f) {
                gameState = GameState.GAME_OVER
                synth.playExplode()
                // Process salvage progress
                onSessionComplete(score, killsTally, totalShotsFired, totalDashes, healthLostAccrued, shieldBreaksCount)
                break
            }

            // 2. Map input velocity vector
            val targetSpeed = build.movementSpeed * (sandbox.customPlayerSpeed / 7f)
            playerRef.vx = moveDirection * targetSpeed

            if (isJumping && playerRef.vy == 0f) {
                playerRef.vy = -12.5f
                isJumping = false
                totalDashes++
                synth.playAlert()

                // Particle explosion at thrust base
                val colorTheme = Color(android.graphics.Color.parseColor(build.primaryColorHex))
                for (i in 0..10) {
                    val part = pool.obtainParticle()
                    if (part != null) {
                        part.x = playerRef.x + 24f
                        part.y = playerRef.y + 42f
                        part.vx = (Random.nextFloat() - 0.5f) * 5f
                        part.vy = Random.nextFloat() * 4f + 3f
                        part.color = colorTheme
                        part.size = Random.nextFloat() * 4f + 4f
                        part.life = 0
                        part.maxLife = Random.nextInt(18, 35)
                        part.isActive = true
                    }
                }
            }

            // 3. Update physics and platforms limits
            actors.forEach { actor ->
                val isFlying = actor.type == "DRONE"
                if (!isFlying) {
                    actor.vy += sandbox.customGravity * 22f * delta // Gravity multiplier
                }

                actor.x += actor.vx
                actor.y += actor.vy

                // Boundary clipping
                if (actor.x < 0f) actor.x = 0f
                if (actor.x > arenaWidth - actor.width) actor.x = arenaWidth - actor.width

                // Floor collision block
                platforms.forEach { plat ->
                    if (actor.x + actor.width > plat.x && actor.x < plat.x + plat.width) {
                        if (actor.vy >= 0f && actor.y + actor.height >= plat.y && actor.y + actor.height - actor.vy <= plat.y + 12f) {
                            actor.y = plat.y - actor.height
                            actor.vy = 0f
                        }
                    }
                }

                // AI behaviors updates (Separate Steering AI)
                if (actor.type != "PLAYER") {
                    EnemyAISystem.updateEnemyActor(
                        enemy = actor,
                        player = playerRef,
                        sandbox = sandbox,
                        platforms = platforms,
                        currentTime = now,
                        pool = pool,
                        arenaWidth = arenaWidth,
                        arenaHeight = arenaHeight
                    )
                }
            }

            // 4. Handle weapon triggers
            if (isFiringLeftWeapon || isFiringRightWeapon) {
                if (!weaponCooldownActive) {
                    val selectedWeapon = if (isFiringLeftWeapon) build.leftWeapon else build.rightWeapon
                    if (playerHeat < maxHeat) {
                        // Fire weapon, allocate via Object Pool
                        playerHeat = min(maxHeat, playerHeat + selectedWeapon.heatPerShot)
                        if (playerHeat >= maxHeat) {
                            weaponCooldownActive = true
                            synth.playAlert()
                        } else {
                            synth.playShoot()
                            totalShotsFired++

                            // Target nearest enemy steer
                            val targetEnemy = actors.filter { it.type != "PLAYER" }
                                .minByOrNull { sqrt((it.x - playerRef.x).pow(2) + (it.y - playerRef.y).pow(2)) }

                            val angle = if (targetEnemy != null) {
                                atan2(targetEnemy.y + 24f - playerRef.y - 12f, targetEnemy.x + 24f - playerRef.x - 24f)
                            } else {
                                if (playerRef.vx >= 0f) 0f else Math.PI.toFloat()
                            }

                            val p = pool.obtainProjectile()
                            if (p != null) {
                                p.x = playerRef.x + 24f
                                p.y = playerRef.y + 16f
                                p.vx = cos(angle) * selectedWeapon.bulletSpeed
                                p.vy = sin(angle) * selectedWeapon.bulletSpeed
                                p.isPlayer = true
                                p.damage = selectedWeapon.baseDamage * build.damageCoefficient
                                p.colorHex = selectedWeapon.hexColor
                                p.radius = if (selectedWeapon == WeaponType.PLASMA) 13f else 5.5f
                                p.weaponType = selectedWeapon
                                p.isActive = true
                            }
                        }
                    }

                    // Single shot lock for slower heavy weapons
                    if (selectedWeapon.baseFireDelayMs > 450) {
                        isFiringLeftWeapon = false
                        isFiringRightWeapon = false
                    }
                }
            }

            // 5. Projectiles movement and collisions loops
            val activeProjectiles = pool.getActiveProjectiles()
            activeProjectiles.forEach { bullet ->
                bullet.x += bullet.vx
                bullet.y += bullet.vy

                // Boundary deactivator
                if (bullet.x < 0 || bullet.x > arenaWidth || bullet.y < 0 || bullet.y > arenaHeight) {
                    bullet.isActive = false
                    return@forEach
                }

                // Check actor hits
                val actorIterator = actors.iterator()
                while (actorIterator.hasNext()) {
                    val actor = actorIterator.next()
                    if (bullet.isPlayer && actor.type == "PLAYER") continue
                    if (!bullet.isPlayer && actor.type != "PLAYER") continue

                    // Circle-box intersection math
                    val halfW = actor.width / 2f
                    val halfH = actor.height / 2f
                    val centerDistX = abs(bullet.x - (actor.x + halfW))
                    val centerDistY = abs(bullet.y - (actor.y + halfH))

                    if (centerDistX < (halfW + bullet.radius) && centerDistY < (halfH + bullet.radius)) {
                        bullet.isActive = false // Collision consumed

                        if (actor.type == "PLAYER") {
                            // Damage math
                            hitFlashActive = true
                            val damageInflicted = bullet.damage
                            if (playerShield > 0f) {
                                if (playerShield >= damageInflicted) {
                                    playerShield -= damageInflicted
                                } else {
                                    val rest = damageInflicted - playerShield
                                    playerShield = 0f
                                    playerHp = max(0f, playerHp - rest)
                                    healthLostAccrued += rest
                                    shieldBreaksCount++
                                }
                            } else {
                                playerHp = max(0f, playerHp - damageInflicted)
                                healthLostAccrued += damageInflicted
                            }

                            indicators.add(PopText(actor.x + 24f, actor.y - 12f, "-${damageInflicted.toInt()}", Color(0xFFEF4444)))
                            synth.playTone(ToneGenerator.TONE_PROP_BEEP2, 50)
                        } else {
                            // Enemy hit
                            actor.hp -= bullet.damage
                            indicators.add(PopText(actor.x + 20f, actor.y - 15f, "${bullet.damage.toInt()}", Color(0xFFFBBF24)))

                            // Spawn particle burst via pool
                            val bulletColor = Color(android.graphics.Color.parseColor(bullet.colorHex))
                            for (c in 1..6) {
                                val p = pool.obtainParticle()
                                if (p != null) {
                                    p.x = bullet.x
                                    p.y = bullet.y
                                    p.vx = (Random.nextFloat() - 0.5f) * 9f
                                    p.vy = (Random.nextFloat() - 0.5f) * 9f
                                    p.color = bulletColor
                                    p.size = Random.nextFloat() * 4f + 2f
                                    p.life = 0
                                    p.maxLife = Random.nextInt(12, 24)
                                    p.isActive = true
                                }
                            }

                            if (actor.hp <= 0f) {
                                killsTally++
                                score += when (actor.id) {
                                    "mech_boss" -> 1500
                                    else -> if (actor.type == "TANK") 300 else 150
                                }
                                synth.playExplode()

                                // Shockwave explosion effect
                                for (sp in 1..18) {
                                    val part = pool.obtainParticle()
                                    if (part != null) {
                                        val angle = (sp * 20f) * PI.toFloat() / 180f
                                        part.x = actor.x + halfW
                                        part.y = actor.y + halfH
                                        part.vx = cos(angle) * (Random.nextFloat() * 7f + 3f)
                                        part.vy = sin(angle) * (Random.nextFloat() * 7f + 3f)
                                        part.color = Color(0xFFF87171) // Exploding crimson core
                                        part.size = Random.nextFloat() * 7f + 4f
                                        part.life = 0
                                        part.maxLife = 35
                                        part.isActive = true
                                    }
                                }

                                actorIterator.remove()

                                // Complete wave calculation
                                val remainingEnemies = actors.filter { it.type != "PLAYER" }
                                if (remainingEnemies.isEmpty()) {
                                    if (currentWave < 3) {
                                        currentWave++
                                        spawnWave(currentWave)
                                        synth.playVictory()
                                    } else {
                                        // VICTORY SUMMARY ACHIEVED
                                        gameState = GameState.VICTORY_SUMMARY
                                        synth.playVictory()
                                        score += 2000 // Victory survival bonus
                                        onSessionComplete(score, killsTally, totalShotsFired, totalDashes, healthLostAccrued, shieldBreaksCount)
                                    }
                                }
                            }
                        }
                        break
                    }
                }
            }

            // 6. Update visual active particles and texts
            pool.getActiveParticles().forEach { part ->
                part.x += part.vx
                part.y += part.vy
                part.life++
                part.alpha = (1f - (part.life.toFloat() / part.maxLife.toFloat())).coerceIn(0f, 1f)
                if (part.life >= part.maxLife) {
                    part.isActive = false
                }
            }

            val textIterator = indicators.iterator()
            while (textIterator.hasNext()) {
                val pop = textIterator.next()
                pop.y -= 1.1f
                pop.life--
                if (pop.life <= 0) {
                    textIterator.remove()
                }
            }

            // Reset damage indicator overlay flash frame
            if (hitFlashActive) {
                delay(40)
                hitFlashActive = false
            }

            delay(16) // ~60 FPS update throttle
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 54.dp),
        containerColor = Color(0xFF050608)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF0D0E12), Color(0xFF050608))
                    )
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Stats indicator HUD Header overlay
            HeaderHUD(
                score = score,
                kills = killsTally,
                playerHp = playerHp,
                maxHp = build.maxArmor,
                playerShield = playerShield,
                maxShield = build.maxShield,
                playerHeat = playerHeat,
                maxHeat = maxHeat,
                aiStyle = aiProfile.playstyle,
                currentWave = currentWave
            )

            // Primary Simulator Visual Screen Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .border(
                        BorderStroke(
                            1.dp,
                            if (hitFlashActive) Color(0xFFEF4444) else Color(0x33FFFFFF)
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (hitFlashActive) Color(0x24EF4444) else Color(0xFF0B0C10))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Background architectural matrix grid lines
                    val matrixLines = 45f
                    for (i in 0..(size.height / matrixLines).toInt()) {
                        drawLine(
                            color = Color(0x0AFFFF22),
                            start = Offset(0f, i * matrixLines),
                            end = Offset(size.width, i * matrixLines),
                            strokeWidth = 0.5f
                        )
                    }
                    for (i in 0..(size.width / matrixLines).toInt()) {
                        drawLine(
                            color = Color(0x0AFFFF22),
                            start = Offset(i * matrixLines, 0f),
                            end = Offset(i * matrixLines, size.height),
                            strokeWidth = 0.5f
                        )
                    }

                    // Draw platforms
                    platforms.forEach { plat ->
                        drawRect(
                            color = Color(0xFF16191D),
                            topLeft = Offset(plat.x, plat.y),
                            size = Size(plat.width, plat.height)
                        )
                        // Neo outline boundary highlight
                        drawRect(
                            color = Color(0xFF22D3EE),
                            topLeft = Offset(plat.x, plat.y),
                            size = Size(plat.width, 2.5f)
                        )
                    }

                    // Render play entities
                    actors.forEach { actor ->
                        if (actor.type == "PLAYER") {
                            drawMechChassis(build, actor.x, actor.y, moveDirection)
                        } else {
                            drawEnemyMech(actor)
                        }
                    }

                    // Render pre-allocated bullets
                    pool.getActiveProjectiles().forEach { bullet ->
                        drawCircle(
                            color = Color(android.graphics.Color.parseColor(bullet.colorHex)),
                            radius = bullet.radius,
                            center = Offset(bullet.x, bullet.y)
                        )
                    }

                    // Render Spark particles
                    pool.getActiveParticles().forEach { part ->
                        drawCircle(
                            color = part.color.copy(alpha = part.alpha),
                            radius = part.size,
                            center = Offset(part.x, part.y)
                        )
                    }

                    // Poptext drawing calls
                    indicators.forEach { indicator ->
                        val textPaint = android.graphics.Paint().apply {
                            color = indicator.color.hashCode()
                            textSize = 34f
                            typeface = android.graphics.Typeface.MONOSPACE
                            isFakeBoldText = true
                        }
                        drawContext.canvas.nativeCanvas.drawText(
                            indicator.text,
                            indicator.x,
                            indicator.y,
                            textPaint
                        )
                    }
                }

                // Initial Play Launch Screen
                if (gameState == GameState.MENU) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFA08090C)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(Color(0x1F22D3EE), CircleShape)
                                    .border(1.5.dp, Color(0xFF22D3EE), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF22D3EE),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "MECH//CORE: ASCENSION",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "OFFLINE CAMPAIGN - SECTOR ${aiProfile.recommendedChallenge}",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { resetAndStartGame() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22D3EE)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("start_simulation_button")
                            ) {
                                Text(
                                    text = "INITIALIZE CORE START",
                                    color = Color.Black,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Game Over screen overlay
                if (gameState == GameState.GAME_OVER) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xEE050608)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "REACTOR CORE DESTROYED",
                                color = Color(0xFFEF4444),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 1.sp,
                                modifier = Modifier.testTag("game_over_title")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Adaptive tactics processed. Salvage catalog updated.",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { resetAndStartGame() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Retry", tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "DEPLOY RECON-STRUCT",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                // Victory Summary Screen Overlay
                if (gameState == GameState.VICTORY_SUMMARY) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xF0050608)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "CAMPAIGN SECURED",
                                color = Color(0xFF10B981),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Sector defense parameters restored. Upgrades authorized in Garage.",
                                color = Color(0xFF64748B),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Card(
                                modifier = Modifier.width(280.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF111418)),
                                border = BorderStroke(1.dp, Color(0x33FFFFFF))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("TOTAL SCORE:", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Text("$score PTS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("CORES SMASHED:", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Text("$killsTally UNIT", color = Color(0xFFEC4899), fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("XP GAINED:", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Text("+${killsTally * 35 + score / 10}", color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = { resetAndStartGame() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "COMMENCE REPEAT PROTOCOL",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // Real Virtual Analog Joystick & Responsive Action Fire Controllers Pad
            ControlSystemsPad(
                moveDirection = moveDirection,
                joystickOffset = joystickOffset,
                onJoystickDrag = { drag ->
                    val nextOffset = joystickOffset + drag
                    val maxLen = 100f
                    val length = sqrt(nextOffset.x * nextOffset.x + nextOffset.y * nextOffset.y)
                    joystickOffset = if (length > maxLen) {
                        Offset((nextOffset.x / length) * maxLen, (nextOffset.y / length) * maxLen)
                    } else {
                        nextOffset
                    }
                    joystick.isDragging = true
                    joystick.horizontalInput = joystickOffset.x / maxLen
                    moveDirection = joystick.horizontalInput
                },
                onJoystickRelease = {
                    joystick.onRelease()
                    joystickOffset = Offset.Zero
                    moveDirection = 0f
                },
                onJump = { isJumping = true },
                isFiringLeft = isFiringLeftWeapon,
                onLeftWeaponToggle = { isFiringLeftWeapon = it },
                isFiringRight = isFiringRightWeapon,
                onRightWeaponToggle = { isFiringRightWeapon = it },
                leftWeapon = build.leftWeapon,
                rightWeapon = build.rightWeapon,
                overheated = weaponCooldownActive
            )
        }
    }
}

// Stats drawing layout element
@Composable
fun HeaderHUD(
    score: Int,
    kills: Int,
    playerHp: Float,
    maxHp: Float,
    playerShield: Float,
    maxShield: Float,
    playerHeat: Float,
    maxHeat: Float,
    aiStyle: String,
    currentWave: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(0.5.dp, Color(0x2BFFFFFF), RoundedCornerShape(12.dp))
            .background(Color(0xFF111418), RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SECTOR STATUS: WAVE $currentWave/3",
                    color = Color(0xFF10B981),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "AI COGNITION: $aiStyle",
                    color = Color(0xFF22D3EE),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.testTag("ai_status_classification")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("SCORE", color = Color(0xFF64748B), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text("$score", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.testTag("current_score"), fontFamily = FontFamily.Monospace)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("TERMS", color = Color(0xFF64748B), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text("$kills", color = Color(0xFFEC4899), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.testTag("current_kills"), fontFamily = FontFamily.Monospace)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Aegis shield / Frame health meters lists
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Shield level meter
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("AEGIS ENERGY SHIELD", color = Color(0xFF22D3EE), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("${max(0, playerShield.toInt())}", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
                LinearProgressIndicator(
                    progress = { (playerShield / maxShield).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(0xFF22D3EE),
                    trackColor = Color(0x2B22D3EE)
                )
            }

            // Chassis integrity meter
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("CHASSIS RE-ARMOR", color = Color(0xFF10B981), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text("${max(0, playerHp.toInt())}", color = Color.White, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
                LinearProgressIndicator(
                    progress = { (playerHp / maxHp).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(0xFF10B981),
                    trackColor = Color(0x2B10B981)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Reactor Heat level
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (playerHeat >= maxHeat - 15f) "WARNING // THERMAL OVERHEATING CRITICAL" else "REACTOR HEAT CORE TEMP",
                    color = if (playerHeat >= maxHeat - 15f) Color(0xFFEF4444) else Color(0xFF64748B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text("${playerHeat.toInt()}%", color = Color.White, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
            LinearProgressIndicator(
                progress = { (playerHeat / maxHeat).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = if (playerHeat >= maxHeat - 15f) Color(0xFFEF4444) else Color(0xFFFBBF24),
                trackColor = Color(0x1AFFFFFF)
            )
        }
    }
}

// Dynamic Mobile controls with actual custom Joystick integration
@Composable
fun ControlSystemsPad(
    moveDirection: Float,
    joystickOffset: Offset,
    onJoystickDrag: (Offset) -> Unit,
    onJoystickRelease: () -> Unit,
    onJump: () -> Unit,
    isFiringLeft: Boolean,
    onLeftWeaponToggle: (Boolean) -> Unit,
    isFiringRight: Boolean,
    onRightWeaponToggle: (Boolean) -> Unit,
    leftWeapon: WeaponType,
    rightWeapon: WeaponType,
    overheated: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // High fidelity visual Analog Touch Joystick
        Box(
            modifier = Modifier
                .size(110.dp)
                .background(Color(0xFF111418), CircleShape)
                .border(1.dp, Color(0x33FFFFFF), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { },
                        onDragEnd = { onJoystickRelease() },
                        onDragCancel = { onJoystickRelease() },
                        onDrag = { change, dragAmount ->
                            onJoystickDrag(dragAmount)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Analog boundary reference grids
            Box(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.fillMaxHeight().width(0.5.dp).background(Color(0x1BFFFFFF)).align(Alignment.Center))
                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0x1BFFFFFF)).align(Alignment.Center))
            }

            // Joystick interactive knob
            Box(
                modifier = Modifier
                    .offset(
                        x = (joystickOffset.x / 2.5f).dp,
                        y = (joystickOffset.y / 2.5f).dp
                    )
                    .size(42.dp)
                    .background(Color(0xFF22D3EE), CircleShape)
                    .border(2.dp, Color.White, CircleShape)
            )
        }

        // Tactical action button (Center Jump thrust)
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(Color(0xFF16191D))
                .border(1.dp, Color(0xFF10B981), CircleShape)
                .clickable { onJump() }
                .testTag("jump_input_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Jump Boost",
                tint = Color(0xFF10B981)
            )
        }

        // Weapon fire triggers (Left and Right cooling panels)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Left fire
            Button(
                onClick = {},
                modifier = Modifier
                    .width(72.dp)
                    .height(64.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { if (!overheated) onLeftWeaponToggle(true) },
                            onDragEnd = { onLeftWeaponToggle(false) },
                            onDragCancel = { onLeftWeaponToggle(false) },
                            onDrag = { _, _ -> }
                        )
                    }
                    .testTag("fire_left_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFiringLeft) Color(0xFF22D3EE) else Color(0x1F22D3EE)
                ),
                shape = RoundedCornerShape(12.dp),
                enabled = !overheated,
                contentPadding = PaddingValues(2.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(leftWeapon.iconChar, fontSize = 16.sp, color = Color.White)
                    Text("L-FIRE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = FontFamily.Monospace)
                }
            }

            // Right fire
            Button(
                onClick = {},
                modifier = Modifier
                    .width(72.dp)
                    .height(64.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { if (!overheated) onRightWeaponToggle(true) },
                            onDragEnd = { onRightWeaponToggle(false) },
                            onDragCancel = { onRightWeaponToggle(false) },
                            onDrag = { _, _ -> }
                        )
                    }
                    .testTag("fire_right_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFiringRight) Color(0xFFEC4899) else Color(0x1FEC4899)
                ),
                shape = RoundedCornerShape(12.dp),
                enabled = !overheated,
                contentPadding = PaddingValues(2.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(rightWeapon.iconChar, fontSize = 16.sp, color = Color.White)
                    Text("R-FIRE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

// Drawing helpers
fun DrawScope.drawMechChassis(build: MechBuild, px: Float, py: Float, direction: Float) {
    val isFacingRight = direction >= 0f
    val primColor = Color(android.graphics.Color.parseColor(build.primaryColorHex))
    val secColor = Color(android.graphics.Color.parseColor(build.secondaryColorHex))

    // Core body
    drawRoundRect(
        color = secColor,
        topLeft = Offset(px + 8f, py + 12f),
        size = Size(32f, 20f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
    )

    // Fusion reactor center core glow eye
    drawCircle(
        color = primColor,
        radius = 5f,
        center = Offset(px + 24f, py + 22f)
    )

    // Head sensor
    drawRect(
        color = Color.LightGray,
        topLeft = Offset(px + 18f, py + 2f),
        size = Size(12f, 10f)
    )
    val lightOffset = if (isFacingRight) px + 24f else px + 18f
    drawRect(
        color = primColor,
        topLeft = Offset(lightOffset, py + 5f),
        size = Size(6f, 3f)
    )

    // Weapons attached left and right
    val lWeaponX = if (isFacingRight) px - 2f else px + 36f
    val rWeaponX = if (isFacingRight) px + 36f else px - 2f
    drawRect(Color.DarkGray, Offset(lWeaponX, py + 15f), Size(14f, 7f))
    drawRect(Color.DarkGray, Offset(rWeaponX, py + 15f), Size(14f, 7f))

    // Dynamic leg models rendering
    when (build.legType) {
        LegType.BIPEDAL -> {
            drawLine(Color.Gray, Offset(px + 14f, py + 32f), Offset(px + 12f, py + 48f), strokeWidth = 5f)
            drawLine(Color.Gray, Offset(px + 34f, py + 32f), Offset(px + 36f, py + 48f), strokeWidth = 5f)
            drawRect(primColor, Offset(px + 8f, py + 45f), Size(8f, 3f))
            drawRect(primColor, Offset(px + 32f, py + 45f), Size(8f, 3f))
        }
        LegType.TREADS -> {
            drawRoundRect(
                color = Color.DarkGray,
                topLeft = Offset(px + 2f, py + 32f),
                size = Size(44f, 15f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
            drawCircle(primColor, 3.5f, Offset(px + 10f, py + 40f))
            drawCircle(primColor, 3.5f, Offset(px + 24f, py + 40f))
            drawCircle(primColor, 3.5f, Offset(px + 38f, py + 40f))
        }
        LegType.HOVER -> {
            drawRoundRect(
                color = Color.DarkGray,
                topLeft = Offset(px + 10f, py + 32f),
                size = Size(28f, 7f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
            )
            // Magnetic plasma exhaust
            drawPath(
                path = Path().apply {
                    moveTo(px + 16f, py + 39f)
                    lineTo(px + 24f, py + 47f + (Random.nextFloat() * 5f))
                    lineTo(px + 32f, py + 39f)
                    close()
                },
                color = Color(0xFF22D3EE)
            )
        }
    }
}

fun DrawScope.drawEnemyMech(actor: CombatActor) {
    if (!actor.isActive) return

    val baseColor = when (actor.type) {
        "DRONE" -> Color(0xFF22D3EE)
        "TANK" -> Color(0xFFFBBF24)
        "SPIDER" -> Color(0xFFEC4899)
        else -> Color.Gray
    }

    // Health meter overlay
    val rat = actor.hp / actor.maxHp
    drawRect(
        color = Color(0x40000000),
        topLeft = Offset(actor.x, actor.y - 12f),
        size = Size(actor.width, 4f)
    )
    drawRect(
        color = baseColor,
        topLeft = Offset(actor.x, actor.y - 12f),
        size = Size(actor.width * rat, 4f)
    )

    when (actor.type) {
        "DRONE" -> {
            // Hover dome
            drawPath(
                path = Path().apply {
                    moveTo(actor.x + actor.width/2f, actor.y + 8f)
                    lineTo(actor.x + 8f, actor.y + 36f)
                    lineTo(actor.x + actor.width - 8f, actor.y + 36f)
                    close()
                },
                color = baseColor
            )
            drawLine(Color.Gray, Offset(actor.x - 3f, actor.y + 12f), Offset(actor.x + 8f, actor.y + 22f), strokeWidth = 3f)
            drawLine(Color.Gray, Offset(actor.x + actor.width + 3f, actor.y + 12f), Offset(actor.x + actor.width - 8f, actor.y + 22f), strokeWidth = 3f)
        }
        "TANK" -> {
            // Check Boss scaling
            val isBoss = actor.id == "mech_boss"
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(actor.x + 4f, actor.y + 4f),
                size = Size(actor.width - 8f, actor.height - 18f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
            )
            // Heavy fire turret muzzle
            drawRect(baseColor, Offset(actor.x + actor.width/2f - 10f, actor.y + actor.height/2f), Size(20f, 10f))
            drawRect(Color.DarkGray, Offset(actor.x + 2f, actor.y + actor.height - 14f), Size(actor.width - 4f, 12f))

            if (isBoss) {
                // Glow core mark
                drawCircle(Color.Red, radius = 9f, center = Offset(actor.x + actor.width/2f, actor.y + actor.height/2f - 10f))
            }
        }
        "SPIDER" -> {
            drawCircle(
                color = Color(0xFF1E293B),
                radius = 16f,
                center = Offset(actor.x + actor.width/2f, actor.y + actor.height/2f)
            )
            drawCircle(baseColor, 3f, Offset(actor.x + 16f, actor.y + 16f))
            drawCircle(baseColor, 3f, Offset(actor.x + 32f, actor.y + 16f))
            // Crawl connectors
            drawLine(baseColor, Offset(actor.x + 10f, actor.y + 24f), Offset(actor.x + 1f, actor.y + 46f), strokeWidth = 3f)
            drawLine(baseColor, Offset(actor.x + 38f, actor.y + 24f), Offset(actor.x + 47f, actor.y + 46f), strokeWidth = 3f)
        }
    }
}
