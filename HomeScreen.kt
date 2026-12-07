package com.shizucleaner.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.components.AuroraBackground
import com.shizucleaner.app.ui.components.NeonCard
import com.shizucleaner.app.ui.components.NeonGradientButton
import com.shizucleaner.app.ui.components.RamRingIndicator
import com.shizucleaner.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var shizukuConnected by remember { mutableStateOf(ShizukuCommander.isShizukuReady()) }
    var ramState by remember { mutableStateOf(ShizukuCommander.getRamInfo(context)) }
    val ramHistory = remember { mutableStateListOf<Float>() }
    val storageState by remember { mutableStateOf(ShizukuCommander.getStorageInfo()) }

    var isOptimizing by remember { mutableStateOf(false) }
    var lastFreedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            shizukuConnected = ShizukuCommander.isShizukuReady()
            val info = ShizukuCommander.getRamInfo(context)
            ramState = info
            ramHistory.add(info.third)
            if (ramHistory.size > 30) ramHistory.removeAt(0)
            delay(1000L)
        }
    }

    val animatedRamProgress by animateFloatAsState(targetValue = ramState.third, label = "ram")

    AuroraBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "ShizuCleaner",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            "Monitor de sistema en tiempo real",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (shizukuConnected) NeonCyan.copy(alpha = 0.15f) else DangerRed.copy(alpha = 0.2f),
                        onClick = { if (!shizukuConnected) ShizukuCommander.requestShizukuPermission() }
                    ) {
                        Text(
                            text = if (shizukuConnected) "● Shizuku Activo" else "● Conectar Shizuku",
                            color = if (shizukuConnected) NeonCyan else DangerRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            item {
                NeonCard(glowBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Memoria RAM en vivo", fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${ShizukuCommander.formatSize(ramState.first)} / ${ShizukuCommander.formatSize(ramState.second)}",
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        RamRingIndicator(percent = ramState.third)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF232038))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedRamProgress)
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(NeonPurple, NeonCyan)))
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(75.dp)
                    ) {
                        if (ramHistory.size > 1) {
                            val path = Path()
                            val stepX = size.width / 29f
                            ramHistory.forEachIndexed { idx, value ->
                                val x = idx * stepX
                                val y = size.height * (1f - value.coerceIn(0f, 1f))
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                brush = Brush.horizontalGradient(listOf(NeonPurple, NeonCyan)),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            val lastY = size.height * (1f - ramHistory.last())
                            drawCircle(
                                color = NeonCyan,
                                radius = 4.dp.toPx(),
                                center = Offset((ramHistory.size - 1) * stepX, lastY)
                            )
                        }
                    }
                }
            }

            item {
                NeonCard(glowBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Almacenamiento Interno", fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "${(storageState.third * 100).toInt()}%",
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Usado: ${ShizukuCommander.formatSize(storageState.first)} de ${ShizukuCommander.formatSize(storageState.second)}",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF232038))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(storageState.third)
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(NeonPurple, NeonCyan)))
                        )
                    }
                }
            }

            item {
                NeonGradientButton(
                    text = "⚡ Optimizar ahora",
                    modifier = Modifier.fillMaxWidth(),
                    isLoading = isOptimizing
                ) {
                    scope.launch {
                        isOptimizing = true
                        val freedBytes = ShizukuCommander.trimGlobalCache()
                        lastFreedBanner = "✨ ¡Optimización lista! Se liberaron ${ShizukuCommander.formatSize(freedBytes)}"
                        isOptimizing = false
                    }
                }

                lastFreedBanner?.let { msg ->
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonCard {
                        Text(msg, color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            item {
                Text(
                    "Historial de optimización",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 16.sp
                )
            }

            if (ShizukuCommander.historyLogs.isEmpty()) {
                item {
                    Text("Aún no se han ejecutado acciones en esta sesión.", color = TextSecondary, fontSize = 13.sp)
                }
            } else {
                items(ShizukuCommander.historyLogs.take(8)) { log ->
                    NeonCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(log.action, color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(log.timestamp, color = TextSecondary, fontSize = 12.sp)
                        }
                        Text(log.detail, color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
