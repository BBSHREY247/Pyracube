package com.pyracube.music.data

import android.content.Context

class PlaybackPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("pyracube_playback", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_DELAY_MS = "delay_ms"
        const val DEFAULT_DELAY_MS = 0
    }

    fun getDelayMs(): Long = preferences.getLong(KEY_DELAY_MS, DEFAULT_DELAY_MS.toLong())

    fun setDelayMs(value: Long) {
        preferences.edit().putLong(KEY_DELAY_MS, value).apply()
    }
}
