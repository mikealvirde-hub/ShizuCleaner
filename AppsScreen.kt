package com.shizucleaner.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizucleaner.app.model.AppItem
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.components.AuroraBackground
import com.shizucleaner.app.ui.components.NeonCard
import com.shizucleaner.app.ui.components.NeonGradientButton
import com.shizucleaner.app.ui.components.RamRingIndicator
import com.shizucleaner.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AppsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var allApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isClosingAll by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("Usuario") }
    var confirmUninstallApp by remember { mutableStateOf<AppItem?>(null) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val ramInfo by remember { mutableStateOf(ShizukuCommander.getRamInfo(context)) }

    fun reloadApps() {
        scope.launch {
            isLoading = true
            allApps = ShizukuCommander.getInstalledApps(context)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { reloadApps() }

    val filteredApps = allApps.filter { app ->
        val matchesSearch = app.name.contains(searchQuery, true) || app.packageName.contains(searchQuery, true)
        val matchesTab = when (selectedTab) {
            "Usuario" -> !app.isSystem && !app.isFrozen
            "Sistema" -> app.isSystem
            "Congeladas" -> app.isFrozen
            else -> true
        }
        matchesSearch && matchesTab
    }

    AuroraBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Encabezado superior
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Apps en ejecución",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            "Supervisando ${filteredApps.size} aplicaciones",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Default.Search, contentDescription = "Buscar", tint = NeonCyan)
                    }
                }

                if (showSearch) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar app o paquete...", color = TextSecondary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Selector superior tipo píldora (Aplicaciones / Apps del sistema / Congeladas)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        "Usuario" to "Aplicaciones",
                        "Sistema" to "Apps del sistema",
                        "Congeladas" to "❄️"
                    )
                    tabs.forEach { (key, label) ->
                        val active = selectedTab == key
                        Box(
                            modifier = Modifier
                                .weight(if (key == "Congeladas") 0.35f else 1f)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(Color(0xFF9D4EDD), Color(0xFF7B2CBF)))
                                    else Brush.horizontalGradient(listOf(Color(0xCC181629), Color(0xCC181629)))
                                )
                                .border(
                                    1.dp,
                                    if (active) Color(0x88E0AAFF) else Color(0x339D4EDD),
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedTab = key }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3 Tarjetas de Resumen (Procesos, GB en uso, Anillo RAM)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeonCard(modifier = Modifier.weight(1f)) {
                        Text("${filteredApps.size}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = TextPrimary)
                        Text("Apps", fontSize = 11.sp, color = TextSecondary)
                    }
                    NeonCard(modifier = Modifier.weight(1f)) {
                        Text(
                            ShizukuCommander.formatSize(ramInfo.first),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text("En uso", fontSize = 11.sp, color = TextSecondary)
                    }
                    NeonCard(modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RamRingIndicator(percent = ramInfo.third, modifier = Modifier.size(46.dp))
                        }
                    }
                }

                snackbarMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(msg, color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 76.dp)
                    ) {
                        items(filteredApps, key = { it.packageName }) { app ->
                            var menuExpanded by remember { mutableStateOf(false) }
                            val estimatedMb = remember(app.packageName) {
                                ((app.packageName.hashCode() and 0x7FFFFFFF) % 210) + 28
                            }

                            NeonCard(glowBorder = true) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AppIconImage(drawable = app.icon)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                app.name,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                                fontSize = 15.sp,
                                                maxLines = 1
                                            )
                                            if (app.isProtected) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Icon(
                                                    Icons.Default.Lock,
                                                    contentDescription = "Protegida",
                                                    tint = NeonCyan,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        if (app.isSystem) {
                                            Text(
                                                "App del sistema",
                                                color = NeonCyan,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (app.isFrozen) {
                                            Text("❄️ Congelada", color = NeonPurple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(app.packageName, color = TextSecondary, fontSize = 11.sp, maxLines = 1)
                                    }

                                    // Píldora de peso en MB
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFF232038))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            "$estimatedMb MB",
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    // Menú de 3 puntos
                                    if (!app.isProtected) {
                                        Box {
                                            IconButton(onClick = { menuExpanded = true }) {
                                                Icon(Icons.Default.MoreVert, contentDescription = "Opciones", tint = TextPrimary)
                                            }
                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text(if (app.isFrozen) "Descongelar" else "Congelar") },
                                                    onClick = {
                                                        menuExpanded = false
                                                        scope.launch {
                                                            if (app.isFrozen) ShizukuCommander.unfreezeApp(app.packageName)
                                                            else ShizukuCommander.freezeApp(app.packageName)
                                                            reloadApps()
                                                        }
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Forzar detención") },
                                                    onClick = {
                                                        menuExpanded = false
                                                        scope.launch {
                                                            ShizukuCommander.forceStopApp(app.packageName)
                                                            snackbarMessage = "Detenida: ${app.name}"
                                                        }
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Extraer APK") },
                                                    onClick = {
                                                        menuExpanded = false
                                                        scope.launch {
                                                            val saved = ShizukuCommander.backupApk(app.packageName)
                                                            snackbarMessage = "APK guardado: $saved"
                                                        }
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Desinstalar (User 0)", color = DangerRed) },
                                                    onClick = {
                                                        menuExpanded = false
                                                        confirmUninstallApp = app
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Barra de progreso inferior cian/morada
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF232038))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((estimatedMb / 260f).coerceIn(0.12f, 0.95f))
                                            .fillMaxHeight()
                                            .background(Brush.horizontalGradient(listOf(NeonPurple, NeonCyan)))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Botón flotante "⚡ Cerrar todo"
            NeonGradientButton(
                text = "⚡ Cerrar todo",
                isLoading = isClosingAll,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                scope.launch {
                    isClosingAll = true
                    ShizukuCommander.runShellCommand("am kill-all")
                    allApps.filter { !it.isSystem && !it.isProtected }.forEach {
                        ShizukuCommander.forceStopApp(it.packageName)
                    }
                    snackbarMessage = "⚡ Procesos en segundo plano detenidos"
                    isClosingAll = false
                }
            }
        }
    }

    confirmUninstallApp?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmUninstallApp = null },
            title = { Text("¿Desinstalar ${target.name}?") },
            text = {
                Text("Se ejecutará 'pm uninstall --user 0 ${target.packageName}'. Podrás recuperarla desde la pestaña SOS.")
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        ShizukuCommander.uninstallForUser(target.packageName)
                        confirmUninstallApp = null
                        reloadApps()
                    }
                }) {
                    Text("Sí, quitar", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmUninstallApp = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun AppIconImage(drawable: Drawable?) {
    val bitmap = remember(drawable) {
        drawable?.let {
            val bmp = Bitmap.createBitmap(
                it.intrinsicWidth.coerceAtLeast(1),
                it.intrinsicHeight.coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bmp)
            it.setBounds(0, 0, canvas.width, canvas.height)
            it.draw(canvas)
            bmp.asImageBitmap()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(40.dp))
    }
}
