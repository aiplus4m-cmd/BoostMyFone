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
     * Ask the system to stop cached/background processes of every non-persistent app.
     * Foreground apps and services the user is actively using are not affected.
     */
    suspend fun boost(ctx: Context): BoostResult = withContext(Dispatchers.Default) {
        val before = ram(ctx).avail
        val am = ctx.getSystemService(ActivityManager::class.java)
        @Suppress("DEPRECATION")
        val apps = ctx.packageManager.getInstalledApplications(0)
            .filter { it.packageName != ctx.packageName }
            .filter { (it.flags and ApplicationInfo.FLAG_PERSISTENT) == 0 }
        var stopped = 0
        for (app in apps) {
            try {
                am.killBackgroundProcesses(app.packageName)
                stopped++
            } catch (_: Exception) {
            }
        }
        Runtime.getRuntime().gc()
        delay(1500)
        val after = ram(ctx).avail
        BoostResult((after - before).coerceAtLeast(0), stopped)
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
