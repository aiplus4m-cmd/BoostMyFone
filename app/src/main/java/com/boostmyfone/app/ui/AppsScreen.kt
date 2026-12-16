package com.boostmyfone.app.ui

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.boostmyfone.app.MainViewModel
import com.boostmyfone.app.R
import com.boostmyfone.app.core.AppEntry
import com.boostmyfone.app.core.AppScanner
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.fmtBytes
import com.boostmyfone.app.core.safeStart

enum class AppSort(val label: Int) {
    SIZE(R.string.sort_size), CACHE(R.string.sort_cache), UNUSED(R.string.sort_unused), NAME(R.string.sort_name)
}

private const val DAY = 86_400_000L

private fun daysUnused(a: AppEntry, now: Long): Long = when {
    a.lastUsed < 0 -> -1
    a.lastUsed == 0L -> AppScanner.USAGE_WINDOW_DAYS
    else -> (now - a.lastUsed) / DAY
}

@Composable
fun AppsScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    var sort by rememberSaveable { mutableStateOf(AppSort.SIZE) }
    LaunchedEffect(Unit) { if (!vm.appsLoaded) vm.loadApps() }
    val now = remember(vm.apps) { System.currentTimeMillis() }
    val sorted = remember(vm.apps, sort) {
        when (sort) {
            AppSort.SIZE -> vm.apps.sortedByDescending { it.totalBytes }
            AppSort.CACHE -> vm.apps.sortedByDescending { it.cacheBytes }
            AppSort.UNUSED -> vm.apps.sortedByDescending { daysUnused(it, now) }
            AppSort.NAME -> vm.apps.sortedBy { it.label.lowercase() }
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!vm.hasUsage) item {
            PermissionCard(
                stringResource(R.string.perm_usage_title),
                stringResource(R.string.perm_usage_desc),
            ) { ctx.safeStart(Perms.usageAccessIntent()) }
        }
        item {
            Text(stringResource(R.string.apps_hint), style = MaterialTheme.typography.bodySmall)
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppSort.entries.forEach { s ->
                    FilterChip(selected = sort == s, onClick = { sort = s }, label = { Text(stringResource(s.label)) })
                }
            }
        }
        if (vm.appsLoading) item {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            item {
                Text(
                    stringResource(R.string.apps_count, vm.apps.size),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            items(sorted, key = { it.pkg }) { app -> AppRow(app, now, vm.hasUsage) }
        }
    }
}

@Composable
private fun AppRow(app: AppEntry, now: Long, hasUsage: Boolean) {
    val ctx = LocalContext.current
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (app.icon != null) Image(app.icon, null, Modifier.size(40.dp)) else Spacer(Modifier.size(40.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val sizeText = if (hasUsage)
                    stringResource(R.string.app_size_line, ctx.fmtBytes(app.totalBytes), ctx.fmtBytes(app.cacheBytes))
                else app.pkg
                Text(sizeText, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val d = daysUnused(app, now)
                if (d >= 30) {
                    val txt = if (d >= AppScanner.USAGE_WINDOW_DAYS) stringResource(R.string.unused_long, AppScanner.USAGE_WINDOW_DAYS.toInt())
                    else stringResource(R.string.unused_days, d.toInt())
                    Text(txt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
            IconButton(onClick = { ctx.safeStart(Perms.appDetailsIntent(app.pkg)) }) {
                Icon(Icons.Filled.Info, stringResource(R.string.app_info))
            }
            IconButton(onClick = { ctx.safeStart(Perms.uninstallIntent(app.pkg), fallback = null) }) {
                Icon(Icons.Filled.Delete, stringResource(R.string.uninstall))
            }
        }
    }
}
