package shiroikuma.hyakumanshunkan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.LastPage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diary.Diary
import shiroikuma.hyakumanshunkan.diary.Journeys
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.ToggleRow
import shiroikuma.hyakumanshunkan.sk.noteSp

/**
 * The runs of photos that were put into a journey by hand: what the photos' places and clocks do
 * not say. A run is told by the times of its two ends, the journey it was meant for — "j" and the
 * first day of one the diary found, or "h" and the number of one made by hand — and whether only
 * the photos that were in no journey were meant. Kept in the preferences, so that it travels in
 * Export / Import.
 */
object ByHand {
    const val KEY = "journeys_by_hand"

    class Run(val from: Long, val to: Long, val into: String, val free: Boolean,
        /** The photos of the run are taken out of the journey, not put into it. */
        val out: Boolean = false)

    fun runs(): List<Run> = AppState.list(KEY).mapNotNull { one ->
        val parts = one.split('|')
        val from = parts.getOrNull(0)?.toLongOrNull()
        val to = parts.getOrNull(1)?.toLongOrNull()
        if (parts.size in 4..5 && from != null && to != null) Run(from, to, parts[2], parts[3] == "1", parts.getOrNull(4) == "1") else null
    }

    private fun set(runs: List<Run>) = AppState.set(KEY, runs.map { "${it.from}|${it.to}|${it.into}|${if (it.free) 1 else 0}|${if (it.out) 1 else 0}" })
    fun add(from: Long, to: Long, into: String, free: Boolean, out: Boolean = false) = set(runs() + Run(from, to, into, free, out))
    fun drop(into: String) = set(runs().filter { it.into != into })

    /** Nothing is in a journey by hand any more, and the journeys made by hand are gone. */
    fun forget() {
        Trips.numbers().forEach { AppState.remove("hand_name_$it") }
        AppState.remove(Trips.KEY)
        AppState.remove(KEY)
    }
}

/** The journeys made by hand, and what was put into every journey by hand. Reckoned with the shelf, off the main thread. */
object Trips {
    const val KEY = "hand_trips"

    /** A journey made by hand: its number, how many photos it holds, the days of its first and its last, and a photo for its cover. */
    class Hand(val n: Int, val count: Int, val first: Long, val last: Long, val cover: Photo?)

    var hands by mutableStateOf<List<Hand>>(emptyList())

    /** Every photo that is in a journey: one the diary found or one made by hand. */
    var inside by mutableStateOf<Set<Long>>(emptySet())

    /** What a journey's book is called in [ByHand]; null for another book. */
    fun key(book: shiroikuma.hyakumanshunkan.data.Book): String? =
        if (book.kind == shiroikuma.hyakumanshunkan.data.Book.HAND) "h${book.arg}" else journeyDays(book)?.let { "j${it.first}" }

    /** Counts on whenever what was put into journeys changes, so that an open book is read anew. */
    var revision by mutableStateOf(0)

    fun numbers(): List<Int> = AppState.list(KEY).mapNotNull { it.toIntOrNull() }
    fun name(n: Int): String = AppState.string("hand_name_$n")
    fun dates(n: Int, locale: java.util.Locale): String = hands.firstOrNull { it.n == n }?.let { Captions.span(it.first, it.last, locale) }.orEmpty()

    /** What a journey made by hand is called: the name it was given, otherwise its dates. */
    fun title(n: Int, locale: java.util.Locale): String = name(n).ifEmpty { dates(n, locale) }

    /** A new journey made by hand; its number. */
    fun create(name: String): Int {
        val n = (numbers().maxOrNull() ?: 0) + 1
        AppState.set(KEY, (numbers() + n).map { it.toString() })
        if (name.isNotBlank()) AppState.set("hand_name_$n", name.trim())
        return n
    }

    /** The journey made by hand is no more; its photos stay in the diary. */
    fun delete(n: Int) {
        AppState.set(KEY, (numbers() - n).map { it.toString() })
        AppState.remove("hand_name_$n")
        ByHand.drop("h$n")
    }

    /**
     * Says from when to when each journey of [away] — the ones the diary found — lasted, and puts
     * every run of [ByHand] into its journey or takes it out of it, in the order they were made.
     * [photos] are the diary's, oldest first. Sets what [Library] needs to tell a journey's
     * photos, and returns the journeys made by hand that hold photos, newest first.
     */
    fun reckon(photos: List<Photo>, away: List<Journeys.Journey>): List<Hand> {
        val Book = shiroikuma.hyakumanshunkan.data.Book
        // A journey whose times are not known — found by an early reckoning — holds its days.
        val times = away.associate { Book.ofJourney(it.first, it.last).id to (if (it.to > 0L) it.from..it.to else it.first * Diary.DAY_MS until (it.last + 1) * Diary.DAY_MS) }
        val found = times.mapValues { (_, range) -> photos.filter { it.taken in range }.mapTo(HashSet()) { it.id } }
        val books = HashMap<Long, HashSet<Long>>()
        val outs = HashMap<Long, HashSet<Long>>()
        // In a journey as things stand: what is not, is what "only the photos in no journey" meant.
        val taken = found.values.flatMapTo(HashSet()) { it }
        val made = numbers().toSet()
        ByHand.runs().forEach { run ->
            val book = when {
                run.into.startsWith("j") -> run.into.drop(1).toLongOrNull()?.let { first -> away.firstOrNull { it.first == first } }?.let { Book.ofJourney(it.first, it.last).id }
                else -> run.into.drop(1).toIntOrNull()?.takeIf { it in made }?.let { Book.ofHand(it).id }
            } ?: return@forEach
            val into = books.getOrPut(book) { HashSet() }
            val out = outs.getOrPut(book) { HashSet() }
            photos.forEach { photo ->
                if (photo.taken !in run.from..run.to) return@forEach
                if (run.out) {
                    if (photo.id in into || found[book]?.contains(photo.id) == true) { into -= photo.id; out += photo.id; taken -= photo.id }
                } else if (!run.free || photo.id !in taken) { into += photo.id; out -= photo.id; taken += photo.id }
            }
        }
        // What a journey of the diary's holds anyway need not be put into it, and what it does not hold need not be taken out.
        val hands = made.mapNotNull { n ->
            val own = photos.filter { it.id in books[Book.ofHand(n).id].orEmpty() }
            if (own.isEmpty()) null else Hand(n, own.size, Math.floorDiv(own.first().taken, Diary.DAY_MS), Math.floorDiv(own.last().taken, Diary.DAY_MS), own[own.size / 2])
        }.sortedByDescending { it.first }
        val same = Library.byHand == books && Library.outOf == outs && Library.journeyTimes == times
        Library.byHand = books
        Library.outOf = outs
        Library.journeyTimes = times
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { this.hands = hands; inside = taken; if (!same) revision++ }
        return hands
    }
}

/** What the stream of photos is at, kept while a photo of it is looked at: which years lie open, the two ends that were marked, and how far it was scrolled. */
object Stream {
    const val START = 1
    const val END = 2

    /** Only the photos that are in no journey. */
    var free by mutableStateOf(true)
    var open by mutableStateOf<Set<Int>>(emptySet())

    /** Which end the next tap on a photo marks; 0 while a tap shows the photo. */
    var marking by mutableStateOf(0)
    var start by mutableStateOf<Long?>(null)
    var end by mutableStateOf<Long?>(null)
    val grid = LazyGridState()
}

private sealed class Tile(val key: String) {
    class Year(val year: Int, val count: Int, val open: Boolean) : Tile("y$year")
    class Month(val taken: Long, val count: Int) : Tile("m" + Diary.monthOf(Math.floorDiv(taken, Diary.DAY_MS)))
    class Shot(val photo: Photo, val day: Long) : Tile("p${photo.id}")
}

/**
 * Every photo of the diary as small squares, newest first, under its year — shut until it is
 * tapped — and its month. Two photos are marked as the ends of a run, in either order, and the
 * photos between them are put into a journey, or made a journey of their own.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoStream() {
    val locale = appLocale()
    val made = rememberShelf()
    val journeys = remember(made) { made?.journeys?.map { it.first }.orEmpty() }
    val revision = Library.revision
    val free = Stream.free
    val open = Stream.open
    val inside = Trips.inside
    val tiles by produceState<List<Tile>?>(null, revision, free, open, inside, made == null) {
        if (made == null) return@produceState
        value = offMain {
            val shown = Library.photos.asReversed().filter { !it.hidden }.map { it to Math.floorDiv(it.taken, Diary.DAY_MS) }.filter { !free || it.first.id !in inside }
            val out = ArrayList<Tile>()
            shown.groupBy { java.time.LocalDate.ofEpochDay(it.second).year }.forEach { (year, ofYear) ->
                out += Tile.Year(year, ofYear.size, year in open)
                if (year in open) ofYear.groupBy { Diary.monthOf(it.second) }.forEach { (_, ofMonth) ->
                    out += Tile.Month(ofMonth.first().first.taken, ofMonth.size)
                    ofMonth.forEach { out += Tile.Shot(it.first, it.second) }
                }
            }
            out
        }
    }
    // The run that is marked: the photos taken from the one's time to the other's, whichever comes first — of those that are shown.
    val from = Stream.start?.let { Library.photo(it) }
    val to = Stream.end?.let { Library.photo(it) }
    val run = if (from != null && to != null) minOf(from.taken, to.taken)..maxOf(from.taken, to.taken) else null
    val days = run?.let { Math.floorDiv(it.first, Diary.DAY_MS)..Math.floorDiv(it.last, Diary.DAY_MS) }
    var adding by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 12.dp).padding(bottom = 8.dp)) {
            ToggleRow(stringResource(R.string.stream_free), free, level = 0, icon = Icons.Rounded.FilterAlt) { Stream.free = it }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SkPill(stringResource(R.string.stream_start), main = Stream.marking == Stream.START, icon = Icons.Rounded.FirstPage, iconTint = SkUi.color(SkRole.ICON_VIEW)) {
                    Stream.marking = if (Stream.marking == Stream.START) 0 else Stream.START
                }
                SkPill(stringResource(R.string.stream_end), main = Stream.marking == Stream.END, icon = Icons.Rounded.LastPage, iconTint = SkUi.color(SkRole.ICON_VIEW)) {
                    Stream.marking = if (Stream.marking == Stream.END) 0 else Stream.END
                }
                SkPill(stringResource(R.string.stream_add), opens = true, enabled = run != null, icon = Icons.Rounded.Flight, iconTint = SkUi.color(SkRole.ICON_SHARE)) { adding = true }
                // Both ends are forgotten, and a tap shows a photo again.
                SkPill(stringResource(R.string.stream_unmark), enabled = Stream.start != null || Stream.end != null || Stream.marking != 0, icon = Icons.Rounded.Deselect, iconTint = SkUi.color(SkRole.ICON_BLOCK)) {
                    Stream.start = null; Stream.end = null; Stream.marking = 0
                }
            }
            Text(
                if (days != null) stringResource(R.string.stream_marked, Captions.span(days.first, days.last, locale)) else stringResource(R.string.stream_hint),
                color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 6.dp),
            )
        }
        val list = tiles ?: return@Column
        if (list.isEmpty()) {
            Text(stringResource(R.string.stream_none), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.padding(24.dp))
            return@Column
        }
        PinchGrid(Stream.grid, Gallery.STREAM_CELL, 58, list.size, label = { i ->
            when (val tile = list.getOrNull(i)) { is Tile.Month -> tile.taken; is Tile.Shot -> tile.photo.taken; is Tile.Year -> java.time.LocalDate.of(tile.year, 12, 1).toEpochDay() * Diary.DAY_MS; else -> null }?.let { Captions.monthYear(it, locale) }
        }) { columns, px, side ->
        LazyVerticalGrid(GridCells.Fixed(columns), Modifier.fillMaxSize(), state = Stream.grid) {
            items(list, key = { it.key }, span = { if (it is Tile.Shot) GridItemSpan(1) else GridItemSpan(maxLineSpan) }, contentType = { it::class }) { tile ->
                when (tile) {
                    is Tile.Year -> Row(
                        Modifier.fillMaxWidth().clickable { Stream.open = if (tile.open) Stream.open - tile.year else Stream.open + tile.year }.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (tile.open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = SkUi.color(SkRole.ICON_BUTTON), modifier = Modifier.size(26.dp))
                        Text(tile.year.toString(), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 6).sp, fontWeight = FontWeight.Black, fontFamily = pageFont(),
                            modifier = Modifier.padding(start = 6.dp).weight(1f))
                        Text(stringResource(R.string.book_count, tile.count), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                    }
                    is Tile.Month -> Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Captions.monthName(tile.taken, locale), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight.Bold, fontFamily = pageFont(),
                            modifier = Modifier.weight(1f))
                        Text(stringResource(R.string.book_count, tile.count), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                    }
                    is Tile.Shot -> {
                        val id = tile.photo.id
                        val end = id == Stream.start || id == Stream.end
                        val marked = run != null && tile.photo.taken in run
                        Box(
                            Modifier.aspectRatio(1f).padding(1.dp)
                                .then(if (end) Modifier.border(4.dp, SkUi.color(SkRole.MARK_ON)) else if (marked) Modifier.border(2.dp, SkUi.color(SkRole.SELECT_ON)).padding(1.dp) else Modifier)
                                .clickable {
                                    // While an end is being marked, every tap marks it anew; otherwise a tap shows the photo.
                                    when (Stream.marking) { Stream.START -> Stream.start = id; Stream.END -> Stream.end = id; else -> Nav.viewer = id }
                                },
                        ) {
                            PhotoImage(tile.photo, px, Modifier.fillMaxSize().then(if (marked && !end) Modifier.padding(3.dp) else Modifier))
                            if (tile.photo.video) PlayMark(Modifier.align(Alignment.Center), side * 0.34f)
                        }
                    }
                }
            }
        }
        }
    }
    if (adding && run != null && days != null) {
        val context = androidx.compose.ui.platform.LocalContext.current
        var name by remember { mutableStateOf("") }
        // The marked photos are put into the journey: those that are shown, so with "Only photos in no journey" none that another journey has.
        fun add(into: String, called: String) {
            ByHand.add(run.first, run.last, into, free)
            Stream.start = null; Stream.end = null; Stream.marking = 0
            adding = false
            SkToast.show(context.getString(R.string.stream_added, called))
        }
        SkDialog(onDismiss = { adding = false }, title = stringResource(R.string.stream_add), icon = Icons.Rounded.Flight, iconTint = SkUi.color(SkRole.ICON_SHARE), wide = true,
            buttons = { SkPill(stringResource(R.string.sk_cancel)) { adding = false } }) {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val span = Captions.span(days.first, days.last, locale)
                Text(span, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
                SkTextField(name, { name = it }, singleLine = true, hint = stringResource(R.string.book_name_hint))
                SkPill(stringResource(R.string.stream_new), main = true, fillWidth = true, icon = Icons.Rounded.AddCircleOutline, iconTint = SkUi.color(SkRole.ICON_CALL)) {
                    add("h" + Trips.create(name), name.trim().ifEmpty { span })
                }
                // The journeys — the diary's and those made by hand — the nearest to the marked photos first.
                class Into(val key: String, val first: Long, val last: Long, val title: String)
                val all = journeys.map { Into("j${it.first}", it.first, it.last, journeyTitle(it.first, locale)) } + Trips.hands.map { Into("h${it.n}", it.first, it.last, Trips.name(it.n)) }
                fun far(one: Into) = maxOf(one.first - days.last, days.first - one.last, 0L)
                all.sortedWith(compareBy<Into> { far(it) }.thenByDescending { it.first }).take(60).forEach { one ->
                    val dates = Captions.span(one.first, one.last, locale)
                    SkPill(if (one.title.isEmpty()) dates else "${one.title} · $dates", fillWidth = true, icon = Icons.Rounded.Flight, iconTint = SkUi.color(SkRole.ICON_SHARE)) {
                        add(one.key, one.title.ifEmpty { dates })
                    }
                }
            }
        }
    }
}
