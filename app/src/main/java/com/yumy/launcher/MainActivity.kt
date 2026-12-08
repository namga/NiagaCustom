package com.yumy.launcher

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.Process
import android.view.WindowManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.consume
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.text.Normalizer
import java.util.Date
import java.util.Calendar
import java.util.Locale

private data class ThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val wallpaper: String,
    val accent: Long,
    val overlay: Float
)

private val ThemePresets = listOf(
    ThemePreset("ocean", "Deep Ocean", "Dark · Calm · Blue", "https://images.unsplash.com/photo-1518837695005-2083093ee35b?auto=format&fit=crop&w=1400&q=85", 0xFF9BC7D8, .58f),
    ThemePreset("midnight", "Midnight", "AMOLED · Minimal", "https://images.unsplash.com/photo-1519681393784-d120267933ba?auto=format&fit=crop&w=1400&q=85", 0xFFE0D6C6, .66f),
    ThemePreset("forest", "Quiet Forest", "Nature · Green", "https://images.unsplash.com/photo-1441974231531-c6227db76b6e?auto=format&fit=crop&w=1400&q=85", 0xFFB7D1A5, .62f),
    ThemePreset("dusk", "City at Dusk", "Urban · Warm", "https://images.unsplash.com/photo-1519608487953-e999c86e7455?auto=format&fit=crop&w=1400&q=85", 0xFFE6B99B, .64f),
    ThemePreset("minimal", "Soft Minimal", "Neutral · Clean", "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?auto=format&fit=crop&w=1400&q=85", 0xFFD7D4CC, .70f)
)

private const val PREFS = "yumy_theme_settings"
private const val DEFAULT_WALLPAPER = "https://images.unsplash.com/photo-1519681393784-d120267933ba?auto=format&fit=crop&w=1400&q=85"
private val Alphabet = ('A'..'Z').map { it.toString() }

data class LaunchApp(val label: String, val packageName: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        setContent { YumyLauncher() }
    }
}

@Composable
private fun YumyLauncher() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var apps by remember { mutableStateOf(loadApps(context)) }
    var query by remember { mutableStateOf("") }
    var favorites by remember { mutableStateOf(prefs.getString("favorites", "")!!.split("|").filter { it.isNotBlank() }) }
    var showSettings by remember { mutableStateOf(false) }
    var showThemes by remember { mutableStateOf(false) }
    var wallpaper by remember { mutableStateOf(prefs.getString("wallpaper", DEFAULT_WALLPAPER) ?: DEFAULT_WALLPAPER) }
    var accentArgb by remember { mutableLongStateOf(prefs.getLong("accent", 0xFFE0D6C6)) }
    var overlay by remember { mutableFloatStateOf(prefs.getFloat("overlay", .66f)) }
    var fontChoice by remember { mutableStateOf(prefs.getString("font", "sans") ?: "sans") }
    var iconStyle by remember { mutableStateOf(prefs.getString("icon_style", "original") ?: "original") }
    var themeName by remember { mutableStateOf(prefs.getString("theme_name", "Midnight") ?: "Midnight") }
    var clockFormat by remember { mutableStateOf(prefs.getString("clock_format", "24h") ?: "24h") }
    var clockSize by remember { mutableStateOf(prefs.getString("clock_size", "large") ?: "large") }
    var hideStatusBar by remember { mutableStateOf(prefs.getBoolean("hide_status_bar", false)) }
    var usageLimit by remember { mutableFloatStateOf(prefs.getInt("usage_limit", 60).toFloat()) }
    var headsetConnected by remember { mutableStateOf(false) }
    var usageWarning by remember { mutableStateOf("") }
    var resumeTick by remember { mutableIntStateOf(0) }
    var folders by remember { mutableStateOf(loadFolders(prefs)) }
    var folderDialog by remember { mutableStateOf(false) }
    var folderNameDraft by remember { mutableStateOf("") }
    var activeFolder by remember { mutableStateOf<String?>(null) }
    var assignApp by remember { mutableStateOf<LaunchApp?>(null) }
    val activity = context as? Activity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    SideEffect {
        activity?.window?.let { window ->
            if (hideStatusBar) window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_HEADSET_PLUG) headsetConnected = intent.getIntExtra("state", 0) == 1
            }
        }
        val filter = IntentFilter(Intent.ACTION_HEADSET_PLUG)
        val sticky = if (android.os.Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else { @Suppress("DEPRECATION") context.registerReceiver(receiver, filter) }
        headsetConnected = sticky?.getIntExtra("state", 0) == 1
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    val foreground = Color.White
    val secondary = Color.White.copy(alpha = .72f)
    val accent = Color(accentArgb)
    val filtered = remember(apps, query) {
        apps.filter { it.label.contains(query, ignoreCase = true) }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }
    val appListState = rememberLazyListState()
    var activeLetter by remember { mutableStateOf("") }
    val favoriteApps = favorites.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
    val musicApps = remember(apps) { apps.filter { app ->
        val key = (app.label + " " + app.packageName).lowercase(Locale.ROOT)
        listOf("music", "spotify", "soundcloud", "deezer", "tidal", "youtube", "vlc", "poweramp").any { it in key }
    }.take(5) }
    LaunchedEffect(apps, usageLimit, resumeTick) {
        usageWarning = findUsageWarning(context, apps, usageLimit.toLong())
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = Color.Black, surface = Color(0xFF15171B))) {
        Box(Modifier.fillMaxSize()) {
            if (folderDialog) {
                AlertDialog(onDismissRequest = { folderDialog = false },
                    title = { Text("Create pop-up folder") },
                    text = { OutlinedTextField(value = folderNameDraft, onValueChange = { folderNameDraft = it.take(22) }, label = { Text("Folder name") }, singleLine = true) },
                    confirmButton = { TextButton(onClick = {
                        val name = folderNameDraft.trim()
                        if (name.isNotEmpty() && !folders.containsKey(name)) {
                            folders = folders + (name to emptyList())
                            saveFolders(prefs, folders)
                        }
                        folderNameDraft = ""; folderDialog = false
                    }) { Text("Create") } },
                    dismissButton = { TextButton(onClick = { folderDialog = false }) { Text("Cancel") } })
            }
            activeFolder?.let { folder ->
                val members = folders[folder].orEmpty().mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
                AlertDialog(onDismissRequest = { activeFolder = null },
                    title = { Text(folder) },
                    text = { Column {
                        if (members.isEmpty()) Text("This folder is empty. Long-press an app and choose this folder to add it.")
                        members.forEach { item -> TextButton(onClick = { launchApp(context, item); activeFolder = null }) { Text(item.label) } }
                    } },
                    confirmButton = { TextButton(onClick = { activeFolder = null }) { Text("Done") } },
                    dismissButton = { TextButton(onClick = {
                        folders = folders - folder; saveFolders(prefs, folders); activeFolder = null
                    }) { Text("Delete folder") } })
            }
            assignApp?.let { app ->
                AlertDialog(onDismissRequest = { assignApp = null },
                    title = { Text("Add ${app.label} to folder") },
                    text = { Column {
                        if (folders.isEmpty()) Text("Create a folder first.")
                        folders.keys.forEach { name -> TextButton(onClick = {
                            folders = folders + (name to (folders[name].orEmpty() + app.packageName).distinct())
                            saveFolders(prefs, folders); assignApp = null
                        }) { Text(name) } }
                        TextButton(onClick = {
                            favorites = if (favorites.contains(app.packageName)) favorites - app.packageName else (favorites + app.packageName).takeLast(8)
                            prefs.edit().putString("favorites", favorites.joinToString("|")).apply(); assignApp = null
                        }) { Text(if (favorites.contains(app.packageName)) "Remove favorite" else "Add to favorites") }
                    } },
                    confirmButton = { TextButton(onClick = { assignApp = null }) { Text("Close") } })
            }
            AsyncImage(model = wallpaper, contentDescription = "YUMY wallpaper", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = overlay)))
            if (showThemes) {
                ThemeStudio(
                    currentWallpaper = wallpaper, currentTheme = themeName,
                    onClose = { showThemes = false },
                    onApply = { preset ->
                        wallpaper = preset.wallpaper
                        accentArgb = preset.accent
                        overlay = preset.overlay
                        themeName = preset.name
                        prefs.edit().putString("wallpaper", wallpaper).putLong("accent", accentArgb)
                            .putFloat("overlay", overlay).putString("theme_name", themeName).apply()
                        showThemes = false
                    },
                    onCustomWallpaper = { uri ->
                        wallpaper = uri
                        themeName = "Custom Wallpaper"
                        prefs.edit().putString("wallpaper", wallpaper).putString("theme_name", themeName).apply()
                    }
                )
            } else if (showSettings) {
                LookSettings(
                    onClose = { showSettings = false },
                    fontChoice = fontChoice, onFont = {
                        fontChoice = it; prefs.edit().putString("font", it).apply()
                    },
                    iconStyle = iconStyle, onIconStyle = {
                        iconStyle = it; prefs.edit().putString("icon_style", it).apply()
                    },
                    overlay = overlay, onOverlay = {
                        overlay = it; prefs.edit().putFloat("overlay", it).apply()
                    },
                    onThemes = { showThemes = true },
                    onNotification = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                    onUsage = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                    onHome = { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) },
                    clockFormat = clockFormat, onClockFormat = { clockFormat = it; prefs.edit().putString("clock_format", it).apply() },
                    clockSize = clockSize, onClockSize = { clockSize = it; prefs.edit().putString("clock_size", it).apply() },
                    hideStatusBar = hideStatusBar, onHideStatusBar = { hideStatusBar = it; prefs.edit().putBoolean("hide_status_bar", it).apply() },
                    usageLimit = usageLimit, onUsageLimit = { usageLimit = it; prefs.edit().putInt("usage_limit", it.toInt()).apply() },
                    onFolders = { folderNameDraft = ""; folderDialog = true },
                    onWidgets = { context.startActivity(Intent(context, WidgetStackActivity::class.java)) }
                )
            } else {
                Column(
                    Modifier.fillMaxSize().then(if (hideStatusBar) Modifier else Modifier.statusBarsPadding()).navigationBarsPadding()
                        .padding(start = 26.dp, end = 42.dp, top = 18.dp, bottom = 10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("YUMY", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                        Spacer(Modifier.weight(1f))
                        Text(themeName.uppercase(), color = secondary, fontSize = 9.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = { showSettings = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = foreground.copy(alpha = .9f), modifier = Modifier.size(19.dp))
                        }
                    }
                    Spacer(Modifier.height(25.dp))
                    Text(formatClock(clockFormat), color = foreground,
                        fontSize = if (clockSize == "compact") 48.sp else 64.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-3).sp,
                        fontFamily = selectedFont(fontChoice))
                    Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
                        color = foreground.copy(alpha = .86f), fontSize = 15.sp, fontFamily = selectedFont(fontChoice))
                    Spacer(Modifier.height(12.dp))
                    if (usageWarning.isNotBlank()) {
                        Text(usageWarning, color = Color(0xFFFFD7A3), fontSize = 11.sp,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = .35f)).padding(10.dp))
                        Spacer(Modifier.height(10.dp))
                    }
                    if (headsetConnected && musicApps.isNotEmpty()) {
                        Text("NOW AVAILABLE · MUSIC", color = secondary, fontSize = 9.sp, letterSpacing = 2.sp)
                        Spacer(Modifier.height(6.dp))
                        musicApps.forEach { app -> AppLine(app, context, foreground, accent, fontChoice, iconStyle, onClick = { launchApp(context, app) }, onLong = {}) }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (favoriteApps.isNotEmpty()) {
                        Text("FAVORITES", color = secondary, fontSize = 9.sp, letterSpacing = 2.2.sp)
                        Spacer(Modifier.height(8.dp))
                        favoriteApps.take(6).forEach { app ->
                            AppLine(app, context, foreground, accent, fontChoice, iconStyle,
                                onClick = { launchApp(context, app) },
                                onLong = { favorites = favorites - app.packageName; prefs.edit().putString("favorites", favorites.joinToString("|")).apply() })
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("FOLDERS", color = secondary, fontSize = 9.sp, letterSpacing = 2.2.sp)
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { folderNameDraft = ""; folderDialog = true }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = "Create folder", tint = accent, modifier = Modifier.size(17.dp))
                            }
                        }
                        if (folders.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                folders.keys.forEach { name ->
                                    Text(name, color = foreground, fontSize = 11.sp,
                                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = .34f))
                                            .clickable { activeFolder = name }.padding(horizontal = 12.dp, vertical = 8.dp))
                                }
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (query.isBlank()) "All apps" else "Search results", color = foreground, fontSize = 21.sp,
                            fontWeight = FontWeight.Light, fontFamily = selectedFont(fontChoice))
                        Spacer(Modifier.weight(1f))
                        Text("${filtered.size}", color = secondary, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = .30f))
                        .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = secondary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(9.dp))
                        BasicTextField(value = query, onValueChange = { query = it }, singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = foreground, fontSize = 13.sp, fontFamily = selectedFont(fontChoice)),
                            decorationBox = { inner -> if (query.isEmpty()) Text("Search apps", color = secondary, fontSize = 13.sp); inner() },
                            modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(5.dp))
                    LazyColumn(state = appListState, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 12.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            AppLine(app, context, foreground, accent, fontChoice, iconStyle,
                                onClick = { launchApp(context, app) },
                                onLong = { assignApp = app })
                        }
                    }
                    Text("Long-press an app to favorite", color = secondary.copy(alpha = .65f), fontSize = 9.sp)
                }
                if (query.isBlank() && filtered.isNotEmpty()) {
                    AlphabetRail(
                        modifier = Modifier.align(Alignment.CenterEnd).statusBarsPadding().navigationBarsPadding().padding(end = 5.dp),
                        activeLetter = activeLetter
                    ) { letter ->
                        activeLetter = letter
                        val targetIndex = filtered.indexOfFirst { app ->
                            normalizedInitial(app.label) == letter
                        }.let { exact ->
                            if (exact >= 0) exact else filtered.indexOfFirst { app ->
                                (normalizedInitial(app.label)?.firstOrNull() ?: 'Z') > letter.first()
                            }.let { next -> if (next >= 0) next else filtered.lastIndex }
                        }
                        appListState.requestScrollToItem(targetIndex)
                    }
                }
            }
        }
    }
}


private fun normalizedInitial(label: String): String? {
    val first = label.trim().replace('Đ', 'D').replace('đ', 'd').firstOrNull() ?: return null
    val normalized = Normalizer.normalize(first.toString().uppercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
    return normalized.firstOrNull()?.takeIf { it in 'A'..'Z' }?.toString()
}

private fun selectedFont(choice: String): FontFamily = when (choice) {
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    else -> FontFamily.SansSerif
}

@Composable
private fun AppLine(app: LaunchApp, context: Context, foreground: Color, accent: Color,
                    fontChoice: String, iconStyle: String, onClick: () -> Unit, onLong: () -> Unit) {
    val bitmap = remember(app.packageName) {
        runCatching { drawableToBitmap(context.packageManager.getApplicationIcon(app.packageName)).asImageBitmap() }.getOrNull()
    }
    Row(Modifier.fillMaxWidth().height(43.dp).combinedClickable(onClick = onClick, onLongClick = onLong),
        verticalAlignment = Alignment.CenterVertically) {
        if (iconStyle == "dots") {
            Box(Modifier.size(8.dp).background(accent, CircleShape))
        } else if (bitmap != null) {
            val tint = when (iconStyle) {
                "mono" -> ColorFilter.tint(accent)
                "smart" -> ColorFilter.tint(iconAssistantColor(app))
                else -> null
            }
            Image(bitmap = bitmap, contentDescription = app.label,
                modifier = Modifier.size(24.dp).clip(if (iconStyle == "round") CircleShape else RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Fit, colorFilter = tint)
        } else Box(Modifier.size(24.dp).background(accent, CircleShape))
        Spacer(Modifier.width(14.dp))
        Text(app.label, color = foreground, fontSize = 15.sp, fontWeight = FontWeight.Normal,
            fontFamily = selectedFont(fontChoice), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AlphabetRail(
    modifier: Modifier = Modifier,
    activeLetter: String,
    onLetter: (String) -> Unit
) {
    val letters = ('A'..'Z').map { it.toString() }
    Column(
        modifier = modifier
            .width(22.dp)
            .fillMaxHeight(.70f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = .30f))
            .padding(vertical = 5.dp)
            .pointerInput(letters) {
                val railHeight = size.height.toFloat().coerceAtLeast(1f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun selectAt(y: Float) {
                        val index = ((y / railHeight) * letters.size).toInt().coerceIn(0, letters.lastIndex)
                        onLetter(letters[index])
                    }
                    selectAt(down.position.y)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        selectAt(change.position.y)
                        change.consume()
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        letters.forEach { letter ->
            val selected = activeLetter == letter
            Text(
                letter,
                color = if (selected) Color(0xFF101114) else Color.White.copy(alpha = .78f),
                fontSize = 8.sp,
                lineHeight = 9.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color(0xFFE0D6C6) else Color.Transparent)
                    .wrapContentHeight(Alignment.CenterVertically)
            )
        }
    }
}

@Composable
private fun ThemeStudio(currentWallpaper: String, currentTheme: String, onClose: () -> Unit,
                        onApply: (ThemePreset) -> Unit, onCustomWallpaper: (String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onCustomWallpaper(it.toString())
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Color(0xF20A0C11)).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("THEME STUDIO", color = Color.White, fontSize = 11.sp, letterSpacing = 3.sp)
            Spacer(Modifier.weight(1f))
            Text("Done", color = Color(0xFFE5D6C6), modifier = Modifier.clickable(onClick = onClose).padding(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text("A look that feels like yours.", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
        Text("Each preset coordinates wallpaper, accent color and app-list appearance.", color = Color.White.copy(alpha = .65f), fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Palette, null, tint = Color(0xFFE5D6C6))
            Spacer(Modifier.width(8.dp))
            Text("READY-MADE THEMES", color = Color.White.copy(alpha = .75f), fontSize = 10.sp, letterSpacing = 2.sp)
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(ThemePresets) { preset ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (preset.name == currentTheme) .18f else .08f))
                    .clickable { onApply(preset) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = preset.wallpaper, contentDescription = preset.name, contentScale = ContentScale.Crop,
                        modifier = Modifier.size(82.dp, 104.dp).clip(RoundedCornerShape(9.dp)))
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(preset.name, color = Color.White, fontSize = 16.sp)
                        Text(preset.subtitle, color = Color.White.copy(alpha = .62f), fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.size(18.dp).background(Color(preset.accent), CircleShape))
                    }
                    if (preset.name == currentTheme) Icon(Icons.Default.Check, null, tint = Color(preset.accent))
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .10f))
            .clickable { picker.launch(arrayOf("image/*")) }.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Image, null, tint = Color.White)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Choose your own wallpaper", color = Color.White, fontSize = 14.sp)
                Text("Use an image from your device", color = Color.White.copy(alpha = .6f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun LookSettings(onClose: () -> Unit, fontChoice: String, onFont: (String) -> Unit,
                         iconStyle: String, onIconStyle: (String) -> Unit, overlay: Float,
                         onOverlay: (Float) -> Unit, onThemes: () -> Unit,
                         onNotification: () -> Unit, onUsage: () -> Unit, onHome: () -> Unit,
                         clockFormat: String, onClockFormat: (String) -> Unit,
                         clockSize: String, onClockSize: (String) -> Unit,
                         hideStatusBar: Boolean, onHideStatusBar: (Boolean) -> Unit,
                         usageLimit: Float, onUsageLimit: (Float) -> Unit,
                         onFolders: () -> Unit, onWidgets: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().background(Color(0xF20A0C11)).verticalScroll(rememberScrollState()).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("APPEARANCE", color = Color.White, fontSize = 12.sp, letterSpacing = 3.sp)
            Spacer(Modifier.weight(1f))
            Text("Done", color = Color(0xFFE5D6C6), modifier = Modifier.clickable(onClick = onClose).padding(8.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text("Make it yours", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(20.dp))
        SettingHeading("THEMES & WALLPAPER")
        SettingAction("Browse ready-made themes", "Wallpaper + accent palette", onThemes)
        Spacer(Modifier.height(14.dp))
        SettingHeading("FONT")
        ChoiceRow(listOf("sans" to "Sans", "serif" to "Serif", "mono" to "Mono"), fontChoice, onFont)
        Spacer(Modifier.height(14.dp))
        SettingHeading("WALLPAPER DIMMING")
        Text("${(overlay * 100).toInt()}% dark overlay", color = Color.White.copy(alpha = .72f), fontSize = 12.sp)
        Slider(value = overlay, onValueChange = onOverlay, valueRange = .25f.. .85f)
        Spacer(Modifier.height(12.dp))
        SettingHeading("ANDROID INTEGRATION")
        SettingAction("Notification access", "Configure Android notification permission", onNotification)
        SettingAction("App usage access", "Configure usage permission", onUsage)
        SettingAction("Default launcher", "Choose YUMY as your Home app", onHome)
        Spacer(Modifier.height(18.dp))
        SettingHeading("YUMY PRO · PERSONALIZATION")
        Text("Clock format", color = Color.White.copy(alpha = .7f), fontSize = 11.sp)
        ChoiceRow(listOf("24h" to "24-hour", "12h" to "12-hour"), clockFormat, onClockFormat)
        Spacer(Modifier.height(8.dp))
        Text("Clock size", color = Color.White.copy(alpha = .7f), fontSize = 11.sp)
        ChoiceRow(listOf("large" to "Large", "compact" to "Compact"), clockSize, onClockSize)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clickable { onHideStatusBar(!hideStatusBar) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Hide status bar", color = Color.White, fontSize = 14.sp)
                Text("Use a cleaner full-screen home screen", color = Color.White.copy(alpha = .58f), fontSize = 11.sp)
            }
            Switch(checked = hideStatusBar, onCheckedChange = onHideStatusBar)
        }
        SettingHeading("USAGE BREAKER · GENTLE REMINDER")
        Text("Daily app-use reminder threshold: ${usageLimit.toInt()} minutes", color = Color.White.copy(alpha = .72f), fontSize = 12.sp)
        Slider(value = usageLimit, onValueChange = onUsageLimit, valueRange = 15f..240f, steps = 14)
        Text("Requires Android Usage Access. YUMY displays a reminder; it does not block or lock apps.", color = Color.White.copy(alpha = .5f), fontSize = 10.sp)
        Spacer(Modifier.height(8.dp))
        SettingHeading("POP-UP FOLDERS & WIDGET STACKS")
        SettingAction("Manage pop-up folders", "Group apps into compact launchable folders", onFolders)
        SettingAction("Open widget stacks", "Add and arrange Android home-screen widgets", onWidgets)
        Spacer(Modifier.height(12.dp))
        SettingHeading("ICON ASSISTANT")
        Text("Smart tint assigns a category-inspired color to installed app icons. Original app artwork is preserved in Original mode.", color = Color.White.copy(alpha = .58f), fontSize = 11.sp)
        ChoiceRow(listOf("original" to "Original", "smart" to "Smart", "mono" to "Tinted", "round" to "Round", "dots" to "Dots"), iconStyle, onIconStyle)
    }
}

@Composable
private fun SettingHeading(text: String) {
    Text(text, color = Color(0xFFE5D6C6), fontSize = 10.sp, letterSpacing = 2.sp)
}

@Composable
private fun SettingAction(title: String, subtitle: String, action: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = action).padding(vertical = 10.dp)) {
        Text(title, color = Color.White, fontSize = 14.sp)
        Text(subtitle, color = Color.White.copy(alpha = .58f), fontSize = 11.sp)
    }
}

@Composable
private fun ChoiceRow(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            val chosen = value == selected
            Text(label, color = if (chosen) Color.Black else Color.White,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (chosen) Color(0xFFE5D6C6) else Color.White.copy(alpha = .12f))
                    .clickable { onSelect(value) }.padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 12.sp)
        }
    }
}

private fun loadFolders(prefs: android.content.SharedPreferences): Map<String, List<String>> {
    val names = prefs.getStringSet("folder_names", emptySet()).orEmpty()
    return names.associateWith { name -> prefs.getStringSet("folder_$name", emptySet()).orEmpty().toList() }
}

private fun saveFolders(prefs: android.content.SharedPreferences, folders: Map<String, List<String>>) {
    val editor = prefs.edit().putStringSet("folder_names", folders.keys.toSet())
    folders.forEach { (name, packages) -> editor.putStringSet("folder_$name", packages.toSet()) }
    editor.apply()
}

private fun iconAssistantColor(app: LaunchApp): Color {
    val key = (app.label + app.packageName).lowercase(Locale.ROOT)
    return when {
        listOf("camera", "photo", "gallery", "instagram", "pinterest").any { it in key } -> Color(0xFFE7A5A5)
        listOf("music", "spotify", "soundcloud", "youtube", "audio").any { it in key } -> Color(0xFFB8D6A5)
        listOf("map", "travel", "grab", "uber").any { it in key } -> Color(0xFF9CC9D8)
        listOf("chat", "message", "mail", "telegram", "whatsapp").any { it in key } -> Color(0xFFB9B0E2)
        listOf("bank", "wallet", "pay", "finance").any { it in key } -> Color(0xFFE6C28F)
        else -> Color(0xFFD6D0C5)
    }
}

private fun formatClock(format: String): String = if (format == "12h")
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
else SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun findUsageWarning(context: Context, apps: List<LaunchApp>, limitMinutes: Long): String {
    return try {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        if (mode != AppOpsManager.MODE_ALLOWED) return "Usage Breaker is ready · enable Usage Access in settings"
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val stats = (context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager)
            .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
        val appMap = apps.associateBy { it.packageName }
        val heavy = stats.orEmpty().filter { it.totalTimeInForeground >= limitMinutes * 60_000L }
            .maxByOrNull { it.totalTimeInForeground }
        val label = heavy?.let { appMap[it.packageName]?.label }
        if (label != null) "$label has passed your ${limitMinutes}-minute daily reminder. Take a short break?" else ""
    } catch (_: Exception) { "" }
}

private fun launchApp(context: Context, app: LaunchApp) {
    context.packageManager.getLaunchIntentForPackage(app.packageName)?.let { context.startActivity(it) }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, 96, 96)
    drawable.draw(canvas)
    return bitmap
}

private fun loadApps(context: Context): List<LaunchApp> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .map { LaunchApp(it.loadLabel(context.packageManager).toString(), it.activityInfo.packageName) }
        .distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.ROOT) }
}
