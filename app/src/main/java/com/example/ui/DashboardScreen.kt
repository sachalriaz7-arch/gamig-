package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.GameItem
import com.example.ui.theme.*
import com.example.viewmodel.BoostState
import com.example.viewmodel.DashboardState
import com.example.viewmodel.GameTurboViewModel
import com.example.viewmodel.PerformanceProfile
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(viewModel: GameTurboViewModel) {
    val state by viewModel.state.collectAsState()
    var isAddGameDialogOpen by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) } // 0 = Engine, 1 = Games, 2 = Profiles

    val activeColor = when (state.selectedProfile) {
        PerformanceProfile.PERFORMANCE -> CyberRed
        PerformanceProfile.BALANCED -> CyberCyan
        PerformanceProfile.BATTERY_SAVER -> CyberGreen
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .drawBehind {
                // Futuristic dynamic glowing nodes
                drawCircle(
                    color = activeColor.copy(alpha = 0.04f),
                    radius = size.width * 0.5f,
                    center = Offset(size.width * 0.1f, size.height * 0.2f)
                )
                drawCircle(
                    color = activeColor.copy(alpha = 0.03f),
                    radius = size.width * 0.6f,
                    center = Offset(size.width * 0.9f, size.height * 0.8f)
                )

                // Subtly draw high tech lines
                val gridSpacing = 64.dp.toPx()
                val linePaintColor = BorderAccent.copy(alpha = 0.15f)
                var x = 0f
                while (x < size.width) {
                    drawLine(linePaintColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gridSpacing
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(linePaintColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gridSpacing
                }
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elegant Header Area
            DashboardHeader(state = state, activeColor = activeColor)

            // Dynamic Sub-panel content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                when (selectedTab) {
                    0 -> MainStatsTab(viewModel = viewModel, activeColor = activeColor)
                    1 -> GameLibraryTab(
                        viewModel = viewModel,
                        activeColor = activeColor,
                        onAddGameClick = { isAddGameDialogOpen = true }
                    )
                    2 -> SettingsProfileTab(viewModel = viewModel, activeColor = activeColor)
                }
            }

            // High Tech Bottom Navigation
            CustomBottomNav(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                activeColor = activeColor
            )
        }

        // --- FULL BLEED LAUNCH OVERLAY PANEL ---
        AnimatedVisibility(
            visible = state.launchedGame != null,
            enter = fadeIn(animationSpec = tween(400)) + scaleIn(initialScale = 0.92f, animationSpec = tween(450)),
            exit = fadeOut(animationSpec = tween(300)) + scaleOut(targetScale = 0.95f, animationSpec = tween(300))
        ) {
            val game = state.launchedGame
            if (game != null) {
                GameLaunchOverlay(game = game, profile = state.selectedProfile) {
                    viewModel.selectGameToLaunch(null)
                }
            }
        }

        // --- FULL BLEED BOOST PROGRESS SCREEN ---
        AnimatedVisibility(
            visible = state.boostState != BoostState.STABLE,
            enter = fadeIn(animationSpec = tween(250)),
            exit = fadeOut(animationSpec = tween(350))
        ) {
            BoostProgressOverlay(state = state, activeColor = activeColor)
        }

        // --- ADD CUSTOM GAME DIALOG ---
        if (isAddGameDialogOpen) {
            AddGameDialog(
                onDismiss = { isAddGameDialogOpen = false },
                onAddGame = { name, genre, colorIndex ->
                    viewModel.addCustomGame(name, genre, colorIndex)
                    isAddGameDialogOpen = false
                }
            )
        }
    }
}

@Composable
fun DashboardHeader(state: DashboardState, activeColor: Color) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBg.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderAccent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(activeColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GAME TURBO",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (state.selectedProfile) {
                        PerformanceProfile.PERFORMANCE -> "TURBO ENGAGED"
                        PerformanceProfile.BALANCED -> "BALANCED ACTIVE"
                        PerformanceProfile.BATTERY_SAVER -> "BATTERY SAVE OPTIMIZED"
                    },
                    color = activeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
            }

            // High tech telemetry reading (Ping indicator)
            val ping = remember { mutableStateOf(24) }
            LaunchedEffect(Unit) {
                while (true) {
                    delay((1500..3000).random().toLong())
                    ping.value = (14..32).random()
                }
            }

            Surface(
                color = BorderAccent.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.8.dp, activeColor.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Wifi,
                        contentDescription = "Ping Indicator",
                        tint = activeColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${ping.value} MS",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun MainStatsTab(viewModel: GameTurboViewModel, activeColor: Color) {
    val state by viewModel.state.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Core Circular Dials Row
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderAccent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "CORE TELEMETRY HUD",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatCircularDial(
                            label = "FPS SPEED",
                            value = "${state.currentFps}",
                            unit = "FPS",
                            fraction = state.currentFps / 144f,
                            accentColor = activeColor
                        )
                        StatCircularDial(
                            label = "CPU LOAD",
                            value = "${state.cpuUsage}",
                            unit = "%",
                            fraction = state.cpuUsage / 100f,
                            accentColor = CyberYellow
                        )
                        StatCircularDial(
                            label = "CORE TEMP",
                            value = "${state.currentTempCelsius}",
                            unit = "°C",
                            fraction = state.currentTempCelsius / 100f,
                            accentColor = if (state.currentTempCelsius > 48) CyberRed else CyberCyan
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = BorderAccent.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Memory,
                                contentDescription = "Memory utilization",
                                tint = CyberCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "RAM ALLOCATION:",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "${state.ramUsedGb} GB / ${state.ramTotalGb} GB",
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (state.ramUsedGb / state.ramTotalGb).toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = CyberCyan,
                        trackColor = BorderAccent
                    )
                }
            }
        }

        // Live Trace Wave Canvas Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderAccent)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REAL-TIME FRAME STABILITY TRACE",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CyberCyan.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "LIVE MONITOR",
                                fontSize = 9.sp,
                                color = CyberCyan,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Wave Drawing Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        LiveWaveChart(
                            history = state.fpsHistory,
                            maxScale = 144f,
                            lineColor = activeColor
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("15s AGO", color = BorderAccent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        Text("FPS: ${state.currentFps} UNIT", color = activeColor, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black)
                        Text("NOW", color = BorderAccent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // HUGE PULSING BOOST TRIGGER PANEL
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderAccent)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PERFORMANCE BOOST SYSTEM",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Flush memory leaks and stabilize core frame pacing",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Pulse interactive engine trigger
                    EngineBoostPulsar(activeColor = activeColor) {
                        viewModel.requestPerformanceBoost()
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BorderAccent.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                            .border(0.5.dp, BorderAccent, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = "Active optimization state",
                                tint = CyberYellow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "ALLOCATED SCHEDULER: ",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            when (state.selectedProfile) {
                                PerformanceProfile.PERFORMANCE -> "MAX_FPS_TIGHT"
                                PerformanceProfile.BALANCED -> "BALANCED_CORE"
                                PerformanceProfile.BATTERY_SAVER -> "ECO_SAVER"
                            },
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyberYellow,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatCircularDial(
    label: String,
    value: String,
    unit: String,
    fraction: Float,
    accentColor: Color
) {
    val progressAnim by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow)
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(80.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidthValue = 6.dp.toPx()
                // Base track
                drawArc(
                    color = BorderAccent,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    style = Stroke(width = strokeWidthValue, cap = StrokeCap.Round)
                )
                // Active track
                drawArc(
                    color = accentColor,
                    startAngle = 135f,
                    sweepAngle = 270f * progressAnim,
                    useCenter = false,
                    style = Stroke(width = strokeWidthValue, cap = StrokeCap.Round)
                )
            }
            // Value display
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = unit,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = TextSecondary,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun LiveWaveChart(
    history: List<Int>,
    maxScale: Float,
    lineColor: Color
) {
    if (history.isEmpty()) return

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        val stepX = width / (history.size - 1)

        val path = Path()
        val fillPath = Path()

        // Scaled coordinates translation
        val points = history.mapIndexed { index, value ->
            val scaleRatio = (value / maxScale).coerceIn(0f, 1f)
            val x = index * stepX
            val y = height - (scaleRatio * height * 0.8f) - (height * 0.1f) // leaves margin top/bottom
            Offset(x, y)
        }

        // Draw curved transitions
        if (points.isNotEmpty()) {
            path.moveTo(points[0].x, points[0].y)
            fillPath.moveTo(points[0].x, height)
            fillPath.lineTo(points[0].x, points[0].y)

            for (i in 1 until points.size) {
                val prevPoint = points[i - 1]
                val currPoint = points[i]
                val controlX = (prevPoint.x + currPoint.x) / 2
                
                path.quadraticTo(controlX, prevPoint.y, currPoint.x, currPoint.y)
                fillPath.quadraticTo(controlX, prevPoint.y, currPoint.x, currPoint.y)
            }

            fillPath.lineTo(width, height)
            fillPath.close()

            // Area Gradient fill
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.35f),
                        lineColor.copy(alpha = 0.05f),
                        Color.Transparent
                    )
                )
            )

            // Neon glowing line trace
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Dynamic endpoint indicators
            val lastPoint = points.last()
            drawCircle(
                color = ObsidianBg,
                radius = 7.dp.toPx(),
                center = lastPoint
            )
            drawCircle(
                color = lineColor,
                radius = 5.dp.toPx(),
                center = lastPoint
            )
            drawCircle(
                color = lineColor.copy(alpha = 0.3f),
                radius = 10.dp.toPx(),
                center = lastPoint
            )
        }
    }
}

@Composable
fun EngineBoostPulsar(
    activeColor: Color,
    onBoostClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "BreathePulsar")
    
    val breatheValue by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Breathe"
    )

    val spinRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Spin"
    )

    Box(
        modifier = Modifier
            .size(175.dp)
            .testTag("boost_button")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBoostClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Outer pulsing energy aura
        Box(
            modifier = Modifier
                .size(140.dp)
                .rotate(-spinRotation)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                activeColor.copy(alpha = 0.15f),
                                activeColor.copy(alpha = 0.03f),
                                Color.Transparent
                            )
                        ),
                        radius = (size.width / 2) * breatheValue
                    )

                    // Draw broken futuristic tech rings
                    drawArc(
                        color = activeColor.copy(alpha = 0.4f),
                        startAngle = 0f,
                        sweepAngle = 70f,
                        useCenter = false,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = activeColor.copy(alpha = 0.4f),
                        startAngle = 120f,
                        sweepAngle = 100f,
                        useCenter = false,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = activeColor.copy(alpha = 0.4f),
                        startAngle = 260f,
                        sweepAngle = 60f,
                        useCenter = false,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
        )

        // Intermediate core wheel
        Box(
            modifier = Modifier
                .size(105.dp)
                .rotate(spinRotation)
                .drawBehind {
                    drawArc(
                        color = BorderAccent.copy(alpha = 0.7f),
                        startAngle = 45f,
                        sweepAngle = 270f,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
        )

        // Perfect core central engine orb
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            activeColor,
                            activeColor.copy(alpha = 0.8f),
                            Color(0xFF0F172A)
                        )
                    )
                )
                .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.RocketLaunch,
                    contentDescription = "Trigger Boost Optimizer",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "BOOST",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun GameLibraryTab(
    viewModel: GameTurboViewModel,
    activeColor: Color,
    onAddGameClick: () -> Unit
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "GAME SHELF & LAUNCH STATION",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Button(
                onClick = onAddGameClick,
                colors = ButtonDefaults.buttonColors(containerColor = activeColor.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, activeColor.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Custom App",
                    tint = activeColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "ADD GAME",
                    color = activeColor,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.gamesList.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SportsEsports,
                        contentDescription = "Empty Grid",
                        tint = BorderAccent,
                        modifier = Modifier.size(60.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Your library is empty. Click ADD GAME above!",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.gamesList) { game ->
                    GameShellGridCard(game = game) {
                        viewModel.selectGameToLaunch(game)
                    }
                }
            }
        }
    }
}

@Composable
fun GameShellGridCard(
    game: GameItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}")
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = DarkCardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.40f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(game.accentColor.copy(alpha = 0.25f), ObsidianBg.copy(alpha = 0.5f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // High tech holographic drawing
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeCol = game.accentColor.copy(alpha = 0.15f)
                    var i = 10f
                    while (i < size.width + size.height) {
                        drawLine(
                            color = strokeCol,
                            start = Offset(0f, i),
                            end = Offset(i, 0f),
                            strokeWidth = 1f
                        )
                        i += 24.dp.toPx()
                    }
                }

                // Centered large geometric game glyph representation
                Icon(
                    imageVector = when (game.genre.lowercase()) {
                        "shooter" -> Icons.Default.CenterFocusStrong
                        "rpg" -> Icons.Default.Shield
                        "racing" -> Icons.Default.Speed
                        else -> Icons.Default.SportsEsports
                    },
                    contentDescription = "Hologram Display",
                    tint = game.accentColor,
                    modifier = Modifier.size(36.dp)
                )

                // Simulated Launcher Mode chip tag
                Surface(
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                    color = game.accentColor.copy(alpha = 0.9f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "90 FPS",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = game.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = game.genre,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Plays Counter",
                        tint = game.accentColor,
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${game.playCount}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun SettingsProfileTab(viewModel: GameTurboViewModel, activeColor: Color) {
    val state by viewModel.state.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Text(
                text = "PERFORMANCE PRESETS",
                color = TextSecondary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }

        // PROFILE CARDS
        item {
            ProfilePresetCard(
                title = "PERFORMANCE EXTREME",
                desc = "Maximize CPU clock cycle rates and performance graphics pipeline pipelines.",
                profile = PerformanceProfile.PERFORMANCE,
                isSelected = state.selectedProfile == PerformanceProfile.PERFORMANCE,
                activeColor = CyberRed,
                chipLabel = "STABLE 120+ FPS",
                icon = Icons.Default.Bolt
            ) {
                viewModel.selectProfile(PerformanceProfile.PERFORMANCE)
            }
        }

        item {
            ProfilePresetCard(
                title = "BALANCED ADAPTIVE",
                desc = "Balances memory headroom and real-time thermals cleanly for optimal casual play.",
                profile = PerformanceProfile.BALANCED,
                isSelected = state.selectedProfile == PerformanceProfile.BALANCED,
                activeColor = CyberCyan,
                chipLabel = "STABLE 90 FPS",
                icon = Icons.Default.Sync
            ) {
                viewModel.selectProfile(PerformanceProfile.BALANCED)
            }
        }

        item {
            ProfilePresetCard(
                title = "POWERSAVE COOL",
                desc = "Enforces flat 60 FPS caps for maximum battery longevity and cold operations.",
                profile = PerformanceProfile.BATTERY_SAVER,
                isSelected = state.selectedProfile == PerformanceProfile.BATTERY_SAVER,
                activeColor = CyberGreen,
                chipLabel = "FLAT 60 FPS",
                icon = Icons.Default.EnergySavingsLeaf
            ) {
                viewModel.selectProfile(PerformanceProfile.BATTERY_SAVER)
            }
        }

        // MANUAL REFRESH
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = DarkCardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderAccent)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "MANUAL PLATFORM TARGET Hz RANGE",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val rates = listOf(60, 90, 120, 144)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rates.forEach { rate ->
                            val isSelected = state.selectedRefreshRate == rate
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.setRefreshRate(rate) },
                                color = if (isSelected) activeColor.copy(alpha = 0.15f) else ObsidianBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) activeColor else BorderAccent
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    "${rate}Hz",
                                    textAlign = TextAlign.Center,
                                    fontSize = 12.sp,
                                    color = if (isSelected) activeColor else Color.White,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(vertical = 12.dp)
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
fun ProfilePresetCard(
    title: String,
    desc: String,
    profile: PerformanceProfile,
    isSelected: Boolean,
    activeColor: Color,
    chipLabel: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_card_${profile.name}")
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) activeColor.copy(alpha = 0.05f) else DarkCardBg
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) activeColor else BorderAccent
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = if (isSelected) activeColor.copy(alpha = 0.2f) else BorderAccent.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, if (isSelected) activeColor else Color.Transparent)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) activeColor else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        color = if (isSelected) activeColor else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) activeColor.copy(alpha = 0.15f) else BorderAccent,
                        border = BorderStroke(0.5.dp, if (isSelected) activeColor.copy(alpha = 0.3f) else Color.Transparent)
                    ) {
                        Text(
                            chipLabel,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            color = if (isSelected) activeColor else TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    desc,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun CustomBottomNav(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    activeColor: Color
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = DarkCardBg,
        border = BorderStroke(width = 0.5.dp, color = BorderAccent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            val tabs = listOf(
                Triple("ENGINE", Icons.Default.Speed, 0),
                Triple("GAMES", Icons.Default.SportsEsports, 1),
                Triple("PROFILES", Icons.Default.Tune, 2)
            )

            tabs.forEach { (label, icon, tabIdx) ->
                val isSelected = selectedTab == tabIdx
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(tabIdx) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (isSelected) activeColor else TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        color = if (isSelected) activeColor else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun BoostProgressOverlay(state: DashboardState, activeColor: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.95f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            if (state.boostState == BoostState.OPTIMIZING) {
                // Large rotating optimization meter
                val infiniteTransition = rememberInfiniteTransition(label = "OptimizingRotate")
                val spinRotation by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "OptimizingSpin"
                )

                Box(
                    modifier = Modifier.size(150.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().rotate(spinRotation)) {
                        drawArc(
                            color = activeColor.copy(alpha = 0.15f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = activeColor,
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = false,
                            style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(state.boostProgress * 100).toInt()}%",
                            fontSize = 32.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                        Text(
                            text = "TUNING",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = activeColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = "OPTIMIZING SYSTEM RESOURCES...",
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))
                // Simulated dynamic logs flipping
                val logText = when {
                    state.boostProgress < 0.3f -> "STABILIZING GRAPHICAL BUS CHANNELS..."
                    state.boostProgress < 0.6f -> "TERMINATING UNUSED MEMORY HANDLERS..."
                    state.boostProgress < 0.9f -> "TUNING GPU PIPESTONES..."
                    else -> "PURGING TRASH CACHES..."
                }
                Text(
                    text = logText,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            } else if (state.boostState == BoostState.OPTIMIZED) {
                // Optimization complete!
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(CyberGreen.copy(alpha = 0.2f))
                        .border(2.dp, CyberGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Success check",
                        tint = CyberGreen,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "SYSTEM ENGINE STABILIZED!",
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(0.9f).border(1.dp, BorderAccent, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = DarkCardBg)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "OPTIMIZATION SUMMARY",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Black,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("BACKGROUND APPS TERMINATED:", fontSize = 11.sp, color = TextSecondary)
                            Text("${state.boostKilledProcessesCount}", fontSize = 11.sp, color = CyberGreen, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("PHYSICAL RAM RECLAIMED:", fontSize = 11.sp, color = TextSecondary)
                            Text("+${state.boostRamFreedGb} GB", fontSize = 11.sp, color = CyberGreen, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameLaunchOverlay(
    game: GameItem,
    profile: PerformanceProfile,
    onComplete: () -> Unit
) {
    var timerSeconds by remember { mutableIntStateOf(3) }
    LaunchedEffect(Unit) {
        while (timerSeconds > 0) {
            delay(1000)
            timerSeconds--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.98f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            // High Tech glowing hologram representation of active app
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(game.accentColor.copy(alpha = 0.3f), Color.Transparent)
                        )
                    )
                    .border(2.dp, game.accentColor, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (game.genre.lowercase()) {
                        "shooter" -> Icons.Default.CenterFocusStrong
                        "rpg" -> Icons.Default.Shield
                        "racing" -> Icons.Default.Speed
                        else -> Icons.Default.SportsEsports
                    },
                    contentDescription = null,
                    tint = game.accentColor,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "PREPARING ${game.name.uppercase()}",
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "CONFIGURING ${profile.name} SCHEDULER",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = game.accentColor,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(40.dp))

            if (timerSeconds > 0) {
                Text(
                    text = "$timerSeconds",
                    fontSize = 64.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                val loadText = when (timerSeconds) {
                    3 -> "BLOCKING INSTANT NOTIFICATIONS..."
                    2 -> "ALLOCATING DEDICATED HEAP SPACE..."
                    else -> "UNLEASHING OCTA-CORE POWER LIMITS..."
                }
                Text(
                    text = loadText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Text(
                    text = "STABILIZED & INSTALLED",
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    color = CyberGreen
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onComplete,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                    modifier = Modifier.fillMaxWidth(0.5f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        "ENTER GAME",
                        color = ObsidianBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddGameDialog(
    onDismiss: () -> Unit,
    onAddGame: (String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Action") }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val colors = listOf(CyberCyan, CyberRed, CyberGreen, CyberYellow)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .wrapContentHeight()
                .border(1.dp, BorderAccent, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            color = DarkCardBg
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "REGISTER CUSTOM APP",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Title Input
                Text("GAME TITLE", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }),
                    textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg,
                        focusedBorderColor = CyberCyan,
                        unfocusedBorderColor = BorderAccent,
                        cursorColor = CyberCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("game_title_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Genre selection chips
                Text("SHELF CATEGORY", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(8.dp))
                val genres = listOf("Shooter", "RPG", "Racing", "Sandbox")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    genres.forEach { item ->
                        val isSelected = genre == item
                        Surface(
                            modifier = Modifier.clickable { genre = item },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) CyberCyan.copy(alpha = 0.2f) else ObsidianBg,
                            border = BorderStroke(1.dp, if (isSelected) CyberCyan else BorderAccent)
                        ) {
                            Text(
                                text = item,
                                color = if (isSelected) CyberCyan else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Theme color picker
                Text("NEON AMBIENCE COLOR", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    colors.forEachIndexed { index, color ->
                        val isSelected = selectedColorIdx == index
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorIdx = index }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Action controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        border = BorderStroke(1.dp, BorderAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "CANCEL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Button(
                        onClick = { onAddGame(name, genre, selectedColorIdx) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                        shape = RoundedCornerShape(12.dp),
                        enabled = name.isNotBlank()
                    ) {
                        Text(
                            "INSTALL",
                            color = ObsidianBg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
