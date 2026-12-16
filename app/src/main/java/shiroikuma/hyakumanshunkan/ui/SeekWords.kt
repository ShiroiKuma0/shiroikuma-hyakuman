package shiroikuma.hyakumanshunkan.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiPeople
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.seek.Catalogue
import shiroikuma.hyakumanshunkan.seek.Lookup
import shiroikuma.hyakumanshunkan.seek.Seek
import shiroikuma.hyakumanshunkan.seek.Teach
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkDivider
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp
import shiroikuma.hyakumanshunkan.sk.skIconFrame

/** The role of the dot beside each colour word. */
private val wordRoles = mapOf(
    "c0" to SkRole.WORD_RED, "c1" to SkRole.WORD_ORANGE, "c2" to SkRole.WORD_YELLOW, "c3" to SkRole.WORD_GREEN, "c4" to SkRole.WORD_TURQUOISE,
    "c5" to SkRole.WORD_BLUE, "c6" to SkRole.WORD_PURPLE, "c7" to SkRole.WORD_PINK, "grey" to SkRole.WORD_GREY, "dark" to SkRole.WORD_DARK, "bright" to SkRole.WORD_BRIGHT,
)

/** A word that finds nothing is shown this faint: it is there, but nothing in the diary carries it. */
private const val NOTHING = 0.4f

/** A word of the list: what touching it searches for, how many photos carry it, and its mark where its words in every language can be shown. */
private class Word(val name: String, val count: Int, val mark: String? = null, val dot: Int? = null)

/**
 * “What can be searched”: every word the search knows, in folded sections — the named faces
 * first, then the tags, the colours and the light, the things of the finder, the places and
 * the dates — each with how many photos it finds. Touching a word gives it to [onPick]; holding
 * a word of the fixed list shows its words in English, Japanese and Czech.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeekWords(onPick: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val language = locale.language
    val number = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val tally by produceState<Seek.Tally?>(null, Seek.revision, Library.tagged) {
        value = offMain { Seek.tally(context, Library.photos.filter { !it.hidden }) }
    }
    val open = remember { mutableStateMapOf("faces" to true) }
    var held by remember { mutableStateOf<Word?>(null) }
    fun count(mark: String) = tally?.counts?.get(mark) ?: 0

    val tagged = Library.tagged
    val byTag = remember(tagged) { tagged.filter { it.yes }.groupBy { it.tag }.mapValues { (_, l) -> l.map { it.photo }.distinct().size } }
    val people = Library.tags.filter { it.kind == Teach.PERSON && (byTag[it.id] ?: 0) > 0 }.sortedByDescending { byTag[it.id] ?: 0 }
    val tags = Library.tags.filter { it.kind == Teach.SCENE && (byTag[it.id] ?: 0) > 0 }.sortedByDescending { byTag[it.id] ?: 0 }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.DIALOG_GROUND)).padding(top = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.seek_all_title), color = SkUi.color(SkRole.DIALOG_TITLE), fontSize = SkUi.size(SkSize.HEADING_SIZE).sp,
                    fontWeight = FontWeight(SkUi.size(SkSize.HEADING_WEIGHT)), modifier = Modifier.weight(1f))
                Icon(Icons.Rounded.Close, stringResource(R.string.sk_close), tint = SkUi.color(SkRole.ICON_BUTTON),
                    modifier = Modifier.skIconFrame().clip(CircleShape).clickable(onClick = onClose).padding(10.dp).size(24.dp))
            }
            Text(stringResource(R.string.seek_all_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp))
            if (tally == null) Text(stringResource(R.string.seek_all_counting), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))

            @Composable
            fun Pills(words: List<Word>) = FlowRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                words.forEach { w ->
                    SkPill("${w.name} · ${number.format(w.count)}", Modifier.alpha(if (w.count > 0 || tally == null) 1f else NOTHING),
                        icon = if (w.dot != null) Icons.Rounded.Circle else null, iconTint = w.dot?.let { Color(it) },
                        onLongClick = if (w.mark != null) ({ held = w }) else null) { onPick(w.name) }
                }
            }

            @Composable
            fun Empty(text: Int) = Text(stringResource(text), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))

            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                // Each section: a row that folds it, and while folded a line of what is in it.
                fun section(key: String, title: Int, icon: ImageVector, tint: SkRole, size: Int, preview: List<String>, body: @Composable () -> Unit) {
                    item(key) {
                        val isOpen = open[key] == true
                        SkDivider()
                        Row(Modifier.fillMaxWidth().clickable { open[key] = !isOpen }.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = if (isOpen) 8.dp else 2.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = SkUi.color(tint), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(title), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold)
                            Text(" · ${number.format(size)}", color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = noteSp(), modifier = Modifier.weight(1f))
                            Icon(if (isOpen) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.size(26.dp))
                        }
                        if (isOpen) body()
                        else Text(if (preview.isEmpty()) "" else preview.take(8).joinToString(", ") + if (preview.size > 8) " …" else "",
                            color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 52.dp, end = 16.dp, bottom = 12.dp))
                    }
                }

                section("faces", R.string.seek_all_faces, Icons.Rounded.Face, SkRole.ICON_CONTACT, people.size, people.map { it.name }) {
                    FlowRow(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        people.forEach { tag -> FaceTile(tag, byTag[tag.id] ?: 0, number) { onPick(tag.name) } }
                        AllFaces(count("face"), number) { onPick(Catalogue.BY_MARK.getValue("face").name(language)) }
                    }
                    if (people.isEmpty()) Empty(R.string.seek_all_no_faces)
                }
                section("tags", R.string.seek_all_tags, Icons.Rounded.Sell, SkRole.ICON_CALL, tags.size, tags.map { it.name }) {
                    if (tags.isEmpty()) Empty(R.string.seek_all_no_tags)
                    else Pills(tags.map { Word(it.name, byTag[it.id] ?: 0) })
                }
                Catalogue.SECTIONS.forEach { (kind, entries) ->
                    val (title, icon) = when (kind) {
                        Catalogue.Kind.COLOURS -> R.string.seek_all_colours to Icons.Rounded.Palette
                        Catalogue.Kind.DAYTIME -> R.string.seek_all_daytime to Icons.Rounded.WbTwilight
                        Catalogue.Kind.ANIMALS -> R.string.seek_all_animals to Icons.Rounded.Pets
                        Catalogue.Kind.PEOPLE -> R.string.seek_all_people to Icons.Rounded.EmojiPeople
                        Catalogue.Kind.VEHICLES -> R.string.seek_all_vehicles to Icons.Rounded.DirectionsCar
                        Catalogue.Kind.OUTSIDE -> R.string.seek_all_outside to Icons.Rounded.Luggage
                        Catalogue.Kind.SPORT -> R.string.seek_all_sport to Icons.Rounded.SportsBaseball
                        Catalogue.Kind.FOOD -> R.string.seek_all_food to Icons.Rounded.Restaurant
                        Catalogue.Kind.HOME -> R.string.seek_all_home to Icons.Rounded.Chair
                    }
                    section(kind.name, title, icon, SkRole.ICON_VIEW, entries.size, entries.map { it.name(language) }) {
                        Pills(entries.map { Word(it.name(language), count(it.mark), it.mark, wordRoles[it.mark]?.let { r -> SkUi.argb(r) }) })
                    }
                }
                // The places: the countries, the most photos first, each unfolding into its places.
                val countries = tally?.counts.orEmpty().filterKeys { it.startsWith("C:") }.entries.sortedByDescending { it.value }
                val countryName = { code: String -> Locale("", code).getDisplayCountry(locale).ifBlank { code } }
                section("places", R.string.seek_all_places, Icons.Rounded.Place, SkRole.ICON_VIEW, countries.size, countries.map { countryName(it.key.removePrefix("C:")) }) {
                    if (tally != null && countries.isEmpty()) Empty(R.string.seek_all_no_places)
                    countries.forEach { (mark, n) ->
                        val code = mark.removePrefix("C:")
                        val unfolded = open["C:$code"] == true
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            SkPill("${countryName(code)} · ${number.format(n)}") { onPick(countryName(code)) }
                            Spacer(Modifier.weight(1f))
                            Icon(if (unfolded) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = SkUi.color(SkRole.ICON_VIEW),
                                modifier = Modifier.clip(CircleShape).clickable { open["C:$code"] = !unfolded }.padding(8.dp).size(26.dp))
                        }
                        if (unfolded) {
                            val places = tally?.counts.orEmpty().filterKeys { it.startsWith("P:$code|") }.entries.sortedByDescending { it.value }
                            Box(Modifier.padding(start = 16.dp)) {
                                Pills(places.map { (p, k) -> Word(placeName(tally?.places?.get(p).orEmpty(), p.substringAfter('|'), language), k) })
                            }
                        }
                    }
                }
                // When: the years there are photos of, the months, the weekdays.
                val years = tally?.counts.orEmpty().keys.filter { it.startsWith("y") }.mapNotNull { it.substring(1).toIntOrNull() }.sortedDescending()
                val months = (0..11).map { Word(Lookup.monthName(it, locale), count("m$it"), "m$it") }
                val first = Calendar.getInstance(locale).firstDayOfWeek
                val weekdays = (0..6).map { (first - 1 + it) % 7 + 1 }.map { Word(Lookup.weekdayName(it, locale), count("w$it"), "w$it") }
                section("when", R.string.seek_all_when, Icons.Rounded.CalendarMonth, SkRole.ICON_VIEW, years.size + 19,
                    years.map { "$it" } + months.map { it.name } + weekdays.map { it.name }) {
                    @Composable fun Heading(text: Int) = Text(stringResource(text), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = noteSp(), modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
                    if (years.isNotEmpty()) { Heading(R.string.seek_all_years); Pills(years.map { Word("$it", count("y$it")) }) }
                    Heading(R.string.seek_all_months); Pills(months)
                    Heading(R.string.seek_all_weekdays); Pills(weekdays)
                }
                item("end") { SkDivider() }
            }
        }
    }
    held?.let { w -> WordCard(w, number, language, onSearch = { held = null; onPick(w.name) }, onClose = { held = null }) }
}

/** The name a place is shown by: its Japanese name in Japanese where it has one, otherwise its first. */
private fun placeName(names: List<String>, first: String, language: String): String =
    (if (language == "ja") names.firstOrNull { n -> n.any { it.code >= 0x3000 } } else null) ?: names.firstOrNull() ?: first

/** A named face: the face cut out of one of its photos, round, with its name and how many photos carry it. */
@Composable
private fun FaceTile(tag: Library.Tag, count: Int, number: NumberFormat, onClick: () -> Unit) {
    val context = LocalContext.current
    val cut by produceState<Bitmap?>(null, tag.id) {
        value = offMain {
            val given = Library.tagged.lastOrNull { it.tag == tag.id && it.yes && it.face >= 0 } ?: return@offMain null
            val photo = Library.photo(given.photo) ?: return@offMain null
            Seek.ready(context)
            val face = Seek.facesOf(photo.id).getOrNull(given.face) ?: return@offMain null
            Thumbs.read(context, photo.uri, photo.rotation, 768, photo.turn)?.let { faceCuts(it, listOf(face)).firstOrNull() }
        }
    }
    Tile(tag.name, count, number, onClick) {
        val c = cut
        if (c != null) Image(c.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.Face, null, tint = SkUi.color(SkRole.ICON_CONTACT), modifier = Modifier.size(36.dp))
    }
}

/** The last tile of the faces: every photo with a face. */
@Composable
private fun AllFaces(count: Int, number: NumberFormat, onClick: () -> Unit) =
    Tile(stringResource(R.string.seek_all_faces_all), count, number, onClick) {
        Icon(Icons.Rounded.Face, null, tint = SkUi.color(SkRole.ICON_VIEW), modifier = Modifier.size(36.dp))
    }

@Composable
private fun Tile(name: String, count: Int, number: NumberFormat, onClick: () -> Unit, picture: @Composable () -> Unit) {
    Column(Modifier.width(84.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(SkUi.color(SkRole.PAGE_PLACEHOLDER)).border(2.dp, SkUi.color(SkRole.PILL_FRAME), CircleShape),
            contentAlignment = Alignment.Center) { picture() }
        Text(name, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = noteSp(), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        Text(number.format(count), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = noteSp() * 0.85f, textAlign = TextAlign.Center)
    }
}

/** A word held: its words in English, Japanese and Czech, how many photos it finds, and a search for it. */
@Composable
private fun WordCard(word: Word, number: NumberFormat, language: String, onSearch: () -> Unit, onClose: () -> Unit) {
    val mark = word.mark ?: return
    val spoken = Catalogue.spoken(mark)
    SkDialog(onDismiss = onClose, title = word.name, wide = true, buttons = {
        SkPill(stringResource(R.string.sk_close), onClick = onClose)
        SkPill(stringResource(R.string.seek_all_search, word.name), main = true, onClick = onSearch)
    }) {
        Text(stringResource(R.string.seek_all_photos, number.format(word.count)), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
        val index = mark.removePrefix("t").toIntOrNull()
        if (mark.startsWith("t") && index != null && index in Lookup.ANIMALS)
            Text(stringResource(R.string.seek_all_also, Catalogue.BY_MARK.getValue("animal").name(language)), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
        listOf(R.string.seek_all_english, R.string.seek_all_japanese, R.string.seek_all_czech).forEachIndexed { i, name ->
            val words = spoken.getOrNull(i).orEmpty()
            if (words.isEmpty()) return@forEachIndexed
            Text(stringResource(name), color = SkUi.color(SkRole.LIST_SECONDARY), fontSize = noteSp(), modifier = Modifier.padding(top = 12.dp))
            Text(words.joinToString(" · "), color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.widthIn(max = 520.dp))
        }
    }
}
