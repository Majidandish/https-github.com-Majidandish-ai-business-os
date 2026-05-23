package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.learning.AiLearningEngine
import com.example.sandbox.SandboxValidationEngine

// Holographic schematic blueprint display for the active build
@Composable
fun HolographicBlueprintDisplay(build: MechBuild) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111418))
            .border(0.5.dp, Color(0x2BFFFFFF), RoundedCornerShape(16.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        // Grid background lines
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(4) {
                Box(modifier = Modifier.fillMaxHeight().width(0.5.dp).background(Color(0x06FFFFFF)))
            }
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            repeat(4) {
                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(Color(0x06FFFFFF)))
            }
        }

        // Schematic Details
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SCHEMATIC // CORE CONFIG",
                color = Color(0xFF22D3EE),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "SYSTEM ARCHITECTURE: ${build.legType.designName.uppercase()}",
                color = Color.LightGray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "CORE PARADIGM: ${build.coreType.displayName.uppercase()}",
                color = Color.LightGray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Center Glow Mech Core
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = build.leftWeapon.iconChar,
                    fontSize = 32.sp,
                    color = Color(0xFF22D3EE),
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0x1F22D3EE), CircleShape)
                        .border(1.5.dp, Color(0xFF22D3EE), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(Color(0xFF22D3EE), CircleShape)
                    )
                }
                Text(
                    text = build.rightWeapon.iconChar,
                    fontSize = 32.sp,
                    color = Color(0xFF22D3EE),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "HUD GRAPHICS STABLE // 100% REACTOR CAPACITY",
                color = Color(0xFF00FF66),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

// Main Customizer Garage Workshop View
@Composable
fun MechGarageScreen(
    build: MechBuild,
    progress: PlayerProgress,
    onWeaponChanged: (isLeft: Boolean, WeaponType) -> Unit,
    onLegTypeChanged: (LegType) -> Unit,
    onCoreTypeChanged: (CoreType) -> Unit,
    onColorsChanged: (String, String) -> Unit,
    onUpgradeModule: (String) -> Unit,
    onPurchaseUnlock: (String, String, Int) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 56.dp)
    ) {
        // Holographic Blueprint Header Display replacing the duplicated credits box
        HolographicBlueprintDisplay(build = build)

        Spacer(modifier = Modifier.height(16.dp))

        // Live Dynamic Stats Indicators
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111418)),
            border = BorderStroke(0.5.dp, Color(0x1BFFFFFF))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "MECH STRUCTURAL PROFILE",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Max Armor Stat - Cyan
                StatProgressBar(label = "MAX ARMOR SYSTEM", current = build.maxArmor, max = 300f, color = Color(0xFF22D3EE))
                // Max Shield Stat - Glow Cyan
                StatProgressBar(label = "AEGIS ENERGY SHIELDS", current = build.maxShield, max = 300f, color = Color(0xFF06B6D4))
                // Overall Speed - Amber
                StatProgressBar(label = "THRUSTER SPEED MAX", current = build.movementSpeed, max = 15f, color = Color(0xFFFBBF24))
                // Damage Multiplier - Magenta
                StatProgressBar(label = "FIREPOWER MULTIPLIER", current = build.damageCoefficient, max = 2.5f, color = Color(0xFFEC4899))

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("TOTAL WEIGHT: ${build.totalWeight} TONS", color = Color.LightGray, fontSize = 11.sp)
                    Text("REACTOR EFFICIENCY: 100%", color = Color.LightGray, fontSize = 11.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Upgradable core modules
        Text(
            text = "SYSTEM ENGINE CORE LEVEL UP",
            color = Color(0xFF22D3EE),
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(8.dp))

        UpgradeCardRow(
            title = "Engine Power-Core",
            currentLvl = build.engineCoreLevel,
            cost = build.engineCoreLevel * 150,
            hasCredits = progress.credits >= build.engineCoreLevel * 150,
            onUpgrade = { onUpgradeModule("ENGINE") },
            testTagSuffix = "engine"
        )
        UpgradeCardRow(
            title = "Weapons Calibrator",
            currentLvl = build.weaponsGradeLevel,
            cost = build.weaponsGradeLevel * 150,
            hasCredits = progress.credits >= build.weaponsGradeLevel * 150,
            onUpgrade = { onUpgradeModule("WEAPON") },
            testTagSuffix = "weapon"
        )
        UpgradeCardRow(
            title = "Chassis Armor Plating",
            currentLvl = build.chassisArmorLevel,
            cost = build.chassisArmorLevel * 150,
            hasCredits = progress.credits >= build.chassisArmorLevel * 150,
            onUpgrade = { onUpgradeModule("CHASSIS") },
            testTagSuffix = "chassis"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Hardware selections (Weapons modules)
        Text(
            text = "TACTICAL ARMS LOADOUTS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Weapon Customizer Selector tabs
        listOf(true, false).forEach { isLeft ->
            val armSide = if (isLeft) "LEFT ARM ARMS" else "RIGHT ARM ARMS"
            val activeWeapon = if (isLeft) build.leftWeapon else build.rightWeapon

            Text(text = armSide, color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))

            WeaponType.values().forEach { type ->
                val isUnlocked = progress.isWeaponUnlocked(type)
                val isSelected = activeWeapon == type
                val unlockCost = 300

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(
                            if (isSelected) Color(0x2200FF66) else Color(0xFF0A0A10),
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isSelected) Color(0xFF00FF66) else Color(0x33FFFFFF),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            if (isUnlocked) onWeaponChanged(isLeft, type)
                        }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f)) {
                        Text(
                            text = type.iconChar,
                            fontSize = 24.sp,
                            color = Color(android.graphics.Color.parseColor(type.hexColor)),
                            modifier = Modifier.width(32.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(type.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(type.description, color = Color.LightGray, fontSize = 11.sp)
                        }
                    }

                    if (isUnlocked) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onWeaponChanged(isLeft, type) },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF00FF66)),
                            modifier = Modifier.testTag("select_weapon_${type.id}_${if (isLeft) "left" else "right"}")
                        )
                    } else {
                        Button(
                            onClick = { onPurchaseUnlock("WEAPON", type.id, unlockCost) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E2C)),
                            enabled = progress.credits >= unlockCost,
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("unlock_weapon_${type.id}")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color(0xFF00FF66))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$unlockCost c", color = Color(0xFF00FF66), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Chassis legs Selection list
        Text(
            text = "CHASSIS LEG KINETICS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(8.dp))

        LegType.values().forEach { leg ->
            val isUnlocked = progress.isLegUnlocked(leg)
            val isSelected = build.legType == leg
            val unlockCost = 400

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(
                        if (isSelected) Color(0x2200E5FF) else Color(0xFF0A0A10),
                        RoundedCornerShape(8.dp)
                    )
                    .border(
                        1.dp,
                        if (isSelected) Color(0xFF00E5FF) else Color(0x33FFFFFF),
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { if (isUnlocked) onLegTypeChanged(leg) }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(leg.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("${leg.designName} | Speed: +${((leg.speedMultiplier-1)*100).toInt()}%", color = Color.LightGray, fontSize = 11.sp)
                }

                if (isUnlocked) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onLegTypeChanged(leg) },
                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF00E5FF)),
                        modifier = Modifier.testTag("select_legs_${leg.id}")
                    )
                } else {
                    Button(
                        onClick = { onPurchaseUnlock("LEG", leg.id, unlockCost) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E2C)),
                        enabled = progress.credits >= unlockCost,
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("unlock_legs_${leg.id}")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color(0xFF00E5FF))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$unlockCost c", color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CPU reactor Core categories
        Text(
            text = "CYBERNETIC CHIPS CPU",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(8.dp))

        CoreType.values().forEach { core ->
            val isUnlocked = progress.isCoreUnlocked(core)
            val isSelected = build.coreType == core
            val unlockCost = 500

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(
                        if (isSelected) Color(0x22FF00FF) else Color(0xFF0A0A10),
                        RoundedCornerShape(8.dp)
                    )
                    .border(
                        1.dp,
                        if (isSelected) Color(0xFFFF00FF) else Color(0x33FFFFFF),
                        RoundedCornerShape(8.dp)
                    )
                    .clickable { if (isUnlocked) onCoreTypeChanged(core) }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(core.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("${core.specialization} | DMG: x${core.damageMultiplier}", color = Color.LightGray, fontSize = 11.sp)
                }

                if (isUnlocked) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onCoreTypeChanged(core) },
                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFFF00FF)),
                        modifier = Modifier.testTag("select_core_${core.id}")
                    )
                } else {
                    Button(
                        onClick = { onPurchaseUnlock("CORE", core.id, unlockCost) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1E2C)),
                        enabled = progress.credits >= unlockCost,
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("unlock_core_${core.id}")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color(0xFFFF00FF))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$unlockCost c", color = Color(0xFFFF00FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Neon Paint customization
        Text(
            text = "NEON DESIGN CUSTOM COSMETICS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val paintPresets = listOf(
                Pair("#00FF66", "#1A1A24") to "Toxic Neon",
                Pair("#00FFFF", "#01011A") to "Cyber Sky",
                Pair("#FF1744", "#0A0103") to "Crimson Void",
                Pair("#FFFF00", "#111100") to "Hazmat Shield",
                Pair("#FF00FF", "#180118") to "Void Spectrum"
            )

            paintPresets.forEach { preset ->
                val isSelected = build.primaryColorHex == preset.first.first
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFF0A0A10), RoundedCornerShape(8.dp))
                        .border(
                            1.dp,
                            if (isSelected) Color.White else Color.Transparent,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onColorsChanged(preset.first.first, preset.first.second) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(android.graphics.Color.parseColor(preset.first.first)))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(preset.second, fontSize = 9.sp, color = Color.White, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun StatProgressBar(label: String, current: Float, max: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.LightGray, fontSize = 10.sp)
            Text(String.format("%.2f", current), color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { (current / max).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = color,
            trackColor = Color(0x22FFFFFF)
        )
    }
}

@Composable
fun UpgradeCardRow(
    title: String,
    currentLvl: Int,
    cost: Int,
    hasCredits: Boolean,
    onUpgrade: () -> Unit,
    testTagSuffix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFF16191D), RoundedCornerShape(12.dp))
            .border(0.5.dp, Color(0x1BFFFFFF), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("Module Level Upgrade: $currentLvl -> ${currentLvl + 1}", color = Color.Gray, fontSize = 11.sp)
        }
        Button(
            onClick = onUpgrade,
            enabled = hasCredits,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF66)),
            shape = RoundedCornerShape(6.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier.testTag("upgrade_button_$testTagSuffix")
        ) {
            Text("UPGRADE [$cost c]", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}





// AI Cognitive Learning Systems Diagnostic View
@Composable
fun AiMonitorScreen(
    aiProfile: AiLearningEngine.ProfileAnalysis,
    historyLogs: List<AiTelemetry>,
    onResetTelemetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .padding(bottom = 56.dp)
    ) {
        Text(
            text = "AI NEURAL LEARNING COGNITION",
            color = Color(0xFF00E5FF),
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("ai_learning_title")
        )
        Text(
            text = "Displays localized offline behavior recognition profile analyses directly calculated in-situ.",
            color = Color.Gray,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Analytical telemetry board Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C0C14)),
            border = BorderStroke(1.dp, Color(0xFF00E5FF))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                     "CLASSIFIED COGNITIVE DISPOSITION",
                    color = Color(0xFF00E5FF),
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = aiProfile.playstyle,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.testTag("ai_classified_disposition")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = aiProfile.behaviorSummary,
                    color = Color.LightGray,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalGauge(title = "KINETIC AGGRESSION METRIC", score = aiProfile.aggressionScore, color = Color.Red)
                HorizontalGauge(title = "TACTICAL MOBILITY MATRIX", score = aiProfile.mobilityScore, color = Color(0xFF00FF66))
                HorizontalGauge(title = "SHIELD DEFENSIVE BUFFER RATIO", score = aiProfile.defenseScore, color = Color(0xFF00E5FF))

                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CHALLENGE MULTIPLIER: ${String.format("%.2f", aiProfile.tacticalComplexity)}x", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("RECOMMENDED TASK: ${aiProfile.recommendedChallenge}", color = Color(0xFFFF9100), fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("BEHAVIOR HISTORIC SENSORS", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                text = "CLEAR CACHE",
                color = Color.Red,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clickable { onResetTelemetry() }
                    .testTag("clear_telemetry_button")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (historyLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF0A0A10), RoundedCornerShape(8.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Zero telemetry logs generated yet. Engage in arena simulations to feed neural caches.", color = Color.Gray, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(historyLogs) { log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0A0A10), RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFF1E1E2C), RoundedCornerShape(6.dp))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SESSION PRESET: ${log.weaponSelectedId.uppercase()}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                "Shots: ${log.totalShotsFired} | Dashes: ${log.totalDashesTriggered} | HpLost: ${log.healthLost.toInt()}",
                                color = Color.LightGray,
                                fontSize = 10.sp
                            )
                        }
                        Text(
                            text = log.playstyleClassified,
                            color = Color(0xFF00FF66),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HorizontalGauge(title: String, score: Int, color: Color) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = Color.Gray, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
            Text("$score/100", color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
            color = color,
            trackColor = Color(0x22FFFFFF)
        )
    }
}


// Missions, Battle Pass & Studios Showcase panel
@Composable
fun BattlePassProfileScreen(
    progress: PlayerProgress
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 56.dp)
    ) {
        // Dynamic offline Battle Pass Tracker
        Text(
            text = "OFFLINE SEASON BATTLE PASS",
            color = Color(0xFFFF00FF),
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("battle_pass_title")
        )
        Text(
            text = "Acquire combat points in simulation matrices to unlock cosmetics and hardware parts.",
            color = Color.Gray,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C0710)),
            border = BorderStroke(1.dp, Color(0xFFFF00FF))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SEASON QUANTUM REFORGES", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("TIER ${progress.battlePassTier}", color = Color(0xFFFF00FF), fontSize = 16.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace, modifier = Modifier.testTag("battle_pass_tier_tier"))
                }

                Spacer(modifier = Modifier.height(12.dp))

                val bpXpRatio = progress.battlePassXp.toFloat() / progress.nextTierXpRequired.toFloat()
                LinearProgressIndicator(
                    progress = { bpXpRatio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFFF00FF),
                    trackColor = Color(0x33FF00FF)
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("COMPENSATION: ${progress.battlePassXp}/${progress.nextTierXpRequired} XP", color = Color.LightGray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    Text("Next Tier reward: Neon Catalyst +100 Credits", color = Color.Gray, fontSize = 10.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Rewards listing
                Text("TIER REWARDS HISTORY STATUS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))

                listOf(
                    Triple(1, "Neon Catalyst Paint Schema", "UNLOCKED BY BIRTH"),
                    Triple(2, "Vapor-Z Laser Core Blueprint", if (progress.battlePassTier >= 2) "DEPLOYED IN SHOP" else "LOCK: GATHER XP"),
                    Triple(3, " crawler tracks chassis tier", if (progress.battlePassTier >= 3) "DEPLOYED IN SHOP" else "LOCK: GATHER XP"),
                    Triple(4, "Stardust Plasma Cannons unlock", if (progress.battlePassTier >= 4) "DEPLOYED IN SHOP" else "LOCK: GATHER XP"),
                    Triple(5, "Spectre smart missle launch keys", if (progress.battlePassTier >= 5) "DEPLOYED IN SHOP" else "LOCK: GATHER XP")
                ).forEach { reward ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(Color(0xFF08040A), RoundedCornerShape(4.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("TIER ${reward.first} | ${reward.second}", color = Color.White, fontSize = 11.sp)
                        Text(
                            text = reward.third,
                            color = if (reward.third.contains("UNLOCKED") || reward.third.contains("DEPLOYED")) Color(0xFF00FF66) else Color.Gray,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // High scores & performance missions
        Text("TACTICAL PILOT CHALLENGES", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.height(8.dp))

        ChallengeMissionRow(
            label = "COSMIC PEAK SCORE RECORD",
            currentVal = progress.highCombatScore,
            targetVal = 5000,
            unit = "pts",
            reward = "200 Credits"
        )
        ChallengeMissionRow(
            label = "HOSTILE MECH DISINTEGRATION TARGET",
            currentVal = progress.totalEnemiesDefeated,
            targetVal = 100,
            unit = "units",
            reward = "300 Credits"
        )

        Spacer(modifier = Modifier.height(20.dp))

        // AndishCore Studios Showcase credits
        Card(
            modifier = Modifier.fillMaxWidth().testTag("studio_credits_card"),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0A10)),
            border = BorderStroke(1.dp, Color(0xFF1E1E2C))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "ENGINE SPECIFICATION INTEL",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "MECH//CORE: ASCENSION",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                     "Developed by: AndishCore Studios\n" +
                     "Founder Architect: Majid Andishmandzadeh\n" +
                     "System Architecture: WebMCP Decentralised Multi-Agent System Core v2026",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "All simulations run 100% locally. Safe parameter algorithms prevent client thread interruptions.",
                    color = Color(0xFF00E5FF),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
fun ChallengeMissionRow(label: String, currentVal: Int, targetVal: Int, unit: String, reward: String) {
    val progressRatio = (currentVal.toFloat() / targetVal.toFloat()).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(Color(0xFF16191D), RoundedCornerShape(12.dp))
            .border(0.5.dp, Color(0x1BFFFFFF), RoundedCornerShape(12.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text("Progress: $currentVal/$targetVal $unit | Bounty: $reward", color = Color.Gray, fontSize = 11.sp)
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progressRatio },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = if (progressRatio >= 1.0f) Color(0xFF22D3EE) else Color.LightGray,
                trackColor = Color(0x22FFFFFF)
            )
        }
        if (progressRatio >= 1.0f) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.padding(start = 12.dp))
        } else {
            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Gray, modifier = Modifier.padding(start = 12.dp))
        }
    }
}
