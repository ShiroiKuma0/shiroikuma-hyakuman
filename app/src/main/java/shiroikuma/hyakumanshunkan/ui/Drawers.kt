package shiroikuma.hyakumanshunkan.ui

import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.FlightLand
import shiroikuma.hyakumanshunkan.data.Library
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diary.DiaryPage
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp

/** Which strip a swipe has laid bare. */
object Drawer {
    const val TOP = -1
    const val NONE = 0
    const val BOTTOM = 1
}

/**
 * A drag straight up or down, seen before what lies under it sees anything: once the finger has
 * moved more up or down than sideways, the gesture is kept from the page, so that the page does
 * not begin to turn; a swipe to the side passes through untouched. [onDrag] gets every step in
 * pixels, [onEnd] the speed the finger left with, in pixels a second.
 */
fun Modifier.verticalDrag(enabled: Boolean, onStart: () -> Unit, onDrag: (Float) -> Unit, onEnd: (Float) -> Unit): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    val slop = viewConfiguration.touchSlop * 0.8f
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val tracker = VelocityTracker()
        var vertical: Boolean? = null
        var last = down.position.y
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.size > 1) { if (vertical != true) vertical = false; break }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val dx = change.position.x - down.position.x
            val dy = change.position.y - down.position.y
            if (vertical == null && (abs(dx) > slop || abs(dy) > slop)) {
                vertical = abs(dy) > abs(dx) * 1.5f
                if (vertical == true) { onStart(); last = change.position.y }
            }
            if (vertical == false) break
            if (vertical == true) {
                tracker.addPosition(change.uptimeMillis, change.position)
                onDrag(change.position.y - last)
                last = change.position.y
                change.consume()
            }
            if (!change.pressed) break
        }
        if (vertical == true) onEnd(tracker.calculateVelocity().y)
    }
}

/**
 * What a book and the viewer stand in. [content] follows the finger: dragged up, it lays
 * [bottom] bare at the foot; dragged down, [top] at the head. Let go, it settles — open when it
 * was dragged a third of the way or flicked, shut otherwise.
 */
@Composable
fun Drawers(open: Int, onOpen: (Int) -> Unit, top: @Composable () -> Unit, bottom: @Composable () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    var topHeight by remember { mutableIntStateOf(0) }
    var bottomHeight by remember { mutableIntStateOf(0) }
    var from by remember { mutableIntStateOf(Drawer.NONE) }
    val now by rememberUpdatedState(open)
    val set by rememberUpdatedState(onOpen)
    val shift = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val flick = with(LocalDensity.current) { 500.dp.toPx() }
    fun rest(which: Int): Float = when (which) { Drawer.TOP -> topHeight.toFloat(); Drawer.BOTTOM -> -bottomHeight.toFloat(); else -> 0f }
    LaunchedEffect(open, topHeight, bottomHeight) { shift.animateTo(rest(open), tween(220)) }
    Box(
        modifier.fillMaxSize().background(SkUi.color(SkRole.BAR_TOP_GROUND)).verticalDrag(
            enabled,
            onStart = { from = now },
            onDrag = { step -> scope.launch { shift.snapTo((shift.value + step).coerceIn(-bottomHeight.toFloat(), topHeight.toFloat())) } },
            onEnd = { speed ->
                val at = shift.value
                val to = when {
                    speed < -flick -> if (at > 0f) Drawer.NONE else Drawer.BOTTOM
                    speed > flick -> if (at < 0f) Drawer.NONE else Drawer.TOP
                    at > 0f -> if (at > topHeight * (if (from == Drawer.TOP) 0.67f else 0.33f)) Drawer.TOP else Drawer.NONE
                    at < 0f -> if (-at > bottomHeight * (if (from == Drawer.BOTTOM) 0.67f else 0.33f)) Drawer.BOTTOM else Drawer.NONE
                    else -> Drawer.NONE
                }
                set(to)
                scope.launch { shift.animateTo(rest(to), tween(200)) }
            },
        ),
    ) {
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().onSizeChanged { topHeight = it.height }) { top() }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { bottomHeight = it.height }) { bottom() }
        Box(Modifier.fillMaxSize().offset { IntOffset(0, shift.value.roundToInt()) }) { content() }
    }
}

/** The name 白い熊 gave a sticky note; empty when it has none. */
fun noteName(note: Int): String = AppState.string("note_name_$note")

/** The colour roles of the sixteen sticky notes, in their order. */
val noteRoles: List<SkRole> = (1..16).map { SkRole.valueOf("NOTE_$it") }

/**
 * The sticky notes, as the strip at the head shows them. [on] are the ones drawn as chosen;
 * a tap on one calls [onTap].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotesStrip(on: Set<Int>, hint: String, onTap: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            noteRoles.forEachIndexed { note, role ->
                val shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 3.dp, bottomEnd = 12.dp)
                val name = noteName(note)
                Box(
                    Modifier.height(40.dp).widthIn(min = 40.dp)
                        .then(if (note in on) Modifier.border(3.dp, SkUi.color(SkRole.SELECT_ON), shape).padding(5.dp) else Modifier.padding(3.dp))
                        .clip(shape).background(SkUi.color(role)).clickable { onTap(note) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (name.isNotEmpty()) Text(name, color = SkUi.color(SkRole.NOTE_TEXT), fontSize = noteSp(), maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
                }
            }
        }
        Text(hint, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp))
    }
}

/** The notes a photo carries, as small squares in a corner of it. */
@Composable
fun NoteTags(notes: Set<Int>, modifier: Modifier = Modifier) {
    if (notes.isEmpty()) return
    Row(modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        notes.sorted().forEach { note ->
            noteRoles.getOrNull(note)?.let { Box(Modifier.size(13.dp).border(1.dp, SkUi.color(SkRole.SELECT_GROUND), RoundedCornerShape(2.dp)).padding(1.dp).background(SkUi.color(it), RoundedCornerShape(2.dp))) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Pills(content: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** What is done with a page, as pills among others. */
@Composable
private fun PagePills(page: DiaryPage, close: () -> Unit) {
    val context = LocalContext.current
    val share = SkUi.color(SkRole.ICON_SHARE)
    SkPill(stringResource(R.string.menu_share_page), opens = true, icon = Icons.Rounded.IosShare, iconTint = share, enabled = !Actions.rendering) { close(); Actions.sharePage(context, page) }
    SkPill(stringResource(R.string.menu_save_page), icon = Icons.Rounded.SaveAlt, iconTint = share, enabled = !Actions.rendering) { close(); Actions.savePage(context, page) }
    SkPill(stringResource(R.string.menu_remember), icon = Icons.Rounded.BookmarkAdd, iconTint = SkUi.color(SkRole.ICON_CALL)) { Actions.remember(context, page) }
    SkPill(stringResource(R.string.menu_reshuffle), icon = Icons.Rounded.Casino, iconTint = SkUi.color(SkRole.ICON_MESSAGE)) { Actions.reshuffle(page) }
    SkPill(stringResource(R.string.menu_day_note), opens = true, icon = Icons.Rounded.EditNote, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { close(); Actions.dayNote = page.key }
}

/** The strip at the foot of a book after a photo was held: what is done with that photo, then what is done with its page. */
@Composable
fun HeldStrip(photo: Photo, page: DiaryPage?, close: () -> Unit, onView: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.menu_photo) + " · " + photo.name, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), maxLines = 1, modifier = Modifier.padding(top = 10.dp, start = 12.dp, end = 12.dp))
        PhotoPills(photo, close, onView)
        if (page != null) {
            Text(stringResource(R.string.menu_page), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), maxLines = 1)
            Pills { PagePills(page, close) }
        }
    }
}

/**
 * The strip at the foot of a book: what is done with the open page, with the diary, and the way out.
 * Held and carried, a pill is put elsewhere, and the order is kept; the pills of the page keep their place while no page is open.
 */
@Composable
fun BookPills(page: DiaryPage?, close: () -> Unit, onView: (Int) -> Unit, onStay: (() -> Unit)?, onGuide: () -> Unit, onOpenUi: () -> Unit, onClose: () -> Unit, onSlideshow: () -> Unit, onPdf: () -> Unit, own: Boolean, onKeep: (() -> Unit)? = null) {
    val context = LocalContext.current
    val actions = rememberImportActions()
    val share = SkRole.ICON_SHARE
    val other = SkRole.ICON_CONTACT
    val view = SkRole.ICON_VIEW
    val pills = buildList {
        if (onKeep != null) add(BarPill("keep_day", Icons.Rounded.BookmarkAdd, SkRole.ICON_CALL, R.string.book_pick_keep, main = true) { close(); onKeep() })
        if (onStay != null) add(BarPill("stay", Icons.Rounded.Anchor, SkRole.ICON_CALL, R.string.menu_stay, main = true) { close(); onStay() })
        add(BarPill("timeline", Icons.Rounded.BarChart, view, R.string.view_timeline, main = onStay == null, opens = true) { close(); onView(1) })
        add(BarPill("calendar", Icons.Rounded.CalendarMonth, view, R.string.view_calendar, opens = true) { close(); onView(2) })
        add(BarPill("years", Icons.Rounded.ViewWeek, view, R.string.view_years, opens = true) { close(); onView(3) })
        if (page != null) {
            add(BarPill("share_page", Icons.Rounded.IosShare, share, R.string.menu_share_page, opens = true, enabled = !Actions.rendering) { close(); Actions.sharePage(context, page) })
            add(BarPill("save_page", Icons.Rounded.SaveAlt, share, R.string.menu_save_page, enabled = !Actions.rendering) { close(); Actions.savePage(context, page) })
            add(BarPill("remember", Icons.Rounded.BookmarkAdd, SkRole.ICON_CALL, R.string.menu_remember) { Actions.remember(context, page) })
            add(BarPill("reshuffle", Icons.Rounded.Casino, SkRole.ICON_MESSAGE, R.string.menu_reshuffle) { Actions.reshuffle(page) })
            add(BarPill("day_note", Icons.Rounded.EditNote, other, R.string.menu_day_note, opens = true) { close(); Actions.dayNote = page.key })
        }
        add(BarPill("gallery", Icons.Rounded.PhotoLibrary, view, R.string.gallery_title, opens = true) { close(); Gallery.open("b:${Nav.bookId}", desk = false) })
        add(BarPill("desk", Icons.Rounded.Style, view, R.string.desk_title, opens = true) { close(); Gallery.open("b:${Nav.bookId}", desk = true) })
        add(BarPill("slideshow", Icons.Rounded.Slideshow, view, R.string.menu_slideshow) { close(); onSlideshow() })
        add(BarPill("pdf", Icons.Rounded.PictureAsPdf, share, R.string.menu_pdf, opens = true) { close(); onPdf() })
        if (own) add(BarPill("reading", Icons.Rounded.Tune, other, R.string.menu_reading, opens = true) { close(); Actions.reading = true })
        add(BarPill("camera", Icons.Rounded.ImageSearch, view, R.string.import_from_camera) { close(); actions.camera() })
        add(BarPill("directory", Icons.Rounded.FolderOpen, share, R.string.import_from_directory, opens = true) { close(); actions.directory() })
        add(BarPill("settings", Icons.Rounded.Settings, other, R.string.menu_settings, opens = true) { close(); onOpenUi() })
        add(BarPill("guide", Icons.Rounded.Gesture, other, R.string.menu_guide, opens = true) { close(); onGuide() })
        add(BarPill("shelf", Icons.Rounded.CollectionsBookmark, view, R.string.menu_shelf) { close(); onClose() })
    }
    ShelfBar(pills, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp), saveKey = BOOK_BAR, centered = true, onHold = {})
}

/** The strip at the foot of the viewer: what is done with the photo. */
@Composable
fun PhotoPills(photo: Photo, close: () -> Unit, onView: (() -> Unit)? = null) {
    val context = LocalContext.current
    val other = SkUi.color(SkRole.ICON_CONTACT)
    val red = SkUi.color(SkRole.ICON_DELETE)
    Pills {
        if (onView != null) SkPill(stringResource(R.string.menu_view), main = true, opens = true, icon = Icons.Rounded.Image, iconTint = SkUi.color(SkRole.ICON_VIEW)) { close(); onView() }
        SkPill(stringResource(R.string.menu_rotate), icon = Icons.AutoMirrored.Rounded.RotateRight, iconTint = other) { Actions.turn(context, photo.id) }
        SkPill(stringResource(R.string.menu_info), opens = true, icon = Icons.Rounded.Info, iconTint = other) { close(); Actions.info = photo.id }
        SkPill(stringResource(R.string.tag_title), opens = true, icon = Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_CALL)) { close(); Actions.tagging = photo.id }
        // Opened from a search in the gallery: the photo is not what one of its words says.
        if (Nav.view == 6 && Gallery.query.isNotBlank() && photo.id > 0) queryWords(Gallery.query).forEach { w ->
            val said = stringResource(R.string.seek_refused, 1, w)
            SkPill(stringResource(R.string.seek_not, w), destructive = true, icon = Icons.Rounded.Close, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE)) {
                refuseWord(context, listOf(photo), w, said); close()
            }
        }
        SkPill(stringResource(R.string.menu_cover), icon = Icons.Rounded.AutoStories, iconTint = SkUi.color(SkRole.ICON_VIEW)) { close(); Actions.setCover(context, photo.id) }
        SkPill(stringResource(R.string.menu_focus), opens = true, icon = Icons.Rounded.CenterFocusStrong, iconTint = other) { close(); Actions.focus = photo.id }
        SkPill(stringResource(if (photo.hidden) R.string.menu_unhide else R.string.menu_hide), icon = if (photo.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { Actions.setHidden(context, photo.id, !photo.hidden) }
        SkPill(stringResource(if (photo.pinned) R.string.menu_unpin else R.string.menu_pin), icon = Icons.Rounded.PushPin, iconTint = SkUi.color(SkRole.ICON_CALL)) { Actions.setPinned(context, photo.id, !photo.pinned) }
        SkPill(stringResource(R.string.menu_share_photo), opens = true, icon = Icons.Rounded.Share, iconTint = SkUi.color(SkRole.ICON_SHARE)) { close(); Actions.sharePhoto(context, photo) }
        // In a journey's book: the photo leaves the journey, and stays in the diary.
        val journey = if (Nav.book) Trips.key(Library.book(Nav.bookId)) else null
        if (journey != null) SkPill(stringResource(R.string.menu_out_of_journey), icon = Icons.Rounded.FlightLand, iconTint = SkUi.color(SkRole.ICON_BLOCK)) {
            close(); ByHand.add(photo.taken, photo.taken, journey, free = false, out = true)
        }
        FilePills(photo.id, close)
        SojiPill(photo, close)
        SkPill(stringResource(R.string.menu_remove), opens = true, destructive = true, icon = Icons.Rounded.RemoveCircleOutline, iconTint = red) { close(); Actions.remove = photo.id }
        SkPill(stringResource(R.string.menu_delete), opens = true, destructive = true, icon = Icons.Rounded.DeleteForever, iconTint = red) { close(); FileOps.start(FileOps.DELETE, listOf(photo.id)) }
    }
}

/** The pills for a picture's file: its name, and where it lies. */
@Composable
fun FilePills(id: Long, close: () -> Unit) {
    val other = SkUi.color(SkRole.ICON_CONTACT)
    SkPill(stringResource(R.string.file_rename), opens = true, icon = Icons.Rounded.DriveFileRenameOutline, iconTint = other) { close(); FileOps.start(FileOps.RENAME, listOf(id)) }
    SkPill(stringResource(R.string.file_move), opens = true, icon = Icons.AutoMirrored.Rounded.DriveFileMove, iconTint = other) { close(); FileOps.start(FileOps.MOVE, listOf(id)) }
    TargetPills({ listOf(id) }, close)
    SkPill(stringResource(R.string.file_copy), opens = true, icon = Icons.Rounded.FileCopy, iconTint = other) { close(); FileOps.start(FileOps.COPY, listOf(id)) }
}
