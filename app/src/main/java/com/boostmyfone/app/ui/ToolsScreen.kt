package com.boostmyfone.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boostmyfone.app.MainViewModel
import com.boostmyfone.app.R
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.fmtBytes
import com.boostmyfone.app.core.safeStart

@Composable
fun ToolsScreen(vm: MainViewModel) {
    val ctx = LocalContext.current
    val requestFiles = rememberAllFilesRequest(vm)
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ShizukuCard(vm)

        SectionCard {
            Text(stringResource(R.string.tool_ram_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(stringResource(if (vm.shizukuReady) R.string.tool_ram_desc_shizuku else R.string.tool_ram_desc), style = MaterialTheme.typography.bodySmall)
            vm.boostResult?.let {
                Text(stringResource(R.string.tool_ram_result, ctx.fmtBytes(it.freedBytes), it.stoppedApps), color = levelColor(0f))
            }
            Button(onClick = vm::boostRam, enabled = !vm.boosting) {
                if (vm.boosting) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.tool_ram_button))
            }
        }

        ToolCard(R.string.tool_anim_title, R.string.tool_anim_desc) {
            ctx.safeStart(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS), Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
        }
        ToolCard(R.string.tool_battery_title, R.string.tool_battery_desc) {
            ctx.safeStart(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        ToolCard(R.string.tool_apps_title, R.string.tool_apps_desc) {
            ctx.safeStart(Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS))
        }
        ToolCard(R.string.tool_storage_title, R.string.tool_storage_desc) {
            ctx.safeStart(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        }
        ToolCard(R.string.tool_files_title, R.string.tool_files_desc, onClick = requestFiles)
        ToolCard(R.string.tool_usage_title, R.string.tool_usage_desc) {
            ctx.safeStart(Perms.usageAccessIntent())
        }

        SectionCard {
            Text(stringResource(R.string.tips_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            stringArrayResource(R.array.tips).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun ToolCard(title: Int, desc: Int, onClick: () -> Unit) {
    SectionCard {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(desc), style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = onClick) { Text(stringResource(R.string.open)) }
    }
}
