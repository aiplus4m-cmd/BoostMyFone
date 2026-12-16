package com.boostmyfone.app.ui

import android.content.Intent
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.boostmyfone.app.core.AppEntry
import com.boostmyfone.app.core.AppScanner
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.Shell
import com.boostmyfone.app.core.fmtBytes
import com.boostmyfone.app.core.safeStart

enum class AppSort(val label: Int) {
    LAST_USED(R.string.sort_last_used), SIZE(R.string.sort_size), CACHE(R.string.sort_cache),
    INSTALLED(R.string.sort_installed), NAME(R.string.sort_name)
}

enum class AppFilter(val label: Int) {
    USER(R.string.filter_user), SYSTEM(R.string.filter_system), DISABLED(R.string.filter_disabled)
}

private const val DAY = 86_400_000L

/** Days since last use; window length if not used in the window; -1 if unknown. */
fun daysUnused(a: AppEntry, now: Long): Long = when {
    a.lastUsed < 0 -> -1
    a.lastUsed == 0L -> AppScanner.USAGE_WINDOW_DAYS
    else -> (now - a.lastUsed) / DAY
}

/**
 * Opens system screens one after another (uninstall dialogs or App info pages),
 * used when Shizuku is not available.
 */
@Composable
fun rememberIntentQueue(onDone: () -> Unit): (List<Intent>) -> Unit {
    var queue by remember { mutableStateOf(emptyList<Intent>()) }
    lateinit var launchNext: () -> Unit
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        queue = queue.drop(1)
        if (queue.isEmpty()) onDone() else launchNext()
    }
    launchNext = {
        try {
            launcher.launch(queue.first())
        } catch (_: Exception) {
            queue = queue.drop(1)
            if (queue.isEmpty()) onDone()
        }
    }
    return { intents ->
        if (intents.isNotEmpty()) {
            queue = intents
            launchNext()
        }
    }
}

@Composable
fun AppsScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var sort by rememberSaveable { mutableStateOf(AppSort.LAST_USED) }
    var filter by rememberSaveable { mutableStateOf(AppFilter.USER) }
    var confirm by remember { mutableStateOf<AppAction?>(null) }
    LaunchedEffect(Unit) { if (!vm.appsLoaded) vm.loadApps() }
    val now = remember(vm.apps) { System.currentTimeMillis() }
    val shown = remember(vm.apps, sort, filter) {
        val list = when (filter) {
            AppFilter.USER -> vm.apps.filter { !it.isSystem && it.enabled }
            AppFilter.SYSTEM -> vm.apps.filter { it.isSystem && it.enabled }
            AppFilter.DISABLED -> vm.apps.filter { !it.enabled }
        }
        when (sort) {
            AppSort.LAST_USED -> list.sortedWith(compareByDescending<AppEntry> { daysUnused(it, now) }.thenBy { it.lastUsed })
            AppSort.SIZE -> list.sortedByDescending { it.totalBytes }
            AppSort.CACHE -> list.sortedByDescending { it.cacheBytes }
            AppSort.INSTALLED -> list.sortedBy { it.installTime }
            AppSort.NAME -> list.sortedBy { it.label.lowercase() }
        }
    }
    val queue = rememberIntentQueue { vm.appSelected.clear(); vm.loadApps() }
    val selected = vm.appSelected.toList()

    fun perform(action: AppAction) {
        val pkgs = vm.appSelected.toList()
        if (vm.shizukuReady && (action != AppAction.CLEAR_CACHE || Shell.canClearAppCache)) {
            vm.runShellAction(action, pkgs) { failed ->
                // e.g. system apps that refuse: fall back to App info pages
                queue(failed.map { Perms.appDetailsIntent(it) })
            }
        } else {
            val intents = pkgs.map {
                if (action == AppAction.UNINSTALL) Perms.uninstallIntent(it).putExtra(Intent.EXTRA_RETURN_RESULT, true)
                else Perms.appDetailsIntent(it)
            }
            queue(intents)
        }
    }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!vm.hasUsage) item {
                PermissionCard(stringResource(R.string.perm_usage_title), stringResource(R.string.perm_usage_desc)) {
                    ctx.safeStart(Perms.usageAccessIntent())
                }
            }
            if (!vm.shizukuReady) item { ShizukuCard(vm, compact = true) }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppFilter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f; vm.appSelected.clear() }, label = { Text(stringResource(f.label)) })
                    }
                }
            }
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.sort_by), style = MaterialTheme.typography.labelLarge)
                    AppSort.entries.forEach { s ->
                        FilterChip(selected = sort == s, onClick = { sort = s }, label = { Text(stringResource(s.label)) })
                    }
                }
            }
            if (vm.appsLoading) item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                item {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.apps_count, shown.size), style = MaterialTheme.typography.labelLarge)
                        if (vm.hasUsage) {
                            AssistChip(
                                onClick = { vm.setAppSelection(shown.filter { daysUnused(it, now) >= 30 }.map { it.pkg }) },
                                label = { Text(stringResource(R.string.select_unused, 30)) },
                            )
                            AssistChip(
                                onClick = { vm.setAppSelection(shown.filter { daysUnused(it, now) >= 60 }.map { it.pkg }) },
                                label = { Text(stringResource(R.string.select_unused, 60)) },
                            )
                        }
                        AssistChip(onClick = { vm.setAppSelection(shown.map { it.pkg }) }, label = { Text(stringResource(R.string.select_all)) })
                        if (selected.isNotEmpty())
                            AssistChip(onClick = { vm.appSelected.clear() }, label = { Text(stringResource(R.string.select_none)) })
                    }
                }
                items(shown, key = { it.pkg }) { app ->
                    AppRow(
                        app, now, vm.hasUsage,
                        checked = app.pkg in vm.appSelected,
                        keep = app.pkg in vm.keepList,
                        onToggle = { vm.toggleApp(app.pkg) },
                        onKeep = { vm.toggleKeep(app.pkg) },
                    )
                }
            }
        }

        if (selected.isNotEmpty()) {
            Surface(tonalElevation = 6.dp, shadowElevation = 6.dp) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.selected_count, selected.size), fontWeight = FontWeight.Bold)
                    if (!vm.shizukuReady) Text(stringResource(R.string.no_shizuku_hint), style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (filter == AppFilter.DISABLED) {
                            Button(onClick = { perform(AppAction.ENABLE) }, enabled = !vm.busy) { Text(stringResource(R.string.act_enable)) }
                        } else {
                            if (filter == AppFilter.USER)
                                Button(onClick = { confirm = AppAction.UNINSTALL }, enabled = !vm.busy) { Text(stringResource(R.string.uninstall)) }
                            Button(onClick = { confirm = AppAction.DISABLE }, enabled = !vm.busy) { Text(stringResource(R.string.act_disable)) }
                            OutlinedButton(onClick = { perform(AppAction.FORCE_STOP) }, enabled = !vm.busy) { Text(stringResource(R.string.act_force_stop)) }
                            OutlinedButton(onClick = { perform(AppAction.CLEAR_CACHE) }, enabled = !vm.busy) { Text(stringResource(R.string.act_clear_cache)) }
                        }
                    }
                }
            }
        }
    }

    confirm?.let { action ->
        val text = when (action) {
            AppAction.UNINSTALL -> stringResource(R.string.confirm_uninstall, selected.size)
            else -> stringResource(
                if (filter == AppFilter.SYSTEM) R.string.confirm_disable_system else R.string.confirm_disable,
                selected.size,
            )
        }
        ConfirmDialog(
            text = text,
            confirmLabel = stringResource(if (action == AppAction.UNINSTALL) R.string.uninstall else R.string.act_disable),
            onConfirm = { confirm = null; perform(action) },
            onDismiss = { confirm = null },
        )
    }
}

@Composable
private fun AppRow(
    app: AppEntry, now: Long, hasUsage: Boolean, checked: Boolean, keep: Boolean,
    onToggle: () -> Unit, onKeep: () -> Unit,
) {
    val ctx = LocalContext.current
    val dateFmt = remember { DateFormat.getDateFormat(ctx) }
    SectionCard(Modifier.clickable(onClick = onToggle)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { onToggle() })
            if (app.icon != null) Image(app.icon, null, Modifier.size(40.dp)) else Spacer(Modifier.size(40.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val d = daysUnused(app, now)
                val usedText = when {
                    d < 0 -> stringResource(R.string.last_used_unknown)
                    app.lastUsed == 0L -> stringResource(R.string.unused_long, AppScanner.USAGE_WINDOW_DAYS.toInt())
                    d == 0L -> stringResource(R.string.last_used_today)
                    else -> stringResource(R.string.last_used_on, dateFmt.format(app.lastUsed), d.toInt())
                }
                Text(
                    usedText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (d >= 30) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hasUsage) Text(
                    stringResource(R.string.app_size_line, ctx.fmtBytes(app.totalBytes), ctx.fmtBytes(app.cacheBytes)),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (keep) Text(stringResource(R.string.keep_running_badge), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onKeep) {
                Icon(
                    if (keep) Icons.Filled.Star else Icons.Outlined.Star,
                    stringResource(R.string.keep_running),
                    tint = if (keep) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                )
            }
            IconButton(onClick = { ctx.safeStart(Perms.appDetailsIntent(app.pkg)) }) {
                Icon(Icons.Filled.Info, stringResource(R.string.app_info))
            }
        }
    }
}
