package com.yumy.launcher

import android.app.Activity
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LaunchApp(val label: String, val packageName: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { YumyLauncher() }
    }
}

@Composable
fun YumyLauncher() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(loadApps(context)) }
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(true) }
    var accent by remember { mutableStateOf(0) }
    var favorites by remember { mutableStateOf(listOf<String>()) }
    var section by remember { mutableStateOf("home") }
    var weatherCity by remember { mutableStateOf("Ho Chi Minh City") }
    val bg = if (dark) Color(0xFF101114) else Color(0xFFF5F4F0)
    val fg = if (dark) Color(0xFFF4F1EA) else Color(0xFF202124)
    val muted = if (dark) Color(0xFFAAA9A3) else Color(0xFF77766F)
    val accents = listOf(Color(0xFFB9D6C2), Color(0xFFB7C9E8), Color(0xFFE6C39B), Color(0xFFD7B9E8))
    val tint = accents[accent.coerceIn(0, 3)]

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary=tint, background=bg, surface=bg) else lightColorScheme(primary=tint, background=bg, surface=bg)) {
        if (showSettings) {
            SettingsScreen(dark, { dark = it }, accent, { accent = it }, { showSettings = false }, fg, muted, tint)
        } else {
            Column(
                Modifier.fillMaxSize().background(bg).statusBarsPadding().navigationBarsPadding()
                    .padding(horizontal = 26.dp, vertical = 18.dp)
                    .pointerInput(Unit) {
                        var total = 0f
                        detectHorizontalDragGestures(onHorizontalDrag = { _, drag -> total += drag }, onDragEnd = {
                            if (total > 65) section = "apps"
                            if (total < -65) section = "home"
                            total = 0f
                        })
                    }
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("YUMY", color=tint, fontSize=13.sp, fontWeight=FontWeight.Bold, letterSpacing=3.sp)
                    IconButton(onClick={ showSettings=true }) { Icon(Icons.Default.Tune, null, tint=fg) }
                }
                Spacer(Modifier.height(28.dp))
                Text(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()), color=muted, fontSize=14.sp)
                Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()), color=fg, fontSize=58.sp, fontWeight=FontWeight.Light, letterSpacing=(-2).sp)
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.WbSunny, null, tint=tint, modifier=Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Weather · $weatherCity", color=muted, fontSize=13.sp)
                    Spacer(Modifier.weight(1f))
                    Text("Calendar  +", color=muted, fontSize=12.sp, modifier=Modifier.clickable {
                        context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    })
                }
                Spacer(Modifier.height(26.dp))
                if (favorites.isNotEmpty()) {
                    Text("FAVORITES", color=muted, fontSize=10.sp, letterSpacing=2.sp)
                    Spacer(Modifier.height(8.dp))
                    favorites.forEach { pkg -> apps.firstOrNull { it.packageName == pkg }?.let { AppRow(it, context, fg, muted, tint, onLong = { favorites = favorites - pkg }) } }
                    Spacer(Modifier.height(18.dp))
                }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if (section=="home") "Your apps" else "All apps", color=fg, fontSize=24.sp, fontWeight=FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text("${apps.size}", color=muted, fontSize=12.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth().background(if(dark) Color(0xFF202126) else Color(0xFFE9E8E3), RoundedCornerShape(18.dp)).padding(horizontal=14.dp, vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint=muted)
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(value=query, onValueChange={query=it}, singleLine=true, textStyle=androidx.compose.ui.text.TextStyle(color=fg, fontSize=15.sp), decorationBox={ inner -> if(query.isEmpty()) Text("Search apps", color=muted); inner() }, modifier=Modifier.weight(1f))
                    if(query.isNotEmpty()) Icon(Icons.Default.Close, null, tint=muted, modifier=Modifier.clickable { query="" })
                }
                Spacer(Modifier.height(10.dp))
                val visible = apps.filter { it.label.contains(query, true) }.sortedBy { it.label.lowercase() }
                LazyColumn(Modifier.weight(1f), contentPadding=PaddingValues(bottom=20.dp)) {
                    items(visible, key={it.packageName}) { app ->
                        AppRow(app, context, fg, muted, tint, onLong = {
                            favorites = if (favorites.contains(app.packageName)) favorites - app.packageName else favorites + app.packageName
                        })
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                    Text("Swipe → to browse · Long-press to favorite", color=muted, fontSize=10.sp)
                    Text("A–Z", color=tint, fontSize=12.sp, fontWeight=FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AppRow(app: LaunchApp, context: Context, fg: Color, muted: Color, tint: Color, onLong: () -> Unit) {
    val pm = context.packageManager
    val icon = remember(app.packageName) { runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull() }
    Row(Modifier.fillMaxWidth().height(54.dp).clickable {
        val i = pm.getLaunchIntentForPackage(app.packageName)
        if (i != null) context.startActivity(i)
    }.pointerInput(app.packageName) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == androidx.compose.ui.input.pointer.PointerEventType.Press) {
                    val down = event.changes.firstOrNull()
                    if (down != null) {
                        val start = down.uptimeMillis
                        while (true) {
                            val e = awaitPointerEvent()
                            if (e.changes.none { it.pressed }) break
                            if (e.changes.any { it.pressed } && e.changes.first().uptimeMillis - start > 550) { onLong(); break }
                        }
                    }
                }
            }
        }
    }, verticalAlignment=Alignment.CenterVertically) {
        if (icon != null) {
            androidx.compose.foundation.Image(bitmap=iconToBitmap(icon).asImageBitmap(), contentDescription=null, modifier=Modifier.size(26.dp))
        } else Box(Modifier.size(26.dp).background(tint, CircleShape))
        Spacer(Modifier.width(16.dp))
        Text(app.label, color=fg, fontSize=17.sp, modifier=Modifier.weight(1f))
        Text("›", color=muted, fontSize=22.sp)
    }
}

fun iconToBitmap(drawable: android.graphics.drawable.Drawable): android.graphics.Bitmap {
    val w = 96; val h = 96
    val bitmap = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0,0,w,h); drawable.draw(canvas)
    return bitmap
}

fun loadApps(context: Context): List<LaunchApp> {
    val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
    return context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        .map { LaunchApp(it.loadLabel(context.packageManager).toString(), it.activityInfo.packageName) }
        .distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
}

@Composable
fun SettingsScreen(dark:Boolean, onDark:(Boolean)->Unit, accent:Int, onAccent:(Int)->Unit, close:()->Unit, fg:Color, muted:Color, tint:Color) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(if(dark) Color(0xFF101114) else Color(0xFFF5F4F0)).statusBarsPadding().padding(24.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=close) { Icon(Icons.Default.ArrowBack, null, tint=fg) }
            Text("Settings", color=fg, fontSize=25.sp, fontWeight=FontWeight.Medium)
        }
        Spacer(Modifier.height(20.dp))
        Text("APPEARANCE", color=muted, fontSize=11.sp, letterSpacing=2.sp)
        Row(Modifier.fillMaxWidth().padding(vertical=18.dp), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
            Column { Text("Dark appearance", color=fg, fontSize=16.sp); Text("AMOLED-friendly background", color=muted, fontSize=12.sp) }
            Switch(checked=dark, onCheckedChange=onDark)
        }
        Text("Accent color", color=fg, fontSize=16.sp)
        Row(Modifier.padding(vertical=14.dp), horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            listOf(Color(0xFFB9D6C2),Color(0xFFB7C9E8),Color(0xFFE6C39B),Color(0xFFD7B9E8)).forEachIndexed { i,c ->
                Box(Modifier.size(34.dp).background(c,CircleShape).clickable { onAccent(i) }, contentAlignment=Alignment.Center) { if(accent==i) Icon(Icons.Default.Check,null,tint=Color.DarkGray) }
            }
        }
        HorizontalDivider(color=muted.copy(alpha=.3f))
        Text("ANDROID ACCESS", color=muted, fontSize=11.sp, letterSpacing=2.sp, modifier=Modifier.padding(top=20.dp,bottom=8.dp))
        SettingItem("Notification access", "Allow notification previews", fg, muted) { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        SettingItem("App usage access", "Enable usage statistics", fg, muted) { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        SettingItem("Default home app", "Choose YUMY as your launcher", fg, muted) {
            context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        }
        SettingItem("Backup & restore", "Export settings (starter)", fg, muted) {
            val share = Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"yumy-launcher-backup.json")
            context.startActivity(share)
        }
        SettingItem("Widgets", "Add widgets from Android home screen", fg, muted) { }
        SettingItem("Icon packs", "Icon pack support planned for next build", fg, muted) { }
        SettingItem("Weather & calendar", "Weather provider and calendar integration", fg, muted) { }
        SettingItem("App usage", "Usage access opens Android settings", fg, muted) {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        Spacer(Modifier.weight(1f))
        Text("YUMY Minimal Launcher · 1.0.0", color=muted, fontSize=11.sp)
    }
}

@Composable
fun SettingItem(title:String, subtitle:String, fg:Color, muted:Color, action:()->Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick=action).padding(vertical=12.dp)) {
        Text(title, color=fg, fontSize=15.sp)
        Text(subtitle, color=muted, fontSize=12.sp)
    }
}
