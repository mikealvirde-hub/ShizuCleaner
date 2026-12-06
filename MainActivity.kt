package com.shizucleaner.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.shizucleaner.app.shizuku.ShizukuCommander
import com.shizucleaner.app.ui.screens.*
import com.shizucleaner.app.ui.theme.*
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuCommander.appContextRef = applicationContext
        Shizuku.addRequestPermissionResultListener(shizukuListener)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (_: Exception) {}
        }

        setContent {
            ShizuCleanerTheme {
                var selectedTab by remember { mutableIntStateOf(0) }

                val navItems = listOf(
                    Triple("Inicio", Icons.Default.Speed, 0),
                    Triple("Apps", Icons.Default.Apps, 1),
                    Triple("Archivos", Icons.Default.Folder, 2),
                    Triple("Limpieza", Icons.Default.CleaningServices, 3),
                    Triple("SOS", Icons.Default.HealthAndSafety, 4)
                )

                Scaffold(
                    containerColor = BgDark,
                    bottomBar = {
                        NavigationBar(containerColor = CardDark) {
                            navItems.forEach { (label, icon, index) ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            tint = if (selectedTab == index) NeonCyan else TextSecondary
                                        )
                                    },
                                    label = {
                                        Text(
                                            label,
                                            color = if (selectedTab == index) NeonCyan else TextSecondary
                                        )
                                    }
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        when (selectedTab) {
                            0 -> HomeScreen()
                            1 -> AppsScreen()
                            2 -> FilesScreen()
                            3 -> CleanerScreen()
                            4 -> SosScreen()
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuListener)
    }
}
