package shiroikuma.hyakumanshunkan.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Face
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Today
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Attractions
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SocialDistance
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.sk.SkToast
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.index.Indexer
import shiroikuma.hyakumanshunkan.sk.ActionRow
import shiroikuma.hyakumanshunkan.sk.NumberRow
import shiroikuma.hyakumanshunkan.sk.RowNote
import shiroikuma.hyakumanshunkan.sk.SkDialog
import shiroikuma.hyakumanshunkan.sk.SkPill
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.sk.ToggleRow
import shiroikuma.hyakumanshunkan.sk.noteSp
import shiroikuma.hyakumanshunkan.sk.skRow

/** A choice of one among few: every option a full-width pill, the chosen one the thick one. */
@Composable
internal fun ChoiceRow(title: Int, options: List<Int>, chosen: Int, icon: ImageVector, description: String? = null, level: Int = 1, onChoose: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ActionRow(stringResource(R.string.choice_row, stringResource(title), stringResource(options[chosen.coerceIn(options.indices)])), icon, description = description, level = level, opens = true, find = stringResource(title)) { open = true }
    if (open) {
        SkDialog(onDismiss = { open = false }, title = stringResource(title), icon = icon, buttons = { SkPill(stringResource(R.string.sk_cancel)) { open = false } }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { i, label ->
                    SkPill(stringResource(label), main = i == chosen, fillWidth = true, icon = icon, iconTint = SkUi.color(SkRole.ICON_VIEW)) { onChoose(i); open = false }
                }
            }
        }
    }
}

/** What the UI page's search finds in "Diary": every row of [DiarySettings], with its description and options. */
internal val diaryRows = listOf(
    skRow(R.string.set_period, R.string.set_period_day, R.string.set_period_week, R.string.set_period_none, R.string.set_period_note),
    skRow(R.string.set_order, R.string.set_order_newest, R.string.set_order_oldest),
    skRow(R.string.set_max_photos, R.string.set_max_photos_note),
    skRow(R.string.set_day_start, R.string.set_day_start_note),
    skRow(R.string.set_curl, R.string.set_curl_note),
    skRow(R.string.set_curl_millis, R.string.set_curl_millis_note),
    skRow(R.string.set_sound),
    skRow(R.string.set_faces, R.string.set_faces_note),
    skRow(R.string.set_slide_seconds),
    skRow(R.string.set_save_dir, R.string.set_save_dir_note),
)

/** What the search finds in "Finding photos": every row of [ImportSettings]. */
internal val importRows = listOf(
    skRow(R.string.set_scan_on_start, R.string.set_scan_on_start_note),
    skRow(R.string.set_no_screenshots, R.string.set_no_screenshots_note),
    skRow(R.string.set_videos, R.string.set_videos_note),
    skRow(R.string.set_excluded_dirs, R.string.set_excluded_dirs_note),
    skRow(R.string.import_from_camera),
    skRow(R.string.import_from_directory),
)

/** What the search finds of [PageShown]. */
internal val pageShownRows = listOf(
    skRow(R.string.set_show_heading, R.string.set_show_heading_note), skRow(R.string.set_show_day), skRow(R.string.set_show_weekday), skRow(R.string.set_show_month),
    skRow(R.string.set_show_year), skRow(R.string.set_show_time), skRow(R.string.set_show_count, R.string.set_show_count_note), skRow(R.string.set_show_note),
)

/** The UI page's "Pages" begins with what a page shows of its day: a switch for every part, all on at first. */
@Composable
internal fun PageShown() {
    shiroikuma.hyakumanshunkan.sk.SubHeader(stringResource(R.string.sk_ui_sub_shown))
    @Composable
    fun row(key: String, title: Int, icon: ImageVector, note: Int? = null) =
        ToggleRow(stringResource(title), AppState.bool(key, true), description = note?.let { stringResource(it) }, level = 2, icon = icon) { AppState.set(key, it) }
    row(Shown.HEADING, R.string.set_show_heading, Icons.Rounded.CalendarMonth, R.string.set_show_heading_note)
    row(Shown.DAY, R.string.set_show_day, Icons.Rounded.Today)
    row(Shown.WEEKDAY, R.string.set_show_weekday, Icons.Rounded.CalendarViewWeek)
    row(Shown.MONTH, R.string.set_show_month, Icons.Rounded.CalendarViewMonth)
    row(Shown.YEAR, R.string.set_show_year, Icons.Rounded.Event)
    row(Shown.TIME, R.string.set_show_time, Icons.Rounded.Schedule)
    row(Shown.COUNT, R.string.set_show_count, Icons.Rounded.GridView, R.string.set_show_count_note)
    row(Shown.NOTE, R.string.set_show_note, Icons.AutoMirrored.Rounded.Notes)
}

/** What the search finds of [ShelfBooks]. */
internal val shelfRows = listOf(
    skRow(R.string.book_on_this_day, R.string.set_shelf_today_note), skRow(R.string.book_years, R.string.set_shelf_years_note), skRow(R.string.book_any_day, R.string.set_shelf_any_note), skRow(R.string.book_pick, R.string.set_shelf_pick_note), skRow(R.string.tag_manage, R.string.tag_manage_note),
    skRow(R.string.book_coaster, R.string.set_shelf_coaster_note), skRow(R.string.book_kept, R.string.set_shelf_kept_note), skRow(R.string.set_shelf_notes, R.string.set_shelf_notes_note),
    skRow(R.string.set_shelf_journeys, R.string.set_shelf_journeys_note), skRow(R.string.set_shelf_abroad, R.string.set_shelf_abroad_note), skRow(R.string.set_shelf_order, R.string.set_shelf_order_note), skRow(R.string.set_shelf_by_hand, R.string.set_shelf_by_hand_note), skRow(R.string.set_shelf_back, R.string.set_shelf_back_note),
    skRow(R.string.set_home, R.string.set_home_note, R.string.set_home_zone, R.string.set_home_lat, R.string.set_home_lon), skRow(R.string.set_home_radius), skRow(R.string.set_places, R.string.set_places_note),
)

/**
 * The UI page's "Bookshelf" begins with the books the diary puts there by itself — a switch for
 * each kind — and with where home is, from which the journeys are told.
 */
@Composable
internal fun ShelfBooks() {
    val context = LocalContext.current
    val off = ShelfOff.all()
    shiroikuma.hyakumanshunkan.sk.SubHeader(stringResource(R.string.sk_ui_sub_shelf_books))
    @Composable
    fun row(key: String, title: Int, note: Int, icon: ImageVector) =
        ToggleRow(stringResource(title), key !in off, description = stringResource(note), level = 2, icon = icon) { ShelfOff.set(key, !it) }
    row(ShelfOff.TODAY, R.string.book_on_this_day, R.string.set_shelf_today_note, Icons.Rounded.Today)
    row(ShelfOff.YEARS, R.string.book_years, R.string.set_shelf_years_note, Icons.Rounded.CalendarViewMonth)
    row(ShelfOff.ANY, R.string.book_any_day, R.string.set_shelf_any_note, Icons.Rounded.Casino)
    row(ShelfOff.PICK, R.string.book_pick, R.string.set_shelf_pick_note, Icons.Rounded.Event)
    row(ShelfOff.COASTER, R.string.book_coaster, R.string.set_shelf_coaster_note, Icons.Rounded.Attractions)
    row(ShelfOff.KEPT, R.string.book_kept, R.string.set_shelf_kept_note, Icons.Rounded.Bookmarks)
    row(ShelfOff.NOTES, R.string.set_shelf_notes, R.string.set_shelf_notes_note, Icons.AutoMirrored.Rounded.Notes)
    row(ShelfOff.JOURNEYS, R.string.set_shelf_journeys, R.string.set_shelf_journeys_note, Icons.Rounded.Flight)
    ToggleRow(stringResource(R.string.set_shelf_abroad), AppState.bool(ShelfOff.ABROAD, false), description = stringResource(R.string.set_shelf_abroad_note), level = 2, icon = Icons.Rounded.Public) { AppState.set(ShelfOff.ABROAD, it) }
    ActionRow(stringResource(R.string.set_shelf_order), Icons.Rounded.SwapVert, SkRole.ICON_CALL, description = stringResource(R.string.set_shelf_order_note), level = 2) { AppState.remove(ShelfOff.ORDER) }
    ActionRow(stringResource(R.string.set_shelf_by_hand), Icons.Rounded.Flight, SkRole.ICON_BLOCK, description = stringResource(R.string.set_shelf_by_hand_note), level = 2) { ByHand.forget() }
    ActionRow(stringResource(R.string.set_shelf_back), Icons.Rounded.RestartAlt, SkRole.ICON_CALL, description = stringResource(R.string.set_shelf_back_note), level = 2) { ShelfOff.putBack() }
    var managing by remember { mutableStateOf(false) }
    ActionRow(stringResource(R.string.tag_manage), Icons.Rounded.Sell, SkRole.ICON_CALL, description = stringResource(R.string.tag_manage_note), level = 2) { managing = true }
    if (managing) TagsManager { managing = false }

    shiroikuma.hyakumanshunkan.sk.SubHeader(stringResource(R.string.sk_ui_sub_home))
    var open by remember { mutableStateOf(false) }
    ActionRow(stringResource(R.string.set_home), Icons.Rounded.Home, description = stringResource(R.string.set_home_note) + "\n" + Home.zone + " · " + String.format(java.util.Locale.ROOT, "%.4f, %.4f", Home.lat, Home.lon),
        level = 2, opens = true) { open = true }
    val km = stringResource(R.string.set_home_radius_value)
    NumberRow(stringResource(R.string.set_home_radius), Home.radius, 50, 10, 500, 10, text = { String.format(km, it) }, level = 2, icon = Icons.Rounded.SocialDistance,
        onReset = { AppState.remove(Home.RADIUS) }) { AppState.set(Home.RADIUS, it) }
    // The system hides a photo's coordinates until it is allowed to tell them; then the photos are read again.
    val placed = remember(Library.revision) { Library.photos.count { !it.lat.isNaN() } }
    val pass = shiroikuma.hyakumanshunkan.index.Places
    // Says what it does and what came of it: on most phones Android allows the coordinates together with the photos, without asking, and the reading itself shows nothing.
    fun readNow() {
        val app = context.applicationContext
        SkToast.show(app.getString(R.string.set_places_reading))
        Work.scope.launch {
            pass.readAgain(app)
            SkToast.show(app.getString(R.string.set_places_count, Library.photos.count { !it.lat.isNaN() }, Library.photos.size), long = true)
        }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) readNow() else SkToast.show(context.getString(R.string.set_places_denied), long = true)
    }
    val allowed = pass.allowed(context)
    ActionRow(stringResource(R.string.set_places), Icons.Rounded.MyLocation, SkRole.ICON_SHARE,
        description = stringResource(R.string.set_places_note) + "\n" + stringResource(if (allowed) R.string.set_places_allowed else R.string.set_places_hidden) + "\n" + stringResource(R.string.set_places_count, placed, Library.photos.size), level = 2) {
        val permission = pass.permission
        if (permission != null && !pass.allowed(context)) ask.launch(permission) else readNow()
    }
    if (open) {
        var zone by remember { mutableStateOf(Home.zone) }
        var lat by remember { mutableStateOf(Home.lat.toString()) }
        var lon by remember { mutableStateOf(Home.lon.toString()) }
        var wrong by remember { mutableStateOf(false) }
        SkDialog(onDismiss = { open = false }, title = stringResource(R.string.set_home), icon = Icons.Rounded.Home,
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { open = false }
                SkPill(stringResource(R.string.sk_ok), main = true) {
                    val a = lat.trim().replace(',', '.').toDoubleOrNull()
                    val o = lon.trim().replace(',', '.').toDoubleOrNull()
                    if (a == null || o == null || a !in -90.0..90.0 || o !in -180.0..180.0 || runCatching { java.time.ZoneId.of(zone.trim()) }.isFailure) wrong = true
                    else { AppState.set(Home.ZONE, zone.trim()); AppState.set(Home.LAT, a.toString()); AppState.set(Home.LON, o.toString()); open = false }
                }
            }) {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                if (wrong) Text(stringResource(R.string.set_home_bad), color = SkUi.color(SkRole.TEXT_UNSET), fontSize = noteSp())
                Text(stringResource(R.string.set_home_zone), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                SkTextField(zone, { zone = it }, singleLine = true)
                Text(stringResource(R.string.set_home_lat), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                SkTextField(lat, { lat = it }, singleLine = true)
                Text(stringResource(R.string.set_home_lon), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                SkTextField(lon, { lon = it }, singleLine = true)
                // The middle of where the photos were taken: half of them lie north of it, half east.
                SkPill(stringResource(R.string.set_home_most), fillWidth = true, icon = Icons.Rounded.MyLocation, iconTint = SkUi.color(SkRole.ICON_SHARE)) {
                    val with = Library.photos.filter { !it.lat.isNaN() && !it.lon.isNaN() }
                    if (with.isNotEmpty()) { lat = with.map { it.lat }.sorted()[with.size / 2].toString(); lon = with.map { it.lon }.sorted()[with.size / 2].toString() }
                }
            }
        }
    }
}

/** What the search finds of [PaperSetting]. */
internal val paperRows = listOf(skRow(R.string.set_paper, R.string.set_paper_black, R.string.set_paper_white, R.string.set_paper_whole, R.string.set_paper_note))

/** The UI page's "Diary" section: how the book is cut into pages and how they are turned. */
@Composable
internal fun DiarySettings() {
    ChoiceRow(R.string.set_period, listOf(R.string.set_period_day, R.string.set_period_week, R.string.set_period_none), AppState.int(AppState.PERIOD, 0), Icons.Rounded.CalendarViewDay,
        description = stringResource(R.string.set_period_note)) { AppState.set(AppState.PERIOD, it) }
    ChoiceRow(R.string.set_order, listOf(R.string.set_order_newest, R.string.set_order_oldest), AppState.int(AppState.ORDER, 0), Icons.Rounded.SwapVert) { AppState.set(AppState.ORDER, it) }
    val photosText = stringResource(R.string.set_max_photos_value)
    NumberRow(stringResource(R.string.set_max_photos), AppState.int(AppState.MAX_PHOTOS, 5), 5, 1, 9, 1, text = { String.format(photosText, it) }, icon = Icons.Rounded.GridView,
        description = stringResource(R.string.set_max_photos_note), onReset = { AppState.remove(AppState.MAX_PHOTOS) }) { AppState.set(AppState.MAX_PHOTOS, it) }
    NumberRow(stringResource(R.string.set_day_start), AppState.int(AppState.DAY_START, 0), 0, 0, 12, 1, text = { String.format(java.util.Locale.ROOT, "%02d:00", it) }, icon = Icons.Rounded.Schedule,
        description = stringResource(R.string.set_day_start_note), onReset = { AppState.remove(AppState.DAY_START) }) { AppState.set(AppState.DAY_START, it) }
    ToggleRow(stringResource(R.string.set_curl), AppState.bool(AppState.PAGE_CURL, true), description = stringResource(R.string.set_curl_note), icon = Icons.AutoMirrored.Rounded.MenuBook) {
        AppState.set(AppState.PAGE_CURL, it)
    }
    val millisText = stringResource(R.string.set_curl_millis_value)
    NumberRow(stringResource(R.string.set_curl_millis), AppState.int(AppState.CURL_MILLIS, 800), 800, 200, 3000, 100, text = { String.format(millisText, it / 1000f) }, icon = Icons.Rounded.Speed,
        description = stringResource(R.string.set_curl_millis_note), onReset = { AppState.remove(AppState.CURL_MILLIS) }) { AppState.set(AppState.CURL_MILLIS, it) }
    ToggleRow(stringResource(R.string.set_sound), AppState.bool(AppState.PAGE_SOUND, true), icon = Icons.AutoMirrored.Rounded.VolumeUp) { AppState.set(AppState.PAGE_SOUND, it) }
    val context = LocalContext.current
    ToggleRow(stringResource(R.string.set_faces), AppState.bool(AppState.FACES, true), description = stringResource(R.string.set_faces_note), icon = Icons.Rounded.Face) {
        AppState.set(AppState.FACES, it)
        if (it) Work.scope.launch { shiroikuma.hyakumanshunkan.index.Focus.pass(context.applicationContext) }
    }
    val secondsText = stringResource(R.string.set_slide_seconds_value)
    NumberRow(stringResource(R.string.set_slide_seconds), AppState.int(AppState.SLIDE_SECONDS, 5), 5, 2, 60, 1, text = { String.format(secondsText, it) }, icon = Icons.Rounded.Slideshow,
        onReset = { AppState.remove(AppState.SLIDE_SECONDS) }) { AppState.set(AppState.SLIDE_SECONDS, it) }
    SaveDirRow()
}

/** Where saved pages go: a directory under the phone's pictures, named by hand. */
@Composable
private fun SaveDirRow() {
    var open by remember { mutableStateOf(false) }
    ActionRow(stringResource(R.string.set_save_dir), Icons.Rounded.SaveAlt, SkRole.ICON_SHARE, description = "Pictures/" + PageRenderer.directory(), opens = true) { open = true }
    if (open) {
        var name by remember { mutableStateOf(PageRenderer.directory()) }
        SkDialog(onDismiss = { open = false }, title = stringResource(R.string.set_save_dir), icon = Icons.Rounded.SaveAlt, iconTint = SkUi.color(SkRole.ICON_SHARE),
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { open = false }
                SkPill(stringResource(R.string.sk_ok), main = true) { AppState.set(AppState.SAVE_DIR, name.trim()); open = false }
            }) {
            Text(stringResource(R.string.set_save_dir_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            SkTextField(name, { name = it }, Modifier.padding(top = 8.dp), singleLine = true)
        }
    }
}

/** The UI page's "Finding photos" section: what is looked through, when, and what is left out. */
@Composable
internal fun ImportSettings() {
    val context = LocalContext.current
    val actions = rememberImportActions()
    var dirs by remember { mutableStateOf(false) }
    ToggleRow(stringResource(R.string.set_scan_on_start), AppState.bool(AppState.SCAN_ON_START, true), description = stringResource(R.string.set_scan_on_start_note), icon = Icons.Rounded.Search) {
        AppState.set(AppState.SCAN_ON_START, it)
    }
    ToggleRow(stringResource(R.string.set_no_screenshots), AppState.bool(AppState.EXCLUDE_SCREENSHOTS, true), description = stringResource(R.string.set_no_screenshots_note), icon = Icons.Rounded.Screenshot) {
        AppState.set(AppState.EXCLUDE_SCREENSHOTS, it)
    }
    ToggleRow(stringResource(R.string.set_videos), AppState.bool(AppState.VIDEOS, true), description = stringResource(R.string.set_videos_note), icon = Icons.Rounded.Videocam) {
        AppState.set(AppState.VIDEOS, it)
    }
    val excluded = AppState.list(AppState.EXCLUDED_DIRS, '|')
    ActionRow(stringResource(R.string.set_excluded_dirs), Icons.Rounded.FolderOff, SkRole.ICON_BLOCK,
        description = if (excluded.isEmpty()) stringResource(R.string.set_excluded_dirs_none) else excluded.joinToString(", "), opens = true) { dirs = true }
    ActionRow(stringResource(R.string.import_from_camera), Icons.Rounded.ImageSearch, main = true, onClick = actions.camera)
    ActionRow(stringResource(R.string.import_from_directory), Icons.Rounded.FolderOpen, SkRole.ICON_SHARE, opens = true, onClick = actions.directory)

    if (dirs) {
        // The directories under DCIM as the system's index has them now, and those excluded before.
        var found by remember { mutableStateOf<List<Pair<String, Int>>?>(null) }
        LaunchedEffect(Unit) {
            found = withContext(Dispatchers.IO) { if (Indexer.allowed(context)) Indexer.dirs(Indexer.camera(context)) else emptyList() }
        }
        SkDialog(onDismiss = { dirs = false }, title = stringResource(R.string.set_excluded_dirs), icon = Icons.Rounded.FolderOff, iconTint = SkUi.color(SkRole.ICON_BLOCK),
            buttons = { SkPill(stringResource(R.string.sk_close), main = true) { dirs = false } }) {
            Text(stringResource(R.string.set_excluded_dirs_note), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            val list = found
            if (list == null) Text("…", color = SkUi.color(SkRole.TEXT_NOTE))
            else Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                val now = AppState.list(AppState.EXCLUDED_DIRS, '|')
                val all = (list + now.filter { d -> list.none { it.first == d } }.map { it to 0 }).sortedBy { it.first }
                if (all.isEmpty()) Text(stringResource(R.string.set_excluded_dirs_empty), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
                all.forEach { (dir, count) ->
                    ToggleRow(dir, dir in now, description = stringResource(R.string.book_count, count), level = 0, icon = Icons.Rounded.FolderOff, tint = SkRole.ICON_BLOCK) { on ->
                        AppState.set(AppState.EXCLUDED_DIRS, if (on) now + dir else now - dir, '|')
                    }
                }
            }
        }
    }
}

/** The UI page's choice of look: black with yellow writing, white pages and bookshelf, or white everywhere. */
@Composable
internal fun PaperSetting() {
    ChoiceRow(R.string.set_paper, listOf(R.string.set_paper_black, R.string.set_paper_white, R.string.set_paper_whole), shiroikuma.hyakumanshunkan.sk.SkPaper.look, Icons.Rounded.Contrast,
        description = stringResource(R.string.set_paper_note), level = 1) { shiroikuma.hyakumanshunkan.sk.SkPaper.set(it) }
}
