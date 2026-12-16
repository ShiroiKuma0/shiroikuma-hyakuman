package shiroikuma.hyakumanshunkan.seek

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.ui.Thumbs

/**
 * The search of the photos (“dog, Hawaiʻi, red, smile …”): what is read of every photo for it,
 * and what a query finds. The reading runs in the background, in batches, each written down at
 * once — a stop keeps what was read, and the next start carries on. What it reads is kept in
 * the index ([Library.looks]) with [VERSION], and travels in Export / Import. Nothing leaves
 * the phone.
 */
object Seek {
    /** The version of what is read, and how: raised whenever either changes, so that only the older ones are read again. */
    const val VERSION = 3

    /** The longer side of the picture the finders are shown. */
    private const val SIDE = 1024

    /** The longer side of the picture the colours are measured in. */
    private const val COLOUR_SIDE = 128

    /** What was read of one photo. [faces] is null where they were not read; [scene] and [prints] are the fingerprints of the whole photo and of each face. */
    class Look(val things: IntArray, val colours: FloatArray, val faces: FaceRead?, val scene: ByteArray? = null, val prints: List<FacePrint> = emptyList(), val version: Int = VERSION)

    /** How far the reading is: photos read of photos to read; null while none runs. */
    var progress by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    /** Raised whenever photos were read: a search shown fills in. */
    var revision by mutableIntStateOf(0)
        private set

    /** Stopped by hand: no reading until the app is started again. */
    @Volatile var stopped = false
        private set

    @Volatile private var running = false

    private val looks = ConcurrentHashMap<Long, Look>()
    @Volatile private var loaded = false

    /** What was read so far is at hand (it is read from the index once). Call off the main thread. */
    fun ready(context: Context) = load(context.applicationContext)

    /** Stops the reading; what was read is kept. */
    fun stop() { stopped = true }

    /** What was read of [id] no longer holds — the photo was turned: it is read again. */
    fun forget(id: Long) { looks.remove(id); words.remove(id) }

    private fun load(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            Library.looks(context).forEach { looks[it.photo] = parse(it) }
            loaded = true
        }
    }

    private fun parse(row: Library.LookRow): Look = Look(
        row.things.split(',').mapNotNull { it.toIntOrNull() }.toIntArray(),
        row.colours.split(',').mapNotNull { it.toFloatOrNull() }.toFloatArray().takeIf { it.size == Colours.SIZE } ?: FloatArray(0),
        if (row.faces >= 0) FaceRead(row.faces, row.closed, row.smile) else null,
        row.scene?.takeIf { it.isNotEmpty() },
        row.prints.sortedBy { it.n }.map { FacePrint(it.x0, it.y0, it.x1, it.y1, it.print) },
        row.version,
    )

    private fun row(id: Long, look: Look) = Library.LookRow(
        id, VERSION, look.things.joinToString(","), look.colours.joinToString(",") { "%.3f".format(Locale.ROOT, it) },
        look.faces?.seen ?: -1, look.faces?.closed ?: 0, look.faces?.smile ?: 0f,
        look.scene, look.prints.mapIndexed { n, p -> Library.PrintRow(n, p.x0, p.y0, p.x1, p.y1, p.print) },
    )

    /** Reads one photo: its things, its colours, its faces. A photo that cannot be read gets an empty look, so that it is not tried at every start. */
    private fun read(context: Context, photo: Photo): Look {
        val picture: Bitmap = Thumbs.read(context, photo.uri, photo.rotation, SIDE, photo.turn) ?: return Look(IntArray(0), FloatArray(0), null)
        try {
            val upright = if (picture.config == Bitmap.Config.ARGB_8888) picture else picture.copy(Bitmap.Config.ARGB_8888, false)
            val w = upright.width
            val h = upright.height
            val rgb = IntArray(w * h)
            upright.getPixels(rgb, 0, w, 0, 0, w, h)
            for (i in rgb.indices) rgb[i] = rgb[i] and 0xFFFFFF
            val k = COLOUR_SIDE.toFloat() / maxOf(w, h)
            val colours = if (k >= 1f) Colours.of(rgb) else {
                val small = Bitmap.createScaledBitmap(upright, (w * k).toInt().coerceAtLeast(1), (h * k).toInt().coerceAtLeast(1), true)
                val points = IntArray(small.width * small.height)
                small.getPixels(points, 0, small.width, 0, 0, small.width, small.height)
                if (small !== upright) small.recycle()
                for (i in points.indices) points[i] = points[i] and 0xFFFFFF
                Colours.of(points)
            }
            val things = Finder.things(context, rgb, w, h) ?: IntArray(0)
            val faces = FaceReader.read(context, upright)
            val scene = Looker.look(context, upright)
            if (upright !== picture) upright.recycle()
            return Look(things, colours, faces?.faces, scene, faces?.prints.orEmpty())
        } finally {
            picture.recycle()
        }
    }

    /**
     * Reads every photo not read under [VERSION] yet. Call off the main thread; a second call
     * while one runs returns at once, and none runs after [stop].
     */
    fun pass(context: Context) {
        if (running || stopped) return
        running = true
        val app = context.applicationContext
        try {
            load(app)
            val started = System.currentTimeMillis()
            var done = 0
            // Photos taken into the diary while it reads are read in the next round.
            while (!stopped) {
                // The newest first: they are the ones looked for most.
                val todo = Library.unlooked(app, VERSION).sortedByDescending { it.taken }
                if (todo.isEmpty()) break
                progress = 0 to todo.size
                val batch = ArrayList<Pair<Long, Look>>()
                var round = 0
                for (photo in todo) {
                    if (stopped) break
                    batch += photo.id to runCatching { read(app, photo) }.getOrElse { Look(IntArray(0), FloatArray(0), null) }
                    round++
                    if (batch.size >= 24 || round == todo.size) {
                        Library.storeLooks(app, batch.map { row(it.first, it.second) })
                        batch.forEach { looks[it.first] = it.second }
                        batch.clear()
                        progress = round to todo.size
                        revision++
                    }
                }
                if (batch.isNotEmpty()) {
                    Library.storeLooks(app, batch.map { row(it.first, it.second) })
                    batch.forEach { looks[it.first] = it.second }
                    revision++
                }
                done += round
            }
            if (done > 0) Diag.work(app, (if (stopped) "search reading stopped: " else "search reading done: ") + "$done photos, ${System.currentTimeMillis() - started} ms")
        } finally {
            progress = null
            running = false
        }
    }

    // ------------------------------------------------------------------ finding

    @Volatile private var atlas: Atlas? = null
    @Volatile private var atlasFailed = false

    private fun atlas(context: Context): Atlas? {
        atlas?.let { return it }
        if (atlasFailed) return null
        synchronized(this) {
            atlas?.let { return it }
            return try {
                val started = System.currentTimeMillis()
                GZIPInputStream(context.assets.open("atlas.tsv.gz")).bufferedReader().use { Atlas.read(it) }.also {
                    atlas = it
                    Diag.work(context, "atlas read in ${System.currentTimeMillis() - started} ms")
                }
            } catch (e: Exception) {
                atlasFailed = true
                Diag.work(context, "atlas not read: ${e.javaClass.simpleName} ${e.message}")
                null
            }
        }
    }

    private val languages = listOf(Locale.ENGLISH, Locale.JAPANESE, Locale.forLanguageTag("cs"))
    private val countries = ConcurrentHashMap<String, List<String>>()

    private fun countryNames(code: String): List<String> = countries.getOrPut(code) {
        val l = Locale.Builder().setRegion(code).build()
        languages.map { l.getDisplayCountry(it) }.filter { it.isNotBlank() && it != code }.distinct()
    }

    /** The words of each photo, by its number, with what they were made of: made anew when that changed. */
    private class Words(val stamp: String, val words: Set<String>, val marks: Set<String>, val places: List<String>)
    private val words = ConcurrentHashMap<Long, Words>()

    private fun wordsOf(context: Context, photo: Photo): Set<String> = wordsFor(context, photo).words

    private fun wordsFor(context: Context, photo: Photo): Words {
        val look = looks[photo.id]
        val names = named[photo.id].orEmpty()
        val refusedAll = Library.refused
        val stamp = "${photo.name}\u0000${photo.comment}\u0000${photo.taken}\u0000${photo.lat}\u0000${photo.lon}\u0000${photo.offset}\u0000${look?.hashCode()}\u0000$names\u0000${System.identityHashCode(refusedAll)}"
        words[photo.id]?.let { if (it.stamp == stamp) return it }
        val facts = factsOf(context, photo)
        val refused = refused(photo, facts)
        val marks = Lookup.marks(facts) - refused
        return Words(stamp, Lookup.of(facts, marks, refused, ::countryNames), marks, facts.where?.place.orEmpty()).also { words[photo.id] = it }
    }

    /** What is known of [photo] that the search finds it by. */
    private fun factsOf(context: Context, photo: Photo): Facts {
        val look = looks[photo.id]
        val names = named[photo.id].orEmpty()
        val where = if (!photo.lat.isNaN() && !photo.lon.isNaN() && !(photo.lat == 0.0 && photo.lon == 0.0)) atlas(context)?.at(photo.lat, photo.lon) else null
        val sun = if (where != null || (!photo.lat.isNaN() && !photo.lon.isNaN() && !(photo.lat == 0.0 && photo.lon == 0.0)))
            Sun.at(Sun.utcOf(photo.taken, photo.offset.takeIf { it != Photo.NO_OFFSET }, photo.lon), photo.lat, photo.lon) else null
        return Facts(photo.name, photo.comment, photo.taken, look?.things ?: IntArray(0), look?.colours ?: FloatArray(0), look?.faces, where, sun, names)
    }

    // The fingerprints of the photos each mark was refused by hand, by mark; made anew when the refusals change.
    @Volatile private var refusedPrints: Map<String, List<Pair<Long, ByteArray>>> = emptyMap()
    @Volatile private var refusedFrom: Any? = null

    /**
     * What [photo] is refused: what the hand refused it, and the marks of the finders refused a
     * photo that looks very much like it ([Teach.REFUSED_CLOSE]).
     */
    private fun refused(photo: Photo, facts: Facts): Set<String> {
        val all = Library.refused
        if (refusedFrom !== all) {
            val m = HashMap<String, MutableList<Pair<Long, ByteArray>>>()
            all.forEach { (id, set) ->
                val scene = looks[id]?.scene ?: return@forEach
                set.forEach { if (Lookup.learnable(it)) m.getOrPut(it) { ArrayList() } += id to scene }
            }
            refusedPrints = m
            refusedFrom = all
        }
        val own = all[photo.id].orEmpty()
        val prints = refusedPrints
        if (prints.isEmpty()) return own
        val scene = looks[photo.id]?.scene ?: return own
        val learned = Lookup.marks(facts).filter { mark ->
            mark !in own && prints[mark]?.any { (id, p) -> id != photo.id && Teach.cos(scene, p) >= Teach.REFUSED_CLOSE } == true
        }
        return if (learned.isEmpty()) own else own + learned
    }

    /** Why [word] (one word of a query) finds [photo]: where the words it matches come from. Call off the main thread. */
    fun why(context: Context, photo: Photo, word: String): Set<Lookup.Source> {
        val app = context.applicationContext
        load(app)
        names()
        val facts = factsOf(app, photo)
        val marks = Lookup.marks(facts) - refused(photo, facts)
        return Lookup.why(Lookup.fold(word), Lookup.sources(facts, marks, ::countryNames))
    }

    /** Refuses each of [photos] the query word [word]: the search no longer finds them by it, nor by its words in other languages. Call off the main thread. */
    fun refuse(context: Context, photos: Collection<Photo>, word: String) {
        val app = context.applicationContext
        load(app)
        names()
        val q = Lookup.fold(word)
        if (q.isEmpty()) return
        val out = HashMap<Long, Set<String>>()
        photos.forEach { photo ->
            if (photo.id < 0) return@forEach
            val facts = factsOf(app, photo)
            val marks = Lookup.marks(facts)
            val these = Lookup.refusals(q, Lookup.sources(facts, marks, ::countryNames), marks)
            if (these.isNotEmpty()) out[photo.id] = these
        }
        Library.refuse(app, out)
        revision++
        Diag.work(app, "search: ${out.size} photos refused “$q”")
    }

    /**
     * How many of [photos] carry each mark ([Lookup.marks]), for the list of what can be
     * searched; with the names of each place, by its mark, and the names of each country in
     * every language. Call off the main thread.
     */
    class Tally(val counts: Map<String, Int>, val places: Map<String, List<String>>)

    fun tally(context: Context, photos: List<Photo>): Tally {
        val app = context.applicationContext
        load(app)
        names()
        val counts = HashMap<String, Int>()
        val places = HashMap<String, List<String>>()
        photos.forEach { photo ->
            val w = wordsFor(app, photo)
            w.marks.forEach { mark ->
                counts[mark] = (counts[mark] ?: 0) + 1
                if (mark.startsWith("P:") && mark !in places) places[mark] = w.places
            }
        }
        return Tally(counts, places)
    }

    // The names and tags given to each photo as examples, by photo; made anew when they change.
    @Volatile private var named: Map<Long, List<String>> = emptyMap()
    @Volatile private var namedFrom: Any? = null

    private fun names() {
        val tagged = Library.tagged
        if (namedFrom === tagged) return
        val byId = Library.tags.associateBy { it.id }
        named = tagged.filter { it.yes }.groupBy { it.photo }.mapValues { (_, list) -> list.mapNotNull { byId[it.tag]?.name }.distinct() }
        namedFrom = tagged
    }

    /** The photos of [photos] that [query] finds, in their order; null while the query is empty. Call off the main thread. */
    fun find(context: Context, photos: List<Photo>, query: String): List<Photo>? {
        val q = Lookup.query(query)
        if (q.isEmpty()) return null
        val app = context.applicationContext
        load(app)
        names()
        return photos.filter { Lookup.matches(q, wordsOf(app, it)) }
    }

    /** A photo that is perhaps what a name or tag of the search shows: its face where it is a person's (-1 otherwise), and how close it came. */
    class Perhaps(val photo: Photo, val face: Int, val closeness: Float, val tags: List<Library.Tag>)

    /** The names and tags [query] asks for: those every word of which a word of the query matches. */
    fun tagsIn(query: String): List<Library.Tag> {
        val q = Lookup.query(query)
        if (q.isEmpty()) return emptyList()
        return Library.tags.filter { tag -> Lookup.words(tag.name).let { w -> w.isNotEmpty() && w.all { word -> q.any { Lookup.hit(it, word) } } } }
    }

    /**
     * The photos of [photos] that are perhaps what the names and tags of [query] show, though not
     * given them: close to their examples and closer to them than to their counter-examples
     * ([Teach]); the other words of the query must match as ever. The closest first. Call off the
     * main thread.
     */
    fun perhaps(context: Context, photos: List<Photo>, query: String): List<Perhaps> {
        val tags = tagsIn(query)
        if (tags.isEmpty()) return emptyList()
        val app = context.applicationContext
        load(app)
        names()
        val tagged = Library.tagged
        // The words of the query no name or tag took: they must match as in any search.
        val taken = tags.flatMap { Lookup.words(it.name) }
        val rest = Lookup.query(query).filter { q -> taken.none { Lookup.hit(q, it) } }
        val shown = photos.associateBy { it.id }
        var result: Map<Long, Pair<Int, Float>>? = null
        tags.forEach { tag ->
            val given = tagged.filter { it.tag == tag.id }
            val examples = given.mapNotNull { g ->
                val look = looks[g.photo] ?: return@mapNotNull null
                val print = if (tag.kind == Teach.PERSON) look.prints.getOrNull(g.face)?.print else look.scene
                print?.takeIf { it.isNotEmpty() }?.let { Teach.Example(it, g.yes) }
            }
            val decided = given.mapTo(HashSet()) { it.photo }
            val candidates = ArrayList<Teach.Candidate>()
            shown.keys.forEach { id ->
                if (id in decided) return@forEach
                val look = looks[id] ?: return@forEach
                if (tag.kind == Teach.PERSON) look.prints.forEachIndexed { n, p -> if (p.print.isNotEmpty()) candidates += Teach.Candidate(id, n, p.print) }
                else look.scene?.let { candidates += Teach.Candidate(id, -1, it) }
            }
            val ranked = Teach.rank(candidates, examples, if (tag.kind == Teach.PERSON) Teach.FACE_SURE else Teach.SCENE_SURE)
                .associate { (c, close) -> c.photo to (c.face to close) }
            // A photo that already carries the name or tag counts as found for it.
            val have = given.filter { it.yes }.associate { it.photo to (it.face to 2f) }
            val these = ranked + have.filterKeys { it !in ranked }
            result = result?.let { was -> was.filterKeys { it in these }.mapValues { (id, v) -> (if (v.first >= 0) v.first else these.getValue(id).first) to minOf(v.second, these.getValue(id).second) } } ?: these
        }
        val all = result ?: return emptyList()
        return all.entries.mapNotNull { (id, v) ->
            if (v.second > 1.5f) return@mapNotNull null  // all of it given already: found by the search itself
            val photo = shown[id] ?: return@mapNotNull null
            if (rest.isNotEmpty() && !Lookup.matches(rest, wordsOf(app, photo))) return@mapNotNull null
            Perhaps(photo, v.first, v.second, tags)
        }.sortedByDescending { it.closeness }
    }

    /** Whether [id] was read for the search already. */
    fun isRead(id: Long): Boolean = (looks[id]?.version ?: Int.MIN_VALUE) >= VERSION

    /** What was read of the faces of [id]: their frames and fingerprints. */
    fun facesOf(id: Long): List<FacePrint> = looks[id]?.prints.orEmpty()
}
