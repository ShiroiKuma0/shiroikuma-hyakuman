package shiroikuma.hyakumanshunkan.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import shiroikuma.hyakumanshunkan.R

/** The sound of a page being turned: a short rustle, synthesised for this app. */
object PageSound {
    private var pool: SoundPool? = null
    private var sound = 0

    fun prepare(context: Context) {
        if (pool != null) return
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build().also { sound = it.load(context.applicationContext, R.raw.page_turn, 1) }
    }

    fun play() {
        if (AppState.bool(AppState.PAGE_SOUND, true)) pool?.play(sound, 0.7f, 0.7f, 1, 0, 1f)
    }
}
