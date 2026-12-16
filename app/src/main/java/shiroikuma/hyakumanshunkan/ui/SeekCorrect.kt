package shiroikuma.hyakumanshunkan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.seek.Lookup
import shiroikuma.hyakumanshunkan.seek.Seek
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp
import shiroikuma.hyakumanshunkan.sk.skIconFrame

/** The words of a query as typed, each once. */
fun queryWords(query: String): List<String> = query.split(Regex("[\\s、　]+")).filter { it.isNotBlank() }.distinctBy { Lookup.fold(it) }

/** Why a word found a photo, in a few words. */
@Composable
fun whyText(sources: Set<Lookup.Source>): String {
    val parts = ArrayList<String>()
    sources.sortedBy { it.ordinal }.forEach {
        parts += stringResource(
            when (it) {
                Lookup.Source.THING -> R.string.seek_why_thing
                Lookup.Source.FACE -> R.string.seek_why_face
                Lookup.Source.COLOUR -> R.string.seek_why_colour
                Lookup.Source.LIGHT -> R.string.seek_why_light
                Lookup.Source.WHEN -> R.string.seek_why_when
                Lookup.Source.PLACE -> R.string.seek_why_place
                Lookup.Source.NAME -> R.string.seek_why_name
                Lookup.Source.WRITTEN -> R.string.seek_why_written
                Lookup.Source.TAUGHT -> R.string.seek_why_taught
            },
        )
    }
    return parts.joinToString(", ")
}

/** Refuses [photos] the word [word] in the background, and says so. */
fun refuseWord(context: android.content.Context, photos: List<Photo>, word: String, said: String) {
    Work.scope.launch { Seek.refuse(context.applicationContext, photos, word) }
    SkToast.show(said)
}

/**
 * Correcting a search: every photo [query] found, in a grid; which word is wrong is chosen
 * where there are several, a touch marks a photo that does not show it, and under each photo
 * stands why the word found it. The main pill refuses the marked photos that word ([Seek.refuse]).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeekCorrect(query: String, photos: List<Photo>, onClose: () -> Unit) {
    val context = LocalContext.current
    val words = remember(query) { queryWords(query) }
    var word by remember { mutableStateOf(words.lastOrNull().orEmpty()) }
    var wrong by remember { mutableStateOf(emptySet<Long>()) }
    val own = remember(photos) { photos.filter { it.id > 0 } }
    val why by produceState<Map<Long, Set<Lookup.Source>>>(emptyMap(), word, own) {
        value = offMain { own.associate { it.id to Seek.why(context, it, word) } }
    }
    val said = stringResource(R.string.seek_refused, wrong.size, word)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.DIALOG_GROUND)).padding(top = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.seek_correct_title), color = SkUi.color(SkRole.DIALOG_TITLE), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
                    fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.Close, stringResource(R.string.sk_close), tint = SkUi.color(SkRole.ICON_BUTTON),
                    modifier = Modifier.skIconFrame().clip(CircleShape).clickable(onClick = onClose).padding(10.dp).size(24.dp))
            }
            Column(Modifier.padding(horizontal = 16.dp)) {
                if (words.size > 1) {
                    Text(stringResource(R.string.seek_correct_which), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        words.forEach { w -> SkPill(w, main = w == word) { word = w } }
                    }
                }
                Text(stringResource(R.string.seek_correct_note, word), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
            }
            LazyVerticalGrid(GridCells.Adaptive(116.dp), Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(own, key = { it.id }) { photo ->
                    val marked = photo.id in wrong
                    Column(Modifier.clickable { wrong = if (marked) wrong - photo.id else wrong + photo.id }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).then(if (marked) Modifier.border(4.dp, SkUi.color(SkRole.PILL_DESTRUCTIVE)) else Modifier)) {
                            PhotoImage(photo, 320, Modifier.fillMaxSize().padding(if (marked) 4.dp else 0.dp))
                            if (marked) Icon(Icons.Rounded.Close, null, tint = SkUi.color(SkRole.PILL_DESTRUCTIVE),
                                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(CircleShape).background(SkUi.color(SkRole.DIALOG_GROUND)).padding(4.dp).size(26.dp))
                        }
                        Text(why[photo.id]?.let { whyText(it) }.orEmpty(), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp() * 0.9f,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                SkPill(stringResource(R.string.sk_cancel), onClick = onClose)
                Spacer(Modifier.weight(1f))
                SkPill(stringResource(R.string.seek_not, word) + if (wrong.isNotEmpty()) " (${wrong.size})" else "", main = true, destructive = true, enabled = wrong.isNotEmpty()) {
                    refuseWord(context, own.filter { it.id in wrong }, word, said)
                    onClose()
                }
            }
        }
    }
}
