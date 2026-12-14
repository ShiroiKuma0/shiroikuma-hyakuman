package shiroikuma.hyakumanshunkan.ui

import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Event
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Book
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.sk.ActionRow
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.SubHeader
import shiroikuma.hyakumanshunkan.sk.noteSp

/** A sticky note as it is called: the name 白い熊 gave it, or its number. */
@Composable
fun noteLabel(note: Int): String = noteName(note).ifEmpty { stringResource(noteRoles[note].label) }

/** A new book: its name, and what part of the diary it holds — a sticky note's photos, a directory's, or those of a range of dates. */
@Composable
fun NewBookDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableIntStateOf(Book.NOTE) }
    var note by remember { mutableIntStateOf(0) }
    val directories = remember(Library.revision) { Library.photos.map { it.dir }.distinct().sorted() }
    var directory by remember { mutableStateOf(directories.firstOrNull().orEmpty()) }
    var from by remember { mutableStateOf(Library.photos.firstOrNull()?.let { Captions.at(it.taken).toLocalDate() } ?: LocalDate.now()) }
    var to by remember { mutableStateOf(Library.photos.lastOrNull()?.let { Captions.at(it.taken).toLocalDate() } ?: LocalDate.now()) }
    // Which end of the range the calendar is open for: 1 the first day, 2 the last.
    var picking by remember { mutableIntStateOf(0) }
    val locale = appLocale()
    val noteWord = noteLabel(note)
    val bad = stringResource(R.string.book_range_bad)
    var wrong by remember { mutableStateOf(false) }
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.book_new), icon = Icons.Rounded.LibraryAdd, wide = true,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss)
            SkPill(stringResource(R.string.book_create), main = true) {
                val made: Pair<String, String>? = when (kind) {
                    Book.NOTE -> note.toString() to noteWord
                    Book.DIRECTORY -> if (directory.isEmpty()) null else directory to directory.substringAfterLast('/')
                    else -> if (to.isBefore(from)) null else "${from.toEpochDay()}|${to.toEpochDay()}" to "$from – $to"
                }
                if (made == null) wrong = true
                else {
                    val called = name.trim().ifEmpty { made.second }
                    Work.scope.launch { Library.addBook(context.applicationContext, called, kind, made.first) }
                    onDismiss()
                }
            }
        },
    ) {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkTextField(name, { name = it }, singleLine = true, hint = stringResource(R.string.book_name_hint))
            // Said here and not as a toast, which would lie under the dialog.
            if (wrong) Text(bad, color = SkUi.color(SkRole.TEXT_UNSET), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
            listOf(Triple(Book.NOTE, R.string.book_kind_note, Icons.AutoMirrored.Rounded.StickyNote2), Triple(Book.DIRECTORY, R.string.book_kind_directory, Icons.Rounded.FolderOpen), Triple(Book.RANGE, R.string.book_kind_range, Icons.Rounded.DateRange)).forEach { (k, label, mark) ->
                SkPill(stringResource(label), main = kind == k, fillWidth = true, icon = mark, iconTint = SkUi.color(SkRole.ICON_VIEW)) { kind = k }
            }
            when (kind) {
                Book.NOTE -> NotesStrip(setOf(note), noteWord) { note = it }
                Book.DIRECTORY -> directories.forEach { dir -> SkPill(dir, main = dir == directory, fillWidth = true, icon = Icons.Rounded.FolderOpen, iconTint = SkUi.color(SkRole.ICON_SHARE)) { directory = dir } }
                else -> {
                    Text(stringResource(R.string.book_range_from), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                    SkPill(Captions.fullDate(from.toEpochDay() * 86_400_000L, locale), fillWidth = true, opens = true, icon = Icons.Rounded.Event) { picking = 1 }
                    Text(stringResource(R.string.book_range_to), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                    SkPill(Captions.fullDate(to.toEpochDay() * 86_400_000L, locale), fillWidth = true, opens = true, icon = Icons.Rounded.Event) { picking = 2 }
                }
            }
        }
    }
    if (picking != 0) DatePickDialog(if (picking == 1) from else to, { picking = 0 }) { if (picking == 1) from = it else to = it; picking = 0 }
}

/** A month to pick a day from; the arrows go a month or a year back and on. */
@Composable
fun DatePickDialog(chosen: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val locale = appLocale()
    var month by remember { mutableStateOf(YearMonth.from(chosen)) }
    SkDialog(onDismiss = onDismiss, title = Captions.monthYear(month.atDay(1).toEpochDay() * 86_400_000L, locale), icon = Icons.Rounded.Event, buttons = { SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            SkPill("«") { month = month.minusYears(1) }
            SkPill("‹") { month = month.minusMonths(1) }
            SkPill("›") { month = month.plusMonths(1) }
            SkPill("»") { month = month.plusYears(1) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            DayOfWeek.entries.forEach { day ->
                Text(day.getDisplayName(TextStyle.NARROW, locale), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        // Weeks begin on Monday, as the diary's weeks do.
        val lead = month.atDay(1).dayOfWeek.value - 1
        val cells = lead + month.lengthOfMonth()
        for (week in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until 7) {
                    val day = week * 7 + column - lead + 1
                    if (day < 1 || day > month.lengthOfMonth()) Box(Modifier.weight(1f).aspectRatio(1f))
                    else {
                        val date = month.atDay(day)
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape)
                                .then(if (date == chosen) Modifier.border(3.dp, SkUi.color(SkRole.MARK_ON), CircleShape) else Modifier).clickable { onPick(date) },
                            contentAlignment = Alignment.Center,
                        ) { Text(day.toString(), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }
                    }
                }
            }
        }
    }
}

/** A journey's name: empty, and it goes by its dates again. */
@Composable
fun NameJourneyDialog(key: String, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(AppState.string(key)) }
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.book_rename), icon = Icons.Rounded.Edit,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss)
            SkPill(stringResource(R.string.sk_ok), main = true) {
                if (name.isBlank()) AppState.remove(key) else AppState.set(key, name.trim())
                onDismiss()
            }
        },
    ) {
        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
            SkTextField(name, { name = it }, singleLine = true, hint = stringResource(R.string.book_name_hint))
            Text(stringResource(R.string.journey_name_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(shiroikuma.hyakumanshunkan.sk.SkSize.NOTE_SIZE).sp)
        }
    }
}

@Composable
fun RenameBookDialog(book: Book, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(book.name) }
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.book_rename), icon = Icons.Rounded.Edit,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss)
            SkPill(stringResource(R.string.sk_ok), main = true) {
                if (name.isNotBlank()) Work.scope.launch { Library.renameBook(context.applicationContext, book.id, name) }
                onDismiss()
            }
        },
    ) { SkTextField(name, { name = it }, singleLine = true, hint = stringResource(R.string.book_name_hint)) }
}

@Composable
fun DeleteBookDialog(book: Book, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.book_delete), icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE), warns = true,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel), onClick = onDismiss)
            SkPill(stringResource(R.string.book_delete), main = true, destructive = true) {
                Work.scope.launch { Library.deleteBook(context.applicationContext, book.id) }
                onDismiss()
            }
        },
    ) { Text(stringResource(R.string.book_delete_ask, book.name), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }
}

/** The UI page's rows for the names of the sixteen sticky notes. */
@Composable
fun NoteNames() {
    var editing by remember { mutableStateOf<Int?>(null) }
    SubHeader(stringResource(R.string.sk_ui_sub_note_names))
    noteRoles.forEachIndexed { note, role ->
        ActionRow(stringResource(role.label), Icons.Rounded.Label, role, description = noteName(note).ifEmpty { null }, opens = true, find = null) { editing = note }
    }
    editing?.let { note ->
        var name by remember(note) { mutableStateOf(noteName(note)) }
        SkDialog(
            onDismiss = { editing = null }, title = stringResource(R.string.note_name_title), icon = Icons.Rounded.Label, iconTint = SkUi.color(noteRoles[note]),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { editing = null }
                SkPill(stringResource(R.string.sk_ok), main = true) {
                    if (name.isBlank()) AppState.remove("note_name_$note") else AppState.set("note_name_$note", name.trim())
                    editing = null
                }
            },
        ) { SkTextField(name, { name = it }, Modifier.padding(top = 4.dp), singleLine = true, hint = stringResource(noteRoles[note].label)) }
    }
}
