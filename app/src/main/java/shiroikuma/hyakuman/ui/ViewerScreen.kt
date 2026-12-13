package shiroikuma.hyakuman.ui

import shiroikuma.hyakuman.sk.skIconFrame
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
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
import shiroikuma.hyakuman.R
import shiroikuma.hyakuman.data.Library
import shiroikuma.hyakuman.sk.SkRole
import shiroikuma.hyakuman.sk.SkSize
import shiroikuma.hyakuman.sk.SkUi

/**
 * The viewer: every photo of the book, one at a time and whole, in the book's order, opened at
 * the photo [startId]. A swipe to the side goes to the next one; two fingers or a double tap
 * enlarge, and an enlarged photo is moved with one finger.
 */
@Composable
fun ViewerScreen(startId: Long, onOpenUi: () -> Unit, onBack: () -> Unit) {
    val locale = appLocale()
    val newestFirst = BookSettings.current().newestFirst
    val revision = Library.revision
    val photos = remember(revision, newestFirst, Trips.revision) {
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
            if (current != null) Box {
                Icon(Icons.Rounded.MoreVert, stringResource(R.string.menu_photo), tint = SkUi.color(SkRole.ICON_BUTTON),
                    modifier = Modifier.skIconFrame().clip(CircleShape).combinedClickable(onLongClick = onOpenUi, onClick = { drawer = if (drawer == Drawer.BOTTOM) Drawer.NONE else Drawer.BOTTOM }).padding(10.dp).size(24.dp))
            }
        }
        val context = androidx.compose.ui.platform.LocalContext.current
        androidx.activity.compose.BackHandler(drawer != Drawer.NONE) { drawer = Drawer.NONE }
        Drawers(
            open = drawer, onOpen = { drawer = it }, enabled = !enlarged, modifier = Modifier.fillMaxWidth().weight(1f),
            top = { if (current != null) NotesStrip(Library.notes[current.id].orEmpty(), stringResource(R.string.notes_hint_photo)) { note -> Work.scope.launch { Library.toggleNote(context.applicationContext, current.id, note) } } },
            bottom = { if (current != null) PhotoPills(current, { drawer = Drawer.NONE }) },
        ) {
        HorizontalPager(state, Modifier.fillMaxSize().background(SkUi.color(SkRole.VIEWER_GROUND)), userScrollEnabled = !enlarged, key = { photos[it.coerceIn(0, photos.lastIndex)].id }, beyondViewportPageCount = 1) { index ->
            val photo = photos.getOrNull(index) ?: return@HorizontalPager
            Box(Modifier.fillMaxSize()) {
                Zoomable(active = index == state.currentPage, onEnlarged = { if (index == state.currentPage) enlarged = it }, onHold = { if (drawer == Drawer.NONE) drawer = Drawer.BOTTOM }) { px -> PhotoImage(photo.uri, photo.rotation, px, Modifier.fillMaxSize(), crop = false, turn = photo.turn) }
                // A video is a still here too; the mark hands it to an app that plays it.
                if (photo.video) PlayMark(Modifier.align(Alignment.Center).clip(CircleShape).clickable { Actions.play(context, photo) }, 88.dp)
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
