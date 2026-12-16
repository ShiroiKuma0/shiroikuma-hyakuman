package shiroikuma.hyakumanshunkan.seek

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LookupTest {
    /** The colours: the hue bins as given, the levels even. */
    private fun colours(hues: Map<Int, Float> = emptyMap(), levels: FloatArray = FloatArray(6) { 1f / 6 }): FloatArray =
        FloatArray(12) { hues[it] ?: 0f } + levels

    private val hawaii = Where(listOf("Honolulu", "ホノルル"), listOf("Hawaii", "Havaj", "ハワイ"), "US")

    private fun facts(things: IntArray = IntArray(0), faces: FaceRead? = null, where: Where? = null, hues: Map<Int, Float> = mapOf(7 to 1f), comment: String = "", levels: FloatArray = FloatArray(6) { 1f / 6 }) =
        Facts("IMG_20251128_212800.jpg", comment, 1764365280000L /* 2025-11-28 21:28 */, things, colours(hues, levels), faces, where)

    private fun finds(query: String, f: Facts): Boolean =
        Lookup.matches(Lookup.query(query), Lookup.of(f) { code -> if (code == "US") listOf("United States", "アメリカ合衆国", "Spojené státy") else emptyList() })

    @Test fun foldTakesTheOkinaAndDiacriticsAway() {
        assertEquals("hawaii", Lookup.fold("Hawaiʻi"))
        assertEquals("zluta", Lookup.fold("Žlutá"))
        assertEquals("ハワイ", Lookup.fold("ハワイ"))
    }

    @Test fun thingsInEveryLanguage() {
        val dog = facts(intArrayOf(16))
        assertTrue(finds("dog", dog)); assertTrue(finds("犬", dog)); assertTrue(finds("pes", dog)); assertTrue(finds("puppy", dog))
        assertTrue(finds("animal", dog)); assertTrue(finds("zvíře", dog))
        assertFalse(finds("cat", dog))
    }

    @Test fun aShortWordIsNotTheBeginningOfAnother() {
        assertFalse(finds("car", facts(intArrayOf(51))))  // carrot
        assertTrue(finds("carr", facts(intArrayOf(51))))
    }

    @Test fun placesAndCountries() {
        val f = facts(where = hawaii)
        assertTrue(finds("Hawaiʻi", f)); assertTrue(finds("havaj", f)); assertTrue(finds("ハワイ", f)); assertTrue(finds("honolulu", f))
        assertTrue(finds("United States", f)); assertTrue(finds("アメリカ", f))
        assertFalse(finds("Praha", f))
    }

    @Test fun colours() {
        assertTrue(finds("blue", facts())); assertTrue(finds("modrá", facts())); assertTrue(finds("青", facts()))
        assertFalse(finds("red", facts()))
        assertTrue(finds("red", facts(hues = mapOf(0 to 0.6f, 7 to 0.4f))))
        assertTrue(finds("grey", facts(hues = emptyMap())))
    }

    @Test fun faces() {
        val smiling = facts(faces = FaceRead(2, 0, 0.8f))
        assertTrue(finds("smile", smiling)); assertTrue(finds("笑顔", smiling)); assertTrue(finds("úsměv", smiling))
        assertFalse(finds("smile", facts(faces = FaceRead(1, 1, 0.1f))))
        assertTrue(finds("eyes closed", facts(faces = FaceRead(1, 1, 0.1f))))
    }

    @Test fun datesAndNames() {
        val f = facts()
        assertTrue(finds("2025", f)); assertTrue(finds("2025-11", f)); assertTrue(finds("2025-11-28", f))
        assertTrue(finds("November", f)); assertTrue(finds("listopad", f)); assertTrue(finds("11月", f)); assertTrue(finds("friday", f))
        assertFalse(finds("2024", f))
        assertTrue(finds("IMG_2025", f))
    }

    @Test fun peopleAndWhatWasWritten() {
        assertTrue(finds("people", facts(intArrayOf(0)))); assertTrue(finds("人", facts(intArrayOf(0)))); assertTrue(finds("lidé", facts(intArrayOf(0))))
        assertFalse(finds("animal", facts(intArrayOf(0))))
        assertTrue(finds("birthday", facts(comment = "Grandma's birthday")))
        assertFalse(finds("birthday", facts()))
    }

    @Test fun darkAndBright() {
        assertTrue(finds("dark", facts(hues = emptyMap(), levels = floatArrayOf(0.5f, 0.2f, 0.1f, 0.1f, 0.1f, 0f))))
        assertFalse(finds("bright", facts(hues = emptyMap(), levels = floatArrayOf(0.5f, 0.2f, 0.1f, 0.1f, 0.1f, 0f))))
        assertTrue(finds("bright", facts(hues = emptyMap(), levels = floatArrayOf(0f, 0f, 0.1f, 0.1f, 0.3f, 0.5f))))
    }

    @Test fun nothingReadIsNoColour() {
        val f = Facts("IMG_1.jpg", "", 0L, IntArray(0), FloatArray(0), null, null)
        assertFalse(finds("grey", f)); assertFalse(finds("dark", f))
    }

    @Test fun aNameGivenIsAWord() {
        val f = Facts("IMG_1.jpg", "", 0L, IntArray(0), FloatArray(0), null, null, names = listOf("Hanako", "Grandma's kitchen", "花子"))
        assertTrue(finds("hanako", f)); assertTrue(finds("kitchen grandma", f)); assertTrue(finds("花子", f)); assertFalse(finds("taro", f))
    }

    @Test fun measuredColours() {
        val blue = Colours.of(IntArray(100) { 0x2040E0 })
        assertEquals(1f, blue[8] + blue[7], 0.001f)
        val grey = Colours.of(IntArray(100) { 0x808080 })
        assertEquals(0f, grey.take(12).sum(), 0.001f)
    }

    @Test fun everyWordMustMatch() {
        val f = facts(intArrayOf(16), where = hawaii)
        assertTrue(finds("dog Hawaii", f))
        assertFalse(finds("cat Hawaii", f))
    }

    @Test fun nearestPlace() {
        val text = "R\tUS.HI\tHawaii|ハワイ\nR\tCZ.52\tHlavní město Praha|Prague\n" +
            "P\t213069\t-1578583\tUS\tHI\tHonolulu|ホノルル\nP\t500880\t144208\tCZ\t52\tPraha|Prague|プラハ\n"
        val places = Atlas.read(text.reader().buffered())
        val near = places.at(21.31, -157.80)
        assertNotNull(near); assertEquals("Honolulu", near!!.place.first()); assertEquals("US", near.country); assertEquals("Hawaii", near.region.first())
        // 60 km off: no place, but still the region and the country.
        val off = places.at(21.31, -157.25)!!
        assertTrue(off.place.isEmpty()); assertEquals("Hawaii", off.region.first())
        assertNull(places.at(0.0, 0.0))
        assertEquals("Praha", places.at(50.09, 14.42)!!.place.first())
    }
}
