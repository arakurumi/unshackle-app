package kurumi.unshackle.core.designsystem

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Precision
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val CACHE_SIZE = 8
private const val SAMPLE_SIZE = 96

private val artworkCache = LinkedHashMap<String, ImageBitmap>()

@Composable
fun rememberBlurredArtwork(url: String?): ImageBitmap? {
    val context = LocalContext.current
    var artwork by remember(url) { mutableStateOf(url?.let(artworkCache::get)) }

    LaunchedEffect(url) {
        if (url.isNullOrBlank() || artwork != null) return@LaunchedEffect
        val cached = synchronized(artworkCache) { artworkCache[url] }
        if (cached != null) {
            artwork = cached
            return@LaunchedEffect
        }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching { loadBlurredArtwork(context, url) }.getOrNull()
        } ?: return@LaunchedEffect
        synchronized(artworkCache) {
            artworkCache[url] = bitmap
            while (artworkCache.size > CACHE_SIZE) {
                artworkCache.remove(artworkCache.keys.first())
            }
        }
        artwork = bitmap
    }

    return artwork
}

@Composable
fun ArtworkBackdrop(
    image: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    Box(modifier.fillMaxSize().background(palette.canvas)) {
        Crossfade(
            targetState = image,
            animationSpec = tween(420),
            label = "artwork_backdrop",
        ) { bitmap ->
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to palette.canvas.copy(alpha = 0.94f),
                        0.34f to palette.canvas.copy(alpha = 0.88f),
                        0.54f to palette.canvas.copy(alpha = 0.96f),
                        0.62f to palette.canvas,
                        1f to palette.canvas,
                    ),
                ),
        )
    }
}

private suspend fun loadBlurredArtwork(context: Context, url: String): ImageBitmap {
    val request = ImageRequest.Builder(context)
        .data(url)
        .size(SAMPLE_SIZE)
        .precision(Precision.EXACT)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
        ?: error("artwork unavailable")
    val bitmap = requireNotNull(
        result.image.toBitmap().copy(Bitmap.Config.ARGB_8888, true),
    )
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    blurPixels(pixels, bitmap.width, bitmap.height)
    bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return bitmap.asImageBitmap()
}

private fun blurPixels(pixels: IntArray, width: Int, height: Int) {
    if (width <= 1 || height <= 1) return
    val scratch = IntArray(pixels.size)
    val radius = (minOf(width, height) / 10).coerceAtLeast(2)
    repeat(3) {
        boxBlurPass(pixels, scratch, width, height, radius, horizontal = true)
        boxBlurPass(scratch, pixels, width, height, radius, horizontal = false)
    }
}

private fun boxBlurPass(
    source: IntArray,
    target: IntArray,
    width: Int,
    height: Int,
    radius: Int,
    horizontal: Boolean,
) {
    val lineLength = if (horizontal) width else height
    val lineCount = if (horizontal) height else width
    val step = if (horizontal) 1 else width
    val diameter = radius * 2 + 1

    for (line in 0 until lineCount) {
        val base = if (horizontal) line * width else line
        var alpha = 0
        var red = 0
        var green = 0
        var blue = 0
        for (offset in -radius..radius) {
            val pixel = source[base + offset.coerceIn(0, lineLength - 1) * step]
            alpha += pixel ushr 24
            red += (pixel shr 16) and 0xFF
            green += (pixel shr 8) and 0xFF
            blue += pixel and 0xFF
        }
        for (position in 0 until lineLength) {
            target[base + position * step] = ((alpha / diameter) shl 24) or
                ((red / diameter) shl 16) or
                ((green / diameter) shl 8) or
                (blue / diameter)
            val leaving = source[base + (position - radius).coerceIn(0, lineLength - 1) * step]
            val entering = source[base + (position + radius).coerceIn(0, lineLength - 1) * step]
            alpha += (entering ushr 24) - (leaving ushr 24)
            red += ((entering shr 16) and 0xFF) - ((leaving shr 16) and 0xFF)
            green += ((entering shr 8) and 0xFF) - ((leaving shr 8) and 0xFF)
            blue += (entering and 0xFF) - (leaving and 0xFF)
        }
    }
}
