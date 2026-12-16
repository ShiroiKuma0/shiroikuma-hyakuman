package shiroikuma.hyakumanshunkan.ui

import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.VisibilityOff
import shiroikuma.hyakumanshunkan.sk.skIconFrame
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import kotlin.random.Random
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryAdd
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.index.Indexer
import shiroikuma.hyakumanshunkan.sk.SkMenu
import shiroikuma.hyakumanshunkan.sk.SkMenuItem
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi

/** What looking for photos needs from a screen: the permission, and the system's directory picker. */
class ImportActions(val camera: () -> Unit, val directory: () -> Unit)

/** The two ways photos are looked for, ready to be called from a pill or a menu. */
@Composable
fun rememberImportActions(): ImportActions {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[Indexer.permission] == true) Work.scope.launch { Work.lookInCamera(context, manual = true) }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            // The grant is kept, so that the photos taken in from there can still be read after a restart.
            runCatching { context.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            Work.scope.launch { Work.lookInTree(context, tree) }
        }
    }
    return remember(permission, picker) {
        ImportActions(
            camera = { if (Indexer.allowed(context)) Work.scope.launch { Work.lookInCamera(context, manual = true) } else permission.launch(Indexer.permissions) },
            directory = { Nav.keepPages = true; runCatching { picker.launch(null) } },
        )
    }
}

/** The app's first screen: the bookshelf, shelf under shelf, the books standing on them. So far there is the one that holds everything. */
@Composable
fun ShelfScreen(onOpenBook: (Long) -> Unit, onOpenUi: () -> Unit) {
    val actions = rememberImportActions()
    var menu by remember { mutableStateOf(false) }
    var views by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    // Which of the pills at the head was held, to be told what it does; -1 is none.
    var about by remember { mutableStateOf(-1) }
    // The key a journey's name is kept under, while it is being written.
    var naming by remember { mutableStateOf<String?>(null) }
    var undoing by remember { mutableStateOf<Int?>(null) }
    var renaming by remember { mutableStateOf<shiroikuma.hyakumanshunkan.data.Book?>(null) }
    var deleting by remember { mutableStateOf<shiroikuma.hyakumanshunkan.data.Book?>(null) }
    // The calendar of "On a day …" is open.
    var picking by remember { mutableStateOf(false) }
    val photos = Library.photos
    // The book that is held, by its key; how far the finger has carried it, where the finger is, and how far the shelf was scrolled when it was taken.
    var holding by remember { mutableStateOf<String?>(null) }
    var lifted by remember { mutableStateOf(false) }
    var carried by remember { mutableStateOf(Offset.Zero) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var takenAt by remember { mutableStateOf(0) }
    // The place the carried book would stand at, counted along the shelves.
    var target by remember { mutableStateOf(0) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()
    val drop = remember { Drop() }
    val query = Nav.shelfQuery
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND))) {
        Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(start = 16.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.app_name), color = SkUi.color(SkRole.BAR_TOP_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp,
                fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            // The cog stands beside the app's name; tapped or held, it opens the UI page.
            Icon(Icons.Rounded.Settings, stringResource(R.string.sk_ui_title), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.skIconFrame().clip(CircleShape).combinedClickable(onLongClick = onOpenUi, onClick = onOpenUi).padding(10.dp).size(24.dp))
        }
        // What the shelf offers, as pills in as many rows as they need; held and carried, a pill is put elsewhere.
        val pills = listOf(
            // The gallery: every photo, as squares under their days.
            BarPill("gallery", Icons.Rounded.PhotoLibrary, SkRole.ICON_VIEW, R.string.gallery_title) { Gallery.desk = false; Nav.view = Gallery.VIEW },
            // The desk: the same photos shuffled, to be picked up and flicked away. It opens over what the gallery last showed.
            BarPill("desk", Icons.Rounded.Style, SkRole.ICON_SHARE, R.string.desk_title) { Gallery.open(Gallery.source, desk = true) },
            // The views over the whole diary, and the search of what was written by hand.
            BarPill("views", Icons.Rounded.Explore, SkRole.ICON_CONTACT, R.string.shelf_pill_views) { views = true },
            BarPill("book", Icons.Rounded.LibraryAdd, SkRole.ICON_CALL, R.string.book_new) { adding = true },
            BarPill("import", Icons.Rounded.AddPhotoAlternate, SkRole.ICON_MESSAGE, R.string.shelf_pill_import) { menu = true },
        )
        // A pill that is held and let go says what it does.
        ShelfBar(pills, Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
            onHold = { about = pills.indexOfFirst { p -> p.key == it } }) { key ->
            if (key == "views") SkMenu(expanded = views, onDismiss = { views = false }) {
                SkMenuItem(stringResource(R.string.view_timeline), { views = false; Nav.view = 1 }, icon = Icons.Rounded.BarChart, tint = SkRole.ICON_VIEW, opens = true)
                SkMenuItem(stringResource(R.string.view_calendar), { views = false; Nav.view = 2 }, icon = Icons.Rounded.CalendarMonth, tint = SkRole.ICON_VIEW, opens = true)
                SkMenuItem(stringResource(R.string.view_years), { views = false; Nav.view = 3 }, icon = Icons.Rounded.ViewWeek, tint = SkRole.ICON_VIEW, opens = true)
                SkMenuItem(stringResource(R.string.view_search), { views = false; Nav.view = 4 }, icon = Icons.Rounded.Search, tint = SkRole.ICON_CONTACT, opens = true)
                SkMenuItem(stringResource(R.string.view_stream), { views = false; Nav.view = 5 }, icon = Icons.Rounded.Flight, tint = SkRole.ICON_SHARE, opens = true)
            }
            if (key == "import") SkMenu(expanded = menu, onDismiss = { menu = false }) {
                SkMenuItem(stringResource(R.string.import_from_camera), { menu = false; actions.camera() }, icon = Icons.Rounded.ImageSearch, tint = SkRole.ICON_VIEW)
                SkMenuItem(stringResource(R.string.import_from_directory), { menu = false; actions.directory() }, icon = Icons.Rounded.FolderOpen, tint = SkRole.ICON_SHARE, opens = true)
            }
        }
        if (about >= 0) pills.getOrNull(about)?.let { pill ->
            val note = when (pill.key) {
                "gallery" -> R.string.shelf_about_gallery
                "desk" -> R.string.shelf_about_desk
                "views" -> R.string.shelf_about_views
                "book" -> R.string.shelf_about_book
                else -> R.string.shelf_about_import
            }
            SkDialog(onDismiss = { about = -1 }, title = stringResource(pill.label), icon = pill.icon, iconTint = SkUi.color(pill.tint),
                buttons = { SkPill(stringResource(R.string.sk_close), onClick = { about = -1 }) }) { Text(stringResource(note)) }
        }
        // The books are looked for by what they are called, and the photos by what is in them.
        SeekField(query, { Nav.shelfQuery = it }, hint = stringResource(R.string.shelf_search_hint))
        // At the very first start the permission is asked for, so that the diary can fill itself.
        val context = LocalContext.current
        // The same words find photos too — those of a kept search that is open, narrowed by what is typed. They stand on the
        // shelf as books: years, months in a year, days in a month, each day opening the whole diary there.
        val within = SeekShelf.within?.let { id -> Library.books.firstOrNull { it.id == id } }
        if (SeekShelf.within != null && within == null) SeekShelf.within = null
        val full = SeekShelf.words(query)
        LaunchedEffect(full) { if (SeekShelf.asked != full) { SeekShelf.asked = full; SeekShelf.top() } }
        val sought = if (full.isBlank()) 0 else shiroikuma.hyakumanshunkan.seek.Seek.revision
        val dayStart = AppState.int(AppState.DAY_START, 0)
        // What the words found, with the words it was found for: while another search is still being made, nothing is "not found".
        val result by androidx.compose.runtime.produceState(Pair("", emptyList<shiroikuma.hyakumanshunkan.seek.Shelving.Hit>()), full, sought, Library.revision, dayStart) {
            value = full to if (full.isBlank()) emptyList() else offMain {
                shiroikuma.hyakumanshunkan.seek.Seek.find(context.applicationContext, Library.photos.filter { !it.hidden }, full).orEmpty()
                    .map { shiroikuma.hyakumanshunkan.seek.Shelving.Hit(it.id, shiroikuma.hyakumanshunkan.diary.Diary.dayOf(it.taken, dayStart)) }
            }
        }
        val hits = if (result.first == full) result.second else emptyList()
        // A search that found something and stood for a while is among the latest searches.
        LaunchedEffect(full, hits.isNotEmpty()) { if (full.isNotBlank() && hits.isNotEmpty()) { kotlinx.coroutines.delay(3000); SeekShelf.remember(full) } }
        val searched = result.first == full
        val fresh = if (within != null) SeekShelf.fresh else emptySet()
        val seekView = remember(hits, SeekShelf.year, SeekShelf.month, fresh) { shiroikuma.hyakumanshunkan.seek.Shelving.arrange(hits, SeekShelf.year, SeekShelf.month, fresh) }
        androidx.activity.compose.BackHandler(SeekShelf.within != null || SeekShelf.year != null || SeekShelf.month != null) { SeekShelf.back() }
        if (full.isNotBlank() && (hits.isNotEmpty() || within != null)) {
            val locale = appLocale()
            val keptText = stringResource(R.string.seek_kept)
            SeekBar(
                root = within?.name ?: full.trim(),
                year = seekView.year?.let { Captions.year(java.time.LocalDate.of(it, 1, 1).toEpochDay() * shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS, locale) },
                month = seekView.month?.let { m -> seekView.year?.let { Captions.monthYear(java.time.LocalDate.of(it, m, 1).toEpochDay() * shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS, locale) } },
                count = hits.size, fresh = hits.count { it.id in fresh },
                canKeep = query.isNotBlank() && hits.isNotEmpty(),
                onRoot = { SeekShelf.top() }, onYear = { SeekShelf.month = null },
                onKeep = {
                    val words = full.trim()
                    val found = hits.map { it.id }
                    Work.scope.launch {
                        Library.addBook(context.applicationContext, words, shiroikuma.hyakumanshunkan.data.Book.SEARCH, words)
                        Library.books.lastOrNull()?.let { SeekShelf.markSeen(it.id, found) }
                    }
                    SkToast.show(keptText)
                },
                onCorrect = { SeekShelf.correcting = hits.mapNotNull { Library.photo(it.id) } },
            ) {
                Gallery.query = full.trim()
                Gallery.page = 0
                Gallery.open(null, false)
            }
        }
        SeekShelf.correcting?.let { found -> SeekCorrect(full, found) { SeekShelf.correcting = null } }
        SeekLine()
        // New pictures are looked for at a start and whenever the app is in front again; where there are some, a line says so and leads to them.
        val returned = Nav.returned
        LaunchedEffect(returned) {
            if (returned > 0 && AppState.bool(AppState.SCAN_ON_START, true)) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Fresh.look(context.applicationContext) }
        }
        val news by androidx.compose.runtime.produceState(0, Fresh.revision, Library.revision, Library.loaded) { value = if (Library.loaded) offMain { Fresh.new(context.applicationContext, null).size } else 0 }
        val reach = androidx.compose.runtime.rememberCoroutineScope()
        if (news > 0) FreshNote(news) {
            Gallery.page = 0
            Gallery.open(null, desk = false)
            // The new ones stand where the newest photos do.
            reach.launch { runCatching { Gallery.grid.scrollToItem(0) } }
        }
        val placePass = shiroikuma.hyakumanshunkan.index.Places
        val askPlaces = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) Work.scope.launch { placePass.readAgain(context.applicationContext) }
        }
        // Later the permission is asked for whenever it is missing and needed — after a diary was restored into a new installation, or
        // after it was taken away: once per start, since Android remembers a refusal by itself.
        val askPhotos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
            if (granted[Indexer.permission] == true) Work.scope.launch { Fresh.look(context.applicationContext); Indexer.exifPass(context.applicationContext) }
        }
        LaunchedEffect(Library.loaded, Library.revision) {
            if (Library.loaded && !Work.permissionAsked && !Indexer.allowed(context) && (AppState.bool(AppState.SCAN_ON_START, true) || Library.photos.isNotEmpty())) {
                Work.permissionAsked = true
                val first = !AppState.bool(AppState.PERMISSION_ASKED, false) && Library.photos.isEmpty()
                AppState.set(AppState.PERMISSION_ASKED, true)
                // Where the photos were taken is asked for in the same breath.
                AppState.set(AppState.PLACES_ASKED, true)
                if (first) actions.camera() else runCatching { askPhotos.launch(Indexer.permissions) }
            } else if (Library.loaded && !AppState.bool(AppState.PLACES_ASKED, false) && Indexer.allowed(context) && !placePass.allowed(context)) {
                // A diary that was allowed its photos before the journeys came: once, at a start, it asks where they were taken.
                AppState.set(AppState.PLACES_ASKED, true)
                placePass.permission?.let { runCatching { askPlaces.launch(it) } }
            }
        }
        // Two fingers moved apart make the books larger, moved together smaller, as far as the fingers go; a book
        // moves to another shelf only when a shelf has no room for it any more, or has room for one more.
        var live by remember { mutableStateOf<Float?>(null) }
        var widest by remember { mutableStateOf(0f) }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).background(SkUi.color(SkRole.SHELF_GROUND)).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var at = down.position
                var from: Offset? = null
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val now = event.changes.firstOrNull { it.id == down.id }?.position ?: at
                    if (holding != null) {
                        // A book that was held goes with the finger; the shelf below neither scrolls nor takes a tap meanwhile.
                        val start = from ?: at.also { from = it }
                        finger = now
                        carried = now - start
                        target = drop.slot(now)
                        if (!lifted && carried.getDistance() > viewConfiguration.touchSlop) lifted = true
                        event.changes.forEach { it.consume() }
                    } else if (event.changes.count { it.pressed } >= 2 && widest > 0f) {
                        val now = live ?: SkUi.dp(SkSize.COVER_WIDTH).value.coerceAtMost(widest * COVER_WIDEST)
                        live = (now * event.calculateZoom()).coerceIn(COVER_NARROWEST, widest * COVER_WIDEST)
                        // The shelf below neither scrolls nor takes a tap or a hold while two fingers are on it.
                        event.changes.forEach { it.consume() }
                    }
                    at = now
                } while (event.changes.any { it.pressed })
                // The width the fingers left is kept: it is "Cover width" of the UI page.
                live?.let { SkUi.setSize(SkSize.COVER_WIDTH, it.roundToInt()); live = null }
                // A book let go where it was held shows what can be done with it; one that was carried stands where it was let go.
                holding?.let { key ->
                    if (lifted) drop.at(key) else menuFor = key
                    holding = null; lifted = false; carried = Offset.Zero
                }
            }
        }) {
            widest = maxWidth.value
            // A cover is as wide as it is set, and as many books stand on a shelf as have room there with some air between them.
            val coverWidth = (live ?: SkUi.dp(SkSize.COVER_WIDTH).value).coerceAtMost(maxWidth.value * COVER_WIDEST).dp
            val perShelf = shelfBooks(maxWidth.value, coverWidth.value)
            val place = maxWidth / perShelf
            val coverHeight = coverWidth / COVER_SHAPE
            val above = coverHeight * 0.3f
            // The top shelf needs no room for a shelf above it.
            val top = 14.dp
            val plank = SkUi.dp(SkSize.SHELF_PLANK)
            val shelfHeight = above + coverHeight + plank
            val visible = photos.count { !it.hidden }
            val cover = Library.photo(AppState.int(AppState.COVER, -1).toLong()) ?: photos.lastOrNull { !it.hidden }
            // The books: so far the one that holds everything. It stands there before the first photo too.
            val further = Library.books
            // The photos of today's date in other years and this one: a book that stands there only on days that have some.
            val today = remember(Library.revision, java.time.LocalDate.now()) { Library.photosOf(shiroikuma.hyakumanshunkan.data.Book.OnThisDay).filter { !it.hidden } }
            val notes = Library.notes
            // The books the diary puts there by itself; each can be taken off the shelf, and put back on the UI page.
            val made = rememberShelf()
            val off = ShelfOff.all()
            val locale = appLocale()
            val Book = shiroikuma.hyakumanshunkan.data.Book
            fun dated(day: Long) = Captions.date(day * shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS, locale) + " " + Captions.year(day * shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS, locale)
            val abroadOnly = AppState.bool(ShelfOff.ABROAD, false)
            val abroad = JourneyNames.found.let { found -> remember(found) { found.associate { it.first to it.abroad } } }
            // A book on the shelf: the key it is known by, the words it is found by, and its cover.
            val natural = ArrayList<Stood>()
            @Composable
            fun stand(key: String, title: String, count: String, photo: shiroikuma.hyakumanshunkan.data.Photo?, onRename: (() -> Unit)? = null, onDelete: (() -> Unit)? = null, onOff: (() -> Unit)? = null, mark: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) =
                Cover(title, count, photo, coverWidth, onRename, onDelete, onOff, menu = menuFor == key, onMenu = { menuFor = null },
                    onHold = { if (full.isBlank()) { takenAt = scroll.value; holding = key } else menuFor = key }, mark = mark, onClick = onClick)
            if (Library.loaded) {
                val all = stringResource(R.string.book_all)
                natural += Stood("all", all) { stand("all", all, stringResource(R.string.book_count, visible), cover) { if (visible > 0) onOpenBook(0) } }
            }
            if (made != null && made.count > 0) {
                val today1 = made.today
                if (today1 != null && ShelfOff.TODAY !in off) stringResource(R.string.book_on_this_day).let { title ->
                    natural += Stood(ShelfOff.TODAY, title) { stand(ShelfOff.TODAY, title, dated(today1), made.todayPhoto, onOff = { ShelfOff.set(ShelfOff.TODAY, true) }) { openAt(0, today1, made.todayPhoto?.id) } }
                }
                if (today.isNotEmpty() && ShelfOff.YEARS !in off) stringResource(R.string.book_years).let { title ->
                    natural += Stood(ShelfOff.YEARS, title) { stand(ShelfOff.YEARS, title, stringResource(R.string.book_count, today.size), today.last(), onOff = { ShelfOff.set(ShelfOff.YEARS, true) }) { onOpenBook(Book.OnThisDay.id) } }
                }
                val any = made.any
                if (any != null && ShelfOff.ANY !in off) stringResource(R.string.book_any_day).let { title ->
                    natural += Stood(ShelfOff.ANY, title) { stand(ShelfOff.ANY, title, dated(any), made.anyPhoto, onOff = { ShelfOff.set(ShelfOff.ANY, true) }) { openAt(0, any, made.anyPhoto?.id) } }
                }
                // A day of one's choosing: a calendar, and the whole diary opened at the day chosen.
                if (ShelfOff.PICK !in off) stringResource(R.string.book_pick).let { title ->
                    natural += Stood(ShelfOff.PICK, title) { stand(ShelfOff.PICK, title, stringResource(R.string.book_pick_count), null, onOff = { ShelfOff.set(ShelfOff.PICK, true) }, mark = Icons.Rounded.Event) { picking = true } }
                }
                if (ShelfOff.COASTER !in off) stringResource(R.string.book_coaster).let { title ->
                    natural += Stood(ShelfOff.COASTER, title) { stand(ShelfOff.COASTER, title, stringResource(R.string.book_count, made.count), made.coaster, onOff = { ShelfOff.set(ShelfOff.COASTER, true) }) {
                        // The rollercoaster sets out from the photo on its cover.
                        val first = made.coaster
                        if (first != null) openAt(Book.Coaster.id, shiroikuma.hyakumanshunkan.diary.Diary.dayOf(first.taken, AppState.int(AppState.DAY_START, 0)), first.id) else onOpenBook(Book.Coaster.id)
                    } }
                }
                if (Library.kept.isNotEmpty() && ShelfOff.KEPT !in off) stringResource(R.string.book_kept).let { title ->
                    natural += Stood(ShelfOff.KEPT, title) { stand(ShelfOff.KEPT, title, stringResource(R.string.book_pages, Library.kept.size), made.kept, onOff = { ShelfOff.set(ShelfOff.KEPT, true) }) { onOpenBook(Book.KeptPages.id) } }
                }
                // A sticky note that is on photos has its book, unless one was made of it by hand.
                if (ShelfOff.NOTES !in off) made.notes.filter { (note, _, _) -> "n$note" !in off && further.none { it.kind == Book.NOTE && it.arg == note.toString() } }.forEach { (note, count, photo) ->
                    val title = noteLabel(note)
                    natural += Stood("n$note", title) { stand("n$note", title, stringResource(R.string.book_count, count), photo, onOff = { ShelfOff.set("n$note", true) }) { onOpenBook(Book.ofNote(note).id) } }
                }
            }
            if (Library.loaded) further.forEach { book ->
                if (book.kind == Book.SEARCH) {
                    // A kept search: what its words find now; what came since it was last opened is counted on its cover.
                    natural += Stood("b${book.id}", book.name) {
                        val revisionNow = shiroikuma.hyakumanshunkan.seek.Seek.revision
                        val own by androidx.compose.runtime.produceState<List<shiroikuma.hyakumanshunkan.data.Photo>?>(null, book.arg, revisionNow, Library.revision) {
                            value = offMain { shiroikuma.hyakumanshunkan.seek.Seek.find(context.applicationContext, Library.photos.filter { !it.hidden }, book.arg).orEmpty() }
                        }
                        val list = own.orEmpty()
                        val news = remember(list) { SeekShelf.seen(book.id).let { seen -> list.count { it.id !in seen } } }
                        val count = stringResource(R.string.book_count, list.size) + if (news > 0) " · +$news" else ""
                        stand("b${book.id}", book.name, count, Library.photo(book.cover) ?: list.maxByOrNull { it.taken }, { renaming = book }, { deleting = book }, mark = Icons.Rounded.Search) {
                            if (own != null) { SeekShelf.open(book, list.map { it.id }); Nav.shelfQuery = "" }
                        }
                    }
                    return@forEach
                }
                if (book.kind == Book.DATE) {
                    // A kept day: the whole diary, opened there.
                    val day = book.arg.toLongOrNull() ?: return@forEach
                    natural += Stood("b${book.id}", book.name + " " + dated(day)) {
                        val photo = Library.photo(book.cover) ?: photos.lastOrNull { !it.hidden && shiroikuma.hyakumanshunkan.diary.Diary.dayOf(it.taken, dayStart) == day }
                        val many = remember(day, Library.revision, dayStart) { photos.count { !it.hidden && shiroikuma.hyakumanshunkan.diary.Diary.dayOf(it.taken, dayStart) == day } }
                        stand("b${book.id}", book.name, stringResource(R.string.book_count, many), photo, { renaming = book }, { deleting = book }, mark = Icons.Rounded.Event) { openAt(0, day, photo?.id) }
                    }
                    return@forEach
                }
                natural += Stood("b${book.id}", book.name) {
                    val own = remember(book.id, book.arg, Library.revision, notes) { Library.photosOf(book).filter { !it.hidden } }
                    stand("b${book.id}", book.name, stringResource(R.string.book_count, own.size), Library.photo(book.cover) ?: own.lastOrNull(), { renaming = book }, { deleting = book }) {
                        if (own.isNotEmpty()) onOpenBook(book.id) else SkToast.show(context.getString(R.string.book_empty))
                    }
                }
            }
            if (Library.loaded && made != null && ShelfOff.JOURNEYS !in off) made.journeys.filter { "j${it.first.first}" !in off && (!abroadOnly || abroad[it.first.first] != false) }.forEach { (journey, count, photo) ->
                // A journey carries the name it was given, or that of its places, with its dates below; without either, its dates.
                val named = journeyTitle(journey.first, locale)
                val dates = Captions.span(journey.first, journey.last, locale)
                val key = "j${journey.first}"
                // It is found by what it is called here, by its places as the world writes them, and by its dates.
                val places = JourneyNames.found.firstOrNull { it.first == journey.first }?.title?.let { JourneyNames.text(it, java.util.Locale.ROOT) }.orEmpty()
                natural += Stood(key, "$named $places $dates", journey.first) {
                    stand(key, named.ifEmpty { dates }, if (named.isEmpty()) stringResource(R.string.book_count, count) else dates, photo, { naming = "journey_name_${journey.first}" }, onOff = { ShelfOff.set(key, true) }) { onOpenBook(Book.ofJourney(journey.first, journey.last).id) }
                }
            }
            // The journeys made by hand stand among the others, each where its days put it.
            if (Library.loaded && made != null && ShelfOff.JOURNEYS !in off) made.hands.filter { "h${it.n}" !in off }.forEach { hand ->
                val key = "h${hand.n}"
                val named = Trips.name(hand.n)
                val dates = Captions.span(hand.first, hand.last, locale)
                val at = natural.indexOfFirst { it.first in 0 until hand.first }.let { if (it < 0) natural.size else it }
                natural.add(at, Stood(key, "$named $dates", hand.first) {
                    stand(key, named.ifEmpty { dates }, if (named.isEmpty()) stringResource(R.string.book_count, hand.count) else dates, hand.cover, { naming = "hand_name_${hand.n}" }, { undoing = hand.n }, { ShelfOff.set(key, true) }) { onOpenBook(Book.ofHand(hand.n).id) }
                })
            }
            // The order they were put in by hand; then, while one is looked for, only those that are called so.
            val saved = AppState.list(ShelfOff.ORDER)
            val keys = natural.map { it.key }
            val order = remember(keys, saved) { shiroikuma.hyakumanshunkan.diary.ShelfOrder.arrange(keys, saved) }
            val ordered = natural.associateBy { it.key }.let { byKey -> order.mapNotNull { byKey[it] } }
            val words = remember(query) { shiroikuma.hyakumanshunkan.sk.skFold(query).split(Regex("\\s+")).filter { it.isNotEmpty() } }
            val named = if (within != null) emptyList() else if (words.isEmpty()) ordered else ordered.filter { book -> shiroikuma.hyakumanshunkan.sk.skFold(book.words).let { folded -> words.all { it in folded } } }
            // What the search found, as books: years, months, days.
            val seekStood = if (full.isBlank()) emptyList() else seekView.volumes.map { v ->
                val fresh1 = if (v.fresh > 0) " · +${v.fresh}" else ""
                val photo = Library.photo(v.cover)
                when (v) {
                    is shiroikuma.hyakumanshunkan.seek.Shelving.Volume.Year -> {
                        val title = Captions.year(java.time.LocalDate.of(v.year, 1, 1).toEpochDay() * shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS, locale)
                        Stood("sy${v.year}", title) { stand("sy${v.year}", title, stringResource(R.string.book_count, v.count) + fresh1, photo) { SeekShelf.year = v.year } }
                    }
                    is shiroikuma.hyakumanshunkan.seek.Shelving.Volume.Month -> {
                        val title = Captions.monthYear(java.time.LocalDate.of(v.year, v.month, 1).toEpochDay() * shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS, locale)
                        Stood("sm${v.year}-${v.month}", title) { stand("sm${v.year}-${v.month}", title, stringResource(R.string.book_count, v.count) + fresh1, photo) { SeekShelf.year = v.year; SeekShelf.month = v.month } }
                    }
                    is shiroikuma.hyakumanshunkan.seek.Shelving.Volume.Day -> {
                        val title = dated(v.day)
                        Stood("sd${v.day}", title) { stand("sd${v.day}", title, stringResource(R.string.book_count, v.count) + fresh1, photo) { openAt(0, v.day, v.cover) } }
                    }
                }
            }
            val found = named + seekStood
            // Where the covers stand, in pixels of the shelves' whole length: a place is as wide as its share of a shelf, and one shelf lies a shelf's height below the other.
            val density = LocalDensity.current
            val placePx = with(density) { place.toPx() }
            val shelfPx = with(density) { shelfHeight.toPx() }
            val firstPx = with(density) { (top - above).toPx() }
            fun slotAt(point: Offset): Int {
                val row = kotlin.math.floor((point.y + scroll.value - firstPx) / shelfPx).toInt().coerceAtLeast(0)
                val column = (point.x / placePx).toInt().coerceIn(0, perShelf - 1)
                return (row * perShelf + column).coerceIn(0, (found.size - 1).coerceAtLeast(0))
            }
            // While a book is carried, the others make room where it would stand.
            val from = if (lifted) found.indexOfFirst { it.key == holding } else -1
            val to = if (from >= 0) target.coerceIn(0, found.lastIndex) else -1
            val books = if (from >= 0) shiroikuma.hyakumanshunkan.diary.ShelfOrder.moved(found, from, to) else found
            drop.slot = { slotAt(it) }
            drop.at = { key ->
                val was = found.indexOfFirst { it.key == key }
                if (was >= 0) AppState.set(ShelfOff.ORDER, shiroikuma.hyakumanshunkan.diary.ShelfOrder.moved(found, was, slotAt(finger)).map { it.key })
            }
            // Carried to the head or the foot of the screen, the shelves move on under the book.
            val brink = with(density) { 72.dp.toPx() }
            val tall = constraints.maxHeight
            LaunchedEffect(lifted) {
                while (lifted) {
                    androidx.compose.runtime.withFrameNanos { }
                    val past = when { finger.y < brink -> finger.y - brink; finger.y > tall - brink -> finger.y - (tall - brink); else -> 0f }
                    if (past != 0f) { scroll.scrollBy(past * 0.2f); target = slotAt(finger) }
                }
            }
            // Shelves down to the foot of the screen, whether books stand on them or not.
            val shelves = maxOf((books.size + perShelf - 1) / perShelf, kotlin.math.ceil((maxHeight + above - top) / shelfHeight).toInt(), 2)
            val seam = SkUi.color(SkRole.SHELF_SEAM)
            val wood = SkUi.color(SkRole.SHELF_PLANK)
            val edge = SkUi.color(SkRole.SHELF_EDGE)
            val shadow = SkUi.color(SkRole.SHELF_SHADOW)
            val bracket = SkUi.color(SkRole.SHELF_BRACKET)
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll).drawBehind {
                    drawWall(seam)
                    for (shelf in 0 until shelves) drawShelf(shelf, (shelfHeight * shelf + top + coverHeight).toPx(), plank.toPx(), shelfHeight.toPx(), wood, edge, shadow, bracket)
                },
            ) {
                for (shelf in 0 until shelves) {
                    val held = holding != null && books.indexOfFirst { it.key == holding }.let { it >= 0 && it / perShelf == shelf }
                    Box(Modifier.fillMaxWidth().height((if (shelf == 0) top else above) + coverHeight).zIndex(if (held) 1f else 0f)) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                            books.drop(shelf * perShelf).take(perShelf).forEachIndexed { column, book ->
                                androidx.compose.runtime.key(book.key) {
                                    val index = shelf * perShelf + column
                                    // The held book stands out a little; carried, it is drawn where the finger has it, not where it would stand.
                                    val mine = book.key == holding
                                    Box(
                                        Modifier.width(place).then(
                                            if (!mine) Modifier else Modifier.zIndex(1f).graphicsLayer {
                                                scaleX = 1.06f; scaleY = 1.06f
                                                if (from >= 0) {
                                                    translationX = (from % perShelf - index % perShelf) * placePx + carried.x
                                                    translationY = (from / perShelf - index / perShelf) * shelfPx + carried.y + (scroll.value - takenAt)
                                                }
                                            },
                                        ),
                                        contentAlignment = Alignment.BottomCenter,
                                    ) { book.cover() }
                                }
                            }
                        }
                        if (shelf == 1 && Library.loaded && photos.isEmpty()) EmptyShelf(actions)
                        if (shelf == 0 && found.isEmpty() && full.isNotBlank() && searched) Text(stringResource(R.string.sk_ui_search_none), color = SkUi.color(SkRole.PAGE_DATE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 24.dp))
                    }
                    Spacer(Modifier.height(plank))
                }
            }
        }
        if (adding) NewBookDialog { adding = false }
        renaming?.let { RenameBookDialog(it) { renaming = null } }
        naming?.let { NameJourneyDialog(it) { naming = null } }
        undoing?.let { n ->
            shiroikuma.hyakumanshunkan.sk.SkDialog(
                onDismiss = { undoing = null }, title = stringResource(R.string.book_delete), icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE), warns = true,
                buttons = {
                    SkPill(stringResource(R.string.sk_cancel)) { undoing = null }
                    SkPill(stringResource(R.string.book_delete), main = true, destructive = true) { Trips.delete(n); undoing = null }
                },
            ) { Text(stringResource(R.string.book_delete_ask, Trips.title(n, appLocale())), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }
        }
        deleting?.let { DeleteBookDialog(it) { deleting = null } }
        if (picking) {
            val start = AppState.int(AppState.DAY_START, 0)
            val days = remember(Library.revision, start) { Library.photos.filter { !it.hidden }.mapTo(HashSet()) { shiroikuma.hyakumanshunkan.diary.Diary.dayOf(it.taken, start) } }
            DatePick(days, onDismiss = { picking = false }) { day ->
                picking = false
                val photo = Library.photos.lastOrNull { !it.hidden && shiroikuma.hyakumanshunkan.diary.Diary.dayOf(it.taken, start) == day }
                openAt(0, day, photo?.id)
                // The book opened at a day of one's choosing offers to stay on the shelf.
                Nav.picked = day
            }
        }
        val exif = Indexer.exifProgress
        val focus = shiroikuma.hyakumanshunkan.index.Focus.progress
        val places = shiroikuma.hyakumanshunkan.index.Places.progress
        val status = when {
            Nav.searching -> stringResource(R.string.import_searching)
            exif != null -> stringResource(R.string.exif_progress, exif.first, exif.second)
            places != null -> stringResource(R.string.place_progress, places.first, places.second)
            focus != null -> stringResource(R.string.focus_progress, focus.first, focus.second)
            else -> null
        }
        if (status != null) {
            Text(status, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp))
        }
    }
}

/** The wall behind the shelves: boards lying across it, their seams and here and there a joint. */
private fun DrawScope.drawWall(seam: Color) {
    val board = 92.dp.toPx()
    val line = 1.dp.toPx()
    var row = 0
    var y = board * 0.6f
    while (y < size.height) {
        drawLine(seam, Offset(0f, y), Offset(size.width, y), line)
        val random = Random(row * 7919L + 13)
        repeat(1 + random.nextInt(2)) {
            val x = size.width * (0.08f + random.nextFloat() * 0.84f)
            drawLine(seam, Offset(x, y), Offset(x, minOf(y + board, size.height)), line)
        }
        y += board
        row++
    }
}

/**
 * One shelf, its top at [top]: the bracket it rests on, what it throws on the wall below it (a
 * shadow on a light wall, a glow on a black one), the board with its grain, and its lit front edge.
 */
private fun DrawScope.drawShelf(index: Int, top: Float, thickness: Float, pitch: Float, wood: Color, edge: Color, shadow: Color, bracket: Color) {
    val bottom = top + thickness
    // The bracket: a steel rail on the wall and the arm the board lies on.
    val rail = 7.dp.toPx()
    val brackets = if (size.width > 900.dp.toPx()) listOf(0.25f, 0.75f) else listOf(0.5f)
    brackets.forEach { at ->
        val x = size.width * at
        drawRect(bracket, Offset(x - rail / 2, bottom), Size(rail, pitch * 0.34f))
        drawRect(shadow.copy(alpha = 0.18f), Offset(x + rail / 2, bottom), Size(rail * 0.6f, pitch * 0.34f))
    }
    val fall = 26.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(shadow.copy(alpha = 0.34f), shadow.copy(alpha = 0f)), bottom, bottom + fall), Offset(0f, bottom), Size(size.width, fall))
    drawRect(wood, Offset(0f, top), Size(size.width, thickness))
    // The grain: thin streaks along the board, the same ones at every drawing.
    val random = Random(index * 104729L + 7)
    val streak = 1.dp.toPx()
    repeat((thickness / streak / 1.6f).toInt().coerceIn(3, 24)) {
        val y = top + thickness * (0.12f + random.nextFloat() * 0.8f)
        val from = size.width * random.nextFloat()
        val length = size.width * (0.08f + random.nextFloat() * 0.3f)
        drawLine(edge.copy(alpha = 0.16f + random.nextFloat() * 0.22f), Offset(from, y), Offset(minOf(from + length, size.width), y), streak)
    }
    val lit = 2.dp.toPx()
    drawRect(edge, Offset(0f, top), Size(size.width, lit))
    drawRect(shadow.copy(alpha = 0.3f), Offset(0f, bottom - lit), Size(size.width, lit))
}

/** A book on the shelf: the key it is known by in the order of the shelf, the words it is found by, and its cover. */
private class Stood(val key: String, val words: String,
    /** A journey's first day, counted from 1970-01-01; -1 for another book. */
    val first: Long = -1L, val cover: @Composable () -> Unit)

/** What letting go of a carried book does; set anew whenever the shelf is drawn, called from the gesture. */
private class Drop {
    var at: (String) -> Unit = {}

    /** The place on the shelves under a point of the screen. */
    var slot: (Offset) -> Int = { 0 }
}

/** Width to height of a book's cover. */
private const val COVER_SHAPE = 0.74f

/** The most books that stand on one shelf. */
private const val SHELF_BOOKS_MOST = 10

/** A cover is never narrower than this many dp, and never wider than this part of the shelf. */
private const val COVER_NARROWEST = 40f
private const val COVER_WIDEST = 0.8f

/** How many books stand on a shelf [width] dp wide when a cover is [cover] dp wide: each needs its width and a quarter of it as air. */
internal fun shelfBooks(width: Float, cover: Float): Int = (width / (cover * 1.25f)).toInt().coerceIn(1, SHELF_BOOKS_MOST)

/** A cover's title: the size of its letters as a part of the cover's width, and how many lines it may take. Tried in this order until the title fits. */
private val COVER_TITLE_STEPS = listOf(0.12f to 1, 0.1f to 1, 0.085f to 1, 0.07f to 2, 0.058f to 2)

@Composable
private fun Cover(title: String, count: String, cover: shiroikuma.hyakumanshunkan.data.Photo?, width: Dp, onRename: (() -> Unit)?, onDelete: (() -> Unit)?, onOff: (() -> Unit)?, menu: Boolean, onMenu: () -> Unit, onHold: () -> Unit, mark: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
    val frame = SkUi.dp(SkSize.COVER_FRAME)
    val px = with(LocalDensity.current) { width.roundToPx() }
    val shadow = SkUi.color(SkRole.SHELF_SHADOW)
    Column(
        Modifier.width(width).aspectRatio(COVER_SHAPE).shadow(14.dp, shape, ambientColor = shadow, spotColor = shadow).clip(shape).background(SkUi.color(SkRole.COVER_GROUND))
            .then(if (frame.value > 0f) Modifier.border(frame, SkUi.color(SkRole.COVER_FRAME), shape) else Modifier).combinedClickable(onLongClick = onHold, onClick = onClick),
    ) {
        // A book held and let go where it stands: its name and its end, where it was made by hand; one the diary made can only be taken off the shelf.
        // Held and carried, it is put somewhere else on the shelves.
        SkMenu(expanded = menu && (onRename != null || onDelete != null || onOff != null), onDismiss = onMenu) {
            if (onRename != null)
                SkMenuItem(stringResource(R.string.book_rename), { onMenu(); onRename.invoke() }, icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true)
            if (onDelete != null) SkMenuItem(stringResource(R.string.book_delete), { onMenu(); onDelete.invoke() }, icon = Icons.Rounded.DeleteForever, tint = SkRole.ICON_DELETE, opens = true, destructive = true)
            if (onOff != null) SkMenuItem(stringResource(R.string.book_off), { onMenu(); onOff.invoke() }, icon = Icons.Rounded.VisibilityOff, tint = SkRole.ICON_BLOCK)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = width * 0.08f, vertical = width * 0.07f)) {
            // The title in the room of one large line: smaller letters where it is long, and two lines of small ones where it is longer still.
            var step by remember(title) { mutableStateOf(0) }
            val (letters, lines) = COVER_TITLE_STEPS[step]
            Box(Modifier.fillMaxWidth().height(width * 0.17f), contentAlignment = Alignment.CenterStart) {
                // The text measures itself without the room's height in its way: only a title too wide for its lines counts as not fitting.
                Text(title, Modifier.wrapContentHeight(unbounded = true), color = SkUi.color(SkRole.COVER_TITLE), fontSize = (width.value * letters).sp, lineHeight = (width.value * 0.17f / lines).sp, fontFamily = pageFont(),
                    maxLines = lines, overflow = TextOverflow.Ellipsis, onTextLayout = { if (it.hasVisualOverflow && step < COVER_TITLE_STEPS.lastIndex) step++ })
            }
            Text(count, color = SkUi.color(SkRole.COVER_COUNT), fontSize = (width.value * 0.055f).sp, lineHeight = (width.value * 0.075f).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // A mark says what kind of book it is: a kept search, a day to be chosen.
        Box(Modifier.fillMaxWidth().weight(1f)) {
            if (cover != null) PhotoImage(cover, px, Modifier.fillMaxSize())
            else Box(Modifier.fillMaxSize().padding(frame).background(SkUi.color(SkRole.PAGE_PLACEHOLDER)))
            if (mark != null) Icon(mark, null, tint = SkUi.color(SkRole.ACCENT), modifier = Modifier.align(if (cover != null) Alignment.TopEnd else Alignment.Center)
                .padding(width * 0.04f).background(SkUi.color(SkRole.COVER_GROUND).copy(alpha = if (cover != null) 0.7f else 0f), CircleShape).padding(width * 0.03f).size(width * (if (cover != null) 0.14f else 0.3f)))
        }
    }
}

/** On the second shelf before the first photo: what the app does, and the way to a directory of photos. */
@Composable
private fun EmptyShelf(actions: ImportActions) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.shelf_empty), color = SkUi.color(SkRole.PAGE_DATE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 420.dp))
        Spacer(Modifier.height(16.dp))
        SkPill(stringResource(R.string.import_from_directory), main = true, icon = Icons.Rounded.FolderOpen, iconTint = SkUi.color(SkRole.ICON_SHARE), opens = true, onClick = actions.directory)
    }
}
