package shiroikuma.hyakumanshunkan.diary

import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryTest {
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int = 0) = LocalDateTime.of(y, mo, d, h, mi).toEpochSecond(ZoneOffset.UTC) * 1000
    private var next = 1L
    private fun shot(taken: Long, hidden: Boolean = false, pinned: Boolean = false) = Shot(next++, taken, 1.5f, hidden, pinned)

    @Test fun aDayBeginsAtItsHour() {
        val late = at(2026, 12, 9, 23, 30)
        val night = at(2026, 12, 10, 2, 15)
        val morning = at(2026, 12, 10, 9, 0)
        assertEquals(2, Diary.pages(listOf(shot(late), shot(night), shot(morning)), Period.DAY, 0, true, 5, 1).size)
        val byFour = Diary.pages(listOf(shot(late), shot(night), shot(morning)), Period.DAY, 4, false, 5, 1)
        assertEquals(listOf(2, 1), byFour.map { it.shots.size })
    }

    @Test fun weeksBeginOnMonday() {
        // 2026-12-06 is a Sunday, 2026-12-07 a Monday.
        val pages = Diary.pages(listOf(shot(at(2026, 12, 6, 12)), shot(at(2026, 12, 7, 12)), shot(at(2026, 12, 13, 12))), Period.WEEK, 0, false, 5, 1)
        assertEquals(listOf(1, 2), pages.map { it.shots.size })
        assertEquals(at(2026, 12, 7, 0), pages[1].start)
    }

    @Test fun thePickHoldsThePinnedAndNeverTheHidden() {
        val day = (0 until 30).map { shot(at(2026, 12, 9, 8, it), hidden = it == 3, pinned = it == 20) }
        for (seed in 0L..50L) {
            val page = Diary.pages(day, Period.DAY, 0, true, 5, seed).single()
            assertEquals(5, page.picks.size)
            assertEquals(29, page.shots.size)
            assertTrue(page.picks.any { it.pinned })
            assertFalse(page.picks.any { it.hidden })
            assertEquals(page.picks.sortedByDescending { it.taken }, page.picks)
        }
    }

    @Test fun thePickChangesWithTheSeedAndNotWithoutIt() {
        val day = (0 until 30).map { shot(at(2026, 12, 9, 8, it)) }
        val a = Diary.pages(day, Period.DAY, 0, true, 5, 1).single().picks
        assertEquals(a, Diary.pages(day, Period.DAY, 0, true, 5, 1).single().picks)
        assertTrue((2L..12L).any { Diary.pages(day, Period.DAY, 0, true, 5, it).single().picks != a })
    }

    @Test fun withoutAPeriodEveryPhotoIsOnAPage() {
        val all = (0 until 23).map { shot(at(2026, 12, 1 + it % 9, 8, it)) }
        val pages = Diary.pages(all, Period.NONE, 0, false, 5, 1)
        assertEquals(5, pages.size)
        assertEquals(23, pages.sumOf { it.picks.size })
    }

    @Test fun theHeadingStandsWhereTheMonthChanges() {
        val pages = Diary.pages(listOf(shot(at(2026, 11, 29, 9)), shot(at(2026, 11, 30, 9)), shot(at(2026, 12, 3, 9)), shot(at(2026, 12, 4, 9))), Period.DAY, 0, true, 5, 1)
        assertEquals(listOf(true, false, true, false), pages.map { it.heading })
    }
}
