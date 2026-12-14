package shiroikuma.hyakumanshunkan.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import shiroikuma.hyakumanshunkan.sk.SkRole

/**
 * What a page shows of its day. Each part has its switch on the UI page, under "Pages"; all are on
 * until one is turned off. The colours and sizes of the parts stay where they were.
 */
object Shown {
    const val HEADING = "show_heading"
    const val DAY = "show_day"
    const val WEEKDAY = "show_weekday"
    const val MONTH = "show_month"
    const val YEAR = "show_year"
    const val TIME = "show_time"
    const val COUNT = "show_count"
    const val NOTE = "show_note"

    val heading: Boolean get() = AppState.bool(HEADING, true)
    val day: Boolean get() = AppState.bool(DAY, true)
    val weekday: Boolean get() = AppState.bool(WEEKDAY, true)
    val month: Boolean get() = AppState.bool(MONTH, true)
    val year: Boolean get() = AppState.bool(YEAR, true)
    val time: Boolean get() = AppState.bool(TIME, true)
    val count: Boolean get() = AppState.bool(COUNT, true)
    val note: Boolean get() = AppState.bool(NOTE, true)
}

/** A line beside the day's number: its words, its size and line height as parts of the date's size, and how it is written. */
class CaptionLine(val text: String, val size: Float, val height: Float, val bold: Boolean, val role: SkRole)

/** What a page and the viewer write about a moment, in the app's language and on the 24-hour clock. */
object Captions {
    /** A photo's time is the wall clock of its place, kept as if that clock showed UTC. */
    fun at(taken: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(taken), ZoneOffset.UTC)

    private fun japanese(locale: Locale) = locale.language == "ja"

    fun monthNumber(taken: Long): String = at(taken).monthValue.toString()

    fun monthName(taken: Long, locale: Locale): String =
        if (japanese(locale)) "月" else at(taken).month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }

    fun year(taken: Long, locale: Locale): String = at(taken).year.toString() + if (japanese(locale)) "年" else ""

    fun weekday(taken: Long, locale: Locale): String = at(taken).dayOfWeek.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }

    fun date(taken: Long, locale: Locale): String = at(taken).format(DateTimeFormatter.ofPattern(when (locale.language) {
        "ja" -> "M月d日"
        "cs" -> "d. MMMM"
        else -> "MMM d"
    }, locale))

    /** "2026", "2026年". */
    fun yearOnly(year: Int, locale: Locale): String = year.toString() + if (japanese(locale)) "年" else ""

    /** A month for a small pill: "Dec", "pro", "12月". */
    fun monthShort(month: Int, locale: Locale): String =
        if (japanese(locale)) "${month}月" else java.time.Month.of(month).getDisplayName(TextStyle.SHORT_STANDALONE, locale).trimEnd('.').replaceFirstChar { it.titlecase(locale) }

    fun dayNumber(taken: Long): String = at(taken).dayOfMonth.toString()

    /** "December 2026", "prosinec 2026", "2026年12月". */
    fun monthYear(taken: Long, locale: Locale): String = at(taken).format(DateTimeFormatter.ofPattern(when (locale.language) {
        "ja" -> "yyyy年M月"
        "cs" -> "LLLL yyyy"
        else -> "MMMM yyyy"
    }, locale))

    /** The month and the year of a page's caption, as far as [Shown] has them: "December 2026", "December", "2026", "". */
    fun monthYearShown(taken: Long, locale: Locale): String = when {
        Shown.month && Shown.year -> monthYear(taken, locale)
        Shown.month -> if (japanese(locale)) monthNumber(taken) + "月" else monthName(taken, locale).let { if (locale.language == "cs") it.lowercase(locale) else it }
        Shown.year -> year(taken, locale)
        else -> ""
    }

    /**
     * The lines beside the day's number on a page of a day: weekday, month and year, and the hours —
     * the one photo's time ([single]), or from when to when. Only what [Shown] has.
     */
    fun dayLines(start: Long, first: Long, last: Long, single: Long?, locale: Locale): List<CaptionLine> = buildList {
        if (Shown.weekday) add(CaptionLine(weekday(start, locale), 0.72f, 0.8f, true, SkRole.PAGE_WEEKDAY))
        monthYearShown(start, locale).takeIf { it.isNotEmpty() }?.let { add(CaptionLine(it, 0.56f, 0.64f, false, SkRole.PAGE_WEEKDAY)) }
        if (Shown.time) add(CaptionLine(if (single != null) time(single) else times(first, last), 0.72f, 0.8f, false, SkRole.PAGE_TIME))
    }

    /** From one day to another, both counted from 1970-01-01: "Dec 9 – Dec 12 2026", "9. prosince – 12. prosince 2026", "2026年 12月9日 – 12月12日". */
    fun span(first: Long, last: Long, locale: Locale): String {
        val a = first * 86_400_000L
        val b = last * 86_400_000L
        val days = if (first == last) date(a, locale) else date(a, locale) + " – " + date(b, locale)
        return if (japanese(locale)) year(b, locale) + " " + days else days + " " + year(b, locale)
    }

    fun fullDate(taken: Long, locale: Locale): String = at(taken).format(DateTimeFormatter.ofPattern(when (locale.language) {
        "ja" -> "yyyy年M月d日 EEEE"
        "cs" -> "EEEE d. MMMM yyyy"
        else -> "EEEE, MMMM d, yyyy"
    }, locale))

    fun time(taken: Long): String = at(taken).format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))

    /** "10:53" for one moment, "10:53 – 11:36" for a span. */
    fun times(first: Long, last: Long): String = if (time(first) == time(last)) time(first) else time(minOf(first, last)) + " – " + time(maxOf(first, last))
}

/** The app's language as the screen is drawn in it. */
@Composable
fun appLocale(): Locale = LocalConfiguration.current.locales[0]
