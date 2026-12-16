package shiroikuma.hyakumanshunkan.seek

import java.text.DateFormatSymbols
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** What is known of one photo that the search can find it by. */
class Facts(
    /** The file's name. */
    val name: String,
    /** What was written to it by hand. */
    val comment: String,
    /** When it was taken, the wall clock of where it was counted as UTC ([shiroikuma.hyakumanshunkan.diary.Shot]). */
    val taken: Long,
    /** The classes of COCO the finder is sure of. */
    val things: IntArray,
    /** The colours of the picture ([Colours.of]); empty where it was not read. */
    val colours: FloatArray,
    /** What its faces show, where they were read. */
    val faces: FaceRead?,
    /** Where it was taken, where the file says so. */
    val where: Where?,
    /** Where the sun stood, where the photo's position is known ([Sun]). */
    val sun: Sun.Light? = null,
    /** The names and tags it was given as an example ([Teach]). */
    val names: List<String> = emptyList(),
)

/**
 * The search over the photos: every photo becomes a set of words — what the finder saw, the
 * colours, the faces, the place, the date, the file name, what was written to it — in English,
 * Japanese and Czech at once, so that whatever language a word is typed in finds the same
 * photos. A photo is found when every word of the query matches one of its words.
 */
object Lookup {
    /** Lower case, without diacritics, wide and half-width forms made one, and without what is no letter or digit ("Hawaiʻi" → "hawaii"). */
    fun fold(text: String): String {
        val n = Normalizer.normalize(text, Normalizer.Form.NFKD).lowercase(Locale.ROOT)
        val out = StringBuilder(n.length)
        for (ch in n) {
            val type = Character.getType(ch)
            if (type == Character.NON_SPACING_MARK.toInt() || type == Character.COMBINING_SPACING_MARK.toInt()) continue
            // The spacing modifier letters: the ʻokina of Hawaiʻi, ʼ, ˈ.
            if (ch in 'ʰ'..'˿') continue
            if (Character.isLetterOrDigit(ch) || ch == 'ー') out.append(ch)
        }
        return out.toString()
    }

    /** The words of [text], each folded; empty ones left out. */
    fun words(text: String): List<String> = text.split(Regex("[\\s\\p{Punct}、。・／]+")).map(::fold).filter { it.isNotEmpty() }

    /** The words of a query: split at spaces only, so that “2025-11” stays one word, “202511”. */
    fun query(text: String): List<String> = text.split(Regex("[\\s、　]+")).map(::fold).filter { it.isNotEmpty() }

    /**
     * Whether the query word [q] matches the photo word [w]: the same, or its beginning (four
     * letters or more), or inside it in Japanese — from two characters on, and only where [q]
     * begins with one, so that 熊 does not find 熊本 nor 1月 find 11月.
     */
    fun hit(q: String, w: String): Boolean = w == q || (q.length >= 4 && w.startsWith(q)) || (q.length >= 2 && q[0].code >= 0x3000 && w.contains(q))

    /** Whether every word of [query] matches one of [words]. */
    fun matches(query: List<String>, words: Collection<String>): Boolean = query.all { q -> words.any { hit(q, it) } }

    // ---- The vocabulary: each thing with its words in English, Japanese and Czech.

    /** The 80 classes of COCO, in the finder's order: English, then Japanese, then Czech. */
    val THING_TEXT: List<String> = listOf(
        "person people persons human man woman 人 人物 člověk lidé osoba osoby",
        "bicycle bicycles bike bikes 自転車 kolo kola jízdní",
        "car cars auto automobile 車 自動車 クルマ auto auta automobil",
        "motorcycle motorcycles motorbike バイク オートバイ motorka motorky motocykl",
        "airplane airplanes plane planes aeroplane aircraft 飛行機 letadlo letadla",
        "bus buses バス autobus autobusy",
        "train trains railway 電車 列車 汽車 vlak vlaky",
        "truck trucks lorry トラック nákladní kamion",
        "boat boats ship ships 船 ボート loď lodě člun",
        "traffic light lights 信号 信号機 semafor",
        "fire hydrant 消火栓 hydrant",
        "stop sign 一時停止 標識 stopka značka",
        "parking meter パーキングメーター parkovací automat",
        "bench benches ベンチ lavička lavice",
        "bird birds 鳥 とり 小鳥 pták ptáci ptáček",
        "cat cats kitten kitty 猫 ねこ ネコ 子猫 kočka kočky kočku kotě koťata",
        "dog dogs puppy puppies 犬 いぬ イヌ 子犬 わんこ pes psi psa pejsek štěně štěňata",
        "horse horses pony 馬 うま kůň koně koníček",
        "sheep lamb 羊 ひつじ ovce jehně beran",
        "cow cows cattle 牛 うし kráva krávy dobytek",
        "elephant elephants 象 ゾウ slon sloni",
        "bear bears 熊 クマ くま medvěd medvědi",
        "zebra zebras シマウマ zebra zebry",
        "giraffe giraffes キリン žirafa žirafy",
        "backpack backpacks rucksack リュック バックパック batoh",
        "umbrella umbrellas 傘 かさ deštník",
        "handbag handbags bag purse ハンドバッグ 鞄 かばん kabelka taška",
        "tie necktie ネクタイ kravata",
        "suitcase suitcases luggage スーツケース kufr zavazadlo",
        "frisbee フリスビー frisbee",
        "skis ski skiing スキー lyže lyžování",
        "snowboard スノーボード snowboard",
        "ball sports ボール míč balón",
        "kite kites 凧 たこ drak",
        "baseball bat バット pálka",
        "baseball glove グローブ rukavice",
        "skateboard スケートボード skateboard",
        "surfboard surfing サーフボード surf",
        "tennis racket ラケット raketa",
        "bottle bottles 瓶 ボトル ペットボトル láhev lahev flaška",
        "wine glass glasses ワイングラス グラス sklenice sklenička víno",
        "cup cups mug coffee tea カップ コップ 茶碗 hrnek šálek",
        "fork forks フォーク vidlička",
        "knife knives ナイフ 包丁 nůž",
        "spoon spoons スプーン lžíce lžička",
        "bowl bowls 鉢 ボウル お椀 miska mísa",
        "banana bananas バナナ banán",
        "apple apples りんご リンゴ 林檎 jablko jablka",
        "sandwich sandwiches サンドイッチ sendvič",
        "orange oranges オレンジ みかん pomeranč",
        "broccoli ブロッコリー brokolice",
        "carrot carrots 人参 にんじん ニンジン mrkev",
        "hot dog ホットドッグ párek",
        "pizza ピザ pizza",
        "donut doughnut donuts ドーナツ kobliha donut",
        "cake cakes ケーキ dort koláč",
        "chair chairs 椅子 いす イス židle křeslo",
        "couch sofa sofas ソファ ソファー gauč pohovka",
        "plant plants potted flower 植木 鉢植え 観葉植物 植物 rostlina květina",
        "bed beds ベッド 寝台 postel",
        "table tables dining テーブル 食卓 stůl",
        "toilet toilets トイレ 便器 záchod toaleta",
        "tv television テレビ televize",
        "laptop notebook computer ノートパソコン パソコン notebook počítač",
        "mouse マウス myš",
        "remote control リモコン ovladač",
        "keyboard キーボード klávesnice",
        "phone cellphone smartphone mobile 携帯 スマホ 電話 telefon mobil",
        "microwave 電子レンジ mikrovlnka",
        "oven オーブン trouba",
        "toaster トースター topinkovač",
        "sink 流し シンク dřez umyvadlo",
        "refrigerator fridge 冷蔵庫 lednice lednička",
        "book books 本 ほん 書籍 kniha knihy",
        "clock clocks 時計 hodiny",
        "vase vases 花瓶 váza",
        "scissors はさみ 鋏 nůžky",
        "teddy bear toy ぬいぐるみ テディベア plyšák medvídek hračka",
        "hair drier dryer ドライヤー fén",
        "toothbrush 歯ブラシ kartáček",
    )
    val THINGS: List<List<String>> = THING_TEXT.map(::words)

    /** The classes of COCO that are animals. */
    val ANIMALS = 14..23

    /**
     * The words of everything a photo is marked with ([marks]) but the things, the dates and the
     * places, as they are written: English, then Japanese, then Czech.
     */
    val TEXT: Map<String, String> = linkedMapOf(
        "animal" to "animal animals pet pets 動物 どうぶつ ペット zvíře zvířata zvířátko mazlíček",
        "face" to "face faces 顔 かお obličej tvář tváře",
        "smile" to "smile smiles smiling laugh laughing happy 笑顔 えがお 笑い 笑う 微笑み úsměv usměvavý smích smějící",
        "closed" to "eyes closed blink blinking 目 閉じ 目を閉じ 目を閉じた まばたき oči zavřené zavřenýma mrknutí",
        "c0" to "red 赤 赤い あか červená červený červené rudá",
        "c1" to "orange オレンジ 橙 だいだい oranžová oranžový",
        "c2" to "yellow 黄 黄色 きいろ žlutá žlutý",
        "c3" to "green 緑 みどり グリーン zelená zelený",
        "c4" to "turquoise cyan teal 水色 シアン ターコイズ tyrkysová azurová",
        "c5" to "blue 青 青い あお ブルー modrá modrý",
        "c6" to "purple violet 紫 むらさき fialová fialový",
        "c7" to "pink magenta ピンク 桃色 růžová růžový",
        "grey" to "grey gray monochrome 灰色 グレー モノクロ šedá šedivá",
        "dark" to "dark night 暗い 夜 tmavá tmavý tma noc",
        "bright" to "bright light 明るい světlá světlý jasná",
        "daylight" to "daylight daytime day 昼 昼間 日中 den denní",
        "golden" to "golden hour ゴールデンアワー 黄金の時間 zlatá hodinka",
        "sunrise" to "sunrise 日の出 朝日 ご来光 východ slunce",
        "sunset" to "sunset 日没 日の入り 夕日 夕焼け západ slunce",
        "dawn" to "dawn twilight daybreak 夜明け 明け方 薄明 úsvit svítání rozbřesk",
        "dusk" to "dusk twilight 夕暮れ 黄昏 たそがれ 夕方 soumrak stmívání",
        "night" to "night 夜 夜間 noc noční",
    )
    private val WORDS: Map<String, List<String>> = TEXT.mapValues { words(it.value) }

    /** The hue bins of [Colours.of] each colour (“c0” … “c7”) covers. */
    private val COLOUR_BINS = listOf(intArrayOf(11, 0), intArrayOf(1), intArrayOf(2), intArrayOf(3, 4), intArrayOf(5, 6), intArrayOf(7, 8), intArrayOf(9), intArrayOf(10))

    private const val HUES_AT = 0
    private const val HUES = Colours.HUES
    private const val LEVELS = Colours.LEVELS

    private val LANGUAGES = listOf(Locale.ENGLISH, Locale.JAPANESE, Locale.forLanguageTag("cs"))
    private val MONTHS: List<List<String>> = (0 until 12).map { m ->
        LANGUAGES.flatMap { l ->
            val s = DateFormatSymbols.getInstance(l)
            listOf(s.months[m], s.shortMonths[m], monthName(m, l))
        } + listOf("${m + 1}月") + czechMonthsGenitive[m]
    }.map { it.flatMap(::words).distinct() }
    private val WEEKDAYS: List<List<String>> = (1..7).map { d ->
        LANGUAGES.flatMap { l -> DateFormatSymbols.getInstance(l).let { listOf(it.weekdays[d], it.shortWeekdays[d]) } }.flatMap(::words).distinct()
    }

    /** The name of month [m] (0–11) standing alone, in [locale]: “November”, “listopad”, “11月”. */
    fun monthName(m: Int, locale: Locale): String =
        java.text.SimpleDateFormat("LLLL", locale).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(2001, m, 15) }.time)

    /** The name of weekday [d] (1 Sunday … 7 Saturday, as [Calendar] counts) in [locale]. */
    fun weekdayName(d: Int, locale: Locale): String = DateFormatSymbols.getInstance(locale).weekdays[d]

    /** “10. listopadu”: the form a Czech date takes. */
    private val czechMonthsGenitive get() = listOf("ledna", "února", "března", "dubna", "května", "června", "července", "srpna", "září", "října", "listopadu", "prosince").map { listOf(it) }

    /**
     * What [facts] is marked with, for the list of what can be searched: “t16” a thing of COCO,
     * the keys of [TEXT], “m10” a month (0–11), “w6” a weekday (1–7), “y2025” a year, “C:JP” a
     * country and “P:JP|Kyoto” a place (its first name).
     */
    fun marks(facts: Facts): Set<String> {
        val out = HashSet<String>()
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = facts.taken }
        out += "y${c.get(Calendar.YEAR)}"; out += "m${c.get(Calendar.MONTH)}"; out += "w${c.get(Calendar.DAY_OF_WEEK)}"
        // What the finder saw; every animal is an animal too.
        facts.things.forEach { if (it in THINGS.indices) out += "t$it" }
        if (facts.things.any { it in ANIMALS }) out += "animal"
        // The faces.
        facts.faces?.let { f ->
            if (f.seen > 0) out += "face"
            if (f.seen > 0 && f.smile >= 0.5f) out += "smile"
            if (f.closed > 0) out += "closed"
        }
        // The colours.
        val s = facts.colours
        if (s.size >= HUES_AT + HUES + LEVELS) {
            val sum = (0 until HUES).sumOf { s[HUES_AT + it].toDouble() }
            if (sum < 0.5) out += "grey"
            else COLOUR_BINS.forEachIndexed { k, bins -> if (bins.sumOf { s[HUES_AT + it].toDouble() } / sum >= 0.25) out += "c$k" }
            val levels = HUES_AT + HUES
            if (s[levels] + s[levels + 1] >= 0.6f) out += "dark"
            if (s[levels + LEVELS - 1] >= 0.4f) out += "bright"
        }
        // The sun.
        facts.sun?.let { sun ->
            val e = sun.elevation
            out += when {
                e >= 6 -> "daylight"
                e >= 0 -> "golden"
                e >= -6 -> if (sun.morning) "dawn" else "dusk"
                else -> "night"
            }
            if (e >= -4 && e < 6) out += if (sun.morning) "sunrise" else "sunset"
        }
        // Where.
        facts.where?.let { w ->
            if (w.country.isNotEmpty()) out += "C:${w.country}"
            w.place.firstOrNull()?.let { out += "P:${w.country}|$it" }
        }
        return out
    }

    /** Where a word of a photo comes from: what [why] tells, and what a refusal ([refusals]) takes away. */
    enum class Source { THING, FACE, COLOUR, LIGHT, WHEN, PLACE, NAME, WRITTEN, TAUGHT }

    private fun sourceOf(mark: String): Source = when {
        mark.startsWith("t") || mark == "animal" -> Source.THING
        mark == "face" || mark == "smile" || mark == "closed" -> Source.FACE
        mark.startsWith("c") || mark == "grey" || mark == "dark" || mark == "bright" -> Source.COLOUR
        else -> Source.LIGHT
    }

    /** The words of [mark], where it is one of the finder, the faces, the colours or the sun. */
    fun markWords(mark: String): List<String> =
        WORDS[mark] ?: if (mark.startsWith("t")) mark.substring(1).toIntOrNull()?.let { THINGS.getOrNull(it) }.orEmpty() else emptyList()

    /** The marks the hand's refusals may spread from a photo to those that look very much alike: what the finders guessed. */
    fun learnable(mark: String): Boolean = sourceOf(mark).let { it == Source.THING || it == Source.FACE }

    /** Every word of [facts], by where it comes from; [marks] as [marks] gives them, less what was refused. */
    fun sources(facts: Facts, marks: Set<String>, countries: (String) -> List<String>): Map<Source, Set<String>> {
        val out = HashMap<Source, MutableSet<String>>()
        fun add(source: Source, words: Collection<String>) { out.getOrPut(source) { HashSet() } += words }
        // The file name, whole and in its parts; what was written to it, word by word; the names and tags it was given.
        val name = facts.name.substringBeforeLast('.')
        add(Source.NAME, listOf(fold(name)) + words(name))
        add(Source.WRITTEN, words(facts.comment))
        facts.names.forEach { add(Source.TAUGHT, listOf(fold(it)) + words(it)) }
        // When it was taken.
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = facts.taken }
        val y = c.get(Calendar.YEAR); val m = c.get(Calendar.MONTH); val d = c.get(Calendar.DAY_OF_MONTH)
        add(Source.WHEN, listOf("$y", "%04d%02d".format(y, m + 1), "%04d%02d%02d".format(y, m + 1, d), "${y}年", "${m + 1}月", "${d}日") + MONTHS[m] + WEEKDAYS[c.get(Calendar.DAY_OF_WEEK) - 1])
        // What the finder saw, the faces, the colours, the sun.
        marks.forEach { mark -> markWords(mark).takeIf { it.isNotEmpty() }?.let { add(sourceOf(mark), it) } }
        // Where.
        facts.where?.let { w ->
            val place = ArrayList<String>()
            w.place.forEach { place += fold(it); place += words(it) }
            w.region.forEach { place += fold(it); place += words(it) }
            place += fold(w.country)
            countries(w.country).forEach { place += fold(it); place += words(it) }
            add(Source.PLACE, place)
        }
        out.values.forEach { it.remove("") }
        return out
    }

    /** Every word [facts] can be found by; [countries] gives the names of a country by its code, in every language; [refused] what was refused by hand. */
    fun of(facts: Facts, marks: Set<String> = marks(facts), refused: Set<String> = emptySet(), countries: (String) -> List<String>): Set<String> {
        val out = HashSet<String>()
        sources(facts, marks - refused, countries).values.forEach { out += it }
        refused.forEach { r -> if (r.startsWith("w:")) r.substring(2).let { q -> out.removeAll { hit(q, it) } } }
        return out
    }

    /** Why [query] (one word) finds a photo of [words], by where its words come from. */
    fun why(query: String, words: Map<Source, Set<String>>): Set<Source> =
        words.filterValues { set -> set.any { hit(query, it) } }.keys

    /**
     * What is to be refused so that [query] (one folded word) no longer finds a photo of [words]
     * and [marks]: the marks whose words it matches, and the word itself where it matches the
     * name, the place, the date or what was written.
     */
    fun refusals(query: String, words: Map<Source, Set<String>>, marks: Set<String>): Set<String> {
        val out = HashSet<String>()
        marks.forEach { m -> if (markWords(m).any { hit(query, it) }) out += m }
        val marked = setOf(Source.THING, Source.FACE, Source.COLOUR, Source.LIGHT)
        if (words.any { (source, set) -> source !in marked && set.any { hit(query, it) } }) out += "w:$query"
        return out
    }
}
