package com.mrsedik.nazzel.core

import android.content.Context
import android.os.Environment
import java.io.File

object StatusSource {

    private val dirs = listOf(
        "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/.Statuses",
        "/storage/emulated/0/WhatsApp/Media/.Statuses"
    )

    private val mediaExt = setOf("jpg", "jpeg", "png", "webp", "mp4", "3gp", "mkv", "opus", "m4a", "mp3")

    fun list(): List<File> {
        val out = mutableListOf<File>()
        for (path in dirs) {
            val dir = File(path)
            if (dir.isDirectory) {
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.length() > 0 && f.extension.lowercase() in mediaExt) out.add(f)
                }
            }
        }
        return out.sortedByDescending { it.lastModified() }
    }

    fun isVideo(file: File): Boolean =
        file.extension.lowercase() in setOf("mp4", "3gp", "mkv")

    fun save(context: Context, file: File): String? {
        val dest = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "Hammel"
        )
        if (!dest.exists()) dest.mkdirs()
        val target = File(dest, file.name)
        return try {
            file.copyTo(target, overwrite = true)
            target.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
