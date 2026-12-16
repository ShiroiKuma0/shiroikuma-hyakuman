package shiroikuma.hyakumanshunkan.seek

/**
 * How a face is turned, scaled and moved so that its eyes, nose and mouth lie where the face
 * recogniser (SFace) was taught to find them, in a square of [SIDE]: the similarity transform
 * that brings the five points the face finder gives (eyes, nose, corners of the mouth) closest to
 * [TEMPLATE], by least squares. Pure Kotlin.
 */
object Align {
    const val SIDE = 112

    /** Where the five points lie in the recogniser's square: as OpenCV's FaceRecognizerSF puts them. */
    val TEMPLATE = floatArrayOf(38.2946f, 51.6963f, 73.5318f, 51.5014f, 56.0252f, 71.7366f, 41.5493f, 92.3655f, 70.7299f, 92.2041f)

    /**
     * The transform from [points] (x, y five times, in the picture's points) to [TEMPLATE], as
     * the six numbers a, b, tx, c, d, ty of x' = a·x + b·y + tx, y' = c·x + d·y + ty.
     */
    fun transform(points: FloatArray, to: FloatArray = TEMPLATE): FloatArray {
        val n = points.size / 2
        var mx = 0.0; var my = 0.0; var ux = 0.0; var uy = 0.0
        for (i in 0 until n) { mx += points[2 * i]; my += points[2 * i + 1]; ux += to[2 * i]; uy += to[2 * i + 1] }
        mx /= n; my /= n; ux /= n; uy /= n
        var dot = 0.0; var cross = 0.0; var norm = 0.0
        for (i in 0 until n) {
            val px = points[2 * i] - mx; val py = points[2 * i + 1] - my
            val qx = to[2 * i] - ux; val qy = to[2 * i + 1] - uy
            dot += px * qx + py * qy
            cross += px * qy - py * qx
            norm += px * px + py * py
        }
        if (norm <= 0.0) return floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f)
        val a = dot / norm
        val b = cross / norm
        // q = [a −b; b a]·p + t
        val tx = ux - (a * mx - b * my)
        val ty = uy - (b * mx + a * my)
        return floatArrayOf(a.toFloat(), (-b).toFloat(), tx.toFloat(), b.toFloat(), a.toFloat(), ty.toFloat())
    }
}
