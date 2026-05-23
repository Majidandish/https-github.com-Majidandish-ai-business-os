package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.MechViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MechViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                // Collect states from Room-VM safely
                val build by viewModel.mechBuildState.collectAsStateWithLifecycle()
                val progress by viewModel.playProgressState.collectAsStateWithLifecycle()
                val sandbox by viewModel.sandboxConfigState.collectAsStateWithLifecycle()
                val telemetries by viewModel.telemetryLogs.collectAsStateWithLifecycle()
                val aiProfile by viewModel.aiProfileState.collectAsStateWithLifecycle()

                var currentTab by remember { mutableStateOf("GARAGE") }

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF050608)),
                    topBar = {
                        StudioTopBar(progress = progress)
                    },
                    bottomBar = {
                        MechBottomBar(
                            activeTab = currentTab,
                            onTabSelected = { currentTab = it }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF050608), Color(0xFF0A0B0E))
                                )
                            )
                    ) {
                        when (currentTab) {
                            "GARAGE" -> {
                                MechGarageScreen(
                                    build = build,
                                    progress = progress,
                                    onWeaponChanged = { isLeft, type -> viewModel.changeWeapon(isLeft, type) },
                                    onLegTypeChanged = { type -> viewModel.changeLegType(type) },
                                    onCoreTypeChanged = { type -> viewModel.changeCoreType(type) },
                                    onColorsChanged = { prim, sec -> viewModel.changeCustomColors(prim, sec) },
                                    onUpgradeModule = { category -> viewModel.upgradeModule(category) },
                                    onPurchaseUnlock = { cat, code, cst -> viewModel.purchaseStoreUnlock(cat, code, cst) }
                                )
                            }
                            "ARENA" -> {
                                ArenaSimulatorScreen(
                                    build = build,
                                    sandbox = sandbox,
                                    aiProfile = aiProfile,
                                    onSessionComplete = { score, kills, shots, dashes, hpLost, breaks ->
                                        viewModel.completeCombatSession(
                                            score = score,
                                            enemiesDefeated = kills,
                                            activeWeaponId = build.leftWeapon.id,
                                            shotsCount = shots,
                                            dashesTriggered = dashes,
                                            damageHealthIncurred = hpLost,
                                            shieldBreakTally = breaks
                                        )
                                    }
                                )
                            }
                            "SANDBOX" -> {
                                SandboxLabScreen(
                                    currentSandbox = sandbox,
                                    onApplySettings = { updatedSandbox ->
                                        viewModel.updateSandboxSettings(updatedSandbox)
                                    }
                                )
                            }
                            "AI" -> {
                                AiMonitorScreen(
                                    aiProfile = aiProfile,
                                    historyLogs = telemetries,
                                    onResetTelemetry = { viewModel.clearTelemetryHistory() }
                                )
                            }
                            "BATTLEPASS" -> {
                                BattlePassProfileScreen(
                                    progress = progress
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioTopBar(progress: PlayerProgress) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF111418), Color(0xFF050608))
                )
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
        // Pilot Info Profile Left Side
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF1A1D23), CircleShape)
                    .border(1.5.dp, Color(0xFF22D3EE), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "MA",
                    color = Color(0xFF22D3EE),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 0.5.sp
                )
            }
            Column {
                Text(
                    text = "PILOT STATUS: ACTIVE",
                    color = Color(0xFF06B6D4),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "ANDISH_M",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // Action Counters Right Side
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Credits Pill
            Row(
                modifier = Modifier
                    .background(Color(0x66000000), RoundedCornerShape(100.dp))
                    .border(0.5.dp, Color(0x1BFFFFFF), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF22D3EE), CircleShape)
                )
                Text(
                    text = "${progress.credits}",
                    color = Color(0xFF22D3EE),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("currency_credits_display")
                )
            }

            // Level / Tier Pill
            Row(
                modifier = Modifier
                    .background(Color(0x66000000), RoundedCornerShape(100.dp))
                    .border(0.5.dp, Color(0x1BFFFFFF), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFFFBBF24), CircleShape)
                )
                Text(
                    text = "LVL ${progress.currentLevel}",
                    color = Color(0xFFFBBF24),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(Color(0x1BFFFFFF))
        )
    }
}

@Composable
fun MechBottomBar(
    activeTab: String,
    onTabSelected: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0B0E))
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("app_navigation_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(Color(0xFF16191D), RoundedCornerShape(24.dp))
                .border(0.5.dp, Color(0x1AFFFFFF), RoundedCornerShape(24.dp))
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("GARAGE", "HG", "HANGAR"),
                Triple("ARENA", "MS", "MISSION"),
                Triple("SANDBOX", "LB", "LAB"),
                Triple("AI", "AI", "COGNITION"),
                Triple("BATTLEPASS", "ST", "SEASON")
            )

            tabs.forEach { (route, abbreviation, label) ->
                val isSelected = activeTab == route
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0x2B22D3EE) else Color.Transparent)
                        .clickable { onTabSelected(route) }
                        .padding(vertical = 4.dp)
                        .testTag("nav_item_${route.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = abbreviation,
                            color = if (isSelected) Color(0xFF22D3EE) else Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = label,
                            color = if (isSelected) Color(0xFF22D3EE) else Color(0xFF64748B),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}
