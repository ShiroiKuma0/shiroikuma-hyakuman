package shiroikuma.hyakumanshunkan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import shiroikuma.hyakumanshunkan.sk.SkMenuDivider
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.sk.SkMenu
import shiroikuma.hyakumanshunkan.sk.SkMenuItem
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkUi

/**
 * A picture lying loose on the desk: where its middle is, how long its longer side is — both in
 * pixels of the desk — and how far it is turned, in degrees.
 */
class Loose(val photo: Photo, x: Float, y: Float, long: Float, turn: Float) {
    var x by mutableFloatStateOf(x)
    var y by mutableFloatStateOf(y)
    var long by mutableFloatStateOf(long)
    var turn by mutableFloatStateOf(turn)

    /** Width over height; a picture from outside the diary tells it only once it was read. */
    var aspect by mutableFloatStateOf(photo.aspect)
    var known = photo.width > 0 && photo.height > 0

    val width: Float get() = if (aspect >= 1f) long else long * aspect
    val height: Float get() = if (aspect >= 1f) long / aspect else long

    /** A point of the desk as the picture sees it: from its middle, along its own sides. */
    fun local(point: Offset): Offset {
        val angle = Math.toRadians(-turn.toDouble())
        val dx = point.x - x
        val dy = point.y - y
        return Offset((dx * cos(angle) - dy * sin(angle)).toFloat(), (dx * sin(angle) + dy * cos(angle)).toFloat())
    }

    /** Whether the point lies on the picture, or no further than [slack] outside it: an edge is caught from either side. */
    fun holds(point: Offset, slack: Float = 0f): Boolean = local(point).let { abs(it.x) <= width / 2 + slack && abs(it.y) <= height / 2 + slack }
}

/** What lies on the desk, kept while a picture of it is looked at in the viewer; empty whenever the desk is opened. */
object DeskState {
    /** What the pictures on the ground are dealt by; a new one shuffles them. */
    var seed by mutableStateOf(System.nanoTime())
    val loose = mutableStateListOf<Loose>()
    var list = LazyListState()

    /** The pictures that fly in, in the order of a shuffle: none comes twice before all have come. */
    val deck = ArrayDeque<Photo>()

    /** The desk is cleared and dealt anew. */
    fun shuffle() {
        loose.clear()
        deck.clear()
        list = LazyListState()
        seed = System.nanoTime()
    }
}

/** No more pictures than this lie loose; the one that has lain longest goes. */
private const val LOOSE_MOST = 14

/** The pictures on the ground, band under band: every band a row of blocks, a block one large picture or four small ones. */
private class Block(val large: Boolean, val photos: List<Photo>)

private fun deal(photos: List<Photo>, seed: Long, blocks: Int): List<List<Block>> {
    val random = Random(seed)
    val left = ArrayDeque(photos.shuffled(random))
    val bands = ArrayList<List<Block>>()
    while (left.isNotEmpty()) {
        // Large and small take turns along a band, and the bands begin with either.
        var large = random.nextBoolean()
        val band = ArrayList<Block>()
        repeat(blocks) {
            if (left.isEmpty()) return@repeat
            band += Block(large, List(min(if (large) 1 else 4, left.size)) { left.removeFirst() })
            large = !large
        }
        bands += band
    }
    return bands
}

/**
 * The desk: the pictures of [photos] shuffled and laid out as a ground of large and small ones.
 * A tap on one lays it on top, loose, at a size and a tilt of its own. A loose picture is
 * dragged anywhere, made larger or smaller at an edge, turned as well at a corner, or both with two
 * fingers; flicked, it flies off, and another one flies in from the other side. The back button
 * puts the uppermost away.
 */
@Composable
fun Desk(photos: List<Photo>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val seed = DeskState.seed
    val loose = DeskState.loose
    val all by rememberUpdatedState(photos)
    var menuFor by remember { mutableStateOf<Loose?>(null) }
    var menuAt by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(Offset.Zero) }
    val rim = with(density) { 44.dp.toPx() }
    val slack = with(density) { 20.dp.toPx() }
    val least = with(density) { 90.dp.toPx() }

    fun sized(): Float = min(size.x, size.y) * (0.5f + Random.nextFloat() * 0.4f)
    fun tilted(): Float = Random.nextFloat() * 10f - 5f
    fun lay(photo: Photo) {
        val lying = loose.firstOrNull { it.photo.id == photo.id }
        if (lying != null) { loose.remove(lying); loose.add(lying); return }
        loose.add(Loose(photo, size.x * (0.5f + (Random.nextFloat() - 0.5f) * 0.24f), size.y * (0.5f + (Random.nextFloat() - 0.5f) * 0.2f), sized(), tilted()))
        while (loose.size > LOOSE_MOST) loose.removeAt(0)
    }
    /** The next picture to fly in: from the shuffled deck, which is dealt anew when it is through. */
    fun next(): Photo? {
        if (all.isEmpty()) return null
        repeat(2) {
            if (DeskState.deck.isEmpty()) DeskState.deck.addAll(all.shuffled())
            while (DeskState.deck.isNotEmpty()) {
                val photo = DeskState.deck.removeFirst()
                if (loose.none { it.photo.id == photo.id }) return photo
            }
        }
        return null
    }
    /** The picture flies off the way it was flicked, and another one flies in from the other side, the same way. */
    fun fling(one: Loose, vx: Float, vy: Float) {
        val speed = hypot(vx, vy)
        val dx = vx / speed
        val dy = vy / speed
        val far = hypot(size.x, size.y) + one.long
        val fromX = one.x
        val fromY = one.y
        scope.launch {
            animate(0f, 1f, animationSpec = tween(300, easing = LinearEasing)) { t, _ -> one.x = fromX + dx * far * t; one.y = fromY + dy * far * t }
            loose.remove(one)
        }
        val photo = next() ?: return
        val toX = size.x * (0.5f + (Random.nextFloat() - 0.5f) * 0.2f)
        val toY = size.y * (0.5f + (Random.nextFloat() - 0.5f) * 0.16f)
        val come = Loose(photo, toX - dx * far, toY - dy * far, sized(), tilted())
        loose.add(come)
        scope.launch {
            animate(0f, 1f, animationSpec = tween(520, easing = LinearOutSlowInEasing)) { t, _ -> come.x = toX - dx * far * (1 - t); come.y = toY - dy * far * (1 - t) }
        }
    }

    BackHandler(loose.isNotEmpty()) { loose.removeAt(loose.lastIndex) }
    BoxWithConstraints(
        Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
            var tapped = 0L
            var tappedAt = 0L
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                // The uppermost picture under the finger; the ground is left to itself.
                val hit = loose.lastOrNull { it.holds(down.position) } ?: loose.lastOrNull { it.holds(down.position, slack) } ?: return@awaitEachGesture
                down.consume()
                if (loose.last() !== hit) { loose.remove(hit); loose.add(hit) }
                val at = hit.local(down.position)
                val nearX = hit.width / 2 - abs(at.x)
                val nearY = hit.height / 2 - abs(at.y)
                // The band along the edges that turns and resizes: a seventh of the shorter side, never narrower than a finger, never more than a third of the picture.
                val grip = min(max(rim, min(hit.width, hit.height) * 0.14f), min(hit.width, hit.height) * 0.33f)
                // 0 the picture is moved, 1 turned and resized by a corner, 2 made larger or smaller by an edge.
                val mode = if (nearX < grip * 1.3f && nearY < grip * 1.3f) 1 else if (nearX < grip || nearY < grip) 2 else 0
                val middle = Offset(hit.x, hit.y)
                val angle = atan2(down.position.y - middle.y, down.position.x - middle.x)
                val reach = (down.position - middle).getDistance().coerceAtLeast(1f)
                val turn = hit.turn
                val long = hit.long
                val most = max(size.x, size.y) * 3f
                val tracker = VelocityTracker()
                tracker.addPosition(down.uptimeMillis, down.position)
                var moved = mode != 0
                var many = false
                var held = false
                var last = down.uptimeMillis
                while (true) {
                    // A finger that rests on a picture asks for its menu.
                    val event = if (!moved && !held) withTimeoutOrNull((viewConfiguration.longPressTimeoutMillis - (last - down.uptimeMillis)).coerceAtLeast(1L)) { awaitPointerEvent(PointerEventPass.Initial) }
                    else awaitPointerEvent(PointerEventPass.Initial)
                    if (event == null) { held = true; menuAt = down.position; menuFor = hit; continue }
                    val pressed = event.changes.filter { it.pressed }
                    event.changes.firstOrNull()?.let { last = it.uptimeMillis }
                    if (pressed.isEmpty()) { event.changes.forEach { it.consume() }; break }
                    if (!held) {
                        if (pressed.size > 1) {
                            many = true
                            moved = true
                            val pan = event.calculatePan()
                            hit.x += pan.x
                            hit.y += pan.y
                            hit.long = (hit.long * event.calculateZoom()).coerceIn(least, most)
                            hit.turn += event.calculateRotation()
                        } else if (!many) {
                            val change = pressed.first()
                            when (mode) {
                                0 -> {
                                    if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                    if (moved) { val by = change.positionChange(); hit.x += by.x; hit.y += by.y }
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                }
                                // A corner does both: around the middle it turns the picture, away from it and towards it it resizes it.
                                1 -> {
                                    hit.turn = turn + Math.toDegrees((atan2(change.position.y - middle.y, change.position.x - middle.x) - angle).toDouble()).toFloat()
                                    hit.long = (long * (change.position - middle).getDistance() / reach).coerceIn(least, most)
                                }
                                // Dragged outwards the picture grows, dragged inwards it shrinks, about its middle.
                                else -> hit.long = (long * (change.position - middle).getDistance() / reach).coerceIn(least, most)
                            }
                        }
                    }
                    event.changes.forEach { it.consume() }
                }
                if (held) return@awaitEachGesture
                if (mode == 0 && !moved) {
                    // A second tap soon after the first opens the picture in the viewer.
                    if (tapped == hit.photo.id && last - tappedAt < 350) { tapped = 0L; Nav.viewer = hit.photo.id } else { tapped = hit.photo.id; tappedAt = last }
                } else if (mode == 0 && !many) {
                    val velocity = tracker.calculateVelocity()
                    if (hypot(velocity.x, velocity.y) > 900.dp.toPx()) fling(hit, velocity.x, velocity.y)
                }
            }
        },
    ) {
        SideEffect { size = Offset(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()) }
        val blocks = (maxWidth.value / 270f).roundToInt().coerceIn(2, 6)
        val side = maxWidth / blocks
        val px = constraints.maxWidth / blocks
        val bands by produceState<List<List<Block>>?>(null, photos, seed, blocks) { value = offMain { deal(photos, seed, blocks) } }
        @Composable
        fun Tile(photo: Photo?, px: Int, modifier: Modifier) {
            if (photo == null) { Spacer(modifier); return }
            Box(modifier.padding(1.dp).clickable { lay(photo) }) {
                PhotoImage(photo, px, Modifier.fillMaxSize())
                if (photo.video) PlayMark(Modifier.align(Alignment.Center), with(density) { (px * 0.3f).toDp() })
            }
        }
        LazyColumn(Modifier.fillMaxSize(), state = DeskState.list) {
            items(bands.orEmpty()) { band ->
                Row(Modifier.fillMaxWidth().height(side)) {
                    band.forEach { one ->
                        val block = one.photos
                        if (one.large) Tile(block[0], px, Modifier.size(side))
                        else Column(Modifier.size(side)) {
                            Row(Modifier.weight(1f)) { Tile(block.getOrNull(0), px / 2, Modifier.weight(1f).fillMaxSize()); Tile(block.getOrNull(1), px / 2, Modifier.weight(1f).fillMaxSize()) }
                            Row(Modifier.weight(1f)) { Tile(block.getOrNull(2), px / 2, Modifier.weight(1f).fillMaxSize()); Tile(block.getOrNull(3), px / 2, Modifier.weight(1f).fillMaxSize()) }
                        }
                    }
                }
            }
        }
        // Under loose pictures the ground steps back.
        if (loose.isNotEmpty()) Box(Modifier.fillMaxSize().background(SkUi.color(SkRole.DESK_SHADE).copy(alpha = 0.62f)))
        loose.forEach { one -> key(one.photo.id) { LoosePicture(one) } }
        Box(Modifier.offset { IntOffset(menuAt.x.roundToInt(), menuAt.y.roundToInt()) }) {
            SkMenu(expanded = menuFor != null, onDismiss = { menuFor = null }) {
                val one = menuFor
                if (one != null) {
                    SkMenuItem(stringResource(R.string.menu_view), { menuFor = null; Nav.viewer = one.photo.id }, icon = Icons.Rounded.Image, tint = SkRole.ICON_VIEW, opens = true)
                    SkMenuItem(stringResource(R.string.desk_put_away), { menuFor = null; loose.remove(one) }, icon = Icons.Rounded.Inventory2, tint = SkRole.ICON_BLOCK)
                    if (one.photo.id < 0) SkMenuItem(stringResource(R.string.gallery_to_diary), { menuFor = null; importPicked(context, listOf(one.photo.id)) }, icon = Icons.Rounded.AddPhotoAlternate, tint = SkRole.ICON_CALL)
                    val id = one.photo.id
                    SkMenuDivider()
                    SkMenuItem(stringResource(R.string.menu_info), { menuFor = null; Actions.info = id }, icon = Icons.Rounded.Info, tint = SkRole.ICON_CONTACT, opens = true)
                    SkMenuItem(stringResource(R.string.file_share), { menuFor = null; FileOps.share(context, listOf(one.photo)) }, icon = Icons.Rounded.Share, tint = SkRole.ICON_SHARE, opens = true)
                    SkMenuItem(stringResource(R.string.file_rename), { menuFor = null; FileOps.start(FileOps.RENAME, listOf(id)) }, icon = Icons.Rounded.DriveFileRenameOutline, tint = SkRole.ICON_CONTACT, opens = true)
                    SkMenuItem(stringResource(R.string.file_move), { menuFor = null; FileOps.start(FileOps.MOVE, listOf(id)) }, icon = Icons.AutoMirrored.Rounded.DriveFileMove, tint = SkRole.ICON_CONTACT, opens = true)
                    SkMenuItem(stringResource(R.string.file_copy), { menuFor = null; FileOps.start(FileOps.COPY, listOf(id)) }, icon = Icons.Rounded.FileCopy, tint = SkRole.ICON_CONTACT, opens = true)
                    SkMenuItem(stringResource(R.string.menu_delete), { menuFor = null; FileOps.start(FileOps.DELETE, listOf(id)) }, icon = Icons.Rounded.DeleteForever, tint = SkRole.ICON_DELETE, opens = true, destructive = true)
                }
            }
        }
    }
}

/** A loose picture: its photo whole, in an edge, where and as large and as far turned as it lies. */
@Composable
private fun LoosePicture(one: Loose) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val photo = one.photo
    val bucket = Thumbs.bucket(one.long.toInt())
    val bitmap by produceState(Thumbs.nearest(photo.uri, bucket, photo.turn), photo.uri, bucket, photo.turn) {
        Thumbs.load(context, photo.uri, photo.rotation, bucket, photo.turn)?.let { value = it }
    }
    val read = bitmap
    if (read != null && !one.known) SideEffect { one.aspect = (read.width.toFloat() / read.height).coerceIn(0.2f, 5f); one.known = true }
    val width = one.width
    val height = one.height
    Box(
        Modifier.offset { IntOffset((one.x - width / 2).roundToInt(), (one.y - height / 2).roundToInt()) }
            .size(with(density) { width.toDp() }, with(density) { height.toDp() })
            .graphicsLayer { rotationZ = one.turn }
            .background(SkUi.color(SkRole.PAGE_PLACEHOLDER)).border(3.dp, SkUi.color(SkRole.DESK_EDGE)).padding(3.dp),
    ) {
        if (read != null) Image(read.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        if (photo.video) PlayMark(Modifier.align(Alignment.Center), with(density) { (min(width, height) * 0.25f).toDp() })
    }
}
