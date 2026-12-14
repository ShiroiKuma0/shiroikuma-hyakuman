package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkUi

/**
 * Photos as pictures to draw: read from where they lie, at about the size they are shown at, and
 * kept in memory while there is room. Nothing is written to the storage.
 */
object Thumbs {
    private val buckets = intArrayOf(256, 512, 1024, 1536, 2048, 4096)
    private val io = Dispatchers.IO.limitedParallelism(4)

    private val cache = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 3).coerceAtMost(160L * 1024 * 1024).toInt() / 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount / 1024
    }

    /** The size a picture is read at for [px] on the screen: the next step up, or one a little under it. */
    fun bucket(px: Int): Int = buckets.firstOrNull { it >= px * 0.75f } ?: buckets.last()

    /** What is in memory of the photo and comes nearest to [bucket]: that size, else a finer one, else a coarser one. */
    fun nearest(uri: String, bucket: Int, turn: Int = 0): Bitmap? =
        cached(uri, bucket, turn) ?: buckets.filter { it > bucket }.firstNotNullOfOrNull { cached(uri, it, turn) } ?: buckets.filter { it < bucket }.reversed().firstNotNullOfOrNull { cached(uri, it, turn) }

    fun cached(uri: String, bucket: Int, turn: Int = 0): Bitmap? = cache.get("$bucket|$turn|$uri")

    suspend fun load(context: Context, uri: String, rotation: Int, bucket: Int, turn: Int = 0): Bitmap? {
        cached(uri, bucket, turn)?.let { return it }
        return withContext(io) {
            // A picture that cannot be read at its size (too little memory) is read at half of it rather than not at all.
            cached(uri, bucket, turn)
                ?: (runCatching { decode(context.applicationContext, Uri.parse(uri), rotation, bucket, turn, false) }.getOrNull()
                    ?: if (bucket > 512) runCatching { decode(context.applicationContext, Uri.parse(uri), rotation, bucket / 2, turn, false) }.getOrNull() else null)
                    ?.also { cache.put("$bucket|$turn|$uri", it) }
        }
    }

    /** The photo read for drawing on a canvas of the app's own (a saved page): at most [long] on its longer side, kept nowhere. */
    fun read(context: Context, uri: String, rotation: Int, long: Int, turn: Int): Bitmap? =
        runCatching { decode(context.applicationContext, Uri.parse(uri), rotation, long, turn, true) }.getOrNull()

    private fun turned(bitmap: Bitmap, degrees: Int): Bitmap =
        if (degrees % 360 == 0) bitmap else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees.toFloat()) }, true)

    private fun isVideo(context: Context, uri: Uri): Boolean =
        uri.toString().startsWith("content://media/external/video/") ||
            // A file known by its path tells what it is by its ending.
            (uri.scheme == "file" && android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(uri.path.orEmpty().substringAfterLast('.', "").lowercase())?.startsWith("video/") == true) || runCatching { context.contentResolver.getType(uri) }.getOrNull()?.startsWith("video/") == true

    /** A still of a video, upright, at most [bucket] on its longer side. */
    private fun still(context: Context, uri: Uri, bucket: Int): Bitmap? {
        val film = android.media.MediaMetadataRetriever()
        return try {
            film.setDataSource(context, uri)
            val frame = if (Build.VERSION.SDK_INT >= 27) film.getScaledFrameAtTime(-1, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, bucket, bucket) else film.getFrameAtTime(-1)
            if (frame != null && frame.config == Bitmap.Config.HARDWARE) frame.copy(Bitmap.Config.ARGB_8888, false) else frame
        } finally {
            runCatching { film.release() }
        }
    }

    private fun decode(context: Context, uri: Uri, rotation: Int, bucket: Int, turn: Int, software: Boolean): Bitmap? {
        val resolver = context.contentResolver
        // The system keeps small pictures of its own; they come at once.
        if (bucket <= 512 && Build.VERSION.SDK_INT >= 29 && !software) {
            runCatching { resolver.loadThumbnail(uri, Size(bucket, bucket), null) }.getOrNull()?.let { return turned(if (turn % 360 == 0) it else it.copy(Bitmap.Config.ARGB_8888, false), turn) }
        }
        if (isVideo(context, uri)) return still(context, uri, bucket)?.let { turned(it, turn) }
        if (Build.VERSION.SDK_INT >= 28) {
            return turned(ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                // What is turned, or drawn on a canvas of the app's own, must lie in ordinary memory.
                if (software || turn % 360 != 0) decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                // Exactly as large as asked for and no larger: a camera's photo read whole takes the memory of a dozen pages.
                val long = max(info.size.width, info.size.height)
                if (long > bucket) decoder.setTargetSize((info.size.width.toLong() * bucket / long).toInt().coerceAtLeast(1), (info.size.height.toLong() * bucket / long).toInt().coerceAtLeast(1))
            }, turn)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= bucket) sample *= 2
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        return turned(bitmap, rotation + turn)
    }
}

/**
 * The photo at [uri], filling its box ([crop]) or fitted into it. While it is being read, the
 * box shows the placeholder colour, or a smaller picture of the photo that is already there.
 */
@Composable
fun PhotoImage(uri: String, rotation: Int, px: Int, modifier: Modifier = Modifier, crop: Boolean = true, turn: Int = 0, focusX: Float = 0.5f, focusY: Float = 0.5f) {
    val context = LocalContext.current
    val bucket = Thumbs.bucket(px)
    val bitmap by produceState(Thumbs.nearest(uri, bucket, turn), uri, bucket, turn) {
        Thumbs.load(context, uri, rotation, bucket, turn)?.let { value = it }
    }
    val shown = bitmap
    if (shown == null) Box(modifier.background(SkUi.color(SkRole.PAGE_PLACEHOLDER)))
    else Image(shown.asImageBitmap(), null, modifier, alignment = BiasAlignment(focusX * 2 - 1, focusY * 2 - 1), contentScale = if (crop) ContentScale.Crop else ContentScale.Fit)
}

/** A photo of the diary, turned and cropped as it was set for it. */
@Composable
fun PhotoImage(photo: shiroikuma.hyakumanshunkan.data.Photo, px: Int, modifier: Modifier = Modifier, crop: Boolean = true) =
    PhotoImage(photo.uri, photo.rotation, px, modifier, crop, photo.turn, photo.focusX, photo.focusY)
