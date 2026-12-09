package com.yumy.launcher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private const val WIDGET_HOST_ID = 0x594D
private const val REQUEST_PICK_WIDGET = 4101
private const val REQUEST_CONFIGURE_WIDGET = 4102

class WidgetStackActivity : ComponentActivity() {
    private lateinit var host: AppWidgetHost
    private lateinit var manager: AppWidgetManager
    private val widgetIds = mutableStateListOf<Int>()
    private var currentIndex by mutableIntStateOf(0)
    private var pendingWidgetId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        host = AppWidgetHost(this, WIDGET_HOST_ID)
        manager = AppWidgetManager.getInstance(this)
        val saved = getPreferences(MODE_PRIVATE)
        val orderedIds = saved.getString("widget_ids_ordered", null)
            ?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?: saved.getStringSet("widget_ids", emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.sorted()
        orderedIds.filter { manager.getAppWidgetInfo(it) != null }.distinct().forEach { widgetIds.add(it) }
        if (widgetIds.size != orderedIds.size) persistIds()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFE5D6C6), background = Color(0xFF090B10), surface = Color(0xFF171A20))) {
                Column(Modifier.fillMaxSize().background(Color(0xFF090B10)).safeContentPadding().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("WIDGET STACK", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { finish() }) { Text("Done") }
                    }
                    Text("Keep useful widgets in one compact stack.", color = Color.White.copy(alpha = .65f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    if (widgetIds.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No widgets yet. Add a clock, calendar, weather or other Android widget.", color = Color.White.copy(alpha = .65f))
                        }
                    } else {
                        val safeIndex = currentIndex.coerceIn(0, widgetIds.lastIndex)
                        val id = widgetIds[safeIndex]
                        val info = manager.getAppWidgetInfo(id)
                        Text(info?.loadLabel(packageManager) ?: "Android widget", color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF171A20), RoundedCornerShape(18.dp)).padding(8.dp)) {
                            key(id) {
                                AndroidView(
                                    factory = { ctx ->
                                        val providerInfo = requireNotNull(info) { "Widget provider is no longer available" }
                                        host.createView(ctx, id, providerInfo).apply { setAppWidget(id, providerInfo) }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                            TextButton(enabled = safeIndex > 0, onClick = { currentIndex-- }) { Text("‹ Previous") }
                            Text("${safeIndex + 1} / ${widgetIds.size}", color = Color.White.copy(alpha = .75f))
                            TextButton(enabled = safeIndex < widgetIds.lastIndex, onClick = { currentIndex++ }) { Text("Next ›") }
                        }
                        TextButton(onClick = { removeWidget(id) }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Remove this widget", color = Color(0xFFFFB4A9)) }
                    }
                    Button(onClick = { pickWidget() }, modifier = Modifier.fillMaxWidth()) { Text("Add widget") }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { host.startListening() }
    }

    override fun onStop() {
        runCatching { host.stopListening() }
        super.onStop()
    }

    private fun pickWidget() {
        // The host must be listening before the picker returns a bound widget.
        runCatching { host.startListening() }
        val id = host.allocateAppWidgetId()
        pendingWidgetId = id
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        try {
            startActivityForResult(intent, REQUEST_PICK_WIDGET)
        } catch (error: Exception) {
            runCatching { host.deleteAppWidgetId(id) }
            pendingWidgetId = -1
            android.widget.Toast.makeText(this, "Unable to open Android widget picker", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    @Deprecated("Deprecated by Android; retained for the platform widget picker contract")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PICK_WIDGET) {
            val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (resultCode == RESULT_OK && id >= 0 && manager.getAppWidgetInfo(id) != null) {
                pendingWidgetId = id
                val info = manager.getAppWidgetInfo(id)
                if (info?.configure != null) {
                    pendingWidgetId = id
                    try {
                        host.startAppWidgetConfigureActivityForResult(this, id, 0, REQUEST_CONFIGURE_WIDGET, null)
                    } catch (error: Exception) {
                        cleanupPendingWidget()
                        android.widget.Toast.makeText(this, "This widget could not be configured", android.widget.Toast.LENGTH_LONG).show()
                    }
                } else addWidget(id)
            } else cleanupPendingWidget()
        } else if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
            if (resultCode == RESULT_OK && id >= 0 && manager.getAppWidgetInfo(id) != null) addWidget(id) else cleanupPendingWidget()
            pendingWidgetId = -1
        }
    }

    private fun cleanupPendingWidget() {
        if (pendingWidgetId >= 0) runCatching { host.deleteAppWidgetId(pendingWidgetId) }
        pendingWidgetId = -1
    }

    private fun addWidget(id: Int) {
        if (manager.getAppWidgetInfo(id) == null) {
            cleanupPendingWidget()
            return
        }
        if (id !in widgetIds) widgetIds.add(id)
        currentIndex = widgetIds.lastIndex
        persistIds()
    }

    private fun removeWidget(id: Int) {
        widgetIds.remove(id)
        runCatching { host.deleteAppWidgetId(id) }
        currentIndex = currentIndex.coerceAtMost((widgetIds.size - 1).coerceAtLeast(0))
        persistIds()
    }

    private fun persistIds() {
        getPreferences(MODE_PRIVATE).edit()
            .putString("widget_ids_ordered", widgetIds.joinToString(","))
            .putStringSet("widget_ids", widgetIds.map { it.toString() }.toSet())
            .apply()
    }
}
