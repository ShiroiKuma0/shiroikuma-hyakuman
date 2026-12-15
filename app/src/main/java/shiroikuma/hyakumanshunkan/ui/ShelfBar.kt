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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import shiroikuma.hyakumanshunkan.sk.SK_DISABLED
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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

/**
 * One pill of a row that can be put in order: what it is kept by, its icon in the colour of [tint], its name, and what a tap does.
 * [main] gives it the thick frame and bold name of the main action, [opens] the › of a pill that opens something.
 */
class BarPill(
    val key: String, val icon: ImageVector, val tint: SkRole, val label: Int,
    val main: Boolean = false, val opens: Boolean = false, val enabled: Boolean = true, val onClick: () -> Unit,
)

/** The order of the pills at the head of the shelf, by their keys; unset, they stand as the app has them. */
const val SHELF_BAR = "shelf_bar"

/** The order of the pills in the strip at the foot of a book. */
const val BOOK_BAR = "book_bar"

/** [keys] in the order of [saved]; what [saved] does not know comes last, what is no longer there is left out. */
fun barOrder(keys: List<String>, saved: List<String>): List<String> = saved.filter { it in keys }.distinct() + keys.filter { it !in saved }

/** [order], the new order of the pills shown, with the pills of [saved] that are not shown now put back after the one they stood behind. */
fun keptOrder(order: List<String>, saved: List<String>): List<String> {
    val kept = order.toMutableList()
    saved.forEachIndexed { i, k ->
        if (k !in kept) kept.add(saved.take(i).lastOrNull { it in kept }?.let { kept.indexOf(it) + 1 } ?: 0, k)
    }
    return kept
}

/**
 * A row of pills that can be put in order — at the head of the shelf, at the foot of a book — in as many rows as they need,
 * kept under [saveKey], set [centered] or from the start. A tap does what the pill is for.
 * A pill that is held and let go is asked about ([onHold]); held and carried, it is put where it is
 * let go, the others making room, and the order is kept. [under] is what hangs on a pill: its menu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShelfBar(
    pills: List<BarPill>, modifier: Modifier = Modifier, saveKey: String = SHELF_BAR, centered: Boolean = false,
    onHold: (String) -> Unit, under: @Composable (String) -> Unit = {},
) {
    val byKey = pills.associateBy { it.key }
    val saved = AppState.list(saveKey)
    // Pills that come and go (those of the open page) keep their place among the others.
    val keys = pills.map { it.key }
    var order by remember(saved, keys) { mutableStateOf(barOrder(keys, saved)) }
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
    val haptic = LocalHapticFeedback.current
    val hold by rememberUpdatedState(onHold)
    val ink = SkUi.color(SkRole.PILL_TEXT)
    val frame = SkUi.color(SkRole.PILL_FRAME)
    val shape = skPillShape()
    val textSize = SkUi.size(SkSize.LABEL_SIZE).sp

    FlowRow(
        modifier,
        horizontalArrangement = if (centered) Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally) else Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(if (centered) 8.dp else 6.dp),
    ) {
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
                    Modifier.alpha(if (pill.enabled) 1f else SK_DISABLED).clip(shape).background(SkUi.color(SkRole.PILL_GROUND)).skPillFrame(mine || pill.main, frame, shape)
                        .clickable(enabled = pill.enabled, role = Role.Button, onClick = pill.onClick)
                        // After the click, so that it is asked first: the finger's lifting after a hold is its own, not a tap.
                        .pointerInput(k) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { at ->
                                    // The hold is long enough: the phone gives a short buzz, and the pill can be carried.
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
                                    if (was) AppState.set(saveKey, keptOrder(order, saved)) else hold(k)
                                },
                                onDragCancel = { held = null; carried = false; passed = null },
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(pill.icon, null, tint = SkUi.color(pill.tint), modifier = Modifier.size(skIconSize(textSize)))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(pill.label), color = ink, fontSize = textSize, fontWeight = if (pill.main) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (pill.opens) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink, modifier = Modifier.size(skIconSize(textSize)))
                    }
                }
                under(k)
            }
        }
    }
}
