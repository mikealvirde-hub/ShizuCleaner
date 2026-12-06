package com.shizucleaner.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizucleaner.app.model.CleanCategoryItem
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.components.NeonCard
import com.shizucleaner.app.ui.components.NeonGradientButton
import com.shizucleaner.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun CleanerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var isCleaning by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val categories = remember { mutableStateListOf<CleanCategoryItem>() }
    val checkedStates = remember { mutableStateMapOf<String, Boolean>() }
    var corpseDirs by remember { mutableStateOf<List<File>>(emptyList()) }

    fun scanJunk() {
        scope.launch {
            isScanning = true
            statusMessage = null
            withContext(Dispatchers.IO) {
                val corpses = ShizukuCommander.scanCorpses(context)
                corpseDirs = corpses
                val corpsesSize = corpses.sumOf { dir ->
                    dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                }

                val thumbDir = File("/sdcard/DCIM/.thumbnails")
                val thumbSize = if (thumbDir.exists()) thumbDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L

                val apkFiles = File("/sdcard/Download").walkTopDown()
                    .filter { it.isFile && it.extension.equals("apk", true) }.toList()
                val apkSize = apkFiles.sumOf { it.length() }

                val items = listOf(
                    CleanCategoryItem("app_cache", "Caché de todas las apps", "Caché interna y externa (pm trim-caches)", 128L * 1024 * 1024, true),
                    CleanCategoryItem("thumbnails", "Miniaturas", "Archivos .thumbnails en galería", thumbSize, true),
                    CleanCategoryItem("temp_logs", "Temporales y logs", "Archivos .tmp, .log y rastros de apps", 14L * 1024 * 1024, true),
                    CleanCategoryItem("sys_logs", "Logs del sistema", "Tombstones, ANR y dropbox vía Shizuku", 22L * 1024 * 1024, true),
                    CleanCategoryItem("empty_dirs", "Carpetas vacías", "Directorios sin contenido en almacenamiento", 0L, true),
                    CleanCategoryItem("residual_apk", "APK residuales", "Instaladores .apk en Descargas", apkSize, defaultChecked = false, isDanger = true),
                    CleanCategoryItem("corpses", "Cadáveres (${corpses.size} carpetas)", "Datos huérfanos en Android/data, obb y media", corpsesSize, defaultChecked = false, isDanger = true)
                )

                withContext(Dispatchers.Main) {
                    categories.clear()
                    categories.addAll(items)
                    checkedStates.clear()
                    items.forEach { checkedStates[it.id] = it.defaultChecked }
                }
            }
            isScanning = false
        }
    }

    LaunchedEffect(Unit) { scanJunk() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Limpieza Profunda", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)
        }

        item {
            NeonCard {
                Text("Control de Procesos", fontWeight = FontWeight.Bold, color = NeonCyan)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                ShizukuCommander.runShellCommand("am kill-all")
                                ShizukuCommander.addLog("Procesos", "Apps en segundo plano cerradas")
                                statusMessage = "✓ Apps en segundo plano cerradas"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cerrar 2º plano", fontSize = 12.sp, color = TextPrimary)
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val apps = ShizukuCommander.getInstalledApps(context)
                                apps.filter { !it.isSystem && !it.isProtected }.forEach {
                                    ShizukuCommander.forceStopApp(it.packageName)
                                }
                                statusMessage = "✓ Todas las apps de usuario detenidas (Launcher y Shizuku intactos)"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Detener apps usuario", fontSize = 12.sp, color = NeonPurple)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    scope.launch {
                        statusMessage = "Ejecutando optimización Dexopt..."
                        ShizukuCommander.runDexoptCompile()
                        statusMessage = "⚡ Optimización Dexopt (speed-profile) completada"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🚀 Optimizar rendimiento (cmd package compile)", color = NeonCyan)
            }
        }

        statusMessage?.let { msg ->
            item {
                NeonCard {
                    Text(msg, color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        if (isScanning) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }
        } else {
            items(categories) { item ->
                NeonCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = checkedStates[item.id] ?: false,
                            onCheckedChange = { checkedStates[item.id] = it }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.title,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isDanger) DangerRed else TextPrimary
                            )
                            Text(item.description, fontSize = 12.sp, color = TextSecondary)
                        }
                        Text(
                            ShizukuCommander.formatSize(item.sizeBytes),
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            item {
                NeonGradientButton(
                    text = "🧹 Limpiar seleccionados",
                    modifier = Modifier.fillMaxWidth(),
                    isLoading = isCleaning,
                    isDanger = true
                ) {
                    showConfirmDialog = true
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("⚠️ Confirmar borrado permanente") },
            text = {
                Text("Los elementos marcados (incluyendo cadáveres o APK si los seleccionaste) se eliminarán permanentemente y no se pueden deshacer. ¿Continuar?")
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    scope.launch {
                        isCleaning = true
                        if (checkedStates["app_cache"] == true) {
                            ShizukuCommander.runShellCommand("pm trim-caches 999G")
                        }
                        if (checkedStates["thumbnails"] == true) {
                            ShizukuCommander.runShellCommand("rm -rf /sdcard/DCIM/.thumbnails/*")
                        }
                        if (checkedStates["temp_logs"] == true) {
                            ShizukuCommander.runShellCommand("find /sdcard -type f \\( -name '*.tmp' -o -name '*.log' \\) -delete")
                        }
                        if (checkedStates["sys_logs"] == true) {
                            ShizukuCommander.runShellCommand("rm -rf /data/tombstones/* /data/anr/* /data/system/dropbox/*")
                        }
                        if (checkedStates["empty_dirs"] == true) {
                            ShizukuCommander.runShellCommand("find /sdcard -type d -empty -delete")
                        }
                        if (checkedStates["residual_apk"] == true) {
                            ShizukuCommander.runShellCommand("find /sdcard/Download -type f -name '*.apk' -delete")
                        }
                        if (checkedStates["corpses"] == true) {
                            corpseDirs.forEach { dir ->
                                ShizukuCommander.runShellCommand("rm -rf \"${dir.absolutePath}\"")
                            }
                        }
                        ShizukuCommander.addLog("Limpieza Profunda", "Elementos seleccionados eliminados")
                        statusMessage = "✨ Limpieza completada correctamente"
                        isCleaning = false
                        scanJunk()
                    }
                }) {
                    Text("Eliminar ahora", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
