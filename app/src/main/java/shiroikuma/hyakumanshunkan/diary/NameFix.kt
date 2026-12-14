package shiroikuma.hyakumanshunkan.diary

/**
 * The names files are proposed: "20261214_111301.jpg" — the day and the time, and the file's own
 * ending. A name that holds its date in another way ("IMG_20261214_111301.jpg") is rewritten from
 * that date; a name that holds none is given the moment the photo was taken. What is proposed,
 * and what is left alone, is set by [Rules]. Nothing here touches a file.
 */
object NameFix {
    /** [Rules.forms]: the common ways of writing a date are rewritten from the name. */
    const val COMMON = 0

    /** Only "IMG_" and "VID_" are rewritten from the name; every other name is given the photo's time. */
    const val CAMERA = 1

    /** Only "IMG_" and "VID_" are rewritten; a name that holds a date in another way is left alone. */
    const val LEAVE = 2

    /** [Rules.guessed]: a photo that does not say when it was taken is never proposed a name by its time. */
    const val NEVER = 0
    const val UNTICKED = 1
    const val TICKED = 2

    /** [Rules.suffix]: what tells two files of one second apart — "_1", "-1" or "(1)". */
    const val UNDERSCORE = 0
    const val DASH = 1
    const val BRACKETS = 2

    data class Rules(
        /** Names are proposed from the date in the name. */
        val byName: Boolean = true,
        /** Names are proposed, from the photo's time, where the name holds no date. */
        val byTime: Boolean = true,
        val forms: Int = COMMON,
        /** Screenshots are left as they are. */
        val screenshots: Boolean = true,
        val guessed: Int = NEVER,
        /** What follows the date in the name stays: "IMG_20261214_111301_1.jpg" becomes "20261214_111301_1.jpg". */
        val keepSuffix: Boolean = true,
        val suffix: Int = UNDERSCORE,
        /** Files that are never proposed a name: directory, "/" and name. */
        val ignoredFiles: Set<String> = emptySet(),
        /** Directories in which nothing is proposed. */
        val ignoredDirs: Set<String> = emptySet(),
        /** [ignoredDirs] hold for the directories below them too. */
        val dirsBelow: Boolean = false,
        /** [ignoredDirs] hold for the names that have a date too, not only for those that have none. */
        val dirsForNames: Boolean = true,
    )

    /** A file as the rules see it: [taken] is the wall clock of the place, as milliseconds as if that clock showed UTC; [exact] that the photo itself says so. */
    class Item(val id: Long, val dir: String, val name: String, val taken: Long, val exact: Boolean)

    /** A new name for a file: [byName] where it comes from the date in the old name; [ticked] whether it is ticked when first shown. */
    class Proposal(val id: Long, val dir: String, val from: String, val to: String, val byName: Boolean, val ticked: Boolean)

    fun key(dir: String, name: String): String = "$dir/$name"

    private val good = Regex("""^(?:19|20)\d{6}_\d{6}(?!\d).*$""")
    private val stamp = Regex("""^(\D*?)((?:19|20)\d{2})[-._]?(\d{2})[-._]?(\d{2})(?:[-_. T]| at )*(\d{2})[-._:h ]?(\d{2})[-._:m ]?(\d{2})(.*)$""")
    private val dateOnly = Regex("""(?<!\d)(?:19|20)\d{2}[-._]?(?:0[1-9]|1[0-2])[-._]?(?:0[1-9]|[12]\d|3[01])(?!\d)""")
    private val millis = Regex("""^\d{3}(?!\d)""")

    private class Found(val prefix: String, val stem: String, val rest: String)

    /** The date and time a name holds, as "yyyyMMdd_HHmmss", with what stands before and after them; null where it holds none that can be one. */
    private fun read(stem: String): Found? {
        val m = stamp.matchEntire(stem) ?: return null
        val (prefix, year, month, day, hour) = m.destructured
        val minute = m.groupValues[6]
        val second = m.groupValues[7]
        if (month.toInt() !in 1..12 || day.toInt() !in 1..31 || hour.toInt() > 23 || minute.toInt() > 59 || second.toInt() > 59) return null
        // Thousandths of a second behind the time are no part of the name; any other digit there says that this was no time.
        var rest = m.groupValues[8]
        if (rest.firstOrNull()?.isDigit() == true) rest = if (millis.containsMatchIn(rest)) rest.drop(3) else return null
        return Found(prefix.trim('_', '-', ' ', '.').uppercase(), "$year$month${day}_$hour$minute$second", rest.trimEnd())
    }

    /** "yyyyMMdd_HHmmss" of a moment kept as milliseconds as if the clock of its place showed UTC. */
    fun stamp(taken: Long): String {
        val t = java.time.LocalDateTime.ofEpochSecond(Math.floorDiv(taken, 1000L), 0, java.time.ZoneOffset.UTC)
        return "%04d%02d%02d_%02d%02d%02d".format(t.year, t.monthValue, t.dayOfMonth, t.hour, t.minute, t.second)
    }

    private fun isScreenshot(dir: String, name: String): Boolean =
        name.startsWith("screenshot", ignoreCase = true) || dir.split('/').any { it.equals("Screenshots", true) || it.equals("Screenshot", true) || it.equals("ScreenRecorder", true) }

    private fun ignoredDir(dir: String, rules: Rules): Boolean =
        dir in rules.ignoredDirs || (rules.dirsBelow && rules.ignoredDirs.any { dir.startsWith("$it/") })

    /** A name with a number behind its stem, as [style] writes it. */
    fun numbered(name: String, n: Int, style: Int): String {
        val stem = name.substringBeforeLast('.', name)
        val end = if ('.' in name) "." + name.substringAfterLast('.') else ""
        return stem + when (style) { DASH -> "-$n"; BRACKETS -> "($n)"; else -> "_$n" } + end
    }

    /** [wanted], or [wanted] with the first number behind it that [taken] does not say is taken. */
    fun free(wanted: String, style: Int, taken: (String) -> Boolean): String {
        if (!taken(wanted)) return wanted
        var n = 1
        while (true) { numbered(wanted, n, style).let { if (!taken(it)) return it }; n++ }
    }

    /** The stem a file would be given, whether it comes from the name, and whether it is ticked; null where the file is left alone. */
    private fun wanted(item: Item, rules: Rules): Triple<String, Boolean, Boolean>? {
        val name = item.name
        if (name.startsWith('.')) return null
        val stem = name.substringBeforeLast('.', name)
        if (good.matches(stem) && read(stem) != null) return null
        if (rules.screenshots && isScreenshot(item.dir, name)) return null
        if (key(item.dir, name) in rules.ignoredFiles) return null
        val found = read(stem)
        val camera = found != null && (found.prefix == "IMG" || found.prefix == "VID")
        // A name of Google's camera holds the time of Greenwich, not of the place: it is no date to go by.
        val fromName = when (rules.forms) { COMMON -> found != null && found.prefix != "PXL"; else -> camera }
        val away = ignoredDir(item.dir, rules)
        if (fromName) {
            if (!rules.byName || (away && rules.dirsForNames)) return null
            return Triple(found!!.stem + if (rules.keepSuffix) found.rest else "", true, true)
        }
        if (rules.forms == LEAVE && (found != null || dateOnly.containsMatchIn(stem))) return null
        if (!rules.byTime || away) return null
        if (!item.exact && rules.guessed == NEVER) return null
        return Triple(stamp(item.taken), false, item.exact || rules.guessed == TICKED)
    }

    /**
     * What [items] would be renamed to, in their order. [known] are the files that lie beside
     * them, whose names are taken: two files are never proposed the same name, and none a name
     * that is another's — the later one in time is given a number.
     */
    fun propose(items: List<Item>, rules: Rules, known: Collection<Item> = items): List<Proposal> {
        if (!rules.byName && !rules.byTime) return emptyList()
        val taken = HashMap<String, HashSet<String>>()
        known.forEach { taken.getOrPut(it.dir) { HashSet() } += it.name.lowercase() }
        val found = HashMap<Long, Proposal>()
        items.sortedWith(compareBy<Item> { it.dir }.thenBy { it.taken }.thenBy { it.name }).forEach { item ->
            val (stem, byName, ticked) = wanted(item, rules) ?: return@forEach
            val end = if ('.' in item.name) "." + item.name.substringAfterLast('.') else ""
            val names = taken.getOrPut(item.dir) { HashSet() }
            val to = free(stem + end, rules.suffix) { it.lowercase() in names }
            names += to.lowercase()
            found[item.id] = Proposal(item.id, item.dir, item.name, to, byName, ticked)
        }
        return items.mapNotNull { found[it.id] }
    }
}
