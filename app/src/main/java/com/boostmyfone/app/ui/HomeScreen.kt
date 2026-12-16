package com.boostmyfone.app.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.boostmyfone.app.MainViewModel
import com.boostmyfone.app.R
import com.boostmyfone.app.core.fmtBytes

@Composable
fun HomeScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Gauge(vm.ram.percent, stringResource(R.string.ram))
                    Text(
                        stringResource(R.string.used_of, ctx.fmtBytes(vm.ram.used), ctx.fmtBytes(vm.ram.total)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Gauge(vm.storage.percent, stringResource(R.string.storage))
                    Text(
                        stringResource(R.string.used_of, ctx.fmtBytes(vm.storage.used), ctx.fmtBytes(vm.storage.total)),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        Button(
            onClick = vm::quickOptimize,
            enabled = !vm.optimizing,
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            if (vm.optimizing) {
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.optimizing), style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(Icons.Filled.Refresh, null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.optimize_now), style = MaterialTheme.typography.titleMedium)
            }
        }
        Text(
            stringResource(if (vm.shizukuReady) R.string.optimize_desc_shizuku else R.string.optimize_desc),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        vm.quickResult?.let { r ->
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, null, tint = levelColor(0f))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.result_title), fontWeight = FontWeight.Bold)
                }
                StatLine(stringResource(R.string.ram_freed), ctx.fmtBytes(r.ramFreed))
                StatLine(stringResource(R.string.apps_stopped), r.appsStopped.toString())
                StatLine(stringResource(R.string.junk_removed), ctx.fmtBytes(r.junkFreed))
            }
        }

        if (!vm.hasAllFiles) FilesPermissionCard(vm)
        if (!vm.shizukuReady) ShizukuCard(vm, compact = true)

        SectionCard {
            Text(stringResource(R.string.device_info), fontWeight = FontWeight.Bold)
            StatLine(stringResource(R.string.device_model), "${Build.MANUFACTURER} ${Build.MODEL}")
            StatLine(stringResource(R.string.android_version), "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            StatLine(stringResource(R.string.ram_available), ctx.fmtBytes(vm.ram.avail))
            StatLine(stringResource(R.string.storage_free), ctx.fmtBytes(vm.storage.free))
            StatLine(
                stringResource(R.string.memory_state),
                stringResource(if (vm.ram.lowMemory) R.string.memory_low else R.string.memory_ok),
            )
        }
    }
}
