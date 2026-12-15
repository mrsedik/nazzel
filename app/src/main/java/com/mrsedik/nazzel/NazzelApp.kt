package com.mrsedik.nazzel

import android.app.Application
import android.content.Context
import android.util.Log
import com.mrsedik.nazzel.core.Prefs
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class NazzelApp : Application() {

    override fun onCreate() {
        super.onCreate()
        app = this
        Prefs.init(this)
        scope.launch {
            try {
                YoutubeDL.getInstance().init(this@NazzelApp)
                FFmpeg.getInstance().init(this@NazzelApp)
                engineReady.value = true
                Log.i("Hammel", "ENGINE_READY")
                try {
                    Log.i("Hammel", "ENGINE_VERSION " + YoutubeDL.getInstance().versionName(this@NazzelApp))
                } catch (_: Exception) {
                }
                // Never compete with the first download: update only when idle.
                delay(45_000)
                if (!com.mrsedik.nazzel.core.DownloadRepo.active()) {
                    withTimeoutOrNull(180_000) {
                        com.mrsedik.nazzel.core.YtDlp.maybeUpdateEngine(this@NazzelApp)
                    }
                }
            } catch (e: Exception) {
                engineError.value = e.message ?: "failed to init engine"
                Log.e("Hammel", "ENGINE_FAIL " + (e.message ?: ""))
            }
        }
    }

    companion object {
        private lateinit var app: NazzelApp

        fun appContext(): Context = app

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val engineReady = MutableStateFlow(false)
        val engineError = MutableStateFlow<String?>(null)
    }
}
