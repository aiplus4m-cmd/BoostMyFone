package com.boostmyfone.app.ui

import android.content.Intent
import android.os.Build
import android.os.storage.StorageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boostmyfone.app.MainViewModel
import com.boostmyfone.app.R
import com.boostmyfone.app.core.JunkItem
import com.boostmyfone.app.core.JunkType
import com.boostmyfone.app.core.fmtBytes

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
    val requestFiles = rememberAllFilesRequest(vm)
    val clearCacheLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        vm.refresh()
    }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!vm.hasAllFiles) FilesPermissionCard(vm)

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

        // ---- System-wide cache (Android 11+) ----
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            SectionCard {
                Text(stringResource(R.string.all_cache_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.all_cache_desc), style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    if (!vm.hasAllFiles) requestFiles()
                    else try {
                        clearCacheLauncher.launch(Intent(StorageManager.ACTION_CLEAR_APP_CACHE))
                    } catch (_: Exception) {
                    }
                }) { Text(stringResource(R.string.all_cache_button)) }
            }
        }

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
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.toggleLarge(lf.file.path) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = lf.file.path in vm.largeSelected, onCheckedChange = { vm.toggleLarge(lf.file.path) })
                        Column(Modifier.weight(1f)) {
                            Text(lf.file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                lf.file.parent.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(ctx.fmtBytes(lf.size), fontWeight = FontWeight.SemiBold)
                    }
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
            items.take(40).forEach {
                Text(it.file.path, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (items.size > 40) Text("…", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ConfirmDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.confirm_title)) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
