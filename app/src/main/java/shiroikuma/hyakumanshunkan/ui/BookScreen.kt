package shiroikuma.hyakumanshunkan.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import shiroikuma.hyakumanshunkan.sk.SkMenu
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.wewox.pagecurl.ExperimentalPageCurlApi
import eu.wewox.pagecurl.config.rememberPageCurlConfig
import eu.wewox.pagecurl.page.PageCurl
import eu.wewox.pagecurl.page.rememberPageCurlState
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.draw.clip
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.diary.Diary
import shiroikuma.hyakumanshunkan.diary.DiaryPage
import shiroikuma.hyakumanshunkan.diary.Period
import shiroikuma.hyakumanshunkan.layout.PageLayouter
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi

/** How the book is read, as the settings have it. */
class BookSettings(val period: Period, val newestFirst: Boolean, val maxPhotos: Int, val dayStart: Int) {
    companion object {
        /** The diary's setting; an open book that was given a period or an order of its own reads by those. */
        fun current(): BookSettings {
            val book = if (Nav.book) Library.book(Nav.bookId) else shiroikuma.hyakumanshunkan.data.Book.All
            return current(book)
        }

        fun current(book: shiroikuma.hyakumanshunkan.data.Book): BookSettings {
            val own = Reading.of(book)
            return BookSettings(
                Period.entries[(if (own.period in Period.entries.indices) own.period else AppState.int(AppState.PERIOD, 0)).coerceIn(0, Period.entries.lastIndex)],
                when (own.newest) { 1 -> true; 0 -> false; else -> AppState.int(AppState.ORDER, 0) == 0 },
                if (own.most in 1..9) own.most else AppState.int(AppState.MAX_PHOTOS, 5),
                AppState.int(AppState.DAY_START, 0),
            )
        }
    }
}

/**
 * How one book is read where it differs from the diary's setting: what a page holds, the order,
 * and the most photos on a page; -1 follows the diary. A book made by hand keeps it in the index,
 * one the diary made in the preferences — a journey under its first day, as its name is.
 */
object Reading {
    class Own(val period: Int, val newest: Int, val most: Int)

    /** Every book but the one that holds everything, which is read as the diary is set, and the remembered pages, which are what they were. */
    fun offered(book: shiroikuma.hyakumanshunkan.data.Book): Boolean = book.id != 0L && book.kind != shiroikuma.hyakumanshunkan.data.Book.KEPT

    /** Whether [book] is a journey of a single day. */
    fun oneDay(book: shiroikuma.hyakumanshunkan.data.Book): Boolean =
        if (book.kind == shiroikuma.hyakumanshunkan.data.Book.HAND) Trips.hands.firstOrNull { it.n == book.arg.toIntOrNull() }?.let { it.first == it.last } == true
        else journeyDays(book)?.let { it.first == it.second } == true

    private fun key(book: shiroikuma.hyakumanshunkan.data.Book): String = "reading_" + (journeyDays(book)?.let { "j${it.first}" } ?: book.id.toString())

    fun of(book: shiroikuma.hyakumanshunkan.data.Book): Own {
        if (book.id > 0L) return Own(book.period, book.newest, book.most)
        val set = AppState.string(key(book)).split(',').mapNotNull { it.toIntOrNull() }
        return when {
            set.size == 3 -> Own(set[0], set[1], set[2])
            // A journey of one day shows every photo of the day, page after page from morning to night, until it is set otherwise.
            oneDay(book) -> Own(Period.NONE.ordinal, 0, -1)
            else -> Own(-1, -1, -1)
        }
    }

    fun set(context: android.content.Context, book: shiroikuma.hyakumanshunkan.data.Book, period: Int, newest: Int, most: Int) {
        if (book.id > 0L) Work.scope.launch { Library.setBookReading(context.applicationContext, book.id, period, newest, most) }
        else AppState.set(key(book), "$period,$newest,$most")
    }
}

/** The pages of [book], computed off the main thread; null until they are there. */
@Composable
fun rememberPages(book: shiroikuma.hyakumanshunkan.data.Book): List<DiaryPage>? {
    val settings = BookSettings.current(book)
    val revision = Library.revision
    val shuffles = Nav.shuffles.toMap()
    val seed = Nav.sessionSeed
    val wanted = Nav.wanted
    // A book made from a sticky note changes with every note put on or taken off.
    val notes = if (book.kind == shiroikuma.hyakumanshunkan.data.Book.NOTE) Library.notes else null
    val pages by produceState<List<DiaryPage>?>(null, revision, settings.period, settings.newestFirst, settings.maxPhotos, settings.dayStart, shuffles, book.id, book.arg, notes, seed, wanted, Trips.revision, if (book.kind == shiroikuma.hyakumanshunkan.data.Book.KEPT) Library.kept else null) {
        val photos = offMain { Library.photosOf(book) }
        value = offMain {
            if (book.kind == shiroikuma.hyakumanshunkan.data.Book.KEPT) keptPages(settings)
            // The photo the book was opened by is on its page as if it were pinned there.
            else Diary.pages(photos.map { photo -> photo.shot().let { if (it.id == wanted) it.copy(pinned = true) else it } }, settings.period, settings.dayStart, settings.newestFirst, settings.maxPhotos, seed, shuffles).let { pages ->
                // The rollercoaster: the same pages in an order drawn by chance — every swipe forward goes somewhere else, a swipe back to where one came from, and no day comes twice.
                // It begins at the page of the photo its cover showed.
                if (book.kind == shiroikuma.hyakumanshunkan.data.Book.COASTER) pages.shuffled(kotlin.random.Random(seed)).let { drawn ->
                    val at = drawn.indexOfFirst { page -> page.picks.any { it.id == wanted } }
                    if (at > 0) shiroikuma.hyakumanshunkan.diary.ShelfOrder.moved(drawn, at, 0) else drawn
                } else pages
            }
        }
    }
    return pages
}

/** The key of the book's opening page among the pages' keys. */
private const val TITLE_KEY = Long.MIN_VALUE

/**
 * The open book: first its opening page, with its name, how much it holds and one photo; then
 * one page at a time, turned by a swipe to the side, with the curl of paper or as a plain slide.
 * A tap on a photo opens the viewer at it, holding it the menu of the photo and the page; a
 * swipe up brings the menu of the book.
 */
@OptIn(ExperimentalPageCurlApi::class)
@Composable
fun BookScreen(onOpenPhoto: (Long) -> Unit, onOpenUi: () -> Unit, onClose: () -> Unit) {
    val book = Library.book(Nav.bookId)
    // A journey's book knows what was put into it by hand even where the shelf was not seen before it.
    if (book.id < -199L) rememberShelf()
    val pages = rememberPages(book)
    val period = BookSettings.current().period.ordinal
    var showing by remember { mutableStateOf<shiroikuma.hyakumanshunkan.data.Kept?>(null) }
    // The slideshow: the pages turn by themselves until one is touched.
    var playing by remember { mutableStateOf(false) }
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }
    androidx.activity.compose.BackHandler(playing) { playing = false }
    val startedText = stringResource(R.string.slideshow_started)
    val ground = SkUi.color(SkRole.PAGE_GROUND)
    val context = androidx.compose.ui.platform.LocalContext.current
    val pickLocale = appLocale()
    var drawer by remember { mutableIntStateOf(Drawer.NONE) }
    // The sticky note that taps on photos put on and take off while the strip at the head is open.
    var armed by remember { mutableStateOf<Int?>(null) }
    // The photo that was held: the strip at the foot is about it until the strip is shut again.
    var heldPhoto by remember { mutableStateOf<Long?>(null) }
    var keptList by remember { mutableStateOf<DiaryPage?>(null) }
    var guide by remember { mutableStateOf(!AppState.bool(AppState.GUIDE_SEEN, false)) }
    var shown by remember { mutableIntStateOf(0) }
    var jump by remember { mutableStateOf<Int?>(null) }
    // Read otherwise — by the book's own setting or the diary's — the book stays at the photos it lay open at.
    val reading = BookSettings.current(book).let { Triple(it.period, it.newestFirst, it.maxPhotos) }
    var readAs by remember { mutableStateOf(reading) }
    var anchor by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(reading) { if (reading != readAs) { readAs = reading; anchor = pages?.getOrNull(shown - 1)?.picks?.firstOrNull()?.id ?: -1L } }
    LaunchedEffect(pages) {
        val id = anchor ?: return@LaunchedEffect
        anchor = null
        jump = (pages?.indexOfFirst { page -> page.shots.any { it.id == id } } ?: -1) + 1
    }
    eu.wewox.pagecurl.page.PageCurlTiming.turnMillis = AppState.int(AppState.CURL_MILLIS, 800)
    androidx.activity.compose.BackHandler(drawer != Drawer.NONE) { drawer = Drawer.NONE }
    val tapPhoto: (Long) -> Unit = { id ->
        val note = armed
        when {
            drawer == Drawer.TOP && note != null -> { Work.scope.launch { Library.toggleNote(context.applicationContext, id, note) } }
            drawer != Drawer.NONE -> drawer = Drawer.NONE
            else -> onOpenPhoto(id)
        }
    }
    LaunchedEffect(drawer) { if (drawer == Drawer.NONE) { kotlinx.coroutines.delay(260); heldPhoto = null } }
    Drawers(
        open = drawer, onOpen = { drawer = it },
        top = { NotesStrip(setOfNotNull(armed), stringResource(R.string.notes_hint_book)) { armed = if (armed == it) null else it } },
        bottom = {
            val held = heldPhoto?.let { Library.photo(it) }
            if (held != null) HeldStrip(held, pages?.getOrNull(shown - 1), { drawer = Drawer.NONE }) { onOpenPhoto(held.id) }
            else BookPills(pages?.getOrNull(shown - 1), { drawer = Drawer.NONE }, onView = { Nav.view = it },
                // From the rollercoaster into the whole diary, at the day that is open.
                onStay = if (book.kind == shiroikuma.hyakumanshunkan.data.Book.COASTER) ({ pages?.getOrNull(shown - 1)?.let { openAt(0, Diary.dayOf(it.shots.first().taken, AppState.int(AppState.DAY_START, 0))) } }) else null,
                onGuide = { guide = true }, onOpenUi = onOpenUi, onClose = onClose,
            onSlideshow = { playing = true; shiroikuma.hyakumanshunkan.sk.SkToast.show(startedText) },
            onPdf = { pages?.let { Actions.pdfAsk = it to it.getOrNull(shown - 1) } }, own = Reading.offered(book),
            onKeep = Nav.picked?.takeIf { book.id == 0L }?.let { day -> { keepDay(context, day, pickLocale) } })
        },
    ) {
    // While the slideshow runs, the first touch anywhere stops it — and still does what it would do otherwise.
    BoxWithConstraints(Modifier.fillMaxSize().background(ground).pointerInput(playing) {
        if (playing) awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial); playing = false }
    }) {
        if (pages == null) return@BoxWithConstraints
        if (pages.isEmpty()) {
            Text(stringResource(R.string.book_empty), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.align(Alignment.Center).padding(24.dp))
            return@BoxWithConstraints
        }
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        Nav.pageSize = androidx.compose.ui.unit.IntSize(w, h)
        val count = pages.size + 1
        fun keyOf(index: Int): Long = if (index <= 0) TITLE_KEY else pages[(index - 1).coerceAtMost(pages.lastIndex)].key
        val dayStart = AppState.int(AppState.DAY_START, 0)
        // The page of a day; where the book was opened by a photo, the page that shows it.
        fun pageOf(day: Long): Int = Nav.wanted?.let { id -> pages.indexOfFirst { page -> page.picks.any { it.id == id } } }
            ?.takeIf { it >= 0 && pages[it].shots.any { shot -> Diary.dayOf(shot.taken, dayStart) == day } } ?: indexOfDay(pages, day, dayStart)
        val start = remember(pages.size) { Nav.bookDay?.let { pageOf(it) }?.takeIf { it >= 0 }?.plus(1) ?: Nav.bookPage?.let { key -> pages.indexOfFirst { it.key == key } + 1 } ?: 0 }
        // A day asked for from a view while the book is open; one asked for at the opening is where the book began.
        LaunchedEffect(Nav.bookDay, pages) {
            val day = Nav.bookDay ?: return@LaunchedEffect
            val index = pageOf(day)
            if (index >= 0 && shown != index + 1) jump = index + 1
            Nav.bookDay = null
        }
        val chosen = if (book.id == 0L) AppState.int(AppState.COVER, -1).toLong() else book.cover
        val cover = remember(pages, chosen) { Library.photo(chosen) ?: pages.firstNotNullOfOrNull { page -> page.picks.firstOrNull()?.let { Library.photo(it.id) } } }
        val total = remember(pages) { pages.sumOf { it.shots.size } }
        // A journey's book opened without the shelf having been seen finds what its places call it by itself.
        val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
        val homeLat = Home.lat
        val homeLon = Home.lon
        val homeRadius = Home.radius
        LaunchedEffect(book.id, Library.revision, homeLat, homeLon, homeRadius) {
            val days = book.takeIf { it.id < -199L }?.arg?.split('|')?.mapNotNull { it.toLongOrNull() }
            if (days != null && days.size == 2 && Library.loaded) offMain { JourneyNames.ensure(app, days[0], days[1], homeLat, homeLon, homeRadius.toDouble()) }
        }
        val title = bookTitle(book)
        // A journey that has a name carries its dates below it.
        val dates = bookDates(book)
        // Only the open page takes touches: the paper curl keeps its neighbours lying over it, unseen.
        val content: @Composable (Int, Boolean) -> Unit = { index, active ->
            if (index == 0) TitlePage(title, (if (dates.isEmpty()) "" else dates + "\n") + stringResource(R.string.book_count, total), cover, Modifier.fillMaxSize().background(ground), active, tapPhoto)
            else pages.getOrNull(index - 1)?.let { page ->
                Box(Modifier.fillMaxSize()) {
                    DiaryPageView(page, Modifier.fillMaxSize().background(ground), active, onHold = { id -> if (drawer == Drawer.NONE) { heldPhoto = id; drawer = Drawer.BOTTOM } }, onOpenPhoto = tapPhoto)
                    // What was remembered of this page, small, at its foot.
                    val kept = Library.kept.filter { it.book == book.id && it.period == period && it.page == page.key }
                    if (kept.isNotEmpty()) KeptRow(kept, page, active, Modifier.align(Alignment.BottomStart), onMore = { keptList = page }) { showing = it }
                }
            }
        }
        // The pages beside the open one are read before they are turned to, so that they come with their photos.
        @Composable
        fun Ahead(current: Int) {
            LaunchedEffect(current, pages, w, h) {
                shown = current
                Nav.bookPage = if (current == 0) null else pages.getOrNull(current - 1)?.key
                for (index in intArrayOf(current + 1, current - 1, current + 2)) {
                    if (index == 0) cover?.let { Thumbs.load(context, it.uri, it.rotation, Thumbs.bucket(max(w, h)), it.turn) }
                    else pages.getOrNull(index - 1)?.let { preload(context, it, w, h) }
                }
            }
        }
        if (AppState.bool(AppState.PAGE_CURL, true)) {
            val state = rememberPageCurlState(initialCurrent = start)
            val config = rememberPageCurlConfig(
                backPageColor = SkUi.color(SkRole.PAGE_BACK), backPageContentAlpha = 0.12f,
                shadowColor = SkUi.color(SkRole.PAGE_CURL_GLOW), shadowAlpha = 0.35f, shadowRadius = 12.dp, shadowOffset = DpOffset((-4).dp, 0.dp),
                tapForwardEnabled = false, tapBackwardEnabled = false, tapCustomEnabled = false,
                // A swipe turns the page wherever it begins and however short it is.
                dragInteraction = eu.wewox.pagecurl.config.PageCurlConfig.GestureDragInteraction(),
            )
            LaunchedEffect(state, pages) {
                snapshotFlow { state.current }.drop(1).collect { PageSound.play() }
            }
            Ahead(state.current)
            LaunchedEffect(jump) { jump?.let { state.snapTo(it); jump = null } }
            LaunchedEffect(playing) {
                if (!playing) return@LaunchedEffect
                while (state.current < count - 1) { kotlinx.coroutines.delay(AppState.int(AppState.SLIDE_SECONDS, 5) * 1000L); state.next() }
                playing = false
            }
            PageCurl(count = count, key = { keyOf(it) }, modifier = Modifier.fillMaxSize(), state = state, config = config) { index -> content(index, index == state.current) }
        } else {
            val state = rememberPagerState(initialPage = start) { count }
            LaunchedEffect(state, pages) {
                snapshotFlow { state.settledPage }.drop(1).collect { PageSound.play() }
            }
            Ahead(state.settledPage)
            LaunchedEffect(jump) { jump?.let { state.scrollToPage(it); jump = null } }
            LaunchedEffect(playing) {
                if (!playing) return@LaunchedEffect
                while (state.settledPage < count - 1) { kotlinx.coroutines.delay(AppState.int(AppState.SLIDE_SECONDS, 5) * 1000L); state.animateScrollToPage(state.settledPage + 1) }
                playing = false
            }
            HorizontalPager(state, Modifier.fillMaxSize(), key = { keyOf(it) }, beyondViewportPageCount = 1) { index -> content(index, true) }
        }
        // Opened at a day of one's choosing: it can stay on the shelf as a book of that day.
        val picked = Nav.picked
        if (picked != null && book.id == 0L) Row(Modifier.align(Alignment.TopEnd).padding(10.dp).background(ground.copy(alpha = 0.75f), androidx.compose.foundation.shape.CircleShape).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            shiroikuma.hyakumanshunkan.sk.SkPill(stringResource(R.string.book_pick_keep), main = true, icon = androidx.compose.material.icons.Icons.Rounded.BookmarkAdd, iconTint = SkUi.color(SkRole.ICON_CALL)) { keepDay(context, picked, pickLocale) }
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Close, stringResource(R.string.sk_close), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.padding(start = 4.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable { Nav.picked = null }.padding(8.dp).size(22.dp))
        }
    }
    }
    keptList?.let { page ->
        val all = Library.kept.filter { it.book == book.id && it.period == period && it.page == page.key }
        if (all.isEmpty()) keptList = null else KeptListDialog(all, page, { keptList = null }) { keptList = null; showing = it }
    }
    showing?.let { kept ->
        val page = pages?.firstOrNull { it.key == kept.page }
        if (page == null || Library.kept.none { it.id == kept.id }) showing = null
        else KeptScreen(kept, page, onForget = { showing = null; Work.scope.launch { Library.forget(context.applicationContext, kept.id) } }) { showing = null }
    }
    if (guide) GuideOverlay { guide = false; AppState.set(AppState.GUIDE_SEEN, true) }
}

/** Reads the photos of [page] at about the size a page of [w] by [h] shows them at. */
private suspend fun preload(context: android.content.Context, page: DiaryPage, w: Int, h: Int) {
    if (w <= 0 || h <= 0) return
    val layout = offMain { PageLayouter.layout(page.picks.map { it.aspect }, ((w.toFloat() / h) * 100).roundToInt() / 100f, page.seed, page.caption) }
    kotlinx.coroutines.coroutineScope {
        page.picks.forEachIndexed { i, shot ->
            val photo = Library.photo(shot.id) ?: return@forEachIndexed
            val c = layout.photos[i]
            launch { Thumbs.load(context, photo.uri, photo.rotation, Thumbs.bucket(max((c.w * w).roundToInt(), (c.h * h).roundToInt())), photo.turn) }
        }
    }
}

/** The opening page of a book: its name large, how many photos it holds, and one photo filling the rest. */
@Composable
private fun TitlePage(title: String, count: String, cover: shiroikuma.hyakumanshunkan.data.Photo?, modifier: Modifier, active: Boolean, onOpenPhoto: (Long) -> Unit) {
    val size = SkUi.size(SkSize.PAGE_MONTH_SIZE)
    BoxWithConstraints(modifier) {
        val px = max(constraints.maxWidth, constraints.maxHeight)
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 24.dp)) {
                Text(title, color = SkUi.color(SkRole.PAGE_MONTH_NUMBER), fontSize = size.sp, lineHeight = (size * 1.1f).sp, fontFamily = pageFont(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(count, color = SkUi.color(SkRole.PAGE_YEAR), fontSize = (size * 0.4f).sp, lineHeight = (size * 0.5f).sp, fontFamily = pageFont(), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (cover != null) PhotoImage(cover, px, Modifier.fillMaxWidth().weight(1f).then(if (active) Modifier.clickable { onOpenPhoto(cover.id) } else Modifier))
        }
    }
}

/**
 * One page: the month heading where a month begins, and under it the page's photos and its
 * caption, each in the cell the page generator gave it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiaryPageView(page: DiaryPage, modifier: Modifier = Modifier, active: Boolean = true, record: Boolean = true, shrink: Float = 1f, onHold: (Long?) -> Unit = {}, onOpenPhoto: (Long) -> Unit) {
    val locale = appLocale()
    val gap = SkUi.dp(SkSize.PAGE_GAP)
    Column(modifier) {
        if (page.heading && Shown.heading) MonthHeading(page.picks.first().taken, locale)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).padding(gap / 2).clipToBounds()) {
            val density = LocalDensity.current
            val w = constraints.maxWidth
            val h = constraints.maxHeight
            if (w <= 0 || h <= 0) return@BoxWithConstraints
            // The page's shape in whole hundredths, so that a pixel more or less does not shuffle the page.
            val shape = ((w.toFloat() / h) * 100).roundToInt() / 100f
            val layout = remember(page.seed, page.picks, shape) { PageLayouter.layout(page.picks.map { it.aspect }, shape, page.seed, page.caption) }
            fun Modifier.cell(c: shiroikuma.hyakumanshunkan.layout.Cell): Modifier = with(density) {
                offset { IntOffset((c.x * w).roundToInt(), (c.y * h).roundToInt()) }.size((c.w * w).toDp(), (c.h * h).toDp()).padding(gap / 2)
            }
            // What a saved page is drawn from: the room the photos have on the screen.
            if (record) Nav.pageBox[page.key] = androidx.compose.ui.unit.IntSize(w, h)
            page.picks.forEachIndexed { i, shot ->
                val c = layout.photos[i]
                // A photo of a remembered page that has left the diary since keeps its place, empty.
                val photo = Library.photo(shot.id) ?: run { Box(Modifier.cell(c).background(SkUi.color(SkRole.PAGE_PLACEHOLDER))); return@forEachIndexed }
                Box(Modifier.cell(c)) {
                    PhotoImage(
                        photo, (max(c.w * w, c.h * h) * shrink).roundToInt().coerceAtLeast(64),
                        Modifier.fillMaxSize().then(if (active) Modifier.combinedClickable(onLongClick = { onHold(shot.id) }, onClick = { onOpenPhoto(shot.id) }) else Modifier),
                    )
                    if (photo.video) PlayMark(Modifier.align(Alignment.Center), 46.dp)
                    NoteTags(Library.notes[shot.id].orEmpty(), Modifier.align(Alignment.TopStart))
                }
            }
            // Holding the caption, which is the page and no photo, brings what is done with the page; a tap on it opens its note, where it has one.
            val periodNow = BookSettings.current().period.ordinal
            Box(Modifier.cell(layout.caption).then(if (active) Modifier.combinedClickable(onLongClick = { onHold(null) }, onClick = { if (Library.dayNotes[periodNow to page.key] != null) Actions.dayNote = page.key }) else Modifier)) {
                Caption(page, locale, Modifier.fillMaxSize())
            }
        }
    }
}

/** The month over a page: "December 2026", the name large and the year beside it; in Japanese the month's number large, "12月" and the year beside it. */
@Composable
private fun MonthHeading(taken: Long, locale: java.util.Locale) {
    val size = SkUi.size(SkSize.PAGE_MONTH_SIZE)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        // Only Japanese writes a month as a number, "12月". Elsewhere a large 12 before the name reads as the twelfth day, so the name stands large alone.
        if (locale.language != "ja") {
            Text(Captions.monthName(taken, locale), color = SkUi.color(SkRole.PAGE_MONTH_NAME), fontSize = (size * 0.8f).sp, lineHeight = (size * 1.05f).sp, fontWeight = FontWeight.Black,
                fontFamily = pageFont(), maxLines = 1, softWrap = false, modifier = Modifier.alignByBaseline())
            Text(Captions.year(taken, locale), color = SkUi.color(SkRole.PAGE_YEAR), fontSize = (size * 0.4f).sp, fontFamily = pageFont(), maxLines = 1, softWrap = false,
                modifier = Modifier.padding(start = 10.dp).alignByBaseline())
            return@Row
        }
        Text(Captions.monthNumber(taken), color = SkUi.color(SkRole.PAGE_MONTH_NUMBER), fontSize = size.sp, lineHeight = (size * 1.05f).sp, fontWeight = FontWeight.Black,
            fontFamily = pageFont(), maxLines = 1)
        Column(Modifier.padding(start = 8.dp)) {
            Text(Captions.monthName(taken, locale), color = SkUi.color(SkRole.PAGE_MONTH_NAME), fontSize = (size * 0.5f).sp, lineHeight = (size * 0.55f).sp,
                fontWeight = FontWeight.Bold, fontFamily = pageFont(), maxLines = 1)
            Text(Captions.year(taken, locale), color = SkUi.color(SkRole.PAGE_YEAR), fontSize = (size * 0.24f).sp, lineHeight = (size * 0.28f).sp, fontFamily = pageFont(), maxLines = 1)
        }
    }
}

/**
 * The scale at which the caption of a day fits into [width], [room] at most: the day's number, the
 * widest line beside it and the room at both edges. The letters are measured in the very style
 * they are written in — the theme's text style spaces its letters, and that spacing does not
 * shrink with the letters, so the width is measured again at every step instead of reckoned.
 */
@Composable
private fun dayFit(start: Long, first: Long, last: Long, single: Long?, locale: java.util.Locale, room: Float, width: androidx.compose.ui.unit.Dp): Float {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val style = androidx.compose.material3.LocalTextStyle.current
    val unit = SkUi.size(SkSize.PAGE_DATE_SIZE)
    val font = pageFont()
    val lines = Captions.dayLines(start, first, last, single, locale)
    val day = if (Shown.day) Captions.dayNumber(start) else ""
    val density = LocalDensity.current
    return remember(day, lines.map { it.text }, unit, font, style, density.density, density.fontScale, room, width) {
        fun wide(text: String, size: Float, weight: FontWeight) =
            measurer.measure(text, style.merge(androidx.compose.ui.text.TextStyle(fontSize = size.sp, fontWeight = weight, fontFamily = font)), maxLines = 1, softWrap = false).size.width
        fun need(scale: Float): Float {
            val date = unit * scale
            val number = if (day.isEmpty()) 0 else wide(day, date * 1.9f, FontWeight.Black)
            val beside = lines.maxOfOrNull { wide(it.text, date * it.size, if (it.bold) FontWeight.Bold else FontWeight.Normal) } ?: 0
            return number + beside + with(density) { ((if (number > 0 && beside > 0) 8 else 0) * scale + 20 * scale + 2).dp.toPx() }
        }
        val have = with(density) { width.toPx() }
        var scale = room
        repeat(6) { val n = need(scale); if (n > have) scale = (scale * have / n * 0.98f).coerceAtLeast(0.15f) }
        scale
    }
}

/** The caption of a page: the day large with its weekday and month beside it, the hours of its photos, and how many of the day's photos it shows. */
@Composable
private fun Caption(page: DiaryPage, locale: java.util.Locale, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        // A narrow or low cell gets smaller letters instead of cut ones.
        val period = BookSettings.current().period
        val note = if (Shown.note) Library.dayNotes[period.ordinal to page.key].orEmpty() else ""
        // The letters fill the room the caption has: a page that gives it much gets a large date.
        val room = (minOf(maxWidth / 210.dp, maxHeight / (if (note.isEmpty()) 132.dp else 170.dp))).coerceIn(0.4f, if (page.plain) 1f else 2.6f)
        // And never more than its words have room for: a long month or weekday makes the letters smaller, not cut.
        val single = page.picks.singleOrNull()?.taken
        val first = page.shots.first().taken
        val last = page.shots.last().taken
        val scale = if (period == Period.DAY) dayFit(page.start, first, last, single, locale, room, maxWidth) else room
        CaptionText(page.start, first, last, page.picks.size, page.shots.size, period, locale, scale,
            note = note, single = single, modifier = Modifier.fillMaxSize().padding(horizontal = (10 * scale).dp, vertical = (2 * scale).dp))
    }
}

@Composable
private fun CaptionText(start: Long, first: Long, last: Long, shown: Int, all: Int, period: Period, locale: java.util.Locale, scale: Float, modifier: Modifier = Modifier, note: String = "", single: Long? = null) {
    // On a page of a day the hours stand beside the date: the one photo's time, or from when to when the day's photos were taken.
    val beside = period == Period.DAY
    val date = SkUi.size(SkSize.PAGE_DATE_SIZE) * scale
    val font = pageFont()
    Column(modifier, verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
        if (period == Period.DAY) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (Shown.day) Text(Captions.dayNumber(start), color = SkUi.color(SkRole.PAGE_DATE), fontSize = (date * 1.9f).sp, lineHeight = (date * 1.95f).sp, fontWeight = FontWeight.Black, fontFamily = font, maxLines = 1, softWrap = false,
                    modifier = Modifier.padding(end = (8 * scale).dp))
                Column {
                    Captions.dayLines(start, first, last, single, locale).forEach { line ->
                        Text(line.text, color = SkUi.color(line.role), fontSize = (date * line.size).sp, lineHeight = (date * line.height).sp, fontWeight = if (line.bold) FontWeight.Bold else null, fontFamily = font, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
                    }
                }
            }
        } else if (Shown.day) {
            val text = when {
                period == Period.WEEK -> Captions.date(start, locale) + " – " + Captions.date(start + 6 * Diary.DAY_MS, locale)
                Captions.date(first, locale) == Captions.date(last, locale) -> Captions.date(first, locale)
                else -> Captions.date(first, locale) + " – " + Captions.date(last, locale)
            }
            Text(text, color = SkUi.color(SkRole.PAGE_DATE), fontSize = (date * 1.1f).sp, lineHeight = (date * 1.2f).sp, fontWeight = FontWeight.Bold, fontFamily = font, maxLines = 2, overflow = TextOverflow.Clip)
        }
        if (period != Period.WEEK && !beside && Shown.time) {
            Text(Captions.times(first, last), color = SkUi.color(SkRole.PAGE_TIME), fontSize = (date * 0.72f).sp, lineHeight = (date * 0.8f).sp, fontFamily = font, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
        }
        if (shown < all && Shown.count) {
            Text(stringResource(R.string.page_shown_of, shown, all), color = SkUi.color(SkRole.PAGE_COUNT), fontSize = (date * 0.48f).sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip)
        }
        // What was written to the page by hand.
        if (note.isNotEmpty() && Shown.note) {
            Text(note, color = SkUi.color(SkRole.PAGE_NOTE), fontSize = (date * 0.52f).sp, lineHeight = (date * 0.62f).sp, fontFamily = font, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = (3 * scale).dp))
        }
    }
}

/** A page with nothing on it but what the roles colour: the heading and a caption, for the UI page. */
@Composable
fun PagePreview() {
    val locale = appLocale()
    val now = System.currentTimeMillis()
    Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.PAGE_GROUND))) {
        if (Shown.heading) MonthHeading(now, locale)
        Row(Modifier.fillMaxWidth().height(132.dp).padding(SkUi.dp(SkSize.PAGE_GAP))) {
            Box(Modifier.weight(1f).fillMaxSize().padding(SkUi.dp(SkSize.PAGE_GAP) / 2).background(SkUi.color(SkRole.PAGE_PLACEHOLDER)))
            CaptionText(now, now - 43 * 60_000L, now, 5, 12, Period.DAY, locale, 0.8f, Modifier.weight(1.4f).fillMaxSize().padding(horizontal = 8.dp))
        }
    }
}

/** The font the pages are written in: a role of the UI page; until one is chosen, Minchō in Japanese and a sans serif in the other languages. */
@Composable
internal fun pageFont(): FontFamily {
    val context = androidx.compose.ui.platform.LocalContext.current
    val id = SkUi.font(shiroikuma.hyakumanshunkan.sk.SkFont.PAGE)
    return remember(id, SkUi.fontRevision, SkUi.spoken) { shiroikuma.hyakumanshunkan.sk.SkFonts.family(context, id) }
}

/** A remembered page as a page to be drawn: its own seed and photos, on the day of [base]. Photos that left the diary are left out. */
private fun keptPage(kept: shiroikuma.hyakumanshunkan.data.Kept, base: DiaryPage): DiaryPage =
    DiaryPage(base.key, base.start, base.shots, shiroikuma.hyakumanshunkan.diary.BookRule.keptPicks(kept.photos, kept.aspects) { Library.photo(it)?.shot() }, kept.heading, kept.seed, plain = kept.style == 0)

/**
 * A remembered page exactly as it was seen: laid out at the size of the screen it was seen on,
 * then made to fit into the room it gets here, whole — bars of the ground stay where the shapes differ.
 */
@Composable
fun KeptPage(kept: shiroikuma.hyakumanshunkan.data.Kept, base: DiaryPage, modifier: Modifier = Modifier, shrink: Float = 1f) {
    val page = remember(kept.id, base, Library.revision) { keptPage(kept, base) }
    if (page.picks.isEmpty() || kept.width <= 0 || kept.height <= 0) return
    Box(
        modifier.clipToBounds().layout { measurable, constraints ->
            val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(kept.width, kept.height))
            val scale = minOf(constraints.maxWidth.toFloat() / kept.width, constraints.maxHeight.toFloat() / kept.height)
            layout(constraints.maxWidth, constraints.maxHeight) {
                placeable.placeWithLayer((constraints.maxWidth - kept.width) / 2, (constraints.maxHeight - kept.height) / 2) { scaleX = scale; scaleY = scale }
            }
        },
    ) { DiaryPageView(page, Modifier.fillMaxSize().background(SkUi.color(SkRole.PAGE_GROUND)), active = false, record = false, shrink = shrink) {} }
}

/** The remembered layouts of a page, small, in a row at its foot. A tap shows one as it was. */
@Composable
private fun KeptRow(kept: List<shiroikuma.hyakumanshunkan.data.Kept>, base: DiaryPage, active: Boolean, modifier: Modifier = Modifier, onMore: () -> Unit, onShow: (shiroikuma.hyakumanshunkan.data.Kept) -> Unit) {
    val tall = 76.dp
    val tallPx = with(LocalDensity.current) { tall.toPx() }
    val good = kept.filter { it.width > 0 && it.height > 0 }
    BoxWithConstraints(modifier.fillMaxWidth().padding(8.dp)) {
        // As many as fit side by side; the rest stand behind a tile that says how many more there are. The row
        // does not scroll: a row that scrolls would take the swipe that turns the page.
        var room = maxWidth
        var fit = 0
        for (one in good) { val wide = tall * one.width / one.height + 6.dp; if (room < wide) break; room -= wide; fit++ }
        val shownCount = if (fit >= good.size) good.size else (if (room >= 54.dp) fit else fit - 1).coerceAtLeast(0)
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            good.take(shownCount).forEach { one -> KeptTile(one, base, tall, tallPx, active, onShow) }
            if (shownCount < good.size) Box(
                Modifier.size(48.dp, tall).border(2.dp, SkUi.color(SkRole.COVER_FRAME)).background(SkUi.color(SkRole.VIEWER_GROUND)).then(if (active) Modifier.clickable(onClick = onMore) else Modifier),
                contentAlignment = Alignment.Center,
            ) { Text("+" + (good.size - shownCount), color = SkUi.color(SkRole.VIEWER_COUNT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun KeptTile(one: shiroikuma.hyakumanshunkan.data.Kept, base: DiaryPage, tall: androidx.compose.ui.unit.Dp, tallPx: Float, active: Boolean, onShow: (shiroikuma.hyakumanshunkan.data.Kept) -> Unit) {
    Box(
        Modifier.size(tall * one.width / one.height, tall).border(2.dp, SkUi.color(SkRole.COVER_FRAME)).padding(2.dp).background(SkUi.color(SkRole.VIEWER_GROUND))
            .then(if (active) Modifier.clickable { onShow(one) } else Modifier),
    ) { KeptPage(one, base, Modifier.fillMaxSize(), shrink = tallPx / one.height) }
}

/** Every remembered layout of a page, when the row at its foot cannot hold them all. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun KeptListDialog(kept: List<shiroikuma.hyakumanshunkan.data.Kept>, base: DiaryPage, onDismiss: () -> Unit, onShow: (shiroikuma.hyakumanshunkan.data.Kept) -> Unit) {
    val tall = 132.dp
    val tallPx = with(LocalDensity.current) { tall.toPx() }
    shiroikuma.hyakumanshunkan.sk.SkDialog(onDismiss = onDismiss, title = stringResource(R.string.kept_all), icon = androidx.compose.material.icons.Icons.Rounded.Bookmarks, wide = true,
        buttons = { shiroikuma.hyakumanshunkan.sk.SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss) }) {
        androidx.compose.foundation.layout.FlowRow(
            Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) { kept.filter { it.width > 0 && it.height > 0 }.forEach { one -> KeptTile(one, base, tall, tallPx, true, onShow) } }
    }
}

/** A remembered page over the whole screen; a tap hides and shows what can be done with it. */
@Composable
private fun KeptScreen(kept: shiroikuma.hyakumanshunkan.data.Kept, base: DiaryPage, onForget: () -> Unit, onClose: () -> Unit) {
    var bar by remember { mutableStateOf(true) }
    androidx.activity.compose.BackHandler(onBack = onClose)
    Box(Modifier.fillMaxSize().background(SkUi.color(SkRole.VIEWER_GROUND)).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { bar = !bar }) {
        KeptPage(kept, base, Modifier.fillMaxSize())
        if (bar) Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            shiroikuma.hyakumanshunkan.sk.SkPill(stringResource(R.string.kept_forget), destructive = true, icon = androidx.compose.material.icons.Icons.Rounded.BookmarkRemove, iconTint = SkUi.color(SkRole.ICON_DELETE), onClick = onForget)
            shiroikuma.hyakumanshunkan.sk.SkPill(stringResource(R.string.kept_close), main = true, onClick = onClose)
        }
    }
}

/** The mark on a video's still: it is a film, and a tap in the viewer plays it. */
@Composable
fun PlayMark(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 46.dp) {
    androidx.compose.material3.Icon(
        androidx.compose.material.icons.Icons.Rounded.PlayCircle, stringResource(R.string.menu_play), tint = SkUi.color(SkRole.PAGE_PLAY),
        modifier = modifier.size(size).background(SkUi.color(SkRole.SELECT_GROUND).copy(alpha = 0.55f), androidx.compose.foundation.shape.CircleShape),
    )
}

/** Keeps the day [day], to which the whole diary was opened from "On a day …", on the shelf as a book of its own. */
private fun keepDay(context: android.content.Context, day: Long, locale: java.util.Locale) {
    val app = context.applicationContext
    val name = Captions.fullDate(day * Diary.DAY_MS, locale)
    val cover = Nav.wanted
    Nav.picked = null
    Work.scope.launch {
        Library.addBook(app, name, shiroikuma.hyakumanshunkan.data.Book.DATE, day.toString())
        if (cover != null) Library.books.lastOrNull()?.let { Library.setBookCover(app, it.id, cover) }
    }
    shiroikuma.hyakumanshunkan.sk.SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.book_pick_kept))
}
