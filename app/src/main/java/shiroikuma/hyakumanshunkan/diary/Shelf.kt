package shiroikuma.hyakumanshunkan.diary

/** The order the books stand in on the shelf, each known by a key. Pure Kotlin. */
object ShelfOrder {
    /**
     * [natural] is the order the books stand in by themselves, [saved] the order they were put in
     * by hand. The books of [saved] that are still there keep that order; a book that came since
     * stands behind the one it follows by itself, or first where it follows none.
     */
    fun arrange(natural: List<String>, saved: List<String>): List<String> {
        if (saved.isEmpty()) return natural
        val here = natural.toHashSet()
        val out = ArrayList(saved.filter { it in here }.distinct())
        val placed = out.toHashSet()
        natural.forEachIndexed { i, key ->
            if (!placed.add(key)) return@forEachIndexed
            val before = if (i == 0) -1 else out.indexOf(natural[i - 1])
            out.add(before + 1, key)
        }
        return out
    }

    /** [list] with the one at [from] taken out and put in at [to]. */
    fun <T> moved(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || from == to) return list
        val out = ArrayList(list)
        val one = out.removeAt(from)
        out.add(to.coerceIn(0, out.size), one)
        return out
    }
}
