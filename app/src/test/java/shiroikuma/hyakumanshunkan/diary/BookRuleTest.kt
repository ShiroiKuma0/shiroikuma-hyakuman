package shiroikuma.hyakumanshunkan.diary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookRuleTest {
    private val day = Diary.DAY_MS

    @Test
    fun aNoteBookHoldsWhatCarriesItsNote() {
        assertTrue(BookRule.holds(BookRule.NOTE, "3", "DCIM/Camera", 0, setOf(1, 3), 1, 1))
        assertFalse(BookRule.holds(BookRule.NOTE, "3", "DCIM/Camera", 0, setOf(1), 1, 1))
        assertFalse(BookRule.holds(BookRule.NOTE, "x", "DCIM/Camera", 0, setOf(1), 1, 1))
    }

    @Test
    fun aDirectoryBookHoldsItsDirectoryAndThoseBelowButNotItsNamesake() {
        assertTrue(BookRule.holds(BookRule.DIRECTORY, "DCIM/Camera", "DCIM/Camera", 0, emptySet(), 1, 1))
        assertTrue(BookRule.holds(BookRule.DIRECTORY, "DCIM/Camera", "DCIM/Camera/Bali", 0, emptySet(), 1, 1))
        assertFalse(BookRule.holds(BookRule.DIRECTORY, "DCIM/Camera", "DCIM/Camera2", 0, emptySet(), 1, 1))
    }

    @Test
    fun aRangeBookHoldsItsFirstAndLastDayWhole() {
        val arg = "100|102"
        assertFalse(BookRule.holds(BookRule.RANGE, arg, "", 100 * day - 1, emptySet(), 1, 1))
        assertTrue(BookRule.holds(BookRule.RANGE, arg, "", 100 * day, emptySet(), 1, 1))
        assertTrue(BookRule.holds(BookRule.RANGE, arg, "", 103 * day - 1, emptySet(), 1, 1))
        assertFalse(BookRule.holds(BookRule.RANGE, arg, "", 103 * day, emptySet(), 1, 1))
        assertFalse(BookRule.holds(BookRule.RANGE, "broken", "", 100 * day, emptySet(), 1, 1))
    }

    @Test
    fun thisDayIsTheSameDateInAnyYear() {
        val taken = java.time.LocalDate.of(2019, 12, 12).toEpochDay() * day + 13 * Diary.HOUR_MS
        assertTrue(BookRule.holds(BookRule.ON_THIS_DAY, "", "", taken, emptySet(), 12, 12))
        assertFalse(BookRule.holds(BookRule.ON_THIS_DAY, "", "", taken, emptySet(), 12, 13))
    }

    @Test
    fun aRememberedPageKeepsItsShapesAndThePlaceOfAPhotoThatIsGone() {
        val present = mapOf(1L to Shot(1, 500, 1.5f), 3L to Shot(3, 700, 0.7f))
        val picks = BookRule.keptPicks(listOf(1, 2, 3), listOf(1.33f, 0.75f, 1.0f)) { present[it] }
        assertEquals(listOf(1L, 2L, 3L), picks.map { it.id })
        assertEquals(listOf(1.33f, 0.75f, 1.0f), picks.map { it.aspect })
    }

    @Test
    fun aPageRememberedWithoutShapesLeavesOutWhatIsGone() {
        val present = mapOf(1L to Shot(1, 500, 1.5f))
        val picks = BookRule.keptPicks(listOf(1, 2), emptyList()) { present[it] }
        assertEquals(listOf(1L), picks.map { it.id })
        assertEquals(1.5f, picks[0].aspect, 0f)
    }

    @Test
    fun aBackupsPhotosAreMatchedByFile() {
        val (same, fresh) = IndexMerge.photos(mapOf("file:A/1.jpg" to 10L), listOf(5L to "file:A/1.jpg", 6L to "file:A/2.jpg", 7L to "file:A/2.jpg"))
        assertEquals(mapOf(5L to 10L), same)
        assertEquals(listOf(6L), fresh)
    }

    @Test
    fun idsWithoutACounterpartAreDroppedWithWhatGoesAlong() {
        val (ids, shapes) = IndexMerge.mapped(listOf(5L, 6L, 7L), listOf(1f, 2f, 3f), mapOf(5L to 10L, 7L to 12L))
        assertEquals(listOf(10L, 12L), ids)
        assertEquals(listOf(1f, 3f), shapes)
    }
}
