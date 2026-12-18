package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt

/**
 * Persistent 2-tier (synchronous RAM LruCache + on-disk JPEG cache) smart video thumbnail loader.
 *
 * Why this eliminates scrolling refresh/flicker completely:
 * 1. Tier 1 (RAM LruCache): Checked synchronously on frame 0 during composition. Any previously
 *    loaded thumbnail renders IMMEDIATELY with zero coroutine hop, zero shimmer, and zero fade-in.
 * 2. Tier 2 (Disk JPEG Cache): Extracted smart non-black frames are persisted as compact JPEGs
 *    in cacheDir/onemedia_thumbs_v2/. Even after RAM eviction or app restarts, decoding takes ~2ms
 *    instead of re-opening MediaMetadataRetriever across multiple video timestamps.
 * 3. Single-flight deduplication: Concurrent requests for the same URI share one background decode.
 */
object VideoThumbnailCache {
    private const val DISK_CACHE_DIR = "onemedia_thumbs_v2"
    private const val MAX_WIDTH = 480
    private const val MAX_HEIGHT = 360

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<String, Deferred<ImageBitmap?>>()

    // Allocate 25% of app max heap (capped reasonably) so 150-300+ thumbnails stay hot in RAM
    private val ramCache: LruCache<String, CachedThumb> = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val cacheKb = (maxKb / 4).coerceIn(24 * 1024, 128 * 1024)
        object : LruCache<String, CachedThumb>(cacheKb) {
            override fun sizeOf(key: String, value: CachedThumb): Int = value.sizeKb.coerceAtLeast(1)
        }
    }

    private class CachedThumb(
        val imageBitmap: ImageBitmap,
        val sizeKb: Int
    )

    fun getMemoryCached(uriString: String): ImageBitmap? = ramCache.get(uriString)?.imageBitmap

    suspend fun getOrLoad(context: Context, uriString: String): ImageBitmap? {
        ramCache.get(uriString)?.let { return it.imageBitmap }

        val appContext = context.applicationContext
        val deferred = inFlight.computeIfAbsent(uriString) {
            scope.async {
                try {
                    loadFromDiskOrVideo(appContext, uriString)
                } finally {
                    inFlight.remove(uriString)
                }
            }
        }
        return deferred.await()
    }

    private fun diskFileFor(context: Context, uriString: String): File {
        val dir = File(context.cacheDir, DISK_CACHE_DIR)
        if (!dir.exists()) dir.mkdirs()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(uriString.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
        return File(dir, "$hex.jpg")
    }

    private fun putInRam(uriString: String, bitmap: Bitmap): ImageBitmap {
        val img = bitmap.asImageBitmap()
        val sizeKb = (bitmap.allocationByteCount / 1024).coerceAtLeast(1)
        ramCache.put(uriString, CachedThumb(img, sizeKb))
        return img
    }

    private fun loadFromDiskOrVideo(context: Context, uriString: String): ImageBitmap? {
        // 1. Check fast on-disk JPEG cache first (~1-3ms)
        val file = runCatching { diskFileFor(context, uriString) }.getOrNull()
        if (file != null && file.exists() && file.length() > 512L) {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
            if (decoded != null && decoded.width > 0 && decoded.height > 0) {
                return putInRam(uriString, decoded)
            }
        }

        // 2. Extract smartest non-black frame from video
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
        val extracted = extractBestNonBlackFrame(context, uri) ?: return null

        // 3. Persist compact JPEG to disk cache for instant reloads
        if (file != null) {
            runCatching {
                val tmp = File(file.parentFile, "${file.name}.tmp")
                FileOutputStream(tmp).use { out ->
                    extracted.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                if (tmp.exists() && tmp.length() > 0L) {
                    tmp.renameTo(file)
                }
            }
        }

        return putInRam(uriString, extracted)
    }

    private data class FrameScore(
        val avgLuma: Float,
        val nonBlackRatio: Float,
        val stdDev: Float
    ) {
        val isVividNonBlack: Boolean
            get() = avgLuma >= 26f && nonBlackRatio >= 0.32f && stdDev >= 13f

        val compositeScore: Float
            get() = (nonBlackRatio * 120f) + avgLuma.coerceAtMost(140f) + (stdDev * 1.4f)
    }

    private fun evaluateFrameScore(bitmap: Bitmap): FrameScore {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return FrameScore(0f, 0f, 0f)

        val grid = 8
        val startX = (w * 0.1f).toInt().coerceIn(0, w - 1)
        val endX = (w * 0.9f).toInt().coerceIn(startX + 1, w)
        val startY = (h * 0.1f).toInt().coerceIn(0, h - 1)
        val endY = (h * 0.9f).toInt().coerceIn(startY + 1, h)
        val stepX = ((endX - startX) / grid).coerceAtLeast(1)
        val stepY = ((endY - startY) / grid).coerceAtLeast(1)

        val lumas = FloatArray(grid * grid)
        var count = 0
        var sum = 0f
        var nonBlack = 0

        for (gy in 0 until grid) {
            val py = (startY + gy * stepY).coerceIn(0, h - 1)
            for (gx in 0 until grid) {
                val px = (startX + gx * stepX).coerceIn(0, w - 1)
                val pixel = bitmap.getPixel(px, py)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
                lumas[count++] = luma
                sum += luma
                if (luma > 24f) nonBlack++
            }
        }
        if (count == 0) return FrameScore(0f, 0f, 0f)

        val avg = sum / count
        var sqDiff = 0f
        for (i in 0 until count) {
            val d = lumas[i] - avg
            sqDiff += d * d
        }
        val stdDev = sqrt(sqDiff / count)
        return FrameScore(
            avgLuma = avg,
            nonBlackRatio = nonBlack.toFloat() / count.toFloat(),
            stdDev = stdDev
        )
    }

    private fun extractBestNonBlackFrame(context: Context, uri: Uri): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L) ?: 0L

            val candidatesMs: List<Long> = when {
                durationMs >= 45_000L -> listOf(
                    15_000L,
                    30_000L,
                    (durationMs * 0.22).toLong(),
                    (durationMs * 0.48).toLong(),
                    (durationMs * 0.70).toLong(),
                    5_000L
                )
                durationMs >= 20_000L -> listOf(
                    15_000L,
                    (durationMs * 0.50).toLong(),
                    (durationMs * 0.75).toLong(),
                    6_000L
                )
                durationMs >= 5_000L -> listOf(
                    (durationMs * 0.35).toLong(),
                    (durationMs * 0.65).toLong(),
                    2_000L,
                    (durationMs * 0.85).toLong()
                )
                durationMs > 0L -> listOf(
                    (durationMs * 0.50).toLong(),
                    (durationMs * 0.25).toLong(),
                    0L
                )
                else -> listOf(15_000L, 30_000L, 5_000L, 1_500L)
            }.map { ms ->
                if (durationMs > 600L) ms.coerceIn(0L, durationMs - 400L) else ms.coerceAtLeast(0L)
            }.distinct()

            var bestBitmap: Bitmap? = null
            var bestScore = -1f

            for (timeMs in candidatesMs) {
                val timeUs = timeMs * 1_000L
                val frame = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            MAX_WIDTH,
                            MAX_HEIGHT
                        )
                    } else {
                        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                }.getOrNull() ?: continue

                val score = evaluateFrameScore(frame)
                if (score.isVividNonBlack) {
                    bestBitmap?.recycle()
                    return frame
                }
                if (score.compositeScore > bestScore) {
                    bestBitmap?.recycle()
                    bestBitmap = frame
                    bestScore = score.compositeScore
                } else {
                    frame.recycle()
                }
            }

            bestBitmap ?: runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        -1L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        MAX_WIDTH,
                        MAX_HEIGHT
                    )
                } else {
                    retriever.getFrameAtTime(-1L)
                }
            }.getOrNull()
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

@Composable
fun LocalVideoThumbnail(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current

    // Synchronous RAM lookup on frame 0: if cached, never flashes shimmer or reloads when scrolling!
    val syncCached = remember(uriString) { VideoThumbnailCache.getMemoryCached(uriString) }
    var loadedBitmap by remember(uriString) { mutableStateOf(syncCached) }
    var failed by remember(uriString) { mutableStateOf(false) }

    LaunchedEffect(uriString) {
        if (loadedBitmap != null) return@LaunchedEffect
        val result = withContext(Dispatchers.IO) {
            VideoThumbnailCache.getOrLoad(context, uriString)
        }
        if (result != null) {
            loadedBitmap = result
        } else {
            failed = true
        }
    }

    val activeBitmap = loadedBitmap
    when {
        activeBitmap != null -> {
            Image(
                bitmap = activeBitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        failed -> {
            ThumbnailFallbackPlaceholder(modifier = modifier)
        }
        else -> {
            ThumbnailShimmerPlaceholder(modifier = modifier)
        }
    }
}

@Composable
private fun ThumbnailShimmerPlaceholder(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "thumb_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift - 300f, 0f),
                    end = Offset(shift, 300f)
                )
            )
    )
}

@Composable
private fun ThumbnailFallbackPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.size(34.dp)
        )
    }
}
