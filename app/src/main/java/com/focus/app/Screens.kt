package com.focus.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focus.core.AllowedHours
import com.focus.core.EarlyExit
import com.focus.core.PassRules
import com.focus.core.StudyRules
import kotlin.math.roundToInt

private val panel = RoundedCornerShape(10.dp)

/** One full screen: background, rooftops, and a centred column that scrolls if the phone is small. */
@Composable
private fun Scene(
    background: Color,
    building: Color,
    window: Color,
    content: Color = Night.Light,
    body: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(background)) {
        Skyline(building, window, Modifier.align(Alignment.BottomCenter))
        CompositionLocalProvider(LocalContentColor provides content) {
            Column(
                Modifier.align(Alignment.TopCenter).fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .widthIn(max = 480.dp),
                Arrangement.spacedBy(16.dp),
                Alignment.CenterHorizontally,
                body,
            )
        }
    }
}

@Composable
private fun Night(body: @Composable ColumnScope.() -> Unit) =
    Scene(Night.Background, Color(0xFF0F1722), Color(0xFF5F6F7D), body = body)

@Composable
private fun Title(text: String) =
    Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineLarge)

@Composable
private fun Said(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)

// Setup

enum class Permission(val title: String, val why: String) {
    USAGE("Usage access", "To see which app is in front."),
    OVERLAY("Display over other apps", "To cover a blocked app."),
    NOTIFICATIONS("Notifications", "For the countdown and the 1-minute warning."),
    BATTERY("Unrestricted battery use", "So Android does not stop Focus."),
}

fun Permissions.has(permission: Permission) = when (permission) {
    Permission.USAGE -> usageAccess
    Permission.OVERLAY -> overlay
    Permission.NOTIFICATIONS -> notifications
    Permission.BATTERY -> battery
}

@Composable
fun SetupScreen(permissions: Permissions, onFix: (Permission) -> Unit, onDone: () -> Unit) = Night {
    Title("Setup")
    Silas(Mood.IDLE, 170.dp)
    Text("Focus only checks which app is in front. It cannot read your screen or use the internet.")
    Column(Modifier.fillMaxWidth().clip(panel).background(Night.Light)) {
        CompositionLocalProvider(LocalContentColor provides Night.Ink) {
            Permission.entries.forEach { permission ->
                val on = permissions.has(permission)
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !on) { onFix(permission) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(permission.title, style = MaterialTheme.typography.titleMedium)
                        Text(permission.why, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        if (on) "On" else "Turn on",
                        color = if (on) Night.Ink else Color(0xFFB3261A),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
    Text(
        "Switch greyed out? Open App info for Focus, tap the three dots, then Allow restricted settings.",
        color = Night.Muted, style = MaterialTheme.typography.bodySmall,
    )
    MainButton("Continue", onDone, enabled = permissions.canBlock)
    if (!permissions.canBlock) Text("The first two are needed before Focus can block.", color = Night.Muted)
}

// Home

/** What is wrong, if anything, and what a tap on the warning should do. */
enum class Trouble(val text: String) {
    PERMISSION("A permission is off, so nothing is being blocked. Tap to fix."),
    STOPPED("Blocking has stopped. Tap to start it again."),
    OFF("Blocking is off. Tap to turn it on."),
    MINOR("A permission is off, so Focus may be stopped or stay silent. Tap to fix."),
}

fun troubleWith(permissions: Permissions, blockingOn: Boolean, running: Boolean): Trouble? = when {
    !permissions.canBlock -> Trouble.PERMISSION
    !blockingOn -> Trouble.OFF
    !running -> Trouble.STOPPED
    !permissions.notifications || !permissions.battery -> Trouble.MINOR
    else -> null
}

@Composable
fun HomeScreen(
    trouble: Trouble?,
    apps: List<InstalledApp>,
    minutesLeft: Int,
    dailyLimit: Int,
    hours: AllowedHours,
    hoursOpen: Int?,
    onTrouble: (Trouble) -> Unit,
    onBlockList: () -> Unit,
    onStudy: (Int) -> Unit,
    onPass: (String, Int) -> Unit,
    startOnPass: Boolean = false,
) = Night {
    var passMode by rememberSaveable { mutableStateOf(startOnPass) }
    var studyMinutes by rememberSaveable { mutableIntStateOf(25) }
    var passMinutes by rememberSaveable { mutableIntStateOf(5) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Focus", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
        TextButton(onBlockList) { Text("Block list", color = Night.Light) }
    }
    trouble?.let {
        Text(
            it.text,
            Modifier.fillMaxWidth().clip(panel).background(Night.Block)
                .clickable(role = Role.Button) { onTrouble(it) }.padding(16.dp),
        )
    }
    ModeSwitch(passMode) { passMode = it }

    val canBlock = trouble != Trouble.PERMISSION
    if (!passMode) {
        MoonDial(studyMinutes, StudyRules.MIN_MINUTES, StudyRules.MAX_MINUTES, { studyMinutes = it })
        Presets(StudyRules.PRESETS, studyMinutes, StudyRules.MAX_MINUTES) { studyMinutes = it }
        MainButton("Start studying", { onStudy(studyMinutes) }, enabled = canBlock)
        Silas(Mood.IDLE, 190.dp)
        return@Night
    }

    val open = PassRules.available(minutesLeft, hoursOpen)
    val app = apps.firstOrNull { it.packageName == chosen } ?: apps.firstOrNull()
    Text("$minutesLeft of $dailyLimit minutes left today", color = Night.Muted)
    val refusal = when {
        app == null -> "Your block list is empty."
        minutesLeft == 0 -> "No more passes until midnight."
        open == 0 -> "Passes open at ${AllowedHours.label(hours.from)}."
        else -> null
    }
    if (app == null || refusal != null) {
        Silas(Mood.IDLE, 300.dp)
        Said(refusal.orEmpty())
        return@Night
    }
    val minutes = passMinutes.coerceIn(1, open)
    MoonDial(minutes, 1, open, { passMinutes = it })
    Presets(PassRules.PRESETS, minutes, open) { passMinutes = it }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        apps.forEach { Chip(it.label, it.packageName == app.packageName) { chosen = it.packageName } }
    }
    MainButton("Open ${app.label}", { onPass(app.packageName, minutes) }, enabled = canBlock)
    if (open < minutesLeft) Text("Passes close at ${AllowedHours.label(hours.until)}.", color = Night.Muted)
}

@Composable
private fun ModeSwitch(passMode: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(panel).background(Night.Study).padding(4.dp)) {
        listOf("Study timer" to false, "Timed pass" to true).forEach { (text, mode) ->
            val on = passMode == mode
            Text(
                text,
                Modifier.weight(1f).clip(RoundedCornerShape(7.dp))
                    .background(if (on) Night.Light else Color.Transparent)
                    .selectable(on, role = Role.Tab) { onChange(mode) }
                    .padding(vertical = 12.dp),
                color = if (on) Night.Ink else Night.Light,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Presets(presets: List<Int>, chosen: Int, max: Int, onChoose: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        presets.forEach { Chip("$it min", it == chosen, it <= max) { onChoose(it) } }
    }
}

@Composable
private fun Chip(text: String, on: Boolean, enabled: Boolean = true, onClick: () -> Unit) = FilterChip(
    on, onClick, { Text(text, style = MaterialTheme.typography.titleMedium) },
    Modifier.heightIn(min = 48.dp), enabled,
    colors = FilterChipDefaults.filterChipColors(
        labelColor = Night.Light,
        selectedContainerColor = Night.Light,
        selectedLabelColor = Night.Ink,
    ),
)

// Block list

@Composable
fun BlockListScreen(
    apps: List<InstalledApp>?,
    blocked: Set<String>,
    blockingOn: Boolean,
    dailyLimit: Int,
    hours: AllowedHours,
    onBack: () -> Unit,
    onBlocked: (String, Boolean) -> Unit,
    onBlocking: (Boolean) -> Unit,
    onLimit: (Int) -> Unit,
    onHours: (AllowedHours) -> Unit,
    onPickTime: (Int, (Int) -> Unit) -> Unit,
) {
    var limit by remember(dailyLimit) { mutableIntStateOf(dailyLimit) }
    CompositionLocalProvider(LocalContentColor provides Night.Ink) {
        LazyColumn(
            Modifier.fillMaxSize().background(Night.Light).padding(horizontal = 24.dp),
            contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Block list", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                    TextButton(onBack) { Text("Done", color = Night.Ink) }
                }
            }
            item { SwitchRow("Blocking", blockingOn, onBlocking) }
            item {
                Text("Daily limit for passes: $limit min", Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
                Slider(
                    limit.toFloat(),
                    { limit = (it / 5).roundToInt() * 5 },
                    onValueChangeFinished = { onLimit(limit) },
                    valueRange = PassRules.MIN_LIMIT.toFloat()..PassRules.MAX_LIMIT.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Night.Red, activeTrackColor = Night.Red, inactiveTrackColor = Color(0xFFB7C4CD),
                    ),
                )
            }
            item { SwitchRow("Allowed hours for passes", hours.on) { onHours(hours.copy(on = it)) } }
            if (hours.on) item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TimeButton("From", hours.from) { onPickTime(hours.from) { onHours(hours.copy(from = it)) } }
                    TimeButton("Until", hours.until) { onPickTime(hours.until) { onHours(hours.copy(until = it)) } }
                }
            }
            item { Text("Apps", Modifier.padding(top = 20.dp, bottom = 4.dp), style = MaterialTheme.typography.titleLarge) }
            if (apps == null) item { Text("Loading apps") }
            items(apps.orEmpty(), key = { it.packageName }) { app ->
                SwitchRow(app.label, app.packageName in blocked) { onBlocked(app.packageName, it) }
            }
        }
    }
}

@Composable
private fun TimeButton(name: String, minute: Int, onClick: () -> Unit) = TextButton(onClick) {
    Text("$name ${AllowedHours.label(minute)}", color = Night.Ink, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun SwitchRow(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(
            on, null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = Night.Red, checkedThumbColor = Night.OnRed,
                uncheckedTrackColor = Color(0xFFCBD5DC), uncheckedThumbColor = Color(0xFF566673),
                uncheckedBorderColor = Color(0xFF566673),
            ),
        )
    }
}

// Studying

@Composable
fun StudyScreen(time: Showing, onEndEarly: () -> Unit) = Scene(Night.Study, Color(0xFF05080D), Color(0xFF3B4957)) {
    Spacer(Modifier.height(8.dp))
    Moon(time.fraction, time.clock, "left", track = Color(0xFF1C2735))
    Silas(Mood.READING, 270.dp)
    Said("Good. Now it is quiet.")
    TextButton(onEndEarly) { Text("End early", color = Night.Muted) }
}

@Composable
fun EndEarlyScreen(waitLeftMs: Long, onKeep: () -> Unit, onEnd: (String) -> Unit) =
    Scene(Night.Study, Color(0xFF05080D), Color(0xFF3B4957)) {
        var typed by rememberSaveable { mutableStateOf("") }
        Title("End early?")
        Silas(Mood.SAD, 250.dp)
        if (waitLeftMs > 0) {
            Said("Wait ${StudyRules.clock(waitLeftMs)}")
            Text("Then you can type the sentence that ends it.", color = Night.Muted, textAlign = TextAlign.Center)
        } else {
            Text("Type: ${EarlyExit.PHRASE}", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                typed, { typed = it }, Modifier.fillMaxWidth(), singleLine = true,
                textStyle = MaterialTheme.typography.titleLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Night.Light, unfocusedTextColor = Night.Light,
                    focusedBorderColor = Night.Light, unfocusedBorderColor = Night.Muted, cursorColor = Night.Red,
                ),
            )
        }
        MainButton("Keep studying", onKeep)
        if (waitLeftMs == 0L && EarlyExit.allows(0, EarlyExit.WAIT_MS, typed)) {
            QuietButton("End the session", { onEnd(typed) })
        }
    }

@Composable
fun SessionDoneScreen(minutes: Long, todayMinutes: Long, onClose: () -> Unit) = Night {
    Spacer(Modifier.height(16.dp))
    Silas(Mood.PLEASED, 330.dp)
    Title("Session done")
    Text("$minutes minutes studied.", Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineMedium)
    Text("$todayMinutes minutes today.", Modifier.fillMaxWidth(), color = Night.Muted, style = MaterialTheme.typography.titleLarge)
    MainButton("Close", onClose)
}

// Pass

@Composable
fun PassScreen(app: String, time: Showing, onFinish: () -> Unit) =
    Scene(Night.Pass, Color(0xFF6F8998), Color(0xFFC9D8E1), Night.Ink) {
        Title("$app is open")
        Moon(time.fraction, time.clock, "left", track = Color(0xFF6F8998))
        Silas(if (time.lastMinute) Mood.WORRIED else Mood.KEEN, 240.dp)
        if (time.lastMinute) Said("1 minute left")
        MainButton("Finish early", onFinish)
        Text("Unused minutes are kept for later.")
    }

// Block

@Composable
fun BlockScreen(line: String, onGoHome: () -> Unit) = Scene(Night.Block, Color(0xFF24070B), Color(0xFF7A3036)) {
    Spacer(Modifier.height(24.dp))
    Silas(Mood.STERN, 380.dp)
    Text(line, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
    Spacer(Modifier.height(8.dp))
    MainButton("Go home", onGoHome)
}
