package shiroikuma.hyakuman.ui

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import shiroikuma.hyakuman.data.Candidate
import shiroikuma.hyakuman.data.Library
import shiroikuma.hyakuman.data.Photo
import shiroikuma.hyakuman.index.Indexer

/**
 * The directories that are looked at in the gallery and on the desk without being in the diary:
 * picked by hand, kept in the preferences by the address the system's picker gave, and read where
 * they lie whenever they are opened — once per start of the app. Their pictures are no photos of
 * the diary: they have numbers below zero, which mean nothing after the app was closed.
 */
object Sources {
    /** The directories, by their addresses, separated by "|". */
    const val KEY = "gallery_dirs"

    /** Those of them that are read without the directories below them. */
    const val SHALLOW = "gallery_dirs_shallow"

    /** The diary's own directories whose albums hold what lies below them too. */
    const val DEEP_ALBUMS = "gallery_albums_deep"

    private val read = ConcurrentHashMap<String, List<Photo>>()
    private val byId = ConcurrentHashMap<Long, Photo>()
    private val candidates = ConcurrentHashMap<Long, Candidate>()
    private val counter = AtomicLong(0)

    /** Counts on whenever a directory is to be read anew. */
    var revision by mutableStateOf(0)

    fun trees(): List<String> = AppState.list(KEY, '|')
    fun add(tree: String) {
        if (tree in trees()) return
        // The pills as they stand are read before the list grows: until they are first set, they are the list.
        val pills = pills()
        AppState.set(KEY, trees() + tree, '|')
        setPills(pills + "s:$tree")
    }

    /** The sources that have a pill at the head of the gallery, in the pills' order: "s:" and an address, or "d:" and a directory of the diary. */
    const val PILLS = "gallery_pills"
    const val PILLS_SET = "gallery_pills_set"

    /** Until the pills are first changed, every directory outside the diary has one. */
    fun pills(): List<String> = if (AppState.bool(PILLS_SET, false)) AppState.list(PILLS, '|') else trees().map { "s:$it" }
    fun setPills(pills: List<String>) {
        AppState.set(PILLS, pills.distinct(), '|')
        AppState.set(PILLS_SET, true)
    }
    fun setPill(source: String, on: Boolean) = setPills(if (on) pills() + source else pills() - source)

    /** The name a source was given by hand; empty where it goes by its directory's. */
    fun given(source: String): String = AppState.string("gallery_name_$source")
    fun give(source: String, name: String) = if (name.isBlank()) AppState.remove("gallery_name_$source") else AppState.set("gallery_name_$source", name.trim())

    /** What a source is called: the name it was given, otherwise the last part of its directory. */
    fun called(source: String): String = given(source).ifEmpty {
        if (source.startsWith("s:")) name(source.drop(2)) else source.drop(2).trimEnd('/').substringAfterLast('/').ifEmpty { source.drop(2) }
    }

    /** The directory is no longer in the list; nothing in it is touched. */
    fun drop(tree: String) {
        setPills(pills() - "s:$tree")
        AppState.remove("gallery_name_s:$tree")
        AppState.set(KEY, trees() - tree, '|')
        AppState.set(SHALLOW, AppState.list(SHALLOW, '|') - tree, '|')
        read.remove(tree)
        revision++
    }

    fun deep(tree: String): Boolean = tree !in AppState.list(SHALLOW, '|')
    fun setDeep(tree: String, deep: Boolean) = AppState.set(SHALLOW, if (deep) AppState.list(SHALLOW, '|') - tree else (AppState.list(SHALLOW, '|') + tree).distinct(), '|')

    fun deepAlbum(dir: String): Boolean = dir in AppState.list(DEEP_ALBUMS, '|')
    fun setDeepAlbum(dir: String, deep: Boolean) = AppState.set(DEEP_ALBUMS, if (deep) (AppState.list(DEEP_ALBUMS, '|') + dir).distinct() else AppState.list(DEEP_ALBUMS, '|') - dir, '|')

    /** The directory itself, as a path below the storage. */
    fun root(tree: String): String = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(tree)).substringAfter(':') }.getOrDefault("")

    /** What the directory is called: the last part of its path. */
    fun name(tree: String): String = root(tree).trimEnd('/').substringAfterLast('/').ifEmpty { runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(tree)) }.getOrDefault(tree) }

    /** The pictures of the directory, oldest first, with those below it where it is read so. Never on the main thread: the first call reads the directory. */
    fun read(context: Context, tree: String): List<Photo> {
        val all = read[tree] ?: synchronized(this) {
            read[tree] ?: Indexer.tree(context.applicationContext, Uri.parse(tree)).map { found ->
                val id = -counter.incrementAndGet()
                candidates[id] = found
                Photo(id, found.uri, found.dir, found.name, found.taken, false, 0, 0, 0, false, false, video = found.video).also { byId[id] = it }
            }.sortedBy { it.taken }.also { read[tree] = it }
        }
        if (deep(tree)) return all
        val root = root(tree)
        return all.filter { it.dir == root }
    }

    /** The directory is read anew when it is next looked at. */
    fun again(tree: String) {
        read.remove(tree)
        revision++
    }

    /** Every directory is read anew when it is next looked at: files in them were changed. */
    fun againAll() {
        read.clear()
        revision++
    }

    fun photo(id: Long): Photo? = byId[id]

    /** These pictures as the diary's own import is offered them: those that are not in the diary yet. */
    fun fresh(ids: Collection<Long>): List<Candidate> {
        val inDiary = Library.files()
        return ids.mapNotNull { candidates[it] }.filter { it.file !in inDiary }
    }
}

/** A photo of the diary, or a picture of a directory outside it. */
fun anyPhoto(id: Long): Photo? = if (id < 0) Sources.photo(id) else Library.photo(id)
