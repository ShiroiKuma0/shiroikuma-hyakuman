package shiroikuma.hyakumanshunkan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.skIconSize
import shiroikuma.hyakumanshunkan.sk.skPillFrame
import shiroikuma.hyakumanshunkan.sk.skPillShape

/** One pill at the head of the shelf: what it is kept by, its icon in the colour of [tint], its name, and what a tap does. */
class BarPill(val key: String, val icon: ImageVector, val tint: SkRole, val label: Int, val onClick: () -> Unit)

/** The order of the pills at the head of the shelf, by their keys; unset, they stand as the app has them. */
const val SHELF_BAR = "shelf_bar"

/** [keys] in the order of [saved]; what [saved] does not know comes last, what is no longer there is left out. */
fun barOrder(keys: List<String>, saved: List<String>): List<String> = saved.filter { it in keys }.distinct() + keys.filter { it !in saved }

/**
 * The pills at the head of the shelf, in as many rows as they need. A tap does what the pill is for.
 * A pill that is held and let go is asked about ([onHold]); held and carried, it is put where it is
 * let go, the others making room, and the order is kept. [under] is what hangs on a pill: its menu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShelfBar(pills: List<BarPill>, modifier: Modifier = Modifier, onHold: (String) -> Unit, under: @Composable (String) -> Unit) {
    val byKey = pills.associateBy { it.key }
    val saved = AppState.list(SHELF_BAR)
    var order by remember(saved) { mutableStateOf(barOrder(pills.map { it.key }, saved)) }
    // Where each pill lies in the row, without what the finger adds.
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    var held by remember { mutableStateOf<String?>(null) }
    // The finger, counted in the row; where in the pill it took hold; how far it has gone; whether that is far enough to be a carrying.
    var finger by remember { mutableStateOf(Offset.Zero) }
    var grip by remember { mutableStateOf(Offset.Zero) }
    var gone by remember { mutableStateOf(Offset.Zero) }
    var carried by remember { mutableStateOf(false) }
    // The pill that just made room: it is not asked again before the carried one has left it, or two pills of unequal width would change places for ever.
    var passed by remember { mutableStateOf<String?>(null) }
    val slop = LocalViewConfiguration.current.touchSlop
    val hold by rememberUpdatedState(onHold)
    val ink = SkUi.color(SkRole.PILL_TEXT)
    val frame = SkUi.color(SkRole.PILL_FRAME)
    val shape = skPillShape()
    val textSize = SkUi.size(SkSize.LABEL_SIZE).sp

    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (k in order) key(k) {
            val pill = byKey.getValue(k)
            val mine = held == k && carried
            Box(
                Modifier.onGloballyPositioned { bounds[k] = it.boundsInParent() }.zIndex(if (mine) 1f else 0f).graphicsLayer {
                    val at = bounds[k]
                    if (mine && at != null) { translationX = finger.x - grip.x - at.left; translationY = finger.y - grip.y - at.top }
                },
            ) {
                Row(
                    Modifier.clip(shape).background(SkUi.color(SkRole.PILL_GROUND)).skPillFrame(mine, frame, shape)
                        .clickable(role = Role.Button, onClick = pill.onClick)
                        // After the click, so that it is asked first: the finger's lifting after a hold is its own, not a tap.
                        .pointerInput(k) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { at ->
                                    held = k; carried = false; passed = null; gone = Offset.Zero; grip = at
                                    finger = (bounds[k]?.topLeft ?: Offset.Zero) + at
                                },
                                onDrag = { change, by ->
                                    change.consume()
                                    finger += by; gone += by
                                    if (!carried && gone.getDistance() > slop) carried = true
                                    val own = bounds[k]
                                    if (carried && own != null) {
                                        val middle = finger - grip + Offset(own.width / 2, own.height / 2)
                                        if (passed?.let { bounds[it]?.contains(middle) } != true) passed = null
                                        val over = order.firstOrNull { it != k && it != passed && bounds[it]?.contains(middle) == true }
                                        if (over != null) {
                                            val to = order.indexOf(over)
                                            order = order.toMutableList().apply { remove(k); add(to, k) }
                                            passed = over
                                        }
                                    }
                                },
                                onDragEnd = {
                                    val was = carried
                                    held = null; carried = false; passed = null
                                    if (was) AppState.set(SHELF_BAR, order) else hold(k)
                                },
                                onDragCancel = { held = null; carried = false; passed = null },
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(pill.icon, null, tint = SkUi.color(pill.tint), modifier = Modifier.size(skIconSize(textSize)))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(pill.label), color = ink, fontSize = textSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                under(k)
            }
        }
    }
}
