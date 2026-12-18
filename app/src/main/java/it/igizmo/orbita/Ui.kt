package it.igizmo.orbita

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.Canvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrbitaApp(a: MainActivity) {
    val accent = Accents[a.accentIndex].second
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            surface = Palette.Panel,
            surfaceContainer = Palette.Panel,
            onSurface = Palette.Text,
            background = Palette.Void,
        )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Palette.Void)
        ) {
            HomeScreen(a, accent)

            AnimatedVisibility(
                visible = a.overlay == Overlay.Drawer,
                enter = slideInVertically { it / 3 } + fadeIn(),
                exit = slideOutVertically { it / 3 } + fadeOut(),
            ) { Drawer(a, accent) }

            AnimatedVisibility(
                visible = a.overlay == Overlay.Controls,
                enter = slideInVertically { -it / 3 } + fadeIn(),
                exit = slideOutVertically { -it / 3 } + fadeOut(),
            ) { ControlPanel(a, accent) }
        }
        BackHandler(enabled = a.overlay != Overlay.None) { a.overlay = Overlay.None }
    }
}

// ---------------------------------------------------------------- Home

@Composable
private fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000 - now % 60_000 + 50)
        }
    }
    return now
}

@Composable
fun HomeScreen(a: MainActivity, accent: Color) {
    val now = rememberNow()
    val date = remember(now) {
        SimpleDateFormat("EEE · d MMM", Locale.ITALIAN).format(Date(now)).uppercase(Locale.ITALIAN)
    }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.ITALIAN).format(Date(now)) }
    val s = a.status
    var drag by remember { mutableFloatStateOf(0f) }

    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = {
                        when {
                            drag < -140f -> a.openDrawer(false)
                            drag > 140f -> {
                                a.refreshStatus(); a.overlay = Overlay.Controls
                            }
                        }
                        drag = 0f
                    },
                    onVerticalDrag = { _, dy -> drag += dy },
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(date, style = telemetry(spacing = 3f))
                Text(
                    time,
                    style = TextStyle(
                        fontFamily = Grotesk, fontWeight = FontWeight.Light,
                        fontSize = 52.sp, letterSpacing = (-1.5).sp, color = Palette.Text,
                    ),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            RoundButton(Glyphs.Sliders, "Apri i controlli", accent) {
                a.refreshStatus(); a.overlay = Overlay.Controls
            }
        }

        Spacer(Modifier.height(26.dp))
        StatusCard(s, accent)

        Spacer(Modifier.height(26.dp))
        Text("MODULI", style = telemetry(spacing = 3f))
        Spacer(Modifier.height(14.dp))

        val byKey = remember(a.apps) { a.apps.associateBy { it.key } }
        val modules = a.pinned.mapNotNull { byKey[it] }
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            modules.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { app ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            ModuleButton(a, app, accent)
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (modules.isEmpty() && a.apps.isNotEmpty()) {
                Text(
                    "Tieni premuta un'app nell'archivio per aggiungerla qui",
                    style = TextStyle(fontFamily = Grotesk, fontSize = 14.sp, color = Palette.Muted),
                )
            }
        }

        Spacer(Modifier.weight(1f))
        SearchBar(accent, onOpen = { a.openDrawer(true) }, onMic = { a.actions.voice() })
    }
}

@Composable
private fun StatusCard(s: Status, accent: Color) {
    val spin = rememberInfiniteTransition(label = "orbita")
    val angle by spin.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Restart),
        label = "angolo",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .border(1.dp, Palette.Line, RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(88.dp)) {
                val stroke = 4.dp.toPx()
                val inset = stroke / 2 + 2.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                drawArc(Palette.LineSoft, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                drawArc(
                    accent, -90f, 360f * s.battery / 100f, false, Offset(inset, inset), arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                drawCircle(
                    Palette.Line, radius = size.minDimension * 0.30f,
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f))),
                )
            }
            Canvas(Modifier.size(56.dp).rotate(angle)) {
                drawCircle(accent, radius = 2.5.dp.toPx(), center = Offset(size.width / 2, 1.dp.toPx()))
            }
            Text("${s.battery}", style = telemetry(Palette.Text, 0f).copy(fontSize = 15.sp))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            TelemetryRow("ENERGIA", "${s.battery}%" + if (s.charging) " · CARICA" else "", if (s.charging) accent else Palette.Text)
            TelemetryRow("MEMORIA", "${s.memoryUsed}%")
            TelemetryRow("ARCHIVIO", "${s.storageUsed}%")
            TelemetryRow("RETE", s.network, accent)
            s.nextAlarm?.let { TelemetryRow("SVEGLIA", it) }
        }
    }
}

@Composable
private fun TelemetryRow(label: String, value: String, valueColor: Color = Palette.Text) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = telemetry(spacing = 1f), modifier = Modifier.weight(1f))
        Text(value, style = telemetry(valueColor, 1f), maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModuleButton(a: MainActivity, app: AppEntry, accent: Color) {
    var menu by remember { mutableStateOf(false) }
    Box {
        Column(
            Modifier
                .width(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(onClick = { a.launch(app) }, onLongClick = { menu = true })
                .padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppGlyph(app, 60.dp, 26.dp, accent, highlight = app.component.packageName == "com.anthropic.claude")
            Spacer(Modifier.height(8.dp))
            Text(
                app.label,
                style = TextStyle(fontFamily = Grotesk, fontSize = 12.sp, color = Palette.Text),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        AppMenu(a, app, menu, { menu = false }, inModules = true)
    }
}

@Composable
fun AppGlyph(app: AppEntry, box: androidx.compose.ui.unit.Dp, icon: androidx.compose.ui.unit.Dp, accent: Color, highlight: Boolean = false) {
    Box(
        Modifier
            .size(box)
            .clip(RoundedCornerShape(box * 0.3f))
            .background(Palette.Panel)
            .border(1.dp, Palette.Line, RoundedCornerShape(box * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            modifier = Modifier.size(if (app.monochrome) icon else icon * 1.25f),
            colorFilter = if (app.monochrome) ColorFilter.tint(if (highlight) accent else Palette.Text) else null,
        )
    }
}

@Composable
private fun AppMenu(a: MainActivity, app: AppEntry, open: Boolean, dismiss: () -> Unit, inModules: Boolean) {
    val pinned = app.key in a.pinned
    DropdownMenu(expanded = open, onDismissRequest = dismiss, modifier = Modifier.background(Palette.Panel)) {
        MenuItem(if (pinned) "Rimuovi dai moduli" else "Aggiungi ai moduli") { a.togglePin(app); dismiss() }
        if (inModules && pinned) {
            MenuItem("Sposta prima") { a.movePin(app, -1); dismiss() }
            MenuItem("Sposta dopo") { a.movePin(app, 1); dismiss() }
        }
        MenuItem("Informazioni app") { a.actions.appInfo(app.component.packageName); dismiss() }
        MenuItem("Disinstalla") { a.actions.uninstall(app.component.packageName); dismiss() }
    }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label, style = TextStyle(fontFamily = Grotesk, fontSize = 15.sp, color = Palette.Text)) },
        onClick = onClick,
    )
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, tint: Color, size: androidx.compose.ui.unit.Dp = 48.dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, Palette.Line, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp)) }
}

@Composable
private fun SearchBar(accent: Color, onOpen: () -> Unit, onMic: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .border(1.dp, Palette.Line, RoundedCornerShape(28.dp))
            .clickable(onClick = onOpen)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Glyphs.Search, null, tint = Palette.Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            "Interroga il sistema…",
            style = TextStyle(fontFamily = Grotesk, fontSize = 15.sp, color = Palette.Muted),
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accent)
                .clickable(onClick = onMic)
                .semantics { contentDescription = "Comando vocale" },
            contentAlignment = Alignment.Center,
        ) { Icon(Glyphs.Mic, null, tint = Palette.Void, modifier = Modifier.size(19.dp)) }
    }
}

// ---------------------------------------------------------------- Archivio app

private fun fold(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase(Locale.ITALIAN)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Drawer(a: MainActivity, accent: Color) {
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val results = remember(query, a.apps) {
        val q = fold(query.trim())
        if (q.isEmpty()) a.apps else a.apps.filter { fold(it.label).contains(q) }
    }
    LaunchedEffect(a.searchFocus) {
        if (a.searchFocus > 0) {
            delay(150)
            try { focus.requestFocus(); keyboard?.show() } catch (_: Exception) {}
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Void)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Archivio", style = TextStyle(fontFamily = Grotesk, fontSize = 26.sp, color = Palette.Text))
                Text("MODULI INSTALLATI ${a.apps.size}", style = telemetry(), modifier = Modifier.padding(top = 4.dp))
            }
            RoundButton(Glyphs.Close, "Chiudi", Palette.Text, 44.dp) { a.overlay = Overlay.None }
        }
        Spacer(Modifier.height(18.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .border(1.dp, Palette.Line, RoundedCornerShape(26.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Glyphs.Search, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = Grotesk, fontSize = 16.sp, color = Palette.Text),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    val first = results.firstOrNull()
                    if (first != null) a.launch(first)
                    else if (query.isNotBlank()) { a.actions.webSearch(query); a.overlay = Overlay.None }
                }),
                modifier = Modifier.weight(1f).focusRequester(focus),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("Cerca un'app o sul web", style = TextStyle(fontFamily = Grotesk, fontSize = 16.sp, color = Palette.Muted))
                    inner()
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(results, key = { it.key }) { app ->
                var menu by remember { mutableStateOf(false) }
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { a.launch(app) }, onLongClick = { menu = true })
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppGlyph(app, 44.dp, 20.dp, accent)
                        Spacer(Modifier.width(16.dp))
                        Text(
                            app.label,
                            style = TextStyle(fontFamily = Grotesk, fontSize = 16.sp, color = Palette.Text),
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        if (app.key in a.pinned) {
                            Box(Modifier.size(7.dp).rotate(45f).background(accent))
                        }
                    }
                    AppMenu(a, app, menu, { menu = false }, inModules = false)
                }
            }
            if (query.isNotBlank()) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { a.actions.webSearch(query); a.overlay = Overlay.None }
                            .padding(vertical = 16.dp),
                    ) {
                        Text("CERCA SUL WEB → ", style = telemetry(accent, 2f))
                        Text(query, style = telemetry(Palette.Text, 1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

// ---------------------------------------------------------------- Controlli

private data class Tile(val name: String, val icon: ImageVector, val on: Boolean, val onLabel: String, val offLabel: String, val action: () -> Unit)

@Composable
fun ControlPanel(a: MainActivity, accent: Color) {
    val s = a.status
    val tiles = listOf(
        Tile("Wi-Fi", Glyphs.Wifi, s.wifiOn, "ATTIVO", "OFF") { a.actions.wifi() },
        Tile("Bluetooth", Glyphs.Bluetooth, s.bluetoothOn, "ATTIVO", "OFF") { a.actions.bluetooth() },
        Tile("Dati mobili", Glyphs.Signal, s.mobileData, "IN USO", "IN ATTESA") { a.actions.mobileData() },
        Tile("Torcia", Glyphs.Torch, a.torchOn, "ACCESA", "SPENTA") { a.toggleTorch() },
        Tile("Modalità aereo", Glyphs.Plane, s.airplane, "ATTIVA", "OFF") { a.actions.airplane() },
        Tile("Concentrazione", Glyphs.Moon, s.focus, "NOTIFICHE FERME", "OFF") { a.actions.toggleFocus(); a.refreshStatus() },
    )
    var brightness by remember { mutableFloatStateOf(s.brightness.toFloat()) }
    var volume by remember { mutableFloatStateOf(s.volume.toFloat()) }
    LaunchedEffect(s.brightness, s.volume) {
        brightness = s.brightness.toFloat(); volume = s.volume.toFloat()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Palette.Void)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp, bottom = 20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Controlli", style = TextStyle(fontFamily = Grotesk, fontSize = 26.sp, color = Palette.Text), modifier = Modifier.weight(1f))
            RoundButton(Glyphs.Close, "Chiudi", Palette.Text, 44.dp) { a.overlay = Overlay.None }
        }
        Text("CANALI ATTIVI ${tiles.count { it.on }} / ${tiles.size}", style = telemetry(), modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(22.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            tiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { t -> TileView(t, accent, Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        SliderRow("LUMINOSITÀ", brightness, accent) {
            if (!a.actions.canWriteSettings()) a.actions.requestWriteSettings()
            else { brightness = it; a.actions.setBrightness(it.toInt()) }
        }
        Spacer(Modifier.height(14.dp))
        SliderRow("VOLUME", volume, accent) { volume = it; a.actions.setVolume(it.toInt()) }

        Spacer(Modifier.height(24.dp))
        Text("ACCENTO", style = telemetry(spacing = 3f))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Accents.forEachIndexed { i, (name, color) ->
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(1.dp, if (i == a.accentIndex) color else Palette.Line, CircleShape)
                        .clickable { a.setAccent(i) }
                        .semantics { contentDescription = "Accento $name" },
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(if (i == a.accentIndex) 22.dp else 14.dp).clip(CircleShape).background(color)) }
            }
        }

        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LinkChip("Notifiche", Glyphs.Bell, Modifier.weight(1f)) { a.overlay = Overlay.None; a.actions.expandNotifications() }
                LinkChip("Sfondo Orbita", Glyphs.Orbit, Modifier.weight(1f)) { a.actions.setOrbitWallpaper() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LinkChip("Impostazioni", Glyphs.Gear, Modifier.weight(1f)) { a.actions.settings() }
                LinkChip("Home predefinita", Glyphs.Home, Modifier.weight(1f)) { a.actions.homeSettings() }
            }
        }

        Spacer(Modifier.height(28.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Line))
        Row(Modifier.padding(top = 14.dp)) {
            Text("ENERGIA ${s.battery}%" + if (s.charging) " · IN CARICA" else "", style = telemetry(spacing = 1f), modifier = Modifier.weight(1f))
            Text("◆ NOMINALE", style = telemetry(accent, 1f))
        }
    }
}

@Composable
private fun TileView(t: Tile, accent: Color, modifier: Modifier) {
    val fg = if (t.on) Palette.Void else Palette.Text
    Column(
        modifier
            .heightIn(min = 100.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (t.on) accent else Palette.Panel)
            .border(1.dp, if (t.on) accent else Palette.Line, RoundedCornerShape(18.dp))
            .clickable(onClick = t.action)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(t.icon, null, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(18.dp))
        Text(t.name, style = TextStyle(fontFamily = Grotesk, fontSize = 15.sp, color = fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            if (t.on) t.onLabel else t.offLabel,
            style = telemetry(fg.copy(alpha = 0.8f), 1f),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun SliderRow(label: String, value: Float, accent: Color, onChange: (Float) -> Unit) {
    Row {
        Text(label, style = telemetry(), modifier = Modifier.weight(1f))
        Text("${value.toInt()}%", style = telemetry())
    }
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = 0f..100f,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = Palette.Line,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
    )
}

@Composable
private fun LinkChip(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Palette.Line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Palette.Text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label, style = TextStyle(fontFamily = Grotesk, fontSize = 14.sp, color = Palette.Text), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
