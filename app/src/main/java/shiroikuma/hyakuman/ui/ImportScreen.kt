package shiroikuma.hyakuman.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shiroikuma.hyakuman.R
import shiroikuma.hyakuman.data.Candidate
import shiroikuma.hyakuman.sk.SkPill
import shiroikuma.hyakuman.sk.SkRole
import shiroikuma.hyakuman.sk.SkSize
import shiroikuma.hyakuman.sk.SkSwitch
import shiroikuma.hyakuman.sk.SkUi

/**
 * The selection screen: the photos that were found and are not in the diary, all ticked. A tap
 * unticks a photo; the switch ticks all or none. "Take in" takes the ticked ones and remembers
 * the others as declined; "Later" changes nothing, and they are offered again.
 */
@Composable
fun ImportScreen(offered: List<Candidate>, onLater: () -> Unit, onTakeIn: (List<Candidate>) -> Unit) {
    BackHandler(onBack = onLater)
    // The photos that are NOT ticked: a new screen starts with everything ticked.
    val off = remember(offered) { mutableStateMapOf<String, Boolean>() }
    val chosen = offered.size - off.size
    val thumb = SkUi.dp(SkSize.THUMB_WIDTH)
    val px = with(LocalDensity.current) { thumb.roundToPx() }
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.GROUND))) {
        Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.import_title), color = SkUi.color(SkRole.BAR_TOP_TITLE), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 2).sp,
                fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)))
            Text(stringResource(R.string.import_note, offered.size), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
        }
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Switch) { if (off.isEmpty()) offered.forEach { off[it.uri] = true } else off.clear() }.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.DoneAll, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.padding(end = 10.dp).then(Modifier.size(22.dp)))
            Text(stringResource(R.string.import_select_all), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.import_chosen, chosen, offered.size), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(end = 12.dp))
            SkSwitch(checked = off.isEmpty(), onCheckedChange = null)
        }
        LazyVerticalGrid(
            GridCells.Adaptive(thumb), Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(offered, key = { it.uri }) { candidate ->
                val ticked = candidate.uri !in off
                Box(Modifier.aspectRatio(1f).clickable(role = Role.Checkbox) { if (ticked) off[candidate.uri] = true else off.remove(candidate.uri) }) {
                    PhotoImage(candidate.uri, candidate.rotation, px, Modifier.fillMaxSize())
                    if (candidate.video) PlayMark(Modifier.align(Alignment.Center), 30.dp)
                    Tick(ticked, Modifier.align(Alignment.TopStart).padding(4.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            SkPill(stringResource(R.string.import_later), icon = Icons.Rounded.Schedule, onClick = onLater)
            SkPill(
                if (chosen == 0) stringResource(R.string.import_take_none) else stringResource(R.string.import_take, chosen),
                main = true, icon = Icons.Rounded.DoneAll, iconTint = SkUi.color(SkRole.ICON_CALL),
            ) { onTakeIn(offered.filter { it.uri !in off }) }
        }
    }
}

/** The mark on a photo: a round outline on the ground colour, with a solid dot in it when the photo is ticked. */
@Composable
private fun Tick(on: Boolean, modifier: Modifier = Modifier) {
    val ground = SkUi.color(SkRole.SELECT_GROUND)
    val ink = SkUi.color(if (on) SkRole.SELECT_ON else SkRole.SELECT_OFF)
    Canvas(modifier.size(22.dp)) {
        val r = size.minDimension / 2
        drawCircle(ground, r)
        drawCircle(ink, r - 1.5.dp.toPx(), style = Stroke(2.dp.toPx()))
        if (on) drawCircle(ink, r - 6.dp.toPx())
    }
}
