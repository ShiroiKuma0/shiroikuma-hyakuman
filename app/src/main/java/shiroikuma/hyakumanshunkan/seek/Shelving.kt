package shiroikuma.hyakumanshunkan.seek

import java.time.LocalDate

/**
 * What a search puts on the shelf: a book for every year of its photos, a shelf of months
 * inside a year, a shelf of days inside a month — and each day a book that opens the whole
 * diary at that day. Levels with few photos are skipped. Pure Kotlin.
 */
object Shelving {
    /** Up to this many photos, their days stand on the shelf at once. */
    const val FEW = 12

    /** A photo found: its number and its day, counted from 1970-01-01. */
    class Hit(val id: Long, val day: Long)

    /** A book of the search: how many photos, the newest of them for its cover, how many of them are new. */
    sealed class Volume(val count: Int, val cover: Long, val fresh: Int) {
        class Year(val year: Int, count: Int, cover: Long, fresh: Int) : Volume(count, cover, fresh)
        class Month(val year: Int, val month: Int, count: Int, cover: Long, fresh: Int) : Volume(count, cover, fresh)
        class Day(val day: Long, count: Int, cover: Long, fresh: Int) : Volume(count, cover, fresh)
    }

    /** The books of one level, and the year and month that level lies in, where it lies in one. */
    class View(val year: Int?, val month: Int?, val volumes: List<Volume>)

    private fun yearOf(day: Long) = LocalDate.ofEpochDay(day).year
    private fun monthOf(day: Long) = LocalDate.ofEpochDay(day).monthValue

    /** The books of [hits] at the level of [year] and [month] (null: not chosen); [fresh] are the photos that are new. Newest first. */
    fun arrange(hits: List<Hit>, year: Int?, month: Int?, fresh: Set<Long> = emptySet()): View {
        var y = year
        var m = month
        val chosen = hits.filter { (y == null || yearOf(it.day) == y) && (m == null || monthOf(it.day) == m) }
        val dayOf = hits.associate { it.id to it.day }
        fun <K> volumes(key: (Hit) -> K, make: (K, List<Hit>) -> Volume): List<Volume> =
            chosen.groupBy(key).map { (k, list) -> make(k, list) }.sortedByDescending { dayOf[it.cover] }
        fun cover(list: List<Hit>) = list.maxWith(compareBy<Hit> { it.day }.thenBy { it.id }).id
        fun freshIn(list: List<Hit>) = list.count { it.id in fresh }
        if (y == null && m == null && chosen.size > FEW) {
            val years = chosen.map { yearOf(it.day) }.distinct()
            if (years.size > 1) return View(null, null, volumes({ yearOf(it.day) }) { k, list -> Volume.Year(k, list.size, cover(list), freshIn(list)) })
            y = years.single()
        }
        if (y != null && m == null && chosen.size > FEW) {
            val months = chosen.map { monthOf(it.day) }.distinct()
            if (months.size > 1) return View(y, null, volumes({ monthOf(it.day) }) { k, list -> Volume.Month(y, k, list.size, cover(list), freshIn(list)) })
            m = months.single()
        }
        return View(y, m, volumes({ it.day }) { k, list -> Volume.Day(k, list.size, cover(list), freshIn(list)) })
    }
}
