package shiroikuma.hyakumanshunkan

import android.app.Application
import android.content.Context
import kotlin.concurrent.thread
import shiroikuma.hyakumanshunkan.diag.Diag
import shiroikuma.hyakumanshunkan.sk.SkLanguage
import shiroikuma.hyakumanshunkan.sk.SkUi
import shiroikuma.hyakumanshunkan.ui.AppState

class HyakumanApp : Application() {
    // Below Android 13 the chosen language does not reach the application context by itself, and
    // what is built off it (a notification, a widget) would come out in the system's language.
    override fun attachBaseContext(base: Context) = super.attachBaseContext(SkLanguage.wrap(base))

    override fun onCreate() {
        super.onCreate()
        SkUi.init(this)
        AppState.init(this)
        Diag.init(this)
        shiroikuma.hyakumanshunkan.sk.SkPaper.refresh()
        // Asserted at every start: the system forgets the per-app language over a sideloaded update.
        SkLanguage.reassert(this)
        val keepDays = SkUi.diagKeepDays
        thread(name = "diag-clean-up") { Diag.cleanUp(this, keepDays) }
    }
}
