package shiroikuma.hyakumanshunkan.sk

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import shiroikuma.hyakumanshunkan.R

/** The sections of the UI page a role, a measure or a font is set in. */
enum class SkGroup { FOUNDATION, TEXT, BUTTONS, SWITCHES, DIALOGS, MENUS, LISTS, BARS, TOASTS, PAGES, SHELF, VIEWER, NOTES, SEARCH, SECTION_ICONS }

/**
 * The role table. The two primaries and the colours that carry a meaning are written in [Sk], once,
 * and nowhere else in the app: everything the app draws reads a role.
 */
enum class SkRole(val key: String, val group: SkGroup, val default: Int, @StringRes val label: Int) {
    // Foundation
    ACCENT("accent", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_accent),
    GROUND("ground", SkGroup.FOUNDATION, Sk.BLACK, R.string.sk_role_ground),
    SELECTED_GROUND("selected_ground", SkGroup.FOUNDATION, Sk.SELECTED, R.string.sk_role_selected_ground),
    SELECTED_TEXT("selected_text", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_selected_text),
    WARNING("warning", SkGroup.FOUNDATION, Sk.RED, R.string.sk_role_warning),
    PROGRESS("progress", SkGroup.FOUNDATION, Sk.YELLOW, R.string.sk_role_progress),

    // Text
    TEXT_HEADING("text_heading", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_text_heading),
    TEXT_BODY("text_body", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_text_body),
    TEXT_NOTE("text_note", SkGroup.TEXT, Sk.DIM_GOLD, R.string.sk_role_text_note),
    TEXT_UNSET("text_unset", SkGroup.TEXT, Sk.RED, R.string.sk_role_text_unset),
    FIELD_FRAME("field_frame", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_frame),
    FIELD_TEXT("field_text", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_text),
    FIELD_CURSOR("field_cursor", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_field_cursor),
    SELECTION_HANDLE("selection_handle", SkGroup.TEXT, Sk.YELLOW, R.string.sk_role_selection_handle),

    // Buttons
    PILL_FRAME("pill_frame", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_pill_frame),
    PILL_TEXT("pill_text", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_pill_text),
    PILL_GROUND("pill_ground", SkGroup.BUTTONS, Sk.BLACK, R.string.sk_role_pill_ground),
    PILL_DESTRUCTIVE("pill_destructive", SkGroup.BUTTONS, Sk.RED, R.string.sk_role_pill_destructive),
    ICON_BUTTON("icon_button", SkGroup.BUTTONS, Sk.YELLOW, R.string.sk_role_icon_button),

    // Switches and selection marks
    SWITCH_ON("switch_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_switch_on),
    SWITCH_OFF("switch_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_switch_off),
    MARK_ON("mark_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_mark_on),
    MARK_OFF("mark_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_mark_off),
    CHIP_ON("chip_on", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_chip_on),
    CHIP_OFF("chip_off", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_chip_off),
    CHIP_GROUND("chip_ground", SkGroup.SWITCHES, Sk.BLACK, R.string.sk_role_chip_ground),
    SLIDER_ACTIVE("slider_active", SkGroup.SWITCHES, Sk.YELLOW, R.string.sk_role_slider_active),
    SLIDER_TRACK("slider_track", SkGroup.SWITCHES, Sk.SWITCH_OFF, R.string.sk_role_slider_track),

    // Dialogs
    DIALOG_GROUND("dialog_ground", SkGroup.DIALOGS, Sk.BLACK, R.string.sk_role_dialog_ground),
    DIALOG_FRAME("dialog_frame", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_frame),
    DIALOG_TITLE("dialog_title", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_title),
    DIALOG_TEXT("dialog_text", SkGroup.DIALOGS, Sk.YELLOW, R.string.sk_role_dialog_text),

    // Menus
    MENU_GROUND("menu_ground", SkGroup.MENUS, Sk.BLACK, R.string.sk_role_menu_ground),
    MENU_FRAME("menu_frame", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_menu_frame),
    MENU_LABEL("menu_label", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_menu_label),
    MENU_DIVIDER("menu_divider", SkGroup.MENUS, Sk.DARK_ACCENT, R.string.sk_role_menu_divider),
    ICON_VIEW("icon_view", SkGroup.MENUS, Sk.YELLOW, R.string.sk_role_icon_view),
    ICON_CALL("icon_call", SkGroup.MENUS, Sk.GREEN, R.string.sk_role_icon_call),
    ICON_MESSAGE("icon_message", SkGroup.MENUS, Sk.HEAVY_BLUE, R.string.sk_role_icon_message),
    ICON_CONTACT("icon_contact", SkGroup.MENUS, Sk.LIGHT_BLUE, R.string.sk_role_icon_contact),
    ICON_SHARE("icon_share", SkGroup.MENUS, Sk.ORANGE, R.string.sk_role_icon_share),
    ICON_BLOCK("icon_block", SkGroup.MENUS, Sk.ROSE, R.string.sk_role_icon_block),
    ICON_DELETE("icon_delete", SkGroup.MENUS, Sk.RED, R.string.sk_role_icon_delete),

    // Lists, cards and the page's own lines
    CARD_GROUND("card_ground", SkGroup.LISTS, Sk.BLACK, R.string.sk_role_card_ground),
    CARD_FRAME("card_frame", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_card_frame),
    LIST_PRIMARY("list_primary", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_list_primary),
    LIST_SECONDARY("list_secondary", SkGroup.LISTS, Sk.DIM_GOLD, R.string.sk_role_list_secondary),
    LIST_DIVIDER("list_divider", SkGroup.LISTS, Sk.DARK_ACCENT, R.string.sk_role_list_divider),
    ROW_RULE("row_rule", SkGroup.LISTS, Sk.DIM_GOLD, R.string.sk_role_row_rule),
    CHIP_FRAME("chip_frame", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_chip_frame),
    CHIP_TEXT("chip_text", SkGroup.LISTS, Sk.YELLOW, R.string.sk_role_chip_text),

    // Bars: the system's two, and the title bar of a page
    BAR_STATUS("bar_status", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_status),
    BAR_NAVIGATION("bar_navigation", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_navigation),
    BAR_TOP_GROUND("bar_top_ground", SkGroup.BARS, Sk.BLACK, R.string.sk_role_bar_top_ground),
    BAR_TOP_TITLE("bar_top_title", SkGroup.BARS, Sk.YELLOW, R.string.sk_role_bar_top_title),

    // Toasts
    TOAST_GROUND("toast_ground", SkGroup.TOASTS, Sk.BLACK, R.string.sk_role_toast_ground),
    TOAST_FRAME("toast_frame", SkGroup.TOASTS, Sk.YELLOW, R.string.sk_role_toast_frame),
    TOAST_TEXT("toast_text", SkGroup.TOASTS, Sk.YELLOW, R.string.sk_role_toast_text),

    // ---- The app's own surfaces. A new surface gets its group in SkGroup, its roles here and its
    // ---- section on the UI page in the same change.

    // The diary's pages: the ground, the month heading and the caption of a page
    PAGE_GROUND("page_ground", SkGroup.PAGES, Sk.BLACK, R.string.sk_role_page_ground),
    PAGE_MONTH_NUMBER("page_month_number", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_page_month_number),
    PAGE_MONTH_NAME("page_month_name", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_page_month_name),
    PAGE_YEAR("page_year", SkGroup.PAGES, Sk.DIM_GOLD, R.string.sk_role_page_year),
    PAGE_WEEKDAY("page_weekday", SkGroup.PAGES, Sk.DIM_GOLD, R.string.sk_role_page_weekday),
    PAGE_DATE("page_date", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_page_date),
    PAGE_TIME("page_time", SkGroup.PAGES, Sk.DIM_GOLD, R.string.sk_role_page_time),
    PAGE_COUNT("page_count", SkGroup.PAGES, Sk.SWITCH_OFF, R.string.sk_role_page_count),
    PAGE_BACK("page_back", SkGroup.PAGES, Sk.BLACK, R.string.sk_role_page_back),
    PAGE_CURL_GLOW("page_curl_glow", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_page_curl_glow),
    PAGE_NOTE("page_note", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_page_note),
    PAGE_PLAY("page_play", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_page_play),
    GUIDE_GROUND("guide_ground", SkGroup.PAGES, Sk.BLACK, R.string.sk_role_guide_ground),
    GUIDE_TEXT("guide_text", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_guide_text),
    GUIDE_MARK("guide_mark", SkGroup.PAGES, Sk.YELLOW, R.string.sk_role_guide_mark),
    PAGE_PLACEHOLDER("page_placeholder", SkGroup.PAGES, Sk.FAINT, R.string.sk_role_page_placeholder),

    // The bookshelf and the import screen
    SHELF_GROUND("shelf_ground", SkGroup.SHELF, Sk.BLACK, R.string.sk_role_shelf_ground),
    SHELF_SEAM("shelf_seam", SkGroup.SHELF, Sk.FAINT, R.string.sk_role_shelf_seam),
    SHELF_PLANK("shelf_plank", SkGroup.SHELF, Sk.SWITCH_OFF, R.string.sk_role_shelf_plank),
    SHELF_EDGE("shelf_edge", SkGroup.SHELF, Sk.YELLOW, R.string.sk_role_shelf_edge),
    SHELF_SHADOW("shelf_shadow", SkGroup.SHELF, Sk.YELLOW, R.string.sk_role_shelf_shadow),
    SHELF_BRACKET("shelf_bracket", SkGroup.SHELF, Sk.OLIVE, R.string.sk_role_shelf_bracket),
    COVER_GROUND("cover_ground", SkGroup.SHELF, Sk.BLACK, R.string.sk_role_cover_ground),
    COVER_FRAME("cover_frame", SkGroup.SHELF, Sk.YELLOW, R.string.sk_role_cover_frame),
    COVER_TITLE("cover_title", SkGroup.SHELF, Sk.YELLOW, R.string.sk_role_cover_title),
    COVER_COUNT("cover_count", SkGroup.SHELF, Sk.DIM_GOLD, R.string.sk_role_cover_count),
    SELECT_ON("select_on", SkGroup.SHELF, Sk.YELLOW, R.string.sk_role_select_on),
    SELECT_OFF("select_off", SkGroup.SHELF, Sk.SWITCH_OFF, R.string.sk_role_select_off),
    SELECT_GROUND("select_ground", SkGroup.SHELF, Sk.BLACK, R.string.sk_role_select_ground),

    // The viewer of single photos
    VIEWER_GROUND("viewer_ground", SkGroup.VIEWER, Sk.BLACK, R.string.sk_role_viewer_ground),
    VIEWER_COUNT("viewer_count", SkGroup.VIEWER, Sk.YELLOW, R.string.sk_role_viewer_count),
    VIEWER_DATE("viewer_date", SkGroup.VIEWER, Sk.DIM_GOLD, R.string.sk_role_viewer_date),
    DESK_EDGE("desk_edge", SkGroup.VIEWER, Sk.YELLOW, R.string.sk_role_desk_edge),
    DESK_SHADE("desk_shade", SkGroup.VIEWER, Sk.BLACK, R.string.sk_role_desk_shade),

    // Sticky notes: sixteen colours
    NOTE_1("note_1", SkGroup.NOTES, Sk.NOTE[0], R.string.sk_role_note_1),
    NOTE_2("note_2", SkGroup.NOTES, Sk.NOTE[1], R.string.sk_role_note_2),
    NOTE_3("note_3", SkGroup.NOTES, Sk.NOTE[2], R.string.sk_role_note_3),
    NOTE_4("note_4", SkGroup.NOTES, Sk.NOTE[3], R.string.sk_role_note_4),
    NOTE_5("note_5", SkGroup.NOTES, Sk.NOTE[4], R.string.sk_role_note_5),
    NOTE_6("note_6", SkGroup.NOTES, Sk.NOTE[5], R.string.sk_role_note_6),
    NOTE_7("note_7", SkGroup.NOTES, Sk.NOTE[6], R.string.sk_role_note_7),
    NOTE_8("note_8", SkGroup.NOTES, Sk.NOTE[7], R.string.sk_role_note_8),
    NOTE_9("note_9", SkGroup.NOTES, Sk.NOTE[8], R.string.sk_role_note_9),
    NOTE_10("note_10", SkGroup.NOTES, Sk.NOTE[9], R.string.sk_role_note_10),
    NOTE_11("note_11", SkGroup.NOTES, Sk.NOTE[10], R.string.sk_role_note_11),
    NOTE_12("note_12", SkGroup.NOTES, Sk.NOTE[11], R.string.sk_role_note_12),
    NOTE_13("note_13", SkGroup.NOTES, Sk.NOTE[12], R.string.sk_role_note_13),
    NOTE_14("note_14", SkGroup.NOTES, Sk.NOTE[13], R.string.sk_role_note_14),
    NOTE_15("note_15", SkGroup.NOTES, Sk.NOTE[14], R.string.sk_role_note_15),
    NOTE_16("note_16", SkGroup.NOTES, Sk.NOTE[15], R.string.sk_role_note_16),

    // The search: the dot beside each colour word in “What can be searched”, the colour the word names.
    WORD_RED("word_red", SkGroup.SEARCH, Sk.WORD_RED, R.string.sk_role_word_red),
    WORD_ORANGE("word_orange", SkGroup.SEARCH, Sk.WORD_ORANGE, R.string.sk_role_word_orange),
    WORD_YELLOW("word_yellow", SkGroup.SEARCH, Sk.WORD_YELLOW, R.string.sk_role_word_yellow),
    WORD_GREEN("word_green", SkGroup.SEARCH, Sk.WORD_GREEN, R.string.sk_role_word_green),
    WORD_TURQUOISE("word_turquoise", SkGroup.SEARCH, Sk.WORD_TURQUOISE, R.string.sk_role_word_turquoise),
    WORD_BLUE("word_blue", SkGroup.SEARCH, Sk.WORD_BLUE, R.string.sk_role_word_blue),
    WORD_PURPLE("word_purple", SkGroup.SEARCH, Sk.WORD_PURPLE, R.string.sk_role_word_purple),
    WORD_PINK("word_pink", SkGroup.SEARCH, Sk.WORD_PINK, R.string.sk_role_word_pink),
    WORD_GREY("word_grey", SkGroup.SEARCH, Sk.WORD_GREY, R.string.sk_role_word_grey),
    WORD_DARK("word_dark", SkGroup.SEARCH, Sk.WORD_DARK, R.string.sk_role_word_dark),
    WORD_BRIGHT("word_bright", SkGroup.SEARCH, Sk.WORD_BRIGHT, R.string.sk_role_word_bright),
    NOTE_TEXT("note_text", SkGroup.NOTES, Sk.BLACK, R.string.sk_role_note_text),

    // Section icons: what kind of thing a section of the page is
    SEC_BASE("sec_base", SkGroup.SECTION_ICONS, Sk.YELLOW, R.string.sk_role_sec_base),
    SEC_CONTROLS("sec_controls", SkGroup.SECTION_ICONS, Sk.GREEN, R.string.sk_role_sec_controls),
    SEC_WORDS("sec_words", SkGroup.SECTION_ICONS, Sk.LIGHT_BLUE, R.string.sk_role_sec_words),
    SEC_FRAME("sec_frame", SkGroup.SECTION_ICONS, Sk.HEAVY_BLUE, R.string.sk_role_sec_frame),
    SEC_REACH("sec_reach", SkGroup.SECTION_ICONS, Sk.ORANGE, R.string.sk_role_sec_reach),
    SEC_WARN("sec_warn", SkGroup.SECTION_ICONS, Sk.RED, R.string.sk_role_sec_warn),
    SEC_FLASH("sec_flash", SkGroup.SECTION_ICONS, Sk.ROSE, R.string.sk_role_sec_flash),
}

/** How a measure is counted and shown. */
enum class SkUnit { DP_HUNDREDTHS, DP, SP, PERCENT, WEIGHT }

/** Every measure the page sets with a slider. Frame widths go down to 0. */
enum class SkSize(val key: String, val group: SkGroup, val default: Int, val min: Int, val max: Int, val step: Int, val unit: SkUnit, @StringRes val label: Int) {
    TEXT_SCALE("text_scale", SkGroup.TEXT, 100, 70, 160, 5, SkUnit.PERCENT, R.string.sk_size_text_scale),
    TEXT_WEIGHT("text_weight", SkGroup.TEXT, 400, 100, 900, 100, SkUnit.WEIGHT, R.string.sk_size_text_weight),
    HEADING_SIZE("heading_size", SkGroup.TEXT, 20, 12, 36, 1, SkUnit.SP, R.string.sk_size_heading_size),
    HEADING_WEIGHT("heading_weight", SkGroup.TEXT, 700, 100, 900, 100, SkUnit.WEIGHT, R.string.sk_size_heading_weight),
    LABEL_SIZE("label_size", SkGroup.TEXT, 16, 10, 28, 1, SkUnit.SP, R.string.sk_size_label_size),
    NOTE_SIZE("note_size", SkGroup.TEXT, 13, 8, 24, 1, SkUnit.SP, R.string.sk_size_note_size),

    PILL_MAIN("pill_main", SkGroup.BUTTONS, 300, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_pill_main),
    PILL_REGULAR("pill_regular", SkGroup.BUTTONS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_pill_regular),
    PILL_ROUNDNESS("pill_roundness", SkGroup.BUTTONS, 100, 0, 100, 5, SkUnit.PERCENT, R.string.sk_size_pill_roundness),

    SWITCH_OUTLINE("switch_outline", SkGroup.SWITCHES, 200, 0, 600, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_switch_outline),

    DIALOG_FRAME("dialog_frame_width", SkGroup.DIALOGS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_dialog_frame),
    DIALOG_RADIUS("dialog_radius", SkGroup.DIALOGS, 20, 0, 40, 1, SkUnit.DP, R.string.sk_size_dialog_radius),

    MENU_FRAME("menu_frame_width", SkGroup.MENUS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_menu_frame),

    CARD_FRAME("card_frame_width", SkGroup.LISTS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_card_frame),
    CARD_RADIUS("card_radius", SkGroup.LISTS, 20, 0, 40, 1, SkUnit.DP, R.string.sk_size_card_radius),
    DIVIDER("divider_width", SkGroup.LISTS, 100, 0, 400, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_divider),
    INDENT("indent", SkGroup.LISTS, 28, 8, 56, 2, SkUnit.DP, R.string.sk_size_indent),
    ROW_PADDING("row_padding", SkGroup.LISTS, 2, 0, 16, 1, SkUnit.DP, R.string.sk_size_row_padding),
    GROUP_SPACING("group_spacing", SkGroup.LISTS, 14, 0, 40, 1, SkUnit.DP, R.string.sk_size_group_spacing),

    TOAST_FRAME("toast_frame_width", SkGroup.TOASTS, 125, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_toast_frame),

    PAGE_GAP("page_gap", SkGroup.PAGES, 3, 0, 16, 1, SkUnit.DP, R.string.sk_size_page_gap),
    PAGE_DATE_SIZE("page_date_size", SkGroup.PAGES, 34, 14, 72, 1, SkUnit.SP, R.string.sk_size_page_date),
    WIDGET_DATE_SIZE("widget_date_size", SkGroup.PAGES, 15, 9, 32, 1, SkUnit.SP, R.string.sk_size_widget_date),
    PAGE_MONTH_SIZE("page_month_size", SkGroup.PAGES, 64, 32, 120, 2, SkUnit.SP, R.string.sk_size_page_month),

    COVER_FRAME("cover_frame_width", SkGroup.SHELF, 200, 0, 800, 25, SkUnit.DP_HUNDREDTHS, R.string.sk_size_cover_frame),
    SHELF_PLANK("shelf_plank_width", SkGroup.SHELF, 1400, 400, 4000, 100, SkUnit.DP_HUNDREDTHS, R.string.sk_size_shelf_plank),
    COVER_WIDTH("cover_width", SkGroup.SHELF, 170, 20, 1000, 10, SkUnit.DP, R.string.sk_size_cover_width),
    THUMB_WIDTH("thumb_width", SkGroup.SHELF, 88, 56, 160, 4, SkUnit.DP, R.string.sk_size_thumb_width),
}

/** The settable fonts. A value is an id of [SkFonts]. */
enum class SkFont(val key: String, @StringRes val label: Int, val default: String = SkFonts.SYSTEM) {
    TEXT("text", R.string.sk_font_text),
    HEADING("heading", R.string.sk_font_heading),
    PAGE("page", R.string.sk_font_page, SkFonts.SERIF),
}

/** The values written once: the two primaries, and the colours that carry a meaning. */
object Sk {
    const val YELLOW = 0xFFFFFF00.toInt()
    const val BLACK = 0xFF000000.toInt()
    const val DIM_GOLD = 0xFFC8C800.toInt()
    const val DARK_ACCENT = 0xFFB3B300.toInt()
    const val SWITCH_OFF = 0xFF8C8C00.toInt()
    const val SELECTED = 0xFF333300.toInt()
    const val RED = 0xFFFF0000.toInt()
    const val GREEN = 0xFF00A550.toInt()
    const val LIGHT_BLUE = 0xFF00B0FF.toInt()
    const val HEAVY_BLUE = 0xFF0066FF.toInt()
    const val ORANGE = 0xFFFF8000.toInt()
    const val ROSE = 0xFFFF3D7F.toInt()
    const val FAINT = 0xFF1C1C00.toInt()
    const val OLIVE = 0xFF5C5C00.toInt()
    // Sixteen that stay apart for an eye that confuses violet, magenta and neighbouring blues: no violet, no
    // magenta, two blues only (a neon light one and a deep one), a heavy green, and otherwise told apart by lightness.
    val NOTE = intArrayOf(
        0xFFFFFF00.toInt(), 0xFFFF9100.toInt(), 0xFFFF1744.toInt(), 0xFF00A550.toInt(), 0xFF00B0FF.toInt(), 0xFF0066FF.toInt(), 0xFFFFFFFF.toInt(), 0xFF9E9E9E.toInt(),
        0xFFA0622D.toInt(), 0xFFFFAB91.toInt(), 0xFFB71C1C.toInt(), 0xFFA5D6A7.toInt(), 0xFFD7B98E.toInt(), 0xFF8C8C00.toInt(), 0xFF5A5A5A.toInt(), 0xFFFFF3C4.toInt(),
    )
    const val WHITE = 0xFFFFFFFF.toInt()
    // The colours the search's colour words name, as a dot beside each word in “What can be searched”.
    const val WORD_RED = 0xFFFF2020.toInt()
    const val WORD_ORANGE = 0xFFFF8C00.toInt()
    const val WORD_YELLOW = 0xFFFFE600.toInt()
    const val WORD_GREEN = 0xFF00AA50.toInt()
    const val WORD_TURQUOISE = 0xFF00C8C8.toInt()
    const val WORD_BLUE = 0xFF0064FF.toInt()
    const val WORD_PURPLE = 0xFF963CC8.toInt()
    const val WORD_PINK = 0xFFFF78B4.toInt()
    const val WORD_GREY = 0xFF969696.toInt()
    const val WORD_DARK = 0xFF3A3A3A.toInt()
    const val WORD_BRIGHT = 0xFFFFFFFF.toInt()
    const val WALL = 0xFFF6F4F0.toInt()
    const val WALL_SEAM = 0xFFDDD9D1.toInt()
    const val WOOD = 0xFFB8894D.toInt()
    const val WOOD_LIGHT = 0xFFDDB67C.toInt()
    const val STEEL = 0xFF707070.toInt()
    const val INK_GREY = 0xFF555555.toInt()
    const val PALE_GREY = 0xFFDDDDDD.toInt()
}

/**
 * The paper of the diary: black with yellow writing, which is what the roles are by default, or
 * white with black writing. White is a set of values written into the roles of the pages and the
 * bookshelf, so each of them stays settable on its own afterwards.
 */
object SkPaper {
    private val white: Map<SkRole, Int> = mapOf(
        SkRole.PAGE_GROUND to Sk.WHITE, SkRole.PAGE_MONTH_NUMBER to Sk.BLACK, SkRole.PAGE_MONTH_NAME to Sk.BLACK, SkRole.PAGE_YEAR to Sk.INK_GREY,
        SkRole.PAGE_WEEKDAY to Sk.INK_GREY, SkRole.PAGE_DATE to Sk.BLACK, SkRole.PAGE_TIME to Sk.INK_GREY, SkRole.PAGE_COUNT to Sk.INK_GREY, SkRole.PAGE_NOTE to Sk.BLACK,
        SkRole.PAGE_BACK to Sk.WHITE, SkRole.PAGE_CURL_GLOW to Sk.BLACK, SkRole.PAGE_PLACEHOLDER to Sk.PALE_GREY,
        // The bookshelf: a wall of pale boards, shelves of wood on steel brackets, black books with white names.
        SkRole.SHELF_GROUND to Sk.WALL, SkRole.SHELF_SEAM to Sk.WALL_SEAM, SkRole.SHELF_PLANK to Sk.WOOD, SkRole.SHELF_EDGE to Sk.WOOD_LIGHT,
        SkRole.SHELF_SHADOW to Sk.BLACK, SkRole.SHELF_BRACKET to Sk.STEEL,
        SkRole.COVER_FRAME to Sk.BLACK, SkRole.COVER_TITLE to Sk.WHITE, SkRole.COVER_COUNT to Sk.PALE_GREY,
        // A loose picture on the desk lies in a white edge, like a print.
        SkRole.DESK_EDGE to Sk.WHITE,
    )

    /** After an update: white paper chosen in an earlier build gets the roles that build did not have yet. */
    fun refresh() {
        if (!isWhite) return
        white.forEach { (role, argb) -> if (!SkUi.isSet(role)) SkUi.setColor(role, argb) }
        if (SkUi.argb(SkRole.PAGE_BACK) == Sk.PALE_GREY) SkUi.setColor(SkRole.PAGE_BACK, Sk.WHITE)
        if (SkUi.argb(SkRole.SHELF_GROUND) == Sk.WHITE) SkUi.setColor(SkRole.SHELF_GROUND, Sk.WALL)
        if (SkUi.argb(SkRole.SHELF_PLANK) == Sk.BLACK) SkUi.setColor(SkRole.SHELF_PLANK, Sk.WOOD)
        if (look == 2) whole.forEach { (role, argb) -> if (!SkUi.isSet(role)) SkUi.setColor(role, argb) }
    }

    val isWhite: Boolean get() = SkUi.argb(SkRole.PAGE_GROUND) == Sk.WHITE

    // The whole app on white: every other role whose default is one of the theme's own colours gets its
    // counterpart on white. The colours that tell things apart — icons, sticky notes — stay.
    private fun onWhite(argb: Int): Int? = when (argb) {
        Sk.BLACK -> Sk.WHITE
        Sk.YELLOW -> Sk.BLACK
        Sk.DIM_GOLD -> Sk.INK_GREY
        Sk.DARK_ACCENT -> 0xFF333333.toInt()
        Sk.SWITCH_OFF -> 0xFF8A8A8A.toInt()
        Sk.SELECTED -> Sk.PALE_GREY
        Sk.FAINT -> 0xFFF0F0F0.toInt()
        Sk.OLIVE -> 0xFFBDBDBD.toInt()
        Sk.RED -> 0xFFD50000.toInt()
        else -> null
    }

    private val whole: Map<SkRole, Int> by lazy {
        SkRole.entries.filter { it !in white && it.group != SkGroup.NOTES }.mapNotNull { role -> onWhite(role.default)?.let { role to it } }.toMap()
    }

    /** 0: black with yellow writing; 1: white pages and bookshelf, the rest black; 2: white everywhere. */
    val look: Int get() = if (!isWhite) 0 else if (SkUi.argb(SkRole.GROUND) == Sk.WHITE) 2 else 1

    fun set(look: Int) {
        white.forEach { (role, argb) -> if (look >= 1) SkUi.setColor(role, argb) else SkUi.resetColor(role) }
        // A colour set by hand is left alone, on the way in and on the way back.
        whole.forEach { (role, argb) ->
            if (look == 2) { if (!SkUi.isSet(role)) SkUi.setColor(role, argb) }
            else if (SkUi.isSet(role) && SkUi.argb(role) == argb) SkUi.resetColor(role)
        }
    }
}

/**
 * The store behind the UI page: every role, measure and font, the page's own arrangement and the
 * app's language, in one preferences file ("shiroikuma_ui"), mirrored into Compose state so that
 * a change is drawn at once.
 */
object SkUi {
    const val PREFS = "shiroikuma_ui"

    /** The app's own state — the open tab, each tab's view, clocks — lives in a file of its own. */
    const val APP_PREFS = "shiroikuma_hyakumanshunkan"

    /** The name that file had up to 0.1.3+002. */
    private const val APP_PREFS_BEFORE = "shiroikuma_hyakuman"

    /**
     * What was kept under the file's former name is carried over to the present one, once: every
     * key with its type. Call before the app's own state is first read.
     */
    fun carryOver(context: Context) {
        val app = context.applicationContext
        val now = app.getSharedPreferences(APP_PREFS, Context.MODE_PRIVATE)
        if (now.all.isNotEmpty()) return
        val was = app.getSharedPreferences(APP_PREFS_BEFORE, Context.MODE_PRIVATE)
        if (was.all.isEmpty()) return
        val e = now.edit()
        was.all.forEach { (key, value) ->
            when (value) {
                is Boolean -> e.putBoolean(key, value)
                is Int -> e.putInt(key, value)
                is Long -> e.putLong(key, value)
                is Float -> e.putFloat(key, value)
                is String -> e.putString(key, value)
                is Set<*> -> e.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        if (e.commit()) app.deleteSharedPreferences(APP_PREFS_BEFORE)
    }

    private const val RECENT = "recent_colors"
    private const val ORDER = "section_order"
    private const val OPEN = "sections_open"
    const val LANGUAGE = "app_language"
    private const val EXPORT_DIR = "export_dir"
    private const val DIAG_KEEP_DAYS = "diag_keep_days"
    private const val RECENT_MAX = 12

    /** The longest the diagnostics are kept for when a limit is set; 0 keeps everything. */
    const val DIAG_KEEP_MAX = 90

    private var prefs: SharedPreferences? = null
    private val colors = mutableStateMapOf<SkRole, Int>()
    private val sizes = mutableStateMapOf<SkSize, Int>()
    private val fonts = mutableStateMapOf<SkFont, String>()

    /** Bumped by every change: what a theme built from the roles is remembered against. */
    var revision by mutableIntStateOf(0)
        private set

    /** Bumped when a font file is imported or removed. */
    var fontRevision by mutableIntStateOf(0)
        private set

    var recentColors by mutableStateOf<List<Int>>(emptyList())
        private set
    var sectionOrder by mutableStateOf<List<String>>(emptyList())
        private set
    var openSections by mutableStateOf<Set<String>>(emptySet())
        private set

    /** The backup directory, as the tree address the system's directory picker gave; empty while none is set. */
    var exportDir by mutableStateOf("")
        private set

    /** For how many days recorded diagnostics are kept; 0 keeps everything. */
    var diagKeepDays by mutableIntStateOf(0)
        private set

    fun storeExportDir(tree: String) {
        exportDir = tree
        prefs?.edit()?.putString(EXPORT_DIR, tree)?.apply()
    }

    fun storeDiagKeepDays(days: Int) {
        val v = days.coerceIn(0, DIAG_KEEP_MAX)
        diagKeepDays = v
        prefs?.edit()?.putInt(DIAG_KEEP_DAYS, v)?.apply()
    }

    /** Safe to call from anywhere, any number of times; the roles answer with their defaults before it. */
    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        val p = prefs ?: return
        colors.clear(); sizes.clear(); fonts.clear()
        SkRole.entries.forEach { r -> if (p.contains("c_${r.key}")) colors[r] = p.getInt("c_${r.key}", r.default) }
        SkSize.entries.forEach { s -> if (p.contains("s_${s.key}")) sizes[s] = p.getInt("s_${s.key}", s.default).coerceIn(s.min, s.max) }
        SkFont.entries.forEach { f -> p.getString("f_${f.key}", null)?.let { fonts[f] = it } }
        recentColors = csv(p.getString(RECENT, "")).mapNotNull { it.toLongOrNull(16)?.toInt() }
        sectionOrder = csv(p.getString(ORDER, ""))
        openSections = csv(p.getString(OPEN, "")).toSet()
        exportDir = p.getString(EXPORT_DIR, "").orEmpty()
        diagKeepDays = p.getInt(DIAG_KEEP_DAYS, 0).coerceIn(0, DIAG_KEEP_MAX)
        revision++
    }

    private fun csv(s: String?): List<String> = s.orEmpty().split(',').filter { it.isNotBlank() }

    fun argb(role: SkRole): Int = colors[role] ?: role.default
    fun color(role: SkRole): Color = Color(argb(role))
    fun isSet(role: SkRole): Boolean = role in colors

    fun setColor(role: SkRole, argb: Int) {
        colors[role] = argb
        prefs?.edit()?.putInt("c_${role.key}", argb)?.apply()
        revision++
    }

    fun resetColor(role: SkRole) {
        colors.remove(role)
        prefs?.edit()?.remove("c_${role.key}")?.apply()
        revision++
    }

    fun resetAllColors() {
        val e = prefs?.edit()
        SkRole.entries.forEach { e?.remove("c_${it.key}") }
        e?.apply()
        colors.clear()
        revision++
    }

    fun size(size: SkSize): Int = sizes[size] ?: size.default

    /** [size] in dp, for the measures counted in dp or hundredths of one. */
    fun dp(size: SkSize): Dp = if (size.unit == SkUnit.DP_HUNDREDTHS) (size(size) / 100f).dp else size(size).dp

    fun setSize(size: SkSize, value: Int) {
        val v = value.coerceIn(size.min, size.max)
        sizes[size] = v
        prefs?.edit()?.putInt("s_${size.key}", v)?.apply()
        revision++
    }

    fun resetSize(size: SkSize) {
        sizes.remove(size)
        prefs?.edit()?.remove("s_${size.key}")?.apply()
        revision++
    }

    /** The language the app speaks, as the theme and the widget tell it; the font of the pages follows it until one is chosen. */
    @Volatile var spoken: String = java.util.Locale.getDefault().language

    /** The font of a role. The pages' own, while none is chosen: a serif — Minchō — in Japanese, a sans serif in every other language. */
    fun font(font: SkFont): String = fonts[font] ?: if (font == SkFont.PAGE) (if (spoken == "ja") SkFonts.SERIF else SkFonts.SANS) else font.default

    fun setFont(font: SkFont, id: String) {
        fonts[font] = id
        prefs?.edit()?.putString("f_${font.key}", id)?.apply()
        revision++
    }

    fun fontsChanged() { fontRevision++; revision++ }

    /** Remembers [argb] as the colour chosen last: the one-tap boxes above the sliders. */
    fun rememberColor(argb: Int) {
        val next = (listOf(argb) + recentColors.filter { it != argb }).take(RECENT_MAX)
        recentColors = next
        prefs?.edit()?.putString(RECENT, next.joinToString(",") { Integer.toHexString(it) })?.apply()
    }

    fun storeSectionOrder(order: List<String>) {
        sectionOrder = order
        prefs?.edit()?.putString(ORDER, order.joinToString(","))?.apply()
    }

    fun resetSectionOrder() {
        sectionOrder = emptyList()
        prefs?.edit()?.remove(ORDER)?.apply()
    }

    fun setSectionOpen(key: String, open: Boolean) {
        val next = if (open) openSections + key else openSections - key
        openSections = next
        prefs?.edit()?.putString(OPEN, next.joinToString(","))?.apply()
    }

    var language: String
        get() = prefs?.getString(LANGUAGE, "").orEmpty()
        set(v) { prefs?.edit()?.putString(LANGUAGE, v)?.commit() }

    /** Everything back to what a new install shows; the app's language stays. */
    fun resetEverything() {
        val p = prefs ?: return
        val language = language
        // The backup directory stays too: it is a grant of this install, not a look.
        p.edit().clear().putString(LANGUAGE, language).putString(EXPORT_DIR, exportDir).commit()
        load()
    }

    /** The whole page as JSON, for the export. */
    fun toJson(): JSONObject = JSONObject().apply {
        val p = prefs ?: return@apply
        // The backup directory is a grant of this install and means nothing on another.
        p.all.forEach { (k, v) -> if (k != EXPORT_DIR && (v is Int || v is String)) put(k, v) }
    }

    /**
     * Takes a page exported by [toJson]. A file is not trusted: only the keys this build knows are
     * read, each with the type it is stored with.
     */
    fun fromJson(json: JSONObject) {
        val p = prefs ?: return
        val e = p.edit()
        SkRole.entries.forEach { r -> "c_${r.key}".let { k -> if (json.has(k)) (json.opt(k) as? Number)?.let { e.putInt(k, it.toInt()) } else e.remove(k) } }
        SkSize.entries.forEach { s -> "s_${s.key}".let { k -> if (json.has(k)) (json.opt(k) as? Number)?.let { e.putInt(k, it.toInt().coerceIn(s.min, s.max)) } else e.remove(k) } }
        SkFont.entries.forEach { f -> "f_${f.key}".let { k -> (json.opt(k) as? String)?.let { e.putString(k, it) } ?: e.remove(k) } }
        DIAG_KEEP_DAYS.let { k -> (json.opt(k) as? Number)?.let { e.putInt(k, it.toInt().coerceIn(0, DIAG_KEEP_MAX)) } ?: e.remove(k) }
        listOf(RECENT, ORDER, OPEN, LANGUAGE).forEach { k -> (json.opt(k) as? String)?.let { e.putString(k, it) } }
        e.commit()
        load()
    }
}
