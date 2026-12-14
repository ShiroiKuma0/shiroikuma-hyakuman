package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import shiroikuma.hyakumanshunkan.sk.SkUi

/**
 * What the app remembers across closing, apart from the diary's index: how the book is read and
 * how photos are found. One preferences file ("shiroikuma_hyakumanshunkan"), mirrored into Compose
 * state; it travels in Export / Import as a whole.
 */
object AppState {
    /** What a page holds: 0 a day, 1 a week, 2 no period. */
    const val PERIOD = "period"

    /** 0 newest first, 1 oldest first. */
    const val ORDER = "order"
    const val MAX_PHOTOS = "max_photos"

    /** The hour a day begins at. */
    const val DAY_START = "day_start"
    const val PAGE_CURL = "page_curl"
    const val PAGE_SOUND = "page_sound"
    const val SCAN_ON_START = "scan_on_start"
    const val EXCLUDE_SCREENSHOTS = "exclude_screenshots"

    /** Directories whose photos are not offered, separated by "|". */
    const val EXCLUDED_DIRS = "excluded_dirs"

    /** The permission to read photos was asked for at the first start. */
    const val PERMISSION_ASKED = "permission_asked"

    /** The permission to read where photos were taken was asked for at a start. */
    const val PLACES_ASKED = "places_asked"

    /** How long a page takes to fall over, in milliseconds. */
    const val CURL_MILLIS = "curl_millis"

    /** The photo on the cover of the book "All", by its id; unset, it is the newest one. */
    const val COVER = "cover_all"

    /** The directory under the phone's pictures that saved pages go to. */
    const val SAVE_DIR = "save_dir"

    /** The gestures were shown once. */
    const val GUIDE_SEEN = "guide_seen"

    /** Videos are found and taken in beside the photos. */
    const val VIDEOS = "videos"

    /** How long the slideshow rests on a page, in seconds. */
    const val SLIDE_SECONDS = "slide_seconds"

    /** The point that stays in sight is looked for in every photo: faces first, else what stands out. */
    const val FACES = "faces"

    private var prefs: SharedPreferences? = null
    private val values = mutableStateMapOf<String, Any>()

    fun init(context: Context) {
        if (prefs != null) return
        SkUi.carryOver(context)
        val p = context.applicationContext.getSharedPreferences(SkUi.APP_PREFS, Context.MODE_PRIVATE)
        prefs = p
        p.all.forEach { (k, v) -> if (v != null) values[k] = v }
    }

    fun bool(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default
    fun int(key: String, default: Int): Int = values[key] as? Int ?: default
    fun string(key: String, default: String = ""): String = values[key] as? String ?: default
    fun list(key: String, separator: Char = ','): List<String> = string(key).split(separator).filter { it.isNotBlank() }

    fun set(key: String, value: Boolean) { values[key] = value; prefs?.edit()?.putBoolean(key, value)?.apply() }
    fun set(key: String, value: Int) { values[key] = value; prefs?.edit()?.putInt(key, value)?.apply() }
    fun set(key: String, value: String) { values[key] = value; prefs?.edit()?.putString(key, value)?.apply() }
    fun set(key: String, value: List<String>, separator: Char = ',') = set(key, value.joinToString(separator.toString()))

    fun remove(key: String) { values.remove(key); prefs?.edit()?.remove(key)?.apply() }
}
