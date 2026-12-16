package com.boostmyfone.app.core

import android.Manifest
import android.app.ActivityManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.text.format.Formatter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

fun Context.fmtBytes(bytes: Long): String = Formatter.formatShortFileSize(this, bytes.coerceAtLeast(0))

/** Start an activity without crashing when a settings screen does not exist on this ROM. */
fun Context.safeStart(intent: Intent, fallback: Intent? = Intent(Settings.ACTION_SETTINGS)) {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(intent)
    } catch (e: Exception) {
        if (fallback != null) {
            try {
                startActivity(fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }
}

data class RamInfo(val total: Long, val avail: Long, val lowMemory: Boolean) {
    val used: Long get() = total - avail
    val percent: Float get() = if (total > 0) used.toFloat() / total else 0f
}

data class StorageInfo(val total: Long, val free: Long) {
    val used: Long get() = total - free
    val percent: Float get() = if (total > 0) used.toFloat() / total else 0f
}

data class BoostResult(val freedBytes: Long, val stoppedApps: Int)

object MemoryTool {
    fun ram(ctx: Context): RamInfo {
        val am = ctx.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return RamInfo(mi.totalMem, mi.availMem, mi.lowMemory)
    }

    /**
     * Without Shizuku: ask the system to stop cached background processes (mild effect).
     * With Shizuku: kill all background processes and force-stop every user app that is
     * not the launcher, the keyboard or on the keep-running list (strong effect).
     */
    suspend fun boost(ctx: Context): BoostResult = withContext(Dispatchers.Default) {
        val before = ram(ctx).avail
        val am = ctx.getSystemService(ActivityManager::class.java)
        val pm = ctx.packageManager
        @Suppress("DEPRECATION")
        val apps = pm.getInstalledApplications(0)
            .filter { it.packageName != ctx.packageName && it.packageName != Shell.SHIZUKU_PKG }
            .filter { (it.flags and ApplicationInfo.FLAG_PERSISTENT) == 0 }
        var stopped = 0
        if (Shell.ready()) {
            val protect = protectedPackages(ctx) + KeepList.get(ctx)
            Shell.killAll()
            val targets = apps.filter {
                (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName !in protect
            }
            // One shell call for all packages keeps this fast
            targets.chunked(40).forEach { chunk ->
                Shell.run(chunk.joinToString("; ") { "am force-stop ${it.packageName}" })
            }
            stopped = targets.size
        } else {
            for (app in apps) {
                try {
                    am.killBackgroundProcesses(app.packageName)
                    if ((app.flags and ApplicationInfo.FLAG_SYSTEM) == 0) stopped++
                } catch (_: Exception) {
                }
            }
        }
        Runtime.getRuntime().gc()
        delay(1800)
        val after = ram(ctx).avail
        BoostResult((after - before).coerceAtLeast(0), stopped)
    }

    /** Launcher and keyboard must keep running or the phone becomes unusable. */
    fun protectedPackages(ctx: Context): Set<String> {
        val out = mutableSetOf(ctx.packageName, Shell.SHIZUKU_PKG)
        try {
            val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            ctx.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName?.let { out += it }
        } catch (_: Exception) {
        }
        Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.substringBefore('/')?.let { out += it }
        return out
    }
}

object StorageTool {
    fun internal(): StorageInfo {
        val st = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(st.totalBytes, st.availableBytes)
    }
}

object Perms {
    fun hasAllFiles(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED

    fun allFilesIntent(ctx: Context): Intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${ctx.packageName}")
            )
        else appDetailsIntent(ctx.packageName)

    val legacyStoragePermissions = arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WRITE_EXTERNAL_STORAGE
    )

    fun hasUsageAccess(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        else @Suppress("DEPRECATION")
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun usageAccessIntent(): Intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    fun appDetailsIntent(pkg: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))

    fun uninstallIntent(pkg: String): Intent =
        @Suppress("DEPRECATION")
        Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:$pkg"))
}
