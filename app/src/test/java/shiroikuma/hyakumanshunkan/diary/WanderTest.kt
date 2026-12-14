package shiroikuma.hyakumanshunkan.diary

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
        assertTrue(Wander.onThisDay(days, LocalDate.of(2026, 12, 12)) in listOf(day(2024, 12, 12), day(2025, 12, 12)))
    }

    @Test fun onThisDayIsTheSameDayAllDayAndAnotherYearOnAnotherDay() {
        val days = (2010..2026).flatMap { year -> (1..28).map { day(year, 12, it) } }
        val today = LocalDate.of(2026, 12, 12)
        repeat(5) { assertEquals(Wander.onThisDay(days, today), Wander.onThisDay(days, today)) }
        // Over four weeks the years come by turns.
        assertTrue((1..28).map { LocalDate.ofEpochDay(Wander.onThisDay(days, LocalDate.of(2026, 12, it))!!).year }.distinct().size > 5)
    }

    @Test fun aYearWithPhotosOnTheVeryDateComesFirst() {
        // 2020 to 2024 have only the 3rd, 2025 has the 12th itself.
        val days = (2020..2024).map { day(it, 12, 3) } + day(2025, 12, 12) + day(2026, 12, 12)
        assertEquals(day(2025, 12, 12), Wander.onThisDay(days, LocalDate.of(2026, 12, 12)))
        // Without such a year, one of the earlier days.
        assertTrue(Wander.onThisDay(days, LocalDate.of(2026, 12, 5)) in (2020..2024).map { day(it, 12, 3) })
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

    @Test fun withoutAnEarlierYearThisYearsDay() {
        val days = listOf(day(2026, 3, 1), day(2026, 7, 9), day(2026, 12, 20))
        // The last day before today's date that has photos — the same at every start, and not the day "Surprise" draws.
        assertEquals(day(2026, 7, 9), Wander.onThisDay(days, LocalDate.of(2026, 12, 12)))
        // Every photo lies after today: the diary's first day.
        assertEquals(day(2026, 3, 1), Wander.onThisDay(days, LocalDate.of(2026, 1, 5)))
        assertNull(Wander.onThisDay(emptyList(), LocalDate.of(2026, 12, 12)))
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

    private val brno = 49.1951 to 16.6068
    private val vary = 50.2319 to 12.8720
    private val olomouc = 49.5938 to 17.2509
    private fun at(day: Long, place: Pair<Double, Double>, count: Int = 8) = (1..count).map { Journeys.Spot(day, place.first, place.second, 60) }
    private fun journeys(spots: List<Journeys.Spot>) = Journeys.find(spots, prague.first, prague.second, 50.0, pragueOffset)

    @Test fun twoVisitsOnTwoSidesOfHomeAreTwoJourneys() {
        // Brno on one day, Karlovy Vary on the next: home lies on the way.
        assertEquals(listOf(Journeys.Journey(30, 30, 8), Journeys.Journey(31, 31, 8)), journeys(at(30, brno) + at(31, vary)))
        // Brno and then Olomouc, further the same way: one journey.
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), journeys(at(30, brno) + at(31, olomouc)))
        // Vienna and then Salzburg, each far from home but not across it.
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), journeys(at(30, 48.2082 to 16.3738) + at(31, 47.8095 to 13.0550)))
        // Dresden and then Rome: home lies on the way, but Rome is no visit of a day.
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), journeys(at(30, 51.0504 to 13.7373) + at(31, 41.9028 to 12.4964)))
    }

    @Test fun atHomeAnotherPlaceIsAnotherJourneyHoweverFewItsPhotos() {
        fun inLand(spots: List<Journeys.Spot>) = Journeys.find(spots, prague.first, prague.second, 50.0, pragueOffset, homeland = { lat, _ -> lat > 48.6 })
        // Brno and then Olomouc, both in the home country.
        assertEquals(listOf(Journeys.Journey(30, 30, 8), Journeys.Journey(31, 31, 8)), inLand(at(30, brno) + at(31, olomouc)))
        // Three photos on the second day are a journey too, and three on the first.
        assertEquals(listOf(Journeys.Journey(30, 30, 8), Journeys.Journey(31, 31, 3)), inLand(at(30, brno) + at(31, vary, 3)))
        assertEquals(listOf(Journeys.Journey(30, 30, 3), Journeys.Journey(31, 31, 8)), inLand(at(30, brno, 3) + at(31, vary)))
        // Two days in one place stay one journey, and so do Vienna and Salzburg abroad.
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), inLand(at(30, brno) + at(31, 49.21 to 16.62)))
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), inLand(at(30, 48.2082 to 16.3738) + at(31, 47.8095 to 13.0550)))
        // A lone day with three photos is still none.
        assertTrue(inLand(at(30, brno, 3)).isEmpty())
    }

    @Test fun aJourneyGoesFromItsFirstPhotoAwayToItsLast() {
        fun spot(day: Long, hour: Int, place: Pair<Double, Double>) = Journeys.Spot(day, place.first, place.second, 60, day * 86_400_000L + hour * 3_600_000L)
        // Breakfast at home, eight photos in Brno from 10 to 17 on one day and two the next morning, and the evening at home.
        val spots = listOf(spot(30, 7, prague)) + (10..17).map { spot(30, it, brno) } + listOf(spot(31, 9, brno), spot(31, 10, brno), spot(31, 20, prague))
        val found = journeys(spots).single()
        assertEquals(30L to 31L, found.first to found.last)
        assertEquals(30 * 86_400_000L + 10 * 3_600_000L, found.from)
        assertEquals(31 * 86_400_000L + 10 * 3_600_000L, found.to)
    }

    @Test fun aPhotoAtHomeBetweenTwoDaysAwayPartsThem() {
        // The evening of the first day at home.
        assertEquals(listOf(Journeys.Journey(30, 30, 8), Journeys.Journey(31, 31, 8)), journeys(at(30, brno) + at(30, prague, 2) + at(31, olomouc)))
        // The morning of the second day at home.
        assertEquals(listOf(Journeys.Journey(30, 30, 8), Journeys.Journey(31, 31, 8)), journeys(at(30, brno) + at(31, prague, 2) + at(31, olomouc)))
        // A photo without coordinates, its clock set as at home, parts nothing.
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), journeys(at(30, brno) + Journeys.Spot(31, null, null, 60) + at(31, olomouc)))
        // Setting out from home and coming back there are part of one journey.
        assertEquals(listOf(Journeys.Journey(30, 31, 16)), journeys(at(30, prague, 2) + at(30, brno) + at(31, olomouc) + at(31, prague, 2)))
    }
}
