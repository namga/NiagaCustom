package com.yumy.launcher

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawImage
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

private const val NIGHT_WALLPAPER_URL =
    "https://images.unsplash.com/photo-1519681393784-d120267933ba?auto=format&fit=crop&w=1600&q=85"

/** Loads a starry mountain wallpaper without blocking the launcher UI. */
@Composable
fun rememberNightWallpaper(enabled: Boolean): ImageBitmap? {
    var wallpaper by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(enabled) {
        if (enabled && wallpaper == null) {
            wallpaper = withContext(Dispatchers.IO) {
                runCatching {
                    val connection = (URL(NIGHT_WALLPAPER_URL).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8_000
                        readTimeout = 12_000
                        doInput = true
                    }
                    try {
                        connection.inputStream.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull()
            }
        }
    }

    return wallpaper
}

/** Draws the wallpaper cropped to cover the screen, with a dark tint for readable launcher text. */
fun Modifier.nightWallpaper(image: ImageBitmap?, enabled: Boolean, fallback: Color): Modifier {
    if (!enabled || image == null) return background(fallback)

    return drawBehind {
        val scale = maxOf(size.width / image.width, size.height / image.height)
        val width = (image.width * scale).roundToInt()
        val height = (image.height * scale).roundToInt()
        drawImage(
            image = image,
            dstOffset = IntOffset(
                x = ((size.width - width) / 2f).roundToInt(),
                y = ((size.height - height) / 2f).roundToInt()
            ),
            dstSize = IntSize(width, height)
        )
        drawRect(Color.Black.copy(alpha = 0.52f))
    }
}
