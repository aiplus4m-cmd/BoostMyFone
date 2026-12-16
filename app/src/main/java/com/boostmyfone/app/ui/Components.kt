package com.boostmyfone.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.boostmyfone.app.MainViewModel
import com.boostmyfone.app.R
import com.boostmyfone.app.core.Perms
import com.boostmyfone.app.core.Shell
import com.boostmyfone.app.core.safeStart
import kotlin.math.roundToInt

private val LightColors = lightColorScheme(
    primary = Color(0xFF00897B),
    secondary = Color(0xFF0066CC),
    tertiary = Color(0xFFFF8F00),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF4DD0A1),
    secondary = Color(0xFF7FB3FF),
    tertiary = Color(0xFFFFB74D),
)

@Composable
fun BoostTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}

fun levelColor(p: Float): Color = when {
    p >= 0.85f -> Color(0xFFE53935)
    p >= 0.65f -> Color(0xFFFB8C00)
    else -> Color(0xFF00B894)
}

@Composable
fun Gauge(percent: Float, label: String, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(percent.coerceIn(0f, 1f), tween(900), label = "gauge")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val color = levelColor(anim)
    Box(modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 12.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 135f, 270f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(color, 135f, 270f * anim, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(anim * 100).roundToInt()}%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
fun PermissionCard(title: String, desc: String, onGrant: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
            Button(onClick = onGrant) { Text(stringResource(R.string.grant)) }
        }
    }
}

@Composable
fun rememberAllFilesRequest(vm: MainViewModel): () -> Unit {
    val ctx = LocalContext.current
    val legacy = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        vm.refresh()
    }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ctx.safeStart(Perms.allFilesIntent(ctx))
        else legacy.launch(Perms.legacyStoragePermissions)
    }
}

@Composable
fun FilesPermissionCard(vm: MainViewModel) {
    val request = rememberAllFilesRequest(vm)
    PermissionCard(
        stringResource(R.string.perm_files_title),
        stringResource(R.string.perm_files_desc),
        request,
    )
}

@Composable
fun OnResume(action: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    val current by rememberUpdatedState(action)
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) current() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
}

@Composable
fun StatLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ShizukuCard(vm: MainViewModel, compact: Boolean = false) {
    val ctx = LocalContext.current
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (vm.shizukuReady) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(if (vm.shizukuReady) R.string.shizuku_ready_title else R.string.shizuku_title),
                fontWeight = FontWeight.Bold,
            )
            when {
                vm.shizukuReady -> Text(stringResource(R.string.shizuku_ready_desc), style = MaterialTheme.typography.bodySmall)
                !vm.shizukuInstalled -> {
                    Text(stringResource(R.string.shizuku_desc), style = MaterialTheme.typography.bodySmall)
                    if (!compact) Text(stringResource(R.string.shizuku_steps), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            ctx.safeStart(
                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${Shell.SHIZUKU_PKG}")),
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")),
                            )
                        }) { Text(stringResource(R.string.shizuku_install)) }
                    }
                }
                !vm.shizukuRunning -> {
                    Text(stringResource(R.string.shizuku_not_running), style = MaterialTheme.typography.bodySmall)
                    if (!compact) Text(stringResource(R.string.shizuku_steps), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = {
                        ctx.packageManager.getLaunchIntentForPackage(Shell.SHIZUKU_PKG)?.let { ctx.safeStart(it) }
                    }) { Text(stringResource(R.string.shizuku_open)) }
                }
                else -> {
                    Text(stringResource(R.string.shizuku_need_permission), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = vm::requestShizuku) { Text(stringResource(R.string.grant)) }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(R.string.delete),
    title: String = stringResource(R.string.confirm_title_generic),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
