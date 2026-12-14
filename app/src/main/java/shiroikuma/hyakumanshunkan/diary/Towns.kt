package shiroikuma.hyakumanshunkan.diary

import kotlin.math.abs
import kotlin.math.cos

/**
 * The towns of the world, from which a journey takes its name: the table `places.tsv`, kept as
 * it was read. A line is latitude, longitude, country, name, Japanese name, Czech name, with tabs
 * between; the lines are sorted by latitude. Pure Kotlin.
 */
class Towns private constructor(private val bytes: ByteArray, private val lat: FloatArray, private val lon: FloatArray, private val from: IntArray, private val to: IntArray) {
    val size: Int get() = lat.size

    private fun field(town: Int, number: Int): String {
        var start = from[town]
        var left = number
        var i = start
        while (i < to[town]) {
            if (bytes[i] == TAB) { if (left == 0) break; left--; start = i + 1 }
            i++
        }
        return if (left > 0) "" else String(bytes, start, i - start, Charsets.UTF_8)
    }

    /** The country of a town, as its two letters. */
    fun country(town: Int): String = field(town, 0)

    /** A town's name in [language] where the table has one for it, otherwise its name as the world writes it. */
    fun name(town: Int, language: String): String = when (language) { "ja" -> field(town, 2); "cs" -> field(town, 3); else -> "" }.ifEmpty { field(town, 1) }

    /** The town nearest to a place and no further from it than [within] kilometres, or -1. */
    fun nearest(atLat: Double, atLon: Double, within: Double): Int {
        val band = within / 111.0
        val wide = band / cos(Math.toRadians(atLat.coerceIn(-85.0, 85.0)))
        var low = 0
        var high = lat.size
        while (low < high) { val mid = (low + high) ushr 1; if (lat[mid] < atLat - band) low = mid + 1 else high = mid }
        var best = -1
        var bestKm = within
        var i = low
        while (i < lat.size && lat[i] <= atLat + band) {
            val across = abs(lon[i] - atLon).let { if (it > 180.0) 360.0 - it else it }
            if (across <= wide) {
                val km = Journeys.km(atLat, atLon, lat[i].toDouble(), lon[i].toDouble())
                if (km <= bestKm) { bestKm = km; best = i }
            }
            i++
        }
        return best
    }

    companion object {
        private const val TAB = '\t'.code.toByte()
        private const val END = '\n'.code.toByte()

        /** Reads the table. A line that is not one of its lines is left out. */
        fun parse(bytes: ByteArray): Towns {
            val lat = ArrayList<Float>()
            val lon = ArrayList<Float>()
            val from = ArrayList<Int>()
            val to = ArrayList<Int>()
            var start = 0
            while (start < bytes.size) {
                var end = start
                while (end < bytes.size && bytes[end] != END) end++
                var first = start
                while (first < end && bytes[first] != TAB) first++
                var second = first + 1
                while (second < end && bytes[second] != TAB) second++
                if (second < end) {
                    val a = String(bytes, start, first - start, Charsets.US_ASCII).toFloatOrNull()
                    val o = String(bytes, first + 1, second - first - 1, Charsets.US_ASCII).toFloatOrNull()
                    if (a != null && o != null) { lat += a; lon += o; from += second + 1; to += end }
                }
                start = end + 1
            }
            return Towns(bytes, lat.toFloatArray(), lon.toFloatArray(), from.toIntArray(), to.toIntArray())
        }
    }
}

/** What a journey is called by the places its photos were taken at. Pure Kotlin. */
object JourneyTitle {
    /** A town counts as the place of a photo up to this many kilometres from it. */
    const val TOWN_KM = 30.0

    /** Further from every town than [TOWN_KM], a photo still says its country by the nearest town within this. */
    const val COUNTRY_KM = 200.0

    /** Where a photo was taken: when, the town in [Towns] or -1 where none is near, and the country. */
    class At(val taken: Long, val town: Int, val country: String)

    /** A journey's title: its towns in the order they were come to, or — where [towns] is empty — its countries. */
    data class Title(val towns: List<Int>, val countries: List<String>)

    /** Where a photo taken at these coordinates was taken, or null where no town is within [COUNTRY_KM]. */
    fun at(towns: Towns, taken: Long, lat: Double, lon: Double): At? {
        val near = towns.nearest(lat, lon, TOWN_KM)
        if (near >= 0) return At(taken, near, towns.country(near))
        val far = towns.nearest(lat, lon, COUNTRY_KM)
        return if (far >= 0) At(taken, -1, towns.country(far)) else null
    }

    /**
     * The title of a journey whose photos were taken at [photos]; [home] is the country of home.
     *
     * Where a fifth of the photos or more was taken abroad, only those count, and otherwise only
     * those of the home country. One town with seven tenths of them names the journey. Several
     * countries — each with a tenth of the photos at least — name it, the three with the most
     * photos, in the order they were come to. In one country, the towns with a tenth of the
     * photos each name it where they are three at most and hold half of the photos together;
     * otherwise the country does. At home the country never does: there the three towns with the
     * most photos name the journey. Null where nothing names it.
     */
    fun of(photos: List<At>, home: String): Title? {
        val abroad = photos.filter { it.country != home }
        val set = (if (abroad.size * 5 >= photos.size) abroad else photos.filter { it.country == home }).sortedBy { it.taken }
        if (set.isEmpty()) return null
        // LinkedHashMap: in the order they were come to.
        val towns = LinkedHashMap<Int, Int>()
        val countries = LinkedHashMap<String, Int>()
        set.forEach { if (it.town >= 0) towns.merge(it.town, 1, Int::plus); countries.merge(it.country, 1, Int::plus) }
        val top = towns.maxByOrNull { it.value }
        if (top != null && top.value * 10 >= set.size * 7) return Title(listOf(top.key), emptyList())
        val lands = countries.filter { it.value * 10 >= set.size }
        if (lands.size > 1) {
            val most = lands.entries.sortedByDescending { it.value }.take(3).map { it.key }.toSet()
            return Title(emptyList(), lands.keys.filter { it in most })
        }
        val land = countries.maxByOrNull { it.value }!!.key
        if (land == home) {
            val most = towns.entries.sortedByDescending { it.value }.take(3).map { it.key }.toSet()
            return if (most.isEmpty()) null else Title(towns.keys.filter { it in most }, emptyList())
        }
        val large = towns.filter { it.value * 10 >= set.size }
        return if (large.size in 1..3 && large.values.sum() * 2 >= set.size) Title(large.keys.toList(), emptyList()) else Title(emptyList(), listOf(land))
    }
}
