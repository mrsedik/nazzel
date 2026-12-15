package com.mrsedik.nazzel.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.net.Uri
import android.os.Build
import android.content.Context
import android.content.Intent
import android.util.Log
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.mrsedik.nazzel.MainActivity
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<String>(Channel.UNLIMITED)
    private val params = ConcurrentHashMap<String, Params>()

    private data class Params(
        val url: String,
        val title: String,
        val selector: String,
        val audioOnly: Boolean,
        val kind: String
    )

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        scope.launch {
            for (id in queue) {
                try {
                    runJob(id)
                } catch (_: Exception) {
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getStringExtra(EXTRA_ID)
        val url = intent?.getStringExtra(EXTRA_URL)
        if (id == null || url == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val title = intent.getStringExtra(EXTRA_TITLE) ?: url
        val selector = intent.getStringExtra(EXTRA_SELECTOR) ?: "bestvideo+bestaudio/best"
        val audioOnly = intent.getBooleanExtra(EXTRA_AUDIO, false)
        val label = intent.getStringExtra(EXTRA_LABEL) ?: ""
        val kindName = intent.getStringExtra(EXTRA_KIND) ?: FormatKind.VIDEO.name

        params[id] = Params(url, title, selector, audioOnly, kindName)
        DownloadRepo.add(
            DownloadJob(id = id, title = title, url = url, formatLabel = label)
        )
        startForeground(NOTIF_ID, buildNotification(title, 0, true))
        queue.trySend(id)
        return START_NOT_STICKY
    }

    private suspend fun runJob(id: String) {
        val p = params[id] ?: return
        YtDlp.awaitEngine()
        Log.i("Hammel", "DOWNLOAD_START " + p.url)
        DownloadRepo.update(id) { it.copy(status = JobStatus.RUNNING) }

        val outDir = Storage.downloadDir(this)
        val template = File(outDir, "%(title).80s.%(ext)s").absolutePath

        val request = YoutubeDLRequest(p.url)
        request.addOption("-o", template)
        request.addOption("-f", p.selector)
        YtDlp.applyCommon(request, p.url)
        if (p.audioOnly) {
            request.addOption("-x")
            request.addOption("--audio-format", "mp3")
        }

        try {
            YoutubeDL.getInstance().execute(request, id) { progress, _, _ ->
                DownloadRepo.update(id) { it.copy(progress = progress / 100f) }
                updateNotification(p.title, progress.toInt())
            }
            val newest = outDir.listFiles()
                ?.filter { it.isFile }
                ?.maxByOrNull { it.lastModified() }
            Log.i("Hammel", "DOWNLOAD_DONE " + (newest?.absolutePath ?: "none"))
            val kind = try { FormatKind.valueOf(p.kind) } catch (_: Exception) { FormatKind.VIDEO }
            val saved = if (newest != null) MediaSaver.publish(this, newest, kind) else null
            Log.i("Hammel", "SAVED_TO " + (saved?.location ?: "none") + " " + (saved?.uri?.toString() ?: ""))
            DownloadRepo.update(id) {
                it.copy(
                    status = JobStatus.DONE,
                    progress = 1f,
                    filePath = newest?.absolutePath,
                    savedUri = saved?.uri?.toString(),
                    savedLocation = saved?.location
                )
            }
            notifyFinished(p.title, saved)
        } catch (e: Exception) {
            Log.e("Hammel", "DOWNLOAD_FAILED " + (e.message ?: ""))
            val canceled = DownloadRepo.jobs.value.firstOrNull { it.id == id }?.status == JobStatus.CANCELED
            DownloadRepo.update(id) {
                it.copy(
                    status = if (canceled) JobStatus.CANCELED else JobStatus.FAILED,
                    error = if (canceled) null else (e.message ?: "خطأ غير معروف")
                )
            }
        } finally {
            params.remove(id)
            if (!DownloadRepo.active()) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "التحميلات", NotificationManager.IMPORTANCE_LOW)
        channel.setShowBadge(false)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(title: String, progress: Int, indeterminate: Boolean): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("بيحمّل: $title")
            .setContentText(if (indeterminate) "جاري التحضير..." else "$progress%")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, progress, indeterminate)
            .setContentIntent(pi)
            .build()
    }

    private fun notifyFinished(title: String, saved: MediaSaver.Saved?) {
        val nm = getSystemService(NotificationManager::class.java)
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("خلص التحميل: " + title)
            .setContentText(if (saved != null) "اتحفظ في " + saved.location else "الملف جاهز")
            .setAutoCancel(true)
            .setOngoing(false)
        if (saved != null) {
            val open = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                setDataAndType(saved.uri, MediaSaver.mimeFor(java.io.File(saved.uri.lastPathSegment ?: "")))
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pi = PendingIntent.getActivity(
                this, saved.uri.hashCode(), open,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, "افتح الملف", pi)
        }
        nm.notify(NOTIF_ID + 1, builder.build())
    }

    private fun updateNotification(title: String, progress: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(title, progress, false))
    }

    companion object {
        private const val CHANNEL_ID = "downloads"
        private const val NOTIF_ID = 1001
        private const val EXTRA_ID = "id"
        private const val EXTRA_URL = "url"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_SELECTOR = "selector"
        private const val EXTRA_LABEL = "label"
        private const val EXTRA_AUDIO = "audio"
        private const val EXTRA_KIND = "kind"

        fun enqueue(context: Context, url: String, title: String, format: MediaFormat) {
            val intent = Intent(context, DownloadService::class.java).apply {
                putExtra(EXTRA_ID, UUID.randomUUID().toString())
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SELECTOR, format.selector)
                putExtra(EXTRA_LABEL, format.label)
                putExtra(EXTRA_AUDIO, format.kind == FormatKind.AUDIO)
                putExtra(EXTRA_KIND, format.kind.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun cancel(id: String) {
            try {
                YoutubeDL.getInstance().destroyProcessById(id)
            } catch (_: Exception) {
            }
            DownloadRepo.update(id) { it.copy(status = JobStatus.CANCELED) }
        }
    }
}
