package shiroikuma.hyakuman.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import shiroikuma.hyakuman.R
import shiroikuma.hyakuman.data.Library
import shiroikuma.hyakuman.diary.Diary
import shiroikuma.hyakuman.diary.DiaryPage
import shiroikuma.hyakuman.diary.Period
import shiroikuma.hyakuman.layout.PageLayouter
import shiroikuma.hyakuman.sk.SkFont
import shiroikuma.hyakuman.sk.SkFonts
import shiroikuma.hyakuman.sk.SkRole
import shiroikuma.hyakuman.sk.SkSize
import shiroikuma.hyakuman.sk.SkUi

/**
 * A page drawn once more as a picture, large, from the original photos: the same layout the
 * screen shows — it is `seed + photos + page shape` — with the photos read finer.
 */
object PageRenderer {
    /** The longer side of a saved page, in pixels. */
    private const val LONG = 4000

    private fun weighted(base: Typeface?, weight: Int): Typeface =
        if (Build.VERSION.SDK_INT >= 28) Typeface.create(base ?: Typeface.SERIF, weight, false) else Typeface.create(base ?: Typeface.SERIF, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)

    /** Draws [page] as the screen last showed it; null when it was never shown. Call off the main thread. */
    fun render(context: Context, page: DiaryPage, long: Int = LONG): Bitmap? {
        val whole = Nav.pageSize ?: return null
        // A page that was never on the screen (in a PDF of a whole month) gets the room it would have had there.
        val box = Nav.pageBox[page.key] ?: run {
            val metrics = context.resources.displayMetrics
            val gapPx = SkUi.dp(SkSize.PAGE_GAP).value * metrics.density
            val headingPx = if (page.heading) SkUi.size(SkSize.PAGE_MONTH_SIZE) * 1.05f * metrics.density * context.resources.configuration.fontScale else 0f
            androidx.compose.ui.unit.IntSize((whole.width - gapPx).roundToInt(), (whole.height - headingPx - gapPx).roundToInt())
        }
        if (whole.width <= 0 || whole.height <= 0 || box.width <= 0 || box.height <= 0) return null
        val k = long.toFloat() / max(whole.width, whole.height)
        val width = (whole.width * k).roundToInt()
        val height = (whole.height * k).roundToInt()
        val dp = context.resources.displayMetrics.density * k
        val sp = dp * context.resources.configuration.fontScale
        val locale = context.resources.configuration.locales[0]
        val font = SkFonts.typeface(context, SkUi.font(SkFont.PAGE))
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(SkUi.argb(SkRole.PAGE_GROUND))
        val gap = SkUi.dp(SkSize.PAGE_GAP).value * dp
        val boxW = box.width * k
        val boxH = box.height * k
        val boxLeft = gap / 2
        val boxTop = height - gap / 2 - boxH
        val text = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
        fun write(s: String, x: Float, top: Float, lineHeight: Float, size: Float, role: SkRole, weight: Int, face: Typeface? = font): Float {
            text.textSize = size
            text.typeface = weighted(face, weight)
            text.color = SkUi.argb(role)
            val metrics = text.fontMetrics
            canvas.drawText(s, x, top + (lineHeight - (metrics.descent - metrics.ascent)) / 2 - metrics.ascent, text)
            return text.measureText(s)
        }

        // The month heading, as MonthHeading draws it.
        if (page.heading && page.picks.isNotEmpty() && boxTop > gap) {
            val taken = page.picks.first().taken
            val size = SkUi.size(SkSize.PAGE_MONTH_SIZE) * sp
            val headingHeight = boxTop - gap / 2
            val numberHeight = size * 1.05f
            val numberWidth = write(Captions.monthNumber(taken), 12 * dp, (headingHeight - numberHeight) / 2, numberHeight, size, SkRole.PAGE_MONTH_NUMBER, 900)
            val x = 12 * dp + numberWidth + 8 * dp
            val top = (headingHeight - size * 0.83f) / 2
            write(Captions.monthName(taken, locale), x, top, size * 0.55f, size * 0.5f, SkRole.PAGE_MONTH_NAME, 700)
            write(Captions.year(taken, locale), x, top + size * 0.55f, size * 0.28f, size * 0.24f, SkRole.PAGE_YEAR, 400)
        }

        val shape = ((box.width.toFloat() / box.height) * 100).roundToInt() / 100f
        val layout = PageLayouter.layout(page.picks.map { it.aspect }, shape, page.seed, page.caption)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        page.picks.forEachIndexed { i, shot ->
            val photo = Library.photo(shot.id) ?: return@forEachIndexed
            val c = layout.photos[i]
            val cell = RectF(boxLeft + c.x * boxW + gap / 2, boxTop + c.y * boxH + gap / 2, boxLeft + (c.x + c.w) * boxW - gap / 2, boxTop + (c.y + c.h) * boxH - gap / 2)
            if (cell.width() <= 0 || cell.height() <= 0) return@forEachIndexed
            val picture = Thumbs.read(context, photo.uri, photo.rotation, min(4096, max(cell.width(), cell.height()).roundToInt()), photo.turn) ?: return@forEachIndexed
            // Cropped into the cell about the photo's point of sight, as the screen does it.
            val scale = max(cell.width() / picture.width, cell.height() / picture.height)
            val srcW = cell.width() / scale
            val srcH = cell.height() / scale
            val left = (picture.width - srcW) * photo.focusX
            val top = (picture.height - srcH) * photo.focusY
            canvas.drawBitmap(picture, Rect(left.roundToInt(), top.roundToInt(), (left + srcW).roundToInt(), (top + srcH).roundToInt()), cell, paint)
            picture.recycle()
            if (photo.video) {
                // The play mark: a ring and a triangle in the middle of the still.
                val r = 23 * dp
                val mark = Paint(Paint.ANTI_ALIAS_FLAG)
                mark.color = SkUi.argb(SkRole.SELECT_GROUND); mark.alpha = 140
                canvas.drawCircle(cell.centerX(), cell.centerY(), r, mark)
                mark.color = SkUi.argb(SkRole.PAGE_PLAY); mark.alpha = 255; mark.style = Paint.Style.STROKE; mark.strokeWidth = r * 0.14f
                canvas.drawCircle(cell.centerX(), cell.centerY(), r * 0.86f, mark)
                mark.style = Paint.Style.FILL
                canvas.drawPath(android.graphics.Path().apply {
                    moveTo(cell.centerX() - r * 0.28f, cell.centerY() - r * 0.44f); lineTo(cell.centerX() + r * 0.46f, cell.centerY()); lineTo(cell.centerX() - r * 0.28f, cell.centerY() + r * 0.44f); close()
                }, mark)
            }
        }

        // The caption, as CaptionText draws it.
        val c = layout.caption
        val cell = RectF(boxLeft + c.x * boxW + gap / 2, boxTop + c.y * boxH + gap / 2, boxLeft + (c.x + c.w) * boxW - gap / 2, boxTop + (c.y + c.h) * boxH - gap / 2)
        val period = BookSettings.current().period
        val note = Library.dayNotes[period.ordinal to page.key].orEmpty().replace('\n', ' ')
        val scale = min(cell.width() / (210 * dp), cell.height() / ((if (note.isEmpty()) 132 else 170) * dp)).coerceIn(0.4f, if (page.plain) 1f else 2.6f)
        val date = SkUi.size(SkSize.PAGE_DATE_SIZE) * scale * sp
        val first = page.shots.first().taken
        val last = page.shots.last().taken
        val counted = page.picks.size < page.shots.size
        // The page's note on two lines at most, as the page shows it; what does not fit ends in "…".
        val noteLines = ArrayList<String>()
        if (note.isNotEmpty()) {
            text.textSize = date * 0.52f
            text.typeface = weighted(font, 400)
            val room = cell.width() - 20 * scale * dp
            val first = text.breakText(note, true, room, null).coerceAtLeast(1)
            noteLines += note.substring(0, first).trimEnd()
            val rest = note.substring(first).trimStart()
            if (rest.isNotEmpty()) {
                val second = text.breakText(rest, true, room, null)
                noteLines += if (second < rest.length) rest.substring(0, (second - 1).coerceAtLeast(0)).trimEnd() + "…" else rest
            }
        }
        val single = if (period != Period.DAY) null else page.picks.singleOrNull()?.taken?.let { Captions.time(it) } ?: Captions.times(first, last)
        val headHeight = if (period == Period.DAY) date * (if (single != null) 2.3f else 1.95f) else date * 1.2f
        val total = headHeight + (if (period != Period.WEEK && single == null) date * 0.8f else 0f) + (if (counted) date * 0.64f else 0f) + noteLines.size * date * 0.62f
        val x = cell.left + 10 * scale * dp
        var y = cell.top + (cell.height() - total) / 2
        canvas.save()
        canvas.clipRect(cell)
        if (period == Period.DAY) {
            val w = write(Captions.dayNumber(page.start), x, y, headHeight, date * 1.9f, SkRole.PAGE_DATE, 900)
            val beside = x + w + 8 * scale * dp
            val top = y + (headHeight - date * (if (single != null) 2.24f else 1.44f)) / 2
            if (single != null) write(single, beside, top + date * 1.44f, date * 0.8f, date * 0.72f, SkRole.PAGE_TIME, 400)
            write(Captions.weekday(page.start, locale), beside, top, date * 0.8f, date * 0.72f, SkRole.PAGE_WEEKDAY, 700)
            write(Captions.monthYear(page.start, locale), beside, top + date * 0.8f, date * 0.64f, date * 0.56f, SkRole.PAGE_WEEKDAY, 400)
        } else {
            val words = when {
                period == Period.WEEK -> Captions.date(page.start, locale) + " – " + Captions.date(page.start + 6 * Diary.DAY_MS, locale)
                Captions.date(first, locale) == Captions.date(last, locale) -> Captions.date(first, locale)
                else -> Captions.date(first, locale) + " – " + Captions.date(last, locale)
            }
            write(words, x, y, headHeight, date * 1.1f, SkRole.PAGE_DATE, 700)
        }
        y += headHeight
        if (period != Period.WEEK && single == null) { write(Captions.times(first, last), x, y, date * 0.8f, date * 0.72f, SkRole.PAGE_TIME, 400); y += date * 0.8f }
        if (counted) { write(context.getString(R.string.page_shown_of, page.picks.size, page.shots.size), x, y, date * 0.64f, date * 0.48f, SkRole.PAGE_COUNT, 400, Typeface.DEFAULT); y += date * 0.64f }
        noteLines.forEach { line -> write(line, x, y, date * 0.62f, date * 0.52f, SkRole.PAGE_NOTE, 400); y += date * 0.62f }
        canvas.restore()
        return bitmap
    }

    private fun name(page: DiaryPage): String =
        "hyakuman_" + Captions.at(page.start).toLocalDate() + "_" + SimpleDateFormat("HH-mm-ss", Locale.ROOT).format(Date()) + ".jpg"

    /** The directory under the phone's pictures that saved pages go to. */
    fun directory(): String = AppState.string(AppState.SAVE_DIR).replace('\\', '/').split('/').filter { it.isNotBlank() && it != "." && it != ".." }.joinToString("/").ifEmpty { "百万瞬間" }

    /** Saves [bitmap] among the phone's pictures. Returns where, as it is shown; null when it could not be saved. */
    fun save(context: Context, bitmap: Bitmap, page: DiaryPage): String? {
        if (Build.VERSION.SDK_INT < 29) return null
        val where = "Pictures/" + directory()
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name(page))
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, where)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        val written = runCatching { resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.JPEG, 93, it) } == true }.getOrDefault(false)
        if (!written) { runCatching { resolver.delete(uri, null, null) }; return null }
        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
        return where
    }

    /** Writes [bitmap] where another app may read it once, and returns its address. Older ones are cleared away. */
    fun forSharing(context: Context, bitmap: Bitmap, page: DiaryPage): Uri {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, name(page))
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 93, it) }
        return FileProvider.getUriForFile(context, context.packageName + ".files", file)
    }
}
