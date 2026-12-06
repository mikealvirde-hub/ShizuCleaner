package com.shizucleaner.app.ui.screens

import android.os.Environment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizucleaner.app.model.FileEntry
import com.shizucleaner.app.model.FileGroupInfo
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.components.NeonCard
import com.shizucleaner.app.ui.components.NeonGradientButton
import com.shizucleaner.app.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun FilesScreen() {
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<FileGroupInfo>>(emptyList()) }
    var activeGroup by remember { mutableStateOf<FileGroupInfo?>(null) }
    val selectedPaths = remember { mutableStateMapOf<String, Boolean>() }
    var sortDescending by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun loadFiles() {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val map = linkedMapOf(
                    "Fotos" to FileGroupInfo("Fotos", listOf("jpg", "jpeg", "png", "webp", "heic")),
                    "Capturas" to FileGroupInfo("Capturas", emptyList()),
                    "Videos" to FileGroupInfo("Videos", listOf("mp4", "mkv", "avi", "mov", "3gp")),
                    "Audio" to FileGroupInfo("Audio", listOf("mp3", "wav", "ogg", "m4a", "flac", "opus")),
                    "PDF" to FileGroupInfo("PDF", listOf("pdf")),
                    "Word" to FileGroupInfo("Word", listOf("doc", "docx")),
                    "Excel" to FileGroupInfo("Excel", listOf("xls", "xlsx", "csv")),
                    "PowerPoint" to FileGroupInfo("PowerPoint", listOf("ppt", "pptx")),
                    "Comprimidos" to FileGroupInfo("Comprimidos", listOf("zip", "rar", "7z", "tar", "gz")),
                    "APK" to FileGroupInfo("APK", listOf("apk", "xapk")),
                    "Otros" to FileGroupInfo("Otros", emptyList())
                )

                val root = Environment.getExternalStorageDirectory()
                root.walkTopDown()
                    .onEnter { !it.name.startsWith(".") && it.name != "Android" }
                    .filter { it.isFile }
                    .forEach { file ->
                        val ext = file.extension.lowercase()
                        val entry = FileEntry(file.name, file.absolutePath, file.length(), file.lastModified())
                        val target = when {
                            file.absolutePath.contains("Screenshot", true) -> map["Capturas"]!!
                            map["Fotos"]!!.extensions.contains(ext) -> map["Fotos"]!!
                            map["Videos"]!!.extensions.contains(ext) -> map["Videos"]!!
                            map["Audio"]!!.extensions.contains(ext) -> map["Audio"]!!
                            map["PDF"]!!.extensions.contains(ext) -> map["PDF"]!!
                            map["Word"]!!.extensions.contains(ext) -> map["Word"]!!
                            map["Excel"]!!.extensions.contains(ext) -> map["Excel"]!!
                            map["PowerPoint"]!!.extensions.contains(ext) -> map["PowerPoint"]!!
                            map["Comprimidos"]!!.extensions.contains(ext) -> map["Comprimidos"]!!
                            map["APK"]!!.extensions.contains(ext) -> map["APK"]!!
                            else -> map["Otros"]!!
                        }
                        target.count++
                        target.totalSize += file.length()
                        target.files.add(entry)
                    }
                map.values.toList()
            }
            groups = result
            activeGroup?.let { current ->
                activeGroup = result.find { it.type == current.type }
            }
        }
    }

    LaunchedEffect(Unit) { loadFiles() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (activeGroup == null) {
            Text("Gestor de Archivos", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(groups) { group ->
                    NeonCard(
                        modifier = Modifier.clickable {
                            selectedPaths.clear()
                            activeGroup = group
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(group.type, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                                Text("${group.count} archivos", color = TextSecondary, fontSize = 12.sp)
                            }
                            Text(
                                ShizukuCommander.formatSize(group.totalSize),
                                color = NeonCyan,
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        } else {
            val group = activeGroup!!
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { activeGroup = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NeonCyan)
                }
                Text(group.type, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1f))
                TextButton(onClick = { sortDescending = !sortDescending }) {
                    Text(if (sortDescending) "Mayor tamaño ↓" else "Menor tamaño ↑", color = NeonPurple)
                }
            }

            val sortedFiles = if (sortDescending) group.files.sortedByDescending { it.size } else group.files.sortedBy { it.size }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sortedFiles) { file ->
                    NeonCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = selectedPaths[file.path] ?: false,
                                onCheckedChange = { selectedPaths[file.path] = it }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(file.path, color = TextSecondary, fontSize = 10.sp, maxLines = 1)
                            }
                            Text(ShizukuCommander.formatSize(file.size), color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            val selectedCount = selectedPaths.count { it.value }
            if (selectedCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                NeonGradientButton(
                    text = "🗑️ Borrar ($selectedCount seleccionados)",
                    modifier = Modifier.fillMaxWidth(),
                    isDanger = true
                ) {
                    showDeleteConfirm = true
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("¿Eliminar archivos seleccionados?") },
            text = { Text("Esta acción borrará permanentemente los archivos marcados del dispositivo.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        selectedPaths.filter { it.value }.keys.forEach { path ->
                            File(path).delete()
                        }
                        selectedPaths.clear()
                        loadFiles()
                    }
                }) {
                    Text("Borrar", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
