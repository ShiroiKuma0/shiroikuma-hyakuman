package shiroikuma.hyakuman.ui

import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Today
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwipeDown
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeRight
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import shiroikuma.hyakuman.R
import shiroikuma.hyakuman.diary.DiaryPage
import shiroikuma.hyakuman.sk.SkDialog
import shiroikuma.hyakuman.sk.SkMenuDivider
import shiroikuma.hyakuman.sk.SkMenuHeader
import shiroikuma.hyakuman.sk.SkMenuItem
import shiroikuma.hyakuman.sk.SkPill
import shiroikuma.hyakuman.sk.SkRole
import shiroikuma.hyakuman.sk.SkSize
import shiroikuma.hyakuman.sk.SkUi

/** What the fingers do in a book, laid over the page until it is tapped away. */
@Composable
fun GuideOverlay(onClose: () -> Unit) {
    val ink = SkUi.color(SkRole.GUIDE_TEXT)
    @Composable
    fun Line(icon: ImageVector, text: String) {
        Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = SkUi.color(SkRole.GUIDE_MARK), modifier = Modifier.size(44.dp))
            Text(text, color = ink, fontSize = (SkUi.size(SkSize.LABEL_SIZE) + 2).sp, modifier = Modifier.padding(start = 16.dp))
        }
    }
    Column(
        Modifier.fillMaxSize().background(SkUi.color(SkRole.GUIDE_GROUND).copy(alpha = 0.88f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClose).padding(28.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 440.dp)) {
            Text(stringResource(R.string.menu_guide), color = ink, fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 4).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
            Line(Icons.Rounded.SwipeLeft, stringResource(R.string.guide_next))
            Line(Icons.Rounded.SwipeRight, stringResource(R.string.guide_previous))
            Line(Icons.Rounded.SwipeUp, stringResource(R.string.guide_menu))
            Line(Icons.Rounded.SwipeDown, stringResource(R.string.guide_notes))
            Line(Icons.Rounded.TouchApp, stringResource(R.string.guide_tap))
            Line(Icons.AutoMirrored.Rounded.MenuBook, stringResource(R.string.guide_hold))
            Spacer(Modifier.height(18.dp))
            SkPill(stringResource(R.string.sk_ok), main = true, onClick = onClose)
        }
    }
}

/** Year and month of every page; a month with several pages opens into its days. A tap goes to the page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateJumpDialog(pages: List<DiaryPage>, onDismiss: () -> Unit, onJump: (Int) -> Unit) {
    val locale = appLocale()
    val byDay = BookSettings.current().period == shiroikuma.hyakuman.diary.Period.DAY
    // Year -> its months in the book's order -> the pages of the month, each as the day it begins on and its index.
    val years = remember(pages) {
        val map = LinkedHashMap<Int, LinkedHashMap<Int, ArrayList<Pair<Int, Int>>>>()
        pages.forEachIndexed { index, page ->
            val date = Captions.at(page.picks.firstOrNull()?.taken ?: page.start)
            map.getOrPut(date.year) { LinkedHashMap() }.getOrPut(date.monthValue) { ArrayList() } += Captions.at(page.start).dayOfMonth to index
        }
        map
    }
    var open by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    SkDialog(onDismiss = onDismiss, title = stringResource(R.string.menu_date), icon = Icons.Rounded.Event, buttons = { SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss) }) {
        Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
            years.forEach { (year, months) ->
                Text(Captions.yearOnly(year, locale), color = SkUi.color(SkRole.DIALOG_TITLE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    months.forEach { (month, days) ->
                        val several = byDay && days.size > 1
                        SkPill(Captions.monthShort(month, locale), main = open == year to month, opens = several, icon = Icons.Rounded.CalendarMonth, iconTint = SkUi.color(SkRole.ICON_VIEW)) { if (several) open = if (open == year to month) null else year to month else onJump(days.first().second) }
                    }
                }
                val days = open?.takeIf { it.first == year }?.let { months[it.second] }
                if (days != null) FlowRow(Modifier.padding(top = 6.dp, start = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    days.forEach { (day, index) -> SkPill(day.toString(), icon = Icons.Rounded.Today, iconTint = SkUi.color(SkRole.ICON_VIEW)) { onJump(index) } }
                }
            }
        }
    }
}
