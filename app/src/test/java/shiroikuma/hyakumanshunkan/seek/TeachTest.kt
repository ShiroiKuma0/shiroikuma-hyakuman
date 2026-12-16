package shiroikuma.hyakumanshunkan.seek

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeachTest {
    private fun v(vararg x: Float) = Teach.pack(x)

    @Test fun packedDirections() {
        assertEquals(1f, Teach.cos(v(3f, 4f), v(6f, 8f)), 0.01f)
        assertEquals(0f, Teach.cos(v(1f, 0f), v(0f, 1f)), 0.01f)
        assertEquals(-1f, Teach.cos(v(1f, 0f), v(-2f, 0f)), 0.01f)
    }

    @Test fun examplesAndCounterExamples() {
        val examples = listOf(Teach.Example(v(1f, 0f, 0f), true), Teach.Example(v(0f, 1f, 0f), false))
        val near = Teach.Candidate(1, 0, v(0.9f, 0.1f, 0.1f))
        val wrong = Teach.Candidate(2, 0, v(0.3f, 0.9f, 0f))
        val far = Teach.Candidate(3, 0, v(0f, 0f, 1f))
        val ranked = Teach.rank(listOf(far, wrong, near), examples, 0.5f)
        assertEquals(listOf(1L), ranked.map { it.first.photo })
    }

    @Test fun eachPhotoOnceWithItsClosestFace() {
        val examples = listOf(Teach.Example(v(1f, 0f), true))
        val ranked = Teach.rank(listOf(Teach.Candidate(7, 0, v(0.7f, 0.7f)), Teach.Candidate(7, 1, v(1f, 0.1f))), examples, 0.5f)
        assertEquals(1, ranked.size); assertEquals(1, ranked[0].first.face)
    }

    @Test fun nothingWithoutAnExample() {
        assertTrue(Teach.rank(listOf(Teach.Candidate(1, 0, v(1f))), listOf(Teach.Example(v(1f), false)), 0.1f).isEmpty())
        assertFalse(Teach.perhaps(0.9f, 0.95f, 0.5f))
    }

    @Test fun alignmentBringsPointsHome() {
        // The template turned by 30°, doubled and moved: the transform takes it back.
        val t = Align.TEMPLATE
        val angle = Math.toRadians(30.0)
        val moved = FloatArray(10) { i ->
            val x = t[i - i % 2].toDouble(); val y = t[i - i % 2 + 1].toDouble()
            (if (i % 2 == 0) 2 * (x * cos(angle) - y * sin(angle)) + 40 else 2 * (x * sin(angle) + y * cos(angle)) - 15).toFloat()
        }
        val m = Align.transform(moved)
        for (p in 0 until 5) {
            val x = moved[2 * p]; val y = moved[2 * p + 1]
            assertEquals(t[2 * p], m[0] * x + m[1] * y + m[2], 0.01f)
            assertEquals(t[2 * p + 1], m[3] * x + m[4] * y + m[5], 0.01f)
        }
    }
}
