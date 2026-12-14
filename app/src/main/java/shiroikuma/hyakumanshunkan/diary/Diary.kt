package shiroikuma.hyakumanshunkan.diary

import kotlin.random.Random

/**
 * A photo as the diary sees it. [taken] is the wall-clock time where the photo was taken, counted
 * in milliseconds as if that clock showed UTC: the day and the hour on the page are those of the
 * place, whatever zone the phone is in.
 */
data class Shot(val id: Long, val taken: Long, val aspect: Float, val hidden: Boolean = false, val pinned: Boolean = false)

enum class Period { DAY, WEEK, NONE }

/**
 * One page of a book. [shots] is everything of its period that may be shown, oldest first;
 * [picks] is what this page shows, in the book's order; [heading] says that the month heading
 * stands above it, because the page before it belongs to another month.
 */
data class DiaryPage(val key: Long, val start: Long, val shots: List<Shot>, val picks: List<Shot>, val heading: Boolean, val seed: Long,
    /** A page remembered by an early build: its caption keeps the strip and the small letters it was saved with. */
    val plain: Boolean = false,
) {
    /** How much room the caption takes, see PageLayouter.captionStep. */
    val caption: Int get() = if (plain) 0 else shiroikuma.hyakumanshunkan.layout.PageLayouter.captionStep(seed)
}

object Diary {
    const val DAY_MS = 86_400_000L
    const val HOUR_MS = 3_600_000L

    /** The day a moment belongs to, counted from 1970-01-01, when days begin at [dayStartHour]. */
    fun dayOf(taken: Long, dayStartHour: Int): Long = Math.floorDiv(taken - dayStartHour * HOUR_MS, DAY_MS)

    /** The week a day belongs to, weeks beginning on Monday. Day 0 was a Thursday. */
    fun weekOf(day: Long): Long = Math.floorDiv(day + 3, 7L)

    /** The first day of [week]. */
    fun weekStart(week: Long): Long = week * 7 - 3

    /** Year and month of [day] as year * 12 + month - 1. */
    fun monthOf(day: Long): Long {
        val date = java.time.LocalDate.ofEpochDay(day)
        return date.year * 12L + date.monthValue - 1
    }

    /**
     * The pages of a book over [shots]. Hidden photos are on no page. With a period, a page shows
     * at most [maxPhotos] of its photos — the pinned ones first, the rest drawn by [seed] — and
     * without one every photo is on a page, [maxPhotos] to each. [shuffles] says how often a page,
     * by its key, was shuffled by hand.
     */
    fun pages(shots: List<Shot>, period: Period, dayStartHour: Int, newestFirst: Boolean, maxPhotos: Int, seed: Long, shuffles: Map<Long, Int> = emptyMap()): List<DiaryPage> {
        val max = maxPhotos.coerceIn(1, 9)
        val visible = shots.filter { !it.hidden }.sortedWith(compareBy<Shot> { it.taken }.thenBy { it.id })
        val groups: List<Pair<Long, List<Shot>>> = when (period) {
            Period.DAY -> visible.groupBy { dayOf(it.taken, dayStartHour) }.toSortedMap().map { it.key to it.value }
            Period.WEEK -> visible.groupBy { weekOf(dayOf(it.taken, dayStartHour)) }.toSortedMap().map { it.key to it.value }
            Period.NONE -> visible.chunked(max).mapIndexed { i, chunk -> i.toLong() to chunk }
        }
        val ordered = if (newestFirst) groups.asReversed() else groups
        var monthBefore = Long.MIN_VALUE
        return ordered.map { (key, all) ->
            // A page that was shuffled by hand is drawn and laid out anew, as often as it was asked for.
            val pageSeed = seed xor (key * -0x61c8864680b583ebL) xor period.ordinal.toLong() xor ((shuffles[key] ?: 0) * 0x2545F4914F6CDD1DL)
            val picks = if (period == Period.NONE) all else pick(all, max, pageSeed)
            val startDay = when (period) {
                Period.DAY -> key
                Period.WEEK -> weekStart(key)
                Period.NONE -> dayOf(all.first().taken, dayStartHour)
            }
            val month = monthOf(if (period == Period.WEEK) dayOf(all.first().taken, dayStartHour) else startDay)
            // The month stands at the head where a month begins — and, as in the original, on about one page in four besides.
            val heading = month != monthBefore || java.util.Random(pageSeed xor 0x2545F491L).nextInt(4) == 0
            monthBefore = month
            DiaryPage(key, startDay * DAY_MS, all, if (newestFirst) picks.asReversed() else picks, heading, pageSeed)
        }
    }

    /** At most [max] of [all]: the pinned first, the rest by chance; returned oldest first. */
    fun pick(all: List<Shot>, max: Int, seed: Long): List<Shot> {
        if (all.size <= max) return all
        val pinned = all.filter { it.pinned }.take(max)
        val rest = all.filter { !it.pinned }.shuffled(Random(seed)).take(max - pinned.size)
        return (pinned + rest).sortedWith(compareBy<Shot> { it.taken }.thenBy { it.id })
    }

    /** Every photo a book shows in its viewer, in the book's order. */
    fun viewerOrder(shots: List<Shot>, newestFirst: Boolean): List<Shot> {
        val sorted = shots.filter { !it.hidden }.sortedWith(compareBy<Shot> { it.taken }.thenBy { it.id })
        return if (newestFirst) sorted.asReversed() else sorted
    }
}
