package shiroikuma.hyakuman.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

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
