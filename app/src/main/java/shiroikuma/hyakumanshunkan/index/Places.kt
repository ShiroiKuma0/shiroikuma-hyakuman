package shiroikuma.hyakumanshunkan.index

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.diag.Diag

/**
 * Reads, for every photo not read yet, where it was taken and what its clock was set to: the
 * coordinates and the distance from UTC that the camera wrote into it. The journeys are found
 * from these. Nothing leaves the phone, and nothing is looked up anywhere.
 */
object Places {
    /** How far the pass is: photos read of photos to read; null while none runs. */
    var progress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    @Volatile
    private var running = false

    // Asked for while a pass runs: it goes round once more when it is through. [afresh] has the
    // photos that gave no coordinates read again first — the answer to the permission came.
    @Volatile
    private var again = false

    @Volatile
    private var afresh = false

    /** After the system was allowed to tell the coordinates: the photos that gave none are read again. */
    fun readAgain(context: Context) {
        afresh = true
        pass(context)
    }

    /** From Android 10 on the system hides a photo's coordinates until it is allowed to tell them. */
    val permission: String? = if (Build.VERSION.SDK_INT >= 29) Manifest.permission.ACCESS_MEDIA_LOCATION else null

    fun allowed(context: Context): Boolean = permission == null || context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    /** "+01:00" as minutes; null for anything else. */
    internal fun minutes(text: String?): Int? {
        val t = text?.trim() ?: return null
        if (t.length < 6 || (t[0] != '+' && t[0] != '-') || t[3] != ':') return null
        val h = t.substring(1, 3).toIntOrNull() ?: return null
        val m = t.substring(4, 6).toIntOrNull() ?: return null
        return (h * 60 + m) * if (t[0] == '-') -1 else 1
    }

    /** "+50.0755+014.4378/", as a film carries its place. */
    internal fun film(text: String?): Pair<Double, Double>? {
        val m = Regex("""^([+-]\d+(?:\.\d+)?)([+-]\d+(?:\.\d+)?)""").find(text?.trim().orEmpty()) ?: return null
        val lat = m.groupValues[1].toDoubleOrNull() ?: return null
        val lon = m.groupValues[2].toDoubleOrNull() ?: return null
        return if (lat in -90.0..90.0 && lon in -180.0..180.0 && (lat != 0.0 || lon != 0.0)) lat to lon else null
    }

    private fun read(context: Context, photo: shiroikuma.hyakumanshunkan.data.Photo, original: Boolean): Library.Place {
        var place: Pair<Double, Double>? = null
        var offset: Int? = null
        if (photo.video) runCatching {
            val film = android.media.MediaMetadataRetriever()
            try {
                film.setDataSource(context, Uri.parse(photo.uri))
                place = film(film.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_LOCATION))
            } finally {
                runCatching { film.release() }
            }
        }
        else runCatching {
            var uri = Uri.parse(photo.uri)
            if (original && Build.VERSION.SDK_INT >= 29 && uri.authority == MediaStore.AUTHORITY) uri = runCatching { MediaStore.setRequireOriginal(uri) }.getOrDefault(uri)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val found = FloatArray(2)
                @Suppress("DEPRECATION")
                if (exif.getLatLong(found) && (found[0] != 0f || found[1] != 0f)) place = found[0].toDouble() to found[1].toDouble()
                offset = minutes(exif.getAttribute("OffsetTimeOriginal") ?: exif.getAttribute("OffsetTime"))
            }
        }
        return Library.Place(photo.id, place?.first, place?.second, offset)
    }

    /** Reads every photo not read yet. Call off the main thread; a second call while one runs returns at once. */
    fun pass(context: Context) {
        if (running) { again = true; return }
        running = true
        try {
            val app = context.applicationContext
            do {
                again = false
                if (afresh) { afresh = false; Library.placeAgain(app) }
                round(app)
            } while (again || afresh)
        } finally {
            progress = null
            running = false
        }
    }

    private fun round(app: Context) {
        val todo = Library.unplaced(app)
        if (todo.isEmpty()) return
        val original = allowed(app)
        val started = System.currentTimeMillis()
        var placed = 0
        val batch = ArrayList<Library.Place>()
        todo.forEachIndexed { i, photo ->
            val found = read(app, photo, original)
            if (found.lat != null) placed++
            batch += found
            if (batch.size >= 1000 || i == todo.lastIndex) {
                Library.storePlaces(app, batch)
                batch.clear()
                progress = (i + 1) to todo.size
            }
        }
        Diag.work(app, "place pass: ${todo.size} photos, $placed with coordinates, allowed=$original, ${System.currentTimeMillis() - started} ms")
    }
}
