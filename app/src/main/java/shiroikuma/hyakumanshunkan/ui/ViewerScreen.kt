package shiroikuma.hyakumanshunkan.ui

import shiroikuma.hyakumanshunkan.sk.skIconFrame
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi

/**
 * The viewer: every photo of the book — or of the gallery, as it is set — one at a time and
 * whole, in that order, opened at the photo [startId]. A video plays here, where it stands. A swipe to the side goes to the next one; two fingers or a double tap
 * enlarge, and an enlarged photo is moved with one finger.
 */
@Composable
fun ViewerScreen(startId: Long, onOpenUi: () -> Unit, onBack: () -> Unit) {
    val locale = appLocale()
    val newestFirst = BookSettings.current().newestFirst
    val revision = Library.revision
    val gallery = Nav.view == Gallery.VIEW
    val photos = remember(revision, newestFirst, Trips.revision, gallery, Sources.revision) {
        // From the gallery: what it shows, in its order.
        if (gallery) return@remember Gallery.photos.mapNotNull { anyPhoto(it.id) }
        // Hidden photos are on no page, but here they are, so that they can be brought back.
        val all = if (Nav.book) Library.photosOf(Library.book(Nav.bookId)) else Library.photos
        if (newestFirst) all.asReversed() else all
    }
    if (photos.isEmpty()) { onBack(); return }
    val state = rememberPagerState(initialPage = photos.indexOfFirst { it.id == startId }.coerceAtLeast(0)) { photos.size }
    var enlarged by remember { mutableStateOf(false) }
    var drawer by remember { mutableIntStateOf(Drawer.NONE) }
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.VIEWER_GROUND))) {
        val current = photos.getOrNull(state.currentPage)
        Row(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.sk_back), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.skIconFrame().clip(CircleShape).clickable(onClick = onBack).padding(10.dp).size(24.dp))
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text("${state.currentPage + 1} / ${photos.size}", color = SkUi.color(SkRole.VIEWER_COUNT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (current != null) {
                    Text(Captions.fullDate(current.taken, locale) + "  " + Captions.time(current.taken) + (if (current.hidden) "  ·  " + stringResource(R.string.viewer_hidden) else "") + (if (current.comment.isNotEmpty()) "  ·  " + current.comment else ""), color = SkUi.color(SkRole.VIEWER_DATE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, maxLines = 1)
                }
            }
            // Names and tags at one touch, for a photo of the diary.
            if (current != null && current.id > 0) Icon(Icons.Rounded.Sell, stringResource(R.string.tag_title), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.padding(end = 8.dp).skIconFrame().clip(CircleShape).clickable { Actions.tagging = current.id }.padding(10.dp).size(24.dp))
            if (current != null) Box {
                Icon(Icons.Rounded.MoreVert, stringResource(R.string.menu_photo), tint = SkUi.color(SkRole.ICON_BUTTON),
                    modifier = Modifier.skIconFrame().clip(CircleShape).combinedClickable(onLongClick = onOpenUi, onClick = { drawer = if (drawer == Drawer.BOTTOM) Drawer.NONE else Drawer.BOTTOM }).padding(10.dp).size(24.dp))
            }
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        androidx.activity.compose.BackHandler(drawer != Drawer.NONE) { drawer = Drawer.NONE }
        Drawers(
            open = drawer, onOpen = { drawer = it }, enabled = !enlarged, modifier = Modifier.fillMaxWidth().weight(1f),
            top = { if (current != null && current.id > 0) NotesStrip(Library.notes[current.id].orEmpty(), stringResource(R.string.notes_hint_photo)) { note -> Work.scope.launch { Library.toggleNote(context.applicationContext, current.id, note) } } },
            bottom = { if (current != null) { if (current.id < 0) OutsidePills(current) { drawer = Drawer.NONE } else PhotoPills(current, { drawer = Drawer.NONE }) } },
        ) {
        HorizontalPager(state, Modifier.fillMaxSize().background(SkUi.color(SkRole.VIEWER_GROUND)), userScrollEnabled = !enlarged, key = { photos[it.coerceIn(0, photos.lastIndex)].id }, beyondViewportPageCount = 1) { index ->
            val photo = photos.getOrNull(index) ?: return@HorizontalPager
            Box(Modifier.fillMaxSize()) {
                // A video is a still until its mark is tapped; then it plays where it stands, until it is left.
                var playing by remember(photo.id) { mutableStateOf(false) }
                if (index != state.currentPage && playing) playing = false
                if (playing) VideoPlayer(photo) { failed -> playing = false; if (failed) Actions.play(context, photo) }
                else {
                    Zoomable(active = index == state.currentPage, onEnlarged = { if (index == state.currentPage) enlarged = it }, onHold = { if (drawer == Drawer.NONE) drawer = Drawer.BOTTOM }) { px -> PhotoImage(photo.uri, photo.rotation, px, Modifier.fillMaxSize(), crop = false, turn = photo.turn) }
                    if (photo.video) PlayMark(Modifier.align(Alignment.Center).clip(CircleShape).clickable { playing = true }, 88.dp)
                }
            }
        }
        if (current != null) NoteTags(Library.notes[current.id].orEmpty())
        }
    }
}

/** Its content enlarged by two fingers or a double tap, up to six times, and moved while it is enlarged. */
@Composable
private fun Zoomable(active: Boolean, onEnlarged: (Boolean) -> Unit, onHold: () -> Unit, content: @Composable (px: Int) -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    // A photo that was left enlarged is whole again when it is come back to.
    if (!active && scale != 1f) { scale = 1f; offset = Offset.Zero }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        fun held(o: Offset, s: Float) = Offset(o.x.coerceIn(-w * (s - 1) / 2, w * (s - 1) / 2), o.y.coerceIn(-h * (s - 1) / 2, h * (s - 1) / 2))
        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onLongPress = { onHold() }, onDoubleTap = {
                        if (scale > 1f) { scale = 1f; offset = Offset.Zero } else scale = 2.5f
                        onEnlarged(scale > 1f)
                    })
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            // One finger on a whole photo belongs to the pager; everything else is ours.
                            if (event.changes.count { it.pressed } > 1 || scale > 1f) {
                                scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                                offset = if (scale > 1f) held(offset + event.calculatePan(), scale) else Offset.Zero
                                onEnlarged(scale > 1f)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
        ) {
            // Enlarged, the photo is read again finer.
            content((max(w, h) * if (scale > 1.5f) 2f else 1f).toInt())
        }
    }
}

/**
 * A video, played where it stands: a tap halts it and lets it go on, the line at the foot shows
 * how far it is and is dragged to another moment. At its end, and when it cannot be played here
 * ([onDone] with true, which hands it to another app), the still is back.
 */
@Composable
private fun VideoPlayer(photo: shiroikuma.hyakumanshunkan.data.Photo, onDone: (failed: Boolean) -> Unit) {
    var player by remember { mutableStateOf<android.widget.VideoView?>(null) }
    var halted by remember { mutableStateOf(false) }
    var at by remember { mutableFloatStateOf(0f) }
    androidx.compose.runtime.LaunchedEffect(player) {
        val view = player ?: return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(200)
            val length = runCatching { view.duration }.getOrDefault(0)
            if (length > 0) at = (runCatching { view.currentPosition }.getOrDefault(0).toFloat() / length).coerceIn(0f, 1f)
        }
    }
    Box(Modifier.fillMaxSize().background(SkUi.color(SkRole.VIEWER_GROUND))) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { context ->
                android.widget.VideoView(context).apply {
                    setOnPreparedListener { start() }
                    setOnCompletionListener { onDone(false) }
                    setOnErrorListener { _, _, _ -> onDone(true); true }
                    setVideoURI(android.net.Uri.parse(photo.uri))
                    player = this
                }
            },
            modifier = Modifier.align(Alignment.Center),
            onRelease = { runCatching { it.stopPlayback() } },
        )
        Box(Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures(onTap = {
                val view = player ?: return@detectTapGestures
                if (view.isPlaying) { view.pause(); halted = true } else { view.start(); halted = false }
            })
        })
        if (halted) PlayMark(Modifier.align(Alignment.Center), 88.dp)
        // The line of the video's time: wide enough for a finger, thin to the eye.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp).height(36.dp).pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var x = down.position.x
                    down.consume()
                    do {
                        at = (x / size.width).coerceIn(0f, 1f)
                        val event = awaitPointerEvent()
                        event.changes.firstOrNull()?.let { x = it.position.x; it.consume() }
                    } while (event.changes.any { it.pressed })
                    player?.let { view -> runCatching { view.seekTo((at * view.duration).toInt()) } }
                }
            },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(3.dp).background(SkUi.color(SkRole.SLIDER_TRACK)))
            Box(Modifier.fillMaxWidth(at).height(3.dp).background(SkUi.color(SkRole.ACCENT)))
        }
    }
}
