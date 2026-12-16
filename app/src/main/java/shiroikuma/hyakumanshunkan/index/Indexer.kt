package shiroikuma.hyakumanshunkan.index

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import shiroikuma.hyakumanshunkan.data.Candidate
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.ui.AppState

/**
 * Finds photos: in the system's index of the camera directory, or in a directory picked by hand.
 * It only reads; what enters the diary is decided on the selection screen.
 */
object Indexer {
    /** The permission the system's photo index is read with on this Android. */
    val permission: String = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

    /** Everything that is asked for together: from Android 13 on, videos have a permission of their own. */
    val permissions: Array<String> = (if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)) +
        // And where the photos were taken, which the system hides until it is allowed to tell: the journeys are found from it.
        listOfNotNull(Places.permission)

    /** The last look through the system's index saw its videos too: only then is a video that is missing from it gone. */
    @Volatile
    private var videosSeen = false

    fun allowed(context: Context): Boolean = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    /** A file's time as the system's index has it (UTC), shown on this phone's own clock. */
    private fun localGuess(utcMillis: Long): Long =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(utcMillis), ZoneId.systemDefault()).toEpochSecond(ZoneOffset.UTC) * 1000

    /** The directory of [path] below the shared storage: "DCIM/Camera". */
    fun relativeDir(path: String): String {
        val parent = path.substringBeforeLast('/', "")
        val marker = parent.indexOf("/0/")
        return if (parent.startsWith("/storage/emulated/") && marker >= 0) parent.substring(marker + 3) else parent.removePrefix("/storage/").substringAfter('/', parent)
    }

    fun isScreenshotDir(dir: String): Boolean = dir.split('/').any { it.equals("Screenshots", true) || it.equals("Screenshot", true) || it.equals("ScreenRecorder", true) }

    /** Whether a directory below the shared storage is one of the camera's. */
    fun isCameraDir(dir: String): Boolean = dir == "DCIM" || dir.startsWith("DCIM/") || "/DCIM/" in "$dir/"

    /** Every image under DCIM that the system's index knows — or, with [everywhere], every image it knows at all — newest first. */
    fun camera(context: Context, everywhere: Boolean = false): List<Candidate> {
        val where = if (everywhere) null else MediaStore.MediaColumns.DATA + " LIKE ?"
        val what = if (everywhere) null else arrayOf("%/DCIM/%")
        val started = System.currentTimeMillis()
        val list = ArrayList<Candidate>()
        val columns = arrayOf(
            MediaStore.Images.Media._ID, MediaStore.Images.Media.DATA, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_MODIFIED, MediaStore.Images.Media.WIDTH, MediaStore.Images.Media.HEIGHT, MediaStore.Images.Media.ORIENTATION,
        )
        runCatching {
            context.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, columns, where, what, null)?.use { c ->
                while (c.moveToNext()) {
                    val path = c.getString(1) ?: continue
                    val taken = c.getLong(3).takeIf { it > 0 } ?: (c.getLong(4) * 1000)
                    list += Candidate(
                        Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0).toString()).toString(),
                        relativeDir(path), c.getString(2) ?: path.substringAfterLast('/'), localGuess(taken), c.getInt(5), c.getInt(6), c.getInt(7),
                    )
                }
            }
        }.onFailure { Diag.index(context, "camera scan failed: $it") }
        val images = list.size
        videosSeen = false
        if (AppState.bool(AppState.VIDEOS, true)) {
            // A video's size is given as it is stored; turned on its side, the two change places.
            fun videos(withTurn: Boolean) {
                val wanted = arrayOf(
                    MediaStore.Video.Media._ID, MediaStore.Video.Media.DATA, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DATE_TAKEN,
                    MediaStore.Video.Media.DATE_MODIFIED, MediaStore.Video.Media.WIDTH, MediaStore.Video.Media.HEIGHT,
                ) + (if (withTurn) arrayOf("orientation") else emptyArray())
                context.contentResolver.query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, wanted, where, what, null)?.use { c ->
                    while (c.moveToNext()) {
                        val path = c.getString(1) ?: continue
                        val taken = c.getLong(3).takeIf { it > 0 } ?: (c.getLong(4) * 1000)
                        list += Candidate(
                            Uri.withAppendedPath(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, c.getLong(0).toString()).toString(),
                            relativeDir(path), c.getString(2) ?: path.substringAfterLast('/'), localGuess(taken), c.getInt(5), c.getInt(6), if (withTurn) c.getInt(7) else 0, video = true,
                        )
                    }
                    videosSeen = true
                }
            }
            runCatching { videos(true) }.recoverCatching { videos(false) }.onFailure { Diag.index(context, "video scan failed: $it") }
        }
        list.sortByDescending { it.taken }
        Diag.index(context, "camera scan: $images images, ${list.size - images} videos in ${System.currentTimeMillis() - started} ms")
        return list
    }

    /** The directories [candidates] lie in, with how many each holds. */
    fun dirs(candidates: List<Candidate>): List<Pair<String, Int>> = candidates.groupingBy { it.dir }.eachCount().toList().sortedBy { it.first }

    /** [candidates] without the screenshots (when they are left out) and without the excluded directories. */
    fun filtered(candidates: List<Candidate>): List<Candidate> {
        val noScreenshots = AppState.bool(AppState.EXCLUDE_SCREENSHOTS, true)
        val excluded = AppState.list(AppState.EXCLUDED_DIRS, '|').toSet()
        return candidates.filter { !(noScreenshots && isScreenshotDir(it.dir)) && it.dir !in excluded }
    }

    /** Every image in the directory [tree] the system's picker gave, and in the directories below it, newest first. */
    fun tree(context: Context, tree: Uri): List<Candidate> {
        val started = System.currentTimeMillis()
        val list = ArrayList<Candidate>()
        val resolver = context.contentResolver
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val pending = ArrayDeque<Pair<String, String>>()
        val root = DocumentsContract.getTreeDocumentId(tree)
        pending += root to root.substringAfter(':')
        while (pending.isNotEmpty()) {
            val (id, dir) = pending.removeFirst()
            runCatching {
                resolver.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, id), columns, null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val child = c.getString(0) ?: continue
                        val name = c.getString(1).orEmpty()
                        val mime = c.getString(2).orEmpty()
                        when {
                            mime == DocumentsContract.Document.MIME_TYPE_DIR -> if (!name.startsWith(".")) pending += child to "$dir/$name"
                            mime.startsWith("image/") -> list += Candidate(DocumentsContract.buildDocumentUriUsingTree(tree, child).toString(), dir, name, localGuess(c.getLong(3)), 0, 0, 0)
                            mime.startsWith("video/") && AppState.bool(AppState.VIDEOS, true) ->
                                list += Candidate(DocumentsContract.buildDocumentUriUsingTree(tree, child).toString(), dir, name, localGuess(c.getLong(3)), 0, 0, 0, video = true)
                        }
                    }
                }
            }.onFailure { Diag.index(context, "directory scan failed in $dir: $it") }
        }
        list.sortByDescending { it.taken }
        Diag.index(context, "directory scan: ${list.size} images in ${System.currentTimeMillis() - started} ms")
        return list
    }

    // ------------------------------------------------------------------ the EXIF pass

    /** How far the EXIF pass is: photos read of photos to read; null while none runs. */
    var exifProgress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    private val exifStamp = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")

    @Volatile
    private var exifRunning = false

    /**
     * Reads from every photo not yet read its own time, size and rotation. The system's index
     * gives a photo's time in UTC, which this phone's clock would put on the wrong day for a photo
     * taken in another zone; the photo's own EXIF time is the clock of the place. Call off the
     * main thread; a second call while one runs returns at once.
     */
    fun exifPass(context: Context) {
        readExif(context)
        // Then where each was taken, from which the journeys are found.
        Places.pass(context)
        // Then, at leisure: where the faces are, and what else must stay in sight.
        Focus.pass(context)
        shiroikuma.hyakumanshunkan.widget.DiaryWidget.refreshAll(context)
        // Last, and for long: what the search finds the photos by.
        shiroikuma.hyakumanshunkan.seek.Seek.pass(context)
    }

    private fun readExif(context: Context) {
        if (exifRunning) return
        exifRunning = true
        try {
            // Photos first: what their own clocks say tells the videos taken beside them which zone they were taken in.
            val todo = Library.inexact().sortedBy { it.video }
            if (todo.isEmpty()) return
            // What earlier passes learnt is known too, so a video that comes later than its photos still finds them.
            val shifts = ArrayList(Library.zones(context))
            val learnt = ArrayList<Pair<Long, Long>>()
            val started = System.currentTimeMillis()
            var corrected = 0
            val batch = ArrayList<Library.Exif>()
            todo.forEachIndexed { i, photo ->
                var taken: Long? = null
                var width = 0
                var height = 0
                var rotation: Int? = null
                // A video has no EXIF data; its size and its turn are read from the film itself, its time stays the index's.
                if (photo.video) runCatching {
                    val film = android.media.MediaMetadataRetriever()
                    try {
                        film.setDataSource(context, Uri.parse(photo.uri))
                        width = film.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        height = film.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        rotation = film.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()
                    } finally {
                        runCatching { film.release() }
                    }
                }
                else runCatching {
                    context.contentResolver.openInputStream(Uri.parse(photo.uri))?.use { stream ->
                        val exif = ExifInterface(stream)
                        (exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME))?.let { text ->
                            runCatching { LocalDateTime.parse(text.trim().take(19), exifStamp).toEpochSecond(ZoneOffset.UTC) * 1000 }.getOrNull()?.let { if (it > 0) taken = it }
                        }
                        width = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
                        height = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
                        rotation = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)) {
                            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90
                            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
                            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270
                            ExifInterface.ORIENTATION_NORMAL, ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> 0
                            else -> null
                        }
                    }
                }
                val own = taken
                if (!photo.video && own != null) { shifts += photo.taken to (own - photo.taken); learnt += photo.taken to (own - photo.taken) }
                // A video has only the index's time, which is this phone's clock. The photo taken nearest to it — within
                // twelve hours, or else within three days, as on a journey — whose own clock differs by a zone's worth says
                // where it was taken: the video is moved by the same.
                if (photo.video) shifts.minByOrNull { kotlin.math.abs(it.first - photo.taken) }?.let { (at, shift) ->
                    val quarter = 900_000L
                    val zone = Math.round(shift.toDouble() / quarter) * quarter
                    if (kotlin.math.abs(at - photo.taken) <= 72 * 3_600_000L && zone != 0L) taken = photo.taken + zone
                }
                if (photo.width > 0 && photo.height > 0 && (width <= 0 || height <= 0)) { width = 0; height = 0 }
                if (taken != null && taken != photo.taken) corrected++
                batch += Library.Exif(photo.id, taken, width, height, rotation)
                if (batch.size >= 400 || i == todo.lastIndex) {
                    Library.storeExif(context, batch)
                    batch.clear()
                    Library.load(context)
                    exifProgress = (i + 1) to todo.size
                }
            }
            Library.storeZones(context, learnt)
            Diag.index(context, "exif pass: ${todo.size} photos, $corrected times corrected, ${System.currentTimeMillis() - started} ms")
        } finally {
            exifProgress = null
            exifRunning = false
        }
    }

    /** Takes out of the diary the photos of the system's index that are no longer in it. Returns how many went. */
    fun dropVanished(context: Context, camera: List<Candidate>): Int {
        if (camera.isEmpty()) return 0
        val present = camera.mapTo(HashSet()) { it.uri }
        val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI.toString()
        val videos = MediaStore.Video.Media.EXTERNAL_CONTENT_URI.toString()
        val gone = Library.photos.filter { (it.uri.startsWith(images) || (videosSeen && it.uri.startsWith(videos))) && it.uri !in present }.map { it.id }
        Library.remove(context, gone)
        if (gone.isNotEmpty()) Diag.index(context, "vanished: ${gone.size} photos taken out of the diary")
        return gone.size
    }
}
