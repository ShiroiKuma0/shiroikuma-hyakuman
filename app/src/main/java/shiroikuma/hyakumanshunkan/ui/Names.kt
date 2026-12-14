package shiroikuma.hyakumanshunkan.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Deselect
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diary.NameFix
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkLanguage
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.ToggleRow
import shiroikuma.hyakumanshunkan.sk.noteSp

/**
 * The names the gallery proposes for files ([NameFix]): how they are proposed — kept in the
 * preferences, so that it travels in Export / Import, with the files and the directories that
 * were set aside — and, while the app lives, whether the list of them is open and which of its
 * ticks were changed.
 */
object Names {
    const val BY_NAME = "names_by_name"
    const val BY_TIME = "names_by_time"
    const val FORMS = "names_forms"
    const val SCREENSHOTS = "names_screenshots"
    const val GUESSED = "names_guessed"
    const val KEEP_SUFFIX = "names_keep_suffix"
    const val SUFFIX = "names_suffix"
    const val DIRS_BELOW = "names_dirs_below"
    const val DIRS_NAMES = "names_dirs_names"

    /** The files that are not proposed a name again — directory, "/" and name — and the directories nothing is proposed in, separated by "|". */
    const val FILES = "names_ignored_files"
    const val DIRS = "names_ignored_dirs"

    /** The source whose files that can be renamed are listed in place of its squares — empty for every photo; null while no list is open. */
    var at by mutableStateOf<String?>(null)

    /** The list as it was last reckoned, and where it stands. */
    @Volatile var last: List<NameFix.Proposal> = emptyList()
    var list = LazyListState()

    /** The list holds these files alone — the new pictures, when it was opened for them; null where it holds every file of the source. */
    var only by mutableStateOf<Set<Long>?>(null)

    fun open(source: String, fixes: List<NameFix.Proposal>, only: Set<Long>? = null) {
        flipped = emptySet()
        this.only = only
        last = fixes
        list = LazyListState()
        at = source
    }

    /** The files whose tick is not the one they were first shown with. */
    var flipped by mutableStateOf<Set<Long>>(emptySet())

    /** How the names are proposed is being set. */
    var setting by mutableStateOf(false)

    /** How names are proposed, as it is set. Read while composing, it is read again when it changes. */
    fun rules() = NameFix.Rules(
        byName = AppState.bool(BY_NAME, true), byTime = AppState.bool(BY_TIME, true), forms = AppState.int(FORMS, NameFix.COMMON),
        screenshots = AppState.bool(SCREENSHOTS, true), guessed = AppState.int(GUESSED, NameFix.NEVER),
        keepSuffix = AppState.bool(KEEP_SUFFIX, true), suffix = AppState.int(SUFFIX, NameFix.UNDERSCORE),
        ignoredFiles = AppState.list(FILES, '|').toHashSet(), ignoredDirs = AppState.list(DIRS, '|').toHashSet(),
        dirsBelow = AppState.bool(DIRS_BELOW, false), dirsForNames = AppState.bool(DIRS_NAMES, true),
    )

    private fun item(photo: Photo) = NameFix.Item(photo.id, photo.dir, photo.name, photo.taken, photo.exact)

    /** What [photos] of [source] would be renamed to. The names that are taken are those of the whole diary, or of the whole directory outside it. Never on the main thread. */
    fun propose(photos: List<Photo>, source: String?, rules: NameFix.Rules): List<NameFix.Proposal> {
        if (!rules.byName && !rules.byTime) return emptyList()
        val items = photos.map { item(it) }
        // Beside the diary's own files lie those that are shown with them and are not in it yet.
        return NameFix.propose(items, rules, if (source?.startsWith("s:") == true) items else Library.photos.map { item(it) } + items.filter { it.id < 0 })
    }

    fun ignore(files: Collection<NameFix.Proposal>) {
        AppState.set(FILES, (AppState.list(FILES, '|') + files.map { NameFix.key(it.dir, it.from) }).distinct(), '|')
        flipped = emptySet()
    }

    fun ignoreDirs(dirs: Collection<String>) {
        AppState.set(DIRS, (AppState.list(DIRS, '|') + dirs).distinct(), '|')
        flipped = emptySet()
    }

    fun proposeAgain(dir: String) = AppState.set(DIRS, AppState.list(DIRS, '|') - dir, '|')
    fun proposeFilesAgain() = AppState.remove(FILES)
}

/** The boxed line at the head of the gallery: how many files can be renamed, and the pill that shows them; while files are being renamed, how far that is. */
@Composable
fun NamesBox(count: Int, onShow: () -> Unit) {
    if (count == 0) return
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clip(shape).border(1.25.dp, SkUi.color(SkRole.PILL_FRAME), shape).padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.DriveFileRenameOutline, null, tint = SkUi.color(SkRole.ICON_CONTACT), modifier = Modifier.padding(end = 10.dp).size(22.dp))
        Text(
            stringResource(R.string.names_box, count),
            color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        SkPill(stringResource(R.string.names_show), main = true, opens = true, onClick = onShow)
    }
}

/**
 * The files that can be renamed, in place of the gallery's squares: each with its picture, its
 * name — dim — and the name it would be given, and a tick. At the head, what is done with the
 * ticked ones: they are renamed, or never proposed again; and the directories nothing is to be
 * proposed in are chosen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NamesList(fixes: List<NameFix.Proposal>) {
    val context = LocalContext.current
    val flipped = Names.flipped
    fun ticked(fix: NameFix.Proposal) = fix.ticked != (fix.id in flipped)
    val chosen = fixes.filter { ticked(it) }
    var dirs by remember { mutableStateOf(false) }
    val several = remember(fixes) { fixes.asSequence().map { it.dir }.distinct().take(2).count() > 1 }
    val px = with(LocalDensity.current) { 48.dp.roundToPx() }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 12.dp).padding(bottom = 8.dp)) {
            Text(stringResource(R.string.names_ticked, chosen.size, fixes.size), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(bottom = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val other = SkUi.color(SkRole.ICON_CONTACT)
                // The list is the question: what is ticked is renamed at this touch, and the run can be stopped.
                SkPill(stringResource(R.string.names_rename), main = true, enabled = chosen.isNotEmpty() && FileOps.naming == null, icon = Icons.Rounded.DriveFileRenameOutline, iconTint = SkUi.color(SkRole.ICON_CALL)) {
                    FileOps.rename(context, chosen.map { it.id to it.to }, AppState.int(Names.SUFFIX, NameFix.UNDERSCORE))
                    Names.flipped = emptySet()
                }
                SkPill(stringResource(R.string.names_ignore), enabled = chosen.isNotEmpty(), icon = Icons.Rounded.VisibilityOff, iconTint = SkUi.color(SkRole.ICON_BLOCK)) {
                    Names.ignore(chosen)
                    SkToast.show(SkLanguage.words(context.applicationContext).getString(R.string.names_ignored, chosen.size))
                }
                SkPill(stringResource(R.string.names_not_here), opens = true, icon = Icons.Rounded.FolderOff, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { dirs = true }
                if (chosen.size < fixes.size) SkPill(stringResource(R.string.names_all), icon = Icons.Rounded.SelectAll, iconTint = other) { Names.flipped = fixes.filter { !it.ticked }.mapTo(HashSet()) { it.id } }
                else SkPill(stringResource(R.string.names_none), icon = Icons.Rounded.Deselect, iconTint = other) { Names.flipped = fixes.filter { it.ticked }.mapTo(HashSet()) { it.id } }
                SkPill(stringResource(R.string.names_settings), opens = true, icon = Icons.Rounded.Tune, iconTint = other) { Names.setting = true }
                SkPill(stringResource(R.string.sk_close)) { Names.at = null }
            }
        }
        LazyColumn(Modifier.fillMaxSize(), state = Names.list) {
            items(fixes, key = { it.id }) { fix ->
                val on = ticked(fix)
                Row(
                    Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox) { Names.flipped = if (fix.id in Names.flipped) Names.flipped - fix.id else Names.flipped + fix.id }.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    shiroikuma.hyakumanshunkan.sk.m3.Checkbox(on, null)
                    val photo = anyPhoto(fix.id)
                    if (photo != null) PhotoImage(photo, px, Modifier.padding(start = 10.dp).size(48.dp).clip(RoundedCornerShape(6.dp)).clickable { Nav.viewer = fix.id })
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        FlowRow(verticalArrangement = Arrangement.Center) {
                            Text(fix.from, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.alpha(0.45f))
                            Text(" ⇨ ", color = SkUi.color(SkRole.ACCENT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
                            Text(fix.to, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold)
                        }
                        if (several) Text(fix.dir, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                    }
                }
            }
        }
    }

    if (dirs) {
        // The directories the listed files lie in, with how many of them each holds; one alone is ticked already.
        val found = remember(fixes) { fixes.groupingBy { it.dir }.eachCount().toList().sortedByDescending { it.second } }
        var picked by remember(found) { mutableStateOf(if (found.size == 1) setOf(found[0].first) else emptySet()) }
        SkDialog(
            onDismiss = { dirs = false }, title = stringResource(R.string.names_not_here), icon = Icons.Rounded.FolderOff, iconTint = SkUi.color(SkRole.ICON_BLOCK), wide = true,
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { dirs = false }
                SkPill(stringResource(R.string.sk_ok), main = true, enabled = picked.isNotEmpty()) { dirs = false; Names.ignoreDirs(picked) }
            },
        ) {
            Text(stringResource(R.string.names_not_here_ask), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(bottom = 6.dp))
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                found.forEach { (dir, count) ->
                    val on = dir in picked
                    Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox) { picked = if (it) picked + dir else picked - dir }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(dir, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
                            Text(stringResource(R.string.names_box, count), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                        }
                        shiroikuma.hyakumanshunkan.sk.m3.Checkbox(on, null)
                    }
                }
            }
        }
    }
}

/** How names are proposed: which names, from what, what is left alone, and what was set aside. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NamesSettings() {
    if (!Names.setting) return
    SkDialog(onDismiss = { Names.setting = false }, title = stringResource(R.string.names_settings), icon = Icons.Rounded.DriveFileRenameOutline, iconTint = SkUi.color(SkRole.ICON_CONTACT), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_ok), main = true) { Names.setting = false } }) {
        Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            @Composable
            fun Choice(title: Int, key: String, options: List<Pair<Int, String>>) {
                val now = AppState.int(key, 0)
                Text(stringResource(title), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (value, label) -> SkPill(label, main = now == value) { AppState.set(key, value) } }
                }
            }
            ToggleRow(stringResource(R.string.names_set_by_name), AppState.bool(Names.BY_NAME, true), stringResource(R.string.names_set_by_name_note), level = 0, icon = Icons.Rounded.PhotoCamera) { AppState.set(Names.BY_NAME, it) }
            ToggleRow(stringResource(R.string.names_set_by_time), AppState.bool(Names.BY_TIME, true), stringResource(R.string.names_set_by_time_note), level = 0, icon = Icons.Rounded.Schedule) { AppState.set(Names.BY_TIME, it) }
            Choice(R.string.names_set_forms, Names.FORMS, listOf(
                NameFix.COMMON to stringResource(R.string.names_forms_common), NameFix.CAMERA to stringResource(R.string.names_forms_camera), NameFix.LEAVE to stringResource(R.string.names_forms_leave)))
            Choice(R.string.names_set_guessed, Names.GUESSED, listOf(
                NameFix.NEVER to stringResource(R.string.names_guessed_never), NameFix.UNTICKED to stringResource(R.string.names_guessed_unticked), NameFix.TICKED to stringResource(R.string.names_guessed_ticked)))
            // The three ways of writing the number are what they look like in every language.
            Choice(R.string.names_set_suffix, Names.SUFFIX, listOf(NameFix.UNDERSCORE to "_1", NameFix.DASH to "-1", NameFix.BRACKETS to "(1)"))
            ToggleRow(stringResource(R.string.names_set_keep), AppState.bool(Names.KEEP_SUFFIX, true), level = 0, icon = Icons.Rounded.History) { AppState.set(Names.KEEP_SUFFIX, it) }
            ToggleRow(stringResource(R.string.names_set_screenshots), AppState.bool(Names.SCREENSHOTS, true), level = 0, icon = Icons.Rounded.Screenshot) { AppState.set(Names.SCREENSHOTS, it) }
            ToggleRow(stringResource(R.string.names_set_dirs_names), AppState.bool(Names.DIRS_NAMES, true), level = 0, icon = Icons.Rounded.FolderOff, tint = SkRole.ICON_BLOCK) { AppState.set(Names.DIRS_NAMES, it) }
            ToggleRow(stringResource(R.string.names_set_dirs_below), AppState.bool(Names.DIRS_BELOW, false), level = 0, icon = Icons.Rounded.SubdirectoryArrowRight, tint = SkRole.ICON_BLOCK) { AppState.set(Names.DIRS_BELOW, it) }

            Text(stringResource(R.string.names_set_dirs), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 6.dp))
            val aside = AppState.list(Names.DIRS, '|')
            if (aside.isEmpty()) Text(stringResource(R.string.names_set_dirs_none), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
            aside.forEach { dir ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(dir, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    SkPill(stringResource(R.string.names_again)) { Names.proposeAgain(dir) }
                }
            }
            val files = AppState.list(Names.FILES, '|').size
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.names_set_files, files), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                if (files > 0) SkPill(stringResource(R.string.names_again)) { Names.proposeFilesAgain() }
            }
        }
    }
}

/**
 * The run of new names, as it goes: a ring that fills, with a light going round it and the
 * picture of the file it is at in its middle; the count; and the old name and the new one,
 * one file pushing the last out. At the end the ring is whole, a mark stands in it, and the
 * dialog says what came of it — and shuts by itself where nothing failed.
 */
@Composable
fun NamingDialog() {
    val run = FileOps.naming ?: return
    val close = { FileOps.naming = null }
    val failed = run.finished && run.failed > 0
    if (run.finished && !failed) LaunchedEffect(Unit) { delay(1800); close() }
    SkDialog(
        onDismiss = { if (run.finished) close() }, title = stringResource(R.string.names_progress_title), icon = Icons.Rounded.DriveFileRenameOutline, iconTint = SkUi.color(SkRole.ICON_CALL), warns = failed,
        buttons = {
            if (run.finished) SkPill(stringResource(R.string.sk_ok), main = true, onClick = close)
            else SkPill(stringResource(R.string.sk_cancel), enabled = !run.settling && !FileOps.stopNaming) { FileOps.stopNaming = true }
        },
    ) {
        val part by animateFloatAsState(if (run.total > 0) run.done.toFloat() / run.total else 1f, tween(350), label = "part")
        val round = rememberInfiniteTransition(label = "round")
        val turn by round.animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "turn")
        val breath by round.animateFloat(0.55f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "breath")
        val accent = SkUi.color(SkRole.ACCENT)
        val track = SkUi.color(SkRole.LIST_DIVIDER)
        val px = with(LocalDensity.current) { 112.dp.roundToPx() }
        Column(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val width = 7.dp.toPx()
                    val inset = width * 1.5f
                    val box = Size(size.width - inset * 2, size.height - inset * 2)
                    val at = Offset(inset, inset)
                    drawArc(track, 0f, 360f, false, at, box, style = Stroke(width))
                    drawArc(accent, -90f, 360f * part, false, at, box, style = Stroke(width, cap = StrokeCap.Round))
                    if (!run.finished) {
                        // The light that goes round: a short arc with a glow, so that the ring is alive while a file takes long.
                        drawArc(accent.copy(alpha = 0.28f * breath), turn - 90f, 46f, false, at, box, style = Stroke(width * 2.6f, cap = StrokeCap.Round))
                        drawArc(accent.copy(alpha = breath), turn - 68f, 4f, false, at, box, style = Stroke(width * 1.3f, cap = StrokeCap.Round))
                    }
                }
                AnimatedContent(run.uri, transitionSpec = { (fadeIn(tween(220)) + scaleIn(tween(220), 0.86f)) togetherWith fadeOut(tween(220)) }, label = "picture") { uri ->
                    if (uri.isEmpty()) Icon(Icons.Rounded.DriveFileRenameOutline, null, tint = accent, modifier = Modifier.size(44.dp).alpha(breath))
                    else PhotoImage(uri, run.rotation, px, Modifier.size(112.dp).clip(CircleShape))
                }
                // At the end a mark stands over the last picture, which stays.
                if (run.finished) Icon(if (failed) Icons.Rounded.ErrorOutline else Icons.Rounded.Check, null, tint = SkUi.color(if (failed) SkRole.TEXT_UNSET else SkRole.ICON_CALL),
                    modifier = Modifier.size(64.dp).clip(CircleShape).background(SkUi.color(SkRole.GROUND).copy(alpha = 0.72f)).padding(8.dp))
            }
            Text(
                when {
                    run.finished -> stringResource(R.string.file_renamed, run.renamed) + if (failed) "  " + stringResource(R.string.file_failed, run.failed) else ""
                    run.settling -> stringResource(R.string.names_finishing)
                    FileOps.stopNaming -> stringResource(R.string.names_stopping)
                    else -> stringResource(R.string.names_running, run.done, run.total)
                },
                color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
            )
            // What the wait is for: the system's index, which answers file by file.
            if (!run.finished) Text(stringResource(R.string.names_system), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            // One file's names push the last one's out, upwards.
            AnimatedContent(if (run.finished) "" to "" else run.from to run.to, transitionSpec = { (slideInVertically(tween(200)) { it } + fadeIn(tween(200))) togetherWith (slideOutVertically(tween(200)) { -it } + fadeOut(tween(200))) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp).padding(top = 6.dp), contentAlignment = Alignment.Center, label = "names") { (from, to) ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (from.isNotEmpty()) {
                        Text(from, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = noteSp(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.alpha(0.45f))
                        Text("⇨ $to", color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
