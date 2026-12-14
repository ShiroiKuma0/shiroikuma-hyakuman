package shiroikuma.hyakumanshunkan.ui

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
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.diary.DiaryPage
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkMenuDivider
import shiroikuma.hyakumanshunkan.sk.SkMenuHeader
import shiroikuma.hyakumanshunkan.sk.SkMenuItem
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi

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
