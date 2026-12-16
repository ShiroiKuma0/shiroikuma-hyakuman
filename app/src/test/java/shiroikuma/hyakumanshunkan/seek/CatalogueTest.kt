package shiroikuma.hyakumanshunkan.seek

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogueTest {
    private fun wordsOf(mark: String): List<String> =
        if (mark.startsWith("t")) Lookup.THINGS[mark.substring(1).toInt()] else Lookup.words(Lookup.TEXT.getValue(mark))

    /** Touching a word searches for its name: every word of the name must be one the mark gives a photo. */
    @Test fun everyNameFindsItsOwnPhotos() {
        Catalogue.SECTIONS.flatMap { it.second }.forEach { e ->
            val words = wordsOf(e.mark)
            listOf(e.en, e.ja, e.cs).forEach { name ->
                assertTrue("${e.mark} “$name”", Lookup.matches(Lookup.query(name), words))
            }
        }
    }

    @Test fun everyThingStandsInOneSection() {
        val things = Catalogue.SECTIONS.flatMap { it.second }.map { it.mark }.filter { it.startsWith("t") }
        assertEquals((0..79).map { "t$it" }.sorted(), things.sorted())
        assertEquals(Catalogue.SECTIONS.flatMap { it.second }.size, Catalogue.BY_MARK.size)
    }

    @Test fun theWordsOfEveryLanguage() {
        val dog = Catalogue.spoken("t16")
        assertEquals(listOf("dog", "dogs", "puppy", "puppies"), dog[0])
        assertTrue("犬" in dog[1]); assertTrue("pes" in dog[2]); assertTrue("štěňata" in dog[2])
        assertTrue("目を閉じた" in Catalogue.spoken("closed")[1])
    }

    @Test fun aSingleJapaneseCharacterIsAWholeWord() {
        assertFalse(Lookup.hit("熊", "熊本")); assertTrue(Lookup.hit("熊", "熊"))
        assertFalse(Lookup.hit("1月", "11月")); assertTrue(Lookup.hit("アメリカ", "アメリカ合衆国"))
    }

    @Test fun marks() {
        val f = Facts("a.jpg", "", 1764365280000L /* 2025-11-28, a Friday */, intArrayOf(16), FloatArray(0), FaceRead(1, 0, 0.9f),
            Where(listOf("Kyoto", "京都市"), emptyList(), "JP"))
        val m = Lookup.marks(f)
        assertTrue(m.containsAll(listOf("t16", "animal", "face", "smile", "y2025", "m10", "w6", "C:JP", "P:JP|Kyoto")))
        assertFalse("closed" in m)
    }

    @Test fun theMonthAsItStandsAloneIsFound() {
        val words = Lookup.of(Facts("a.jpg", "", 1764365280000L, IntArray(0), FloatArray(0), null, null)) { emptyList() }
        listOf(Locale.ENGLISH, Locale.JAPANESE, Locale.forLanguageTag("cs")).forEach { l ->
            assertTrue(Lookup.monthName(10, l), Lookup.matches(Lookup.query(Lookup.monthName(10, l)), words))
            assertTrue(Lookup.weekdayName(6, l), Lookup.matches(Lookup.query(Lookup.weekdayName(6, l)), words))
        }
        assertFalse(Lookup.matches(Lookup.query(Lookup.monthName(0, Locale.JAPANESE)), words))
    }

    private val sheep = Facts("sheep_farm.jpg", "", 1764365280000L, intArrayOf(18), FloatArray(0), null, null)

    @Test fun whyAWordFinds() {
        val words = Lookup.sources(sheep, Lookup.marks(sheep)) { emptyList() }
        assertEquals(setOf(Lookup.Source.THING, Lookup.Source.NAME), Lookup.why("sheep", words))
        assertEquals(setOf(Lookup.Source.THING), Lookup.why("羊", words))
        assertEquals(setOf(Lookup.Source.WHEN), Lookup.why("2025", words))
    }

    @Test fun aRefusedWordIsGoneInEveryLanguage() {
        val marks = Lookup.marks(sheep)
        val refused = Lookup.refusals("sheep", Lookup.sources(sheep, marks) { emptyList() }, marks)
        assertEquals(setOf("t18", "w:sheep"), refused)
        val words = Lookup.of(sheep, marks - refused, refused) { emptyList() }
        listOf("sheep", "羊", "ovce").forEach { assertFalse(it, Lookup.matches(Lookup.query(it), words)) }
        assertTrue(Lookup.matches(Lookup.query("farm"), words))
        assertTrue(Lookup.matches(Lookup.query("2025"), words))
    }

    @Test fun onlyWhatTheFindersGuessedIsLearned() {
        assertTrue(Lookup.learnable("t18")); assertTrue(Lookup.learnable("animal")); assertTrue(Lookup.learnable("smile"))
        assertFalse(Lookup.learnable("c0")); assertFalse(Lookup.learnable("sunset"))
    }
}
