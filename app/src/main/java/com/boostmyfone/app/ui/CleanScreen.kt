package com.boostmyfone.app.ui

import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boostmyfone.app.AppAction
import com.boostmyfone.app.MainViewModel
import com.boostmyfone.app.R
import com.boostmyfone.app.core.AppScanner
import com.boostmyfone.app.core.Browsers
import com.boostmyfone.app.core.JunkItem
import com.boostmyfone.app.core.JunkType
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.Shell
import com.boostmyfone.app.core.fmtBytes
import com.boostmyfone.app.core.safeStart

private fun JunkType.title(): Int = when (this) {
    JunkType.CACHE -> R.string.junk_cache
    JunkType.TEMP -> R.string.junk_temp
    JunkType.LOG -> R.string.junk_log
    JunkType.THUMB -> R.string.junk_thumb
    JunkType.APK -> R.string.junk_apk
    JunkType.EMPTY_DIR -> R.string.junk_empty
}

private fun JunkType.desc(): Int = when (this) {
    JunkType.CACHE -> R.string.junk_cache_desc
    JunkType.TEMP -> R.string.junk_temp_desc
    JunkType.LOG -> R.string.junk_log_desc
    JunkType.THUMB -> R.string.junk_thumb_desc
    JunkType.APK -> R.string.junk_apk_desc
    JunkType.EMPTY_DIR -> R.string.junk_empty_desc
}

@Composable
fun CleanScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var confirmJunk by remember { mutableStateOf(false) }
    var confirmLarge by remember { mutableStateOf(false) }
    var confirmInst by remember { mutableStateOf(false) }
    val requestFiles = rememberAllFilesRequest(vm)
    val clearCacheLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.refresh()
    }
    LaunchedEffect(Unit) { if (!vm.appsLoaded) vm.loadApps() }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!vm.hasAllFiles) FilesPermissionCard(vm)
        if (!vm.shizukuReady) ShizukuCard(vm, compact = true)

        // ---- Junk files ----
        SectionCard {
            Text(stringResource(R.string.junk_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            val result = vm.scanResult
            when {
                vm.scanning -> {
                    Text(stringResource(R.string.scanning))
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(vm.scanPath, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                result == null -> {
                    Text(stringResource(R.string.scan_hint), style = MaterialTheme.typography.bodySmall)
                    vm.lastCleaned?.let { Text(stringResource(R.string.cleaned_msg, ctx.fmtBytes(it)), color = levelColor(0f)) }
                    Button(onClick = vm::scanJunk) { Text(stringResource(R.string.scan)) }
                }
                else -> {
                    Text(
                        stringResource(R.string.found_total, ctx.fmtBytes(result.total)),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    vm.lastCleaned?.let { Text(stringResource(R.string.cleaned_msg, ctx.fmtBytes(it)), color = levelColor(0f)) }
                    if (result.items.isEmpty()) Text(stringResource(R.string.no_junk))
                    JunkType.entries.forEach { type ->
                        val items = result.byType[type].orEmpty()
                        if (items.isNotEmpty()) {
                            JunkRow(type, items, checked = type in vm.selectedTypes) { vm.toggleType(type) }
                        }
                    }
                    val selectedSize = result.sizeOf(vm.selectedTypes.toList())
                    val selectedCount = result.items.count { it.type in vm.selectedTypes }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = vm::scanJunk) { Text(stringResource(R.string.rescan)) }
                        Button(
                            onClick = {
                                if (JunkType.APK in vm.selectedTypes && result.byType[JunkType.APK].orEmpty().isNotEmpty()) confirmJunk = true
                                else vm.cleanSelected()
                            },
                            enabled = selectedCount > 0 && !vm.cleaning,
                        ) { Text(stringResource(R.string.clean_selected, ctx.fmtBytes(selectedSize))) }
                    }
                }
            }
        }

        // ---- System-wide cache ----
        SectionCard {
            Text(stringResource(R.string.all_cache_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(if (vm.shizukuReady) R.string.all_cache_desc_shizuku else R.string.all_cache_desc),
                style = MaterialTheme.typography.bodySmall,
            )
            Button(enabled = !vm.busy, onClick = {
                when {
                    vm.shizukuReady -> vm.trimAllCaches()
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vm.hasAllFiles -> try {
                        clearCacheLauncher.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE))
                    } catch (_: Exception) {
                        ctx.safeStart(Intent(android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                    }
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> requestFiles()
                    else -> ctx.safeStart(Intent(android.provider.Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                }
            }) { Text(stringResource(R.string.all_cache_button)) }
        }

        BrowserCard(vm)

        InstallerCard(vm, requestFiles) { confirmInst = true }

        // ---- Large files ----
        SectionCard {
            Text(stringResource(R.string.large_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.large_desc), style = MaterialTheme.typography.bodySmall)
            if (vm.largeScanning) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(vm.scanPath, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                vm.largeDeleted?.let { Text(stringResource(R.string.cleaned_msg, ctx.fmtBytes(it)), color = levelColor(0f)) }
                if (vm.largeScanned && vm.largeFiles.isEmpty()) Text(stringResource(R.string.no_large))
                vm.largeFiles.forEach { lf ->
                    FileRow(
                        name = lf.file.name, sub = lf.file.parent.orEmpty(), size = ctx.fmtBytes(lf.size),
                        checked = lf.file.path in vm.largeSelected,
                    ) { vm.toggleLarge(lf.file.path) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (vm.hasAllFiles) vm.scanLarge() else requestFiles() }) {
                        Text(stringResource(if (vm.largeScanned) R.string.rescan else R.string.scan))
                    }
                    if (vm.largeSelected.isNotEmpty()) {
                        val size = vm.largeFiles.filter { it.file.path in vm.largeSelected }.sumOf { it.size }
                        Button(onClick = { confirmLarge = true }) {
                            Text(stringResource(R.string.delete_selected, ctx.fmtBytes(size)))
                        }
                    }
                }
            }
        }
    }

    if (confirmJunk) ConfirmDialog(
        text = stringResource(R.string.confirm_apk),
        onConfirm = { confirmJunk = false; vm.cleanSelected() },
        onDismiss = { confirmJunk = false },
    )
    if (confirmLarge) ConfirmDialog(
        text = stringResource(R.string.confirm_large, vm.largeSelected.size),
        onConfirm = { confirmLarge = false; vm.deleteLargeSelected() },
        onDismiss = { confirmLarge = false },
    )
    if (confirmInst) ConfirmDialog(
        text = stringResource(R.string.confirm_large, vm.instSelected.size),
        onConfirm = { confirmInst = false; vm.deleteInstallersSelected() },
        onDismiss = { confirmInst = false },
    )
}

@Composable
private fun FileRow(name: String, sub: String, size: String, checked: Boolean, extra: String? = null, onToggle: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f)) {
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (extra != null) Text(extra, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Text(size, fontWeight = FontWeight.SemiBold)
    }
}

enum class InstSort { SIZE, DATE }

@Composable
private fun InstallerCard(vm: MainViewModel, requestFiles: () -> Unit, onDelete: () -> Unit) {
    val ctx = LocalContext.current
    val dateFmt = remember { DateFormat.getDateFormat(ctx) }
    var sort by rememberSaveable { mutableStateOf(InstSort.SIZE) }
    SectionCard {
        Text(stringResource(R.string.inst_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            stringResource(if (vm.shizukuReady) R.string.inst_desc_shizuku else R.string.inst_desc),
            style = MaterialTheme.typography.bodySmall,
        )
        if (vm.instScanning) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(vm.scanPath, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            return@SectionCard
        }
        if (vm.instScanned) {
            if (vm.installers.isEmpty()) Text(stringResource(R.string.inst_none))
            else {
                Text(
                    stringResource(R.string.found_total, ctx.fmtBytes(vm.installers.sumOf { it.size })) +
                            " · " + stringResource(R.string.items_count, vm.installers.size),
                    fontWeight = FontWeight.SemiBold,
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(onClick = { sort = if (sort == InstSort.SIZE) InstSort.DATE else InstSort.SIZE }, label = {
                        Text(stringResource(if (sort == InstSort.SIZE) R.string.sort_size else R.string.sort_date))
                    })
                    AssistChip(onClick = { vm.setInstallerSelection(vm.installers.map { it.file.path }) }, label = { Text(stringResource(R.string.select_all)) })
                    AssistChip(
                        onClick = { vm.setInstallerSelection(vm.installers.filter { it.installed }.map { it.file.path }) },
                        label = { Text(stringResource(R.string.select_installed)) },
                    )
                    if (vm.instSelected.isNotEmpty())
                        AssistChip(onClick = { vm.setInstallerSelection(emptyList()) }, label = { Text(stringResource(R.string.select_none)) })
                }
                val list = if (sort == InstSort.SIZE) vm.installers else vm.installers.sortedBy { it.modified }
                list.forEach { f ->
                    val sub = (f.file.parent.orEmpty()) + " · " + dateFmt.format(f.modified)
                    val extra = when {
                        f.installed -> stringResource(R.string.inst_installed, f.label ?: f.pkg.orEmpty())
                        f.label != null -> f.label
                        else -> null
                    }
                    FileRow(f.file.name, sub, ctx.fmtBytes(f.size), f.file.path in vm.instSelected, extra) {
                        vm.toggleInstaller(f.file.path)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { if (vm.hasAllFiles || vm.shizukuReady) vm.scanInstallers() else requestFiles() }) {
                Text(stringResource(if (vm.instScanned) R.string.rescan else R.string.scan))
            }
            if (vm.instSelected.isNotEmpty()) {
                val size = vm.installers.filter { it.file.path in vm.instSelected }.sumOf { it.size }
                Button(onClick = onDelete) { Text(stringResource(R.string.delete_selected, ctx.fmtBytes(size))) }
            }
        }
    }
}

private enum class BrowserDialog { HISTORY, CLEAR_DATA }

@Composable
private fun BrowserCard(vm: MainViewModel) {
    val ctx = LocalContext.current
    val browsers = remember(vm.apps) { Browsers.installed(ctx) }
    if (browsers.isEmpty()) return
    var dialog by remember { mutableStateOf<Pair<BrowserDialog, String>?>(null) }
    val queue = rememberIntentQueue { vm.loadApps() }
    SectionCard {
        Text(stringResource(R.string.browser_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.browser_desc), style = MaterialTheme.typography.bodySmall)
        browsers.forEach { pkg ->
            val entry = vm.apps.firstOrNull { it.pkg == pkg }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                entry?.icon?.let { Image(it, null, Modifier.size(36.dp)) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(entry?.label ?: AppScanner.label(ctx, pkg), fontWeight = FontWeight.SemiBold)
                    if (entry != null && vm.hasUsage) Text(
                        stringResource(R.string.app_size_line, ctx.fmtBytes(entry.totalBytes), ctx.fmtBytes(entry.cacheBytes)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !vm.busy, onClick = {
                    if (vm.shizukuReady && Shell.canClearAppCache)
                        vm.runShellAction(AppAction.CLEAR_CACHE, listOf(pkg)) { queue(listOf(Perms.appDetailsIntent(pkg))) }
                    else queue(listOf(Perms.appDetailsIntent(pkg)))
                }) { Text(stringResource(R.string.act_clear_cache)) }
                OutlinedButton(onClick = { dialog = BrowserDialog.HISTORY to pkg }) {
                    Text(stringResource(R.string.browser_history))
                }
                OutlinedButton(enabled = !vm.busy, onClick = { dialog = BrowserDialog.CLEAR_DATA to pkg }) {
                    Text(stringResource(R.string.browser_clear_all))
                }
            }
        }
    }

    dialog?.let { (kind, pkg) ->
        val name = AppScanner.label(ctx, pkg)
        when (kind) {
            BrowserDialog.HISTORY -> AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.browser_history)) },
                text = { Text(stringResource(R.string.browser_history_steps, name)) },
                confirmButton = {
                    TextButton(onClick = {
                        dialog = null
                        ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { ctx.safeStart(it) }
                    }) { Text(stringResource(R.string.browser_open, name)) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
            )
            BrowserDialog.CLEAR_DATA -> ConfirmDialog(
                text = stringResource(
                    if (vm.shizukuReady) R.string.browser_clear_all_confirm else R.string.browser_clear_all_manual, name
                ),
                confirmLabel = stringResource(if (vm.shizukuReady) R.string.delete else R.string.open),
                onConfirm = {
                    dialog = null
                    if (vm.shizukuReady) vm.runShellAction(AppAction.CLEAR_DATA, listOf(pkg))
                    else queue(listOf(Perms.appDetailsIntent(pkg)))
                },
                onDismiss = { dialog = null },
            )
        }
    }
}

@Composable
private fun JunkRow(type: JunkType, items: List<JunkItem>, checked: Boolean, onToggle: () -> Unit) {
    val ctx = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Column(Modifier.weight(1f).clickable { expanded = !expanded }) {
            Text(stringResource(type.title()), fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(type.desc()) + " · " + stringResource(R.string.items_count, items.size),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(ctx.fmtBytes(items.sumOf { it.size }), fontWeight = FontWeight.SemiBold)
    }
    if (expanded) {
        Column(Modifier.padding(start = 48.dp)) {
            items.sortedByDescending { it.size }.take(40).forEach {
                Text(
                    it.file.path + if (it.size > 0) "  (" + ctx.fmtBytes(it.size) + ")" else "",
                    style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (items.size > 40) Text("…", style = MaterialTheme.typography.bodySmall)
        }
    }
}
