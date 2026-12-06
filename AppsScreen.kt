package com.shizucleaner.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizucleaner.app.model.AppItem
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.components.NeonCard
import com.shizucleaner.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun AppsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var allApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("Todas") }
    var confirmUninstallApp by remember { mutableStateOf<AppItem?>(null) }
    var snackbarMessage by remember { mutableStateOf<String?>(null) }

    fun reloadApps() {
        scope.launch {
            isLoading = true
            allApps = ShizukuCommander.getInstalledApps(context)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { reloadApps() }

    val filters = listOf("Todas", "Usuario", "Sistema", "Congeladas")

    val filteredApps = allApps.filter { app ->
        val matchesSearch = app.name.contains(searchQuery, true) || app.packageName.contains(searchQuery, true)
        val matchesTab = when (selectedFilter) {
            "Usuario" -> !app.isSystem
            "Sistema" -> app.isSystem
            "Congeladas" -> app.isFrozen
            else -> true
        }
        matchesSearch && matchesTab
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Gestor de Aplicaciones", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar app o paquete...", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NeonCyan) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 12.sp) }
                )
            }
        }

        snackbarMessage?.let { msg ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(msg, color = NeonCyan, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NeonCyan)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredApps, key = { it.packageName }) { app ->
                    NeonCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIconImage(drawable = app.icon)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        app.name,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        fontSize = 15.sp
                                    )
                                    if (app.isProtected) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Protegida",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(app.packageName, color = TextSecondary, fontSize = 11.sp)
                                if (app.isFrozen) {
                                    Text("❄️ Congelada", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (!app.isProtected) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            if (app.isFrozen) ShizukuCommander.unfreezeApp(app.packageName)
                                            else ShizukuCommander.freezeApp(app.packageName)
                                            reloadApps()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(4.dp)
                                ) {
                                    Text(if (app.isFrozen) "Activar" else "Congelar", fontSize = 11.sp, color = NeonCyan)
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            ShizukuCommander.forceStopApp(app.packageName)
                                            snackbarMessage = "Detenida: ${app.name}"
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(4.dp)
                                ) {
                                    Text("Detener", fontSize = 11.sp, color = TextPrimary)
                                }

                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val saved = ShizukuCommander.backupApk(app.packageName)
                                            snackbarMessage = "APK guardado: $saved"
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(4.dp)
                                ) {
                                    Text("APK", fontSize = 11.sp, color = NeonPurple)
                                }

                                OutlinedButton(
                                    onClick = { confirmUninstallApp = app },
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(4.dp)
                                ) {
                                    Text("Quitar", fontSize = 11.sp, color = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    confirmUninstallApp?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmUninstallApp = null },
            title = { Text("¿Desinstalar ${target.name}?") },
            text = {
                Text("Se ejecutará 'pm uninstall --user 0 ${target.packageName}'. Solo se quitará para tu usuario y podrás recuperarla desde la pestaña SOS.")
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
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(42.dp))
    }
}
