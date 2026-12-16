package shiroikuma.hyakumanshunkan.diary

/** What a book holds, decided photo by photo. Pure Kotlin. */
object BookRule {
    const val ALL = 0
    const val NOTE = 1
    const val DIRECTORY = 2
    const val RANGE = 3
    const val ON_THIS_DAY = 4
    const val SEARCH = 8
    const val DATE = 9

    /**
     * Whether a photo lying in [dir], taken at [taken] (wall clock as if UTC) and carrying [notes],
     * belongs to a book of [kind] with [arg]: the note's number, the directory, or "first day|last
     * day" counted from 1970-01-01. [month] and [day] are today's, for the book of this day.
     */
    fun holds(kind: Int, arg: String, dir: String, taken: Long, notes: Set<Int>, month: Int, day: Int): Boolean = when (kind) {
        NOTE -> arg.toIntOrNull()?.let { it in notes } ?: false
        DIRECTORY -> dir == arg || dir.startsWith("$arg/")
        RANGE -> {
            val days = arg.split('|').mapNotNull { it.toLongOrNull() }
            days.size == 2 && Math.floorDiv(taken, Diary.DAY_MS) in days[0]..days[1]
        }
        ON_THIS_DAY -> {
            val date = java.time.LocalDate.ofEpochDay(Math.floorDiv(taken, Diary.DAY_MS))
            date.monthValue == month && date.dayOfMonth == day
        }
        DATE -> arg.toLongOrNull() == Math.floorDiv(taken, Diary.DAY_MS)
        // What a search finds is not decided here, but by the search itself (Seek).
        SEARCH -> false
        else -> true
    }

    /**
     * The photos of a remembered page, in their order, each with the shape it had when the page
     * was remembered — so that the page is laid out as it was even when a photo was turned since,
     * and a photo that left the diary keeps its place, empty. Without remembered shapes (a page
     * remembered by an early build) a photo has its present shape, and one that is gone is left out.
     */
    fun keptPicks(ids: List<Long>, aspects: List<Float>, shotOf: (Long) -> Shot?): List<Shot> = ids.mapIndexedNotNull { i, id ->
        val now = shotOf(id)
        val aspect = aspects.getOrNull(i)?.takeIf { it > 0f } ?: now?.aspect ?: return@mapIndexedNotNull null
        Shot(id, now?.taken ?: 0L, aspect)
    }
}

/** Bringing the index of a backup into the present one, photo by photo. Pure Kotlin. */
object IndexMerge {
    /**
     * [local] says which file the diary holds under which id; [backup] is the backup's photos as
     * id and file. Returns which of the backup's ids are which of ours already, and which of its
     * photos the diary does not hold. A file named twice in the backup is taken once.
     */
    fun photos(local: Map<String, Long>, backup: List<Pair<Long, String>>): Pair<Map<Long, Long>, List<Long>> {
        val same = HashMap<Long, Long>()
        val fresh = ArrayList<Long>()
        val taken = HashSet<String>()
        backup.forEach { (id, file) ->
            val ours = local[file]
            if (ours != null) same[id] = ours else if (taken.add(file)) fresh += id
        }
        return same to fresh
    }

    /** A list of the backup's photo ids as ours, with what goes along with each ([along], same length) — those without a counterpart dropped from both. */
    fun <T> mapped(ids: List<Long>, along: List<T>, map: Map<Long, Long>): Pair<List<Long>, List<T>> {
        val outIds = ArrayList<Long>()
        val outAlong = ArrayList<T>()
        ids.forEachIndexed { i, id ->
            val ours = map[id] ?: return@forEachIndexed
            outIds += ours
            along.getOrNull(i)?.let { outAlong += it }
        }
        return outIds to outAlong
    }
}
