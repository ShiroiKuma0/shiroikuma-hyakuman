package shiroikuma.hyakumanshunkan.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import kotlin.concurrent.thread
import shiroikuma.hyakumanshunkan.MainActivity
import shiroikuma.hyakumanshunkan.R
import shiroikuma.hyakumanshunkan.data.Book
import shiroikuma.hyakumanshunkan.data.Library
import shiroikuma.hyakumanshunkan.sk.SkLanguage
import shiroikuma.hyakumanshunkan.sk.SkRole
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.ui.AppState
import shiroikuma.hyakumanshunkan.ui.Captions
import shiroikuma.hyakumanshunkan.ui.Thumbs

/**
 * The home-screen widget: one photo of the diary with its date — one taken on today's date in
 * some year where there is one, else any. A new one every hour and at every start of the app;
 * a tap opens the app. Its colours are the page's roles.
 */
class DiaryWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        thread { try { refresh(context.applicationContext, manager, ids) } finally { pending.finish() } }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: android.os.Bundle) {
        val pending = goAsync()
        thread { try { refresh(context.applicationContext, manager, intArrayOf(id)) } finally { pending.finish() } }
    }

    companion object {
        /** [picture] cut to [shape] (width over height) about the point that must stay in sight. */
        private fun cut(picture: android.graphics.Bitmap, shape: Float, x: Float, y: Float): android.graphics.Bitmap {
            val w = picture.width
            val h = picture.height
            return if (w.toFloat() / h > shape) {
                val wide = (h * shape).toInt().coerceIn(1, w)
                android.graphics.Bitmap.createBitmap(picture, ((w - wide) * x).toInt().coerceIn(0, w - wide), 0, wide, h)
            } else {
                val tall = (w / shape).toInt().coerceIn(1, h)
                android.graphics.Bitmap.createBitmap(picture, 0, ((h - tall) * y).toInt().coerceIn(0, h - tall), w, tall)
            }
        }

        /** Shows a new photo in every widget there is. Call off the main thread. */
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, DiaryWidget::class.java))
            if (ids.isNotEmpty()) refresh(context.applicationContext, manager, ids)
        }

        private fun refresh(context: Context, manager: AppWidgetManager, ids: IntArray) {
            runCatching {
                SkUi.init(context)
                AppState.init(context)
                if (!Library.loaded) Library.load(context)
                val words = SkLanguage.wrap(context)
                val locale = words.resources.configuration.locales[0]
                fun shown(list: List<shiroikuma.hyakumanshunkan.data.Photo>) = list.filter { !it.hidden && !it.video }
                val photo = shown(Library.photosOf(Book.OnThisDay)).ifEmpty { shown(Library.photos) }.randomOrNull()
                val picture = photo?.let { Thumbs.read(context, it.uri, it.rotation, 900, it.turn) }
                val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                val ground = SkUi.argb(SkRole.PAGE_GROUND)
                ids.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget)
                    views.setInt(R.id.widget_root, "setBackgroundColor", ground)
                    views.setInt(R.id.widget_date, "setBackgroundColor", (ground and 0x00FFFFFF) or (0xB0 shl 24))
                    views.setTextColor(R.id.widget_date, SkUi.argb(SkRole.PAGE_DATE))
                    if (picture != null) {
                        // The widget's own shape, as the launcher gives it for the phone held upright; the photo is cut to it about its point of sight.
                        val options = manager.getAppWidgetOptions(id)
                        val wide = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                        val tall = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
                        val shape = if (wide > 0 && tall > 0) (wide.toFloat() / tall).coerceIn(0.4f, 3.5f) else 1.6f
                        // The date is written into the picture: only so can it stand in the page's own font and at its own size.
                        val shown = cut(picture, shape, photo.focusX, photo.focusY).copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                        val perDp = shown.width / (if (wide > 0) wide else 250).toFloat()
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
                        paint.textSize = SkUi.size(shiroikuma.hyakumanshunkan.sk.SkSize.WIDGET_DATE_SIZE) * perDp
                        SkUi.spoken = shiroikuma.hyakumanshunkan.sk.SkLanguage.words(context).resources.configuration.locales[0].language
                        paint.typeface = android.graphics.Typeface.create(shiroikuma.hyakumanshunkan.sk.SkFonts.typeface(context, SkUi.font(shiroikuma.hyakumanshunkan.sk.SkFont.PAGE)), android.graphics.Typeface.BOLD)
                        val canvas = android.graphics.Canvas(shown)
                        val band = paint.textSize * 1.7f
                        paint.color = (ground and 0x00FFFFFF) or (0xB0 shl 24)
                        canvas.drawRect(0f, shown.height - band, shown.width.toFloat(), shown.height.toFloat(), paint)
                        paint.color = SkUi.argb(SkRole.PAGE_DATE)
                        val date = Captions.fullDate(photo.taken, locale)
                        val fits = paint.breakText(date, true, shown.width - 20 * perDp, null)
                        canvas.drawText(date, 0, fits, 10 * perDp, shown.height - band * 0.32f, paint)
                        views.setImageViewBitmap(R.id.widget_photo, shown)
                        views.setContentDescription(R.id.widget_root, date)
                        views.setViewVisibility(R.id.widget_photo, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_date, View.GONE)
                    } else {
                        views.setViewVisibility(R.id.widget_photo, View.INVISIBLE)
                        views.setViewVisibility(R.id.widget_date, View.VISIBLE)
                        views.setTextViewTextSize(R.id.widget_date, android.util.TypedValue.COMPLEX_UNIT_SP, SkUi.size(shiroikuma.hyakumanshunkan.sk.SkSize.WIDGET_DATE_SIZE).toFloat())
                        views.setTextViewText(R.id.widget_date, words.getString(R.string.book_empty))
                    }
                    views.setOnClickPendingIntent(R.id.widget_root, open)
                    manager.updateAppWidget(id, views)
                }
                shiroikuma.hyakumanshunkan.diag.Diag.work(context, "widget: ${ids.size} shown, photo ${photo?.id ?: "none"}" + (if (photo != null && picture == null) ", not readable" else ""))
            }.onFailure { shiroikuma.hyakumanshunkan.diag.Diag.work(context, "widget failed: $it") }
        }
    }
}
