package shiroikuma.hyakumanshunkan.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import shiroikuma.hyakumanshunkan.diary.Shot

/**
 * A photo of the diary. It is never copied: [uri] is where it lies. [taken] is the wall-clock
 * time of the place where it was taken (see [Shot]); [exact] says that it was read from the
 * photo's own EXIF data and not merely from the system's index. [rotation] is in degrees.
 */
class Photo(
    val id: Long, val uri: String, val dir: String, val name: String, val taken: Long, val exact: Boolean,
    val width: Int, val height: Int, val rotation: Int, val hidden: Boolean, val pinned: Boolean,
    /** Quarter turns given by hand, in degrees, on top of what the file says. */
    val turn: Int = 0,
    val comment: String = "",
    /** The point of the photo that stays in sight when it is cropped into a cell: 0 to 1 across and down. */
    val focusX: Float = 0.5f, val focusY: Float = 0.5f,
    /** A video: the diary shows a still of it, with a mark, and another app plays it. */
    val video: Boolean = false,
    /** Where it was taken, in degrees; NaN where the photo does not say. */
    val lat: Double = Double.NaN, val lon: Double = Double.NaN,
    /** Its clock's distance from UTC in minutes; [NO_OFFSET] where the photo does not say. */
    val offset: Int = NO_OFFSET,
) {
    companion object { const val NO_OFFSET = Int.MIN_VALUE }

    /** Width over height as the photo is seen, turned upright. */
    val aspect: Float
        get() {
            val upright = (rotation + turn) % 180 == 0
            val w = if (upright) width else height
            val h = if (upright) height else width
            return if (w > 0 && h > 0) (w.toFloat() / h).coerceIn(0.3f, 3.4f) else 1.33f
        }

    fun shot() = Shot(id, taken, aspect, hidden, pinned)
}

/**
 * A book on the shelf: a part of the diary. The book that holds everything has the id 0 and is
 * not kept in the database. [arg] is the note's number, the directory, or "first day|last day".
 */
class Book(
    val id: Long, val name: String, val kind: Int, val arg: String, val cover: Long,
    /** How this book is read where it differs from the diary's setting: the period's number, 1 for newest first or 0 for oldest first, and the most photos on a page; -1 follows the diary. */
    val period: Int = -1, val newest: Int = -1, val most: Int = -1,
) {
    companion object {
        const val ALL = 0
        const val NOTE = 1
        const val DIRECTORY = 2
        const val RANGE = 3
        const val ON_THIS_DAY = 4

        /** The pages whose layout was remembered, from every book. */
        const val KEPT = 5

        /** Everything, its pages in an order drawn by chance. */
        const val COASTER = 6

        /** A journey made by hand: the photos that were put into it, and nothing else. [arg] is its number. */
        const val HAND = 7
        val All = Book(0, "", ALL, "", -1)

        /** The book of the journey made by hand with the number [n]: -1001 and below. */
        fun ofHand(n: Int) = Book(-1000L - n, "", HAND, n.toString(), -1)

        // The books the diary puts on the shelf by itself. They are kept nowhere; their ids are below zero.
        val Coaster = Book(-4, "", COASTER, "", -1)
        val KeptPages = Book(-5, "", KEPT, "", -1)

        /** The book of sticky note [note]: -100 and below. */
        fun ofNote(note: Int) = Book(-100L - note, "", NOTE, note.toString(), -1)

        /** The book of a journey from day [first] to day [last]: its id says both, so that it is found again without a list. */
        fun ofJourney(first: Long, last: Long) = Book(-(JOURNEY + first * 100_000L + (last - first)), "", RANGE, "$first|$last", -1)
        private const val JOURNEY = 1_000_000_000_000L

        /** A book the diary made, by its id; null for one made by hand. */
        fun made(id: Long): Book? = when {
            id == -1L -> OnThisDay
            id == Coaster.id -> Coaster
            id == KeptPages.id -> KeptPages
            id in -199L..-100L -> ofNote((-100L - id).toInt())
            id in -999_999L..-1001L -> ofHand((-1000L - id).toInt())
            id <= -JOURNEY -> (-id - JOURNEY).let { ofJourney(it / 100_000L, it / 100_000L + it % 100_000L) }
            else -> null
        }

        /** The photos of today's date in every year. It stands on the shelf by itself and is kept nowhere. */
        val OnThisDay = Book(-1, "", ON_THIS_DAY, "", -1)
    }
}

/**
 * A remembered page: a page is `seed + photos + page shape`, and these are kept, with the size
 * of the screen it was seen on. [page] is the key of the page it belongs to, under [period].
 */
class Kept(
    val id: Long, val book: Long, val period: Int, val page: Long, val seed: Long, val photos: List<Long>, val heading: Boolean, val width: Int, val height: Int,
    /** The shape each photo had when the page was remembered; empty for a page of an early build. */
    val aspects: List<Float> = emptyList(),
    /** 0: remembered before captions came in several sizes; 1: with them. */
    val style: Int = 0,
)

/** A photo found on the device that is not in the diary: what the selection screen shows. */
class Candidate(val uri: String, val dir: String, val name: String, val taken: Long, val width: Int, val height: Int, val rotation: Int, val video: Boolean = false) {
    /** The file itself, whichever address it was found under. */
    val file: String get() = Library.file(dir, name)
}

/**
 * The diary's own index: which photos are in it, and which were offered already. Kept in a
 * database of the app; the photos themselves stay where they are. Everything is mirrored in
 * memory, so that the pages are computed without a query.
 */
object Library {
    private const val DB = "diary.db"

    /** Which sticky notes (0 to 15) a photo carries. */
    private const val NOTES = "CREATE TABLE notes (photo INTEGER NOT NULL, note INTEGER NOT NULL, PRIMARY KEY (photo, note)) WITHOUT ROWID"

    private const val BOOKS = "CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, kind INTEGER NOT NULL, arg TEXT NOT NULL, cover INTEGER NOT NULL DEFAULT -1, " +
        "period INTEGER NOT NULL DEFAULT -1, newest INTEGER NOT NULL DEFAULT -1, most INTEGER NOT NULL DEFAULT -1)"
    private const val DAY_NOTES = "CREATE TABLE daynotes (period INTEGER NOT NULL, page INTEGER NOT NULL, text TEXT NOT NULL, PRIMARY KEY (period, page)) WITHOUT ROWID"
    private const val KEPT = "CREATE TABLE kept (id INTEGER PRIMARY KEY AUTOINCREMENT, book INTEGER NOT NULL, period INTEGER NOT NULL, page INTEGER NOT NULL, " +
        "seed INTEGER NOT NULL, photos TEXT NOT NULL, heading INTEGER NOT NULL, width INTEGER NOT NULL, height INTEGER NOT NULL, aspects TEXT NOT NULL DEFAULT '', style INTEGER NOT NULL DEFAULT 0)"

    // By how much the photos' own clocks differed from the phone's, for every hour that has a photo: what tells a
    // video, which has no clock of its own, in which zone it was taken.
    // Where a photo was taken and what its clock was set to. placed: 0 not looked at yet, 1 looked at.
    private val PLACE = listOf("lat REAL", "lon REAL", "zone INTEGER", "placed INTEGER NOT NULL DEFAULT 0")
    private const val ZONES = "CREATE TABLE zones (hour INTEGER PRIMARY KEY, shift INTEGER NOT NULL) WITHOUT ROWID"

    private class Helper(context: Context) : SQLiteOpenHelper(context, DB, null, 11) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE photos (id INTEGER PRIMARY KEY AUTOINCREMENT, uri TEXT NOT NULL UNIQUE, dir TEXT NOT NULL, name TEXT NOT NULL, " +
                    "taken INTEGER NOT NULL, exact INTEGER NOT NULL DEFAULT 0, width INTEGER NOT NULL, height INTEGER NOT NULL, rotation INTEGER NOT NULL DEFAULT 0, " +
                    "hidden INTEGER NOT NULL DEFAULT 0, pinned INTEGER NOT NULL DEFAULT 0, turn INTEGER NOT NULL DEFAULT 0, " +
                    "comment TEXT NOT NULL DEFAULT '', focus_x REAL NOT NULL DEFAULT 0.5, focus_y REAL NOT NULL DEFAULT 0.5, video INTEGER NOT NULL DEFAULT 0, focus_set INTEGER NOT NULL DEFAULT 0, " + PLACE.joinToString(", ") + ")"
            )
            db.execSQL("CREATE INDEX photos_taken ON photos (taken)")
            // Every address that was offered on the selection screen, taken or not: it is not offered at a start again.
            db.execSQL("CREATE TABLE seen (uri TEXT PRIMARY KEY) WITHOUT ROWID")
            db.execSQL(NOTES)
            db.execSQL(BOOKS)
            db.execSQL(KEPT)
            db.execSQL(DAY_NOTES)
            db.execSQL(ZONES)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) upgradeTo2(db)
            if (oldVersion < 6) {
                // 0: not looked at yet; 1: found by the app; 2: set by hand.
                db.execSQL("ALTER TABLE photos ADD COLUMN focus_set INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE photos SET focus_set = 2 WHERE focus_x != 0.5 OR focus_y != 0.5")
            }
            if (oldVersion < 5) {
                db.execSQL("ALTER TABLE photos ADD COLUMN video INTEGER NOT NULL DEFAULT 0")
                db.execSQL(DAY_NOTES)
            }
            if (oldVersion == 4) {
                db.execSQL("ALTER TABLE books ADD COLUMN period INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE books ADD COLUMN newest INTEGER NOT NULL DEFAULT -1")
            }
            // How many photos a page of this book shows at most; -1 follows the diary.
            if (oldVersion in 4..10) db.execSQL("ALTER TABLE books ADD COLUMN most INTEGER NOT NULL DEFAULT -1")
            if (oldVersion < 3) db.execSQL(NOTES)
            if (oldVersion < 4) { db.execSQL(BOOKS); db.execSQL(KEPT) }
            if (oldVersion in 4..6) db.execSQL("ALTER TABLE kept ADD COLUMN aspects TEXT NOT NULL DEFAULT ''")
            if (oldVersion in 4..7) db.execSQL("ALTER TABLE kept ADD COLUMN style INTEGER NOT NULL DEFAULT 0")
            if (oldVersion < 9) db.execSQL(ZONES)
            if (oldVersion < 10) PLACE.forEach { db.execSQL("ALTER TABLE photos ADD COLUMN $it") }
        }
    }

    private fun upgradeTo2(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE photos ADD COLUMN turn INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE photos ADD COLUMN comment TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE photos ADD COLUMN focus_x REAL NOT NULL DEFAULT 0.5")
        db.execSQL("ALTER TABLE photos ADD COLUMN focus_y REAL NOT NULL DEFAULT 0.5")
    }

    private var helper: Helper? = null

    /** The photos of the diary, oldest first. Replaced as a whole on every change. */
    var photos by mutableStateOf<List<Photo>>(emptyList())
        private set

    /** False until the index has been read from the database once. */
    var loaded by mutableStateOf(false)
        private set

    var revision by mutableIntStateOf(0)
        private set

    private var byId: Map<Long, Photo> = emptyMap()

    /** The sticky notes of every photo that carries one. Replaced as a whole on every change. */
    var notes by mutableStateOf<Map<Long, Set<Int>>>(emptyMap())
        private set

    private fun loadNotes(context: Context) {
        val map = HashMap<Long, MutableSet<Int>>()
        db(context).rawQuery("SELECT photo, note FROM notes", null).use { c -> while (c.moveToNext()) map.getOrPut(c.getLong(0)) { HashSet() } += c.getInt(1) }
        notes = map
    }

    /** Puts the sticky note [note] on a photo, or takes it off when it is on it. */
    fun toggleNote(context: Context, id: Long, note: Int) {
        val db = db(context)
        if (notes[id]?.contains(note) == true) db.delete("notes", "photo = ? AND note = ?", arrayOf(id.toString(), note.toString()))
        else db.execSQL("INSERT OR IGNORE INTO notes (photo, note) VALUES (?, ?)", arrayOf<Any>(id, note))
        loadNotes(context)
    }

    fun photo(id: Long): Photo? = byId[id]

    /** The books beside the one that holds everything, in the order they were made. */
    var books by mutableStateOf<List<Book>>(emptyList())
        private set

    /** Every remembered page, oldest first. */
    var kept by mutableStateOf<List<Kept>>(emptyList())
        private set

    private fun loadBooks(context: Context) {
        val list = ArrayList<Book>()
        db(context).rawQuery("SELECT id, name, kind, arg, cover, period, newest, most FROM books ORDER BY id", null).use { c ->
            while (c.moveToNext()) list += Book(c.getLong(0), c.getString(1), c.getInt(2), c.getString(3), c.getLong(4), c.getInt(5), c.getInt(6), c.getInt(7))
        }
        books = list
    }

    private fun loadKept(context: Context) {
        val list = ArrayList<Kept>()
        db(context).rawQuery("SELECT id, book, period, page, seed, photos, heading, width, height, aspects, style FROM kept ORDER BY id", null).use { c ->
            while (c.moveToNext()) list += Kept(c.getLong(0), c.getLong(1), c.getInt(2), c.getLong(3), c.getLong(4), c.getString(5).split(',').mapNotNull { it.toLongOrNull() }, c.getInt(6) != 0, c.getInt(7), c.getInt(8),
                c.getString(9).orEmpty().split(',').mapNotNull { it.toFloatOrNull() }, c.getInt(10))
        }
        kept = list
    }

    /** The book with [id]; the one that holds everything when there is none. */
    fun book(id: Long): Book = Book.made(id) ?: books.firstOrNull { it.id == id } ?: Book.All

    /** Sets how a book is read; -1 lets it follow the diary. */
    fun setBookReading(context: Context, id: Long, period: Int, newest: Int, most: Int) {
        db(context).update("books", ContentValues().apply { put("period", period); put("newest", newest); put("most", most) }, "id = ?", arrayOf(id.toString()))
        loadBooks(context)
    }

    /** What was written to a page, by the period it was written under and the page's key. */
    var dayNotes by mutableStateOf<Map<Pair<Int, Long>, String>>(emptyMap())
        private set

    private fun loadDayNotes(context: Context) {
        val map = HashMap<Pair<Int, Long>, String>()
        db(context).rawQuery("SELECT period, page, text FROM daynotes", null).use { c -> while (c.moveToNext()) map[c.getInt(0) to c.getLong(1)] = c.getString(2) }
        dayNotes = map
    }

    fun setDayNote(context: Context, period: Int, page: Long, text: String) {
        val db = db(context)
        if (text.isBlank()) db.delete("daynotes", "period = ? AND page = ?", arrayOf(period.toString(), page.toString()))
        else db.execSQL("INSERT OR REPLACE INTO daynotes (period, page, text) VALUES (?, ?, ?)", arrayOf<Any>(period, page, text.trim()))
        loadDayNotes(context)
    }

    // ------------------------------------------------------------------ the backup

    private val tables = listOf("photos", "seen", "notes", "books", "kept", "daynotes")

    /** The whole index as JSON, table by table, for the backup. Call off the main thread. */
    fun exportJson(context: Context): org.json.JSONObject {
        val db = db(context)
        val json = org.json.JSONObject()
        tables.forEach { table ->
            val rows = org.json.JSONArray()
            db.rawQuery("SELECT * FROM $table", null).use { c ->
                val names = c.columnNames
                while (c.moveToNext()) {
                    val row = org.json.JSONObject()
                    names.forEachIndexed { i, name ->
                        when (c.getType(i)) {
                            android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(i))
                            android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(name, c.getDouble(i))
                            android.database.Cursor.FIELD_TYPE_STRING -> row.put(name, c.getString(i))
                        }
                    }
                    rows.put(row)
                }
            }
            json.put(table, rows)
        }
        return json
    }

    private fun columns(db: SQLiteDatabase, table: String): Set<String> {
        val set = HashSet<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c -> while (c.moveToNext()) set += c.getString(1) }
        return set
    }

    /** A row of a backup as values to write: only [columns] this build knows, each value with the kind it has, [without] left out. */
    private fun values(row: org.json.JSONObject, columns: Set<String>, without: Set<String> = emptySet()): ContentValues {
        val values = ContentValues()
        row.keys().forEach { key ->
            if (key !in columns || key in without) return@forEach
            when (val v = row.opt(key)) {
                is Int -> values.put(key, v.toLong())
                is Long -> values.put(key, v)
                is Number -> values.put(key, v.toDouble())
                is String -> values.put(key, v)
            }
        }
        return values
    }

    private fun rows(json: org.json.JSONObject, table: String): List<org.json.JSONObject> {
        val array = json.optJSONArray(table) ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    /**
     * Brings the index of a backup into the present one. A photo is known by its file: one the
     * diary holds already gets what the backup says of it (hidden, pinned, turn, comment, point
     * of sight); one it does not hold is added. Sticky notes, books, remembered pages and page
     * notes follow under the ids the photos have here. Nothing of the present diary is taken
     * away. All of it, or nothing. Returns how many photos were added.
     */
    fun importJson(context: Context, json: org.json.JSONObject): Int {
        val db = db(context)
        var added = 0
        db.beginTransaction()
        try {
            val photoColumns = columns(db, "photos")
            val backup = rows(json, "photos")
            val local = photos.associate { file(it.dir, it.name) to it.id }
            val (same, fresh) = shiroikuma.hyakumanshunkan.diary.IndexMerge.photos(local, backup.map { it.optLong("id") to file(it.optString("dir"), it.optString("name")) })
            val map = HashMap(same)
            val freshIds = fresh.toHashSet()
            backup.forEach { row ->
                val theirs = row.optLong("id")
                val ours = same[theirs]
                if (ours != null) {
                    // What 白い熊 did with the photo; where it lies and what it measures is known better here.
                    val did = values(row, setOf("hidden", "pinned", "turn", "comment", "focus_x", "focus_y", "focus_set") intersect photoColumns)
                    if (did.size() > 0) db.update("photos", did, "id = ?", arrayOf(ours.toString()))
                } else if (theirs in freshIds) {
                    val id = db.insertWithOnConflict("photos", null, values(row, photoColumns, setOf("id")), SQLiteDatabase.CONFLICT_IGNORE)
                    if (id >= 0) { map[theirs] = id; added++ }
                }
            }
            // A backup of an earlier build does not say which points were set by hand: one that is off the middle was.
            db.execSQL("UPDATE photos SET focus_set = 2 WHERE focus_set = 0 AND (focus_x != 0.5 OR focus_y != 0.5)")
            rows(json, "seen").forEach { row -> row.optString("uri").takeIf { it.isNotEmpty() }?.let { db.execSQL("INSERT OR IGNORE INTO seen (uri) VALUES (?)", arrayOf<Any>(it)) } }
            rows(json, "notes").forEach { row ->
                val photo = map[row.optLong("photo")] ?: return@forEach
                db.execSQL("INSERT OR IGNORE INTO notes (photo, note) VALUES (?, ?)", arrayOf<Any>(photo, row.optInt("note")))
            }
            // A book is the same book when it has the same name and holds the same part of the diary.
            val bookColumns = columns(db, "books")
            val bookMap = hashMapOf(0L to 0L, Book.OnThisDay.id to Book.OnThisDay.id)
            val known = HashMap<String, Long>()
            db.rawQuery("SELECT id, name, kind, arg FROM books", null).use { c -> while (c.moveToNext()) known[c.getString(1) + "\u0000" + c.getInt(2) + "\u0000" + c.getString(3)] = c.getLong(0) }
            rows(json, "books").forEach { row ->
                val key = row.optString("name") + "\u0000" + row.optInt("kind") + "\u0000" + row.optString("arg")
                val ours = known[key] ?: run {
                    val v = values(row, bookColumns, setOf("id"))
                    v.put("cover", map[row.optLong("cover", -1)] ?: -1L)
                    db.insert("books", null, v).also { if (it >= 0) known[key] = it }
                }
                if (ours >= 0) bookMap[row.optLong("id")] = ours
            }
            val keptColumns = columns(db, "kept")
            val have = HashSet<String>()
            db.rawQuery("SELECT book, period, page, seed FROM kept", null).use { c -> while (c.moveToNext()) have += "${c.getLong(0)}|${c.getInt(1)}|${c.getLong(2)}|${c.getLong(3)}" }
            rows(json, "kept").forEach { row ->
                val book = bookMap[row.optLong("book")] ?: return@forEach
                if (!have.add("$book|${row.optInt("period")}|${row.optLong("page")}|${row.optLong("seed")}")) return@forEach
                val (ids, shapes) = shiroikuma.hyakumanshunkan.diary.IndexMerge.mapped(
                    row.optString("photos").split(',').mapNotNull { it.toLongOrNull() }, row.optString("aspects").split(',').mapNotNull { it.toFloatOrNull() }, map,
                )
                if (ids.isEmpty()) return@forEach
                val v = values(row, keptColumns, setOf("id"))
                v.put("book", book); v.put("photos", ids.joinToString(",")); v.put("aspects", if (shapes.size == ids.size) shapes.joinToString(",") else "")
                db.insert("kept", null, v)
            }
            rows(json, "daynotes").forEach { row ->
                val text = row.optString("text")
                if (text.isNotBlank()) db.execSQL("INSERT OR REPLACE INTO daynotes (period, page, text) VALUES (?, ?, ?)", arrayOf<Any>(row.optInt("period"), row.optLong("page"), text))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        load(context)
        return added
    }

    /**
     * Photos whose address in the system's index no longer answers but whose file the index
     * knows under another ([found]) — after a restore on another phone, or when the system built
     * its index anew — get the address the index has now. Returns how many.
     */
    fun readdress(context: Context, found: List<Candidate>): Int {
        val present = found.mapTo(HashSet()) { it.uri }
        val byFile = found.associateBy { it.file }
        val held = uris()
        val db = db(context)
        var changed = 0
        photos.filter { it.uri.startsWith("content://media/") && it.uri !in present }.forEach { photo ->
            val twin = byFile[file(photo.dir, photo.name)] ?: return@forEach
            if (twin.uri in held) return@forEach
            db.update("photos", ContentValues().apply { put("uri", twin.uri) }, "id = ?", arrayOf(photo.id.toString()))
            held += twin.uri
            changed++
        }
        if (changed > 0) load(context)
        return changed
    }

    /**
     * The photos that were put into a journey by hand, by the id of the journey's book. Set by
     * the screens, which know the journeys; such a photo is in the book beside what the book
     * holds by itself.
     */
    @Volatile var byHand: Map<Long, Set<Long>> = emptyMap()

    /** The photos that were taken out of a journey by hand, by the id of the journey's book. */
    @Volatile var outOf: Map<Long, Set<Long>> = emptyMap()

    /**
     * From when to when a journey the diary found lasted, by the id of its book: from its first
     * photo away from home to its last. Until the screens have set it, such a book holds its days.
     */
    @Volatile var journeyTimes: Map<Long, LongRange> = emptyMap()

    /** The photos of [book], oldest first. */
    fun photosOf(book: Book): List<Photo> {
        if (book.kind == Book.ALL) return photos
        val put = byHand[book.id].orEmpty()
        val out = outOf[book.id].orEmpty()
        if (book.kind == Book.HAND) return photos.filter { it.id in put && it.id !in out }
        val times = journeyTimes[book.id]
        if (times != null) return photos.filter { (it.taken in times || it.id in put) && it.id !in out }
        if (book.kind == Book.ON_THIS_DAY) {
            // Today's date in every year, and in a year without photos on it the last day before it that has some.
            val list = photos
            val days = list.filter { !it.hidden }.mapTo(HashSet()) { Math.floorDiv(it.taken, shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS) }
            val wanted = shiroikuma.hyakumanshunkan.diary.Wander.yearDays(days, java.time.LocalDate.now()).mapTo(HashSet()) { it.second }
            return list.filter { Math.floorDiv(it.taken, shiroikuma.hyakumanshunkan.diary.Diary.DAY_MS) in wanted }
        }
        val today = java.time.LocalDate.now()
        val marked = notes
        return photos.filter { it.id !in out && (it.id in put || shiroikuma.hyakumanshunkan.diary.BookRule.holds(book.kind, book.arg, it.dir, it.taken, marked[it.id].orEmpty(), today.monthValue, today.dayOfMonth)) }
    }

    fun addBook(context: Context, name: String, kind: Int, arg: String) {
        db(context).insert("books", null, ContentValues().apply { put("name", name.trim()); put("kind", kind); put("arg", arg) })
        loadBooks(context)
    }

    fun renameBook(context: Context, id: Long, name: String) {
        db(context).update("books", ContentValues().apply { put("name", name.trim()) }, "id = ?", arrayOf(id.toString()))
        loadBooks(context)
    }

    fun setBookCover(context: Context, id: Long, photo: Long) {
        db(context).update("books", ContentValues().apply { put("cover", photo) }, "id = ?", arrayOf(id.toString()))
        loadBooks(context)
    }

    /** Deletes a book and the pages remembered in it. Its photos stay in the diary. */
    fun deleteBook(context: Context, id: Long) {
        db(context).delete("books", "id = ?", arrayOf(id.toString()))
        db(context).delete("kept", "book = ?", arrayOf(id.toString()))
        loadBooks(context)
        loadKept(context)
    }

    /** Remembers a page as it is laid out now. */
    fun keep(context: Context, book: Long, period: Int, page: Long, seed: Long, photos: List<Long>, aspects: List<Float>, heading: Boolean, width: Int, height: Int) {
        db(context).insert("kept", null, ContentValues().apply {
            put("book", book); put("period", period); put("page", page); put("seed", seed); put("photos", photos.joinToString(",")); put("aspects", aspects.joinToString(","))
            put("heading", if (heading) 1 else 0); put("width", width); put("height", height); put("style", 1)
        })
        loadKept(context)
    }

    fun forget(context: Context, id: Long) {
        db(context).delete("kept", "id = ?", arrayOf(id.toString()))
        loadKept(context)
    }

    private fun db(context: Context): SQLiteDatabase {
        val h = helper ?: synchronized(this) { helper ?: Helper(context.applicationContext).also { helper = it } }
        return h.writableDatabase
    }

    /** Reads the index. Call off the main thread. */
    fun load(context: Context) {
        val list = ArrayList<Photo>()
        db(context).rawQuery("SELECT id, uri, dir, name, taken, exact, width, height, rotation, hidden, pinned, turn, comment, focus_x, focus_y, video, lat, lon, zone FROM photos ORDER BY taken, id", null).use { c ->
            while (c.moveToNext()) {
                list += Photo(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4), c.getInt(5) != 0,
                    c.getInt(6), c.getInt(7), c.getInt(8), c.getInt(9) != 0, c.getInt(10) != 0, c.getInt(11), c.getString(12).orEmpty(), c.getFloat(13), c.getFloat(14), c.getInt(15) != 0,
                    if (c.isNull(16)) Double.NaN else c.getDouble(16), if (c.isNull(17)) Double.NaN else c.getDouble(17), if (c.isNull(18)) Photo.NO_OFFSET else c.getInt(18))
            }
        }
        loadNotes(context)
        loadBooks(context)
        loadKept(context)
        loadDayNotes(context)
        publish(list)
        fillKeptShapes(context)
    }

    /**
     * A page remembered by an early build has no shapes of its photos. While all of them are still here, the
     * shapes are written down, so that the page keeps its layout when one of them leaves later.
     */
    private fun fillKeptShapes(context: Context) {
        var filled = false
        kept.filter { it.aspects.isEmpty() && it.photos.isNotEmpty() }.forEach { one ->
            val shapes = one.photos.map { photo(it)?.aspect ?: return@forEach }
            db(context).execSQL("UPDATE kept SET aspects = ? WHERE id = ?", arrayOf<Any>(shapes.joinToString(","), one.id))
            filled = true
        }
        if (filled) loadKept(context)
    }

    /** Every hour that has a photo, as the moment it begins, with the shift of the photos' clocks in it. */
    fun zones(context: Context): List<Pair<Long, Long>> {
        val list = ArrayList<Pair<Long, Long>>()
        db(context).rawQuery("SELECT hour, shift FROM zones", null).use { c -> while (c.moveToNext()) list += c.getLong(0) * 3_600_000L to c.getLong(1) }
        return list
    }

    fun storeZones(context: Context, found: List<Pair<Long, Long>>) {
        if (found.isEmpty()) return
        val db = db(context)
        db.beginTransaction()
        try {
            found.forEach { (at, shift) -> db.execSQL("INSERT OR REPLACE INTO zones (hour, shift) VALUES (?, ?)", arrayOf<Any>(Math.floorDiv(at, 3_600_000L), shift)) }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    private fun publish(list: List<Photo>) {
        byId = list.associateBy { it.id }
        photos = list
        loaded = true
        revision++
    }

    /** The addresses and the files that were offered already. */
    fun seen(context: Context): HashSet<String> {
        val set = HashSet<String>()
        db(context).rawQuery("SELECT uri FROM seen", null).use { c -> while (c.moveToNext()) set += c.getString(0) }
        return set
    }

    /**
     * What a file is known by: where it lies and what it is called. The system's index and the
     * directory picker give the same file two different addresses; this is the same for both.
     */
    fun file(dir: String, name: String): String = "file:$dir/$name"

    /** Every file in the diary. */
    fun files(): HashSet<String> = photos.mapTo(HashSet()) { file(it.dir, it.name) }

    /**
     * Photos that were taken in through the directory picker and are now found by the system's
     * index too ([found]) get the index's address, which needs no grant, and its measures. A
     * file that is in the diary twice is in it once afterwards. Returns how many were changed.
     */
    fun adopt(context: Context, found: List<Candidate>): Int {
        val byFile = found.associateBy { it.file }
        val held = uris()
        val prefix = "content://media/"
        val db = db(context)
        var changed = 0
        db.beginTransaction()
        try {
            photos.filter { !it.uri.startsWith(prefix) }.forEach { photo ->
                val twin = byFile[file(photo.dir, photo.name)] ?: return@forEach
                if (twin.uri in held) {
                    db.delete("photos", "id = ?", arrayOf(photo.id.toString()))
                } else {
                    val v = ContentValues().apply {
                        put("uri", twin.uri)
                        if (photo.width <= 0 || photo.height <= 0) { put("width", twin.width); put("height", twin.height); put("rotation", twin.rotation) }
                    }
                    db.update("photos", v, "id = ?", arrayOf(photo.id.toString()))
                    held += twin.uri
                }
                changed++
            }
            // Two entries of one file under the same kind of address: the older one stays.
            photos.groupBy { file(it.dir, it.name) }.values.filter { it.size > 1 && it.all { p -> p.uri.startsWith(prefix) } }.forEach { same ->
                same.drop(1).forEach { db.delete("photos", "id = ?", arrayOf(it.id.toString())); changed++ }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (changed > 0) load(context)
        return changed
    }

    /** Every address in the diary. */
    fun uris(): HashSet<String> = photos.mapTo(HashSet()) { it.uri }

    /** Remembers [offered] as seen and takes [chosen] into the diary. Returns how many were new to it. */
    fun import(context: Context, offered: List<Candidate>, chosen: List<Candidate>): Int {
        val db = db(context)
        var added = 0
        db.beginTransaction()
        try {
            val seen = db.compileStatement("INSERT OR IGNORE INTO seen (uri) VALUES (?)")
            offered.forEach { seen.bindString(1, it.uri); seen.executeInsert(); seen.bindString(1, it.file); seen.executeInsert() }
            val files = files()
            val insert = db.compileStatement("INSERT OR IGNORE INTO photos (uri, dir, name, taken, width, height, rotation, video) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")
            chosen.forEach {
                if (!files.add(it.file)) return@forEach
                insert.bindString(1, it.uri); insert.bindString(2, it.dir); insert.bindString(3, it.name); insert.bindLong(4, it.taken)
                insert.bindLong(5, it.width.toLong()); insert.bindLong(6, it.height.toLong()); insert.bindLong(7, it.rotation.toLong()); insert.bindLong(8, if (it.video) 1L else 0L)
                if (insert.executeInsert() >= 0) added++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        load(context)
        return added
    }

    /** Photos whose time was not yet read from their own EXIF data. */
    fun inexact(): List<Photo> = photos.filter { !it.exact }

    class Exif(val id: Long, val taken: Long?, val width: Int, val height: Int, val rotation: Int?)

    /** Writes what the EXIF pass read; a photo it could read nothing from is marked as done all the same. */
    fun storeExif(context: Context, batch: List<Exif>) {
        if (batch.isEmpty()) return
        val db = db(context)
        db.beginTransaction()
        try {
            batch.forEach { e ->
                val v = ContentValues().apply {
                    put("exact", 1)
                    e.taken?.let { put("taken", it) }
                    if (e.width > 0 && e.height > 0) { put("width", e.width); put("height", e.height) }
                    e.rotation?.let { put("rotation", it) }
                }
                db.update("photos", v, "id = ?", arrayOf(e.id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Where a photo lies after its file was renamed or moved: its address, its directory and its name. */
    class Moved(val id: Long, val uri: String, val dir: String, val name: String)

    /** The photos are the same photos, at new places: notes, journeys and remembered pages stay with them. */
    fun relocate(context: Context, moved: List<Moved>) {
        if (moved.isEmpty()) return
        val db = db(context)
        db.beginTransaction()
        try {
            moved.forEach { one ->
                // An address is one photo's only: whatever else holds this one lies there no longer.
                db.delete("photos", "uri = ? AND id != ?", arrayOf(one.uri, one.id.toString()))
                db.update("photos", ContentValues().apply { put("uri", one.uri); put("dir", one.dir); put("name", one.name) }, "id = ?", arrayOf(one.id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        load(context)
    }

    private fun change(context: Context, id: Long, values: ContentValues) {
        db(context).update("photos", values, "id = ?", arrayOf(id.toString()))
        load(context)
    }

    /** A hidden photo is on no page; it stays in the diary and in the viewer. */
    fun setHidden(context: Context, id: Long, hidden: Boolean) = change(context, id, ContentValues().apply { put("hidden", if (hidden) 1 else 0) })

    /** A pinned photo is on its page at every start, before the ones drawn by chance. */
    fun setPinned(context: Context, id: Long, pinned: Boolean) = change(context, id, ContentValues().apply { put("pinned", if (pinned) 1 else 0) })

    /** Turns the photo a quarter to the right. The file is not touched. */
    fun turn(context: Context, id: Long) {
        // A point the app found belongs to the photo as it stood; turned, the photo is looked at again.
        db(context).execSQL("UPDATE photos SET focus_set = 0, focus_x = 0.5, focus_y = 0.5 WHERE id = ? AND focus_set = 1", arrayOf<Any>(id))
        // A point set by hand turns with the photo: a quarter to the right puts what was at the left edge to the top.
        db(context).execSQL("UPDATE photos SET focus_x = 1 - focus_y, focus_y = focus_x WHERE id = ? AND focus_set = 2", arrayOf<Any>(id))
        change(context, id, ContentValues().apply { put("turn", ((photo(id)?.turn ?: 0) + 90) % 360) })
    }

    /** The photos the app has not yet looked at for the point that stays in sight. Videos are not looked at. */
    fun unfocused(context: Context): List<Photo> {
        val ids = ArrayList<Long>()
        db(context).rawQuery("SELECT id FROM photos WHERE focus_set = 0 AND video = 0", null).use { c -> while (c.moveToNext()) ids += c.getLong(0) }
        return ids.mapNotNull { photo(it) }
    }

    /** The photos whose place was not read yet. */
    fun unplaced(context: Context): List<Photo> {
        val ids = ArrayList<Long>()
        db(context).rawQuery("SELECT id FROM photos WHERE placed = 0", null).use { c -> while (c.moveToNext()) ids += c.getLong(0) }
        return ids.mapNotNull { photo(it) }
    }

    class Place(val id: Long, val lat: Double?, val lon: Double?, val offset: Int?)

    fun storePlaces(context: Context, batch: List<Place>) {
        if (batch.isEmpty()) return
        val db = db(context)
        db.beginTransaction()
        try {
            batch.forEach { db.update("photos", ContentValues().apply { put("lat", it.lat); put("lon", it.lon); put("zone", it.offset); put("placed", 1) }, "id = ?", arrayOf(it.id.toString())) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        load(context)
    }

    /** The photos of the system's index that gave no coordinates are read again: the system hides them until it is allowed to tell. */
    fun placeAgain(context: Context) {
        db(context).execSQL("UPDATE photos SET placed = 0 WHERE lat IS NULL AND uri LIKE 'content://media/%'")
    }

    class Point(val id: Long, val x: Float, val y: Float)

    /** Writes the points the app found; a point set by hand in the meantime stays. */
    fun storeFocus(context: Context, batch: List<Point>) {
        if (batch.isEmpty()) return
        val db = db(context)
        db.beginTransaction()
        try {
            batch.forEach { db.execSQL("UPDATE photos SET focus_x = ?, focus_y = ?, focus_set = 1 WHERE id = ? AND focus_set = 0", arrayOf<Any>(it.x.toDouble(), it.y.toDouble(), it.id)) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        load(context)
    }

    fun setComment(context: Context, id: Long, comment: String) = change(context, id, ContentValues().apply { put("comment", comment.trim()) })

    fun setFocus(context: Context, id: Long, x: Float, y: Float) =
        change(context, id, ContentValues().apply { put("focus_x", x.coerceIn(0f, 1f).toDouble()); put("focus_y", y.coerceIn(0f, 1f).toDouble()); put("focus_set", 2) })

    /** Takes photos out of the diary: those whose files are gone, and those removed by hand. They stay seen. */
    fun remove(context: Context, ids: Collection<Long>) {
        if (ids.isEmpty()) return
        val db = db(context)
        db.beginTransaction()
        try {
            ids.forEach { db.delete("photos", "id = ?", arrayOf(it.toString())); db.delete("notes", "photo = ?", arrayOf(it.toString())) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        load(context)
    }
}
