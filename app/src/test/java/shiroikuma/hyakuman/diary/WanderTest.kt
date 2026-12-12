package shiroikuma.hyakuman.diary

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WanderTest {
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()
    private val prague = 50.0755 to 14.4378
    private val pragueOffset: (Long) -> Int = { 60 }

    @Test fun todayInEarlierYearsOnly() {
        val days = listOf(day(2024, 12, 12), day(2025, 12, 12), day(2026, 12, 12), day(2025, 12, 13))
        assertEquals(listOf(2024 to day(2024, 12, 12), 2025 to day(2025, 12, 12), 2026 to day(2026, 12, 12)), Wander.yearDays(days, LocalDate.of(2026, 12, 12)))
        repeat(20) { assertTrue(Wander.onThisDay(days, LocalDate.of(2026, 12, 12), it.toLong()) in listOf(day(2024, 12, 12), day(2025, 12, 12))) }
    }

    @Test fun aDayWithoutPhotosRollsBackToTheLastOneWithSome() {
        val days = listOf(day(2024, 12, 9), day(2024, 12, 20), day(2025, 6, 1), day(2026, 12, 10))
        // 2024: the 9th, the last before the 12th. 2025: the 1st of June. 2026: the 10th.
        assertEquals(listOf(2024 to day(2024, 12, 9), 2025 to day(2025, 6, 1), 2026 to day(2026, 12, 10)), Wander.yearDays(days, LocalDate.of(2026, 12, 12)))
        // A year with nothing of its own falls back into the year before, whose day stands once.
        assertEquals(listOf(2024 to day(2024, 12, 9)), Wander.yearDays(listOf(day(2024, 12, 9), day(2026, 12, 20)), LocalDate.of(2026, 12, 12)))
        // The 29th of February in a year that has none.
        assertEquals(listOf(2027 to day(2027, 2, 28), 2028 to day(2027, 3, 1)), Wander.yearDays(listOf(day(2027, 2, 28), day(2027, 3, 1)), LocalDate.of(2028, 2, 29)))
    }

    @Test fun withoutAnEarlierYearThisYearsDayWhateverTheSeed() {
        val days = listOf(day(2026, 3, 1), day(2026, 7, 9), day(2026, 12, 20))
        // The last day before today's date that has photos — the same at every start, and not the day "Surprise" draws.
        repeat(20) { assertEquals(day(2026, 7, 9), Wander.onThisDay(days, LocalDate.of(2026, 12, 12), it.toLong())) }
        // Every photo lies after today: the diary's first day.
        assertEquals(day(2026, 3, 1), Wander.onThisDay(days, LocalDate.of(2026, 1, 5), 5))
        assertNull(Wander.onThisDay(emptyList(), LocalDate.of(2026, 12, 12), 5))
        assertNull(Wander.anyDay(emptyList(), 1))
    }

    @Test fun monthsAreSummed() {
        val months = Wander.perMonth(mapOf(day(2026, 11, 30) to 4, day(2026, 12, 1) to 2, day(2026, 12, 9) to 3))
        assertEquals(listOf(4, 5), months.map { it.second })
    }

    @Test fun distance() {
        // Prague to Brno: about 185 km.
        assertEquals(185.0, Journeys.km(50.0755, 14.4378, 49.1951, 16.6068), 8.0)
    }

    @Test fun journeyByCoordinates() {
        val bali = -8.34 to 115.66
        val spots = ArrayList<Journeys.Spot>()
        repeat(3) { spots += Journeys.Spot(100, prague.first, prague.second, 60) }
        for (d in 103L..106L) repeat(5) { spots += Journeys.Spot(d, bali.first, bali.second, 480) }
        repeat(2) { spots += Journeys.Spot(108, prague.first, prague.second, 60) }
        assertEquals(listOf(Journeys.Journey(103, 106, 20)), Journeys.find(spots, prague.first, prague.second, 50.0, pragueOffset))
    }

    @Test fun journeyByClockAlone() {
        val spots = listOf(Journeys.Spot(10, null, null, 60), Journeys.Spot(12, null, null, 480), Journeys.Spot(13, null, null, null), Journeys.Spot(14, null, null, 480), Journeys.Spot(15, null, null, 60))
        assertEquals(listOf(Journeys.Journey(12, 14, 2)), Journeys.find(spots, prague.first, prague.second, 50.0, pragueOffset))
    }

    @Test fun oneDayNeedsPhotosAndGapsEndAJourney() {
        val far = 48.2 to 16.37
        val few = (1..3).map { Journeys.Spot(20, far.first, far.second, 60) }
        assertTrue(Journeys.find(few, prague.first, prague.second, 50.0, pragueOffset).isEmpty())
        val many = (1..8).map { Journeys.Spot(20, far.first, far.second, 60) } + (1..8).map { Journeys.Spot(40, far.first, far.second, 60) }
        assertEquals(listOf(Journeys.Journey(20, 20, 8), Journeys.Journey(40, 40, 8)), Journeys.find(many, prague.first, prague.second, 50.0, pragueOffset))
    }
}
