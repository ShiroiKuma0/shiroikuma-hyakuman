package shiroikuma.hyakumanshunkan.index

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.media.FaceDetector
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.max
import shiroikuma.hyakumanshunkan.crop.Saliency
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.ui.AppState
import shiroikuma.hyakumanshunkan.ui.Thumbs

/**
 * Finds, for every photo that was not looked at yet, the point that should stay in sight when
 * the photo is cropped into a cell: the faces where the system's own face finder sees some,
 * else what stands out ([Saliency]). Nothing leaves the phone. A point set by hand is never touched.
 */
object Focus {
    /** How far the pass is: photos looked at of photos to look at; null while none runs. */
    var progress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    @Volatile
    private var running = false

    /** A small picture of the photo, upright and turned as the diary shows it, in ordinary memory. */
    private fun small(context: Context, uri: String, rotation: Int, turn: Int): Bitmap? {
        if (turn % 360 == 0 && Build.VERSION.SDK_INT >= 29) {
            runCatching { context.contentResolver.loadThumbnail(Uri.parse(uri), Size(256, 256), null) }.getOrNull()?.let { return it }
        }
        return Thumbs.read(context, uri, rotation, 256, turn)
    }

    /** The point for one picture; null when it could not be looked at. */
    private fun point(picture: Bitmap, onFace: () -> Unit): Pair<Float, Float> {
        // The face finder wants an even width and its own kind of picture.
        val w = picture.width and 1.inv()
        val h = picture.height
        if (w >= 32 && h >= 32) runCatching {
            val plain = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
            android.graphics.Canvas(plain).drawBitmap(if (picture.config == Bitmap.Config.HARDWARE) picture.copy(Bitmap.Config.ARGB_8888, false) else picture, 0f, 0f, null)
            val faces = arrayOfNulls<FaceDetector.Face>(4)
            val found = FaceDetector(w, h, faces.size).findFaces(plain, faces)
            plain.recycle()
            var sum = 0f
            var x = 0f
            var y = 0f
            val mid = PointF()
            for (i in 0 until found) {
                val face = faces[i] ?: continue
                if (face.confidence() < 0.4f) continue
                face.getMidPoint(mid)
                val weight = face.eyesDistance()
                sum += weight; x += mid.x * weight; y += mid.y * weight
            }
            if (sum > 0f) onFace()
            if (sum > 0f) return (x / sum / w).coerceIn(0f, 1f) to (y / sum / h).coerceIn(0f, 1f)
        }
        // No face: what stands out, looked for in a picture of some forty pixels.
        val k = 48f / max(picture.width, picture.height)
        val sw = (picture.width * k).toInt().coerceAtLeast(3)
        val sh = (picture.height * k).toInt().coerceAtLeast(3)
        val source = if (picture.config == Bitmap.Config.HARDWARE) picture.copy(Bitmap.Config.ARGB_8888, false) else picture
        val tiny = Bitmap.createScaledBitmap(source, sw, sh, true)
        val pixels = IntArray(sw * sh)
        tiny.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        return Saliency.focus(pixels, sw, sh)
    }

    /** Looks at every photo not yet looked at. Call off the main thread; a second call while one runs returns at once. */
    fun pass(context: Context) {
        if (running || !AppState.bool(AppState.FACES, true)) return
        running = true
        try {
            val app = context.applicationContext
            val todo = Library.unfocused(app)
            if (todo.isEmpty()) { Diag.work(app, "focus pass: nothing to look at"); return }
            val started = System.currentTimeMillis()
            var faces = 0
            var unread = 0
            val batch = ArrayList<Library.Point>()
            todo.forEachIndexed { i, photo ->
                val picture = runCatching { small(app, photo.uri, photo.rotation, photo.turn) }.getOrNull()
                if (picture == null) unread++
                val found = picture?.let { runCatching { point(it) { faces++ } }.getOrNull() } ?: (0.5f to 0.5f)
                batch += Library.Point(photo.id, found.first, found.second)
                if (batch.size >= 300 || i == todo.lastIndex) {
                    Library.storeFocus(app, batch)
                    batch.clear()
                    progress = (i + 1) to todo.size
                    Diag.work(app, "focus: ${i + 1} of ${todo.size}, faces in $faces, $unread not readable, ${System.currentTimeMillis() - started} ms")
                }
                if (!AppState.bool(AppState.FACES, true)) { Diag.work(app, "focus pass stopped by the switch after ${i + 1} of ${todo.size}"); return }
            }
            Diag.work(app, "focus pass done: ${todo.size} photos, faces in $faces, $unread not readable, ${System.currentTimeMillis() - started} ms")
        } finally {
            progress = null
            running = false
        }
    }
}
