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
    /** 0 = not used inside the query window, -1 = no usage access */
    val lastUsed: Long,
    val installTime: Long,
    val isSystem: Boolean,
    val enabled: Boolean,
) {
    val totalBytes: Long get() = appBytes + dataBytes
}

object AppScanner {
    const val USAGE_WINDOW_DAYS = 365L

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
        pm.getInstalledApplications(PackageManager.MATCH_DISABLED_COMPONENTS)
            .filter { it.packageName != ctx.packageName }
            .filter { info ->
                val system = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                // Hide invisible system internals: keep user apps, updated system apps,
                // system apps with a launcher icon, and anything already disabled (to re-enable).
                !system || (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0 ||
                        !info.enabled || pm.getLaunchIntentForPackage(info.packageName) != null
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
                val install = try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(info.packageName, PackageManager.MATCH_DISABLED_COMPONENTS).firstInstallTime
                } catch (_: Exception) {
                    0L
                }
                AppEntry(
                    pkg = info.packageName,
                    label = info.loadLabel(pm).toString(),
                    icon = loadIcon(pm, info),
                    appBytes = app,
                    dataBytes = data,
                    cacheBytes = cache,
                    lastUsed = if (hasUsage) lastUsedMap[info.packageName]?.takeIf { it > 0 } ?: 0L else -1L,
                    installTime = install,
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    enabled = info.enabled,
                )
            }
    }

    private fun loadIcon(pm: PackageManager, info: ApplicationInfo): ImageBitmap? = try {
        info.loadIcon(pm).toBitmap(96, 96, Bitmap.Config.ARGB_8888).asImageBitmap()
    } catch (_: Exception) {
        null
    }

    fun isInstalled(ctx: Context, pkg: String): Boolean = try {
        @Suppress("DEPRECATION")
        ctx.packageManager.getApplicationInfo(pkg, PackageManager.MATCH_DISABLED_COMPONENTS); true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun label(ctx: Context, pkg: String): String = try {
        @Suppress("DEPRECATION")
        ctx.packageManager.getApplicationInfo(pkg, 0).loadLabel(ctx.packageManager).toString()
    } catch (_: Exception) {
        pkg
    }
}

/** Browsers we offer dedicated cleaning for. */
object Browsers {
    val KNOWN = listOf(
        "com.android.chrome", "com.chrome.beta", "com.coccoc.trinhduyet",
        "com.sec.android.app.sbrowser", "org.mozilla.firefox", "com.microsoft.emmx",
        "com.opera.browser", "com.opera.mini.native", "com.brave.browser", "com.UCMobile.intl",
        "com.mi.globalbrowser", "com.heytap.browser",
    )

    fun installed(ctx: Context): List<String> = KNOWN.filter { AppScanner.isInstalled(ctx, it) }
}
