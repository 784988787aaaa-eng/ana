package com.smartledger.activator.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.smartledger.activator.R
import com.smartledger.activator.core.LicenseProtocol
import com.smartledger.activator.core.WesternDigits
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.File

object DeliveryUtils {
    sealed interface ReadFileResult {
        data class Success(val text: String, val byteCount: Int, val fileName: String?) : ReadFileResult
        data class Empty(val fileName: String?) : ReadFileResult
        data class TooLarge(val maxBytes: Int, val fileName: String?) : ReadFileResult
        data class Error(val message: String?) : ReadFileResult
    }

    fun copyText(context: Context, label: String, text: String, toastText: String? = null) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastText ?: context.getString(R.string.toast_copied), Toast.LENGTH_SHORT).show()
    }

    fun readClipboard(context: Context): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
    }

    fun sendWhatsApp(
        context: Context,
        token: String,
        deviceCode: String,
        customerName: String,
        phone: String
    ) {
        val message = LicenseProtocol.formatWhatsAppMessage(token, deviceCode, customerName)
        val cleanPhone = WesternDigits.normalize(phone).filter { it.isDigit() }
        val encoded = Uri.encode(message)
        val url = if (cleanPhone.length >= 7) {
            "https://api.whatsapp.com/send?phone=$cleanPhone&text=$encoded"
        } else {
            "https://api.whatsapp.com/send?text=$encoded"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(Intent.createChooser(fallback, context.getString(R.string.btn_share))) }
                .onFailure {
                    Toast.makeText(context, context.getString(R.string.toast_whatsapp_unavailable), Toast.LENGTH_SHORT).show()
                }
        }
    }

    fun shareExportFile(
        context: Context,
        fileName: String,
        content: String,
        mimeType: String = "application/octet-stream",
        chooserTitle: String? = null
    ): Boolean = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, safeName)
        file.writeText(content, Charsets.UTF_8)
        check(file.exists() && file.length() > 0L) { "Empty export file" }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, safeName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(context.contentResolver, safeName, uri)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, chooserTitle ?: context.getString(R.string.btn_share))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.onFailure {
        Toast.makeText(context, context.getString(R.string.toast_file_error), Toast.LENGTH_SHORT).show()
    }.getOrDefault(false)

    fun resolveDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
            } else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }

    fun readUriTextDetailed(context: Context, uri: Uri, maxBytes: Int = 256 * 1024): ReadFileResult {
        val fileName = resolveDisplayName(context, uri)
        return runCatching {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return ReadFileResult.Error("تعذر فتح الملف المختار")
            stream.use { input ->
                val buffer = ByteArray(8192)
                val out = ByteArrayOutputStream()
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return ReadFileResult.TooLarge(maxBytes, fileName)
                    }
                    out.write(buffer, 0, read)
                }
                val bytes = out.toByteArray()
                if (bytes.isEmpty()) {
                    return ReadFileResult.Empty(fileName)
                }
                val text = String(bytes, Charsets.UTF_8).removePrefix("\uFEFF")
                if (text.isBlank()) {
                    ReadFileResult.Empty(fileName)
                } else {
                    ReadFileResult.Success(text = text, byteCount = bytes.size, fileName = fileName)
                }
            }
        }.getOrElse { err ->
            ReadFileResult.Error(err.message)
        }
    }

    fun readUriText(context: Context, uri: Uri, maxBytes: Int = 256 * 1024): String? =
        when (val result = readUriTextDetailed(context, uri, maxBytes)) {
            is ReadFileResult.Success -> result.text
            else -> null
        }

    fun writeUriText(context: Context, uri: Uri, content: String): Int? = runCatching {
        val bytes = content.toByteArray(Charsets.UTF_8)
        require(bytes.isNotEmpty()) { "Empty content" }
        val stream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri)
            ?: return@runCatching null
        stream.use { out ->
            out.write(bytes)
            out.flush()
        }
        bytes.size
    }.getOrNull()
}
