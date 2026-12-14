package shiroikuma.hyakumanshunkan.crop

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Where the eye goes in a picture, found without any model: skin tones count most, then fine
 * detail, then strong colour — the idea of smartcrop, written anew. Pure Kotlin.
 */
object Saliency {
    /**
     * The point of [pixels] (ARGB, [w] by [h], a small picture) that should stay in sight when
     * the picture is cropped: 0 to 1 across and down. The middle when nothing stands out.
     */
    fun focus(pixels: IntArray, w: Int, h: Int): Pair<Float, Float> {
        if (w < 3 || h < 3 || pixels.size < w * h) return 0.5f to 0.5f
        val lum = FloatArray(w * h)
        for (i in 0 until w * h) {
            val p = pixels[i]
            lum[i] = 0.2126f * (p shr 16 and 255) + 0.7152f * (p shr 8 and 255) + 0.0722f * (p and 255)
        }
        var sum = 0.0
        var sumX = 0.0
        var sumY = 0.0
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x
            val p = pixels[i]
            val r = (p shr 16 and 255).toFloat()
            val g = (p shr 8 and 255).toFloat()
            val b = (p and 255).toFloat()
            val l = lum[i] / 255f
            // Skin: how near the colour's direction is to that of skin, whatever its brightness.
            val mag = sqrt(r * r + g * g + b * b)
            var skin = 0f
            if (mag > 1f && l in 0.2f..0.98f) {
                val dr = r / mag - 0.78f
                val dg = g / mag - 0.57f
                val db = b / mag - 0.44f
                val near = 1f - sqrt(dr * dr + dg * dg + db * db)
                if (near > 0.8f) skin = (near - 0.8f) * 5f
            }
            // Detail: how much the pixel differs from the four beside it.
            val detail = if (x == 0 || y == 0 || x == w - 1 || y == h - 1) 0f
            else min(1f, abs(4 * lum[i] - lum[i - 1] - lum[i + 1] - lum[i - w] - lum[i + w]) / 255f)
            val top = max(r, max(g, b))
            val saturation = if (top > 0f && l in 0.05f..0.9f) (top - min(r, min(g, b))) / top else 0f
            val score = skin * 1.8f + detail * 0.2f + (if (saturation > 0.4f) (saturation - 0.4f) * 0.17f else 0f)
            // Squared, so that what stands out pulls harder than the even rest.
            val weight = (score * score).toDouble()
            sum += weight
            sumX += weight * (x + 0.5)
            sumY += weight * (y + 0.5)
        }
        if (sum < 1e-6) return 0.5f to 0.5f
        return (sumX / sum / w).toFloat().coerceIn(0f, 1f) to (sumY / sum / h).toFloat().coerceIn(0f, 1f)
    }
}
