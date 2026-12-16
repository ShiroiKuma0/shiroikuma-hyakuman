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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Book
import shiroikuma.hyakumanshunkan.diary.Diary
import shiroikuma.hyakumanshunkan.seek.Seek
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp
import shiroikuma.hyakumanshunkan.sk.skIconFrame

/**
 * Where the shelf is in what a search found: inside a kept search ([within]), and in which year
 * and month of it. While the app lives; a new search begins at the top again.
 */
object SeekShelf {
    var within by mutableStateOf<Long?>(null)

    /** The photos the search found, while they are being corrected ([SeekCorrect]). */
    var correcting by mutableStateOf<List<shiroikuma.hyakumanshunkan.data.Photo>?>(null)

    /** The words the levels below were opened for: other words begin at the top again. */
    var asked = ""
    var year by mutableStateOf<Int?>(null)
    var month by mutableStateOf<Int?>(null)

    /** The photos of the kept search that came since it was last opened: they are marked inside it. */
    var fresh by mutableStateOf<Set<Long>>(emptySet())

    /** One level up; false when the shelf is at the top already. */
    fun back(): Boolean = when {
        month != null -> { month = null; true }
        year != null -> { year = null; true }
        within != null -> { within = null; fresh = emptySet(); true }
        else -> false
    }

    fun top() { year = null; month = null }

    private const val RECENT = "seek_recent"

    /** The latest searches that found something, newest first. */
    fun recent(): List<String> = AppState.list(RECENT, '\n')

    /** Remembers [query] among the latest searches. */
    fun remember(query: String) {
        val q = query.trim().replace(Regex("\\s+"), " ")
        if (q.isEmpty()) return
        AppState.set(RECENT, (listOf(q) + recent().filter { it != q }).take(8), '\n')
    }

    private fun seenKey(id: Long) = "seek_seen_$id"

    /** The photos a kept search found when it was last opened. */
    fun seen(id: Long): Set<Long> = AppState.list(seenKey(id)).mapNotNullTo(HashSet()) { it.toLongOrNull() }

    fun markSeen(id: Long, hits: Collection<Long>) = AppState.set(seenKey(id), hits.sorted().joinToString(","))

    fun forget(id: Long) = AppState.remove(seenKey(id))

    /** Opens the kept search [book], whose words find [hits] now: what is new since its last opening is marked, then counted as seen. */
    fun open(book: Book, hits: Collection<Long>) {
        fresh = hits.toHashSet() - seen(book.id)
        markSeen(book.id, hits)
        within = book.id
        top()
    }

    /** The words searched for: those of the kept search that is open, and those typed. */
    fun words(typed: String): String =
        listOfNotNull(within?.let { id -> shiroikuma.hyakumanshunkan.data.Library.books.firstOrNull { it.id == id }?.arg }, typed.trim().takeIf { it.isNotEmpty() }).joinToString(" ")
}

/**
 * The field the photos are searched in (“dog, Hawaiʻi, red, smile …”), on the head bar. Every
 * word finished by a space becomes a chip, which a touch takes away again; the next word
 * narrows what the others found.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeekField(query: String, onChange: (String) -> Unit, hint: String = stringResource(R.string.seek_hint)) {
    var focused by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    // Back, a touch outside the field and its strip, and the ✕ close the strip and take the focus away.
    androidx.activity.compose.BackHandler(focused) { focusManager.clearFocus() }
    LaunchedEffect(focused) { SeekFocus.close = if (focused) ({ focusManager.clearFocus() }) else null }
    DisposableEffect(Unit) { onDispose { SeekFocus.close = null; SeekFocus.bounds = null } }
    val parts = query.split(' ').filter { it.isNotEmpty() }
    val open = query.isNotEmpty() && !query.endsWith(' ')
    val chips = if (open) parts.dropLast(1) else parts
    val typing = if (open) parts.last() else ""
    fun join(words: List<String>, tail: String) = (words + tail).filter { it.isNotEmpty() }.joinToString(" ").let { if (tail.isEmpty() && words.isNotEmpty()) "$it " else it }
    fun pick(picked: String) = onChange(join(chips, "").let { if (it.isBlank()) "" else it.trimEnd() + " " } + picked + " ")
    Column(Modifier.fillMaxWidth().onGloballyPositioned { SeekFocus.bounds = it.boundsInWindow() }) {
    Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(start = 12.dp, end = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Search, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.padding(end = 8.dp).size(22.dp))
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            chips.forEachIndexed { i, word ->
                SkPill(word, icon = Icons.Rounded.Close, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { onChange(join(chips.filterIndexed { j, _ -> j != i }, typing)) }
            }
            SkTextField(typing, { typed -> onChange(join(chips, typed)) }, Modifier.weight(1f).widthIn(min = 140.dp), singleLine = true, hint = if (chips.isEmpty()) hint else "", onFocus = { focused = it })
        }
        if (query.isNotEmpty()) Icon(Icons.Rounded.Close, stringResource(R.string.sk_ui_search_clear), tint = SkUi.color(SkRole.ICON_BUTTON),
            modifier = Modifier.padding(start = 2.dp).skIconFrame().clip(CircleShape).clickable { onChange(""); focusManager.clearFocus() }.padding(10.dp).size(24.dp))
        // Nothing typed: everything that can be searched, a touch away.
        else Icon(Icons.Outlined.Info, stringResource(R.string.seek_all_title), tint = SkUi.color(SkRole.ICON_BUTTON),
            modifier = Modifier.padding(start = 2.dp).skIconFrame().clip(CircleShape).clickable { showAll = true }.padding(10.dp).size(24.dp))
    }
    // Touched with nothing typed: the names and tags taught, the latest searches, and the way to everything.
    if (focused && typing.isEmpty()) SeekSuggestions(onAll = { showAll = true }, onClose = { onChange(""); focusManager.clearFocus() }) { pick(it) }
    }
    if (showAll) SeekWords(onPick = { showAll = false; pick(it) }, onClose = { showAll = false })
}

/** The search field that has the focus: where it and its strip lie on the screen, and how its focus is taken away. */
object SeekFocus {
    var bounds: Rect? = null
    var close: (() -> Unit)? = null
}

/** Over the whole app: a touch outside the search field and its strip takes the focus from it. The touch goes on to what it touched. */
fun Modifier.seekOutside(): Modifier = composed {
    val origin = remember { floatArrayOf(0f, 0f) }
    onGloballyPositioned { val p = it.positionInWindow(); origin[0] = p.x; origin[1] = p.y }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val close = SeekFocus.close ?: return@awaitEachGesture
            val at = Offset(down.position.x + origin[0], down.position.y + origin[1])
            if (SeekFocus.bounds?.contains(at) != true) close()
        }
    }
}

/** While photos are read for the search: how far it is, with a Stop that stops that reading alone. */
@Composable
fun SeekLine() {
    val progress = Seek.progress ?: return
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.seek_progress, progress.first, progress.second), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.weight(1f).padding(end = 8.dp))
        SkPill(stringResource(R.string.seek_stop), icon = Icons.Rounded.StopCircle, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { Seek.stop() }
    }
}

/**
 * Over the books a search put on the shelf: where on them the shelf is (“dog › 2025 ›
 * November”, each step a way back up), how many photos were found, and what is done with them.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeekBar(root: String, year: String?, month: String?, count: Int, fresh: Int, canKeep: Boolean, onRoot: () -> Unit, onYear: () -> Unit, onKeep: () -> Unit, onCorrect: () -> Unit, onShow: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)) {
        FlowRow(verticalArrangement = Arrangement.spacedBy(2.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun Step(text: String, last: Boolean, onClick: () -> Unit) = Text(
                text, color = SkUi.color(if (last) SkRole.LIST_PRIMARY else SkRole.ACCENT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = if (last) FontWeight.Bold else null,
                modifier = (if (last) Modifier else Modifier.clip(CircleShape).clickable(onClick = onClick)).padding(horizontal = 2.dp, vertical = 4.dp),
            )
            @Composable
            fun Arrow() = Text(" › ", color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
            Step(root, year == null && month == null, onRoot)
            if (year != null) { Arrow(); Step(year, month == null, onYear) }
            if (month != null) { Arrow(); Step(month, true) {} }
        }
        Text(
            stringResource(R.string.seek_found, count) + if (fresh > 0) "  " + stringResource(R.string.seek_fresh, fresh) else "",
            color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (canKeep) SkPill(stringResource(R.string.seek_keep), icon = Icons.Rounded.BookmarkAdd, iconTint = SkUi.color(SkRole.ICON_CALL), onClick = onKeep)
            SkPill(stringResource(R.string.seek_show), opens = true, icon = Icons.Rounded.PhotoLibrary, iconTint = SkUi.color(SkRole.ICON_VIEW), onClick = onShow)
            if (count > 0) SkPill(stringResource(R.string.seek_correct), main = true, opens = true, icon = Icons.Rounded.Edit, iconTint = SkUi.color(SkRole.ICON_BLOCK), onClick = onCorrect)
        }
    }
}

/**
 * The calendar of “On a day …”: a month as a grid of its days, the days with photos marked and
 * the only ones that can be chosen; the arrows go a month and a year back and on, the title
 * opens the years. OK opens the whole diary at the day chosen.
 */
@Composable
fun DatePick(days: Set<Long>, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val locale = appLocale()
    val newest = remember(days) { days.maxOrNull() }
    val today = LocalDate.now()
    val start = remember(days) { if (days.any { YearMonth.from(LocalDate.ofEpochDay(it)) == YearMonth.from(today) }) YearMonth.from(today) else newest?.let { YearMonth.from(LocalDate.ofEpochDay(it)) } ?: YearMonth.from(today) }
    var month by remember { mutableStateOf(start) }
    var chosen by remember { mutableStateOf<Long?>(null) }
    var years by remember { mutableStateOf(false) }
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.book_pick_day), icon = Icons.Rounded.Event, iconTint = SkUi.color(SkRole.ICON_VIEW), wide = true,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss)
            SkPill(stringResource(R.string.book_pick_open), main = true, enabled = chosen != null) { chosen?.let(onPick) }
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            SkPill("«") { month = month.minusYears(1) }
            SkPill("‹") { month = month.minusMonths(1) }
            Text(
                Captions.monthYear(month.atDay(1).toEpochDay() * Diary.DAY_MS, locale), color = SkUi.color(SkRole.ACCENT), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
                fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), textAlign = TextAlign.Center, maxLines = 1,
                modifier = Modifier.weight(1f).clip(CircleShape).clickable { years = !years }.padding(vertical = 6.dp),
            )
            SkPill("›") { month = month.plusMonths(1) }
            SkPill("»") { month = month.plusYears(1) }
        }
        if (years) {
            // The years that have photos, newest first: one touch goes to that year, at the month shown.
            val all = remember(days) { days.map { LocalDate.ofEpochDay(it).year }.distinct().sortedDescending() }
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                all.forEach { y -> SkPill(Captions.year(LocalDate.of(y, 1, 1).toEpochDay() * Diary.DAY_MS, locale), main = y == month.year) { month = month.withYear(y); years = false } }
            }
            return@SkDialog
        }
        Row(Modifier.fillMaxWidth()) {
            DayOfWeek.entries.forEach { d ->
                Text(d.getDisplayName(TextStyle.SHORT, locale), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f))
            }
        }
        // Weeks begin on Monday, as the diary's weeks do.
        val lead = month.atDay(1).dayOfWeek.value - 1
        val cells = lead + month.lengthOfMonth()
        for (week in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val number = week * 7 + column - lead + 1
                    if (number < 1 || number > month.lengthOfMonth()) { Box(Modifier.weight(1f).aspectRatio(1f)); continue }
                    val day = month.atDay(number).toEpochDay()
                    val has = day in days
                    val on = day == chosen
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).padding(3.dp).clip(CircleShape)
                            .then(if (on) Modifier.border(3.dp, SkUi.color(SkRole.PILL_FRAME), CircleShape) else if (has) Modifier.border(1.25.dp, SkUi.color(SkRole.PILL_FRAME), CircleShape) else Modifier)
                            .then(if (has) Modifier.clickable { chosen = day } else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(number.toString(), color = SkUi.color(if (has) SkRole.PILL_TEXT else SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp,
                            fontWeight = if (on || has) FontWeight.Bold else null)
                    }
                }
            }
        }
        Text(stringResource(R.string.book_pick_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp))
    }
}
