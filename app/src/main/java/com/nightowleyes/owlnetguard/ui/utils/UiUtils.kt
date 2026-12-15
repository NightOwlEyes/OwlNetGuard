package com.nightowleyes.owlnetguard.ui.utils

import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Bounded in-memory cache of downscaled app icons to avoid retaining 250+ Drawables / Bitmaps.
 */
object AppIconCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun clear() {
        cache.evictAll()
    }
}

internal fun computeScaledIconSize(intrinsicW: Int, intrinsicH: Int, maxSizePx: Int): Pair<Int, Int> {
    val safeMax = maxSizePx.coerceAtLeast(1)
    if (intrinsicW <= 0 || intrinsicH <= 0) {
        return safeMax to safeMax
    }
    if (intrinsicW <= safeMax && intrinsicH <= safeMax) {
        return intrinsicW to intrinsicH
    }
    val maxDim = max(intrinsicW, intrinsicH).toFloat()
    val scale = safeMax / maxDim
    val w = (intrinsicW * scale).roundToInt().coerceIn(1, safeMax)
    val h = (intrinsicH * scale).roundToInt().coerceIn(1, safeMax)
    return w to h
}

fun Drawable.toImageBitmap(maxSizePx: Int = 96): ImageBitmap? {
    return try {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            val bw = bitmap.width
            val bh = bitmap.height
            if (bw <= maxSizePx && bh <= maxSizePx) {
                return bitmap.asImageBitmap()
            }
            val (tw, th) = computeScaledIconSize(bw, bh, maxSizePx)
            return bitmap.scale(tw, th, true).asImageBitmap()
        }
        val (w, h) = computeScaledIconSize(intrinsicWidth, intrinsicHeight, maxSizePx)
        val bmp = createBitmap(w, h)
        val canvas = Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

@Composable
fun rememberAppIcon(packageName: String, sizePx: Int = 96): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = "$packageName:$sizePx"
    val initial = AppIconCache.get(cacheKey)
    val icon by produceState(initialValue = initial, key1 = cacheKey) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                AppIconCache.get(cacheKey) ?: try {
                    context.packageManager.getApplicationIcon(packageName)
                        .toImageBitmap(maxSizePx = sizePx)
                        ?.also { AppIconCache.put(cacheKey, it) }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    return icon
}
