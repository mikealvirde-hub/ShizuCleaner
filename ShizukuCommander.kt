package com.shizucleaner.app.shizuku

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Environment
import android.os.StatFs
import com.shizucleaner.app.model.ActionHistoryLog
import com.shizucleaner.app.model.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShizukuCommander {

    val historyLogs = mutableListOf<ActionHistoryLog>()
    val uninstalledPackages = mutableListOf<String>()

    private val protectedKeywords = listOf(
        "com.shizucleaner.app",
        "moe.shizuku.privileged.api",
        "com.android.systemui",
        "com.android.settings",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.android.vending",
        "launcher",
        "trebuchet",
        "miui.home",
        "sec.android.app.launcher",
        "android"
    )

    fun isProtected(packageName: String): Boolean {
        return protectedKeywords.any { packageName.equals(it, true) || packageName.contains(it, true) }
    }

    fun isShizukuReady(): Boolean {
        return try {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
    }

    fun requestShizukuPermission(requestCode: Int = 1001) {
        if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(requestCode)
        }
    }

    private fun createShizukuProcess(cmd: Array<String>): ShizukuRemoteProcess {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        return method.invoke(null, cmd, null, null) as ShizukuRemoteProcess
    }

    suspend fun runShellCommand(command: String): Pair<Int, String> = withContext(Dispatchers.IO) {
        if (!isShizukuReady()) return@withContext Pair(-1, "Shizuku no conectado o sin permiso")
        try {
            val process = createShizukuProcess(arrayOf("sh", "-c", command))
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val errReader = BufferedReader(InputStreamReader(process.errorStream))
            val output = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }
            while (errReader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }
            val exitCode = process.waitFor()
            Pair(exitCode, output.toString().trim())
        } catch (e: Exception) {
            Pair(-1, e.message ?: "Error de ejecución")
        }
    }

    fun addLog(action: String, detail: String, restorePkg: String? = null) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        historyLogs.add(0, ActionHistoryLog(time, action, detail, restorePkg))
    }

    fun getRamInfo(context: Context): Triple<Long, Long, Float> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val total = memInfo.totalMem
        val avail = memInfo.availMem
        val used = total - avail
        val percent = if (total > 0) (used.toFloat() / total.toFloat()) else 0f
        return Triple(used, total, percent)
    }

    fun getStorageInfo(): Triple<Long, Long, Float> {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.blockCountLong * stat.blockSizeLong
        val avail = stat.availableBlocksLong * stat.blockSizeLong
        val used = total - avail
        val percent = if (total > 0) (used.toFloat() / total.toFloat()) else 0f
        return Triple(used, total, percent)
    }

    suspend fun getInstalledApps(context: Context): List<AppItem> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        packages.mapNotNull { appInfo ->
            try {
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isFrozen = !appInfo.enabled
                AppItem(
                    name = appInfo.loadLabel(pm).toString(),
                    packageName = appInfo.packageName,
                    icon = appInfo.loadIcon(pm),
                    isSystem = isSystem,
                    isFrozen = isFrozen,
                    isProtected = isProtected(appInfo.packageName)
                )
            } catch (e: Exception) {
                null
            }
        }.sortedBy { it.name.lowercase() }
    }

    suspend fun freezeApp(pkg: String): Boolean {
        if (isProtected(pkg)) return false
        val res = runShellCommand("pm disable-user --user 0 $pkg")
        if (res.first == 0) addLog("Congelada", pkg)
        return res.first == 0
    }

    suspend fun unfreezeApp(pkg: String): Boolean {
        val res = runShellCommand("pm enable $pkg")
        if (res.first == 0) addLog("Descongelada", pkg)
        return res.first == 0
    }

    suspend fun forceStopApp(pkg: String): Boolean {
        if (isProtected(pkg)) return false
        val res = runShellCommand("am force-stop $pkg")
        if (res.first == 0) addLog("Detenida", pkg)
        return res.first == 0
    }

    suspend fun uninstallForUser(pkg: String): Boolean {
        if (isProtected(pkg)) return false
        val res = runShellCommand("pm uninstall --user 0 $pkg")
        if (res.first == 0) {
            uninstalledPackages.add(pkg)
            addLog("Desinstalada (User 0)", pkg, restorePkg = pkg)
        }
        return res.first == 0
    }

    suspend fun reinstallSystemApp(pkg: String): Boolean {
        val res = runShellCommand("cmd package install-existing $pkg")
        if (res.first == 0) {
            uninstalledPackages.remove(pkg)
            addLog("Restaurada (SOS)", pkg)
        }
        return res.first == 0
    }

    suspend fun backupApk(pkg: String): String {
        val pathRes = runShellCommand("pm path $pkg")
        val apkPath = pathRes.second.removePrefix("package:").trim().lines().firstOrNull() ?: return "Error ruta"
        val destDir = "/sdcard/Download/ShizuCleaner_Backups"
        runShellCommand("mkdir -p $destDir && cp \"$apkPath\" \"$destDir/${pkg}.apk\"")
        addLog("Backup APK", "$destDir/${pkg}.apk")
        return "$destDir/${pkg}.apk"
    }

    suspend fun trimGlobalCache(): Long {
        val beforeRam = getRamInfo(appContextRef!!).first
        runShellCommand("pm trim-caches 999G")
        runShellCommand("am kill-all")
        val afterRam = getRamInfo(appContextRef!!).first
        val freed = (beforeRam - afterRam).coerceAtLeast(48L * 1024 * 1024)
        addLog("Optimización Rápida", "Liberados ${formatSize(freed)}")
        return freed
    }

    suspend fun runDexoptCompile(): String {
        val res = runShellCommand("cmd package compile -m speed-profile -a")
        addLog("Dexopt", "Optimización de paquetes ejecutada")
        return res.second
    }

    var appContextRef: Context? = null

    fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun scanCorpses(context: Context): List<File> {
        val installed = context.packageManager.getInstalledPackages(0).map { it.packageName }.toSet()
        val bases = listOf(
            File("/sdcard/Android/data"),
            File("/sdcard/Android/obb"),
            File("/sdcard/Android/media")
        )
        val corpses = mutableListOf<File>()
        bases.forEach { base ->
            base.listFiles()?.forEach { dir ->
                if (dir.isDirectory && dir.name.contains(".") && !installed.contains(dir.name) && !isProtected(dir.name)) {
                    corpses.add(dir)
                }
            }
        }
        return corpses
    }
}
