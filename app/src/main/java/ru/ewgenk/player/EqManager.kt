package ru.ewgenk.player

import android.content.Context
import android.content.SharedPreferences
import android.media.audiofx.Equalizer

/** Держит эквалайзер, привязанный к аудиосессии плеера, и сохраняет настройки. */
object EqManager {
    var equalizer: Equalizer? = null
        private set
    private var prefs: SharedPreferences? = null

    fun attach(context: Context, audioSessionId: Int) {
        release()
        val p = context.getSharedPreferences("eq", Context.MODE_PRIVATE)
        prefs = p
        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull() ?: return
        equalizer = eq
        runCatching {
            for (b in 0 until eq.numberOfBands) {
                val key = "band$b"
                if (p.contains(key)) eq.setBandLevel(b.toShort(), p.getInt(key, 0).toShort())
            }
            eq.enabled = p.getBoolean("enabled", false)
        }
    }

    val isEnabled: Boolean get() = runCatching { equalizer?.enabled == true }.getOrDefault(false)

    /** -1 — свои настройки */
    val savedPreset: Int get() = prefs?.getInt("preset", -1) ?: -1

    fun setEnabled(on: Boolean) {
        runCatching { equalizer?.enabled = on }
        prefs?.edit()?.putBoolean("enabled", on)?.apply()
    }

    fun setBand(band: Int, level: Int) {
        runCatching { equalizer?.setBandLevel(band.toShort(), level.toShort()) }
        prefs?.edit()?.putInt("band$band", level)?.putInt("preset", -1)?.apply()
    }

    fun usePreset(preset: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.usePreset(preset.toShort())
            val e = prefs?.edit() ?: return
            for (b in 0 until eq.numberOfBands) e.putInt("band$b", eq.getBandLevel(b.toShort()).toInt())
            e.putInt("preset", preset).apply()
        }
    }

    fun reset() {
        val eq = equalizer ?: return
        for (b in 0 until eq.numberOfBands) setBand(b, 0)
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
    }
}
