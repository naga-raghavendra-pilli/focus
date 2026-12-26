package com.focus.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                darkColorScheme(
                    background = Color(0xFF17212F),
                    surface = Color(0xFF17212F),
                    onBackground = Color(0xFFE6ECF0),
                    onSurface = Color(0xFFE6ECF0),
                    primary = Color(0xFFF0452F),
                    onPrimary = Color(0xFF1A0A0C),
                ),
            ) {
                Surface(Modifier.fillMaxSize()) {
                    StepOneScreen(::askNotifications, ::openSettings)
                }
            }
        }
    }

    private fun askNotifications() {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val prefs = getPreferences(MODE_PRIVATE)
        // After a refusal Android stops showing its dialog, so go to the settings page instead.
        val canAsk = !prefs.getBoolean("askedNotifications", false) ||
            shouldShowRequestPermissionRationale(permission)
        if (Build.VERSION.SDK_INT >= 33 && canAsk) {
            prefs.edit().putBoolean("askedNotifications", true).apply()
            requestPermissions(arrayOf(permission), 1)
        } else {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
    }

    /** Some phones lack the per-app page, so fall back to the general one, then to app info. */
    private fun openSettings(action: String) {
        val app = Uri.parse("package:$packageName")
        val attempts = listOf(
            Intent(action, app),
            Intent(action),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app),
        )
        for (intent in attempts) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                continue
            }
        }
    }
}

@SuppressLint("BatteryLife") // Personal app; blocking has to survive long idle periods.
@Composable
private fun StepOneScreen(askNotifications: () -> Unit, openSettings: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember { Store(context) }
    var permissions by remember { mutableStateOf(Phone.permissions(context)) }
    var running by remember { mutableStateOf(BlockService.running) }
    var wanted by remember { mutableStateOf(store.blockingOn) }
    var blocked by remember { mutableStateOf(store.blockList) }
    var log by remember { mutableStateOf(store.coverLog) }
    val apps by produceState<List<InstalledApp>?>(null) {
        value = withContext(Dispatchers.IO) { Phone.installedApps(context) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            permissions = Phone.permissions(context)
            running = BlockService.running
            log = store.coverLog
            delay(1_000)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("Focus", style = MaterialTheme.typography.headlineLarge)
            val status = when {
                !wanted -> "Blocking is off."
                !permissions.canBlock -> "Warning: a permission is missing. Nothing is being blocked."
                !running -> "Warning: blocking has stopped. Tap Start blocking."
                else -> "Blocking is on."
            }
            Text(status, color = if (status.startsWith("Warning")) Color(0xFFFF8A7A) else Color.Unspecified)
        }
        item { Heading("Permissions") }
        item {
            PermissionRow("Usage access", permissions.usageAccess) {
                openSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            }
        }
        item {
            PermissionRow("Display over other apps", permissions.overlay) {
                openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            }
        }
        item { PermissionRow("Notifications", permissions.notifications, askNotifications) }
        item {
            PermissionRow("Unrestricted battery use", permissions.battery) {
                openSettings(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            }
        }
        item {
            Text(
                "Switch greyed out? Open App info for Focus, tap the three dots, " +
                    "then Allow restricted settings.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        item {
            val active = wanted && running
            Button(
                onClick = {
                    wanted = !active
                    store.blockingOn = wanted
                    if (wanted) BlockService.start(context) else BlockService.stop(context)
                },
                enabled = active || permissions.canBlock,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (active) "Stop blocking" else "Start blocking") }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Heading("Times covered: ${log.size}") }
                TextButton(onClick = { store.coverLog = emptyList(); log = emptyList() }) { Text("Clear") }
            }
        }
        items(log.take(20)) { line ->
            val (time, app, delayMs) = line.split("|")
            val clock = DateFormat.getTimeInstance().format(Date(time.toLong()))
            val name = remember(app) { Phone.label(context, app) }
            Text("$clock  $name, after ${delayMs.toLong() / 100 / 10.0} s")
        }

        item { Heading("Block list") }
        if (apps == null) item { Text("Loading apps") }
        items(apps.orEmpty(), key = { it.packageName }) { app ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(app.label, Modifier.weight(1f))
                Switch(
                    checked = app.packageName in blocked,
                    onCheckedChange = { on ->
                        blocked = if (on) blocked + app.packageName else blocked - app.packageName
                        store.blockList = blocked
                    },
                )
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun PermissionRow(name: String, granted: Boolean, onFix: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f))
        if (granted) Text("On") else TextButton(onClick = onFix) { Text("Turn on") }
    }
}
