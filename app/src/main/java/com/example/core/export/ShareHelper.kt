package com.example.core.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.core.util.Formatters
import java.io.File
import java.net.URLEncoder

data class SavedDownloadInfo(
    val fileName: String,
    val uri: Uri?,
    val locationLabel: String
)

object ShareHelper {

    fun saveToDownloads(
        context: Context,
        sourceFile: File,
        mimeType: String = "application/pdf"
    ): Result<SavedDownloadInfo> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create file in Downloads.")
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Unable to write file to Downloads.")
                val completed = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, completed, null, null)
                SavedDownloadInfo(
                    fileName = sourceFile.name,
                    uri = uri,
                    locationLabel = "Downloads/${sourceFile.name}"
                )
            } catch (e: Throwable) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            val publicDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val targetDir = if (publicDownloads != null && (publicDownloads.exists() || publicDownloads.mkdirs()) && publicDownloads.canWrite()) {
                publicDownloads
            } else {
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.filesDir, "downloads").apply { mkdirs() }
            }
            val destFile = File(targetDir, sourceFile.name)
            sourceFile.copyTo(destFile, overwrite = true)
            val uri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destFile)
            }.getOrElse { Uri.fromFile(destFile) }
            SavedDownloadInfo(
                fileName = destFile.name,
                uri = uri,
                locationLabel = "Downloads/${destFile.name}"
            )
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String, message: String? = null) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            if (!message.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, message)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun shareToWhatsAppOrChooser(context: Context, file: File, mimeType: String, message: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            `package` = "com.whatsapp"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(waIntent)
        } catch (_: Exception) {
            shareFile(context, file, mimeType, "Share via", message)
        }
    }

    fun openWhatsAppChat(context: Context, mobileNumber: String, message: String) {
        val normalized = Formatters.normalizeBangladeshMobile(mobileNumber)
        val intlNumber = if (normalized.startsWith("01")) "88$normalized" else normalized
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/$intlNumber?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            context.startActivity(Intent.createChooser(fallback, "Send Message"))
        }
    }
}
