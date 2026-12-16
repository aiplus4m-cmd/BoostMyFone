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
import com.boostmyfone.app.core.JunkScanner
import com.boostmyfone.app.core.JunkType
import com.boostmyfone.app.core.LargeFile
import com.boostmyfone.app.core.MemoryTool
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.SAFE_JUNK
import com.boostmyfone.app.core.ScanResult
import com.boostmyfone.app.core.StorageTool
import kotlinx.coroutines.launch

data class QuickResult(val ramFreed: Long, val appsStopped: Int, val junkFreed: Long)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Application get() = getApplication()

    var ram by mutableStateOf(MemoryTool.ram(app)); private set
    var storage by mutableStateOf(StorageTool.internal()); private set
    var hasAllFiles by mutableStateOf(Perms.hasAllFiles(app)); private set
    var hasUsage by mutableStateOf(Perms.hasUsageAccess(app)); private set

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

    // Apps
    var appsLoading by mutableStateOf(false); private set
    var appsLoaded by mutableStateOf(false); private set
    var apps by mutableStateOf<List<AppEntry>>(emptyList()); private set

    fun refresh() {
        ram = MemoryTool.ram(ctx)
        storage = StorageTool.internal()
        hasAllFiles = Perms.hasAllFiles(ctx)
        val usage = Perms.hasUsageAccess(ctx)
        val usageGranted = usage && !hasUsage
        hasUsage = usage
        if (appsLoaded) {
            if (usageGranted) loadApps()
            else apps = apps.filter { AppScanner.isInstalled(ctx, it.pkg) }
        }
    }

    fun quickOptimize() {
        if (optimizing) return
        viewModelScope.launch {
            optimizing = true
            quickResult = null
            val boost = MemoryTool.boost(ctx)
            val scan = JunkScanner.scan(ctx) {}
            val safe = scan.items.filter { it.type in SAFE_JUNK }
            val freed = JunkScanner.delete(safe.map { it.file to it.size })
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
            val items = result.items.filter { it.type in selectedTypes }
            lastCleaned = JunkScanner.delete(items.map { it.file to it.size })
            scanResult = ScanResult(result.items.filter { it.type !in selectedTypes })
            refresh()
            cleaning = false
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

    fun loadApps() {
        if (appsLoading) return
        viewModelScope.launch {
            appsLoading = true
            apps = AppScanner.load(ctx)
            appsLoaded = true
            appsLoading = false
        }
    }
}
