package shiroikuma.hyakumanshunkan.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import java.io.File
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.index.Indexer
import shiroikuma.hyakumanshunkan.sk.SkLanguage
import shiroikuma.hyakumanshunkan.sk.SkToast

/**
 * The hand-over to 白い熊 写真掃除, the app that puts shots of the same scene into bundles and
 * puts the weaker ones away: a directory is given to it by its path, and it opens at that
 * directory's bundles — or at the bundle of one photo. Nothing comes back; what is gone when
 * this app is in front again is found by reading anew.
 */
object Soji {
    private const val APP = "shiroikuma.shashinsoji"
    private const val ACTION = "shiroikuma.shashinsoji.action.OPEN_DIRECTORY"

    private const val MOVED = "shiroikuma.shashinsoji.action.MOVED"

    /**
     * Tells 白い熊 写真掃除 that files it may know were moved or renamed, so that what it knows of
     * them — what was measured, what was gone through — follows them: "from" and "to", two lists
     * of paths of the same length. Nothing comes back; without 写真掃除 nobody hears it.
     */
    fun moved(context: Context, steps: List<FileOps.Step>) {
        if (steps.isEmpty() || !installed(context)) return
        steps.chunked(500).forEach { some ->
            val intent = Intent(MOVED).setPackage(APP)
                .putExtra("from", some.map { it.from }.toTypedArray())
                .putExtra("to", some.map { it.to }.toTypedArray())
            runCatching { context.sendBroadcast(intent) }.onFailure { Diag.work(context, "move notice to 写真掃除 failed: $it") }
        }
    }

    /** A directory was handed over, and this app has not been in front since. */
    @Volatile private var sent = false

    fun installed(context: Context): Boolean = runCatching { context.packageManager.getPackageInfo(APP, 0); true }.getOrDefault(false)

    /** Whether a source of the gallery is one directory, which can be handed over. */
    fun offered(source: String?): Boolean = source != null && (source.startsWith("s:") || source.startsWith("d:"))

    /** The directory of a source as a path, and whether what lies below it belongs to it. */
    private fun place(source: String): Pair<String?, Boolean> =
        if (source.startsWith("s:")) FileOps.treePath(Uri.parse(source.drop(2))) to Sources.deep(source.drop(2))
        else File(Environment.getExternalStorageDirectory(), source.drop(2)).path to Sources.deepAlbum(source.drop(2))

    /** Hands the directory of [source] over. */
    fun open(context: Context, source: String) {
        val (path, deep) = place(source)
        start(context, path, deep, null)
    }

    /** Hands the directory of [photo] over, to be opened at the bundle the photo is in. */
    fun open(context: Context, photo: Photo) {
        val app = context.applicationContext
        Work.scope.launch {
            val file = FileOps.path(app, photo)
            start(context, file?.let { File(it).parent }, false, file)
        }
    }

    private fun start(context: Context, path: String?, deep: Boolean, photo: String?) {
        val words = SkLanguage.words(context.applicationContext)
        if (path == null || !File(path).isDirectory) { SkToast.show(words.getString(R.string.soji_no_dir), long = true); return }
        val intent = Intent(ACTION).setComponent(ComponentName(APP, "$APP.MainActivity")).putExtra("path", path).putExtra("deep", deep)
        if (photo != null) intent.putExtra("photo", photo)
        Nav.keepPages = true
        sent = true
        if (runCatching { context.startActivity(intent) }.isFailure) { sent = false; SkToast.show(words.getString(R.string.soji_failed), long = true) }
    }

    /**
     * This app is in front again. After a hand-over, what was put away is no longer shown: the
     * directories outside the diary are read anew, and the diary's photos whose files are gone
     * leave the diary, as at a start.
     */
    fun back(context: Context) {
        if (!sent) return
        sent = false
        val app = context.applicationContext
        Sources.againAll()
        Work.scope.launch {
            runCatching {
                if (Indexer.allowed(app)) {
                    val all = Indexer.camera(app)
                    Library.readdress(app, all)
                    Indexer.dropVanished(app, all)
                }
                // A photo known by its path or by the picker's address: gone where its directory is still there and its file is not.
                if (FileOps.allowed()) {
                    val gone = Library.photos.filter { !it.uri.startsWith("content://media/") }.filter { photo ->
                        val file = FileOps.path(app, photo)?.let { File(it) } ?: return@filter false
                        file.parentFile?.isDirectory == true && !file.exists()
                    }.map { it.id }
                    if (gone.isNotEmpty()) { Library.remove(app, gone); Diag.index(app, "after the hand-over: ${gone.size} photos whose files are gone taken out of the diary") }
                }
            }
        }
    }
}
