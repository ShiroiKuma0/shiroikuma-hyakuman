package shiroikuma.hyakuman.diary

import java.time.LocalDate
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Where a book opens when the diary chooses the day. Pure Kotlin. Days are counted from 1970-01-01. */
object Wander {
    /**
     * [today]'s date in every year of the diary up to this one, as year and day: where a year has no
     * photo on that date, the last day before it that has some — so a day without photos still
     * has its "on this day". A day that two years fall back to stands once, for the earlier year;
     * a year with nothing at or before its date has none. Oldest first.
     */
    fun yearDays(days: Collection<Long>, today: LocalDate): List<Pair<Int, Long>> {
        val sorted = java.util.TreeSet(days)
        if (sorted.isEmpty()) return emptyList()
        val found = ArrayList<Pair<Int, Long>>()
        for (year in LocalDate.ofEpochDay(sorted.first()).year..today.year) {
            // The 29th of February is the 28th in the other years.
            val month = java.time.YearMonth.of(year, today.monthValue)
            val day = sorted.floor(month.atDay(minOf(today.dayOfMonth, month.lengthOfMonth())).toEpochDay()) ?: continue
            if (found.none { it.second == day }) found += year to day
        }
        return found
    }

    /**
     * Today's date in an earlier year as [yearDays] has it, one of them by [seed]. A diary without
     * an earlier year gives this year's — today, or the last day before it that has photos — and
     * one whose photos all lie after today its first day: always the same day, never one drawn
     * by chance, which is [anyDay]'s to give. Null for an empty diary.
     */
    fun onThisDay(days: Collection<Long>, today: LocalDate, seed: Long): Long? {
        val years = yearDays(days, today)
        val earlier = years.filter { it.first < today.year }
        return if (earlier.isNotEmpty()) earlier[Random(seed).nextInt(earlier.size)].second else years.lastOrNull()?.second ?: days.minOrNull()
    }

    /** Any day of [days], by [seed]. */
    fun anyDay(days: Collection<Long>, seed: Long): Long? = days.sorted().let { if (it.isEmpty()) null else it[Random(seed xor 0x6A09E667F3BCC909L).nextInt(it.size)] }

    /** How many photos each month holds, as [Diary.monthOf] counts months, oldest first. */
    fun perMonth(days: Map<Long, Int>): List<Pair<Long, Int>> = days.entries.groupBy({ Diary.monthOf(it.key) }, { it.value }).map { it.key to it.value.sum() }.sortedBy { it.first }
}

/** Journeys: the days away from home, found from where and in which zone the photos were taken. Pure Kotlin. */
object Journeys {
    /** What a photo says of its place: the day it was taken on, its coordinates where it has some, and its clock's distance from UTC in minutes where it wrote that down. */
    class Spot(val day: Long, val lat: Double?, val lon: Double?, val offset: Int?)

    /** A journey: its first and its last day, and how many photos were taken away from home on it. */
    data class Journey(val first: Long, val last: Long, val photos: Int)

    /** Kilometres between two places on the globe. */
    fun km(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val a = sin(Math.toRadians(lat2 - lat1) / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(Math.toRadians(lon2 - lon1) / 2).pow(2)
        return 2 * 6371.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * Whether a photo was taken away from home: further than [radius] kilometres from it, or —
     * where it has no coordinates — by a clock that is not home's ([homeOffset] gives home's
     * distance from UTC in minutes on a day). Null where the photo says neither.
     */
    fun away(spot: Spot, homeLat: Double, homeLon: Double, radius: Double, homeOffset: (Long) -> Int): Boolean? = when {
        spot.lat != null && spot.lon != null -> km(spot.lat, spot.lon, homeLat, homeLon) > radius
        spot.offset != null -> spot.offset != homeOffset(spot.day)
        else -> null
    }

    /**
     * The journeys in [spots]. A day is away when more of its photos say "away" than "home". A
     * journey begins on a day away and goes on over days that say nothing and over up to [gap]
     * days without photos; a day at home ends it. One day counts only with [few] photos or more.
     */
    fun find(spots: List<Spot>, homeLat: Double, homeLon: Double, radius: Double, homeOffset: (Long) -> Int, gap: Int = 3, few: Int = 8): List<Journey> {
        val counts = java.util.TreeMap<Long, IntArray>()
        spots.forEach { spot ->
            val day = counts.getOrPut(spot.day) { IntArray(2) }
            when (away(spot, homeLat, homeLon, radius, homeOffset)) { true -> day[0]++; false -> day[1]++; null -> {} }
        }
        val found = ArrayList<Journey>()
        var first = -1L
        var last = -1L
        var before = -1L
        var photos = 0
        fun close() {
            if (first >= 0 && (last > first || photos >= few)) found += Journey(first, last, photos)
            first = -1; photos = 0
        }
        counts.forEach { (day, c) ->
            val isAway = c[0] > c[1]
            val isHome = c[1] > 0 && !isAway
            if (first >= 0 && (isHome || day - before > gap + 1)) close()
            if (isAway) { if (first < 0) first = day; last = day; photos += c[0] }
            before = day
        }
        close()
        return found
    }
}
