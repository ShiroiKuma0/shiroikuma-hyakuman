package shiroikuma.hyakumanshunkan.layout

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageLayoutTest {
    private val shapes = listOf(1.5f, 0.75f, 1.33f, 1f, 1.78f, 0.56f, 1.5f, 0.75f, 2.2f)

    private fun overlap(a: Cell, b: Cell): Float {
        val w = minOf(a.x + a.w, b.x + b.w) - maxOf(a.x, b.x)
        val h = minOf(a.y + a.h, b.y + b.h) - maxOf(a.y, b.y)
        return if (w > 1e-5f && h > 1e-5f) w * h else 0f
    }

    @Test fun everyCountAndShapeFillsThePageWithoutOverlap() {
        for (pageAspect in listOf(0.46f, 0.7f, 1f, 1.4f, 2.1f)) for (count in 1..9) for (seed in 0L..40L) {
            val layout = PageLayouter.layout(shapes.take(count), pageAspect, seed)
            val cells = layout.photos + layout.caption
            assertEquals(count, layout.photos.size)
            assertEquals("the cells cover the page", 1f, cells.sumOf { (it.w * it.h).toDouble() }.toFloat(), 1e-3f)
            for (c in cells) assertTrue(c.x >= -1e-5f && c.y >= -1e-5f && c.x + c.w <= 1.00001f && c.y + c.h <= 1.00001f && c.w > 0.03f && c.h > 0.03f)
            for (i in cells.indices) for (j in i + 1 until cells.size) assertEquals(0f, overlap(cells[i], cells[j]), 0f)
        }
    }

    @Test fun theSameSeedGivesTheSamePage() {
        assertEquals(PageLayouter.layout(shapes.take(5), 0.7f, 42L), PageLayouter.layout(shapes.take(5), 0.7f, 42L))
    }

    @Test fun seedsGiveDifferentPages() {
        val pages = (0L..30L).map { PageLayouter.layout(shapes.take(5), 0.7f, it) }.toSet()
        assertTrue("only ${pages.size} different pages of 31", pages.size > 15)
    }

    @Test fun aSinglePhotoKeepsMostOfThePage() {
        val layout = PageLayouter.layout(listOf(0.75f), 0.7f, 7L)
        assertTrue(layout.photos[0].w * layout.photos[0].h >= 0.69f)
        assertTrue(abs(layout.caption.w * layout.caption.h + layout.photos[0].w * layout.photos[0].h - 1f) < 1e-3f)
    }
}
