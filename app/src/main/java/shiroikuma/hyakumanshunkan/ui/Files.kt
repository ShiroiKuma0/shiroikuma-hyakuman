package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.index.Indexer
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkLanguage
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp

/**
 * What is done with the files themselves, at 白い熊's command and never otherwise: deleting,
 * renaming, moving and copying — of the diary's photos and of pictures outside it alike. The
 * files are reached by their paths, which needs the permission to manage all files. A photo of
 * the diary that is renamed or moved stays the same photo: the index is told where it lies now.
 */
object FileOps {
    const val DELETE = 1
    const val RENAME = 2
    const val MOVE = 3
    const val COPY = 4

    /** What is about to be done, and with which pictures; null while nothing is asked. */
    class Ask(val kind: Int, val ids: List<Long>)
    var ask by mutableStateOf<Ask?>(null)

    /** The permission to manage all files is missing, and is being explained. */
    var need by mutableStateOf(false)

    fun allowed(): Boolean = Build.VERSION.SDK_INT < 30 || Environment.isExternalStorageManager()

    fun start(kind: Int, ids: Collection<Long>) {
        if (ids.isEmpty()) return
        if (allowed()) ask = Ask(kind, ids.toList()) else need = true
    }

    /** A path below the shared storage from what the system's picker calls a document: "primary:DCIM/Camera". */
    private fun fromDocument(id: String): String? {
        if (':' !in id) return null
        val volume = id.substringBefore(':')
        val base = if (volume.equals("primary", ignoreCase = true)) Environment.getExternalStorageDirectory().path else "/storage/$volume"
        return (base + "/" + id.substringAfter(':')).trimEnd('/')
    }

    /** Where a picture's file lies, or null where that cannot be told. */
    fun path(context: Context, photo: Photo): String? = runCatching {
        val uri = Uri.parse(photo.uri)
        when {
            uri.scheme == "file" -> uri.path
            DocumentsContract.isDocumentUri(context, uri) -> fromDocument(DocumentsContract.getDocumentId(uri))
            else -> context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
        }
    }.getOrNull()

    /** The directory the system's picker gave, as a path. */
    fun treePath(tree: Uri): String? = runCatching { fromDocument(DocumentsContract.getTreeDocumentId(tree)) }.getOrNull()

    /** Tells the system's index about a file — new, changed or gone — and gives the address the index has for it, if it has one. */
    private suspend fun scanned(context: Context, path: String): Uri? = withTimeoutOrNull(4000) {
        suspendCancellableCoroutine { waiting -> MediaScannerConnection.scanFile(context, arrayOf(path), null) { _, uri -> if (waiting.isActive) waiting.resume(uri) } }
    }

    /**
     * The system's index forgets a deleted file before the gallery asks it again — at once, not
     * when its scanner gets round to it — or the gallery would show the file as still there.
     */
    private suspend fun forget(context: Context, photo: Photo, file: File) {
        runCatching {
            val uri = Uri.parse(photo.uri)
            if (uri.scheme == "content" && uri.authority == MediaStore.AUTHORITY) context.contentResolver.delete(uri, null, null)
            else context.contentResolver.delete(MediaStore.Files.getContentUri("external"), MediaStore.MediaColumns.DATA + "=?", arrayOf(file.path))
        }
        scanned(context, file.path)
    }

    /** A file of this name where none is yet: "name (2).jpg" where "name.jpg" is taken. */
    private fun free(wanted: File): File {
        if (!wanted.exists()) return wanted
        val stem = wanted.nameWithoutExtension
        val end = wanted.extension.let { if (it.isEmpty()) "" else ".$it" }
        var n = 2
        while (true) { File(wanted.parentFile, "$stem ($n)$end").let { if (!it.exists()) return it }; n++ }
    }

    private fun copy(from: File, to: File): Boolean = runCatching {
        from.inputStream().use { input -> to.outputStream().use { input.copyTo(it, 1 shl 16) } }
        to.setLastModified(from.lastModified())
        to.length() == from.length()
    }.getOrElse { runCatching { to.delete() }; false }

    /** One file that was moved or renamed: where it lay, where it lies, and its size and time of change there — by which it is known again. */
    class Step(val from: String, val to: String, val bytes: Long, val modified: Long)

    /**
     * The system's index is told — and the gallery waits until it knows — that a file lies
     * elsewhere now; a photo of the diary ([photo] with a number above zero) is given its new
     * place in [moved]. Gives whether it was a picture outside the diary.
     */
    private suspend fun settle(app: Context, photo: Photo?, from: File, to: File, moved: MutableList<Library.Moved>): Boolean {
        scanned(app, from.path)
        val known = scanned(app, to.path)
        Fresh.moved(Library.file(Indexer.relativeDir(from.path), from.name))
        if (photo == null || photo.id < 0) return true
        // Outside the camera's directories the system's address would be taken for a photo that vanished: there the file's own path is the address.
        val address = if (known != null && "/DCIM/" in to.path) known else Uri.fromFile(to)
        moved += Library.Moved(photo.id, address.toString(), Indexer.relativeDir(to.path), to.name)
        return false
    }

    /**
     * Does [kind] with the pictures [ids]: [name] is the new name of the one that is renamed,
     * [target] the directory the others are moved or copied to. Off the main thread; says at the
     * end how many it was done with, and for how many it could not be done. A move to a fast
     * target is called by its [label], and is remembered so that it can be undone.
     */
    fun run(context: Context, kind: Int, ids: List<Long>, name: String = "", target: String = "", label: String? = null) {
        val app = context.applicationContext
        Work.scope.launch {
            var done = 0
            var failed = 0
            val gone = ArrayList<Long>()
            val moved = ArrayList<Library.Moved>()
            val steps = ArrayList<Step>()
            var outside = false
            // The index is told where a photo of the diary lies now; a picture outside the diary is found again when its directory is read.
            suspend fun settled(photo: Photo, from: File, to: File) {
                steps += Step(from.path, to.path, to.length(), to.lastModified())
                if (settle(app, photo, from, to, moved)) outside = true
            }
            val erased = ArrayList<String>()
            ids.forEach { id ->
                val photo = anyPhoto(id)
                val where = photo?.let { path(app, it) }?.let { File(it) }
                // A file that is already gone is deleted: the system's index and the diary are only told so.
                if (kind == DELETE && photo != null && where != null && !where.exists()) {
                    forget(app, photo, where); erased += Library.file(photo.dir, photo.name)
                    if (id > 0) gone += id else outside = true
                    done++; return@forEach
                }
                val from = where?.takeIf { it.isFile }
                if (photo == null || from == null) { failed++; return@forEach }
                val ok = runCatching {
                    when (kind) {
                        DELETE -> from.delete().also { if (it) { forget(app, photo, from); erased += Library.file(photo.dir, photo.name); if (id > 0) gone += id else outside = true } }
                        RENAME -> {
                            // The ending stays the file's own unless one was written.
                            val wanted = name.trim().replace('/', '_').let { if ('.' in it || from.extension.isEmpty()) it else it + "." + from.extension }
                            val to = File(from.parentFile, wanted)
                            if (wanted.isEmpty() || to.exists()) false else from.renameTo(to).also { if (it) settled(photo, from, to) }
                        }
                        MOVE -> {
                            if (from.parentFile?.path == target) true
                            else { val to = free(File(target, from.name)); (from.renameTo(to) || (copy(from, to) && from.delete())).also { if (it) settled(photo, from, to) } }
                        }
                        else -> { val to = free(File(target, from.name)); copy(from, to).also { if (it) scanned(app, to.path) } }
                    }
                }.getOrDefault(false)
                if (ok) done++ else failed++
            }
            if (erased.isNotEmpty()) Fresh.forget(erased)
            if (gone.isNotEmpty()) Library.remove(app, gone)
            if (moved.isNotEmpty()) Library.relocate(app, moved)
            if (steps.isNotEmpty()) Soji.moved(app, steps)
            if (label != null && steps.isNotEmpty()) Targets.remember(label, steps)
            // What the viewer goes through no longer holds what is gone, or lies elsewhere under another number.
            if (kind != COPY) Gallery.photos = Gallery.photos.filter { it.id !in ids || (it.id > 0 && kind != DELETE) }
            if (outside || kind == COPY) Sources.againAll()
            withContext(Dispatchers.Main) {
                if (kind == DELETE || kind == MOVE) DeskState.loose.removeAll { it.photo.id in ids && (it.photo.id < 0 || kind == DELETE) }
                Gallery.picked = emptySet()
            }
            val words = SkLanguage.words(app)
            val said = if (label != null) words.getString(R.string.target_moved, label, done)
                else words.getString(when (kind) { DELETE -> R.string.file_deleted; RENAME -> R.string.file_renamed; MOVE -> R.string.file_moved; else -> R.string.file_copied }, done)
            SkToast.show(if (failed > 0) said + "  " + words.getString(R.string.file_failed, failed) else said, long = failed > 0 || label != null)
        }
    }

    /**
     * Undoes the last move to a fast target: every file goes back where it lay — but only one
     * that is still where it was put, as it was then (size and time of change), and only where
     * nothing has taken its old place since. What cannot go back is left and counted.
     */
    fun undo(context: Context) {
        val last = Targets.last() ?: return
        if (!allowed()) { need = true; return }
        Targets.forgetLast()
        val app = context.applicationContext
        Work.scope.launch {
            var done = 0
            var left = 0
            var outside = false
            val moved = ArrayList<Library.Moved>()
            val steps = ArrayList<Step>()
            val byFile = Library.photos.associateBy { Library.file(it.dir, it.name) }
            last.steps.forEach { step ->
                val at = File(step.to)
                val back = File(step.from)
                val ok = at.isFile && at.length() == step.bytes && at.lastModified() == step.modified && !back.exists() && back.parentFile?.isDirectory == true &&
                    runCatching { at.renameTo(back) || (copy(at, back) && at.delete()) }.getOrDefault(false)
                if (!ok) { left++; return@forEach }
                done++
                steps += Step(at.path, back.path, back.length(), back.lastModified())
                if (settle(app, byFile[Library.file(Indexer.relativeDir(at.path), at.name)], at, back, moved)) outside = true
            }
            if (moved.isNotEmpty()) Library.relocate(app, moved)
            if (steps.isNotEmpty()) Soji.moved(app, steps)
            if (outside) Sources.againAll()
            val words = SkLanguage.words(app)
            val said = words.getString(R.string.undo_done, done)
            SkToast.show(if (left > 0) said + "  " + words.getString(R.string.undo_left, left) else said, long = left > 0)
        }
    }

    /**
     * How far a run of new names is: [done] files of [total] are where they belong; the one it
     * is at, by its old and its new name and the address of its picture. [settling] while the
     * diary's index is written, [finished] when all is done — then with how many it [failed].
     */
    class Naming(val done: Int, val total: Int, val from: String = "", val to: String = "", val uri: String = "", val rotation: Int = 0,
        val settling: Boolean = false, val finished: Boolean = false, val renamed: Int = 0, val failed: Int = 0)

    /** Null while no run is on and none is being looked at. */
    var naming by mutableStateOf<Naming?>(null)

    /** The run of new names is to end after the file it is at; what was renamed stays renamed. */
    @Volatile var stopNaming = false

    /**
     * Tells the system's index that [gone] are there no longer and that [there] are, and waits
     * until it knows all of [there] — [each] hears of every one as it is known — or until it
     * takes too long. Gives the addresses it has for them, by their paths.
     */
    private suspend fun scannedAll(context: Context, gone: List<String>, there: List<String>, each: (String) -> Unit): Map<String, Uri> {
        val found = java.util.concurrent.ConcurrentHashMap<String, Uri>()
        if (gone.isNotEmpty()) MediaScannerConnection.scanFile(context, gone.toTypedArray(), null, null)
        if (there.isEmpty()) return found
        val left = java.util.concurrent.atomic.AtomicInteger(there.size)
        // What the index says after the wait is over is heard by no one: a late word must not be taken for the state of the run.
        val waited = java.util.concurrent.atomic.AtomicBoolean(true)
        withTimeoutOrNull(10_000L + 400L * there.size) {
            suspendCancellableCoroutine { waiting ->
                MediaScannerConnection.scanFile(context, there.toTypedArray(), null) { path, uri ->
                    if (!waited.get()) return@scanFile
                    if (path != null && uri != null) found[path] = uri
                    if (path != null) each(path)
                    if (left.decrementAndGet() == 0 && waiting.isActive) waiting.resume(Unit)
                }
            }
        }
        waited.set(false)
        return found
    }

    /**
     * Gives many files new names at once — each picture of [names] the name beside it, in its
     * own directory. A name that is taken by then is given a number, as [style] writes it. Off
     * the main thread, some dozens of files at a time; [naming] says how far it is, file by
     * file, and what came of it at the end. [stopNaming] ends it early.
     */
    fun rename(context: Context, names: List<Pair<Long, String>>, style: Int) {
        if (names.isEmpty() || naming != null) return
        if (!allowed()) { need = true; return }
        val app = context.applicationContext
        val total = names.size
        stopNaming = false
        naming = Naming(0, total)
        Work.scope.launch {
            var done = 0
            var failed = 0
            var outside = false
            val moved = ArrayList<Library.Moved>()
            val steps = ArrayList<Step>()
            // The last file that was shown stays in the ring while the rest is settled.
            var last = Naming(0, total)
            try {
                for (chunk in names.chunked(40)) {
                    if (stopNaming) break
                    val renamed = ArrayList<Triple<Photo, File, File>>()
                    for ((id, wanted) in chunk) {
                        if (stopNaming) break
                        val photo = anyPhoto(id)
                        val from = photo?.let { path(app, it) }?.let { File(it) }?.takeIf { it.isFile }
                        val clean = wanted.trim().replace('/', '_')
                        if (photo == null || from == null || clean.isEmpty()) { failed++; continue }
                        val ok = runCatching {
                            val to = File(from.parentFile, shiroikuma.hyakumanshunkan.diary.NameFix.free(clean, style) { File(from.parentFile, it).exists() })
                            from.renameTo(to).also { if (it) { renamed += Triple(photo, from, to); steps += Step(from.path, to.path, to.length(), to.lastModified()) } }
                        }.getOrDefault(false)
                        if (!ok) failed++
                    }
                    // A file is done when the system's index knows its new name.
                    val before = done + failed
                    val byPath = renamed.associateBy { it.third.path }
                    val told = java.util.concurrent.atomic.AtomicInteger(0)
                    val known = scannedAll(app, renamed.map { it.second.path }, renamed.map { it.third.path }) { path ->
                        byPath[path]?.let { (photo, from, to) ->
                            Naming(before + told.incrementAndGet(), total, from.name, to.name, Uri.fromFile(to).toString(), photo.rotation).let { last = it; naming = it }
                        }
                    }
                    renamed.forEach { (photo, _, to) ->
                        if (photo.id < 0) { outside = true; return@forEach }
                        // Outside the camera's directories the system's address would be taken for a photo that vanished: there the file's own path is the address.
                        val address = known[to.path]?.takeIf { "/DCIM/" in to.path } ?: Uri.fromFile(to)
                        moved += Library.Moved(photo.id, address.toString(), Indexer.relativeDir(to.path), to.name)
                    }
                    done += renamed.size
                    naming = Naming(done + failed, total, last.from, last.to, last.uri, last.rotation)
                }
                naming = Naming(done + failed, total, last.from, last.to, last.uri, last.rotation, settling = true)
            } finally {
                if (moved.isNotEmpty()) runCatching { Library.relocate(app, moved) }
                if (steps.isNotEmpty()) Soji.moved(app, steps)
                if (outside) Sources.againAll()
                naming = Naming(total, total, last.from, last.to, last.uri, last.rotation, finished = true, renamed = done, failed = failed)
            }
        }
    }

    /** Hands pictures to another app. A photo that is known by its path is first given the address the system's index has for it. */
    fun share(context: Context, photos: List<Photo>) {
        if (photos.isEmpty()) return
        val app = context.applicationContext
        Nav.keepPages = true
        Work.scope.launch {
            val uris = ArrayList<Uri>()
            photos.forEach { photo -> Uri.parse(photo.uri).let { uri -> if (uri.scheme == "file") uri.path?.let { scanned(app, it) }?.let { uris += it } else uris += uri } }
            val type = if (photos.all { it.video }) "video/*" else if (photos.none { it.video }) "image/*" else "*/*"
            val send = (if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0]) else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris))
                .setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val shown = uris.isNotEmpty() && withContext(Dispatchers.Main) { runCatching { context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess }
            if (!shown) SkToast.show(SkLanguage.words(app).getString(R.string.sk_diag_no_share), long = true)
        }
    }
}

/** The dialogs of [FileOps], drawn over every screen: the permission, the warning before files are deleted, the new name, and the system's picker for where to. */
@Composable
fun FileDialogs() {
    val context = LocalContext.current
    val ask = FileOps.ask
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val asked = FileOps.ask
        FileOps.ask = null
        if (tree == null || asked == null) return@rememberLauncherForActivityResult
        val target = FileOps.treePath(tree)
        if (target == null || !File(target).isDirectory) SkToast.show(context.getString(R.string.file_no_target), long = true) else FileOps.run(context, asked.kind, asked.ids, target = target)
    }
    // Where to is asked by the system's own picker.
    LaunchedEffect(ask) { if (ask != null && (ask.kind == FileOps.MOVE || ask.kind == FileOps.COPY)) { Nav.keepPages = true; if (runCatching { picker.launch(null) }.isFailure) FileOps.ask = null } }

    NamingDialog()
    TargetDialogs()

    if (FileOps.need) SkDialog(
        onDismiss = { FileOps.need = false }, title = stringResource(R.string.file_access), icon = Icons.Rounded.FolderOpen, iconTint = SkUi.color(SkRole.ICON_SHARE),
        buttons = {
            SkPill(stringResource(R.string.sk_cancel)) { FileOps.need = false }
            SkPill(stringResource(R.string.file_access_open), main = true, opens = true) {
                FileOps.need = false
                Nav.keepPages = true
                val own = Uri.parse("package:" + context.packageName)
                if (Build.VERSION.SDK_INT >= 30 && runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, own)) }.isFailure)
                    runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
            }
        },
    ) { Text(stringResource(R.string.file_access_note), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }

    if (ask != null && ask.kind == FileOps.DELETE) SkDialog(
        onDismiss = { FileOps.ask = null }, title = stringResource(R.string.menu_delete), icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE), warns = true,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel)) { FileOps.ask = null }
            SkPill(stringResource(R.string.sk_diag_purge_confirm), main = true, destructive = true) { FileOps.ask = null; FileOps.run(context, FileOps.DELETE, ask.ids) }
        },
    ) {
        val one = ask.ids.singleOrNull()?.let { anyPhoto(it) }
        Text(if (one != null) stringResource(R.string.delete_ask, one.name) else stringResource(R.string.file_delete_ask, ask.ids.size), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
        if (one != null) Text(one.dir, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
    }

    if (ask != null && ask.kind == FileOps.RENAME) {
        val photo = ask.ids.firstOrNull()?.let { anyPhoto(it) }
        if (photo == null) FileOps.ask = null
        else {
            var name by remember(photo.id) { mutableStateOf(photo.name.substringBeforeLast('.', photo.name)) }
            SkDialog(
                onDismiss = { FileOps.ask = null }, title = stringResource(R.string.file_rename), icon = Icons.Rounded.Edit, iconTint = SkUi.color(SkRole.ICON_CONTACT),
                buttons = {
                    SkPill(stringResource(R.string.sk_cancel)) { FileOps.ask = null }
                    SkPill(stringResource(R.string.sk_ok), main = true) { FileOps.ask = null; if (name.isNotBlank()) FileOps.run(context, FileOps.RENAME, listOf(photo.id), name = name) }
                },
            ) {
                Text(photo.name, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                SkTextField(name, { name = it }, Modifier.padding(top = 8.dp), singleLine = true, hint = stringResource(R.string.book_name_hint))
                Text(stringResource(R.string.file_rename_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}
