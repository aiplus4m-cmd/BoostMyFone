package com.boostmyfone.app.core

import android.content.Context
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext

enum class JunkType { CACHE, TEMP, LOG, THUMB, APK, EMPTY_DIR }

/** Types that are safe to remove without asking (APK files are opt-in). */
val SAFE_JUNK = setOf(JunkType.CACHE, JunkType.TEMP, JunkType.LOG, JunkType.THUMB, JunkType.EMPTY_DIR)

/** [shell] = only reachable through Shizuku (e.g. Android/data on Android 11+). */
data class JunkItem(val file: File, val size: Long, val type: JunkType, val shell: Boolean = false)

data class InstallerFile(
    val file: File,
    val size: Long,
    val modified: Long,
    val shell: Boolean,
    val pkg: String?,
    val label: String?,
    val installed: Boolean,
)

data class ScanResult(val items: List<JunkItem>) {
    val byType: Map<JunkType, List<JunkItem>> = items.groupBy { it.type }
    fun sizeOf(type: JunkType): Long = byType[type]?.sumOf { it.size } ?: 0L
    fun sizeOf(types: Collection<JunkType>): Long = types.sumOf { sizeOf(it) }
    val total: Long get() = items.sumOf { it.size }
}

data class LargeFile(val file: File, val size: Long)

object JunkScanner {
    private val tempExt = setOf("tmp", "temp", "bak", "old", "dmp", "chk", "crdownload", "part", "partial")
    private val logExt = setOf("log", "trace", "anr")
    private val junkNames = setOf("thumbs.db", ".ds_store", "desktop.ini")
    private val thumbDirs = setOf(".thumbnails", ".thumbs", ".thumbcache")
    private const val MAX_DEPTH = 16

    private fun sizeOf(f: File): Long =
        if (f.isFile) f.length() else f.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    suspend fun scan(ctx: Context, onProgress: (String) -> Unit): ScanResult = withContext(Dispatchers.IO) {
        val out = mutableListOf<JunkItem>()
        // 1. This app's own caches (always accessible)
        listOfNotNull(ctx.cacheDir, ctx.externalCacheDir, ctx.codeCacheDir).forEach { dir ->
            dir.listFiles()?.forEach { out += JunkItem(it, sizeOf(it), JunkType.CACHE) }
        }
        if (Perms.hasAllFiles(ctx)) {
            val root = Environment.getExternalStorageDirectory()
            // 2. Other apps' external caches (readable on Android 10 and lower)
            File(root, "Android/data").listFiles()?.forEach { app ->
                if (app.name == ctx.packageName) return@forEach
                File(app, "cache").listFiles()?.forEach { f ->
                    out += JunkItem(f, sizeOf(f), JunkType.CACHE)
                }
            }
            // 3. Android/data/*/cache of every app through Shizuku (Android 11+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Shell.ready()) out += shellAppCaches(ctx, root)
            // 4. Shared storage walk
            val progress = Throttle(onProgress)
            walk(root, 0, out, progress)
        }
        ScanResult(out.filter { it.size > 0 || it.type == JunkType.EMPTY_DIR })
    }

    private class Throttle(val cb: (String) -> Unit) {
        private var last = 0L
        fun report(p: String) {
            val now = System.currentTimeMillis()
            if (now - last > 120) {
                last = now; cb(p)
            }
        }
    }

    /** Returns true if [dir] contains nothing but (recursively) empty folders. */
    private suspend fun walk(dir: File, depth: Int, out: MutableList<JunkItem>, progress: Throttle): Boolean {
        coroutineContext.ensureActive()
        if (depth > MAX_DEPTH) return false
        val children = dir.listFiles() ?: return false
        progress.report(dir.path)
        var hasContent = false
        val emptyKids = mutableListOf<File>()
        for (f in children) {
            val name = f.name.lowercase()
            if (f.isDirectory) {
                // Android/data and Android/obb belong to apps: never walk into them
                if (depth == 0 && name == "android") {
                    hasContent = true; continue
                }
                if (name in thumbDirs) {
                    val s = sizeOf(f)
                    if (s > 0) out += JunkItem(f, s, JunkType.THUMB)
                    hasContent = true
                    continue
                }
                if (walk(f, depth + 1, out, progress)) emptyKids += f else hasContent = true
            } else {
                hasContent = true
                val ext = name.substringAfterLast('.', "")
                when {
                    name in junkNames || ext in tempExt || name.endsWith("~") ->
                        out += JunkItem(f, f.length(), JunkType.TEMP)
                    ext in logExt -> out += JunkItem(f, f.length(), JunkType.LOG)
                    ext == "apk" -> out += JunkItem(f, f.length(), JunkType.APK)
                }
            }
        }
        // Never report the standard top-level folders (DCIM, Download, ...) as empty
        if (depth == 0) return false
        if (hasContent) {
            emptyKids.forEach { out += JunkItem(it, 0, JunkType.EMPTY_DIR) }
            return false
        }
        return true
    }

    suspend fun scanLarge(ctx: Context, minBytes: Long, onProgress: (String) -> Unit): List<LargeFile> =
        withContext(Dispatchers.IO) {
            if (!Perms.hasAllFiles(ctx)) return@withContext emptyList()
            val root = Environment.getExternalStorageDirectory()
            val progress = Throttle(onProgress)
            val result = mutableListOf<LargeFile>()
            root.walkTopDown()
                .onEnter { d ->
                    progress.report(d.path)
                    !(d.parentFile == root && d.name.equals("Android", true))
                }
                .maxDepth(MAX_DEPTH)
                .forEach { f ->
                    coroutineContext.ensureActive()
                    if (f.isFile) {
                        val len = f.length()
                        if (len >= minBytes) result += LargeFile(f, len)
                    }
                }
            result.sortedByDescending { it.size }.take(300)
        }

    private suspend fun shellAppCaches(ctx: Context, root: File): List<JunkItem> {
        val base = File(root, "Android/data").path
        val r = Shell.run(
            "for d in ${Shell.q(base)}/*/cache; do [ -d \"\$d\" ] && echo \"\$(du -sk \"\$d\" 2>/dev/null | cut -f1)|\$d\"; done"
        )
        return r.out.lineSequence().mapNotNull { line ->
            val kb = line.substringBefore('|').trim().toLongOrNull() ?: return@mapNotNull null
            val path = line.substringAfter('|', "")
            if (path.isEmpty() || path.contains("/${ctx.packageName}/") || kb <= 4) return@mapNotNull null
            JunkItem(File(path), kb * 1024, JunkType.CACHE, shell = true)
        }.toList()
    }

    private val installerExt = setOf("apk", "xapk", "apks", "apkm")

    /** Installer files (APK/XAPK/APKS/APKM) in shared storage and, with Shizuku, in Android/data. */
    suspend fun scanInstallers(ctx: Context, onProgress: (String) -> Unit): List<InstallerFile> =
        withContext(Dispatchers.IO) {
            val found = mutableListOf<Triple<File, Boolean, Pair<Long, Long>>>() // file, shell, (size, mtime)
            val root = Environment.getExternalStorageDirectory()
            if (Perms.hasAllFiles(ctx)) {
                val progress = Throttle(onProgress)
                root.walkTopDown()
                    .onEnter { d ->
                        progress.report(d.path)
                        !(d.parentFile == root && d.name.equals("Android", true))
                    }
                    .maxDepth(MAX_DEPTH)
                    .forEach { f ->
                        coroutineContext.ensureActive()
                        if (f.isFile && f.extension.lowercase() in installerExt)
                            found += Triple(f, false, f.length() to f.lastModified())
                    }
            }
            if (Shell.ready()) {
                onProgress(File(root, "Android/data").path)
                val r = Shell.run(
                    "find ${Shell.q(File(root, "Android/data").path)} -type f \\( -iname '*.apk' -o -iname '*.xapk'" +
                            " -o -iname '*.apks' -o -iname '*.apkm' \\) -exec stat -c '%s|%Y|%n' {} + 2>/dev/null"
                )
                r.out.lineSequence().forEach { line ->
                    val parts = line.split('|', limit = 3)
                    if (parts.size == 3) {
                        val size = parts[0].toLongOrNull() ?: return@forEach
                        val mtime = (parts[1].toLongOrNull() ?: 0L) * 1000
                        found += Triple(File(parts[2]), true, size to mtime)
                    }
                }
            }
            val pm = ctx.packageManager
            found.map { (f, shell, meta) ->
                var pkg: String? = null
                var label: String? = null
                if (!shell && f.extension.equals("apk", true)) {
                    try {
                        @Suppress("DEPRECATION")
                        pm.getPackageArchiveInfo(f.path, 0)?.let { info ->
                            pkg = info.packageName
                            info.applicationInfo?.let { ai ->
                                ai.sourceDir = f.path; ai.publicSourceDir = f.path
                                label = ai.loadLabel(pm).toString()
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
                InstallerFile(f, meta.first, meta.second, shell, pkg, label, pkg?.let { AppScanner.isInstalled(ctx, it) } ?: false)
            }.sortedByDescending { it.size }
        }

    /** Deletes files/folders; returns the number of bytes freed. [shell] items go through Shizuku. */
    suspend fun delete(files: List<Pair<File, Long>>, shell: List<Pair<File, Long>> = emptyList()): Long =
        withContext(Dispatchers.IO) {
            var freed = 0L
            for ((f, size) in files) {
                if (!f.exists()) continue
                val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
                if (ok) freed += size
            }
            shell.chunked(30).forEach { chunk ->
                val r = Shell.run(chunk.joinToString("; ") { "rm -rf -- ${Shell.q(it.first.path)}" })
                if (r.ok) freed += chunk.sumOf { it.second }
            }
            freed
        }

    suspend fun deleteItems(items: List<JunkItem>): Long {
        val (sh, normal) = items.partition { it.shell }
        return delete(normal.map { it.file to it.size }, sh.map { it.file to it.size })
    }
}
