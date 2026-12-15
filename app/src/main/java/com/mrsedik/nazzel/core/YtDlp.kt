package com.mrsedik.nazzel.core

import com.mrsedik.nazzel.NazzelApp
import android.content.Context
import android.util.Log
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File

object YtDlp {

    /** yt-dlp breaks when a site changes; refresh it once a day. */
    suspend fun maybeUpdateEngine(context: Context) = withContext(Dispatchers.IO) {
        val day = 24L * 60 * 60 * 1000
        if (System.currentTimeMillis() - Prefs.lastEngineUpdate < day) return@withContext
        try {
            YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.STABLE)
            Prefs.lastEngineUpdate = System.currentTimeMillis()
            Log.i("Hammel", "ENGINE_UPDATED")
        } catch (e: Exception) {
            Log.w("Hammel", "ENGINE_UPDATE_FAILED " + (e.message ?: ""))
        }
    }

    private fun isYoutube(url: String): Boolean {
        val u = url.lowercase()
        return u.contains("youtube.com") || u.contains("youtu.be")
    }

    private fun attachCookies(request: YoutubeDLRequest, name: String, text: String) {
        try {
            val f = File(NazzelApp.appContext().cacheDir, name)
            f.writeText(text)
            request.addOption("--cookies", f.absolutePath)
        } catch (_: Exception) {
        }
    }

    fun applyCommon(request: YoutubeDLRequest, url: String = "") {
        request.addOption("--no-playlist")
        request.addOption("--no-warnings")
        request.addOption("--no-mtime")
        request.addOption("--restrict-filenames")
        if (Prefs.instagramEnabled && Prefs.instagramCookies.isNotBlank()) {
            attachCookies(request, "cookies_instagram.txt", Prefs.instagramCookies)
        }
        if (Prefs.youtubeCookies.isNotBlank() && (url.isEmpty() || isYoutube(url))) {
            attachCookies(request, "cookies_youtube.txt", Prefs.youtubeCookies)
        }
    }

    suspend fun awaitEngine(timeoutMs: Long = 120_000) {
        if (NazzelApp.engineReady.value) return
        withTimeoutOrNull(timeoutMs) { NazzelApp.engineReady.first { it } }
        if (!NazzelApp.engineReady.value) {
            throw IllegalStateException("المحرك لسه بيجهز، جرّب تاني بعد لحظة")
        }
    }

    private val youtubeClients = listOf(
        "android_vr,tv",
        "ios,web_embedded",
        "mweb"
    )

    suspend fun info(url: String): MediaInfo = withContext(Dispatchers.IO) {
        awaitEngine()
        var lastError: Exception? = null
        for (attempt in 0..youtubeClients.size) {
            val request = YoutubeDLRequest(url)
            request.addOption("-J")
            applyCommon(request, url)
            if (attempt > 0 && !(isYoutube(url) && Prefs.youtubeCookies.isNotBlank())) {
                request.addOption(
                    "--extractor-args",
                    "youtube:player_client=" + youtubeClients[attempt - 1]
                )
            }
            try {
                val response = YoutubeDL.getInstance().execute(request)
                return@withContext parse(JSONObject(response.out), url)
            } catch (e: Exception) {
                lastError = e
                val message = e.message ?: ""
                val retryable = message.contains("Sign in to confirm", true) ||
                    message.contains("not a bot", true) ||
                    message.contains("nsig", true) ||
                    message.contains("Unable to extract", true)
                Log.w("Hammel", "ANALYZE_ATTEMPT " + attempt + " failed: " + message.take(120))
                if (!retryable || attempt == youtubeClients.size) throw e
            }
        }
        throw lastError ?: IllegalStateException("التحليل فشل")
    }

    private fun parse(json: JSONObject, url: String): MediaInfo {
        val title = json.optString("title").ifBlank { "فيديو" }
        val uploader = json.optString("uploader").ifBlank { null }
        val thumb = json.optString("thumbnail").ifBlank { null }
        val duration = json.optInt("duration", 0)

        val heights = sortedSetOf<Int>()
        var hasImage = false
        val arr = json.optJSONArray("formats")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val vcodec = f.optString("vcodec", "none")
                val acodec = f.optString("acodec", "none")
                val height = f.optInt("height", 0)
                if (vcodec != "none" && height > 0) heights.add(height)
                if (vcodec == "none" && acodec == "none") hasImage = true
            }
        }

        val formats = mutableListOf<MediaFormat>()
        formats.add(
            MediaFormat("best", "أفضل جودة متاحة", "mp4", FormatKind.VIDEO, null, "bestvideo+bestaudio/best")
        )
        for (h in heights.sortedDescending()) {
            formats.add(
                MediaFormat(
                    "v$h", "$h" + "p", "mp4", FormatKind.VIDEO, null,
                    "bestvideo[height<=$h]+bestaudio/best[height<=$h]"
                )
            )
        }
        formats.add(
            MediaFormat("audio", "صوت فقط (MP3)", "mp3", FormatKind.AUDIO, null, "bestaudio/best")
        )
        if (hasImage) {
            formats.add(MediaFormat("image", "صورة", "jpg", FormatKind.IMAGE, null, "best"))
        }

        return MediaInfo(
            url = url,
            title = title,
            uploader = uploader,
            thumbnail = thumb,
            durationSec = if (duration > 0) duration else null,
            formats = formats
        )
    }
}
