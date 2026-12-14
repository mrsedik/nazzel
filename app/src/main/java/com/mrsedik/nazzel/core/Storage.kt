package com.mrsedik.nazzel.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import java.io.File

object Storage {

    fun hasAllFiles(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

    fun downloadDir(context: Context): File {
        val dir = if (hasAllFiles(context)) {
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Hammel")
        } else {
            File(context.getExternalFilesDir(null), "Hammel")
        }
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun downloadDirLabel(context: Context): String = downloadDir(context).absolutePath
}
