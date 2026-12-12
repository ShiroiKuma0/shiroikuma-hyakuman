package shiroikuma.hyakuman.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import java.time.ZoneId
import shiroikuma.hyakuman.R
import shiroikuma.hyakuman.data.Book
import shiroikuma.hyakuman.data.Library
import shiroikuma.hyakuman.data.Photo
import shiroikuma.hyakuman.diary.Diary
import shiroikuma.hyakuman.diary.JourneyTitle
import shiroikuma.hyakuman.diary.Journeys
import shiroikuma.hyakuman.diary.Towns
import shiroikuma.hyakuman.diary.Wander

/** Where home is, for the journeys: Prague until it is set otherwise on the UI page. */
object Home {
    const val ZONE = "home_zone"
    const val LAT = "home_lat"
    const val LON = "home_lon"
    const val RADIUS = "home_radius"

    val zone: String get() = AppState.string(ZONE, "Europe/Prague")
    val lat: Double get() = AppState.string(LAT).toDoubleOrNull() ?: 50.0755
    val lon: Double get() = AppState.string(LON).toDoubleOrNull() ?: 14.4378
    val radius: Int get() = AppState.int(RADIUS, 50)

    /** Home's distance from UTC in minutes at noon of a day counted from 1970-01-01. */
    fun offset(zone: String): (Long) -> Int {
        val rules = runCatching { ZoneId.of(zone) }.getOrDefault(ZoneId.of("Europe/Prague")).rules
        return { day -> rules.getOffset(java.time.Instant.ofEpochSecond(day * 86_400L + 43_200L)).totalSeconds / 60 }
    }
}

/** Which of the books the diary makes by itself stand on the shelf: all, until one is taken off. */
object ShelfOff {
    const val KEY = "shelf_off"
    const val TODAY = "today"
    const val YEARS = "years"
    const val ANY = "any"
    const val COASTER = "coaster"
    const val KEPT = "kept"
    const val NOTES = "notes"
    const val JOURNEYS = "journeys"

    fun all(): Set<String> = AppState.list(KEY).toSet()
    fun set(key: String, off: Boolean) = AppState.set(KEY, (if (off) all() + key else all() - key).toList())

    /** The books taken off one by one — a sticky note's, a journey's — come back; the kinds switched off stay off. */
    fun putBack() = AppState.set(KEY, all().filter { it in setOf(TODAY, YEARS, ANY, COASTER, KEPT, NOTES, JOURNEYS) })
}

/** The name a journey was given, by its first day counted from 1970-01-01; empty where it was given none. */
fun journeyName(first: Long): String = AppState.string("journey_name_$first")

/** What the journeys are called by the places their photos were taken at. Found with the shelf, off the main thread. */
object JourneyNames {
    /** A journey from day [first] to day [last], and what its places call it — null where they say nothing. */
    class Found(val first: Long, val last: Long, val title: JourneyTitle.Title?)

    var found by mutableStateOf<List<Found>>(emptyList())

    @Volatile private var table: Towns? = null

    /** The towns of the world, read from the app's own table at the first call. Never on the main thread. */
    fun towns(context: android.content.Context): Towns =
        table ?: synchronized(this) { table ?: Towns.parse(context.assets.open("places.tsv").use { it.readBytes() }).also { table = it } }

    /** A title in words: the towns by their names in the language of [locale], the countries as that language calls them. */
    fun text(title: JourneyTitle.Title, locale: java.util.Locale): String {
        val towns = table ?: return ""
        val names = if (title.towns.isNotEmpty()) title.towns.map { towns.name(it, locale.language) } else title.countries.map { java.util.Locale("", it).getDisplayCountry(locale).ifEmpty { it } }
        return names.joinToString(" · ")
    }

    /** What its places call the journey that begins on day [first]; empty where they say nothing. */
    fun of(first: Long, locale: java.util.Locale): String = found.firstOrNull { it.first == first }?.title?.let { text(it, locale) }.orEmpty()

    /**
     * The title of one journey where the shelf has not found it — a book opened again after the
     * system put the app away, before the shelf was seen. Off the main thread.
     */
    fun ensure(context: android.content.Context, first: Long, last: Long, homeLat: Double, homeLon: Double, radius: Double) {
        if (found.any { it.first == first }) return
        val photos = Library.photos.filter { !it.hidden }.groupBy { Math.floorDiv(it.taken, Diary.DAY_MS) }
        val one = find(context, listOf(Journeys.Journey(first, last, 0)), photos, homeLat, homeLon, radius)
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { if (found.none { it.first == first }) found = found + one }
    }

    /** The journeys of [journeys] with their titles, from where the [photos] taken further than [radius] kilometres from home were taken. */
    fun find(context: android.content.Context, journeys: List<Journeys.Journey>, photos: Map<Long, List<Photo>>, homeLat: Double, homeLon: Double, radius: Double): List<Found> {
        val towns = runCatching { towns(context) }.getOrNull() ?: return journeys.map { Found(it.first, it.last, null) }
        val home = towns.nearest(homeLat, homeLon, JourneyTitle.COUNTRY_KM).let { if (it >= 0) towns.country(it) else "" }
        // Photos taken a few steps apart ask once: a place is looked up by its coordinates to a hundredth of a degree.
        val known = HashMap<Long, JourneyTitle.At?>()
        return journeys.map { journey ->
            val at = (journey.first..journey.last).flatMap { photos[it].orEmpty() }.mapNotNull { photo ->
                if (photo.lat.isNaN() || photo.lon.isNaN() || Journeys.km(photo.lat, photo.lon, homeLat, homeLon) <= radius) return@mapNotNull null
                val key = (Math.round(photo.lat * 100) shl 32) xor (Math.round(photo.lon * 100) and 0xFFFFFFFFL)
                known.getOrPut(key) { JourneyTitle.at(towns, 0L, photo.lat, photo.lon) }?.let { JourneyTitle.At(photo.taken, it.town, it.country) }
            }
            Found(journey.first, journey.last, JourneyTitle.of(at, home))
        }
    }
}

/** What a journey is called: the name it was given, otherwise what its places call it; empty where it goes by its dates. */
fun journeyTitle(first: Long, locale: java.util.Locale): String = journeyName(first).ifEmpty { JourneyNames.of(first, locale) }

/** A journey's title as part of a file's name; empty for another book and for a journey that goes by its dates. */
fun journeyFile(book: Book?, locale: java.util.Locale): String {
    val days = book?.takeIf { it.id < -199L }?.arg?.split('|')?.mapNotNull { it.toLongOrNull() } ?: return ""
    if (days.size != 2) return ""
    return journeyTitle(days[0], locale).replace(" · ", "-").replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "").trim().replace(Regex("\\s+"), "-")
}

/** Opens a book at the page of [day], counted from 1970-01-01. */
fun openAt(book: Long, day: Long?) {
    Nav.renew()
    Nav.bookPage = null
    Nav.bookDay = day
    Nav.bookId = book
    Nav.view = 0
    Nav.book = true
}

/** The page of [day] among [pages], or -1. */
fun indexOfDay(pages: List<shiroikuma.hyakuman.diary.DiaryPage>, day: Long, dayStart: Int): Int =
    pages.indexOfFirst { page -> page.shots.any { Diary.dayOf(it.taken, dayStart) == day } }

/** What the shelf shows beside the books made by hand. Reckoned off the main thread. */
class ShelfData(
    val count: Int,
    /** Where "On this day" opens, a photo of that day, and whether it is today's date in an earlier year. */
    val today: Long?, val todayPhoto: Photo?,
    val any: Long?, val anyPhoto: Photo?,
    val coaster: Photo?,
    /** A sticky note that is on photos: its number, how many, and the newest of them. */
    val notes: List<Triple<Int, Int, Photo>>,
    val journeys: List<Triple<Journeys.Journey, Int, Photo?>>,
    val kept: Photo?,
)

@Composable
fun rememberShelf(): ShelfData? {
    val revision = Library.revision
    val notes = Library.notes
    val kept = Library.kept
    val seed = Nav.sessionSeed
    val dayStart = AppState.int(AppState.DAY_START, 0)
    val zone = Home.zone
    val lat = Home.lat
    val lon = Home.lon
    val radius = Home.radius
    val date = LocalDate.now()
    val app = LocalContext.current.applicationContext
    val data by produceState<ShelfData?>(null, revision, notes, kept, seed, dayStart, zone, lat, lon, radius, date) {
        value = offMain {
            val photos = Library.photos.filter { !it.hidden }
            val byDay = photos.groupBy { Diary.dayOf(it.taken, dayStart) }
            fun of(day: Long?): Photo? = day?.let { byDay[it] }?.let { it[kotlin.random.Random(seed xor day).nextInt(it.size)] }
            val today = Wander.onThisDay(byDay.keys, date, seed)
            val any = Wander.anyDay(byDay.keys, seed)
            val marked = HashMap<Int, ArrayList<Photo>>()
            photos.forEach { photo -> notes[photo.id]?.forEach { marked.getOrPut(it) { ArrayList() } += photo } }
            val spots = photos.map { Journeys.Spot(Math.floorDiv(it.taken, Diary.DAY_MS), it.lat.takeIf { v -> !v.isNaN() }, it.lon.takeIf { v -> !v.isNaN() }, it.offset.takeIf { v -> v != Photo.NO_OFFSET }) }
            val whole = photos.groupBy { Math.floorDiv(it.taken, Diary.DAY_MS) }
            val away = Journeys.find(spots, lat, lon, radius.toDouble(), Home.offset(zone))
            JourneyNames.found = JourneyNames.find(app, away, whole, lat, lon, radius.toDouble())
            val journeys = away.asReversed().map { journey ->
                val own = (journey.first..journey.last).flatMap { whole[it].orEmpty() }
                Triple(journey, own.size, own.getOrNull(own.size / 2))
            }
            ShelfData(
                photos.size, today, of(today), any, of(any), photos.getOrNull(if (photos.isEmpty()) 0 else kotlin.random.Random(seed xor 0x51).nextInt(photos.size)),
                marked.entries.sortedBy { it.key }.map { Triple(it.key, it.value.size, it.value.last()) }, journeys,
                kept.lastOrNull()?.photos?.firstNotNullOfOrNull { Library.photo(it) },
            )
        }
    }
    return data
}

/** A book as it is called: the name it was given, or what the diary calls the ones it made. */
@Composable
fun bookTitle(book: Book): String = when {
    book.id == 0L -> stringResource(R.string.book_all)
    book.id == Book.OnThisDay.id -> stringResource(R.string.book_years)
    book.id == Book.Coaster.id -> stringResource(R.string.book_coaster)
    book.id == Book.KeptPages.id -> stringResource(R.string.book_kept)
    book.id in -199L..-100L -> noteLabel(book.arg.toIntOrNull() ?: 0)
    book.id < 0L -> book.arg.split('|').mapNotNull { it.toLongOrNull() }.let { if (it.size == 2) journeyTitle(it[0], appLocale()).ifEmpty { Captions.span(it[0], it[1], appLocale()) } else "" }
    else -> book.name
}

/** The dates of a journey's book, to stand below its title; empty for another book and where the dates are the title already. */
@Composable
fun bookDates(book: Book): String {
    val days = book.takeIf { it.id < -199L }?.arg?.split('|')?.mapNotNull { it.toLongOrNull() } ?: return ""
    return if (days.size == 2 && journeyTitle(days[0], appLocale()).isNotEmpty()) Captions.span(days[0], days[1], appLocale()) else ""
}

/** The remembered pages of every book as the pages of one, by the day each belongs to. */
fun keptPages(settings: BookSettings): List<shiroikuma.hyakuman.diary.DiaryPage> {
    val pages = ArrayList<shiroikuma.hyakuman.diary.DiaryPage>()
    Library.kept.groupBy { it.book to it.period }.forEach { (where, list) ->
        val period = shiroikuma.hyakuman.diary.Period.entries.getOrNull(where.second) ?: return@forEach
        val base = Diary.pages(Library.photosOf(Library.book(where.first)).map { it.shot() }, period, settings.dayStart, settings.newestFirst, settings.maxPhotos, 0L).associateBy { it.key }
        list.forEach { kept ->
            val page = base[kept.page] ?: return@forEach
            val picks = shiroikuma.hyakuman.diary.BookRule.keptPicks(kept.photos, kept.aspects) { Library.photo(it)?.shot() }
            // A key of its own, below every day's: the page is no day's page here, and one day may have several.
            if (picks.isNotEmpty()) pages += shiroikuma.hyakuman.diary.DiaryPage(-1000L - kept.id, page.start, page.shots, picks, kept.heading, kept.seed, plain = kept.style == 0)
        }
    }
    return if (settings.newestFirst) pages.sortedByDescending { it.start } else pages.sortedBy { it.start }
}
