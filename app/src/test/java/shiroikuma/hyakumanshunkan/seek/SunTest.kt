package shiroikuma.hyakumanshunkan.seek

import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SunTest {
    private fun utc(y: Int, mo: Int, d: Int, h: Int, mi: Int = 0) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test fun pragueAtMidsummerNoon() {
        // Prague's sun is highest near 11:02 UTC on 21 June, at 90 − 50.09 + 23.44 ≈ 63.3°.
        val noon = Sun.at(utc(2025, 6, 21, 11, 2), 50.09, 14.42)
        assertEquals(63.3, noon.elevation, 0.5)
        assertTrue(Sun.at(utc(2025, 6, 21, 0), 50.09, 14.42).elevation < -6)
    }

    @Test fun morningAndEvening() {
        assertTrue(Sun.at(utc(2025, 6, 21, 4), 50.09, 14.42).morning)
        assertFalse(Sun.at(utc(2025, 6, 21, 18), 50.09, 14.42).morning)
    }

    @Test fun sunsetInPrague() {
        // The sun sets in Prague at about 19:15 UTC in late June: a quarter of an hour before, it stands a little over the horizon.
        val e = Sun.at(utc(2025, 6, 21, 19, 0), 50.09, 14.42).elevation
        assertTrue("$e", e in 0.0..5.0)
    }

    @Test fun honoluluAndTheZone() {
        // 18:30 on Honolulu's clock (UTC−10) in December: the sun has just set there.
        val wall = utc(2025, 12, 10, 18, 30)
        val e = Sun.at(Sun.utcOf(wall, -600, -157.86), 21.31, -157.86).elevation
        assertTrue("$e", e in -10.0..0.0)
        // Without a known offset the zone is guessed from the longitude: −157.86° is 11 hours west.
        assertEquals(Sun.utcOf(wall, -660, 0.0), Sun.utcOf(wall, null, -157.86))
    }

    @Test fun wordsOfTheLight() {
        fun finds(q: String, light: Sun.Light) = Lookup.matches(Lookup.query(q), Lookup.of(Facts("a.jpg", "", 0L, IntArray(0), FloatArray(0), null, null, light)) { emptyList() })
        assertTrue(finds("sunset", Sun.Light(2.0, false))); assertTrue(finds("夕日", Sun.Light(2.0, false))); assertTrue(finds("západ", Sun.Light(2.0, false)))
        assertFalse(finds("sunrise", Sun.Light(2.0, false)))
        assertTrue(finds("sunrise", Sun.Light(-2.0, true))); assertTrue(finds("dawn", Sun.Light(-2.0, true)))
        assertTrue(finds("golden", Sun.Light(4.0, true)))
        assertTrue(finds("night", Sun.Light(-20.0, false))); assertTrue(finds("noc", Sun.Light(-20.0, false)))
        assertTrue(finds("daylight", Sun.Light(30.0, true)))
        assertFalse(finds("night", Sun.Light(30.0, true)))
    }
}
