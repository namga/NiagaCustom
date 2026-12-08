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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.ExperimentalFoundationApi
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
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val activity = context as? Activity
    SideEffect {
        activity?.window?.let { window ->
            if (hideStatusBar) window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        }
    }
