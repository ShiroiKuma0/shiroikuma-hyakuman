package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Candidate
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.index.Indexer
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi

/**
 * The pictures the system's index knows and the diary does not hold yet: the gallery looks for
 * them whenever it is entered and whenever the app is in front again, and shows them among the
 * diary's own, marked. They are no photos of the diary — they have numbers below zero, as the
 * pictures of a directory outside it — until they are taken in.
 */
object Fresh {
    /** Counts on whenever a look found something else than the last one. */
    var revision by mutableStateOf(0)

    @Volatile private var found: List<Candidate> = emptyList()
    @Volatile private var mark = 0

    /** Files deleted while the app lives: a look that was already under way must not bring them back. */
    private val erased = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    /**
     * Looks through the system's index. What a start does for the camera's directories is done
     * here too: a photo that is gone leaves the diary, one that lies under a new address is
     * found again. Never on the main thread.
     */
    suspend fun look(context: Context) {
        val app = context.applicationContext
        if (!Indexer.allowed(app)) return
        Work.looking.withLock {
            runCatching {
                val all = Indexer.camera(app, everywhere = true)
                val camera = all.filter { Indexer.isCameraDir(it.dir) }
                if (camera.isNotEmpty()) {
                    Library.readdress(app, camera)
                    Indexer.dropVanished(app, camera)
                    Library.adopt(app, camera)
                }
                val now = all.fold(all.size) { hash, one -> 31 * hash + one.uri.hashCode() + one.name.hashCode() }
                found = if (erased.isEmpty()) all else all.filter { it.file !in erased }
                if (now != mark) { mark = now; revision++ }
            }.onFailure { Diag.index(app, "look for new pictures failed: $it") }
        }
    }

    /** These files — by [Library.file] — were deleted: they leave what was found at once, whatever the system's index still says. */
    fun forget(files: Collection<String>) {
        erased.addAll(files)
        val left = found.filter { it.file !in erased }
        if (left.size != found.size) { found = left; revision++ }
    }

    /** This file — by [Library.file] — was moved or renamed: it leaves what was found under its old name at once. */
    fun moved(file: String) {
        val left = found.filter { it.file != file }
        if (left.size != found.size) { found = left; revision++ }
    }

    /**
     * The pictures of [source] that are not in the diary: of an album, those in its directory;
     * of every photo, those in the camera's directories and in the directories the diary
     * holds photos in — without what is left out of the diary by its settings.
     */
    fun of(source: String?): List<Photo> {
        val all = found
        if (all.isEmpty() || (source != null && !source.startsWith("d:"))) return emptyList()
        val inDiary = Library.files()
        val here = if (source == null) {
            val dirs = Library.photos.mapTo(HashSet()) { it.dir }
            Indexer.filtered(all.filter { Indexer.isCameraDir(it.dir) || it.dir in dirs })
        } else {
            val dir = source.drop(2)
            val deep = Sources.deepAlbum(dir)
            all.filter { it.dir == dir || (deep && it.dir.startsWith("$dir/")) }
        }
        return Sources.known(here.filter { it.file !in inDiary && it.file !in erased })
    }

    /** Those of them that are new: not left out on the selection screen before. Never on the main thread. */
    fun new(context: Context, source: String?): List<Photo> {
        val all = of(source)
        if (all.isEmpty()) return all
        val seen = Library.seen(context.applicationContext)
        return all.filter { it.uri !in seen && Library.file(it.dir, it.name) !in seen }
    }
}

/** The line on the shelf that says that there are new pictures, with the pill that leads to them in the gallery. */
@Composable
fun FreshNote(count: Int, onSee: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clip(shape).border(1.25.dp, SkUi.color(SkRole.PILL_FRAME), shape).padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.NewReleases, null, tint = SkUi.color(SkRole.ACCENT), modifier = Modifier.padding(end = 10.dp).size(22.dp))
        Text(stringResource(R.string.fresh_box, count), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
        SkPill(stringResource(R.string.fresh_see), main = true, opens = true, onClick = onSee)
    }
}

/** What the selection screen shows below the pictures it offers ([offered], which it belongs to): those of the same place that are in the diary, and those that were left out before. */
class Beside(val offered: List<Candidate>, val held: List<Photo>, val ignored: List<Candidate>)

/**
 * The boxed line under the one of the names: how many pictures of what is shown are not in the
 * diary yet, with what is done with them — they are cleaned in 白い熊 写真掃除, which opens at the
 * newest of them, or offered on the selection screen, all ticked, above what was decided before.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FreshBox(fresh: List<Photo>, ignored: List<Photo>, held: List<Photo>, everything: Boolean, fixes: List<shiroikuma.hyakumanshunkan.diary.NameFix.Proposal>, onNames: (Set<Long>) -> Unit) {
    if (fresh.isEmpty()) return
    val context = LocalContext.current
    val soji = remember { Soji.installed(context) }
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clip(shape).border(1.25.dp, SkUi.color(SkRole.PILL_FRAME), shape).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.NewReleases, null, tint = SkUi.color(SkRole.ACCENT), modifier = Modifier.padding(end = 10.dp).size(22.dp))
            Text(stringResource(R.string.fresh_box, fresh.size), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
        }
        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // In the order they are gone through: the names are set right, the weaker pictures are put away, what is left is taken in.
            val ids = remember(fresh) { fresh.mapTo(HashSet()) { it.id } }
            val names = remember(fixes, ids) { fixes.filter { it.id in ids && it.ticked } }
            // The names are shown first, all ticked, so that some can be left as they are.
            if (names.isNotEmpty()) SkPill(stringResource(R.string.fresh_rename, names.size), main = true, opens = true, enabled = FileOps.naming == null, icon = Icons.Rounded.DriveFileRenameOutline, iconTint = SkUi.color(SkRole.ICON_CALL)) { onNames(ids) }
            if (soji) SkPill(stringResource(R.string.soji_clean), opens = true, icon = Icons.Rounded.CleaningServices, iconTint = SkUi.color(SkRole.ICON_CALL)) {
                val dir = fresh.groupingBy { it.dir }.eachCount().maxByOrNull { it.value }?.key
                fresh.filter { it.dir == dir }.maxByOrNull { it.taken }?.let { Soji.open(context, it) }
            }
            SkPill(stringResource(R.string.gallery_to_diary), main = names.isEmpty(), opens = true, icon = Icons.Rounded.AddPhotoAlternate, iconTint = SkUi.color(SkRole.ICON_CALL)) {
                // Beside them stand the pictures of the same directory that were decided on before; among every photo, of the directories the new ones lie in.
                Work.scope.launch {
                    val offered = Sources.fresh(fresh.map { it.id }).sortedByDescending { it.taken }
                    if (offered.isEmpty()) return@launch
                    val dirs = fresh.mapTo(HashSet()) { it.dir }
                    fun here(photos: List<Photo>) = (if (everything) photos.filter { it.dir in dirs } else photos).sortedByDescending { it.taken }
                    Nav.beside = Beside(offered, here(held), Sources.fresh(here(ignored).map { it.id }))
                    Nav.offered = offered
                }
            }
        }
    }
}
