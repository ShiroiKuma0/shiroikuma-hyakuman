package shiroikuma.hyakumanshunkan.seek

import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Teaching the search: a name given to a face, a tag given to a photo, and what else is perhaps
 * the same — by how close the fingerprints are. A face's fingerprint comes from SFace (128
 * numbers), a photo's from DINOv2 (384); both are kept as bytes, each number −127 to 127 of a
 * direction of length 127. What was confirmed is an example, what was refused a counter-example;
 * a photo is perhaps the same when it is close enough to an example and closer to the examples
 * than to the counter-examples. Pure Kotlin.
 */
object Teach {
    /** A name of a person, given to faces; a tag, given to whole photos. */
    const val PERSON = 0
    const val SCENE = 1

    /** How close a face must be to an example to be perhaps the same person (cosine; OpenCV's own line for SFace is 0.363). */
    const val FACE_SURE = 0.40f

    /** How close a photo must be to an example to perhaps show the same (cosine of DINOv2's directions). */
    const val SCENE_SURE = 0.62f

    /** How close a photo must be to one refused a word by hand to lose that word too: very close, nearly the same picture. */
    const val REFUSED_CLOSE = 0.80f

    /** At most this many photos are offered as "perhaps", the closest first. */
    const val MOST = 120

    /** [v] as bytes: its direction, each number of 127. */
    fun pack(v: FloatArray): ByteArray {
        var sum = 0.0
        for (x in v) sum += x * x
        val length = sqrt(sum).toFloat()
        return ByteArray(v.size) { if (length > 0f) (v[it] / length * 127f).roundToInt().coerceIn(-127, 127).toByte() else 0 }
    }

    /** How alike two fingerprints point: −1 to 1. */
    fun cos(a: ByteArray, b: ByteArray): Float {
        if (a.size != b.size || a.isEmpty()) return -1f
        var dot = 0L; var na = 0L; var nb = 0L
        for (i in a.indices) { val x = a[i].toInt(); val y = b[i].toInt(); dot += x * y; na += x * x; nb += y * y }
        return if (na == 0L || nb == 0L) -1f else (dot / sqrt(na.toDouble() * nb.toDouble())).toFloat()
    }

    /** An example (yes) or a counter-example (no). */
    class Example(val print: ByteArray, val yes: Boolean)

    /** How close [print] is to the closest example, and to the closest counter-example (−1 where there is none). */
    fun closest(print: ByteArray, examples: List<Example>): Pair<Float, Float> {
        var yes = -1f; var no = -1f
        examples.forEach { e -> val c = cos(print, e.print); if (e.yes) { if (c > yes) yes = c } else if (c > no) no = c }
        return yes to no
    }

    /** Whether something [yes] close to the examples and [no] close to the counter-examples is perhaps the same, at [sure]. */
    fun perhaps(yes: Float, no: Float, sure: Float): Boolean = yes >= sure && yes > no

    /** One candidate: a photo, the face in it (-1 for the whole photo) and its fingerprint. */
    class Candidate(val photo: Long, val face: Int, val print: ByteArray)

    /** The candidates that are perhaps what [examples] show, each photo once with its closest face, the closest first, at most [MOST]. */
    fun rank(candidates: List<Candidate>, examples: List<Example>, sure: Float): List<Pair<Candidate, Float>> {
        if (examples.none { it.yes }) return emptyList()
        val best = HashMap<Long, Pair<Candidate, Float>>()
        candidates.forEach { c ->
            val (yes, no) = closest(c.print, examples)
            if (perhaps(yes, no, sure) && (best[c.photo]?.second ?: -2f) < yes) best[c.photo] = c to yes
        }
        return best.values.sortedByDescending { it.second }.take(MOST)
    }
}
