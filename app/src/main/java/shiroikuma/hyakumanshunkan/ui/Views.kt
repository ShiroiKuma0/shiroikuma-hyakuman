package shiroikuma.hyakumanshunkan.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.diary.Diary
import shiroikuma.hyakumanshunkan.diary.Wander
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.skFold
import shiroikuma.hyakumanshunkan.sk.skIconFrame

// The views over the diary: the timeline, the calendar, the years side by side and the search of
// the notes. Opened from the shelf they look at the whole diary and open it at a day; opened from
// a book they look at that book and turn it to the day.

/** What a view knows of the days: how many photos each holds, which sticky notes are on them, and a photo of each. */
private class Days(val count: Map<Long, Int>, val notes: Map<Long, Set<Int>>, val photo: Map<Long, Long>)

@Composable
private fun rememberDays(): Days? {
    val revision = Library.revision
    val notes = Library.notes
    val book = if (Nav.book) Nav.bookId else 0L
    val dayStart = AppState.int(AppState.DAY_START, 0)
    val seed = Nav.sessionSeed
    val days by produceState<Days?>(null, revision, notes, book, dayStart, seed) {
        value = offMain {
            val byDay = Library.photosOf(Library.book(book)).filter { !it.hidden }.groupBy { Diary.dayOf(it.taken, dayStart) }
            Days(
                byDay.mapValues { it.value.size },
                byDay.mapValues { day -> day.value.flatMapTo(HashSet()) { notes[it.id].orEmpty() } }.filterValues { it.isNotEmpty() },
                byDay.mapValues { (day, list) -> list[kotlin.random.Random(seed xor day).nextInt(list.size)].id },
            )
        }
    }
    return days
}

/** Goes to [day]: turns the open book to it, or opens the whole diary at it. */
private fun goTo(day: Long) {
    if (Nav.book) { Nav.bookDay = day; Nav.view = 0 } else openAt(0, day)
}

/** A view with its title bar. */
@Composable
fun ViewScreen(view: Int, onBack: () -> Unit) {
    if (view == Gallery.VIEW) { GalleryScreen(onBack); return }
    val title = stringResource(when (view) { 1 -> R.string.view_timeline; 2 -> R.string.view_calendar; 3 -> R.string.view_years; 5 -> R.string.view_stream; else -> R.string.view_search })
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND))) {
        Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.sk_back), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.skIconFrame().clip(CircleShape).clickable(onClick = onBack).padding(10.dp).size(24.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, color = SkUi.color(SkRole.BAR_TOP_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp, fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)))
        }
        if (view == 4) { NoteSearch(); return@Column }
        if (view == 5) { PhotoStream(); return@Column }
        val days = rememberDays() ?: return@Column
        if (days.count.isEmpty()) { Note(stringResource(R.string.book_empty)); return@Column }
        when (view) {
            1 -> Timeline(days)
            2 -> Calendar(days)
            else -> YearsBeside(days)
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(16.dp))
}

// ---------------------------------------------------------------- the timeline

private class Bar(val label: String, val under: String, val count: Int, val notes: Set<Int>)

/** Bars side by side, each as tall as its count against the tallest; the row is pushed to the side to see further. A tap on a bar that holds something goes into it. */
@Composable
private fun Bars(bars: List<Bar>, atEnd: Boolean, modifier: Modifier = Modifier, onTap: (Int) -> Unit) {
    val most = remember(bars) { bars.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1 }
    val state = rememberLazyListState(if (atEnd) (bars.size - 6).coerceAtLeast(0) else 0)
    val ink = SkUi.color(SkRole.ACCENT)
    val dim = SkUi.color(SkRole.SWITCH_OFF)
    BoxWithConstraints(modifier) {
        val room = (maxHeight - 96.dp).coerceAtLeast(40.dp)
        LazyRow(Modifier.fillMaxSize(), state = state, verticalAlignment = Alignment.Bottom) {
            items(bars.size) { i ->
                val bar = bars[i]
                Column(
                    Modifier.width(44.dp).then(if (bar.count > 0) Modifier.clickable { onTap(i) } else Modifier).padding(horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(if (bar.count > 0) bar.count.toString() else "", color = SkUi.color(SkRole.TEXT_NOTE), fontSize = 11.sp, maxLines = 1, softWrap = false)
                    Box(Modifier.fillMaxWidth().height(if (bar.count > 0) (room * (bar.count.toFloat() / most)).coerceAtLeast(3.dp) else 1.dp).background(if (bar.count > 0) ink else dim, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)))
                    // The sticky notes that are on the photos of this bar, as dots in their colours.
                    Row(Modifier.height(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        bar.notes.sorted().take(4).forEach { note -> Box(Modifier.size(7.dp).background(SkUi.color(noteRoles[note.coerceIn(0, noteRoles.lastIndex)]), CircleShape)) }
                    }
                    Text(bar.label, color = SkUi.color(SkRole.TEXT_BODY), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1, softWrap = false)
                    Text(bar.under, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = 11.sp, maxLines = 1, softWrap = false, modifier = Modifier.height(18.dp))
                }
            }
        }
    }
}

/** The months of the diary as bars; a tap on a month shows its days as bars, and a tap on a day goes to it. */
@Composable
private fun Timeline(days: Days) {
    val locale = appLocale()
    var open by remember { mutableStateOf<Long?>(null) }
    val months = remember(days) {
        val counts = Wander.perMonth(days.count).toMap()
        val notes = HashMap<Long, HashSet<Int>>()
        days.notes.forEach { (day, set) -> notes.getOrPut(Diary.monthOf(day)) { HashSet() } += set }
        (counts.keys.min()..counts.keys.max()).map { Triple(it, counts[it] ?: 0, notes[it].orEmpty()) }
    }
    val month = open
    if (month == null) {
        Note(stringResource(R.string.view_timeline_note))
        Bars(months.map { (m, count, notes) ->
            val number = (m % 12).toInt() + 1
            Bar(Captions.monthShort(number, locale), if (number == 1 || m == months.first().first) (m / 12).toString() else "", count, notes)
        }, atEnd = true, modifier = Modifier.fillMaxSize()) { open = months[it].first }
    } else {
        val first = YearMonth.of((month / 12).toInt(), (month % 12).toInt() + 1)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SkPill(stringResource(R.string.view_all_months), icon = Icons.AutoMirrored.Rounded.ArrowBack) { open = null }
            if (month > months.first().first) SkPill("‹") { open = month - 1 }
            if (month < months.last().first) SkPill("›") { open = month + 1 }
        }
        Text(Captions.monthYear(first.atDay(1).toEpochDay() * Diary.DAY_MS, locale), color = SkUi.color(SkRole.TEXT_HEADING), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
            fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), modifier = Modifier.padding(horizontal = 16.dp))
        val start = first.atDay(1).toEpochDay()
        Bars((0 until first.lengthOfMonth()).map { i ->
            val day = start + i
            Bar((i + 1).toString(), LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.NARROW, locale), days.count[day] ?: 0, days.notes[day].orEmpty())
        }, atEnd = false, modifier = Modifier.fillMaxSize()) { goTo(start + it) }
    }
}

// ---------------------------------------------------------------- the calendar

/** A day's cell: a photo of the day with its number, or the number alone on a day without photos. */
@Composable
private fun DayCell(day: Long, number: String, days: Days, px: Int, modifier: Modifier) {
    val photo = days.photo[day]?.let { Library.photo(it) }
    Box(modifier.aspectRatio(1f).padding(1.5.dp).then(if (photo != null) Modifier.clickable { goTo(day) } else Modifier)) {
        if (photo != null) PhotoImage(photo, px, Modifier.fillMaxSize())
        Text(
            number, color = SkUi.color(if (photo != null) SkRole.TEXT_BODY else SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontWeight = if (photo != null) FontWeight.Bold else null,
            modifier = Modifier.align(Alignment.TopStart).then(if (photo != null) Modifier.background(SkUi.color(SkRole.GROUND).copy(alpha = 0.6f), RoundedCornerShape(bottomEnd = 6.dp)) else Modifier).padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

/** Month after month, each a grid of its days with a photo in every day that has some; a swipe to the side goes to the next month. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Calendar(days: Days) {
    val locale = appLocale()
    val first = remember(days) { YearMonth.from(LocalDate.ofEpochDay(days.count.keys.min())) }
    val last = remember(days) { YearMonth.from(LocalDate.ofEpochDay(days.count.keys.max())) }
    val count = (java.time.temporal.ChronoUnit.MONTHS.between(first, last).toInt() + 1).coerceAtLeast(1)
    val state = rememberPagerState(initialPage = count - 1) { count }
    val scope = rememberCoroutineScope()
    val shown = first.plusMonths(state.currentPage.toLong())
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        fun go(by: Int) { scope.launch { state.animateScrollToPage((state.currentPage + by).coerceIn(0, count - 1)) } }
        SkPill("«") { go(-12) }
        SkPill("‹") { go(-1) }
        Text(Captions.monthYear(shown.atDay(1).toEpochDay() * Diary.DAY_MS, locale), color = SkUi.color(SkRole.TEXT_HEADING), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
            fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        SkPill("›") { go(1) }
        SkPill("»") { go(12) }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
        DayOfWeek.entries.forEach { day ->
            Text(day.getDisplayName(TextStyle.SHORT, locale), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        }
    }
    HorizontalPager(state, Modifier.fillMaxSize(), beyondViewportPageCount = 0) { page ->
        val month = first.plusMonths(page.toLong())
        BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
            val px = with(LocalDensity.current) { (maxWidth / 7).roundToPx() }
            // Weeks begin on Monday, as the diary's weeks do.
            val lead = month.atDay(1).dayOfWeek.value - 1
            val cells = lead + month.lengthOfMonth()
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (week in 0 until (cells + 6) / 7) {
                    Row(Modifier.fillMaxWidth()) {
                        for (column in 0 until 7) {
                            val number = week * 7 + column - lead + 1
                            if (number < 1 || number > month.lengthOfMonth()) Box(Modifier.weight(1f).aspectRatio(1f))
                            else DayCell(month.atDay(number).toEpochDay(), number.toString(), days, px, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- the years side by side

/** One date in every year that has photos on it, a photo for each year; the arrows go a day back and on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YearsBeside(days: Days) {
    val locale = appLocale()
    // A leap year carries the date, so that the 29th of February can be gone to as well.
    var date by remember { mutableStateOf(LocalDate.now().let { LocalDate.of(2024, it.monthValue, it.dayOfMonth) }) }
    val found = remember(days, date) {
        days.count.keys.filter { LocalDate.ofEpochDay(it).let { d -> d.monthValue == date.monthValue && d.dayOfMonth == date.dayOfMonth } }.sortedDescending()
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        SkPill("‹") { date = date.minusDays(1).withYear(2024) }
        Text(Captions.date(date.toEpochDay() * Diary.DAY_MS, locale), color = SkUi.color(SkRole.TEXT_HEADING), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
            fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
        SkPill("›") { date = date.plusDays(1).withYear(2024) }
    }
    if (found.isEmpty()) { Note(stringResource(R.string.view_years_none)); return }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = (maxWidth / 190.dp).toInt().coerceIn(2, 5)
        val tile: Dp = (maxWidth - 12.dp) / columns
        val px = with(LocalDensity.current) { tile.roundToPx() }
        FlowRow(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(6.dp)) {
            found.forEach { day ->
                val photo = days.photo[day]?.let { Library.photo(it) }
                Column(Modifier.width(tile).padding(3.dp).clickable { goTo(day) }) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(LocalDate.ofEpochDay(day).year.toString(), color = SkUi.color(SkRole.TEXT_BODY), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Black, fontFamily = pageFont())
                        Text("  " + stringResource(R.string.book_count, days.count[day] ?: 0), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(bottom = 3.dp))
                    }
                    if (photo != null) PhotoImage(photo, px, Modifier.fillMaxWidth().aspectRatio(1f))
                }
            }
        }
    }
}

// ---------------------------------------------------------------- the search of the notes

private class Written(val day: Long, val text: String, val page: Boolean, val journey: JourneyNames.Found? = null)

/** One field that finds what was written by hand — the notes of pages and the comments of photos — and the journeys by their names. A tap opens the diary at the day, or the journey's book. */
@Composable
private fun NoteSearch() {
    val locale = appLocale()
    var query by remember { mutableStateOf("") }
    val dayStart = AppState.int(AppState.DAY_START, 0)
    val notes = Library.dayNotes
    val revision = Library.revision
    val journeys = JourneyNames.found
    val found by produceState<List<Written>?>(null, query, notes, revision, dayStart, journeys, locale) {
        value = offMain {
            val words = skFold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return@offMain null
            fun has(text: String) = skFold(text).let { folded -> words.all { it in folded } }
            // A note of a page is kept under the page's key: the day itself, or the week, whose first day stands for it. A page of a book without periods has no day.
            val pages = notes.mapNotNull { (where, text) ->
                val day = when (where.first) { 0 -> where.second; 1 -> Diary.weekStart(where.second); else -> return@mapNotNull null }
                if (has(text)) Written(day, text, true) else null
            }
            val comments = Library.photos.filter { !it.hidden && it.comment.isNotEmpty() && has(it.comment) }.map { Written(Diary.dayOf(it.taken, dayStart), it.comment, false) }
            // A journey is found by what it is called here, and by the names of its places as the world writes them.
            val trips = journeys.mapNotNull { journey ->
                val title = journeyTitle(journey.first, locale)
                if (title.isNotEmpty() && has(title + " " + journey.title?.let { JourneyNames.text(it, java.util.Locale.ROOT) }.orEmpty())) Written(journey.first, title, false, journey) else null
            }
            trips.sortedByDescending { it.day } + (pages + comments).sortedByDescending { it.day }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        SkTextField(query, { query = it }, singleLine = true, hint = stringResource(R.string.view_search_hint))
        val list = found
        Column(Modifier.fillMaxSize().padding(top = 8.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (list != null && list.isEmpty()) Text(stringResource(R.string.sk_ui_search_none), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
            list?.take(200)?.forEach { hit ->
                if (hit.journey != null) SkPill(
                    hit.text + " · " + Captions.span(hit.journey.first, hit.journey.last, locale), fillWidth = true, opens = true,
                    icon = Icons.Rounded.Flight, iconTint = SkUi.color(SkRole.ICON_SHARE),
                ) { openAt(shiroikuma.hyakumanshunkan.data.Book.ofJourney(hit.journey.first, hit.journey.last).id, null) }
                else SkPill(
                    Captions.date(hit.day * Diary.DAY_MS, locale) + " " + Captions.year(hit.day * Diary.DAY_MS, locale) + " · " + hit.text.replace('\n', ' '), fillWidth = true, opens = true,
                    icon = if (hit.page) Icons.Rounded.EditNote else Icons.AutoMirrored.Rounded.Comment, iconTint = SkUi.color(SkRole.ICON_CONTACT),
                ) { openAt(0, hit.day) }
            }
        }
    }
}
