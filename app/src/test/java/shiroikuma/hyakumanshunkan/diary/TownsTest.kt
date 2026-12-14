package shiroikuma.hyakumanshunkan.diary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TownsTest {
    // Sorted by latitude, as the table is.
    private val towns = Towns.parse(
        listOf(
            "35.0211\t135.7538\tJP\tKyoto\t京都市\tKjóto",
            "47.7994\t13.0440\tAT\tSalzburg\tザルツブルク\t",
            "48.2085\t16.3721\tAT\tVienna\tウィーン\tVídeň",
            "48.3069\t14.2858\tAT\tLinz\t\t",
            "49.1952\t16.6080\tCZ\tBrno\tブルノ\t",
            "50.0880\t14.4208\tCZ\tPrague\tプラハ\tPraha",
            "not a line of the table",
        ).joinToString("\n", postfix = "\n").toByteArray(),
    )
    private val kyoto = 0
    private val salzburg = 1
    private val vienna = 2
    private val linz = 3
    private val brno = 4

    private fun at(town: Int, country: String, count: Int, from: Long) = (0 until count).map { JourneyTitle.At(from + it, town, country) }

    @Test fun readsTheTable() {
        assertEquals(6, towns.size)
        assertEquals("AT", towns.country(vienna))
        assertEquals("Vienna", towns.name(vienna, "en"))
        assertEquals("ウィーン", towns.name(vienna, "ja"))
        assertEquals("Vídeň", towns.name(vienna, "cs"))
        // Without a name of its own in a language, the name as the world writes it.
        assertEquals("Linz", towns.name(linz, "ja"))
        assertEquals("Salzburg", towns.name(salzburg, "cs"))
    }

    @Test fun theTableOfTheAppIsRead() {
        val file = java.io.File("src/main/assets/places.tsv")
        org.junit.Assume.assumeTrue(file.exists())
        val all = Towns.parse(file.readBytes())
        assertEquals(file.readLines().count { it.isNotEmpty() }, all.size)
        assertEquals("Vídeň", all.name(all.nearest(48.2085, 16.3721, 30.0), "cs"))
        assertEquals("JP", all.country(all.nearest(35.0211, 135.7538, 30.0)))
        assertEquals("CZ", all.country(all.nearest(50.0755, 14.4378, JourneyTitle.COUNTRY_KM)))
    }

    @Test fun findsTheNearestTown() {
        assertEquals(vienna, towns.nearest(48.20, 16.37, 30.0))
        // Schönbrunn is Vienna's; a place between Vienna and Linz is no town's, and Austria's.
        assertEquals(vienna, towns.nearest(48.1845, 16.3122, 30.0))
        assertEquals(-1, towns.nearest(48.25, 15.30, 30.0))
        assertEquals("AT", JourneyTitle.at(towns, 0, 48.25, 15.30)!!.country)
        assertEquals(-1, JourneyTitle.at(towns, 0, 48.25, 15.30)!!.town)
        // The middle of the ocean is nowhere.
        assertNull(JourneyTitle.at(towns, 0, 0.0, -30.0))
        assertEquals(kyoto, towns.nearest(35.0, 135.75, 30.0))
    }

    @Test fun oneTownNamesTheJourney() {
        val photos = at(vienna, "AT", 80, 0) + at(linz, "AT", 20, 100)
        assertEquals(JourneyTitle.Title(listOf(vienna), emptyList()), JourneyTitle.of(photos, "CZ"))
    }

    @Test fun twoOrThreeTownsInTheOrderTheyWereComeTo() {
        val photos = at(salzburg, "AT", 40, 0) + at(vienna, "AT", 60, 100)
        assertEquals(JourneyTitle.Title(listOf(salzburg, vienna), emptyList()), JourneyTitle.of(photos, "CZ"))
    }

    @Test fun manyTownsGiveTheCountry() {
        // Four towns with a quarter each; and towns that hold less than half of the photos together.
        val four = at(salzburg, "AT", 25, 0) + at(linz, "AT", 25, 100) + at(vienna, "AT", 25, 200) + at(7, "AT", 25, 300)
        assertEquals(JourneyTitle.Title(emptyList(), listOf("AT")), JourneyTitle.of(four, "CZ"))
        val scattered = at(vienna, "AT", 30, 0) + at(-1, "AT", 70, 100)
        assertEquals(JourneyTitle.Title(emptyList(), listOf("AT")), JourneyTitle.of(scattered, "CZ"))
    }

    @Test fun severalCountriesInTheOrderTheyWereComeTo() {
        val photos = at(vienna, "AT", 30, 0) + at(8, "IT", 50, 100) + at(9, "SI", 20, 200) + at(10, "HR", 40, 300) + at(11, "HU", 2, 400)
        // The three with the most photos; Hungary, passed through, is none of them.
        assertEquals(JourneyTitle.Title(emptyList(), listOf("AT", "IT", "HR")), JourneyTitle.of(photos, "CZ"))
    }

    @Test fun theWayOutThroughTheHomeCountryDoesNotCount() {
        val photos = at(brno, "CZ", 30, 0) + at(vienna, "AT", 70, 100)
        assertEquals(JourneyTitle.Title(listOf(vienna), emptyList()), JourneyTitle.of(photos, "CZ"))
        // A few photos over the border leave a journey at home at home.
        val home = at(brno, "CZ", 95, 0) + at(vienna, "AT", 5, 100)
        assertEquals(JourneyTitle.Title(listOf(brno), emptyList()), JourneyTitle.of(home, "CZ"))
    }

    @Test fun atHomeNeverTheCountry() {
        val photos = at(12, "CZ", 10, 0) + at(brno, "CZ", 30, 100) + at(13, "CZ", 20, 200) + at(14, "CZ", 25, 300) + at(15, "CZ", 15, 400)
        assertEquals(JourneyTitle.Title(listOf(brno, 13, 14), emptyList()), JourneyTitle.of(photos, "CZ"))
        // Far from every town, and nothing names it.
        assertNull(JourneyTitle.of(at(-1, "CZ", 20, 0), "CZ"))
        assertNull(JourneyTitle.of(emptyList(), "CZ"))
    }
}
