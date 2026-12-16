package com.boostmyfone.app.core

import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Process
import android.os.storage.StorageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(
    val pkg: String,
    val label: String,
    val icon: ImageBitmap?,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    /** 0 = unknown / never used in the query window, -1 = no usage access */
    val lastUsed: Long,
    val isSystem: Boolean,
) {
    val totalBytes: Long get() = appBytes + dataBytes
}

object AppScanner {
    const val USAGE_WINDOW_DAYS = 90L

    suspend fun load(ctx: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val hasUsage = Perms.hasUsageAccess(ctx)
        val ssm = ctx.getSystemService(StorageStatsManager::class.java)
        val lastUsedMap: Map<String, Long> = if (hasUsage) {
            try {
                val usm = ctx.getSystemService(UsageStatsManager::class.java)
                val now = System.currentTimeMillis()
                usm.queryAndAggregateUsageStats(now - USAGE_WINDOW_DAYS * 86_400_000L, now)
                    .mapValues { it.value.lastTimeUsed }
            } catch (_: Exception) {
                emptyMap()
            }
        } else emptyMap()

        @Suppress("DEPRECATION")
        pm.getInstalledApplications(0)
            .filter { it.packageName != ctx.packageName }
            .filter {
                (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 ||
                        (it.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            }
            .map { info ->
                var app = 0L
                var data = 0L
                var cache = 0L
                if (hasUsage) {
                    try {
                        val s = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, info.packageName, Process.myUserHandle())
                        app = s.appBytes; data = s.dataBytes; cache = s.cacheBytes
                    } catch (_: Exception) {
                    }
                }
                AppEntry(
                    pkg = info.packageName,
                    label = info.loadLabel(pm).toString(),
                    icon = loadIcon(pm, info),
                    appBytes = app,
                    dataBytes = data,
                    cacheBytes = cache,
                    lastUsed = if (hasUsage) lastUsedMap[info.packageName] ?: 0L else -1L,
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                )
            }
    }

    private fun loadIcon(pm: PackageManager, info: ApplicationInfo): ImageBitmap? = try {
        info.loadIcon(pm).toBitmap(96, 96, Bitmap.Config.ARGB_8888).asImageBitmap()
    } catch (_: Exception) {
        null
    }

    fun isInstalled(ctx: Context, pkg: String): Boolean = try {
        ctx.packageManager.getApplicationInfo(pkg, 0); true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
