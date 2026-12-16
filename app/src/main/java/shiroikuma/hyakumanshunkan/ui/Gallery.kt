package shiroikuma.hyakumanshunkan.ui

import androidx.activity.compose.BackHandler
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Close
import shiroikuma.hyakumanshunkan.sk.SkMenu
import shiroikuma.hyakumanshunkan.sk.SkMenuItem
import shiroikuma.hyakumanshunkan.sk.SkMenuToggle
import shiroikuma.hyakumanshunkan.sk.SkToast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LabelOff
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import shiroikuma.hyakumanshunkan.sk.skPillFrame
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diary.Diary
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.ToggleRow
import shiroikuma.hyakumanshunkan.sk.noteSp
import shiroikuma.hyakumanshunkan.sk.skIconFrame
import shiroikuma.hyakumanshunkan.sk.skPillShape

/**
 * What the gallery is at: how it is set — kept in the preferences, so that it travels in Export /
 * Import — and, while the app lives, what it shows, which headings are shut and what the viewer
 * goes through when a photo of it is looked at.
 */
object Gallery {
    /** The gallery's number among the views of [Nav.view]. */
    const val VIEW = 6

    /** The side of a square in the gallery, and in the stream of photos and journeys, in dp: two fingers change it. */
    const val CELL = "gallery_cell"
    const val STREAM_CELL = "stream_cell"

    /** What the photos stand under: 0 their day, 1 their month, 2 their year, 3 nothing. */
    const val GROUP = "gallery_group"

    /** 0 newest first, 1 oldest first. */
    const val ORDER = "gallery_order"

    /** A photo fills its square; otherwise it is whole in it. */
    const val SQUARE = "gallery_square"

    /** 0 photos and videos, 1 photos, 2 videos. */
    const val KIND = "gallery_kind"

    /** The photos that are hidden from the pages are here too. */
    const val HIDDEN = "gallery_hidden"

    /** What stands where no source is open: 0 every photo, 1 the albums of the diary, 2 the directories outside it. */
    var page by mutableStateOf(0)

    /**
     * What is looked at: null every photo of the diary; "d:" and a directory, the diary's photos
     * that lie in it; "s:" and an address, a directory outside the diary; "b:" and a number, a book.
     */
    var source by mutableStateOf<String?>(null)

    /** The pictures lie on the desk, not in squares. */
    var desk by mutableStateOf(false)

    /** The headings that were shut, by their keys. */
    var shut by mutableStateOf<Set<String>>(emptySet())

    /** The words the photos are searched by ([shiroikuma.hyakumanshunkan.seek.Seek]); empty shows them all. */
    var query by mutableStateOf("")

    /** The pictures that were marked, by a long touch: what is done with them stands at the head. */
    var picked by mutableStateOf<Set<Long>>(emptySet())

    /** The photos the gallery shows, in its order: the viewer goes through them. */
    @Volatile var photos: List<Photo> = emptyList()

    val grid = LazyGridState()
    val albumList = LazyGridState()

    /** Opens the gallery at [source], as squares or as the desk — which begins empty. */
    fun open(source: String?, desk: Boolean) {
        if (this.source != source) picked = emptySet()
        this.source = source
        this.desk = desk
        if (desk) DeskState.shuffle()
        if (source == null && desk) page = 0
        Nav.view = VIEW
    }
}

private sealed class Cell(val key: String) {
    /** A heading: the first moment and the day of what stands under it. */
    class Head(key: String, val taken: Long, val day: Long, val count: Int, val shut: Boolean) : Cell(key)
    class Shot(val photo: Photo) : Cell("p${photo.id}")

    /** The heading over what the names and tags of a search perhaps show. */
    object Perhaps : Cell("perhaps")

    /** A photo that perhaps shows what was searched for: ✓ makes it an example, ✗ a counter-example. */
    class Maybe(val perhaps: shiroikuma.hyakumanshunkan.seek.Seek.Perhaps) : Cell("q${perhaps.photo.id}")
}

private class Seen(val source: String?, val all: List<Photo>, val cells: List<Cell>, val photos: Int, val videos: Int)
private class Album(val dir: String, val count: Int, val cover: Photo)

/** What is shown, by how it stands to the diary: the new pictures, those that were left out on the selection screen, and those that are in it. */
private class Standing(val fresh: List<Photo>, val ignored: List<Photo>, val held: List<Photo>)

private sealed class Entry(val key: String) {
    class Title(val text: Int, val note: Int = 0) : Entry("t$text")
    class Diary(val album: Album) : Entry("d:" + album.dir)
    class Outside(val tree: String) : Entry("s:$tree")
    object Add : Entry("add")
}

private fun kept(photos: List<Photo>, kind: Int, hidden: Boolean): List<Photo> = photos.filter { (hidden || !it.hidden) && (kind == 0 || (kind == 2) == it.video) }

/** The diary's photos that lie in [dir], and below it where its album is set so. */
private fun inAlbum(dir: String): List<Photo> {
    val deep = Sources.deepAlbum(dir)
    return Library.photos.filter { it.dir == dir || (deep && it.dir.startsWith("$dir/")) }
}

/** The diary's photos with the pictures of [source] that are not in the diary yet among them, oldest first. */
private fun withFresh(photos: List<Photo>, source: String?): List<Photo> = Fresh.of(source).let { fresh -> if (fresh.isEmpty()) photos else (photos + fresh).sortedBy { it.taken } }

/** The photos of a source, oldest first. Never on the main thread: a directory outside the diary is read here. */
private fun sourcePhotos(context: android.content.Context, source: String?): List<Photo> = when {
    source == null -> withFresh(Library.photos, source)
    source.startsWith("d:") -> withFresh(inAlbum(source.drop(2)), source)
    source.startsWith("b:") -> Library.photosOf(Library.book(source.drop(2).toLongOrNull() ?: 0L))
    else -> Sources.read(context, source.drop(2))
}

/** The marked pictures of a directory outside the diary are taken into the diary — those that are not in it yet. */
fun importPicked(context: android.content.Context, ids: Collection<Long>) {
    val app = context.applicationContext
    Work.scope.launch {
        val fresh = Sources.fresh(ids)
        if (fresh.isEmpty()) SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.import_nothing_new)) else Work.takeIn(app, fresh, fresh)
    }
}

/**
 * The gallery: the photos of the diary, of one of its albums, of a book or of a directory outside
 * the diary — as squares under the headings of their days, months or years, or shuffled on the
 * desk. Two fingers make the squares larger and smaller; the handle at the edge goes through the
 * years. "Albums" lists the directories.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val locale = appLocale()
    val group = AppState.int(Gallery.GROUP, 0)
    val oldest = AppState.int(Gallery.ORDER, 0) == 1
    val square = AppState.bool(Gallery.SQUARE, true)
    val kind = AppState.int(Gallery.KIND, 0)
    val hidden = AppState.bool(Gallery.HIDDEN, true)
    val source = Gallery.source
    val page = Gallery.page
    val listing = page != 0 && source == null
    val outside = source?.startsWith("s:") == true
    val desk = Gallery.desk
    val shut = Gallery.shut
    val picked = Gallery.picked
    val revision = Library.revision
    val reread = Sources.revision
    val deepAlbums = AppState.string(Sources.DEEP_ALBUMS)
    val shallow = AppState.string(Sources.SHALLOW)
    var setting by remember { mutableStateOf(false) }
    // The icon at the head whose hold asks what it does: its name, its icon and what it says.
    var about by remember { mutableStateOf<Triple<Int, androidx.compose.ui.graphics.vector.ImageVector, Int>?>(null) }
    // 白い熊 写真掃除 is there to be handed a directory.
    val soji = remember { Soji.installed(context) }
    val today = remember { java.time.LocalDate.now().toEpochDay() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) {
            // The grant is kept, so that the directory can still be read after a restart.
            runCatching { context.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            Sources.add(tree.toString())
        }
    }

    // A directory outside the diary whose grant is missing — the diary was restored into a new installation — is asked for again, by itself.
    var ungranted by remember { mutableStateOf<String?>(null) }
    val regrant = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val was = ungranted
        ungranted = null
        if (tree != null && was != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            Sources.allowedAgain(was, tree.toString())
            if (Gallery.source == "s:$was") Gallery.source = "s:$tree"
        }
    }
    LaunchedEffect(source, reread) {
        val tree = source?.takeIf { it.startsWith("s:") }?.drop(2)
        ungranted = tree?.takeIf { !Sources.granted(context, it) }
    }
    ungranted?.let { tree ->
        SkDialog(onDismiss = { ungranted = null }, title = stringResource(R.string.grant_title), icon = Icons.Rounded.Folder, iconTint = SkUi.color(SkRole.ICON_SHARE),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { ungranted = null }
                SkPill(stringResource(R.string.grant_choose), main = true, opens = true) {
                    Nav.keepPages = true
                    // The system's picker opens at the directory itself, where it can.
                    val at = runCatching { android.provider.DocumentsContract.buildDocumentUriUsingTree(android.net.Uri.parse(tree), android.provider.DocumentsContract.getTreeDocumentId(android.net.Uri.parse(tree))) }.getOrNull()
                    if (runCatching { regrant.launch(at) }.isFailure) ungranted = null
                }
            }) { Text(stringResource(R.string.grant_note, Sources.called("s:$tree")), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }
    }

    val query = Gallery.query
    // While a search is shown it fills in as photos are read for it.
    val sought = if (query.isBlank()) 0 else shiroikuma.hyakumanshunkan.seek.Seek.revision
    val taught = if (query.isBlank()) null else Library.tagged
    val found by produceState<Seen?>(null, revision, reread, group, oldest, kind, hidden, source, shut, deepAlbums, shallow, Trips.revision, listing, Fresh.revision, query, sought, taught) {
        if (listing) return@produceState
        value = offMain {
            val base = kept(sourcePhotos(context.applicationContext, source), kind, hidden).let { if (oldest) it else it.asReversed() }
            val all = shiroikuma.hyakumanshunkan.seek.Seek.find(context, base, query) ?: base
            // What the names and tags searched for perhaps show besides, the closest first.
            val ids = all.mapTo(HashSet()) { it.id }
            val maybe = if (query.isBlank()) emptyList() else shiroikuma.hyakumanshunkan.seek.Seek.perhaps(context, base, query).filter { it.photo.id !in ids }
            Gallery.photos = all + maybe.map { it.photo }
            val cells = ArrayList<Cell>(all.size + 64)
            if (group == 3) all.forEach { cells += Cell.Shot(it) }
            else {
                fun key(photo: Photo): String {
                    val day = Math.floorDiv(photo.taken, Diary.DAY_MS)
                    return when (group) { 0 -> "d$day"; 1 -> "m" + Diary.monthOf(day); else -> "y" + java.time.LocalDate.ofEpochDay(day).year }
                }
                all.groupBy { key(it) }.forEach { (key, own) ->
                    cells += Cell.Head(key, own.first().taken, Math.floorDiv(own.first().taken, Diary.DAY_MS), own.size, key in shut)
                    if (key !in shut) own.forEach { cells += Cell.Shot(it) }
                }
            }
            if (maybe.isNotEmpty()) { cells += Cell.Perhaps; maybe.forEach { cells += Cell.Maybe(it) } }
            Seen(source, all, cells, all.count { !it.video }, all.count { it.video })
        }
    }
    // What was read for another source is not this one's.
    val shown = found?.takeIf { it.source == source }
    // A search that found something and stood for a while is among the latest searches.
    LaunchedEffect(query, shown?.all?.isNotEmpty()) { if (query.isNotBlank() && shown?.all?.isNotEmpty() == true) { kotlinx.coroutines.delay(3000); SeekShelf.remember(query) } }
    // The files of what is shown that could have a better name.
    val rules = Names.rules()
    val here = source ?: ""
    // Whatever is entered is looked at anew, and again when the app is in front again: the system's index for the diary's own
    // directories, the directory itself for one outside the diary. What is shown stays until something else was found.
    val returned = Nav.returned
    LaunchedEffect(source, listing, returned, reread) {
        if (!listing && (source == null || source.startsWith("d:"))) withContext(Dispatchers.IO) { Fresh.look(context.applicationContext) }
    }
    LaunchedEffect(source, listing, returned) {
        if (!listing && source != null && source.startsWith("s:")) withContext(Dispatchers.IO) { runCatching { Sources.refresh(context.applicationContext, source.drop(2)) } }
    }
    // The pictures among the diary's own that are not in it yet.
    // Those that were neither taken in nor left out on the selection screen are new; those left out there are remembered as that.
    val standing by produceState(Standing(emptyList(), emptyList(), emptyList()), shown, revision) {
        value = if (shown == null || shown.source?.startsWith("b:") == true) Standing(emptyList(), emptyList(), emptyList()) else offMain {
            val inDiary = Library.files()
            val seen = Library.seen(context.applicationContext)
            val (held, loose) = shown.all.partition { it.id > 0 || Library.file(it.dir, it.name) in inDiary }
            val (left, new) = loose.partition { it.uri in seen || Library.file(it.dir, it.name) in seen }
            Standing(new, left, held)
        }
    }
    val fresh = standing.fresh
    val freshIds = remember(fresh) { fresh.mapTo(HashSet()) { it.id } }
    val proposed by produceState<List<shiroikuma.hyakumanshunkan.diary.NameFix.Proposal>?>(null, shown, rules) {
        if (shown != null) value = offMain { Names.propose(shown.all, shown.source, rules) }.also { if (Names.at == here) Names.last = it }
    }
    // Back from the viewer, the list stands as it was left until it has been reckoned anew.
    val fixes = proposed ?: Names.last.takeIf { Names.at == here } ?: emptyList()
    // The list holds every file that can be renamed, or the new pictures alone where it was opened for them.
    val only = Names.only
    val listed = remember(fixes, only) { if (only == null) fixes else fixes.filter { it.id in only } }
    val naming = Names.at == here && !listing && !desk && listed.isNotEmpty()
    // The list shuts when nothing is left in it.
    LaunchedEffect(proposed, listed) { if (proposed != null && listed.isEmpty() && Names.at == here) Names.at = null }
    val trees = Sources.trees()
    val pills = Sources.pills()
    // The source, by its key, that is being given a name.
    var renaming by remember { mutableStateOf<String?>(null) }
    val entries by produceState<List<Entry>?>(null, revision, kind, hidden, deepAlbums, trees, pills, page) {
        value = offMain {
            val diary = kept(Library.photos, kind, hidden).map { it.dir }.distinct().map { dir -> kept(inAlbum(dir), kind, hidden).let { Album(dir, it.size, it.last()) } }.sortedByDescending { it.count }
                .let { all -> all.sortedBy { album -> pills.indexOf("d:" + album.dir).let { if (it < 0) Int.MAX_VALUE else it } } }
            buildList<Entry> {
                if (page == 1) {
                    if (diary.isNotEmpty()) add(Entry.Title(R.string.gallery_diary_albums))
                    diary.forEach { add(Entry.Diary(it)) }
                } else {
                    add(Entry.Title(R.string.gallery_dirs, R.string.gallery_dirs_note))
                    trees.sortedBy { tree -> pills.indexOf("s:$tree").let { if (it < 0) Int.MAX_VALUE else it } }.forEach { add(Entry.Outside(it)) }
                    add(Entry.Add)
                }
            }
        }
    }

    // Out of an album, back to the albums; out of a book's photos, back to the book.
    fun leave() {
        val book = source?.startsWith("b:") == true
        Gallery.source = null
        Gallery.picked = emptySet()
        if (book || source == null) onBack()
    }
    BackHandler(source != null) { leave() }
    BackHandler(naming) { Names.at = null }
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND))) {
        Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.sk_back), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.skIconFrame().clip(CircleShape).clickable { leave() }.padding(10.dp).size(24.dp))
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                val title = when {
                    listing -> stringResource(if (page == 1) R.string.gallery_albums else R.string.gallery_directories)
                    source == null -> stringResource(if (desk) R.string.desk_title else R.string.gallery_title)
                    source.startsWith("b:") -> bookTitle(Library.book(source.drop(2).toLongOrNull() ?: 0L))
                    else -> Sources.called(source)
                }
                Text(title, color = SkUi.color(SkRole.BAR_TOP_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp,
                    fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!listing && shown != null) Text(
                    when {
                        shown.videos == 0 -> stringResource(R.string.book_count, shown.photos)
                        shown.photos == 0 -> stringResource(R.string.gallery_videos, shown.videos)
                        else -> stringResource(R.string.gallery_totals, shown.photos, shown.videos)
                    },
                    color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (!listing) {
                // The same photos as squares or on the desk; the desk begins empty.
                // An album or a directory outside the diary is one directory, which 白い熊 写真掃除 cleans.
                if (soji && source != null && Soji.offered(source)) HeadIcon(Icons.Rounded.CleaningServices, R.string.soji_clean, { about = Triple(R.string.soji_clean, Icons.Rounded.CleaningServices, R.string.gallery_about_soji) }) { Soji.open(context, source) }
                if (desk) HeadIcon(Icons.Rounded.Shuffle, R.string.desk_shuffle, { about = Triple(R.string.desk_shuffle, Icons.Rounded.Shuffle, R.string.gallery_about_shuffle) }) { DeskState.shuffle() }
                if (desk) HeadIcon(Icons.Rounded.GridView, R.string.gallery_squares, { about = Triple(R.string.gallery_squares, Icons.Rounded.GridView, R.string.gallery_about_squares) }) { Gallery.desk = false }
                else HeadIcon(Icons.Rounded.Style, R.string.desk_title, { about = Triple(R.string.desk_title, Icons.Rounded.Style, R.string.shelf_about_desk) }) { DeskState.shuffle(); Gallery.desk = true }
            }
            if (desk) HeadIcon(Icons.Rounded.Tune, R.string.desk_settings, { about = Triple(R.string.desk_settings, Icons.Rounded.Tune, R.string.desk_about_settings) }) { setting = true }
            else HeadIcon(Icons.Rounded.Tune, R.string.gallery_settings, { about = Triple(R.string.gallery_settings, Icons.Rounded.Tune, R.string.gallery_about_settings) }) { setting = true }
        }
        // The two that belong to the screen — every photo, the albums — stand first, as round buttons, and stay; after a line come
        // the pills of the sources that were given one, pushed to the side where they are many.
        Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(start = 8.dp, end = 0.dp).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Each with its icon and its name; the one that is open has the thick frame.
            @Composable
            fun Round(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, tint: SkRole, on: Boolean, onClick: () -> Unit) =
                SkPill(stringResource(label), Modifier.padding(end = 6.dp), main = on, icon = icon, iconTint = SkUi.color(tint), onClick = onClick)
            Round(Icons.Rounded.PhotoLibrary, R.string.gallery_all, SkRole.ICON_VIEW, page == 0 && source == null) { Gallery.page = 0; Gallery.source = null; Gallery.picked = emptySet() }
            Round(Icons.Rounded.PhotoAlbum, R.string.gallery_albums, SkRole.ICON_SHARE, page == 1 && source == null) { Gallery.page = 1; Gallery.source = null; Gallery.picked = emptySet() }
            Round(Icons.Rounded.Folder, R.string.gallery_directories, SkRole.ICON_SHARE, page == 2 && source == null) { Gallery.page = 2; Gallery.source = null; Gallery.picked = emptySet() }
            if (pills.isNotEmpty()) Box(Modifier.padding(horizontal = 8.dp).size(1.dp, 30.dp).background(SkUi.color(SkRole.LIST_DIVIDER)))
            SourcePills(pills, source, Modifier.weight(1f), onRename = { renaming = it }) { key ->
                if (source != key) { Gallery.picked = emptySet(); if (desk) DeskState.shuffle() }
                Gallery.source = key
            }
        }
        if (!listing) {
            SeekField(query, { Gallery.query = it })
            SeekLine()
        }
        if (listing) {
            val all = entries ?: return@Column
            val side = 150.dp
            val px = with(LocalDensity.current) { side.roundToPx() }
            var menuFor by remember { mutableStateOf<String?>(null) }
            LazyVerticalGrid(GridCells.Adaptive(side), Modifier.fillMaxSize().padding(horizontal = 6.dp), state = Gallery.albumList) {
                items(all, key = { it.key }, span = { if (it is Entry.Title || it is Entry.Add) GridItemSpan(maxLineSpan) else GridItemSpan(1) }, contentType = { it::class }) { entry ->
                    when (entry) {
                        is Entry.Title -> Column(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 12.dp, bottom = 2.dp)) {
                            Text(stringResource(entry.text), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight.Bold)
                            if (entry.note != 0) Text(stringResource(entry.note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 2.dp))
                        }
                        is Entry.Add -> Row(Modifier.fillMaxWidth().padding(6.dp)) {
                            SkPill(stringResource(R.string.gallery_add_dir), main = true, opens = true, icon = Icons.Rounded.CreateNewFolder, iconTint = SkUi.color(SkRole.ICON_SHARE)) { Nav.keepPages = true; runCatching { picker.launch(null) } }
                        }
                        is Entry.Diary -> AlbumTile(Sources.called(entry.key), stringResource(R.string.book_count, entry.album.count), entry.album.cover, px, onHold = { menuFor = entry.key }, onClick = { Gallery.source = entry.key }) {
                            SkMenu(expanded = menuFor == entry.key, onDismiss = { menuFor = null }) {
                                SkMenuToggle(stringResource(R.string.gallery_pill), entry.key in pills, { Sources.setPill(entry.key, it) }, icon = Icons.Rounded.Label)
                                SkMenuToggle(stringResource(R.string.gallery_deep), Sources.deepAlbum(entry.album.dir), { Sources.setDeepAlbum(entry.album.dir, it) }, icon = Icons.Rounded.AccountTree)
                                SkMenuItem(stringResource(R.string.book_rename), { menuFor = null; renaming = entry.key }, icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true)
                                if (soji) SkMenuItem(stringResource(R.string.soji_clean), { menuFor = null; Soji.open(context, entry.key) }, icon = Icons.Rounded.CleaningServices, tint = SkRole.ICON_CALL, opens = true)
                            }
                        }
                        is Entry.Outside -> {
                            val tree = entry.tree
                            val read by produceState<List<Photo>?>(null, tree, reread, shallow, kind) { value = offMain { kept(Sources.read(context.applicationContext, tree), kind, true) } }
                            AlbumTile(Sources.called(entry.key), read?.let { stringResource(R.string.book_count, it.size) } ?: stringResource(R.string.gallery_reading), read?.lastOrNull(), px,
                                onHold = { menuFor = entry.key }, onClick = { Gallery.source = entry.key }) {
                                SkMenu(expanded = menuFor == entry.key, onDismiss = { menuFor = null }) {
                                    SkMenuToggle(stringResource(R.string.gallery_pill), entry.key in pills, { Sources.setPill(entry.key, it) }, icon = Icons.Rounded.Label)
                                    SkMenuToggle(stringResource(R.string.gallery_deep), Sources.deep(tree), { Sources.setDeep(tree, it) }, icon = Icons.Rounded.AccountTree)
                                    SkMenuItem(stringResource(R.string.book_rename), { menuFor = null; renaming = entry.key }, icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true)
                                if (soji) SkMenuItem(stringResource(R.string.soji_clean), { menuFor = null; Soji.open(context, entry.key) }, icon = Icons.Rounded.CleaningServices, tint = SkRole.ICON_CALL, opens = true)
                                    SkMenuItem(stringResource(R.string.gallery_to_diary), {
                                        menuFor = null
                                        // The diary's own import: what is not in the diary yet is offered, and chosen from.
                                        Work.scope.launch {
                                            val fresh = Sources.fresh(Sources.read(context.applicationContext, tree).map { it.id })
                                            if (fresh.isNotEmpty()) Nav.offered = fresh else SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(context.applicationContext).getString(R.string.import_nothing_new))
                                        }
                                    }, icon = Icons.Rounded.AddPhotoAlternate, tint = SkRole.ICON_CALL, opens = true)
                                    SkMenuItem(stringResource(R.string.gallery_reread), { menuFor = null; Sources.again(tree) }, icon = Icons.Rounded.Refresh, tint = SkRole.ICON_VIEW)
                                    SkMenuItem(stringResource(R.string.gallery_drop_dir), { menuFor = null; Sources.drop(tree) }, icon = Icons.Rounded.PlaylistRemove, tint = SkRole.ICON_BLOCK)
                                }
                            }
                        }
                    }
                }
            }
            return@Column
        }
        if (shown == null) { if (outside) Text(stringResource(R.string.gallery_reading), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.padding(24.dp)); return@Column }
        val cells = shown.cells
        if (shown.all.isEmpty() && shown.cells.isEmpty()) { Text(stringResource(if (query.isBlank()) R.string.stream_none else R.string.seek_none), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.padding(24.dp)); return@Column }
        if (desk) { Desk(shown.all); return@Column }
        if (naming) { NamesList(listed); return@Column }
        // Pictures are marked by a long touch; what is done with the marked ones stands at the head.
        if (picked.isNotEmpty()) Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 12.dp).padding(bottom = 8.dp)) {
            Text(stringResource(R.string.gallery_picked, picked.size), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(bottom = 6.dp))
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val other = SkUi.color(SkRole.ICON_CONTACT)
                val one = picked.singleOrNull()
                if (picked.any { it < 0 }) SkPill(stringResource(R.string.gallery_to_diary), main = true, icon = Icons.Rounded.AddPhotoAlternate, iconTint = SkUi.color(SkRole.ICON_CALL)) { importPicked(context, picked.filter { it < 0 }); Gallery.picked = emptySet() }
                SkPill(stringResource(R.string.file_share), opens = true, icon = Icons.Rounded.Share, iconTint = SkUi.color(SkRole.ICON_SHARE)) { FileOps.share(context, picked.mapNotNull { anyPhoto(it) }) }
                if (one != null) SkPill(stringResource(R.string.menu_info), opens = true, icon = Icons.Rounded.Info, iconTint = other) { Actions.info = one }
                // Names and tags are kept by photos of the diary: one photo opens its faces too, several are tagged together.
                val ours = picked.filter { it > 0 }
                if (ours.isNotEmpty()) SkPill(stringResource(R.string.tag_title), opens = true, icon = Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_CALL)) {
                    if (ours.size == 1) Actions.tagging = ours[0] else Actions.taggingMany = ours
                }
                // While a search is shown: the marked photos are not what one of its words says.
                if (Gallery.query.isNotBlank() && ours.isNotEmpty()) queryWords(Gallery.query).forEach { w ->
                    val said = stringResource(R.string.seek_refused, ours.size, w)
                    SkPill(stringResource(R.string.seek_not, w), destructive = true, icon = Icons.Rounded.Close, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE)) {
                        refuseWord(context, ours.mapNotNull { Library.photo(it) }, w, said); Gallery.picked = emptySet()
                    }
                }
                if (one != null) SkPill(stringResource(R.string.file_rename), opens = true, icon = Icons.Rounded.DriveFileRenameOutline, iconTint = other) { FileOps.start(FileOps.RENAME, picked) }
                SkPill(stringResource(R.string.file_move), opens = true, icon = Icons.AutoMirrored.Rounded.DriveFileMove, iconTint = other) { FileOps.start(FileOps.MOVE, picked) }
                TargetPills({ picked })
                AddTargetPill()
                SkPill(stringResource(R.string.file_copy), opens = true, icon = Icons.Rounded.FileCopy, iconTint = other) { FileOps.start(FileOps.COPY, picked) }
                SkPill(stringResource(R.string.menu_delete), opens = true, destructive = true, icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.ICON_DELETE)) { FileOps.start(FileOps.DELETE, picked) }
                SkPill(stringResource(R.string.stream_unmark), icon = Icons.Rounded.Deselect, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { Gallery.picked = emptySet() }
            }
        }
        UndoMoveBox()
        NamesBox(fixes.size) { Names.open(here, fixes) }
        FreshBox(fresh, standing.ignored, standing.held, source == null, fixes) { ids -> Names.open(here, fixes, ids) }
        // Another source has its own place in its list, forgotten when it is left.
        val state = if (source == null) Gallery.grid else remember(source) { LazyGridState() }
        PinchGrid(state, Gallery.CELL, 104, cells.size, label = { i ->
            when (val cell = cells.getOrNull(i)) { is Cell.Head -> cell.taken; is Cell.Shot -> cell.photo.taken; else -> null }?.let { Captions.monthYear(it, locale) }
        }) { columns, px, side ->
            LazyVerticalGrid(GridCells.Fixed(columns), Modifier.fillMaxSize(), state = state) {
                items(cells, key = { it.key }, span = { if (it is Cell.Shot || it is Cell.Maybe) GridItemSpan(1) else GridItemSpan(maxLineSpan) }, contentType = { it::class }) { cell ->
                    when (cell) {
                        is Cell.Head -> Row(
                            Modifier.fillMaxWidth().clickable { Gallery.shut = if (cell.shut) Gallery.shut - cell.key else Gallery.shut + cell.key }.padding(start = 8.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (cell.shut) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess, null, tint = SkUi.color(SkRole.ICON_BUTTON), modifier = Modifier.size(22.dp))
                            Text(
                                when (group) {
                                    0 -> when (cell.day) { today -> stringResource(R.string.gallery_today); today - 1 -> stringResource(R.string.gallery_yesterday); else -> Captions.fullDate(cell.taken, locale) }
                                    1 -> Captions.monthYear(cell.taken, locale)
                                    else -> Captions.year(cell.taken, locale)
                                },
                                color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp).weight(1f),
                            )
                            Text(stringResource(R.string.book_count, cell.count), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                        }
                        is Cell.Perhaps -> Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 18.dp, bottom = 6.dp)) {
                            Text(stringResource(R.string.tag_perhaps), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.tag_perhaps_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 2.dp))
                        }
                        is Cell.Maybe -> {
                            val p = cell.perhaps
                            fun answer(yes: Boolean) = Work.scope.launch {
                                p.tags.forEach { tag ->
                                    val face = if (tag.kind == shiroikuma.hyakumanshunkan.seek.Teach.PERSON) p.face else -1
                                    if (tag.kind != shiroikuma.hyakumanshunkan.seek.Teach.PERSON || face >= 0) Library.setTagged(context.applicationContext, tag.name, tag.kind, p.photo.id, face, yes)
                                }
                            }
                            Box(Modifier.aspectRatio(1f).padding(1.dp).combinedClickable(onLongClick = {}) { Nav.viewer = p.photo.id }) {
                                PhotoImage(p.photo, px, Modifier.fillMaxSize(), crop = square)
                                if (p.photo.video) PlayMark(Modifier.align(Alignment.Center), side * 0.32f)
                                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(SkUi.color(SkRole.GROUND).copy(alpha = 0.6f)), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    Icon(Icons.Rounded.Check, stringResource(R.string.tag_yes), tint = SkUi.color(SkRole.ACCENT), modifier = Modifier.clip(CircleShape).clickable { answer(true) }.padding(4.dp).size(side * 0.22f))
                                    Icon(Icons.Rounded.Close, stringResource(R.string.tag_no), tint = SkUi.color(SkRole.ICON_BLOCK), modifier = Modifier.clip(CircleShape).clickable { answer(false) }.padding(4.dp).size(side * 0.22f))
                                }
                            }
                        }
                        is Cell.Shot -> {
                            val id = cell.photo.id
                            val marked = id in picked
                            fun mark() { Gallery.picked = if (marked) Gallery.picked - id else Gallery.picked + id }
                            Box(
                                Modifier.aspectRatio(1f).padding(1.dp).then(if (marked) Modifier.border(4.dp, SkUi.color(SkRole.SELECT_ON)).padding(4.dp) else Modifier)
                                    .combinedClickable(onLongClick = { mark() }) { if (picked.isNotEmpty()) mark() else Nav.viewer = id },
                            ) {
                                PhotoImage(cell.photo, px, Modifier.fillMaxSize().alpha(if (cell.photo.hidden) 0.45f else 1f), crop = square)
                                if (cell.photo.video) PlayMark(Modifier.align(Alignment.Center), side * 0.32f)
                                // Not in the diary yet, among photos that are: a dot in the accent colour.
                                // New — neither in the diary nor left out of it yet: a dot in the accent colour. What was left out stands there without a mark.
                                if (id in freshIds) Box(Modifier.align(Alignment.TopStart).padding(4.dp).size(side * 0.13f).clip(CircleShape).background(SkUi.color(SkRole.GROUND)).padding(2.dp).clip(CircleShape).background(SkUi.color(SkRole.ACCENT)))
                                if (cell.photo.hidden) Icon(Icons.Rounded.VisibilityOff, stringResource(R.string.viewer_hidden), tint = SkUi.color(SkRole.ICON_BLOCK),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(side * 0.2f))
                            }
                        }
                    }
                }
            }
        }
    }
    about?.let { (title, icon, note) ->
        SkDialog(onDismiss = { about = null }, title = stringResource(title), icon = icon, iconTint = SkUi.color(SkRole.ICON_BUTTON),
            buttons = { SkPill(stringResource(R.string.sk_close), onClick = { about = null }) }) { Text(stringResource(note)) }
    }
    if (setting) GallerySettings(desk) { setting = false }
    NamesSettings()
    renaming?.let { key ->
        var name by remember(key) { mutableStateOf(Sources.given(key)) }
        SkDialog(onDismiss = { renaming = null }, title = stringResource(R.string.book_rename), icon = Icons.Rounded.Edit, iconTint = SkUi.color(SkRole.ICON_CONTACT),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { renaming = null }
                SkPill(stringResource(R.string.sk_ok), main = true) { Sources.give(key, name); renaming = null }
            }) {
            // The name is the gallery's own; the directory keeps its name on the storage. Left empty, the directory's is used again.
            Text(stringResource(R.string.gallery_rename_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            SkTextField(name, { name = it }, Modifier.padding(top = 8.dp), singleLine = true, hint = Sources.called(key).takeIf { Sources.given(key).isEmpty() } ?: stringResource(R.string.book_name_hint))
        }
    }
}

/**
 * The pills of the sources that were given one, in a row that is pushed to the side. A tap shows
 * the source. Held and let go where it is, a pill shows its menu — its name, and its end as a
 * pill; held and carried, it is put somewhere else in the row, and the others make room.
 */
@Composable
private fun SourcePills(pills: List<String>, open: String?, modifier: Modifier, onRename: (String) -> Unit, onOpen: (String) -> Unit) {
    // The order while a pill is carried; what is kept is set when it is let go.
    var order by remember(pills) { mutableStateOf(pills) }
    var held by remember { mutableStateOf<String?>(null) }
    var shift by remember { mutableFloatStateOf(0f) }
    var carried by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    val widths = remember { HashMap<String, Int>() }
    val gap = with(LocalDensity.current) { 8.dp.toPx() }
    val context = LocalContext.current
    val soji = remember { Soji.installed(context) }
    Row(modifier.horizontalScroll(rememberScrollState()).padding(end = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        order.forEach { key ->
            androidx.compose.runtime.key(key) {
                Box(
                    Modifier.onSizeChanged { widths[key] = it.width }.zIndex(if (held == key) 1f else 0f)
                        .offset { IntOffset(if (held == key) shift.roundToInt() else 0, 0) }
                        .pointerInput(key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { held = key; shift = 0f; carried = false },
                                onDrag = { change, by ->
                                    change.consume()
                                    shift += by.x
                                    if (kotlin.math.abs(shift) > viewConfiguration.touchSlop) carried = true
                                    // Past the middle of a neighbour, the two change places.
                                    val at = order.indexOf(key)
                                    val next = order.getOrNull(at + 1)?.let { (widths[it] ?: 0) + gap }
                                    val before = order.getOrNull(at - 1)?.let { (widths[it] ?: 0) + gap }
                                    if (next != null && shift > next / 2) { order = order.toMutableList().apply { add(at + 1, removeAt(at)) }; shift -= next }
                                    else if (before != null && -shift > before / 2) { order = order.toMutableList().apply { add(at - 1, removeAt(at)) }; shift += before }
                                },
                                onDragEnd = { if (carried) Sources.setPills(order) else menuFor = key; held = null; shift = 0f },
                                onDragCancel = { order = pills; held = null; shift = 0f },
                            )
                        },
                ) {
                    // A row that can be pushed has no width of its own, so each pill is given the most it may take: its label needs one.
                    SkPill(Sources.called(key), Modifier.widthIn(max = 280.dp), main = open == key, icon = if (key.startsWith("s:")) Icons.Rounded.Folder else Icons.Rounded.PhotoAlbum, iconTint = SkUi.color(SkRole.ICON_SHARE)) { onOpen(key) }
                    SkMenu(expanded = menuFor == key, onDismiss = { menuFor = null }) {
                        SkMenuItem(stringResource(R.string.book_rename), { menuFor = null; onRename(key) }, icon = Icons.Rounded.Edit, tint = SkRole.ICON_CONTACT, opens = true)
                        SkMenuItem(stringResource(R.string.gallery_pill_remove), { menuFor = null; Sources.setPill(key, false) }, icon = Icons.Rounded.LabelOff, tint = SkRole.ICON_BLOCK)
                        if (soji) SkMenuItem(stringResource(R.string.soji_clean), { menuFor = null; Soji.open(context, key) }, icon = Icons.Rounded.CleaningServices, tint = SkRole.ICON_CALL, opens = true)
                    }
                }
            }
        }
    }
}

/** An album in the list: its newest picture, its name and what is said below it; a long touch shows [menu]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumTile(name: String, note: String, cover: Photo?, px: Int, onHold: () -> Unit, onClick: () -> Unit, menu: @Composable () -> Unit) {
    Column(Modifier.combinedClickable(onLongClick = onHold, onClick = onClick).padding(6.dp)) {
        Box(Modifier.aspectRatio(1f).background(SkUi.color(SkRole.PAGE_PLACEHOLDER))) {
            if (cover != null) PhotoImage(cover, px, Modifier.fillMaxSize())
            if (cover?.video == true) PlayMark(Modifier.align(Alignment.Center), 34.dp)
            menu()
        }
        Text(name, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        Text(note, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), maxLines = 1)
    }
}

/** What an album is called: the last part of its directory. */
private fun albumName(dir: String): String = dir.trimEnd('/').substringAfterLast('/').ifEmpty { dir }

/** The strip at the foot of the viewer for a picture that is not in the diary. */
@Composable
fun OutsidePills(photo: Photo, close: () -> Unit) {
    val context = LocalContext.current
    Pills {
        SkPill(stringResource(R.string.gallery_to_diary), main = true, icon = Icons.Rounded.AddPhotoAlternate, iconTint = SkUi.color(SkRole.ICON_CALL)) { close(); importPicked(context, listOf(photo.id)) }
        SkPill(stringResource(R.string.menu_info), opens = true, icon = Icons.Rounded.Info, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { close(); Actions.info = photo.id }
        SkPill(stringResource(R.string.menu_share_photo), opens = true, icon = Icons.Rounded.Share, iconTint = SkUi.color(SkRole.ICON_SHARE)) { close(); Actions.sharePhoto(context, photo) }
        FilePills(photo.id, close)
        SojiPill(photo, close)
        SkPill(stringResource(R.string.menu_delete), opens = true, destructive = true, icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.ICON_DELETE)) { close(); FileOps.start(FileOps.DELETE, listOf(photo.id)) }
    }
}

/**
 * How the gallery is set: its headings, its order, what it shows. On the [desk] only what it shows:
 * the desk has no headings, no order and no squares.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GallerySettings(desk: Boolean, onClose: () -> Unit) {
    SkDialog(onDismiss = onClose, title = stringResource(if (desk) R.string.desk_settings else R.string.gallery_settings), icon = Icons.Rounded.Tune, iconTint = SkUi.color(SkRole.ICON_CONTACT), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_ok), main = true, onClick = onClose) }) {
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            @Composable
            fun Choice(title: Int, key: String, options: List<Pair<Int, Int>>) {
                val now = AppState.int(key, 0)
                Text(stringResource(title), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (value, label) -> SkPill(stringResource(label), main = now == value) { AppState.set(key, value) } }
                }
            }
            if (!desk) Choice(R.string.gallery_group, Gallery.GROUP, listOf(0 to R.string.gallery_group_day, 1 to R.string.gallery_group_month, 2 to R.string.gallery_group_year, 3 to R.string.gallery_group_none))
            if (!desk) Choice(R.string.set_order, Gallery.ORDER, listOf(0 to R.string.set_order_newest, 1 to R.string.set_order_oldest))
            Choice(R.string.gallery_kind, Gallery.KIND, listOf(0 to R.string.gallery_kind_all, 1 to R.string.gallery_kind_photos, 2 to R.string.gallery_kind_videos))
            if (!desk) ToggleRow(stringResource(R.string.gallery_square), AppState.bool(Gallery.SQUARE, true), level = 0, icon = Icons.Rounded.Crop) { AppState.set(Gallery.SQUARE, it) }
            ToggleRow(stringResource(R.string.gallery_hidden), AppState.bool(Gallery.HIDDEN, true), level = 0, icon = Icons.Rounded.VisibilityOff, tint = SkRole.ICON_BLOCK) { AppState.set(Gallery.HIDDEN, it) }
            if (!desk) Text(stringResource(R.string.gallery_pinch_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            SkPill(stringResource(R.string.names_settings), opens = true, icon = Icons.Rounded.DriveFileRenameOutline, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { onClose(); Names.setting = true }
            SkPill(stringResource(R.string.targets_title), opens = true, icon = Icons.AutoMirrored.Rounded.DriveFileMove, iconTint = SkUi.color(SkRole.ICON_SHARE)) { onClose(); Targets.managing = true }
        }
    }
}

/**
 * The room of a grid of squares whose size two fingers change, with a handle at the edge that is
 * dragged through the whole list. The side of a square is kept under [key], in dp. [content]
 * draws the grid, [count] cells long, with the columns that fit, the pixels and the side of one
 * square; [label] says what the handle shows beside itself for the cell at an index.
 */
@Composable
fun PinchGrid(
    state: LazyGridState, key: String, default: Int, count: Int, label: (Int) -> String?,
    content: @Composable (columns: Int, px: Int, side: androidx.compose.ui.unit.Dp) -> Unit,
) {
    var cell by remember(key) { mutableIntStateOf(AppState.int(key, default).coerceIn(36, 260)) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var handle by remember { mutableStateOf(false) }
    val cells by rememberUpdatedState(count)
    val long = count > 80
    val density = LocalDensity.current
    val handleHeight = with(density) { 56.dp.toPx() }
    val grab = with(density) { 40.dp.toPx() }

    /** How far down the list is, from 0 to 1. */
    fun fraction(): Float {
        val seen = state.layoutInfo.visibleItemsInfo.size
        return (state.firstVisibleItemIndex.toFloat() / (cells - seen).coerceAtLeast(1)).coerceIn(0f, 1f)
    }
    // The handle is there while the list moves, and a moment longer.
    val moving = state.isScrollInProgress || drag != null
    LaunchedEffect(moving) { if (moving) handle = true else { delay(1600); handle = false } }
    LaunchedEffect(state) { snapshotFlow { drag }.filterNotNull().collectLatest { state.scrollToItem((it * (cells - 1)).roundToInt().coerceAtLeast(0)) } }

    BoxWithConstraints(
        Modifier.fillMaxSize().pointerInput(key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val room = size.height - handleHeight
                val top = fraction() * room
                if (handle && cells > 80 && room > 0 && down.position.x > size.width - grab && down.position.y in (top - grab / 2)..(top + handleHeight + grab / 2)) {
                    // The handle is held: it follows the finger, and the list follows it.
                    val held = down.position.y - top
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.firstOrNull()?.let { drag = ((it.position.y - held) / room).coerceIn(0f, 1f) }
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    drag = null
                } else {
                    var side = cell.toFloat()
                    var pinched = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } > 1) {
                            pinched = true
                            side = (side * event.calculateZoom()).coerceIn(36f, 260f)
                            cell = side.roundToInt()
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                    if (pinched) AppState.set(key, cell)
                }
            }
        },
    ) {
        val columns = (maxWidth.value / cell).toInt().coerceAtLeast(2)
        content(columns, constraints.maxWidth / columns, maxWidth / columns)
        if (long && handle) {
            val at = drag ?: fraction()
            val y = (at * (constraints.maxHeight - handleHeight)).roundToInt()
            Box(Modifier.align(Alignment.TopEnd).offset { IntOffset(0, y) }.padding(end = 4.dp).size(12.dp, 56.dp).clip(skPillShape())
                .background(SkUi.color(SkRole.PILL_GROUND)).border(2.dp, SkUi.color(SkRole.ACCENT), skPillShape()))
            val text = if (drag != null) label((at * (count - 1)).roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0))) else null
            if (text != null) Text(text, color = SkUi.color(SkRole.PILL_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).offset { IntOffset(0, y) }.padding(end = 30.dp).clip(skPillShape()).background(SkUi.color(SkRole.PILL_GROUND))
                    .border(2.dp, SkUi.color(SkRole.PILL_FRAME), skPillShape()).padding(horizontal = 14.dp, vertical = 8.dp))
        }
    }
}

/** The pill that hands a photo's directory to 白い熊 写真掃除, to be opened at the photo's bundle; there only where that app is. */
@Composable
fun SojiPill(photo: Photo, close: () -> Unit) {
    val context = LocalContext.current
    if (remember { Soji.installed(context) }) SkPill(stringResource(R.string.soji_clean), opens = true, icon = Icons.Rounded.CleaningServices, iconTint = SkUi.color(SkRole.ICON_CALL)) { close(); Soji.open(context, photo) }
}

/** A round icon at the head of the gallery: a tap does what it is for; held, it says what that is ([onHold]). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeadIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: Int, onHold: () -> Unit, onClick: () -> Unit) = Icon(
    icon, stringResource(label), tint = SkUi.color(SkRole.ICON_BUTTON),
    modifier = Modifier.skIconFrame().clip(CircleShape).combinedClickable(onLongClick = onHold, onClick = onClick).padding(10.dp).size(24.dp),
)
