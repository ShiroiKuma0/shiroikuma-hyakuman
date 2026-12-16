package shiroikuma.hyakumanshunkan.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import shiroikuma.hyakumanshunkan.sk.skIconFrame
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Sell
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.seek.FacePrint
import shiroikuma.hyakumanshunkan.seek.Seek
import shiroikuma.hyakumanshunkan.seek.Teach
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp

/** The faces of a photo, each cut out of [picture] with some room around it. */
internal fun faceCuts(picture: Bitmap, faces: List<FacePrint>): List<Bitmap?> = faces.map { f ->
    runCatching {
        val w = (f.x1 - f.x0) * picture.width
        val h = (f.y1 - f.y0) * picture.height
        val x0 = ((f.x0 * picture.width) - 0.2f * w).toInt().coerceIn(0, picture.width - 1)
        val y0 = ((f.y0 * picture.height) - 0.2f * h).toInt().coerceIn(0, picture.height - 1)
        val x1 = ((f.x1 * picture.width) + 0.2f * w).toInt().coerceIn(x0 + 1, picture.width)
        val y1 = ((f.y1 * picture.height) + 0.2f * h).toInt().coerceIn(y0 + 1, picture.height)
        Bitmap.createBitmap(picture, x0, y0, x1 - x0, y1 - y0)
    }.getOrNull()
}

/**
 * Teaching the search with one photo: a name for each face the search found in it, tags for the
 * whole photo. A name or a tag becomes a word the photo is found by; the photos that look alike
 * are then offered as “Perhaps also” where it is searched for.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagDialog(id: Long, onClose: () -> Unit) {
    val context = LocalContext.current
    val photo = Library.photo(id)
    if (photo == null) { onClose(); return }
    val faces by produceState<List<FacePrint>?>(null, id) { value = offMain { Seek.ready(context); Seek.facesOf(id) } }
    val cuts by produceState<List<Bitmap?>>(emptyList(), faces) {
        val list = faces ?: return@produceState
        if (list.isEmpty()) return@produceState
        value = offMain { Thumbs.read(context, photo.uri, photo.rotation, 1024, photo.turn)?.let { faceCuts(it, list) } ?: emptyList() }
    }
    val tags = Library.tags
    val given = Library.tagged.filter { it.photo == id && it.yes }
    // What is being given a name or a tag: the face's number, or -1 for the whole photo; null while nothing is.
    var editing by remember { mutableStateOf<Int?>(null) }
    var typed by remember { mutableStateOf("") }
    fun give(name: String, face: Int) {
        val kind = if (face >= 0) Teach.PERSON else Teach.SCENE
        if (name.isBlank()) return
        Work.scope.launch { Library.setTagged(context.applicationContext, name, kind, id, face, true) }
        editing = null; typed = ""
    }
    fun take(tag: Library.Tag, face: Int) = Work.scope.launch { Library.setTagged(context.applicationContext, tag.name, tag.kind, id, face, null) }

    @Composable
    fun Chips(face: Int) {
        val kind = if (face >= 0) Teach.PERSON else Teach.SCENE
        val mine = given.filter { it.face == face }.mapNotNull { g -> tags.firstOrNull { it.id == g.tag && it.kind == kind } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            mine.forEach { tag -> SkPill(tag.name, icon = Icons.Rounded.Close, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { take(tag, face) } }
            if (editing != face) SkPill(stringResource(if (face >= 0) R.string.tag_name_face else R.string.tag_add), opens = true, icon = Icons.Rounded.Add, iconTint = SkUi.color(SkRole.ICON_CALL)) { editing = face; typed = "" }
        }
        if (editing == face) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SkTextField(typed, { typed = it }, Modifier.weight(1f), singleLine = true, hint = stringResource(if (face >= 0) R.string.tag_name_hint else R.string.tag_hint))
                SkPill(stringResource(R.string.tag_give), Modifier.padding(start = 6.dp), main = true, enabled = typed.isNotBlank()) { give(typed.trim(), face) }
            }
            // The names or tags given before, those that begin as typed first: one touch gives one.
            val known = tags.filter { it.kind == kind && it.name !in mine.map { m -> m.name } }
                .sortedWith(compareBy({ !it.name.startsWith(typed.trim(), ignoreCase = true) }, { it.name }))
            if (known.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                known.take(24).forEach { tag -> SkPill(tag.name, icon = if (kind == Teach.PERSON) Icons.Rounded.Face else Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_VIEW)) { give(tag.name, face) } }
            }
        }
    }

    SkDialog(onDismiss = onClose, title = stringResource(R.string.tag_title), icon = Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_CALL), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_close), main = true, onClick = onClose) }) {
        Text(stringResource(R.string.tag_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(bottom = 10.dp))
        Text(stringResource(R.string.tag_faces), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold)
        val list = faces
        when {
            list == null -> Text(stringResource(R.string.gallery_reading), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            list.isEmpty() -> Text(stringResource(if (Seek.isRead(id)) R.string.tag_no_faces else R.string.tag_not_read), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(vertical = 4.dp))
            else -> list.forEachIndexed { n, f ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                    val cut = cuts.getOrNull(n)
                    if (cut != null) Image(cut.asImageBitmap(), null, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    else androidx.compose.foundation.layout.Box(Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(SkUi.color(SkRole.PAGE_PLACEHOLDER)))
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        if (f.print.isEmpty()) Text(stringResource(R.string.tag_face_unknown), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                        Chips(n)
                    }
                }
            }
        }
        Text(stringResource(R.string.tag_photo), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
        Chips(-1)
    }
}

/**
 * Under the search field while it is touched and nothing is typed: the names and tags taught to
 * the search, with how many photos carry each, and the latest searches — one touch searches —
 * the way to everything that can be searched ([SeekWords]), and a ✕ that closes the strip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeekSuggestions(onAll: () -> Unit, onClose: () -> Unit, onPick: (String) -> Unit) {
    val tagged = Library.tagged
    val counts = remember(tagged) { tagged.filter { it.yes }.groupBy { it.tag }.mapValues { (_, l) -> l.map { it.photo }.distinct().size } }
    val tags = Library.tags.filter { (counts[it.id] ?: 0) > 0 }.sortedByDescending { counts[it.id] ?: 0 }
    val recent = SeekShelf.recent()
    Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(start = 12.dp, end = 8.dp, bottom = 8.dp)) {
        if (tags.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            tags.take(30).forEach { tag ->
                SkPill("${tag.name} · ${counts[tag.id]}", icon = if (tag.kind == Teach.PERSON) Icons.Rounded.Face else Icons.Rounded.Sell, iconTint = SkUi.color(if (tag.kind == Teach.PERSON) SkRole.ICON_CONTACT else SkRole.ICON_CALL)) { onPick(tag.name) }
            }
        }
        if (recent.isNotEmpty()) {
            Text(stringResource(R.string.seek_recent), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                recent.forEach { q -> SkPill(q, icon = Icons.Rounded.History, iconTint = SkUi.color(SkRole.ICON_VIEW)) { onPick(q) } }
            }
        }
        // The way to everything, and at the right the ✕ that closes the strip.
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SkPill(stringResource(R.string.seek_all_open), main = true, opens = true, onClick = onAll)
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            androidx.compose.material3.Icon(Icons.Rounded.Close, stringResource(R.string.sk_close), tint = SkUi.color(SkRole.ICON_BUTTON),
                modifier = Modifier.padding(start = 8.dp).skIconFrame().clip(androidx.compose.foundation.shape.CircleShape).clickable(onClick = onClose).padding(10.dp).size(24.dp))
        }
    }
}

/** The names and tags taught to the search: each with how many photos carry it, to be renamed or forgotten. */
@Composable
fun TagsManager(onClose: () -> Unit) {
    val context = LocalContext.current
    val tagged = Library.tagged
    val counts = remember(tagged) { tagged.filter { it.yes }.groupBy { it.tag }.mapValues { (_, l) -> l.map { it.photo }.distinct().size } }
    var renaming by remember { mutableStateOf<Library.Tag?>(null) }
    var name by remember { mutableStateOf("") }
    SkDialog(onDismiss = onClose, title = stringResource(R.string.tag_manage), icon = Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_CALL), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_close), main = true, onClick = onClose) }) {
        val tags = Library.tags
        if (tags.isEmpty()) Text(stringResource(R.string.tag_none), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
        listOf(Teach.PERSON to R.string.tag_people, Teach.SCENE to R.string.tag_tags).forEach { (kind, heading) ->
            val these = tags.filter { it.kind == kind }
            if (these.isEmpty()) return@forEach
            Text(stringResource(heading), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            these.forEach { tag ->
                if (renaming?.id == tag.id) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SkTextField(name, { name = it }, Modifier.weight(1f), singleLine = true)
                    SkPill(stringResource(R.string.sk_ok), Modifier.padding(start = 6.dp), main = true, enabled = name.isNotBlank()) {
                        Work.scope.launch { Library.renameTag(context.applicationContext, tag.id, name) }; renaming = null
                    }
                } else Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${tag.name} · ${counts[tag.id] ?: 0}", color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f))
                    SkPill(stringResource(R.string.book_rename), Modifier.padding(start = 6.dp), opens = true) { renaming = tag; name = tag.name }
                    SkPill(stringResource(R.string.tag_forget), Modifier.padding(start = 6.dp), destructive = true) { Work.scope.launch { Library.dropTag(context.applicationContext, tag.id) } }
                }
            }
        }
    }
}

/** Tags given to several photos of the diary at once: the tags all of them carry can be taken away, a new or a known one given to all. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagManyDialog(ids: List<Long>, onClose: () -> Unit) {
    val context = LocalContext.current
    val tags = Library.tags.filter { it.kind == Teach.SCENE }
    val given = Library.tagged.filter { it.face == -1 && it.yes && it.photo in ids }
    val common = tags.filter { tag -> ids.all { id -> given.any { it.tag == tag.id && it.photo == id } } }
    var typed by remember { mutableStateOf("") }
    fun give(name: String) {
        if (name.isBlank()) return
        Work.scope.launch { ids.forEach { Library.setTagged(context.applicationContext, name.trim(), Teach.SCENE, it, -1, true) } }
        typed = ""
    }
    SkDialog(onDismiss = onClose, title = stringResource(R.string.tag_title), icon = Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_CALL), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_close), main = true, onClick = onClose) }) {
        Text(stringResource(R.string.tag_many_note, ids.size), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(bottom = 10.dp))
        if (common.isNotEmpty()) FlowRow(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            common.forEach { tag -> SkPill(tag.name, icon = Icons.Rounded.Close, iconTint = SkUi.color(SkRole.ICON_BLOCK)) {
                Work.scope.launch { ids.forEach { Library.setTagged(context.applicationContext, tag.name, Teach.SCENE, it, -1, null) } }
            } }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SkTextField(typed, { typed = it }, Modifier.weight(1f), singleLine = true, hint = stringResource(R.string.tag_hint))
            SkPill(stringResource(R.string.tag_give), Modifier.padding(start = 6.dp), main = true, enabled = typed.isNotBlank()) { give(typed) }
        }
        val known = tags.filter { it !in common }.sortedWith(compareBy({ !it.name.startsWith(typed.trim(), ignoreCase = true) }, { it.name }))
        if (known.isNotEmpty()) FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            known.take(24).forEach { tag -> SkPill(tag.name, icon = Icons.Rounded.Sell, iconTint = SkUi.color(SkRole.ICON_VIEW)) { give(tag.name) } }
        }
    }
}
