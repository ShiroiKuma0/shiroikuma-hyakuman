package shiroikuma.hyakumanshunkan.seek

/**
 * The colours of a picture, for the search: [HUES] hues, each the share of the colour there is,
 * then [LEVELS] levels of brightness, each the share of the points. As 白い熊 写真掃除 measured
 * them, so that the same words find the same photos.
 */
object Colours {
    const val HUES = 12
    const val LEVELS = 6
    const val SIZE = HUES + LEVELS

    /** The colours of [rgb], a picture of [count] points (0xRRGGBB each). */
    fun of(rgb: IntArray, count: Int = rgb.size): FloatArray {
        val out = FloatArray(SIZE)
        if (count <= 0) return out
        val hues = FloatArray(HUES)
        val levels = FloatArray(LEVELS)
        var coloured = 0f
        for (i in 0 until count) {
            val c = rgb[i]
            val r = (c shr 16) and 255
            val g = (c shr 8) and 255
            val b = c and 255
            val max = maxOf(r, g, b)
            val min = minOf(r, g, b)
            levels[max * LEVELS / 256]++
            val chroma = max - min
            // A grey point has no hue to speak of.
            if (chroma >= 24) {
                val hue = when (max) {
                    r -> ((g - b).toFloat() / chroma + 6f) % 6f
                    g -> (b - r).toFloat() / chroma + 2f
                    else -> (r - g).toFloat() / chroma + 4f
                }
                hues[(hue / 6f * HUES).toInt().coerceIn(0, HUES - 1)] += chroma / 255f
                coloured += chroma / 255f
            }
        }
        // A picture with hardly any colour has no hues: they stay 0 rather than magnify a trace.
        val floor = count * 0.01f
        for (i in 0 until HUES) out[i] = hues[i] / maxOf(coloured, floor)
        for (i in 0 until LEVELS) out[HUES + i] = levels[i] / count
        return out
    }
}
