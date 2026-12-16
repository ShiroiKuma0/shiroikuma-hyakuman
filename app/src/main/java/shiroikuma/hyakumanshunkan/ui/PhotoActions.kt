package shiroikuma.hyakumanshunkan.ui

import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.SwapVert
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.data.Photo
import shiroikuma.hyakumanshunkan.diary.DiaryPage
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkMenuDivider
import shiroikuma.hyakumanshunkan.sk.SkMenuHeader
import shiroikuma.hyakumanshunkan.sk.SkMenuItem
import shiroikuma.hyakumanshunkan.sk.SkMenuToggle
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkSize
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.noteSp

/** What is done with a photo and with a page, and the dialogs that go with it. They are open over whatever screen asked. */
object Actions {
    /** The photo whose information and comment are shown; null while the dialog is closed. */
    var info by mutableStateOf<Long?>(null)

    /** The photo whose faces are named and which is tagged ([TagDialog]). */
    var tagging by mutableStateOf<Long?>(null)

    /** The photos marked in the gallery that are given a tag together ([TagManyDialog]). */
    var taggingMany by mutableStateOf<List<Long>>(emptyList())

    /** The photo whose point of sight is being set. */
    var focus by mutableStateOf<Long?>(null)

    /** The photo that is about to be taken out of the diary. */
    var remove by mutableStateOf<Long?>(null)

    /** The photo whose file is about to be deleted from the phone. */
    var delete by mutableStateOf<Long?>(null)

    /** The page, by its key, whose note is being written. */
    var dayNote by mutableStateOf<Long?>(null)

    /** How the open book is read is being set. */
    var reading by mutableStateOf(false)

    /** Hands a video to an app that plays it. */
    fun play(context: Context, photo: Photo) {
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(photo.uri), "video/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        Nav.keepPages = true
        if (runCatching { context.startActivity(view) }.isFailure) SkToast.show(context.getString(R.string.play_failed), long = true)
    }

    /** The pages a PDF may be made of, and the open one among them; null while it is not asked about. */
    var pdfAsk by mutableStateOf<Pair<List<DiaryPage>, DiaryPage?>?>(null)

    /** How far a PDF is: pages drawn of pages to draw; null while none is made. */
    var pdfProgress by mutableStateOf<Pair<Int, Int>?>(null)

    @Volatile
    var pdfStop = false

    /** No more pages than this go into one PDF: each is a picture, and all of a file's pages are held until it is written. */
    const val PDF_PAGES = 150

    /** Draws [parts] one after the other, each into a PDF of its own at the place [target] gives for its number. */
    fun writePdf(context: Context, parts: List<List<DiaryPage>>, target: (Int) -> Uri?) {
        val all = parts.sumOf { it.size }
        if (pdfProgress != null || all == 0) return
        val app = context.applicationContext
        pdfStop = false
        pdfProgress = 0 to all
        Work.scope.launch {
            var drawn = 0
            var files = 0
            val started = System.currentTimeMillis()
            val done = runCatching {
                parts.forEachIndexed { part, pages ->
                    if (pdfStop) return@forEachIndexed
                    val place = target(part) ?: error("no place")
                    val document = android.graphics.pdf.PdfDocument()
                    val written = runCatching {
                        var number = 0
                        pages.forEach { page ->
                            if (pdfStop) return@forEach
                            val bitmap = PageRenderer.render(app, page, 1200)
                            if (bitmap != null) {
                                val width = 595
                                val height = (595f * bitmap.height / bitmap.width).toInt()
                                val sheet = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(width, height, ++number).create())
                                sheet.canvas.drawBitmap(bitmap, null, android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat()), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                                document.finishPage(sheet)
                                bitmap.recycle()
                            }
                            pdfProgress = ++drawn to all
                        }
                        require(number > 0 && !pdfStop)
                        app.contentResolver.openOutputStream(place)?.use { document.writeTo(it) } ?: error("no stream")
                    }
                    runCatching { document.close() }
                    // A file that was begun and not finished is no PDF: it is taken away again.
                    if (written.isFailure) { runCatching { android.provider.DocumentsContract.deleteDocument(app.contentResolver, place) }; throw written.exceptionOrNull() ?: IllegalStateException() }
                    files++
                }
                require(files > 0)
            }
            val stopped = pdfStop
            pdfProgress = null
            shiroikuma.hyakumanshunkan.diag.Diag.work(app, "pdf: $drawn of $all pages into $files of ${parts.size} files in ${System.currentTimeMillis() - started} ms" + (if (stopped) ", stopped" else "") + (done.exceptionOrNull()?.let { ", failed: $it" } ?: ""))
            SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(if (done.isSuccess && !stopped) R.string.pdf_done else if (stopped) R.string.pdf_stopped else R.string.pdf_failed), long = true)
        }
    }

    /** A page is being drawn large for saving or sharing. */
    var rendering by mutableStateOf(false)

    fun turn(context: Context, id: Long) {
        Work.scope.launch {
            Library.turn(context.applicationContext, id)
            shiroikuma.hyakumanshunkan.seek.Seek.forget(id)
            shiroikuma.hyakumanshunkan.index.Focus.pass(context.applicationContext)
            shiroikuma.hyakumanshunkan.seek.Seek.pass(context.applicationContext)
        }
    }
    fun setHidden(context: Context, id: Long, hidden: Boolean) { Work.scope.launch { Library.setHidden(context.applicationContext, id, hidden) } }
    fun setPinned(context: Context, id: Long, pinned: Boolean) { Work.scope.launch { Library.setPinned(context.applicationContext, id, pinned) } }

    fun sharePhoto(context: Context, photo: Photo) = FileOps.share(context, listOf(photo))

    /** Draws [page] large from the original photos and hands the picture to another app. */
    fun sharePage(context: Context, page: DiaryPage) = large(context, page) { bitmap ->
        val uri = PageRenderer.forSharing(context, bitmap, page)
        val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        Nav.keepPages = true
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Draws [page] large from the original photos and saves the picture among the phone's pictures. */
    fun savePage(context: Context, page: DiaryPage) = large(context, page) { bitmap ->
        val where = PageRenderer.save(context, bitmap, page) ?: error("not saved")
        SkToast.show(context.getString(R.string.page_saved, where), long = true)
    }

    private fun large(context: Context, page: DiaryPage, then: (android.graphics.Bitmap) -> Unit) {
        if (rendering) return
        rendering = true
        val app = context.applicationContext
        Work.scope.launch {
            val started = System.currentTimeMillis()
            val done = runCatching {
                val bitmap = PageRenderer.render(app, page) ?: error("no page")
                try { then(bitmap) } finally { bitmap.recycle() }
            }
            rendering = false
            shiroikuma.hyakumanshunkan.diag.Diag.work(app, "page picture: ${page.picks.size} photos, ${System.currentTimeMillis() - started} ms" + (done.exceptionOrNull()?.let { ", failed: $it" } ?: ""))
            if (done.isFailure) SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.page_picture_failed), long = true)
        }
    }

    /** Puts a photo on the cover of the open book, or of the one that holds everything. */
    fun setCover(context: Context, id: Long) {
        val book = if (Nav.book) Nav.bookId else 0L
        if (book <= 0L) AppState.set(AppState.COVER, id.toInt()) else Work.scope.launch { Library.setBookCover(context.applicationContext, book, id) }
        SkToast.show(context.getString(R.string.menu_cover_done))
    }

    /** Remembers [page] as the screen shows it now. */
    fun remember(context: Context, page: DiaryPage) {
        val size = Nav.pageSize
        if (size == null || size.width <= 0 || size.height <= 0) { SkToast.show(context.getString(R.string.remember_failed), long = true); return }
        val app = context.applicationContext
        val book = Nav.bookId
        val period = BookSettings.current().period.ordinal
        Work.scope.launch {
            Library.keep(app, book, period, page.key, page.seed, page.picks.map { it.id }, page.picks.map { it.aspect }, page.heading, size.width, size.height)
            SkToast.show(shiroikuma.hyakumanshunkan.sk.SkLanguage.words(app).getString(R.string.remember_done))
        }
    }

    fun reshuffle(page: DiaryPage) { Nav.shuffles[page.key] = (Nav.shuffles[page.key] ?: 0) + 1 }

    /** Deletes the file of a photo that came through the directory picker, or on a system before Android 11. */
    fun deleteDirectly(context: Context, photo: Photo): Boolean = runCatching {
        val uri = Uri.parse(photo.uri)
        if (DocumentsContract.isDocumentUri(context, uri)) DocumentsContract.deleteDocument(context.contentResolver, uri) else context.contentResolver.delete(uri, null, null) > 0
    }.getOrDefault(false)
}

/** A field to write in, in the theme's field roles. */
@Composable
fun SkTextField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, singleLine: Boolean = false, hint: String = "", onFocus: ((Boolean) -> Unit)? = null) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.fillMaxWidth().border(SkUi.dp(SkSize.PILL_REGULAR), SkUi.color(SkRole.FIELD_FRAME), shape).padding(horizontal = 12.dp, vertical = 10.dp)) {
        if (value.isEmpty() && hint.isNotEmpty()) Text(hint, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
        BasicTextField(
            value, onChange, Modifier.fillMaxWidth().then(if (singleLine) Modifier else Modifier.heightIn(min = 72.dp))
                .then(if (onFocus != null) Modifier.onFocusChanged { onFocus(it.isFocused) } else Modifier), singleLine = singleLine,
            textStyle = TextStyle(color = SkUi.color(SkRole.FIELD_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp), cursorBrush = SolidColor(SkUi.color(SkRole.FIELD_CURSOR)),
        )
    }
}

/** The dialogs of [Actions], drawn over every screen. */
@Composable
fun ActionDialogs() {
    val context = LocalContext.current
    val locale = appLocale()
    Actions.tagging?.let { id -> TagDialog(id) { Actions.tagging = null } }
    if (Actions.taggingMany.isNotEmpty()) TagManyDialog(Actions.taggingMany) { Actions.taggingMany = emptyList() }

    Actions.info?.let { id ->
        val photo = anyPhoto(id)
        if (photo == null) { Actions.info = null; return@let }
        var comment by remember(id) { mutableStateOf(photo.comment) }
        SkDialog(
            onDismiss = { Actions.info = null }, title = stringResource(R.string.menu_info), icon = Icons.Rounded.Info, iconTint = SkUi.color(SkRole.ICON_CONTACT),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { Actions.info = null }
                SkPill(stringResource(R.string.sk_ok), main = true) {
                    Actions.info = null
                    if (id > 0 && comment.trim() != photo.comment) Work.scope.launch { Library.setComment(context.applicationContext, id, comment) }
                }
            },
        ) {
            Text(photo.name, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
            Text(Captions.fullDate(photo.taken, locale) + "  " + Captions.time(photo.taken), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            Text(photo.dir, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            if (photo.width > 0 && photo.height > 0) Text("${photo.width} × ${photo.height}", color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            // What the file itself says: read when the dialog opens, off the main thread.
            val details by androidx.compose.runtime.produceState<PhotoDetails?>(null, id) { value = offMain { PhotoDetails.read(context.applicationContext, photo, locale) } }
            details?.let { found ->
                @Composable
                fun Line(label: Int, value: String) { if (value.isNotEmpty()) Text(stringResource(label, value), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp()) }
                Line(R.string.info_camera, found.camera)
                Line(R.string.info_exposure, found.exposure)
                Line(R.string.info_length, found.length)
                Line(R.string.info_file, found.size)
                Line(R.string.info_place, found.place)
            }
            // A comment is the diary's; a picture outside it has none.
            if (id > 0) SkTextField(comment, { comment = it }, Modifier.padding(top = 10.dp), hint = stringResource(R.string.info_comment_hint))
        }
    }

    // A PDF: which pages, then where to; the system's own dialog asks for the place — a file, or a directory when the pages need several.
    var pdfPages by remember { mutableStateOf<List<DiaryPage>?>(null) }
    // A journey's book carries the journey's name in the name of its file.
    val pdfJourney = journeyFile(Library.book(Nav.bookId), appLocale())
    fun pdfName(pages: List<DiaryPage>) = "hyakumanshunkan_" + (if (pdfJourney.isEmpty()) "" else pdfJourney + "_") + (pages.firstOrNull()?.let { Captions.at(it.start).toLocalDate().toString() } ?: "book")
    val pdfPlace = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val pages = pdfPages
        pdfPages = null
        if (uri != null && pages != null) Actions.writePdf(context, listOf(pages)) { uri }
    }
    val pdfDirectory = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        val pages = pdfPages
        pdfPages = null
        if (tree != null && pages != null) {
            val resolver = context.applicationContext.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val name = pdfName(pages)
            Actions.writePdf(context, pages.chunked(Actions.PDF_PAGES)) { part -> DocumentsContract.createDocument(resolver, parent, "application/pdf", "${name}_${part + 1}.pdf") }
        }
    }
    Actions.pdfAsk?.let { (pages, open) ->
        val at = open?.let { Captions.at(it.start) }
        val month = if (at == null) emptyList() else pages.filter { Captions.at(it.start).let { d -> d.year == at.year && d.monthValue == at.monthValue } }
        val year = if (at == null) emptyList() else pages.filter { Captions.at(it.start).year == at.year }
        val onward = pages.drop(pages.indexOf(open).coerceAtLeast(0))
        fun make(chosen: List<DiaryPage>) {
            Actions.pdfAsk = null
            pdfPages = chosen
            Nav.keepPages = true
            val asked = runCatching { if (chosen.size <= Actions.PDF_PAGES) pdfPlace.launch(pdfName(chosen) + ".pdf") else pdfDirectory.launch(null) }
            if (asked.isFailure) SkToast.show(context.getString(R.string.pdf_failed), long = true)
        }
        @Composable
        fun label(text: Int, pages: List<DiaryPage>): String {
            val files = (pages.size + Actions.PDF_PAGES - 1) / Actions.PDF_PAGES
            return if (files <= 1) stringResource(text, pages.size) else stringResource(text, pages.size) + " " + stringResource(R.string.pdf_files, files)
        }
        SkDialog(
            onDismiss = { Actions.pdfAsk = null }, title = stringResource(R.string.menu_pdf), icon = Icons.Rounded.PictureAsPdf, iconTint = SkUi.color(SkRole.ICON_SHARE),
            buttons = { SkPill(stringResource(R.string.sk_cancel)) { Actions.pdfAsk = null } },
        ) {
            androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                if (month.isNotEmpty()) SkPill(label(R.string.pdf_month, month), main = true, fillWidth = true, opens = true, icon = Icons.Rounded.PictureAsPdf, iconTint = SkUi.color(SkRole.ICON_SHARE)) { make(month) }
                if (year.size > month.size) SkPill(label(R.string.pdf_year, year), fillWidth = true, opens = true, icon = Icons.Rounded.PictureAsPdf, iconTint = SkUi.color(SkRole.ICON_SHARE)) { make(year) }
                if (onward.size < pages.size) SkPill(label(R.string.pdf_onward, onward), fillWidth = true, opens = true, icon = Icons.Rounded.PictureAsPdf, iconTint = SkUi.color(SkRole.ICON_SHARE)) { make(onward) }
                SkPill(label(R.string.pdf_all, pages), fillWidth = true, opens = true, icon = Icons.Rounded.PictureAsPdf, iconTint = SkUi.color(SkRole.ICON_SHARE)) { make(pages) }
                Text(stringResource(R.string.pdf_note, Actions.PDF_PAGES), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            }
        }
    }
    Actions.pdfProgress?.let { (drawn, all) ->
        SkDialog(onDismiss = {}, title = stringResource(R.string.menu_pdf), icon = Icons.Rounded.PictureAsPdf, iconTint = SkUi.color(SkRole.ICON_SHARE),
            buttons = { SkPill(stringResource(R.string.sk_cancel)) { Actions.pdfStop = true } }) {
            Text(stringResource(R.string.pdf_progress, drawn, all), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
        }
    }

    Actions.dayNote?.let { key ->
        val period = BookSettings.current().period.ordinal
        var text by remember(key) { mutableStateOf(Library.dayNotes[period to key].orEmpty()) }
        SkDialog(
            onDismiss = { Actions.dayNote = null }, title = stringResource(R.string.menu_day_note), icon = Icons.Rounded.EditNote, iconTint = SkUi.color(SkRole.ICON_CONTACT),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { Actions.dayNote = null }
                SkPill(stringResource(R.string.sk_ok), main = true) {
                    Actions.dayNote = null
                    Work.scope.launch { Library.setDayNote(context.applicationContext, period, key, text) }
                }
            },
        ) { SkTextField(text, { text = it }, hint = stringResource(R.string.day_note_hint)) }
    }

    if (Actions.reading) {
        val book = Library.book(Nav.bookId)
        if (!Reading.offered(book)) Actions.reading = false
        else SkDialog(
            onDismiss = { Actions.reading = false }, title = stringResource(R.string.menu_reading), icon = Icons.Rounded.Tune, iconTint = SkUi.color(SkRole.ICON_CONTACT), wide = true,
            buttons = { SkPill(stringResource(R.string.sk_ok), main = true) { Actions.reading = false } },
        ) {
            val own = Reading.of(book)
            fun set(period: Int = own.period, newest: Int = own.newest, most: Int = own.most) = Reading.set(context, book, period, newest, most)
            androidx.compose.foundation.layout.Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.set_period), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                listOf(-1 to R.string.reading_follow, 0 to R.string.set_period_day, 1 to R.string.set_period_week, 2 to R.string.set_period_none).forEach { (value, label) ->
                    SkPill(stringResource(label), main = own.period == value, fillWidth = true, icon = Icons.Rounded.CalendarViewDay, iconTint = SkUi.color(SkRole.ICON_VIEW)) { set(period = value) }
                }
                Text(stringResource(if (Reading.oneDay(book)) R.string.reading_one_day_note else R.string.reading_period_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                Text(stringResource(R.string.set_order), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp))
                listOf(-1 to R.string.reading_follow, 1 to R.string.set_order_newest, 0 to R.string.set_order_oldest).forEach { (value, label) ->
                    SkPill(stringResource(label), main = own.newest == value, fillWidth = true, icon = Icons.Rounded.SwapVert, iconTint = SkUi.color(SkRole.ICON_VIEW)) { set(newest = value) }
                }
                Text(stringResource(R.string.set_max_photos), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp(), modifier = Modifier.padding(top = 8.dp))
                SkPill(stringResource(R.string.reading_follow), main = own.most !in 1..9, fillWidth = true, icon = Icons.Rounded.GridView, iconTint = SkUi.color(SkRole.ICON_VIEW)) { set(most = -1) }
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                ) { (1..9).forEach { count -> SkPill(count.toString(), main = own.most == count) { set(most = count) } } }
            }
        }
    }

    Actions.focus?.let { id ->
        val photo = Library.photo(id)
        if (photo == null) { Actions.focus = null; return@let }
        var point by remember(id) { mutableStateOf(Offset(photo.focusX, photo.focusY)) }
        SkDialog(
            onDismiss = { Actions.focus = null }, title = stringResource(R.string.menu_focus), icon = Icons.Rounded.CenterFocusStrong, iconTint = SkUi.color(SkRole.ICON_CONTACT), wide = true,
            buttons = {
                SkPill(stringResource(R.string.focus_centre)) { point = Offset(0.5f, 0.5f) }
                SkPill(stringResource(R.string.sk_cancel)) { Actions.focus = null }
                SkPill(stringResource(R.string.sk_ok), main = true) {
                    Actions.focus = null
                    Work.scope.launch { Library.setFocus(context.applicationContext, id, point.x, point.y) }
                }
            },
        ) {
            Text(stringResource(R.string.focus_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            BoxWithConstraints(Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(max = 420.dp).aspectRatio(photo.aspect, matchHeightConstraintsFirst = photo.aspect < 0.8f)) {
                val w = constraints.maxWidth.toFloat()
                val h = constraints.maxHeight.toFloat()
                PhotoImage(photo.uri, photo.rotation, maxOf(w, h).toInt(), Modifier.fillMaxSize(), crop = false, turn = photo.turn)
                Box(
                    Modifier.fillMaxSize()
                        .pointerInput(Unit) { detectTapGestures { point = Offset((it.x / w).coerceIn(0f, 1f), (it.y / h).coerceIn(0f, 1f)) } }
                        .pointerInput(Unit) { detectDragGestures { change, _ -> point = Offset((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f)) } },
                )
                // The point of sight: a ring in the accent with a dark one around it, so that it shows on any photo.
                Box(
                    Modifier.offset { IntOffset((point.x * w).roundToInt() - 18.dp.roundToPx(), (point.y * h).roundToInt() - 18.dp.roundToPx()) }.size(36.dp)
                        .border(5.dp, SkUi.color(SkRole.SELECT_GROUND), CircleShape).padding(1.5.dp).border(2.dp, SkUi.color(SkRole.SELECT_ON), CircleShape),
                )
            }
        }
    }

    Actions.remove?.let { id ->
        SkDialog(
            onDismiss = { Actions.remove = null }, title = stringResource(R.string.menu_remove), icon = Icons.Rounded.RemoveCircleOutline, iconTint = SkUi.color(SkRole.ICON_DELETE),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { Actions.remove = null }
                SkPill(stringResource(R.string.remove_confirm), main = true, destructive = true) {
                    Actions.remove = null
                    Work.scope.launch { Library.remove(context.applicationContext, listOf(id)) }
                }
            },
        ) { Text(stringResource(R.string.remove_ask), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp) }
    }

    // The system asks once more before a file of the phone's pictures is deleted; only its "yes" takes the photo out of the diary.
    var deleting by remember { mutableStateOf<Long?>(null) }
    val systemAsk = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val id = deleting
        deleting = null
        if (id != null && result.resultCode == Activity.RESULT_OK) {
            Work.scope.launch { Library.remove(context.applicationContext, listOf(id)) }
            SkToast.show(context.getString(R.string.delete_done))
        }
    }
    Actions.delete?.let { id ->
        val photo = Library.photo(id)
        if (photo == null) { Actions.delete = null; return@let }
        SkDialog(
            onDismiss = { Actions.delete = null }, title = stringResource(R.string.menu_delete), icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE), warns = true,
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { Actions.delete = null }
                SkPill(stringResource(R.string.sk_diag_purge_confirm), main = true, destructive = true) {
                    Actions.delete = null
                    val uri = Uri.parse(photo.uri)
                    if (Build.VERSION.SDK_INT >= 30 && photo.uri.startsWith("content://media/")) {
                        deleting = id
                        Nav.keepPages = true
                        val asked = runCatching { systemAsk.launch(IntentSenderRequest.Builder(MediaStore.createDeleteRequest(context.contentResolver, listOf(uri)).intentSender).build()) }
                        if (asked.isFailure) { deleting = null; SkToast.show(context.getString(R.string.delete_failed), long = true) }
                    } else Work.scope.launch {
                        if (Actions.deleteDirectly(context.applicationContext, photo)) {
                            Library.remove(context.applicationContext, listOf(id))
                            SkToast.show(context.getString(R.string.delete_done))
                        } else SkToast.show(context.getString(R.string.delete_failed), long = true)
                    }
                }
            },
        ) {
            Text(stringResource(R.string.delete_ask, photo.name), color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp)
            Text(photo.dir, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
        }
    }
}

/** What a photo's file says about itself, in words: its camera, how it was exposed, how long a video is, how large the file is, and where it was taken. */
class PhotoDetails(val camera: String, val exposure: String, val length: String, val size: String, val place: String) {
    companion object {
        fun read(context: Context, photo: Photo, locale: java.util.Locale): PhotoDetails {
            val uri = Uri.parse(photo.uri)
            var camera = ""
            var exposure = ""
            var length = ""
            if (photo.video) runCatching {
                val film = android.media.MediaMetadataRetriever()
                try {
                    film.setDataSource(context, uri)
                    film.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { ms ->
                        val seconds = (ms + 500) / 1000
                        length = if (seconds >= 3600) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60) else String.format(java.util.Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
                    }
                } finally {
                    runCatching { film.release() }
                }
            }
            else runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = android.media.ExifInterface(stream)
                    val make = exif.getAttribute(android.media.ExifInterface.TAG_MAKE).orEmpty().trim()
                    val model = exif.getAttribute(android.media.ExifInterface.TAG_MODEL).orEmpty().trim()
                    camera = if (model.startsWith(make, ignoreCase = true)) model else "$make $model".trim()
                    val parts = ArrayList<String>()
                    exif.getAttributeDouble(android.media.ExifInterface.TAG_F_NUMBER, 0.0).takeIf { it > 0 }?.let { parts += "f/" + String.format(java.util.Locale.ROOT, "%.1f", it) }
                    exif.getAttributeDouble(android.media.ExifInterface.TAG_EXPOSURE_TIME, 0.0).takeIf { it > 0 }?.let {
                        parts += (if (it >= 1) String.format(java.util.Locale.ROOT, "%.1f", it) else "1/" + Math.round(1 / it)) + " s"
                    }
                    @Suppress("DEPRECATION")
                    exif.getAttributeInt(android.media.ExifInterface.TAG_ISO_SPEED_RATINGS, 0).takeIf { it > 0 }?.let { parts += "ISO $it" }
                    (exif.getAttributeInt(android.media.ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0).takeIf { it > 0 }?.toDouble()
                        ?: exif.getAttributeDouble(android.media.ExifInterface.TAG_FOCAL_LENGTH, 0.0).takeIf { it > 0 })?.let { parts += Math.round(it).toString() + " mm" }
                    exposure = parts.joinToString(" · ")
                }
            }
            val bytes = runCatching { context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } }.getOrNull() ?: -1L
            val size = if (bytes > 0) android.text.format.Formatter.formatShortFileSize(context, bytes) else ""
            var place = ""
            if (!photo.lat.isNaN() && !photo.lon.isNaN()) {
                val spot = String.format(java.util.Locale.ROOT, "%.5f, %.5f", photo.lat, photo.lon)
                val town = runCatching { JourneyNames.towns(context).let { towns -> towns.nearest(photo.lat, photo.lon, 30.0).takeIf { it >= 0 }?.let { towns.name(it, locale.language) } } }.getOrNull()
                place = if (town.isNullOrEmpty()) spot else "$town · $spot"
            }
            return PhotoDetails(camera, exposure, length, size, place)
        }
    }
}
