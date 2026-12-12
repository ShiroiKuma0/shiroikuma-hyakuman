package shiroikuma.hyakuman.ui

import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.VisibilityOff
import shiroikuma.hyakuman.sk.skIconFrame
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
import shiroikuma.hyakuman.sk.SkToast
import shiroikuma.hyakuman.R
import shiroikuma.hyakuman.data.Library
import shiroikuma.hyakuman.index.Indexer
import shiroikuma.hyakuman.sk.SkMenu
import shiroikuma.hyakuman.sk.SkMenuItem
import shiroikuma.hyakuman.sk.SkPill
import shiroikuma.hyakuman.sk.SkRole
import shiroikuma.hyakuman.sk.SkSize
import shiroikuma.hyakuman.sk.SkUi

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
    var naming by remember { mutableStateOf<Long?>(null) }
    var renaming by remember { mutableStateOf<shiroikuma.hyakuman.data.Book?>(null) }
    var deleting by remember { mutableStateOf<shiroikuma.hyakuman.data.Book?>(null) }
    val photos = Library.photos
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND))) {
        Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.app_name), color = SkUi.color(SkRole.BAR_TOP_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp,
                fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            // The views over the whole diary, and the search of what was written by hand.
            Box {
                Icon(Icons.Rounded.Explore, stringResource(R.string.view_menu), tint = SkUi.color(SkRole.ICON_BUTTON),
                    modifier = Modifier.skIconFrame().clip(CircleShape).clickable { views = true }.padding(10.dp).size(24.dp))
                SkMenu(expanded = views, onDismiss = { views = false }) {
                    SkMenuItem(stringResource(R.string.view_timeline), { views = false; Nav.view = 1 }, icon = Icons.Rounded.BarChart, tint = SkRole.ICON_VIEW, opens = true)
                    SkMenuItem(stringResource(R.string.view_calendar), { views = false; Nav.view = 2 }, icon = Icons.Rounded.CalendarMonth, tint = SkRole.ICON_VIEW, opens = true)
                    SkMenuItem(stringResource(R.string.view_years), { views = false; Nav.view = 3 }, icon = Icons.Rounded.ViewWeek, tint = SkRole.ICON_VIEW, opens = true)
                    SkMenuItem(stringResource(R.string.view_search), { views = false; Nav.view = 4 }, icon = Icons.Rounded.Search, tint = SkRole.ICON_CONTACT, opens = true)
                }
            }
            Icon(Icons.Rounded.LibraryAdd, stringResource(R.string.book_new), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.skIconFrame().clip(CircleShape).clickable { adding = true }.padding(10.dp).size(24.dp))
            Box {
                Icon(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.import_title), tint = SkUi.color(SkRole.ICON_BUTTON),
                    modifier = Modifier.skIconFrame().clip(CircleShape).clickable { menu = true }.padding(10.dp).size(24.dp))
                SkMenu(expanded = menu, onDismiss = { menu = false }) {
                    SkMenuItem(stringResource(R.string.import_from_camera), { menu = false; actions.camera() }, icon = Icons.Rounded.ImageSearch, tint = SkRole.ICON_VIEW)
                    SkMenuItem(stringResource(R.string.import_from_directory), { menu = false; actions.directory() }, icon = Icons.Rounded.FolderOpen, tint = SkRole.ICON_SHARE, opens = true)
                }
            }
            Icon(Icons.Rounded.Settings, stringResource(R.string.sk_ui_title), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.skIconFrame().clip(CircleShape).combinedClickable(onLongClick = onOpenUi, onClick = onOpenUi).padding(10.dp).size(24.dp))
        }
        // At the very first start the permission is asked for, so that the diary can fill itself.
        val context = LocalContext.current
        val placePass = shiroikuma.hyakuman.index.Places
        val askPlaces = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) Work.scope.launch { placePass.readAgain(context.applicationContext) }
        }
        LaunchedEffect(Library.loaded) {
            if (Library.loaded && !AppState.bool(AppState.PERMISSION_ASKED, false) && AppState.bool(AppState.SCAN_ON_START, true) && !Indexer.allowed(context)) {
                AppState.set(AppState.PERMISSION_ASKED, true)
                // Where the photos were taken is asked for in the same breath.
                AppState.set(AppState.PLACES_ASKED, true)
                actions.camera()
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
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.count { it.pressed } >= 2 && widest > 0f) {
                        val now = live ?: SkUi.dp(SkSize.COVER_WIDTH).value.coerceAtMost(widest * COVER_WIDEST)
                        live = (now * event.calculateZoom()).coerceIn(COVER_NARROWEST, widest * COVER_WIDEST)
                        // The shelf below neither scrolls nor takes a tap or a hold while two fingers are on it.
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
                // The width the fingers left is kept: it is "Cover width" of the UI page.
                live?.let { SkUi.setSize(SkSize.COVER_WIDTH, it.roundToInt()); live = null }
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
            val today = remember(Library.revision, java.time.LocalDate.now()) { Library.photosOf(shiroikuma.hyakuman.data.Book.OnThisDay).filter { !it.hidden } }
            val notes = Library.notes
            // The books the diary puts there by itself; each can be taken off the shelf, and put back on the UI page.
            val made = rememberShelf()
            val off = ShelfOff.all()
            val locale = appLocale()
            val Book = shiroikuma.hyakuman.data.Book
            fun dated(day: Long) = Captions.date(day * shiroikuma.hyakuman.diary.Diary.DAY_MS, locale) + " " + Captions.year(day * shiroikuma.hyakuman.diary.Diary.DAY_MS, locale)
            val own = ArrayList<@Composable () -> Unit>()
            if (made != null && made.count > 0) {
                val today1 = made.today
                if (today1 != null && ShelfOff.TODAY !in off) own += { Cover(stringResource(R.string.book_on_this_day), dated(today1), made.todayPhoto, coverWidth, null, null, onOff = { ShelfOff.set(ShelfOff.TODAY, true) }) { openAt(0, today1) } }
                if (today.isNotEmpty() && ShelfOff.YEARS !in off) own += { Cover(stringResource(R.string.book_years), stringResource(R.string.book_count, today.size), today.last(), coverWidth, null, null, onOff = { ShelfOff.set(ShelfOff.YEARS, true) }) { onOpenBook(Book.OnThisDay.id) } }
                val any = made.any
                if (any != null && ShelfOff.ANY !in off) own += { Cover(stringResource(R.string.book_any_day), dated(any), made.anyPhoto, coverWidth, null, null, onOff = { ShelfOff.set(ShelfOff.ANY, true) }) { openAt(0, any) } }
                if (ShelfOff.COASTER !in off) own += { Cover(stringResource(R.string.book_coaster), stringResource(R.string.book_count, made.count), made.coaster, coverWidth, null, null, onOff = { ShelfOff.set(ShelfOff.COASTER, true) }) { onOpenBook(Book.Coaster.id) } }
                if (Library.kept.isNotEmpty() && ShelfOff.KEPT !in off) own += { Cover(stringResource(R.string.book_kept), stringResource(R.string.book_pages, Library.kept.size), made.kept, coverWidth, null, null, onOff = { ShelfOff.set(ShelfOff.KEPT, true) }) { onOpenBook(Book.KeptPages.id) } }
                // A sticky note that is on photos has its book, unless one was made of it by hand.
                if (ShelfOff.NOTES !in off) made.notes.filter { (note, _, _) -> "n$note" !in off && further.none { it.kind == Book.NOTE && it.arg == note.toString() } }.forEach { (note, count, photo) ->
                    own += { Cover(noteLabel(note), stringResource(R.string.book_count, count), photo, coverWidth, null, null, onOff = { ShelfOff.set("n$note", true) }) { onOpenBook(Book.ofNote(note).id) } }
                }
            }
            val journeys = ArrayList<@Composable () -> Unit>()
            if (made != null && ShelfOff.JOURNEYS !in off) made.journeys.filter { "j${it.first.first}" !in off }.forEach { (journey, count, photo) ->
                // A journey carries the name it was given, or that of its places, with its dates below; without either, its dates.
                val named = journeyTitle(journey.first, locale)
                journeys += { Cover(named.ifEmpty { Captions.span(journey.first, journey.last, locale) }, if (named.isEmpty()) stringResource(R.string.book_count, count) else Captions.span(journey.first, journey.last, locale), photo, coverWidth, { naming = journey.first }, null, onOff = { ShelfOff.set("j${journey.first}", true) }) { onOpenBook(Book.ofJourney(journey.first, journey.last).id) } }
            }
            val books: List<@Composable () -> Unit> = if (!Library.loaded) emptyList() else listOf<@Composable () -> Unit>(
                { Cover(stringResource(R.string.book_all), stringResource(R.string.book_count, visible), cover, coverWidth, null, null) { if (visible > 0) onOpenBook(0) } },
            ) + own + further.map { book ->
                {
                    val own = remember(book.id, book.arg, Library.revision, notes) { Library.photosOf(book).filter { !it.hidden } }
                    Cover(book.name, stringResource(R.string.book_count, own.size), Library.photo(book.cover) ?: own.lastOrNull(), coverWidth, { renaming = book }, { deleting = book }) {
                        if (own.isNotEmpty()) onOpenBook(book.id) else SkToast.show(context.getString(R.string.book_empty))
                    }
                }
            } + journeys
            // Shelves down to the foot of the screen, whether books stand on them or not.
            val shelves = maxOf((books.size + perShelf - 1) / perShelf, kotlin.math.ceil((maxHeight + above - top) / shelfHeight).toInt(), 2)
            val seam = SkUi.color(SkRole.SHELF_SEAM)
            val wood = SkUi.color(SkRole.SHELF_PLANK)
            val edge = SkUi.color(SkRole.SHELF_EDGE)
            val shadow = SkUi.color(SkRole.SHELF_SHADOW)
            val bracket = SkUi.color(SkRole.SHELF_BRACKET)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).drawBehind {
                    drawWall(seam)
                    for (shelf in 0 until shelves) drawShelf(shelf, (shelfHeight * shelf + top + coverHeight).toPx(), plank.toPx(), shelfHeight.toPx(), wood, edge, shadow, bracket)
                },
            ) {
                for (shelf in 0 until shelves) {
                    Box(Modifier.fillMaxWidth().height((if (shelf == 0) top else above) + coverHeight)) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                            books.drop(shelf * perShelf).take(perShelf).forEach { book -> Box(Modifier.width(place), contentAlignment = Alignment.BottomCenter) { book() } }
                        }
                        if (shelf == 1 && Library.loaded && photos.isEmpty()) EmptyShelf(actions)
                    }
                    Spacer(Modifier.height(plank))
                }
            }
        }
        if (adding) NewBookDialog { adding = false }
        renaming?.let { RenameBookDialog(it) { renaming = null } }
        naming?.let { NameJourneyDialog(it) { naming = null } }
        deleting?.let { DeleteBookDialog(it) { deleting = null } }
        val exif = Indexer.exifProgress
        val focus = shiroikuma.hyakuman.index.Focus.progress
        val places = shiroikuma.hyakuman.index.Places.progress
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
private fun Cover(title: String, count: String, cover: shiroikuma.hyakuman.data.Photo?, width: Dp, onRename: (() -> Unit)?, onDelete: (() -> Unit)?, onOff: (() -> Unit)? = null, onClick: () -> Unit) {
    var held by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
    val frame = SkUi.dp(SkSize.COVER_FRAME)
    val px = with(LocalDensity.current) { width.roundToPx() }
    val shadow = SkUi.color(SkRole.SHELF_SHADOW)
    Column(
        Modifier.width(width).aspectRatio(COVER_SHAPE).shadow(14.dp, shape, ambientColor = shadow, spotColor = shadow).clip(shape).background(SkUi.color(SkRole.COVER_GROUND))
            .then(if (frame.value > 0f) Modifier.border(frame, SkUi.color(SkRole.COVER_FRAME), shape) else Modifier).combinedClickable(onLongClick = { if (onRename != null || onOff != null) held = true }, onClick = onClick),
    ) {
        // Holding a book that was made by hand: its name, and its end. One the diary made can only be taken off the shelf.
        SkMenu(expanded = held, onDismiss = { held = false }) {
            if (onRename != null)
                SkMenuItem(stringResource(R.string.book_rename), { held = false; onRename.invoke() }, icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true)
            if (onDelete != null) SkMenuItem(stringResource(R.string.book_delete), { held = false; onDelete.invoke() }, icon = Icons.Rounded.DeleteForever, tint = SkRole.ICON_DELETE, opens = true, destructive = true)
            if (onOff != null) SkMenuItem(stringResource(R.string.book_off), { held = false; onOff.invoke() }, icon = Icons.Rounded.VisibilityOff, tint = SkRole.ICON_BLOCK)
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
        if (cover != null) PhotoImage(cover, px, Modifier.fillMaxWidth().weight(1f))
        else Box(Modifier.fillMaxWidth().weight(1f).padding(frame).background(SkUi.color(SkRole.PAGE_PLACEHOLDER)))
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
