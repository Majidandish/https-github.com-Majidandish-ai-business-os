package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.sandbox.ModularRobotValidationEngine
import com.example.sandbox.SandboxValidationEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SandboxLabScreen(
    currentSandbox: SandboxConfig,
    onApplySettings: (SandboxConfig) -> Unit
) {
    val context = LocalContext.current
    var activeSubTab by remember { mutableStateOf("WORKSHOP") } // "WORKSHOP", "ARENA", "PHYSICS"

    // Load saved mechs list
    var savedBuilds by remember { mutableStateOf<List<ModularMechBuild>>(emptyList()) }
    LaunchedEffect(Unit) {
        savedBuilds = SandboxSaveSystem.loadAllSavedBuilds(context)
    }

    // Active modular assembler model state
    var editingBuild by remember {
        mutableStateOf(
            ModularMechBuild(
                filenameId = "custom_mech_1",
                buildName = "SABRE-V",
                coreType = CoreType.SHIELD_BOOST,
                legType = LegType.BIPEDAL,
                leftWeapon = WeaponType.MINIGUN,
                rightWeapon = WeaponType.PLASMA,
                armorPlating = ArmorPlatingType.TITANIUM_ALLOY,
                aiBehaviorChip = AIBehaviorChip.DEFENDER
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF040608))
    ) {
        // Lab Head Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C0E12))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "TG-OMNIOS COGNITIVE SANDBOX",
                    color = Color(0xFF22D3EE),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.testTag("sandbox_lab_header_title")
                )
                Text(
                    text = "MODULAR ROBOT ASSEMBLY & LIVE EMULATION PLATFORM",
                    color = Color.Gray,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Sub Tabs Selector Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111418))
                .border(0.5.dp, Color(0x1BFFFFFF))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("WORKSHOP", "🤖 WORKSHOP", "Build & Calibrate Modular Mechs"),
                Triple("ARENA", "⚔️ LIVE SIMULATOR", "Test Weapon Physics & Behaviors"),
                Triple("PHYSICS", "⚙️ PARAMS MATRIX", "Calibrate Physical Constants")
            ).forEach { (tabId, label, desc) ->
                val isSel = activeSubTab == tabId
                Button(
                    onClick = { activeSubTab = tabId },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSel) Color(0xFF22D3EE) else Color(0xFF1A1D23)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sandbox_subtab_$tabId")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = label,
                            color = if (isSel) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Content Display Switch Box
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSubTab) {
                "WORKSHOP" -> {
                    ModularWorkshopContainer(
                        build = editingBuild,
                        savedBuilds = savedBuilds,
                        onBuildChanged = { editingBuild = it },
                        onSaveBuild = { build ->
                            SandboxSaveSystem.saveBuild(context, build)
                            savedBuilds = SandboxSaveSystem.loadAllSavedBuilds(context)
                        },
                        onDeleteBuild = { id ->
                            SandboxSaveSystem.deleteBuild(context, id)
                            savedBuilds = SandboxSaveSystem.loadAllSavedBuilds(context)
                        },
                        onTestInArena = { build ->
                            editingBuild = build
                            activeSubTab = "ARENA"
                        }
                    )
                }
                "ARENA" -> {
                    SandboxTestArenaContainer(
                        build = editingBuild,
                        sandbox = currentSandbox
                    )
                }
                "PHYSICS" -> {
                    SandboxPhysicsParamsContainer(
                        currentSandbox = currentSandbox,
                        onApplySettings = onApplySettings
                    )
                }
            }
        }
    }
}

/**
 * 1. WORKSHOP CONTAINER - Live Robot Creator Hangar
 */
@Composable
fun ModularWorkshopContainer(
    build: ModularMechBuild,
    savedBuilds: List<ModularMechBuild>,
    onBuildChanged: (ModularMechBuild) -> Unit,
    onSaveBuild: (ModularMechBuild) -> Unit,
    onDeleteBuild: (String) -> Unit,
    onTestInArena: (ModularMechBuild) -> Unit
) {
    var robotNameInput by remember(build) { mutableStateOf(build.buildName) }
    var showSavedDrawer by remember { mutableStateOf(false) }
    val validation = remember(build) { ModularRobotValidationEngine.validateModularBuild(build) }
    val scrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(14.dp)
                .padding(bottom = 24.dp)
        ) {
            // Mech Name input block
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = robotNameInput,
                    onValueChange = {
                        robotNameInput = it
                        onBuildChanged(build.copy(buildName = it))
                    },
                    label = { Text("MECH PROJECT NAME", color = Color.Gray, fontSize = 9.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("sandbox_mech_name_field"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF22D3EE),
                        unfocusedBorderColor = Color(0x33FFFFFF),
                        focusedContainerColor = Color(0xFF0F1115),
                        unfocusedContainerColor = Color(0xFF0F1115)
                    ),
                    shape = RoundedCornerShape(8.dp)
                )

                Button(
                    onClick = { showSavedDrawer = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("sandbox_load_drawer_trigger")
                ) {
                    Icon(Icons.Default.List, contentDescription = "Load Saved", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CATALOG", color = Color.White, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hologram Display Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .background(Color(0xFF06090F), RoundedCornerShape(12.dp))
                    .border(BorderStroke(1.dp, Color(0xFF1E293B)), RoundedCornerShape(12.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Live Holographic schematic drawing viewport
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .background(Color(0xFF010204), RoundedCornerShape(8.dp))
                        .border(BorderStroke(0.5.dp, Color(0xFF22D3EE).copy(alpha = 0.3f)), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Drawing scanning grid logic
                        val density = 25f
                        for (i in 0..(size.height / density).toInt()) {
                            drawLine(
                                color = Color(0x0622D3EE),
                                start = Offset(0f, i * density),
                                end = Offset(size.width, i * density),
                                strokeWidth = 0.5f
                            )
                        }
                        for (i in 0..(size.width / density).toInt()) {
                            drawLine(
                                color = Color(0x0622D3EE),
                                start = Offset(i * density, 0f),
                                end = Offset(i * density, size.height),
                                strokeWidth = 0.5f
                            )
                        }

                        // Drawing central platform base line
                        drawLine(
                            color = Color(0xFF1E293B),
                            start = Offset(20f, size.height - 40f),
                            end = Offset(size.width - 20f, size.height - 40f),
                            strokeWidth = 2f
                        )

                        // Render Mech layout centered in viewport (X center: width/2 - 24, Y: center - 24)
                        val drawX = size.width / 2f - 24f
                        val drawY = size.height / 2f - 30f

                        // Draw schematic projection halo rings
                        drawCircle(
                            color = Color(0x0922D3EE),
                            radius = 65f,
                            center = Offset(size.width / 2f, size.height / 2f - 10f),
                            style = Stroke(width = 1f)
                        )

                        drawModularMechCanvas(build, drawX, drawY, facingRight = true, pulse = true)
                    }

                    // Floating label indicators
                    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                        Text(
                            text = "DIAGNOSTIC HOLOGRAPHIC BLUEPRINT",
                            color = Color(0xFF22D3EE).copy(alpha = 0.8f),
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        Text(
                            text = "GRID CALIBRATED OK",
                            color = Color(0xFF00FF66).copy(alpha = 0.7f),
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.align(Alignment.BottomEnd)
                        )
                    }
                }

                // Dynamic calculations layout side panel
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceAround
                ) {
                    Text(
                        text = "HYPER-ESTIMATED INTEGRATED STATS",
                        color = Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    StatMetricPill("ARMOR CAP", "${build.calculatedMaxHp.toInt()} HP", Color(0xFFE11D48), (build.calculatedMaxHp - 100f) / 300f)
                    StatMetricPill("SHIELD MAX", "${build.calculatedMaxShield.toInt()} SP", Color(0xFF22D3EE), (build.calculatedMaxShield - 90f) / 200f)
                    StatMetricPill("VELOCITY", String.format("%.1f m/s", build.calculatedSpeed), Color(0xFFFBBF24), (build.calculatedSpeed - 2.0f) / 8.0f)
                    StatMetricPill("COMPUTED MASS", "${build.calculatedWeightTons} TONS", Color(0xFFA855F7), (build.calculatedWeightTons - 100f) / 200f)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // SLOTS ASSEMBLY ROW SELECTORS
            Text("ATTACHMENT SECTORS (TAP PARTS TO SNAP DESIGN)", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(6.dp))

            // Core REACTOR selection tabs layout
            AssemblySelectionCluster(
                title = "CORE PRE-REACTOR MATRIX",
                tag = "reactor_selector",
                items = CoreType.values().map { it.name to it.name.replace("_", " ") },
                selectedId = build.coreType.name,
                onSelected = { onBuildChanged(build.copy(coreType = CoreType.valueOf(it))) }
            )

            // Leg selection tabs layout
            AssemblySelectionCluster(
                title = "MOTION TRACTION THRUSTERS",
                tag = "track_selector",
                items = LegType.values().map { it.name to it.name },
                selectedId = build.legType.name,
                onSelected = { onBuildChanged(build.copy(legType = LegType.valueOf(it))) }
            )

            // Armor layer selection tabs layout
            AssemblySelectionCluster(
                title = "ARMOR PLATING LAYERS",
                tag = "armor_selector",
                items = ArmorPlatingType.values().map { it.name to it.displayName },
                selectedId = build.armorPlating.name,
                onSelected = { onBuildChanged(build.copy(armorPlating = ArmorPlatingType.valueOf(it))) }
            )

            // Left Weapons selector tabs layout
            AssemblySelectionCluster(
                title = "LEFT ARM HARNESS LAUNCHER",
                tag = "left_weapon_selector",
                items = WeaponType.values().map { it.name to it.name },
                selectedId = build.leftWeapon.name,
                onSelected = { onBuildChanged(build.copy(leftWeapon = WeaponType.valueOf(it))) }
            )

            // Right Weapons selector tabs layout
            AssemblySelectionCluster(
                title = "RIGHT ARM HARNESS LAUNCHER",
                tag = "right_weapon_selector",
                items = WeaponType.values().map { it.name to it.name },
                selectedId = build.rightWeapon.name,
                onSelected = { onBuildChanged(build.copy(rightWeapon = WeaponType.valueOf(it))) }
            )

            // AI Logic Chip selection tabs layout
            AssemblySelectionCluster(
                title = "COGNITIVE STRATERGY CHIP",
                tag = "ai_processor_selector",
                items = AIBehaviorChip.values().map { it.name to it.displayName },
                selectedId = build.aiBehaviorChip.name,
                onSelected = { onBuildChanged(build.copy(aiBehaviorChip = AIBehaviorChip.valueOf(it))) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // REAL-TIME VALIDATIONS CHECKS MONITOR MONITOR
            Text("BUILT HARDWARE VALIDATIONS MONITOR", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C0E12)),
                border = BorderStroke(1.dp, Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    validation.results.forEach { result ->
                        when (result) {
                            is ModularRobotValidationEngine.RobotValidationResult.Success -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00FF66), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(result.message, color = Color(0xFF00FF66), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                                if (result.synergyBonusText != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(result.synergyBonusText, color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                            is ModularRobotValidationEngine.RobotValidationResult.Warning -> {
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFFF9100), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("[WARNING] ${result.field}: ${result.message}", color = Color(0xFFFF9100), fontSize = 11.sp)
                                }
                            }
                            is ModularRobotValidationEngine.RobotValidationResult.Error -> {
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("[ERROR COMPILE BLOCKED] ${result.field}: ${result.message}", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action Trigger Keys Container
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Save Button
                Button(
                    onClick = {
                        val buildId = "mech_${build.buildName.lowercase().replace(" ", "_")}"
                        val finalBuild = build.copy(
                            filenameId = buildId,
                            lastSavedTimestamp = System.currentTimeMillis()
                        )
                        onSaveBuild(finalBuild)
                    },
                    modifier = Modifier.weight(1f).testTag("sandbox_save_build_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Save")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAVE DESIGN", color = Color.White, fontWeight = FontWeight.Bold)
                }

                // Arena Test Button (Requires valid specs)
                Button(
                    onClick = { onTestInArena(build) },
                    enabled = validation.isValid,
                    modifier = Modifier.weight(1.2f).testTag("sandbox_test_arena_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (validation.isValid) Color(0xFF22D3EE) else Color.DarkGray
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Test", tint = if (validation.isValid) Color.Black else Color.LightGray)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (validation.isValid) "TEST CONSTRUCT" else "COMPILE VALIDATION ERROR",
                        color = if (validation.isValid) Color.Black else Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // SLIDEOUT LOCAL SAVES LIST OVERLAY SHEET Drawer-like effect
        if (showSavedDrawer) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
                    .clickable { showSavedDrawer = false },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.8f)
                        .clickable(enabled = false) {}, // absorbs click on card
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1115)),
                    border = BorderStroke(1.dp, Color(0xFF22D3EE)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "MODULAR MECHS CATALOG",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            IconButton(onClick = { showSavedDrawer = false }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (savedBuilds.isEmpty()) {
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No saved assemblies found. Design and lock some first.", color = Color.Gray, fontSize = 12.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(savedBuilds) { saved ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF16191D), RoundedCornerShape(10.dp))
                                            .border(
                                                0.5.dp,
                                                if (saved.filenameId == build.filenameId) Color(0xFF22D3EE) else Color(0x1BFFFFFF),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                onBuildChanged(saved)
                                                showSavedDrawer = false
                                            }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                saved.buildName,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                "Core: ${saved.coreType.name} | Legs: ${saved.legType.name} | Shield: ${saved.armorPlating.displayName}",
                                                color = Color.Gray,
                                                fontSize = 10.sp
                                            )
                                        }

                                        Row {
                                            // Delete custom save if not default preset
                                            if (!saved.filenameId.startsWith("preset_")) {
                                                IconButton(
                                                    onClick = { onDeleteBuild(saved.filenameId) }
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.8f))
                                                }
                                            }

                                            Button(
                                                onClick = {
                                                    onBuildChanged(saved)
                                                    showSavedDrawer = false
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22D3EE)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text("LOAD", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatMetricPill(label: String, valText: String, color: Color, ratio: Float) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.Gray, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            Text(valText, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
            color = color,
            trackColor = Color(0x1AFFFFFF)
        )
    }
}

@Composable
fun AssemblySelectionCluster(
    title: String,
    tag: String,
    items: List<Pair<String, String>>,
    selectedId: String,
    onSelected: (String) -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(title, color = Color.LightGray, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { (id, name) ->
                val isSel = id == selectedId
                Box(
                    modifier = Modifier
                        .background(if (isSel) Color(0x3B22D3EE) else Color(0xFF16191D), RoundedCornerShape(6.dp))
                        .border(
                            1.dp,
                            if (isSel) Color(0xFF22D3EE) else Color(0x1BFFFFFF),
                            RoundedCornerShape(6.dp)
                        )
                        .clickable { onSelected(id) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("${tag}_${id.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name.uppercase(),
                        color = if (isSel) Color(0xFF22D3EE) else Color.LightGray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

/**
 * 2. LIVE SANDBOX PLAY SIMULATOR ARENA
 */
@Composable
fun SandboxTestArenaContainer(
    build: ModularMechBuild,
    sandbox: SandboxConfig
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Sim states
    var score by remember { mutableStateOf(0) }
    var killsTally by remember { mutableStateOf(0) }
    var simulationTicks by remember { mutableStateOf(0) }
    var fpsTracker by remember { mutableStateOf(60) }

    // Pre-allocated object pools
    val gamePool = remember { GameObjectPools() }

    // Active modular simulation pilot properties
    val validation = remember(build) { ModularRobotValidationEngine.validateModularBuild(build) }
    val appliedSpeed = build.calculatedSpeed * validation.synergySpeedBonus * (sandbox.customPlayerSpeed / 7.0f)
    val appliedMaxHp = build.calculatedMaxHp
    val appliedMaxShield = build.calculatedMaxShield
    val appliedDamage = 20f * validation.synergyDamageBonus * (sandbox.customBaseDamage / 25.0f)

    // Physics Actors states
    var playerHp by remember { mutableStateOf(appliedMaxHp) }
    var playerShield by remember { mutableStateOf(appliedMaxShield) }
    var playerHeat by remember { mutableStateOf(0f) }
    var simulationTextLogs = remember { mutableStateListOf("SIM: Diagnostic telemetry uplinked successfully.", "SIM: Spawned custom assembler construct.") }

    val playerActor = remember {
        CombatActor(
            id = "sandbox_tester",
            x = 200f,
            y = 200f,
            hp = appliedMaxHp,
            maxHp = appliedMaxHp,
            type = "PLAYER"
        )
    }

    val simulatedEnemies = remember { mutableStateListOf<CombatActor>() }
    val floatingLogs = remember { mutableStateListOf<PopText>() }

    // Virtual Input state
    val walkJoystick = remember { VirtualJoystick() }
    var triggerFiringLeft by remember { mutableStateOf(false) }
    var triggerFiringRight by remember { mutableStateOf(false) }
    var userAutopilotMode by remember { mutableStateOf(false) }

    // Dynamic environmental structures
    val platforms = remember {
        listOf(
            Platform(50f, 400f, 300f, 20f),
            Platform(450f, 290f, 280f, 20f),
            Platform(250f, 180f, 320f, 20f)
        )
    }

    // Spawn Enemy method helper
    fun spawnEnemyOfType(type: String) {
        val rx = Random.nextFloat() * 600f + 80f
        val ry = 60f
        val id = "drone_${Random.nextInt(1000)}"
        val act = CombatActor(
            id = id,
            x = rx,
            y = ry,
            hp = if (type == "TANK") 120f else 60f,
            maxHp = if (type == "TANK") 120f else 60f,
            type = type
        )
        simulatedEnemies.add(act)
        simulationTextLogs.add("SPAWN: Enemy unit [${type}] released into simulation quadrant.")
    }

    // Reset loop
    fun resetSimulationArena() {
        gamePool.clearAll()
        simulatedEnemies.clear()
        floatingLogs.clear()
        playerHp = appliedMaxHp
        playerShield = appliedMaxShield
        playerActor.x = 240f
        playerActor.y = 120f
        playerActor.vx = 0f
        playerActor.vy = 0f
        playerHeat = 0f
        score = 0
        killsTally = 0
        simulationTextLogs.clear()
        simulationTextLogs.add("SANDBOX-SIM: Object pools cleared. Reactor reboot complete.")
    }

    // Main 60FPS Game Loop inside a LaunchedEffect
    LaunchedEffect(build) {
        resetSimulationArena()
        var lastTime = System.currentTimeMillis()

        while (true) {
            val delta = System.currentTimeMillis() - lastTime
            lastTime = System.currentTimeMillis()
            fpsTracker = if (delta > 0) (1000 / delta).toInt().coerceIn(10, 60) else 60

            simulationTicks++

            // 1. Natural Heat Dissipation
            if (playerHeat > 0f) {
                playerHeat = (playerHeat - (if (build.aiBehaviorChip == AIBehaviorChip.STATIONARY_TURRET) 1.2f else 0.4f)).coerceAtLeast(0f)
            }

            // 2. Shield Recharge
            if (playerHp > 0f && playerShield < appliedMaxShield) {
                playerShield = min(appliedMaxShield, playerShield + build.calculatedShieldRegen * 0.1f)
            }

            // 3. Automated Scenario-Based Enemy Replenishments
            if (simulatedEnemies.size < 3 && simulationTicks % 150 == 0) {
                val randType = listOf("DRONE", "TANK", "SPIDER").random()
                spawnEnemyOfType(randType)
            }

            // 4. Update Player Controls & Physics
            if (playerHp > 0f) {
                if (userAutopilotMode) {
                    // Neural Auto-pilot logic. Steers toward enemies, executes kiting triggers
                    val nearestEnemy = simulatedEnemies.firstOrNull { it.isActive }
                    if (nearestEnemy != null) {
                        val dx = nearestEnemy.x - playerActor.x
                        val dy = nearestEnemy.y - playerActor.y
                        val dist = sqrt(dx * dx + dy * dy)

                        when (build.aiBehaviorChip) {
                            AIBehaviorChip.RAIDER -> {
                                // Charge close range
                                if (dist > 80f) {
                                    playerActor.vx = dx.sign * appliedSpeed * 0.9f
                                }
                                triggerFiringLeft = simulationTicks % 10 == 0
                                triggerFiringRight = simulationTicks % 15 == 0
                            }
                            AIBehaviorChip.DEFENDER -> {
                                // Keep medium distance
                                if (dist < 180f) {
                                    playerActor.vx = -dx.sign * appliedSpeed * 0.8f
                                } else if (dist > 250f) {
                                    playerActor.vx = dx.sign * appliedSpeed * 0.8f
                                }
                                triggerFiringLeft = simulationTicks % 15 == 0
                                triggerFiringRight = simulationTicks % 25 == 0
                            }
                            AIBehaviorChip.SHADOW_SNIPER -> {
                                // Absolute Sniper long range
                                if (dist < 320f) {
                                    playerActor.vx = -dx.sign * appliedSpeed * 1.1f
                                }
                                triggerFiringLeft = simulationTicks % 35 == 0
                                triggerFiringRight = simulationTicks % 40 == 0
                            }
                            AIBehaviorChip.STATIONARY_TURRET -> {
                                // Completely immobile turret
                                playerActor.vx = 0f
                                triggerFiringLeft = simulationTicks % 6 == 0
                                triggerFiringRight = simulationTicks % 10 == 0
                            }
                        }
                    } else {
                        // Stationary patrol
                        playerActor.vx = sin(simulationTicks * 0.05f) * 2f
                        triggerFiringLeft = false
                        triggerFiringRight = false
                    }
                } else {
                    // Manual Mobile Input driving
                    playerActor.vx = walkJoystick.horizontalInput * appliedSpeed
                    // Gravity offsets
                    if (build.legType == LegType.HOVER) {
                        // Jetpack manual flight
                        playerActor.vy = walkJoystick.verticalInput * appliedSpeed
                    }
                }

                // If not Hover, integrate simple jumping gravity simulation on floor platforms
                if (build.legType != LegType.HOVER) {
                    playerActor.vy += sandbox.customGravity

                    // Floor contact check
                    var spaceOnFloor = false
                    for (plat in platforms) {
                        if (playerActor.x + 24f >= plat.x && playerActor.x + 24f <= plat.x + plat.width) {
                            if (playerActor.y + playerActor.height >= plat.y && playerActor.y + playerActor.height <= plat.y + plat.height) {
                                playerActor.y = plat.y - playerActor.height
                                playerActor.vy = 0f
                                spaceOnFloor = true
                                break
                            }
                        }
                    }

                    // Autopilot jumping
                    if (userAutopilotMode && !spaceOnFloor && simulationTicks % 90 == 0) {
                        playerActor.vy = -7f
                    }
                }

                // Update displacement
                playerActor.x += playerActor.vx
                playerActor.y += playerActor.vy

                // Clamp to screen boundaries
                playerActor.x = playerActor.x.coerceIn(0f, 750f)
                playerActor.y = playerActor.y.coerceIn(0f, 450f)
            }

            // 5. Trigger Player Left and Right weapon fire
            val leftCooldown = (build.leftWeapon.baseFireDelayMs / 16).coerceAtLeast(1L).toInt()
            val rightCooldown = (build.rightWeapon.baseFireDelayMs / 16).coerceAtLeast(1L).toInt()

            fun fireWeaponArm(isLeftArm: Boolean, weapon: WeaponType) {
                if (playerHeat > 90f) return // Overheated

                val projectile = gamePool.obtainProjectile()
                if (projectile != null) {
                    val angleOffset = if (isLeftArm) -0.05f else 0.05f
                    val muzzleY = playerActor.y + 15f
                    val muzzleX = if (isLeftArm) playerActor.x else playerActor.x + 40f

                    projectile.x = muzzleX
                    projectile.y = muzzleY
                    projectile.isPlayer = true
                    projectile.damage = appliedDamage * (weapon.baseDamage / 25f)
                    projectile.radius = if (weapon == WeaponType.PLASMA) 12f else 6f
                    projectile.isActive = true

                    // Aim vector towards nearest enemy, or facing forward
                    val nearest = simulatedEnemies.firstOrNull { it.isActive }
                    if (nearest != null) {
                        val ang = atan2(nearest.y + 16f - muzzleY, nearest.x + 16f - muzzleX) + angleOffset
                        projectile.vx = cos(ang) * 9.5f
                        projectile.vy = sin(ang) * 9.5f
                    } else {
                        projectile.vx = 9.5f
                        projectile.vy = 0f
                    }

                    when (weapon) {
                        WeaponType.MINIGUN -> {
                            projectile.colorHex = "#22D3EE"
                            playerHeat += 1.8f
                        }
                        WeaponType.PLASMA -> {
                            projectile.colorHex = "#FBBF24"
                            playerHeat += 4.5f
                        }
                        WeaponType.LASER -> {
                            projectile.colorHex = "#22D3EE"
                            projectile.vx *= 1.4f
                            projectile.vy *= 1.4f
                            playerHeat += 0.8f
                        }
                        WeaponType.RAILGUN -> {
                            projectile.colorHex = "#EC4899"
                            projectile.damage *= 1.8f
                            playerHeat += 15.0f
                        }
                        WeaponType.MISSILE -> {
                            projectile.colorHex = "#EF4444"
                            playerHeat += 6.0f
                        }
                    }
                }
            }

            if (playerHp > 0f) {
                if (triggerFiringLeft && simulationTicks % leftCooldown == 0) {
                    fireWeaponArm(isLeftArm = true, build.leftWeapon)
                }
                if (triggerFiringRight && simulationTicks % rightCooldown == 0) {
                    fireWeaponArm(isLeftArm = false, build.rightWeapon)
                }
            }

            // 6. Update Projectile physics & collision hit detections
            val projectilesList = gamePool.getActiveProjectiles()
            projectilesList.forEach { proj ->
                proj.x += proj.vx
                proj.y += proj.vy

                // Boundary wipe
                if (proj.x < 0f || proj.x > 800f || proj.y < 0f || proj.y > 500f) {
                    proj.isActive = false
                } else {
                    // Check Collisions
                    if (proj.isPlayer) {
                        // Collides with Simulated Enemies
                        simulatedEnemies.forEach { enemy ->
                            if (enemy.isActive) {
                                val dx = proj.x - (enemy.x + enemy.width / 2f)
                                val dy = proj.y - (enemy.y + enemy.height / 2f)
                                val dist = sqrt(dx * dx + dy * dy)
                                if (dist < 26f) {
                                    // Bullet strike!
                                    enemy.hp -= proj.damage
                                    proj.isActive = false

                                    // Spawn Spark Particles
                                    repeat(5) {
                                        val sparKey = gamePool.obtainParticle()
                                        if (sparKey != null) {
                                            sparKey.x = proj.x
                                            sparKey.y = proj.y
                                            sparKey.vx = (Random.nextFloat() - 0.5f) * 6f
                                            sparKey.vy = (Random.nextFloat() - 0.5f) * 6f
                                            sparKey.color = Color(0xFFFBBF24)
                                            sparKey.size = 3.5f
                                            sparKey.life = 0
                                            sparKey.maxLife = 18
                                            sparKey.isActive = true
                                        }
                                    }

                                    // Feed battle logs text
                                    if (enemy.hp <= 0f) {
                                        enemy.isActive = false
                                        killsTally++
                                        score += 350
                                        simulationTextLogs.add("DEFEAT: Hostile unit ${enemy.id} disintegrated. Record calibrated (+350 XP).")
                                    }
                                }
                            }
                        }
                    } else {
                        // Enemy project strikes player Custom Mech
                        if (playerHp > 0f) {
                            val dx = proj.x - (playerActor.x + 24f)
                            val dy = proj.y - (playerActor.y + 24f)
                            val dist = sqrt(dx * dx + dy * dy)
                            if (dist < 28f) {
                                proj.isActive = false
                                val dmg = proj.damage

                                // Apply first to energy shields
                                if (playerShield > 0f) {
                                    playerShield -= dmg
                                    if (playerShield < 0f) {
                                        playerHp += playerShield // subtract excess
                                        playerShield = 0f
                                        simulationTextLogs.add("SHIELD COMPRESSED: Energy shields fully exhausted! Hull plating targeted.")
                                    }
                                } else {
                                    playerHp -= dmg
                                }

                                if (playerHp < 0f) {
                                    playerHp = 0f
                                    simulationTextLogs.add("FATAL FAILURE: Custom Mech cockpit cracked! Initiating safety eject protocol.")
                                }
                            }
                        }
                    }
                }
            }

            // 7. Update enemy AI movements & projectiles dispatching
            simulatedEnemies.forEach { enemy ->
                if (enemy.isActive) {
                    EnemyAISystem.updateEnemyActor(
                        enemy = enemy,
                        player = playerActor,
                        sandbox = sandbox,
                        platforms = platforms,
                        currentTime = System.currentTimeMillis(),
                        pool = gamePool,
                        arenaWidth = 800f,
                        arenaHeight = 500f
                    )
                }
            }

            // Clean up inactive enemies from list in batches
            val it = simulatedEnemies.iterator()
            while (it.hasNext()) {
                val e = it.next()
                if (!e.isActive) {
                    it.remove()
                }
            }

            delay(16) // ~60 FPS
        }
    }

    // View layout
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        // Hud Status Metrics Frame
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C0E12), RoundedCornerShape(10.dp))
                .border(BorderStroke(0.5.dp, Color(0xFF22D3EE).copy(alpha = 0.4f)), RoundedCornerShape(10.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(
                    text = "PILOT LAB: ${build.buildName.uppercase()}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "CHIP DETECTED: [${build.aiBehaviorChip.displayName.uppercase()}]",
                    color = Color(0xFFA855F7),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "ACTIVE PROJECTILES: ${gamePool.getActiveProjectiles().size}/${GameObjectPools.MAX_PROJECTILES}",
                    color = Color.Gray,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Score metric
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SIM SCORE", color = Color.Gray, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                    Text("$score", color = Color(0xFF00FF66), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                // Victory tally metrics
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("KILLS UNIT", color = Color.Gray, fontSize = 7.sp, fontFamily = FontFamily.Monospace)
                    Text("$killsTally", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
                // Visual Real-time Frame Estimator Pill
                Box(
                    modifier = Modifier
                        .background(Color(0xFF1E293B), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text("$fpsTracker FPS", color = Color(0xFF00FF66), fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Large Simulation Canvas Block
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(BorderStroke(1.dp, Color(0x33FFFFFF)), RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF010203))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (!userAutopilotMode) {
                                walkJoystick.onStart(offset)
                            }
                        },
                        onDrag = { _, dragAmount ->
                            if (!userAutopilotMode) {
                                val np = walkJoystick.activePointer + dragAmount
                                walkJoystick.onDrag(np)
                            }
                        },
                        onDragEnd = {
                            walkJoystick.onRelease()
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Grid architectural lines
                val matrix = 40f
                for (i in 0..(size.height / matrix).toInt()) {
                    drawLine(
                        color = Color(0x06FFFFFF),
                        start = Offset(0f, i * matrix),
                        end = Offset(size.width, i * matrix),
                        strokeWidth = 0.5f
                    )
                }
                for (i in 0..(size.width / matrix).toInt()) {
                    drawLine(
                        color = Color(0x06FFFFFF),
                        start = Offset(i * matrix, 0f),
                        end = Offset(i * matrix, size.height),
                        strokeWidth = 0.5f
                    )
                }

                // Platforms
                platforms.forEach { plat ->
                    drawRect(Color(0xFF16191D), Offset(plat.x, plat.y), Size(plat.width, plat.height))
                    drawRect(Color(0xFFA855F7), Offset(plat.x, plat.y), Size(plat.width, 2f)) // Glow line
                }

                // Render customized user mech
                if (playerHp > 0f) {
                    // Draw player modular construct
                    drawModularMechCanvas(build, playerActor.x, playerActor.y, facingRight = (playerActor.vx >= 0f))
                    
                    // Render player health/shield meters above cockpit
                    val healthRatio = playerHp / appliedMaxHp
                    val shieldRatio = playerShield / appliedMaxShield

                    // Black base
                    drawRect(Color(0x77000000), Offset(playerActor.x - 4f, playerActor.y - 16f), Size(56f, 5f))
                    // Health progress green
                    drawRect(Color(0xFF00FF66), Offset(playerActor.x - 4f, playerActor.y - 16f), Size(56f * healthRatio, 2.5f))
                    // Shield progress blue
                    drawRect(Color(0xFF22D3EE), Offset(playerActor.x - 4f, playerActor.y - 13.5f), Size(56f * shieldRatio, 2.5f))
                }

                // Render spawned enemies
                simulatedEnemies.forEach { enemy ->
                    if (enemy.isActive) {
                        drawEnemyMech(enemy)
                    }
                }

                // Pre-allocated active projectiles bullets
                gamePool.getActiveProjectiles().forEach { proj ->
                    drawCircle(
                        color = Color(android.graphics.Color.parseColor(proj.colorHex)),
                        radius = proj.radius,
                        center = Offset(proj.x, proj.y)
                    )
                }

                // Render visual sparks
                gamePool.getActiveParticles().forEach { spar ->
                    if (spar.isActive) {
                        drawCircle(
                            color = spar.color.copy(alpha = spar.alpha),
                            radius = spar.size,
                            center = Offset(spar.x, spar.y)
                        )
                    }
                }

                // If shooting is active on either arm, render simulated laser projection guide lines
                if (triggerFiringLeft && playerHp > 0f) {
                    drawCircle(Color(0xFFEF4444), 4f, Offset(playerActor.x, playerActor.y + 15f))
                }
                if (triggerFiringRight && playerHp > 0f) {
                    drawCircle(Color(0xFFEF4444), 4f, Offset(playerActor.x + 40f, playerActor.y + 15f))
                }

                // Render virtual analog joystick visuals on user touch start
                if (walkJoystick.isDragging && !userAutopilotMode) {
                    drawCircle(
                        color = Color(0x3322D3EE),
                        radius = 45f,
                        center = walkJoystick.baseCenter
                    )
                    drawCircle(
                        color = Color(0xFF22D3EE),
                        radius = 16f,
                        center = walkJoystick.activePointer
                    )
                }
            }

            // Game over alert box overlay
            if (playerHp <= 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xD2030406)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "TACTICAL SIMULATION COLLAPSE",
                            color = Color(0xFFEF4444),
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.testTag("sandbox_arena_collapsed_text")
                        )
                        Text(
                            "Chassis disintegrated or core heat reactor failure.",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Button(
                            onClick = { resetSimulationArena() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("REBOOT SIMULATION MACHINE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Pilot manual instructions label overlay overlay
            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                Column(modifier = Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
                    Text(
                        "CORE TEMP REACTOR",
                        color = if (playerHeat > 80f) Color.Red else Color.Gray,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    LinearProgressIndicator(
                        progress = { playerHeat / 100f },
                        color = if (playerHeat > 80f) Color.Red else Color(0xFFFBBF24),
                        trackColor = Color(0x22FFFFFF),
                        modifier = Modifier.width(90.dp).height(4.dp).clip(CircleShape)
                    )
                    if (playerHeat > 90f) {
                        Text("OVERHEATED", color = Color.Red, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Autopilot Indicator Badge
                if (userAutopilotMode) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart),
                        color = Color(0xFF8B5CF6).copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, Color(0xFF8B5CF6)),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("AUTOPILOT UPLINK ENGAGED", color = Color(0xFF8B5CF6), fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // INPUT PANEL: TRIGGER SWITCHES, AUTOPILOT BUTTONS, SPAWN COMMANDS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Autopilot Neural uplink switch
            Button(
                onClick = {
                    userAutopilotMode = !userAutopilotMode
                    triggerFiringLeft = false
                    triggerFiringRight = false
                },
                modifier = Modifier.weight(1f).testTag("sandbox_autopilot_toggle"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (userAutopilotMode) Color(0xFF8B5CF6) else Color(0xFF1E293B)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (userAutopilotMode) "⚙️ AUTOPILOT ACTIVE" else "🎮 MANUAL DRIVE",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            // Quick reset field button
            Button(
                onClick = { resetSimulationArena() },
                modifier = Modifier.testTag("sandbox_arena_reset_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset Arena", tint = Color.White)
                Text("RESET", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Weapons trigger launchers UI (Only if not autopilot)
        if (!userAutopilotMode && playerHp > 0f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left arm trigger launcher toggle
                Button(
                    onClick = { triggerFiringLeft = !triggerFiringLeft },
                    modifier = Modifier.weight(1f).testTag("sandbox_left_arm_trigger"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (triggerFiringLeft) Color(0xFF22D3EE) else Color(0x2B22D3EE)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "[L-ARM]: ${if (triggerFiringLeft) "ARMED CONTINUOUS FIRE" else "TAP WRIST EMIT"}",
                        color = if (triggerFiringLeft) Color.Black else Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Right arm trigger launcher toggle
                Button(
                    onClick = { triggerFiringRight = !triggerFiringRight },
                    modifier = Modifier.weight(1f).testTag("sandbox_right_arm_trigger"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (triggerFiringRight) Color(0xFFEC4899) else Color(0x2BEC4899)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        "[R-ARM]: ${if (triggerFiringRight) "ARMED CONTINUOUS FIRE" else "TAP WRIST EMIT"}",
                        color = if (triggerFiringRight) Color.Black else Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Diagnostic logs tracking history list (2 rows high)
        Text("SANDBOX STEREOSCOPIC LOGS RECORDR", color = Color.LightGray, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp)
                .background(Color(0xFF07080B), RoundedCornerShape(6.dp))
                .border(BorderStroke(0.5.dp, Color(0x33FFFFFF)), RoundedCornerShape(6.dp))
                .padding(6.dp),
            reverseLayout = true
        ) {
            items(simulationTextLogs.asReversed()) { log ->
                Text(
                    text = ">> $log",
                    color = when {
                        log.contains("SPAWN") -> Color(0xFFFBBF24)
                        log.contains("DEFEAT") -> Color(0xFF00FF66)
                        log.contains("FATAL") -> Color(0xFFEF4444)
                        else -> Color.LightGray
                    },
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

/**
 * 3. PHYSICS CONSTANTS CALIBRATION ADJUSTERS PANEL
 */
@Composable
fun SandboxPhysicsParamsContainer(
    currentSandbox: SandboxConfig,
    onApplySettings: (SandboxConfig) -> Unit
) {
    var gravityStr by remember { mutableStateOf(currentSandbox.customGravity.toString()) }
    var baseDamageStr by remember { mutableStateOf(currentSandbox.customBaseDamage.toString()) }
    var spawnRateStr by remember { mutableStateOf(currentSandbox.customEnemyRate.toString()) }
    var playerSpeedStr by remember { mutableStateOf(currentSandbox.customPlayerSpeed.toString()) }
    var enemySpeedStr by remember { mutableStateOf(currentSandbox.customEnemySpeed.toString()) }

    var validationLog by remember { mutableStateOf<List<SandboxValidationEngine.ValidationResult>>(emptyList()) }
    var successfullyApplied by remember { mutableStateOf(false) }

    // Run verification on changing variables
    LaunchedEffect(gravityStr, baseDamageStr, spawnRateStr, playerSpeedStr, enemySpeedStr) {
        val (_, results) = SandboxValidationEngine.validateConfig(
            gravityStr, baseDamageStr, spawnRateStr, playerSpeedStr, enemySpeedStr
        )
        validationLog = results
        successfullyApplied = false
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 24.dp)
    ) {
        Text(
            text = "PHYSICAL ENVIRONMENTAL CONSTANTS",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "These properties govern the global physics laws computed during simulator iterations.",
            color = Color.Gray,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Inputs Layout
        SandboxInputField(
            label = "GRAVITY CALIBRATION COEFFICIENT",
            value = gravityStr,
            onValueChange = { gravityStr = it },
            description = "Downwards acceleration scale. Standard benchmark is 0.4.",
            placeholder = "0.4",
            tag = "sandbox_gravity_input"
        )

        SandboxInputField(
            label = "ARMAMENT BASE COEFFICIENT",
            value = baseDamageStr,
            onValueChange = { baseDamageStr = it },
            description = "Standard projectile base punch coefficient. Standard is 25.0.",
            placeholder = "25.0",
            tag = "sandbox_damage_input"
        )

        SandboxInputField(
            label = "HOSTILE WAVE MULTIPLIER",
            value = spawnRateStr,
            onValueChange = { spawnRateStr = it },
            description = "Threat replication frequency index. Standard is 1.0.",
            placeholder = "1.0",
            tag = "sandbox_spawn_rate_input"
        )

        SandboxInputField(
            label = "PILOT CHASSIS VECTOR SCALE",
            value = playerSpeedStr,
            onValueChange = { playerSpeedStr = it },
            description = "Absolute pilot translation movement limit. Standard is 7.0.",
            placeholder = "7.0",
            tag = "sandbox_player_speed_input"
        )

        SandboxInputField(
            label = "OPPONENT TRACKING VECTOR SPEED",
            value = enemySpeedStr,
            onValueChange = { enemySpeedStr = it },
            description = "In-situ hostile pursuer thrust velocity. Standard is 4.0.",
            placeholder = "4.0",
            tag = "sandbox_enemy_speed_input"
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Calibration logs
        Text("CALIBRATION CHECKS REPORT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.height(6.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1115)),
            border = BorderStroke(1.dp, Color(0xFF1E293B))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (validationLog.all { it is SandboxValidationEngine.ValidationResult.Success }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00FF66))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("All physics constants comply with safety parameters.", color = Color(0xFF00FF66), fontSize = 11.sp)
                    }
                } else {
                    validationLog.forEach { res ->
                        when (res) {
                            is SandboxValidationEngine.ValidationResult.Error -> {
                                BulletDiagnosticRow(icon = Icons.Default.Close, color = Color.Red, label = res.fieldName, text = res.message)
                            }
                            is SandboxValidationEngine.ValidationResult.Warning -> {
                                BulletDiagnosticRow(icon = Icons.Default.Warning, color = Color(0xFFFF9100), label = res.fieldName, text = res.message)
                            }
                            else -> {}
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val blockTransmit = validationLog.any { it is SandboxValidationEngine.ValidationResult.Error }

        Button(
            onClick = {
                val (valConfig, _) = SandboxValidationEngine.validateConfig(
                    gravityStr, baseDamageStr, spawnRateStr, playerSpeedStr, enemySpeedStr
                )
                if (valConfig != null) {
                    onApplySettings(valConfig)
                    successfullyApplied = true
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("apply_sandbox_config_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (blockTransmit) Color.DarkGray else Color(0xFF22D3EE)
            ),
            enabled = !blockTransmit,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = if (blockTransmit) "CALIBRATION ERROR DETECTED" else "DEPLOY PHYSICAL MUTATIONS",
                color = if (blockTransmit) Color.LightGray else Color.Black,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        AnimatedVisibility(
            visible = successfullyApplied,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                color = Color(0xFF00FF66).copy(alpha = 0.12f),
                border = BorderStroke(0.5.dp, Color(0xFF00FF66)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "SPEC TRANSMITTED: Physics calibrations deployed.",
                    color = Color(0xFF00FF66),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(10.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * High-performance, highly custom drawing routine for the Modular Mech
 */
fun DrawScope.drawModularMechCanvas(
    build: ModularMechBuild,
    px: Float,
    py: Float,
    facingRight: Boolean,
    pulse: Boolean = false
) {
    val primColor = Color(android.graphics.Color.parseColor(build.primaryColorHex))
    val secColor = Color(android.graphics.Color.parseColor(build.secondaryColorHex))

    val dirX = if (facingRight) 1f else -1f
    val elapsedPulse = if (pulse) abs(sin(System.currentTimeMillis() * 0.003f)) * 0.35f else 0f

    // 1. Core reactor body
    drawRoundRect(
        color = secColor,
        topLeft = Offset(px + 8f, py + 12f),
        size = Size(32f, 20f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
    )

    // Fusion reactor center eye core glowing
    drawCircle(
        color = primColor.copy(alpha = 0.65f + elapsedPulse),
        radius = 7f,
        center = Offset(px + 24f, py + 22f)
    )
    drawCircle(
        color = Color.White,
        radius = 3f,
        center = Offset(px + 24f, py + 22f)
    )

    // Core Type Indicator overlays
    when (build.coreType) {
        CoreType.SHIELD_BOOST -> {
            // Circle ring glow
            drawCircle(
                color = Color(0xFF22D3EE),
                radius = 16f,
                center = Offset(px + 24f, py + 22f),
                style = Stroke(width = 1.2f)
            )
        }
        CoreType.FOCUS_MATRIX -> {
            // Cyber sensory laser lens indicator light
            drawLine(
                color = Color(0xFF00FF66),
                start = Offset(px + 24f, py + 22f),
                end = Offset(px + 24f + (15f * dirX), py + 22f),
                strokeWidth = 1f
            )
        }
        CoreType.OVERCHARGE -> {
            // Gold power lines radiating
            drawLine(Color(0xFFFBBF24), Offset(px + 10f, py + 14f), Offset(px + 38f, py + 30f), strokeWidth = 1.5f)
        }
    }

    // 2. Head Sensor Cap
    drawRect(
        color = Color.LightGray,
        topLeft = Offset(px + 18f, py + 2f),
        size = Size(12f, 10f)
    )
    val capOffset = if (facingRight) px + 24f else px + 18f
    drawRect(
        color = primColor,
        topLeft = Offset(capOffset, py + 5f),
        size = Size(6f, 3f)
    )

    // 3. Armor Plating Outer Guards
    when (build.armorPlating) {
        ArmorPlatingType.GRAPHENE_COMPOSITE -> {
            // Thin streamlined neon defense contour wrapping
            drawRoundRect(
                color = primColor,
                topLeft = Offset(px + 5f, py + 10f),
                size = Size(38f, 24f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
                style = Stroke(width = 1f)
            )
        }
        ArmorPlatingType.TITANIUM_ALLOY -> {
            // Balanced solid shoulders
            drawRect(Color.Gray, Offset(px + 2f, py + 10f), Size(6f, 8f))
            drawRect(Color.Gray, Offset(px + 40f, py + 10f), Size(6f, 8f))
        }
        ArmorPlatingType.PLATED_OBSIDIAN -> {
            // Massive deep spikes
            drawRect(Color(0xFF1E293B), Offset(px - 1f, py + 8f), Size(9f, 12f))
            drawRect(Color(0xFF1E293B), Offset(px + 40f, py + 8f), Size(9f, 12f))
            drawLine(Color.Red, Offset(px + 3f, py + 8f), Offset(px + 3f, py + 20f), strokeWidth = 1.5f)
            drawLine(Color.Red, Offset(px + 44f, py + 8f), Offset(px + 44f, py + 20f), strokeWidth = 1.5f)
        }
    }

    // 4. Weapons attached left and right harness
    val leftArmX = if (facingRight) px - 2f else px + 36f
    val rightArmX = if (facingRight) px + 36f else px - 2f
    
    fun drawWeaponConstruct(wType: WeaponType, wx: Float, wy: Float) {
        when (wType) {
            WeaponType.MINIGUN -> {
                drawRect(Color.DarkGray, Offset(wx, wy), Size(14f, 6f))
                drawRect(Color.Gray, Offset(wx + (if (facingRight) 14f else -4f), wy + 1.5f), Size(4f, 3f))
            }
            WeaponType.PLASMA -> {
                drawRoundRect(Color.DarkGray, Offset(wx, wy - 2f), Size(14f, 10f), androidx.compose.ui.geometry.CornerRadius(2f, 2f))
                drawCircle(Color(0xFFFBBF24), radius = 3.5f, center = Offset(wx + (if (facingRight) 14f else 0f), wy + 3f))
            }
            WeaponType.LASER -> {
                drawRect(Color.Gray, Offset(wx, wy + 1f), Size(14f, 4f))
                drawRect(Color(0xFF00FF66), Offset(wx + (if (facingRight) 14f else -3f), wy + 1f), Size(3f, 4f))
            }
            WeaponType.RAILGUN -> {
                drawRect(Color.DarkGray, Offset(wx, wy - 1f), Size(18f, 8f))
                drawLine(Color(0xFF22D3EE), Offset(wx, wy + 3f), Offset(wx + (if (facingRight) 20f else -2f), wy + 3f), strokeWidth = 1.2f)
            }
            WeaponType.MISSILE -> {
                drawRect(Color(0xFF475569), Offset(wx, wy - 3f), Size(12f, 12f))
                drawCircle(Color.Red, 2f, Offset(wx + (if (facingRight) 12f else 0f), wy + 3f))
            }
        }
    }

    drawWeaponConstruct(build.leftWeapon, leftArmX, py + 15f)
    drawWeaponConstruct(build.rightWeapon, rightArmX, py + 15f)

    // 5. Dynamic movement feet traversal legs module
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
            // Fluctuating magnetic plasma trails
            val glowExtend = if (pulse) Random.nextFloat() * 6f else 2f
            drawPath(
                path = Path().apply {
                    moveTo(px + 14f, py + 39f)
                    lineTo(px + 24f, py + 46f + glowExtend)
                    lineTo(px + 34f, py + 39f)
                    close()
                },
                color = Color(0xFF22D3EE).copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun SandboxInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    description: String,
    placeholder: String,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
        Text(description, color = Color.Gray, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color.DarkGray) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag(tag),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color(0xFF22D3EE),
                unfocusedBorderColor = Color(0x33FFFFFF),
                focusedContainerColor = Color(0xFF111418),
                unfocusedContainerColor = Color(0xFF111418)
            ),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
fun BulletDiagnosticRow(icon: ImageVector, color: Color, label: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp).padding(top = 2.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text("$label: ", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text(text, color = Color.LightGray, fontSize = 11.sp)
        }
    }
}
