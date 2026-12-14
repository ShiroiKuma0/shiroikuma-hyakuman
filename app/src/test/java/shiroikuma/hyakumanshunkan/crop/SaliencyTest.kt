package shiroikuma.hyakumanshunkan.crop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SaliencyTest {
    private fun rgb(r: Int, g: Int, b: Int) = (255 shl 24) or (r shl 16) or (g shl 8) or b

    @Test
    fun anEvenPictureKeepsItsMiddle() {
        val (x, y) = Saliency.focus(IntArray(40 * 30) { rgb(128, 128, 128) }, 40, 30)
        assertEquals(0.5f, x, 0.001f)
        assertEquals(0.5f, y, 0.001f)
    }

    @Test
    fun skinPullsThePointToItself() {
        val w = 40
        val h = 30
        val pixels = IntArray(w * h) { i ->
            val x = i % w
            val y = i / w
            if (x in 30..37 && y in 4..11) rgb(200, 150, 115) else rgb(128, 128, 128)
        }
        val (x, y) = Saliency.focus(pixels, w, h)
        assertTrue("x was $x", x > 0.7f)
        assertTrue("y was $y", y < 0.4f)
    }

    @Test
    fun aPictureTooSmallIsLeftAlone() {
        assertEquals(0.5f to 0.5f, Saliency.focus(IntArray(4), 2, 2))
    }
}
