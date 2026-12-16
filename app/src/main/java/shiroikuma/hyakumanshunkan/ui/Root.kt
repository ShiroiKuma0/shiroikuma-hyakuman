package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Candidate
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.index.Indexer
import shiroikuma.hyakumanshunkan.sk.SkToast

/** Which screen is open, and what it was opened with. It lives as long as the app's process. */
object Nav {
    /** The book is open. */
    var book by mutableStateOf(false)

    /** Which book is open: 0 is the one that holds everything. */
    var bookId by mutableStateOf(0L)

    /** The photo the viewer was opened at; null while it is closed. */
    var viewer by mutableStateOf<Long?>(null)

    /** What the selection screen offers; null while it is closed. */
    var offered by mutableStateOf<List<Candidate>?>(null)

    /** Counts on whenever the app is in front again after it was away: what shows files looks at them anew. */
    var returned by mutableStateOf(0)

    /** What the selection screen shows below what it offers; it holds only for the list it was made for. */
    @Volatile var beside: Beside? = null

    /** A search for photos is running. */
    var searching by mutableStateOf(false)

    /** The day the open book is to go to, counted from 1970-01-01; the book takes it and sets it back to null. */
    var bookDay by mutableStateOf<Long?>(null)

    /** A view over the shelf or the book: 0 none, 1 the timeline, 2 the calendar, 3 the years side by side, 4 the search of the notes, 5 the stream of every photo, 6 the gallery. */
    var view by mutableStateOf(0)

    /** The photo a book was opened by — the one on its cover on the shelf: the page of its day shows it, whatever else is drawn. Null where a book was opened otherwise. */
    var wanted by mutableStateOf<Long?>(null)

    /** What is looked for among the books on the shelf. */
    var shelfQuery by mutableStateOf("")

    /** The whole diary was opened at this day from "On a day …": the book offers to keep it on the shelf. */
    var picked by mutableStateOf<Long?>(null)

    /** The page the book was left at, by its key, so that it opens there again. */
    var bookPage: Long? = null

    /** How often a page, by its key, was shuffled by hand in this session. */
    val shuffles = androidx.compose.runtime.mutableStateMapOf<Long, Int>()

    /** The size of a whole page on the screen, and of the part of each page that holds its photos: a saved page is drawn from them. */
    var pageSize: androidx.compose.ui.unit.IntSize? = null
    val pageBox = java.util.concurrent.ConcurrentHashMap<Long, androidx.compose.ui.unit.IntSize>()

    /** What the pages are picked and laid out by. New whenever a book is opened and whenever the app is come back to. */
    var sessionSeed by mutableStateOf(System.nanoTime())
        private set

    /** Set just before the app itself sends 白い熊 elsewhere for a moment — a share sheet, a picker — so that the pages are the same on the way back. */
    @Volatile var keepPages = false

    /** Every page is picked and laid out anew. */
    fun renew() {
        shuffles.clear()
        sessionSeed = System.nanoTime()
    }
}

/** The work that outlives a screen: finding photos, taking them in, reading their EXIF data. */
object Work {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The permission to read photos was asked for since the app was started: once is enough, Android remembers a refusal. */
    @Volatile var permissionAsked = false

    /** One look through the system's index at a time: each sets the diary right by what it found. */
    val looking = kotlinx.coroutines.sync.Mutex()
    private var started = false

    /** Once per process: reads the index and, where it is wanted and allowed, looks for new pictures. */
    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        scope.launch {
            Library.load(app)
            Diag.index(app, "start: ${Library.photos.size} photos in the diary")
            // What is new is not offered at a start any more: the shelf says that it is there, and the gallery shows it.
            if (AppState.bool(AppState.SCAN_ON_START, true) && Indexer.allowed(app)) Fresh.look(app)
            Indexer.exifPass(app)
        }
    }

    /**
     * Looks through the camera directory. At a start only what was never offered is offered;
     * by hand, everything that is not in the diary.
     */
    suspend fun lookInCamera(context: Context, manual: Boolean) {
        val app = context.applicationContext
        Nav.searching = true
        try {
            val all = looking.withLock {
                Indexer.camera(app).also { all ->
                    val moved = Library.readdress(app, all)
                    if (moved > 0) Diag.index(app, "readdressed: $moved photos are known to the system's index under a new address")
                    Indexer.dropVanished(app, all)
                }
            }
            val adopted = Library.adopt(app, all)
            if (adopted > 0) Diag.index(app, "adopted: $adopted photos from a picked directory are known to the system's index")
            val inDiary = Library.files()
            val seen = if (manual) emptySet() else Library.seen(app)
            val fresh = Indexer.filtered(all).filter { it.file !in inDiary && it.uri !in seen && it.file !in seen }
            Diag.index(app, "camera: ${all.size} found, ${fresh.size} offered (manual=$manual)")
            if (fresh.isNotEmpty()) Nav.offered = fresh
            else if (manual) SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.import_nothing_new))
        } finally {
            Nav.searching = false
        }
        if (Nav.offered == null) Indexer.exifPass(app)
    }

    /** Looks through a directory picked by hand, and those below it. */
    suspend fun lookInTree(context: Context, tree: Uri) {
        val app = context.applicationContext
        Nav.searching = true
        try {
            val inDiary = Library.files()
            val fresh = Indexer.tree(app, tree).filter { it.file !in inDiary }
            if (fresh.isNotEmpty()) Nav.offered = fresh else SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.import_nothing_new))
        } finally {
            Nav.searching = false
        }
    }

    /** Takes [chosen] of [offered] into the diary and remembers the rest as declined. */
    fun takeIn(context: Context, offered: List<Candidate>, chosen: List<Candidate>) {
        val app = context.applicationContext
        Nav.offered = null
        scope.launch {
            val started = System.currentTimeMillis()
            val added = Library.import(app, offered, chosen)
            Diag.index(app, "import: ${offered.size} offered, ${chosen.size} chosen, $added added, ${System.currentTimeMillis() - started} ms")
            SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.import_done, added))
            Indexer.exifPass(app)
        }
    }
}

/** The app's screens, one over the other: the bookshelf, the book, the viewer; the selection screen over all. */
@Composable
fun Root(onOpenUi: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Work.start(context); PageSound.prepare(context) }
    val offered = Nav.offered
    val viewer = Nav.viewer
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().seekOutside()) { when {
        offered != null -> ImportScreen(offered, Nav.beside?.takeIf { it.offered === offered }, onLater = { Nav.offered = null; Work.scope.launch { Indexer.exifPass(context.applicationContext) } }) { chosen -> Work.takeIn(context, offered, chosen) }
        viewer != null -> {
            BackHandler { Nav.viewer = null }
            ViewerScreen(viewer, onOpenUi = onOpenUi) { Nav.viewer = null }
        }
        Nav.view != 0 -> {
            BackHandler { Nav.view = 0 }
            ViewScreen(Nav.view) { Nav.view = 0 }
        }
        Nav.book -> {
            BackHandler { Nav.book = false }
            // A book of its own for every id: going from the rollercoaster to the whole diary begins anew.
            androidx.compose.runtime.key(Nav.bookId) { BookScreen(onOpenPhoto = { Nav.viewer = it }, onOpenUi = onOpenUi, onClose = { Nav.book = false }) }
        }
        else -> ShelfScreen(onOpenBook = { Nav.renew(); Nav.wanted = null; Nav.bookPage = null; Nav.bookId = it; Nav.book = true }, onOpenUi = onOpenUi)
    } }
    ActionDialogs()
    FileDialogs()
}

/** Runs [block] off the main thread and comes back. */
suspend fun <T> offMain(block: suspend () -> T): T = withContext(Dispatchers.Default) { block() }
