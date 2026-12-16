package shiroikuma.hyakumanshunkan.seek

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelvingTest {
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()
    private var next = 1L
    private fun hits(y: Int, m: Int, d: Int, n: Int = 1) = (1..n).map { Shelving.Hit(next++, day(y, m, d)) }

    @Test fun fewPhotosStandAsDays() {
        val v = Shelving.arrange(hits(2024, 3, 1) + hits(2025, 5, 2, 3), null, null)
        assertTrue(v.volumes.all { it is Shelving.Volume.Day })
        assertEquals(2, v.volumes.size)
        assertEquals(day(2025, 5, 2), (v.volumes.first() as Shelving.Volume.Day).day)
    }

    @Test fun manyYearsStandAsYears() {
        val v = Shelving.arrange(hits(2023, 1, 1, 10) + hits(2025, 6, 1, 10), null, null)
        assertEquals(listOf(2025, 2023), v.volumes.map { (it as Shelving.Volume.Year).year })
        assertEquals(10, v.volumes.first().count)
    }

    @Test fun oneYearOpensAtItsMonths() {
        val v = Shelving.arrange(hits(2025, 1, 1, 10) + hits(2025, 6, 1, 10), null, null)
        assertEquals(2025, v.year)
        assertEquals(listOf(6, 1), v.volumes.map { (it as Shelving.Volume.Month).month })
    }

    @Test fun aYearOfFewPhotosShowsItsDays() {
        val all = hits(2023, 1, 1, 20) + hits(2025, 6, 1) + hits(2025, 7, 9)
        val v = Shelving.arrange(all, 2025, null)
        assertEquals(2025, v.year)
        assertEquals(2, v.volumes.size)
        assertTrue(v.volumes.all { it is Shelving.Volume.Day })
    }

    @Test fun oneMonthOpensAtItsDays() {
        val v = Shelving.arrange(hits(2025, 6, 1, 10) + hits(2025, 6, 2, 10) + hits(2024, 1, 1, 10), 2025, null)
        assertEquals(6, v.month)
        assertEquals(2, v.volumes.size)
    }

    @Test fun freshAndCover() {
        val a = hits(2025, 6, 1, 2)
        val b = hits(2025, 6, 3)
        val v = Shelving.arrange(a + b, null, null, fresh = setOf(a[0].id))
        val first = v.volumes.first() as Shelving.Volume.Day
        assertEquals(b[0].id, first.cover)
        assertEquals(1, v.volumes.last().fresh)
    }
}
