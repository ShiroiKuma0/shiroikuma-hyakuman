package shiroikuma.hyakumanshunkan.layout

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/** A rectangle inside the page, each side counted from 0 to 1 of the page's own width and height. */
data class Cell(val x: Float, val y: Float, val w: Float, val h: Float)

/** Where everything on a page sits: one cell per photo, in the order the photos were given, and the caption's. */
data class PageLayout(val photos: List<Cell>, val caption: Cell)

/**
 * The page generator. A page is cut by a random tree of splits, side by side or one above the
 * other, until every photo and the caption has a cell of its own; the photos are cropped into
 * their cells. Several trees are grown from the seed and the one that crops the least is kept,
 * so the same seed, photos and page shape always give the same page.
 *
 * Our own code, after the idea of the slicing-tree collage (BRIC, PhotoCollage).
 */
object PageLayouter {
    private const val CANDIDATES = 24
    private const val CAPTION = -1

    private class Leaf(val item: Int, val cell: Cell)

    /**
     * [aspects] are the photos' widths over their heights; [pageAspect] is the page's. At least
     * one photo is needed.
     */
    /**
     * How much room the caption of the page with [seed] takes: 0 a strip, 1 more, 2 a large part of
     * the page. Half of the pages keep the strip, so that a book has dates of several sizes.
     */
    fun captionStep(seed: Long): Int = when (Random(seed xor 0x5DEECE66DL).nextInt(10)) { in 0..3 -> 0; in 4..7 -> 1; else -> 2 }

    fun layout(aspects: List<Float>, pageAspect: Float, seed: Long, caption: Int = 0): PageLayout {
        require(aspects.isNotEmpty()) { "a page needs a photo" }
        val random = Random(seed)
        var best: List<Leaf>? = null
        var bestCost = Float.MAX_VALUE
        repeat(CANDIDATES) {
            val leaves = ArrayList<Leaf>(aspects.size + 1)
            val items = (aspects.indices.toList() + CAPTION).shuffled(random)
            split(items, Cell(0f, 0f, 1f, 1f), aspects, pageAspect, random, leaves, caption)
            val cost = cost(leaves, aspects, pageAspect)
            if (cost < bestCost) { bestCost = cost; best = leaves }
        }
        val leaves = best!!
        return PageLayout(aspects.indices.map { i -> leaves.first { it.item == i }.cell }, leaves.first { it.item == CAPTION }.cell)
    }

    private fun weight(item: Int, caption: Int) = if (item == CAPTION) (when (caption) { 0 -> 0.45f; 1 -> 0.75f; else -> 1.1f }) else 1f

    private fun split(items: List<Int>, cell: Cell, aspects: List<Float>, pageAspect: Float, random: Random, out: MutableList<Leaf>, caption: Int = 0) {
        if (items.size == 1) { out += Leaf(items[0], cell); return }
        // Cut near the middle, so that the tree stays shallow and no cell ends up a sliver.
        val cut = (items.size / 2 + random.nextInt(3) - 1).coerceIn(1, items.size - 1)
        val a = items.subList(0, cut)
        val b = items.subList(cut, items.size)
        val shape = cell.w * pageAspect / cell.h
        // A wide cell is cut into a left and a right part, a tall one into an upper and a lower; in between, either.
        val sideBySide = when {
            shape > 1.3f -> true
            shape < 0.77f -> false
            else -> random.nextBoolean()
        }
        val wa = a.sumOf { weight(it, caption).toDouble() }.toFloat()
        val wb = b.sumOf { weight(it, caption).toDouble() }.toFloat()
        var share = wa / (wa + wb) + (random.nextFloat() - 0.5f) * 0.24f
        // The caption alone needs a strip, not half a page; nothing else gets less than a quarter.
        share = when {
            a.size == 1 && a[0] == CAPTION -> share.coerceIn(0.2f + 0.08f * caption, 0.36f + 0.1f * caption)
            b.size == 1 && b[0] == CAPTION -> share.coerceIn(0.64f - 0.1f * caption, 0.8f - 0.08f * caption)
            else -> share.coerceIn(0.25f, 0.75f)
        }
        if (sideBySide) {
            split(a, Cell(cell.x, cell.y, cell.w * share, cell.h), aspects, pageAspect, random, out, caption)
            split(b, Cell(cell.x + cell.w * share, cell.y, cell.w * (1 - share), cell.h), aspects, pageAspect, random, out, caption)
        } else {
            split(a, Cell(cell.x, cell.y, cell.w, cell.h * share), aspects, pageAspect, random, out, caption)
            split(b, Cell(cell.x, cell.y + cell.h * share, cell.w, cell.h * (1 - share)), aspects, pageAspect, random, out, caption)
        }
    }

    /** How much of the photos is lost to cropping, how unevenly they are sized, and how badly the caption sits. */
    private fun cost(leaves: List<Leaf>, aspects: List<Float>, pageAspect: Float): Float {
        var cost = 0f
        var smallest = 1f
        var largest = 0f
        for (leaf in leaves) {
            val shape = leaf.cell.w * pageAspect / leaf.cell.h
            val area = leaf.cell.w * leaf.cell.h
            if (min(leaf.cell.w, leaf.cell.h) < 0.1f) cost += 2f
            if (leaf.item == CAPTION) {
                // A caption reads in a strip that lies; a standing sliver or a square block wastes the page.
                if (shape < 1.2f) cost += 0.6f * (1.2f - shape)
                if (leaf.cell.w < 0.3f) cost += 0.5f
                if (area > 0.22f) cost += (area - 0.22f) * 3f
            } else {
                val photo = aspects[leaf.item]
                cost += 1f - min(shape / photo, photo / shape)
                smallest = min(smallest, area)
                largest = max(largest, area)
            }
        }
        if (largest > 0f) cost += 0.15f * abs(largest - smallest) / largest
        return cost
    }
}
