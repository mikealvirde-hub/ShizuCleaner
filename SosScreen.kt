package com.shizucleaner.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.components.NeonCard
import com.shizucleaner.app.ui.components.NeonGradientButton
import com.shizucleaner.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SosScreen() {
    val scope = rememberCoroutineScope()
    var manualPackage by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }
    var isRestoring by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("SOS y Restauración", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)
        Text(
            "Recupera aplicaciones del sistema que fueron desinstaladas para tu usuario (User 0).",
            color = TextSecondary,
            fontSize = 13.sp
        )

        NeonCard {
            Text("Restaurar paquete manualmente", fontWeight = FontWeight.Bold, color = NeonCyan)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = manualPackage,
                onValueChange = { manualPackage = it },
                placeholder = { Text("Ej: com.android.chrome") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(10.dp))
            NeonGradientButton(
                text = "♻️ Reinstalar paquete",
                modifier = Modifier.fillMaxWidth(),
                isLoading = isRestoring
            ) {
                if (manualPackage.isNotBlank()) {
                    scope.launch {
                        isRestoring = true
                        val ok = ShizukuCommander.reinstallSystemApp(manualPackage.trim())
                        statusText = if (ok) "✓ Restaurada: $manualPackage" else "✕ No se pudo restaurar $manualPackage"
                        isRestoring = false
                    }
                }
            }
        }

        statusText?.let {
            NeonCard {
                Text(it, color = NeonCyan, fontWeight = FontWeight.Bold)
            }
        }

        Text("Desinstaladas en esta sesión", fontWeight = FontWeight.Bold, color = TextPrimary)

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ShizukuCommander.uninstalledPackages) { pkg ->
                NeonCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pkg, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            scope.launch {
                                val ok = ShizukuCommander.reinstallSystemApp(pkg)
                                if (ok) statusText = "✓ Restaurada: $pkg"
                            }
                        }) {
                            Text("Restaurar", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
