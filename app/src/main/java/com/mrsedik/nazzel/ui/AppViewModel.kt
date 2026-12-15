package com.mrsedik.nazzel.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mrsedik.nazzel.core.DownloadService
import com.mrsedik.nazzel.core.FormatKind
import com.mrsedik.nazzel.core.MediaFormat
import com.mrsedik.nazzel.core.MediaInfo
import com.mrsedik.nazzel.core.YtDlp
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {

    var link by mutableStateOf("")
        private set

    var info by mutableStateOf<MediaInfo?>(null)
        private set

    var analyzing by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    fun updateLink(value: String) {
        link = value
        error = null
    }

    fun clearAll() {
        link = ""
        info = null
        error = null
    }

    fun clearMessage() {
        message = null
    }

    private var cachedUrl: String? = null
    private var cachedInfo: MediaInfo? = null

    fun analyze() {
        val url = link.trim()
        if (url.isBlank()) return
        val cached = cachedInfo
        if (cached != null && cachedUrl == url) {
            info = cached
            analyzing = false
            return
        }
        error = null
        info = null
        analyzing = true
        viewModelScope.launch {
            try {
                val result = YtDlp.info(url)
                cachedUrl = url
                cachedInfo = result
                info = result
            } catch (e: Exception) {
                error = friendly(e.message)
            } finally {
                analyzing = false
            }
        }
    }

    fun autoTest(url: String) {
        Log.i("Hammel", "AUTOTEST_START " + url)
        link = url
        error = null
        analyzing = true
        viewModelScope.launch {
            try {
                val result = YtDlp.info(url)
                Log.i("Hammel", "AUTOTEST_INFO formats=" + result.formats.size + " title=" + result.title)
                info = result
                val format = result.formats.firstOrNull { it.kind == FormatKind.VIDEO }
                    ?: result.formats.firstOrNull()
                if (format != null) enqueue(format) else error = "no formats found"
            } catch (e: Exception) {
                Log.e("Hammel", "AUTOTEST_ERROR " + (e.message ?: ""))
                error = "autotest failed: " + (e.message ?: "")
            } finally {
                analyzing = false
            }
        }
    }

    fun enqueue(format: MediaFormat) {
        val current = info ?: return
        DownloadService.enqueue(getApplication(), current.url, current.title, format)
        message = "بدأ التحميل: " + current.title
        info = null
        link = ""
    }

    private fun friendly(raw: String?): String {
        val s = raw ?: return "حصل خطأ. جرّب لينك تاني."
        return when {
            s.contains("بيجهز", true) -> "المحرك لسه بيجهز، استنى ثانية وجرّب تاني."
            s.contains("Unsupported URL", true) -> "الموقع ده مش مدعوم."
            s.contains("login", true) || s.contains("cookies", true) -> "الموقع ده بيطلب تسجيل دخول."
            s.contains("HTTP Error 404", true) -> "اللينك مش موجود."
            else -> s.take(300)
        }
    }
}
