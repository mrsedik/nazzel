package com.mrsedik.nazzel.core

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File

object MediaSaver {

    data class Saved(val uri: Uri, val location: String)

    fun publish(context: Context, file: File, kind: FormatKind): Saved? {
        val mime = mimeFor(file)
        val relative = when (kind) {
            FormatKind.AUDIO -> "Music/Hammel"
            FormatKind.IMAGE -> "Pictures/Hammel"
            else -> "Movies/Hammel"
        }
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) publishModern(context, file, mime, kind, relative)
            else publishLegacy(context, file, mime, kind, relative)
        } catch (e: Exception) {
            Log.e("Hammel", "PUBLISH_FAILED " + e.javaClass.simpleName + ": " + (e.message ?: ""))
            null
        }
    }

    private fun collectionFor(kind: FormatKind): Uri = when (kind) {
        FormatKind.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        FormatKind.IMAGE -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        else -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }

    private fun publishModern(
        context: Context,
        file: File,
        mime: String,
        kind: FormatKind,
        relative: String
    ): Saved? {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collectionFor(kind), values)
        if (uri == null) {
            Log.e("Hammel", "PUBLISH_FAILED insert returned null for " + relative)
            return null
        }
        val stream = resolver.openOutputStream(uri)
        if (stream == null) {
            Log.e("Hammel", "PUBLISH_FAILED no output stream for " + uri)
            return null
        }
        stream.use { out -> file.inputStream().use { input -> input.copyTo(out) } }
        val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        return Saved(uri, relative)
    }

    private fun publishLegacy(
        context: Context,
        file: File,
        mime: String,
        kind: FormatKind,
        relative: String
    ): Saved? {
        val base = when (kind) {
            FormatKind.AUDIO -> Environment.DIRECTORY_MUSIC
            FormatKind.IMAGE -> Environment.DIRECTORY_PICTURES
            else -> Environment.DIRECTORY_MOVIES
        }
        val dir = File(Environment.getExternalStoragePublicDirectory(base), "Hammel")
        if (!dir.exists() && !dir.mkdirs()) {
            Log.e("Hammel", "PUBLISH_FAILED cannot create " + dir.absolutePath)
            return null
        }
        val target = File(dir, file.name)
        file.copyTo(target, overwrite = true)
        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(mime), null)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", target)
        return Saved(uri, relative)
    }

    fun mimeFor(file: File): String = when (file.extension.lowercase()) {
        "mp4", "mkv", "3gp", "webm" -> "video/mp4"
        "mp3", "m4a", "opus", "aac" -> "audio/mpeg"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "application/octet-stream"
    }
}
