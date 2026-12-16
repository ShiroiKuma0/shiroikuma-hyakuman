package shiroikuma.hyakumanshunkan.seek

/**
 * What the finder (YOLOX-Nano, the 80 classes of COCO) is shown and what is taken from its
 * answers. Pure arithmetic; the finder itself runs in [Finder].
 */
object Things {
    /** The side of the square the finder is shown, and the grey its empty part is filled with. */
    const val SIDE = 416
    const val FILL = 0x727272

    /** How sure the finder must be of a thing for the search to find the photo by it. */
    private const val SURE = 0.45f

    /**
     * The picture [rgb], [width] × [height], fitted into a square of [SIDE] from its upper left
     * corner, the rest grey; each point the mean colour of what it covers.
     */
    fun letterbox(rgb: IntArray, width: Int, height: Int): IntArray {
        val scale = minOf(SIDE.toFloat() / width, SIDE.toFloat() / height)
        val w = (width * scale).toInt().coerceIn(1, SIDE)
        val h = (height * scale).toInt().coerceIn(1, SIDE)
        val out = IntArray(SIDE * SIDE) { FILL }
        for (y in 0 until h) {
            val y0 = y * height / h
            val y1 = maxOf(y0 + 1, (y + 1) * height / h)
            for (x in 0 until w) {
                val x0 = x * width / w
                val x1 = maxOf(x0 + 1, (x + 1) * width / w)
                var r = 0; var g = 0; var b = 0
                for (yy in y0 until y1) {
                    var i = yy * width + x0
                    for (xx in x0 until x1) {
                        val c = rgb[i++]
                        r += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255
                    }
                }
                val n = (y1 - y0) * (x1 - x0)
                out[y * SIDE + x] = ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
            }
        }
        return out
    }

    /**
     * The classes of COCO the finder is sure of among its answers [rows] — one row for each place
     * it looked at: where, how large, how sure that something is there, and how sure of each
     * class. Each class once, in the order of their numbers.
     */
    fun of(rows: Array<FloatArray>): IntArray {
        val seen = java.util.TreeSet<Int>()
        rows.forEach { row ->
            val there = row[4]
            if (there < SURE) return@forEach
            var best = -1
            var sure = 0f
            for (c in 5 until row.size) if (row[c] > sure) { sure = row[c]; best = c - 5 }
            if (best >= 0 && sure * there >= SURE) seen += best
        }
        return seen.toIntArray()
    }
}
