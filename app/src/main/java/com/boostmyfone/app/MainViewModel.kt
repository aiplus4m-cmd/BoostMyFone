package com.boostmyfone.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.boostmyfone.app.core.AppEntry
import com.boostmyfone.app.core.AppScanner
import com.boostmyfone.app.core.BoostResult
import com.boostmyfone.app.core.InstallerFile
import com.boostmyfone.app.core.JunkScanner
import com.boostmyfone.app.core.JunkType
import com.boostmyfone.app.core.KeepList
import com.boostmyfone.app.core.LargeFile
import com.boostmyfone.app.core.MemoryTool
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.SAFE_JUNK
import com.boostmyfone.app.core.ScanResult
import com.boostmyfone.app.core.Shell
import com.boostmyfone.app.core.StorageTool
import com.boostmyfone.app.core.fmtBytes
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

data class QuickResult(val ramFreed: Long, val appsStopped: Int, val junkFreed: Long)

enum class AppAction { UNINSTALL, DISABLE, ENABLE, FORCE_STOP, CLEAR_CACHE, CLEAR_DATA }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Application get() = getApplication()

    var ram by mutableStateOf(MemoryTool.ram(app)); private set
    var storage by mutableStateOf(StorageTool.internal()); private set
    var hasAllFiles by mutableStateOf(Perms.hasAllFiles(app)); private set
    var hasUsage by mutableStateOf(Perms.hasUsageAccess(app)); private set

    // Shizuku
    var shizukuInstalled by mutableStateOf(Shell.isInstalled(app)); private set
    var shizukuRunning by mutableStateOf(Shell.isRunning()); private set
    var shizukuReady by mutableStateOf(Shell.ready()); private set

    /** One-off message shown in a snackbar. */
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false); private set

    // One-tap optimise
    var optimizing by mutableStateOf(false); private set
    var quickResult by mutableStateOf<QuickResult?>(null); private set

    // RAM only
    var boosting by mutableStateOf(false); private set
    var boostResult by mutableStateOf<BoostResult?>(null); private set

    // Junk
    var scanning by mutableStateOf(false); private set
    var scanPath by mutableStateOf(""); private set
    var scanResult by mutableStateOf<ScanResult?>(null); private set
    val selectedTypes = mutableStateListOf<JunkType>().apply { addAll(SAFE_JUNK) }
    var cleaning by mutableStateOf(false); private set
    var lastCleaned by mutableStateOf<Long?>(null); private set

    // Large files
    var largeScanning by mutableStateOf(false); private set
    var largeScanned by mutableStateOf(false); private set
    var largeFiles by mutableStateOf<List<LargeFile>>(emptyList()); private set
    val largeSelected = mutableStateListOf<String>()
    var largeDeleted by mutableStateOf<Long?>(null); private set

    // Installer files
    var instScanning by mutableStateOf(false); private set
    var instScanned by mutableStateOf(false); private set
    var installers by mutableStateOf<List<InstallerFile>>(emptyList()); private set
    val instSelected = mutableStateListOf<String>()

    // Apps
    var appsLoading by mutableStateOf(false); private set
    var appsLoaded by mutableStateOf(false); private set
    var apps by mutableStateOf<List<AppEntry>>(emptyList()); private set
    val appSelected = mutableStateListOf<String>()
    var keepList by mutableStateOf(KeepList.get(app)); private set

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refreshShizuku() }
    private val binderReceived = Shizuku.OnBinderReceivedListener { refreshShizuku() }
    private val binderDead = Shizuku.OnBinderDeadListener { refreshShizuku() }

    init {
        try {
            Shizuku.addRequestPermissionResultListener(shizukuListener)
            Shizuku.addBinderReceivedListenerSticky(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
        } catch (_: Throwable) {
        }
    }

    override fun onCleared() {
        try {
            Shizuku.removeRequestPermissionResultListener(shizukuListener)
            Shizuku.removeBinderReceivedListener(binderReceived)
            Shizuku.removeBinderDeadListener(binderDead)
        } catch (_: Throwable) {
        }
    }

    private fun refreshShizuku() {
        shizukuInstalled = Shell.isInstalled(ctx)
        shizukuRunning = Shell.isRunning()
        shizukuReady = Shell.ready()
    }

    fun requestShizuku() = Shell.requestPermission()

    fun refresh() {
        ram = MemoryTool.ram(ctx)
        storage = StorageTool.internal()
        hasAllFiles = Perms.hasAllFiles(ctx)
        refreshShizuku()
        val usage = Perms.hasUsageAccess(ctx)
        val usageGranted = usage && !hasUsage
        hasUsage = usage
        if (appsLoaded) {
            if (usageGranted) loadApps() else apps = apps.filter { AppScanner.isInstalled(ctx, it.pkg) }
        }
    }

    fun quickOptimize() {
        if (optimizing) return
        viewModelScope.launch {
            optimizing = true
            quickResult = null
            val storageBefore = StorageTool.internal().free
            val boost = MemoryTool.boost(ctx)
            val scan = JunkScanner.scan(ctx) {}
            JunkScanner.deleteItems(scan.items.filter { it.type in SAFE_JUNK })
            if (shizukuReady) Shell.trimCaches()
            val freed = (StorageTool.internal().free - storageBefore).coerceAtLeast(0)
            quickResult = QuickResult(boost.freedBytes, boost.stoppedApps, freed)
            scanResult = null
            refresh()
            optimizing = false
        }
    }

    fun boostRam() {
        if (boosting) return
        viewModelScope.launch {
            boosting = true
            boostResult = MemoryTool.boost(ctx)
            refresh()
            boosting = false
        }
    }

    fun scanJunk() {
        if (scanning) return
        viewModelScope.launch {
            scanning = true
            lastCleaned = null
            scanResult = null
            scanResult = JunkScanner.scan(ctx) { scanPath = it }
            scanning = false
        }
    }

    fun toggleType(t: JunkType) {
        if (t in selectedTypes) selectedTypes.remove(t) else selectedTypes.add(t)
    }

    fun cleanSelected() {
        val result = scanResult ?: return
        if (cleaning) return
        viewModelScope.launch {
            cleaning = true
            lastCleaned = JunkScanner.deleteItems(result.items.filter { it.type in selectedTypes })
            scanResult = ScanResult(result.items.filter { it.type !in selectedTypes })
            refresh()
            cleaning = false
        }
    }

    /** Clear the cache of every app via the shell (Shizuku). */
    fun trimAllCaches() {
        viewModelScope.launch {
            busy = true
            val before = StorageTool.internal().free
            val r = Shell.trimCaches()
            refresh()
            val freed = (storage.free - before).coerceAtLeast(0)
            message = if (r.ok) ctx.getString(R.string.cleaned_msg, ctx.fmtBytes(freed))
            else ctx.getString(R.string.action_failed, r.err.take(120))
            busy = false
        }
    }

    fun scanLarge(minBytes: Long = 50L * 1024 * 1024) {
        if (largeScanning) return
        viewModelScope.launch {
            largeScanning = true
            largeDeleted = null
            largeSelected.clear()
            largeFiles = JunkScanner.scanLarge(ctx, minBytes) { scanPath = it }
            largeScanned = true
            largeScanning = false
        }
    }

    fun toggleLarge(path: String) {
        if (path in largeSelected) largeSelected.remove(path) else largeSelected.add(path)
    }

    fun deleteLargeSelected() {
        viewModelScope.launch {
            val sel = largeFiles.filter { it.file.path in largeSelected }
            largeDeleted = JunkScanner.delete(sel.map { it.file to it.size })
            largeFiles = largeFiles.filter { it.file.exists() }
            largeSelected.clear()
            refresh()
        }
    }

    fun scanInstallers() {
        if (instScanning) return
        viewModelScope.launch {
            instScanning = true
            instSelected.clear()
            installers = JunkScanner.scanInstallers(ctx) { scanPath = it }
            instScanned = true
            instScanning = false
        }
    }

    fun toggleInstaller(path: String) {
        if (path in instSelected) instSelected.remove(path) else instSelected.add(path)
    }

    fun setInstallerSelection(paths: Collection<String>) {
        instSelected.clear(); instSelected.addAll(paths)
    }

    fun deleteInstallersSelected() {
        viewModelScope.launch {
            val sel = installers.filter { it.file.path in instSelected }
            val (sh, normal) = sel.partition { it.shell }
            val freed = JunkScanner.delete(normal.map { it.file to it.size }, sh.map { it.file to it.size })
            message = ctx.getString(R.string.cleaned_msg, ctx.fmtBytes(freed))
            installers = installers.filter { it.file.path !in instSelected || (!it.shell && it.file.exists()) }
            instSelected.clear()
            refresh()
        }
    }

    fun loadApps() {
        if (appsLoading) return
        viewModelScope.launch {
            appsLoading = true
            apps = AppScanner.load(ctx)
            appSelected.retainAll(apps.map { it.pkg }.toSet())
            appsLoaded = true
            appsLoading = false
        }
    }

    fun toggleApp(pkg: String) {
        if (pkg in appSelected) appSelected.remove(pkg) else appSelected.add(pkg)
    }

    fun setAppSelection(pkgs: Collection<String>) {
        appSelected.clear(); appSelected.addAll(pkgs)
    }

    fun toggleKeep(pkg: String) {
        keepList = KeepList.toggle(ctx, pkg)
    }

    /** Runs an action through Shizuku. Returns packages that failed. */
    fun runShellAction(action: AppAction, pkgs: List<String>, onFailed: (List<String>) -> Unit = {}) {
        viewModelScope.launch {
            busy = true
            val before = StorageTool.internal().free
            val failed = mutableListOf<String>()
            for (p in pkgs) {
                val r = when (action) {
                    AppAction.UNINSTALL -> Shell.uninstall(p)
                    AppAction.DISABLE -> Shell.disable(p)
                    AppAction.ENABLE -> Shell.enable(p)
                    AppAction.FORCE_STOP -> Shell.forceStop(p)
                    AppAction.CLEAR_CACHE -> Shell.clearCache(p)
                    AppAction.CLEAR_DATA -> Shell.clearData(p)
                }
                if (!r.ok) failed += p
            }
            val done = pkgs.size - failed.size
            refresh()
            val freed = (storage.free - before).coerceAtLeast(0)
            message = buildString {
                append(ctx.getString(R.string.action_done, done, pkgs.size))
                if (action == AppAction.CLEAR_CACHE || action == AppAction.CLEAR_DATA || action == AppAction.UNINSTALL)
                    append(" · ").append(ctx.getString(R.string.cleaned_msg, ctx.fmtBytes(freed)))
            }
            appSelected.clear()
            busy = false
            if (action != AppAction.FORCE_STOP) loadApps()
            if (failed.isNotEmpty()) onFailed(failed)
        }
    }
}
