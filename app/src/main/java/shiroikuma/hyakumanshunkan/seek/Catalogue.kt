package shiroikuma.hyakumanshunkan.seek

import java.util.Locale

/**
 * The list of what can be searched (“What can be searched”): the words of the search sorted
 * into sections, each with the name it is shown by in English, Japanese and Czech. A name is
 * always made of words the photos are found by ([Lookup]), so that touching it searches for
 * just that. The faces, tags, places and years come from the diary itself, not from here.
 */
object Catalogue {
    /** The sections of fixed words, in the order they are shown, after the faces and the tags. */
    enum class Kind { COLOURS, DAYTIME, ANIMALS, PEOPLE, VEHICLES, OUTSIDE, SPORT, FOOD, HOME }

    /** One word of the list: what a photo is marked with ([Lookup.marks]), and its name in each language. */
    class Entry(val mark: String, val en: String, val ja: String, val cs: String) {
        /** The name in [language] (“en”, “ja”, “cs”; English for any other). */
        fun name(language: String): String = when (language) { "ja" -> ja; "cs" -> cs; else -> en }
    }

    private fun e(mark: String, names: String): Entry = names.split('|').let { Entry(mark, it[0], it[1], it[2]) }

    /** The names of the 80 things of COCO, in the finder's order. */
    private val THING_NAMES = listOf(
        "person|人|člověk", "bicycle|自転車|kolo", "car|車|auto", "motorcycle|バイク|motorka", "airplane|飛行機|letadlo",
        "bus|バス|autobus", "train|電車|vlak", "truck|トラック|kamion", "boat|船|loď", "traffic light|信号|semafor",
        "fire hydrant|消火栓|hydrant", "stop sign|一時停止|stopka", "parking meter|パーキングメーター|parkovací automat", "bench|ベンチ|lavička", "bird|鳥|pták",
        "cat|猫|kočka", "dog|犬|pes", "horse|馬|kůň", "sheep|羊|ovce", "cow|牛|kráva",
        "elephant|象|slon", "bear|熊|medvěd", "zebra|シマウマ|zebra", "giraffe|キリン|žirafa", "backpack|リュック|batoh",
        "umbrella|傘|deštník", "handbag|ハンドバッグ|kabelka", "tie|ネクタイ|kravata", "suitcase|スーツケース|kufr", "frisbee|フリスビー|frisbee",
        "skis|スキー|lyže", "snowboard|スノーボード|snowboard", "ball|ボール|míč", "kite|凧|drak", "baseball bat|バット|pálka",
        "baseball glove|グローブ|rukavice", "skateboard|スケートボード|skateboard", "surfboard|サーフボード|surf", "tennis racket|ラケット|raketa", "bottle|瓶|láhev",
        "wine glass|ワイングラス|sklenice", "cup|カップ|hrnek", "fork|フォーク|vidlička", "knife|ナイフ|nůž", "spoon|スプーン|lžíce",
        "bowl|ボウル|miska", "banana|バナナ|banán", "apple|りんご|jablko", "sandwich|サンドイッチ|sendvič", "orange|みかん|pomeranč",
        "broccoli|ブロッコリー|brokolice", "carrot|人参|mrkev", "hot dog|ホットドッグ|párek", "pizza|ピザ|pizza", "donut|ドーナツ|kobliha",
        "cake|ケーキ|dort", "chair|椅子|židle", "couch|ソファ|gauč", "plant|植物|rostlina", "bed|ベッド|postel",
        "table|テーブル|stůl", "toilet|トイレ|záchod", "TV|テレビ|televize", "laptop|パソコン|notebook", "mouse|マウス|myš",
        "remote control|リモコン|ovladač", "keyboard|キーボード|klávesnice", "phone|スマホ|telefon", "microwave|電子レンジ|mikrovlnka", "oven|オーブン|trouba",
        "toaster|トースター|topinkovač", "sink|流し|dřez", "refrigerator|冷蔵庫|lednice", "book|本|kniha", "clock|時計|hodiny",
        "vase|花瓶|váza", "scissors|はさみ|nůžky", "teddy bear|ぬいぐるみ|plyšák", "hair dryer|ドライヤー|fén", "toothbrush|歯ブラシ|kartáček",
    )

    private fun things(range: IntRange): List<Entry> = range.map { e("t$it", THING_NAMES[it]) }
    private fun things(vararg ids: Int): List<Entry> = ids.map { e("t$it", THING_NAMES[it]) }

    /** The sections of fixed words, each with its words in the order they are shown. */
    val SECTIONS: List<Pair<Kind, List<Entry>>> = listOf(
        Kind.COLOURS to listOf(
            e("c0", "red|赤|červená"), e("c1", "orange|オレンジ|oranžová"), e("c2", "yellow|黄色|žlutá"), e("c3", "green|緑|zelená"),
            e("c4", "turquoise|水色|tyrkysová"), e("c5", "blue|青|modrá"), e("c6", "purple|紫|fialová"), e("c7", "pink|ピンク|růžová"),
            e("grey", "grey|灰色|šedá"), e("dark", "dark|暗い|tmavá"), e("bright", "bright|明るい|světlá"),
        ),
        Kind.DAYTIME to listOf(
            e("daylight", "daylight|昼間|den"), e("golden", "golden hour|ゴールデンアワー|zlatá hodinka"), e("sunrise", "sunrise|日の出|východ slunce"),
            e("sunset", "sunset|日没|západ slunce"), e("dawn", "dawn|夜明け|úsvit"), e("dusk", "dusk|夕暮れ|soumrak"), e("night", "night|夜|noc"),
        ),
        Kind.ANIMALS to listOf(e("animal", "animal|動物|zvíře")) + things(Lookup.ANIMALS),
        Kind.PEOPLE to things(0) + listOf(e("face", "face|顔|obličej"), e("smile", "smile|笑顔|úsměv"), e("closed", "eyes closed|目を閉じた|zavřené oči")),
        Kind.VEHICLES to things(1..8),
        Kind.OUTSIDE to things(9..13) + things(24..28),
        Kind.SPORT to things(29..38),
        Kind.FOOD to things(39..55),
        Kind.HOME to things(56..79),
    )

    /** Every fixed word, by its mark. */
    val BY_MARK: Map<String, Entry> = SECTIONS.flatMap { it.second }.associateBy { it.mark }

    /** The words a mark is found by, as they are written, in English, Japanese and Czech; empty where there are none here. */
    fun spoken(mark: String): List<List<String>> {
        val text = when {
            mark.startsWith("t") -> mark.substring(1).toIntOrNull()?.let { Lookup.THING_TEXT.getOrNull(it) }
            mark.startsWith("m") -> return mark.substring(1).toIntOrNull()?.let { m -> languages.map { l -> listOf(Lookup.monthName(m, l)) } }.orEmpty()
            mark.startsWith("w") -> return mark.substring(1).toIntOrNull()?.let { d -> languages.map { l -> listOf(Lookup.weekdayName(d, l)) } }.orEmpty()
            else -> Lookup.TEXT[mark]
        } ?: return emptyList()
        val all = text.split(' ').filter { it.isNotEmpty() }
        val japanese = all.indices.filter { all[it].any { ch -> ch.code >= 0x3000 } }
        if (japanese.isEmpty()) return listOf(all, emptyList(), emptyList())
        return listOf(all.subList(0, japanese.first()), all.filter { w -> w.any { it.code >= 0x3000 } }, all.subList(japanese.last() + 1, all.size))
    }

    private val languages = listOf(Locale.ENGLISH, Locale.JAPANESE, Locale.forLanguageTag("cs"))
}
