package shiroikuma.hyakumanshunkan.diary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NameFixTest {
    // 2026-12-14 11:13:01, as milliseconds as if the clock of the place showed UTC.
    private val moment = java.time.LocalDateTime.of(2026, 12, 14, 11, 13, 1).toEpochSecond(java.time.ZoneOffset.UTC) * 1000

    private var next = 0L
    private fun item(name: String, dir: String = "DCIM/Camera", exact: Boolean = true, taken: Long = moment) = NameFix.Item(++next, dir, name, taken, exact)
    private fun one(name: String, rules: NameFix.Rules = NameFix.Rules(), dir: String = "DCIM/Camera", exact: Boolean = true): String? =
        NameFix.propose(listOf(item(name, dir, exact)), rules).singleOrNull()?.to

    @Test fun theCamerasPrefixIsDropped() {
        assertEquals("20261214_111301.jpg", one("IMG_20261214_111301.jpg"))
        assertEquals("20261214_111301.mp4", one("VID_20261214_111301.mp4"))
    }

    @Test fun aNameThatIsAsItShouldBeIsLeftAlone() {
        assertEquals(null, one("20261214_111301.jpg"))
        assertEquals(null, one("20261214_111301_1.jpg"))
        assertEquals(null, one("20261214_111301(2).jpg"))
    }

    @Test fun whatFollowsTheDateStaysUnlessSetOtherwise() {
        assertEquals("20261214_111301_1.jpg", one("IMG_20261214_111301_1.jpg"))
        assertEquals("20261214_111301_BURST001_COVER.jpg", one("IMG_20261214_111301_BURST001_COVER.jpg"))
        assertEquals("20261214_111301.jpg", one("IMG_20261214_111301_1.jpg", NameFix.Rules(keepSuffix = false)))
    }

    @Test fun theCommonFormsAreRewrittenFromTheName() {
        assertEquals("20261214_111301.jpg", one("2026-12-14 11.13.01.jpg", exact = false))
        assertEquals("20261214_111301.jpg", one("signal-2026-12-14-111301.jpg", exact = false))
        assertEquals("20261214_111301.jpg", one("photo_2026-12-14_11-13-01.jpg", exact = false))
        assertEquals("20261214_111301.jpeg", one("WhatsApp Image 2026-12-14 at 11.13.01.jpeg", exact = false))
        assertEquals("20261214_111301.jpg", one("20261214_111301123.jpg", exact = false))
        assertEquals("20261214_111301.jpg", one("20261214111301.jpg", exact = false))
    }

    @Test fun aNameOfGooglesCameraIsNotADateOfThePlace() {
        // 11:13 in the name is Greenwich's; the photo's own time decides.
        val other = moment + 3_600_000
        assertEquals("20261214_121301.jpg", NameFix.propose(listOf(item("PXL_20261214_111301123.jpg", taken = other)), NameFix.Rules()).single().to)
        assertEquals(null, one("PXL_20261214_111301123.jpg", exact = false))
    }

    @Test fun screenshotsAreLeftAsTheyAreUnlessSetOtherwise() {
        assertEquals(null, one("Screenshot_20261214_111301.jpg"))
        assertEquals(null, one("IMG_20261214_111301.jpg", dir = "Pictures/Screenshots"))
        assertEquals("20261214_111301_com.app.jpg", one("Screenshot_20261214_111301_com.app.jpg", NameFix.Rules(screenshots = false)))
    }

    @Test fun aNameWithoutADateIsGivenThePhotosTime() {
        assertEquals("20261214_111301.jpg", one("DSC01234.jpg"))
        assertEquals("20261214_111301.jpg", one("IMG-20261214-WA0007.jpg"))
        assertEquals("20261214_111301.JPG", one("P1010001.JPG"))
    }

    @Test fun aGuessedTimeIsNeverProposedUnlessSetOtherwise() {
        assertEquals(null, one("DSC01234.jpg", exact = false))
        val unticked = NameFix.propose(listOf(item("DSC01234.jpg", exact = false)), NameFix.Rules(guessed = NameFix.UNTICKED)).single()
        assertFalse(unticked.ticked)
        assertFalse(unticked.byName)
        assertTrue(NameFix.propose(listOf(item("DSC01234.jpg", exact = false)), NameFix.Rules(guessed = NameFix.TICKED)).single().ticked)
        assertTrue(NameFix.propose(listOf(item("DSC01234.jpg")), NameFix.Rules()).single().ticked)
    }

    @Test fun onlyTheCamerasPrefixGoesByTheNameWhereSetSo() {
        val camera = NameFix.Rules(forms = NameFix.CAMERA)
        assertEquals("20261214_111301.jpg", one("IMG_20261214_111301.jpg", camera, exact = false))
        // The name says 10:00:00; the photo says 11:13:01.
        assertEquals("20261214_111301.jpg", one("2026-12-14 10.00.00.jpg", camera))
        assertEquals(null, one("2026-12-14 10.00.00.jpg", camera, exact = false))
    }

    @Test fun aDateInAnotherFormIsLeftAloneWhereSetSo() {
        val leave = NameFix.Rules(forms = NameFix.LEAVE)
        assertEquals("20261214_111301.jpg", one("IMG_20261214_111301.jpg", leave))
        assertEquals(null, one("2026-12-14 11.13.01.jpg", leave))
        assertEquals(null, one("IMG-20261214-WA0007.jpg", leave))
        assertEquals("20261214_111301.jpg", one("DSC01234.jpg", leave))
    }

    @Test fun whatIsNoDateIsNotReadAsOne() {
        // The thirteenth month, the twenty-fifth hour.
        assertEquals("20261214_111301.jpg", one("IMG_20261314_111301.jpg"))
        assertEquals("20261214_111301.jpg", one("IMG_20261214_251301.jpg"))
        assertEquals(null, one(".hidden_20261214.jpg"))
    }

    @Test fun twoFilesAreNeverGivenOneName() {
        val a = item("IMG_20261214_111301.jpg", taken = moment)
        val b = item("DSC01234.jpg", taken = moment + 400)
        val c = item("DSC01235.jpg", taken = moment + 800)
        val held = item("20261214_111301.jpg")
        assertEquals(listOf("20261214_111301.jpg", "20261214_111301_1.jpg", "20261214_111301_2.jpg"), NameFix.propose(listOf(a, b, c), NameFix.Rules()).map { it.to })
        // A name that another file has is taken, in whatever case it is written.
        assertEquals(listOf("20261214_111301_1.jpg"), NameFix.propose(listOf(a), NameFix.Rules(), listOf(a, held)).map { it.to })
        assertEquals(listOf("20261214_111301-1.jpg"), NameFix.propose(listOf(a), NameFix.Rules(suffix = NameFix.DASH), listOf(a, held)).map { it.to })
        assertEquals(listOf("20261214_111301(1).jpg"), NameFix.propose(listOf(a), NameFix.Rules(suffix = NameFix.BRACKETS), listOf(a, item("20261214_111301.JPG"))).map { it.to })
        // The same second in another directory, or with another ending, is another name.
        val raw = item("IMG_20261214_111301.dng")
        val far = item("IMG_20261214_111301.jpg", dir = "Pictures")
        assertEquals(listOf("20261214_111301.jpg", "20261214_111301.dng", "20261214_111301.jpg"), NameFix.propose(listOf(a, raw, far), NameFix.Rules()).map { it.to })
    }

    @Test fun theProposalsStandInTheOrderOfTheFiles() {
        val late = item("DSC2.jpg", taken = moment + 60_000)
        val early = item("DSC1.jpg", taken = moment)
        assertEquals(listOf("DSC2.jpg", "DSC1.jpg"), NameFix.propose(listOf(late, early), NameFix.Rules()).map { it.from })
    }

    @Test fun anIgnoredFileIsNotProposed() {
        assertEquals(null, one("IMG_20261214_111301.jpg", NameFix.Rules(ignoredFiles = setOf(NameFix.key("DCIM/Camera", "IMG_20261214_111301.jpg")))))
    }

    @Test fun nothingIsProposedInADirectoryThatWasSetAside() {
        val aside = NameFix.Rules(ignoredDirs = setOf("DCIM/Camera"))
        assertEquals(null, one("DSC01234.jpg", aside))
        assertEquals(null, one("IMG_20261214_111301.jpg", aside))
        assertEquals("20261214_111301.jpg", one("IMG_20261214_111301.jpg", aside.copy(dirsForNames = false)))
        // Only the directory itself, unless those below it are meant too.
        assertEquals("20261214_111301.jpg", one("DSC01234.jpg", aside, dir = "DCIM/Camera/Trip"))
        assertEquals("20261214_111301.jpg", one("DSC01234.jpg", aside, dir = "DCIM/CameraOld"))
        assertEquals(null, one("DSC01234.jpg", aside.copy(dirsBelow = true), dir = "DCIM/Camera/Trip"))
        assertEquals("20261214_111301.jpg", one("DSC01234.jpg", aside.copy(dirsBelow = true), dir = "DCIM/CameraOld"))
    }

    @Test fun eitherKindCanBeSwitchedOff() {
        assertEquals(null, one("IMG_20261214_111301.jpg", NameFix.Rules(byName = false)))
        assertEquals("20261214_111301.jpg", one("DSC01234.jpg", NameFix.Rules(byName = false)))
        assertEquals(null, one("DSC01234.jpg", NameFix.Rules(byTime = false)))
        assertEquals("20261214_111301.jpg", one("IMG_20261214_111301.jpg", NameFix.Rules(byTime = false)))
    }

    @Test fun aFreeNameIsCountedUpTo() {
        val taken = setOf("a.jpg", "a_1.jpg")
        assertEquals("a_2.jpg", NameFix.free("a.jpg", NameFix.UNDERSCORE) { it in taken })
        assertEquals("b.jpg", NameFix.free("b.jpg", NameFix.UNDERSCORE) { it in taken })
        assertEquals("noending_1", NameFix.numbered("noending", 1, NameFix.UNDERSCORE))
    }
}
