package shiroikuma.hyakumanshunkan.diary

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
     * Today's date in an earlier year as [yearDays] has it. Which year is told by [today] alone, so
     * that it is the same day from morning to night, however often the book is opened, and
     * another year tomorrow; a year that has photos on the very date comes before one that only
     * has an earlier day. A diary without an earlier year gives this year's — today, or the last
     * day before it that has photos — and one whose photos all lie after today its first day:
     * never a day drawn by chance, which is [anyDay]'s to give. Null for an empty diary.
     */
    fun onThisDay(days: Collection<Long>, today: LocalDate): Long? {
        val years = yearDays(days, today)
        val earlier = years.filter { it.first < today.year }
        if (earlier.isEmpty()) return years.lastOrNull()?.second ?: days.minOrNull()
        val exact = earlier.filter { (year, day) ->
            val month = java.time.YearMonth.of(year, today.monthValue)
            day == month.atDay(minOf(today.dayOfMonth, month.lengthOfMonth())).toEpochDay()
        }
        val from = exact.ifEmpty { earlier }
        return from[Random(today.toEpochDay() * -0x61c8864680b583ebL).nextInt(from.size)].second
    }

    /** Any day of [days], by [seed]. */
    fun anyDay(days: Collection<Long>, seed: Long): Long? = days.sorted().let { if (it.isEmpty()) null else it[Random(seed xor 0x6A09E667F3BCC909L).nextInt(it.size)] }

    /** How many photos each month holds, as [Diary.monthOf] counts months, oldest first. */
    fun perMonth(days: Map<Long, Int>): List<Pair<Long, Int>> = days.entries.groupBy({ Diary.monthOf(it.key) }, { it.value }).map { it.key to it.value.sum() }.sortedBy { it.first }
}

/** Journeys: the days away from home, found from where and in which zone the photos were taken. Pure Kotlin. */
object Journeys {
    /** What a photo says of its place: the day it was taken on, its coordinates where it has some, and its clock's distance from UTC in minutes where it wrote that down. */
    class Spot(val day: Long, val lat: Double?, val lon: Double?, val offset: Int?,
        /** When it was taken, as the diary counts time. */
        val at: Long = 0L)

    /** A journey: its first and its last day, and how many photos were taken away from home on it. */
    data class Journey(val first: Long, val last: Long, val photos: Int,
        /** When its first and its last photo away from home were taken: the journey is what lies between them, not the whole of its days. */
        val from: Long = 0L, val to: Long = 0L)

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

    /** What one day's photos say: how many were taken away and at home, how the day began and ended, and where its first and last photo away were taken. */
    private class Day {
        var away = 0
        var home = 0
        var firstAway = 0L
        var lastAway = 0L
        var beganHome: Boolean? = null
        var endedHome = false
        var firstPlace: Pair<Double, Double>? = null
        var lastPlace: Pair<Double, Double>? = null
    }

    /**
     * The journeys in [spots], which come in the order they were taken in. A day is away when more
     * of its photos say "away" than "home". A journey begins on a day away and goes on over days
     * that say nothing and over up to [gap] days without photos; a day at home ends it. One day
     * counts only with [few] photos or more.
     *
     * Two days away, one after the other, are two journeys where home was come back to between
     * them: the first ended with a photo taken at home, or the second began with one — or home lies on
     * the way from the one place to the other, both within [reach] kilometres of it, as with a
     * visit to the east on one day and one to the west on the next. In the home country, which
     * [homeland] tells of a place, another place is another journey: the two days are parted
     * where the second begins more than [apart] kilometres from where the first ended. What is
     * parted so is a journey however few its photos.
     */
    fun find(
        spots: List<Spot>, homeLat: Double, homeLon: Double, radius: Double, homeOffset: (Long) -> Int, gap: Int = 3, few: Int = 8, reach: Double = 350.0,
        apart: Double = 30.0, homeland: (Double, Double) -> Boolean = { _, _ -> false },
    ): List<Journey> {
        val days = java.util.TreeMap<Long, Day>()
        spots.forEach { spot ->
            val day = days.getOrPut(spot.day) { Day() }
            val isAway = away(spot, homeLat, homeLon, radius, homeOffset) ?: return@forEach
            if (isAway) { if (day.away == 0) day.firstAway = spot.at; day.lastAway = spot.at; day.away++ } else day.home++
            // How a day began and ended is told by coordinates alone: a clock set as at home says little within the country.
            if (spot.lat == null || spot.lon == null) return@forEach
            if (day.beganHome == null) day.beganHome = !isAway
            day.endedHome = !isAway
            if (isAway) {
                if (day.firstPlace == null) day.firstPlace = spot.lat to spot.lon
                day.lastPlace = spot.lat to spot.lon
            }
        }
        fun homeBetween(from: Pair<Double, Double>?, to: Pair<Double, Double>?): Boolean {
            if (from == null || to == null) return false
            val a = km(from.first, from.second, homeLat, homeLon)
            val b = km(homeLat, homeLon, to.first, to.second)
            val straight = km(from.first, from.second, to.first, to.second)
            return a <= reach && b <= reach && straight > radius && a + b < straight * 1.3
        }
        fun elsewhere(from: Pair<Double, Double>?, to: Pair<Double, Double>?): Boolean =
            from != null && to != null && km(from.first, from.second, to.first, to.second) > apart && homeland(from.first, from.second) && homeland(to.first, to.second)
        val found = ArrayList<Journey>()
        // Whether the journey that is open was parted from the one before it.
        var parted = false
        var first = -1L
        var last = -1L
        var before = -1L
        var photos = 0
        var from = 0L
        var to = 0L
        var endedHome = false
        var place: Pair<Double, Double>? = null
        fun close(part: Boolean = false) {
            if (first >= 0 && (last > first || photos >= few || part || parted)) found += Journey(first, last, photos, from, to)
            first = -1; photos = 0; parted = part
        }
        days.forEach { (day, d) ->
            val isAway = d.away > d.home
            val isHome = d.home > 0 && !isAway
            if (first >= 0 && (isHome || day - before > gap + 1)) close()
            if (isAway) {
                if (first >= 0 && (endedHome || d.beganHome == true || homeBetween(place, d.firstPlace) || elsewhere(place, d.firstPlace))) close(part = true)
                if (first < 0) { first = day; from = d.firstAway }
                last = day; photos += d.away; to = d.lastAway
                endedHome = d.endedHome
                place = d.lastPlace
            }
            before = day
        }
        close()
        return found
    }
}
