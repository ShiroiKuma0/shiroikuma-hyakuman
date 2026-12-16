package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkLanguage
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp

/**
 * The fast targets of a move: directories 白い熊 gives a label, each with a pill that moves the
 * marked pictures there at one touch — the camera's photos to the directory of their year, say.
 * The last such move is remembered, in the preferences, until it is undone or the next one is
 * made, so that it can be undone even after the app was closed.
 */
object Targets {
    /** The targets, in the order of their pills: a JSON array of {path, label}. */
    const val KEY = "move_targets"

    /** The last move to a target: {label, steps: [{from, to, bytes, modified}]}. */
    const val LAST = "last_move"

    class Target(val path: String, val label: String) {
        /** What its pill says: the label, or else the directory's own name. */
        val shown: String get() = label.ifBlank { path.trimEnd('/').substringAfterLast('/').ifEmpty { path } }
        val there: Boolean get() = File(path).isDirectory
    }

    class Last(val label: String, val steps: List<FileOps.Step>)

    /** A target being given its label: [index] is its place, or -1 for a new one. */
    class Edit(val index: Int, val path: String, val label: String)
    var editing by mutableStateOf<Edit?>(null)

    /** The system's picker is asked for a directory: for a new target (-1), or for the one at this place. */
    var picking by mutableStateOf<Int?>(null)

    /** The list of targets is being set. */
    var managing by mutableStateOf(false)

    fun list(): List<Target> = runCatching {
        val a = JSONArray(AppState.string(KEY, "[]"))
        (0 until a.length()).map { a.getJSONObject(it).let { o -> Target(o.getString("path"), o.optString("label")) } }
    }.getOrDefault(emptyList())

    private fun save(targets: List<Target>) =
        AppState.set(KEY, JSONArray().apply { targets.forEach { put(JSONObject().put("path", it.path).put("label", it.label)) } }.toString())

    fun put(index: Int, path: String, label: String) {
        val all = list().toMutableList()
        val one = Target(path, label.trim())
        if (index in all.indices) all[index] = one else all += one
        save(all)
    }

    fun remove(index: Int) = save(list().filterIndexed { i, _ -> i != index })

    /** The target at [index] changes places with its neighbour [by] places on. */
    fun shift(index: Int, by: Int) {
        val all = list().toMutableList()
        val other = index + by
        if (index !in all.indices || other !in all.indices) return
        all[index] = all[other].also { all[other] = all[index] }
        save(all)
    }

    /** Moves the pictures [ids] to [target], at once. */
    fun move(context: Context, target: Target, ids: Collection<Long>) {
        if (ids.isEmpty()) return
        if (!target.there) { SkToast.show(SkLanguage.words(context.applicationContext).getString(R.string.target_missing, target.shown, target.path), long = true); return }
        if (!FileOps.allowed()) { FileOps.need = true; return }
        FileOps.run(context, FileOps.MOVE, ids.toList(), target = target.path, label = target.shown)
    }

    fun remember(label: String, steps: List<FileOps.Step>) = AppState.set(LAST, JSONObject().put("label", label).put("steps", JSONArray().apply {
        steps.forEach { put(JSONObject().put("from", it.from).put("to", it.to).put("bytes", it.bytes).put("modified", it.modified)) }
    }).toString())

    fun last(): Last? = AppState.string(LAST).takeIf { it.isNotEmpty() }?.let { text ->
        runCatching {
            val o = JSONObject(text)
            val a = o.getJSONArray("steps")
            Last(o.getString("label"), (0 until a.length()).map { a.getJSONObject(it).let { s -> FileOps.Step(s.getString("from"), s.getString("to"), s.getLong("bytes"), s.getLong("modified")) } })
        }.getOrNull()
    }

    fun forgetLast() = AppState.remove(LAST)
}

/** The pills of the fast targets, for the pictures [ids]; [close] closes what they stand in. */
@Composable
fun TargetPills(ids: () -> Collection<Long>, close: () -> Unit = {}) {
    val context = LocalContext.current
    AppState.string(Targets.KEY)
    Targets.list().forEach { target ->
        SkPill(target.shown, enabled = target.there, icon = Icons.AutoMirrored.Rounded.DriveFileMove, iconTint = SkUi.color(SkRole.ICON_SHARE)) { val now = ids(); close(); Targets.move(context, target, now) }
    }
}

/** The pill that adds a fast target. */
@Composable
fun AddTargetPill() = SkPill(stringResource(R.string.target_add), opens = true, icon = Icons.Rounded.CreateNewFolder, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { Targets.picking = -1 }

/** At the head of the gallery while the last move to a target can be undone. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UndoMoveBox() {
    AppState.string(Targets.LAST)
    val last = Targets.last() ?: return
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().background(SkUi.color(SkRole.BAR_TOP_GROUND)).padding(horizontal = 12.dp).padding(bottom = 8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkPill(stringResource(R.string.undo_move, last.label, last.steps.size), icon = Icons.AutoMirrored.Rounded.Undo, iconTint = SkUi.color(SkRole.ICON_CONTACT)) { FileOps.undo(context) }
            SkPill(stringResource(R.string.undo_keep)) { Targets.forgetLast() }
        }
    }
}

/** The dialogs of the fast targets, drawn over every screen: the picker, the label, the list. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetDialogs() {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val at = Targets.picking
        Targets.picking = null
        if (tree == null || at == null) return@rememberLauncherForActivityResult
        val path = FileOps.treePath(tree)
        if (path == null || !File(path).isDirectory) { SkToast.show(context.getString(R.string.file_no_target), long = true); return@rememberLauncherForActivityResult }
        val label = Targets.list().getOrNull(at)?.label ?: ""
        Targets.editing = Targets.Edit(at, path, label)
    }
    val picking = Targets.picking
    androidx.compose.runtime.LaunchedEffect(picking) { if (picking != null) { Nav.keepPages = true; if (runCatching { picker.launch(null) }.isFailure) Targets.picking = null } }

    Targets.editing?.let { edit ->
        var label by remember(edit) { mutableStateOf(edit.label) }
        SkDialog(onDismiss = { Targets.editing = null }, title = stringResource(R.string.target_title), icon = Icons.AutoMirrored.Rounded.DriveFileMove, iconTint = SkUi.color(SkRole.ICON_SHARE),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { Targets.editing = null }
                SkPill(stringResource(R.string.sk_ok), main = true) { Targets.editing = null; Targets.put(edit.index, edit.path, label) }
            }) {
            Text(edit.path, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            SkTextField(label, { label = it }, Modifier.padding(top = 8.dp), singleLine = true, hint = Targets.Target(edit.path, "").shown)
            Text(stringResource(R.string.target_label_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp))
        }
    }

    if (Targets.managing) SkDialog(onDismiss = { Targets.managing = false }, title = stringResource(R.string.targets_title), icon = Icons.AutoMirrored.Rounded.DriveFileMove, iconTint = SkUi.color(SkRole.ICON_SHARE), wide = true,
        buttons = { SkPill(stringResource(R.string.sk_ok), main = true) { Targets.managing = false } }) {
        AppState.string(Targets.KEY)
        val all = Targets.list()
        Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (all.isEmpty()) Text(stringResource(R.string.targets_none), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
            all.forEachIndexed { i, target ->
                Text(target.shown, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Text(target.path + if (target.there) "" else "  ·  " + stringResource(R.string.target_gone), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                    val other = SkUi.color(SkRole.ICON_CONTACT)
                    SkPill(stringResource(R.string.target_relabel), opens = true, icon = Icons.Rounded.Edit, iconTint = other) { Targets.editing = Targets.Edit(i, target.path, target.label) }
                    SkPill(stringResource(R.string.target_redir), opens = true, icon = Icons.Rounded.FolderOpen, iconTint = SkUi.color(SkRole.ICON_SHARE)) { Targets.picking = i }
                    if (i > 0) SkPill(stringResource(R.string.target_up), icon = Icons.Rounded.ArrowUpward, iconTint = other) { Targets.shift(i, -1) }
                    if (i < all.size - 1) SkPill(stringResource(R.string.target_down), icon = Icons.Rounded.ArrowDownward, iconTint = other) { Targets.shift(i, 1) }
                    SkPill(stringResource(R.string.target_remove), destructive = true, icon = Icons.Rounded.RemoveCircleOutline, iconTint = SkUi.color(SkRole.ICON_DELETE)) { Targets.remove(i) }
                }
            }
            FlowRow(Modifier.padding(top = 10.dp)) { AddTargetPill() }
        }
    }
}
