package com.example.fmsinhalakeyboard

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

/**
 * Safely commits cached animated GIF files via FileProvider + InputConnectionCompat.commitContent
 * with MIME type validation and zero-crash error handling.
 */
object GifContentSender {

    const val MIME_GIF = "image/gif"

    sealed class SendResult {
        data object Sent : SendResult()
        data object UnsupportedApp : SendResult()
        data class Failed(val message: String) : SendResult()
    }

    fun supportsGif(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return false
        val mimeTypes = try {
            EditorInfoCompat.getContentMimeTypes(editorInfo)
        } catch (_: Exception) {
            emptyArray()
        }
        return mimeTypes.any { mime ->
            val lower = mime.lowercase()
            lower == MIME_GIF || lower == "image/*" || lower == "*/*"
        }
    }

    fun fileProviderAuthority(context: Context): String = "${context.packageName}.gifprovider"

    fun sendGifFile(
        context: Context,
        inputConnection: InputConnection?,
        editorInfo: EditorInfo?,
        gifFile: File,
        descriptionLabel: String,
        linkUrl: String? = null
    ): SendResult {
        if (inputConnection == null || editorInfo == null) {
            return SendResult.Failed("No active text field")
        }
        if (!supportsGif(editorInfo)) {
            return SendResult.UnsupportedApp
        }
        if (!gifFile.exists() || gifFile.length() <= 0L) {
            return SendResult.Failed("GIF file is not ready")
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                fileProviderAuthority(context),
                gifFile
            )
            val targetPackage = editorInfo.packageName
            if (!targetPackage.isNullOrBlank()) {
                try {
                    context.grantUriPermission(
                        targetPackage,
                        contentUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // FLAG_GRANT_READ_URI_PERMISSION via commitContent covers supported hosts
                }
            }

            val safeLinkUri = linkUrl
                ?.takeIf { it.startsWith("https://") }
                ?.let { runCatching { Uri.parse(it) }.getOrNull() }

            val contentInfo = InputContentInfoCompat(
                contentUri,
                ClipDescription(descriptionLabel.ifBlank { "GIF" }, arrayOf(MIME_GIF)),
                safeLinkUri
            )

            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            } else {
                0
            }

            val accepted = InputConnectionCompat.commitContent(
                inputConnection,
                editorInfo,
                contentInfo,
                flags,
                null
            )
            if (accepted) SendResult.Sent else SendResult.UnsupportedApp
        } catch (e: Exception) {
            SendResult.Failed(e.message ?: "Unable to send GIF")
        }
    }
}
