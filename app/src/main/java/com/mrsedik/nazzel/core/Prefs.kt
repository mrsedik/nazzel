package com.mrsedik.nazzel.core

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        sp = context.getSharedPreferences("hammel", Context.MODE_PRIVATE)
    }

    var defaultQuality: String
        get() = sp.getString("quality", "best") ?: "best"
        set(value) = sp.edit().putString("quality", value).apply()

    var audioOnly: Boolean
        get() = sp.getBoolean("audio_only", false)
        set(value) = sp.edit().putBoolean("audio_only", value).apply()

    var instagramEnabled: Boolean
        get() = sp.getBoolean("instagram_enabled", false)
        set(value) = sp.edit().putBoolean("instagram_enabled", value).apply()

    var lastEngineUpdate: Long
        get() = sp.getLong("engine_update", 0L)
        set(value) = sp.edit().putLong("engine_update", value).apply()

    var instagramCookies: String
        get() = sp.getString("instagram_cookies", "") ?: ""
        set(value) = sp.edit().putString("instagram_cookies", value).apply()

    var youtubeCookies: String
        get() = sp.getString("youtube_cookies", "") ?: ""
        set(value) = sp.edit().putString("youtube_cookies", value).apply()
}
