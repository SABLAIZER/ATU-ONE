package com.example.data

import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class OfflineCacheStorage(context: Context) {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.filesDir, "atu_offline_cache")
    private val profileDir = File(appContext.filesDir, "atu_profile")

    suspend fun saveProfileAvatar(sourceUriString: String): String =
        withContext(Dispatchers.IO) {
            if (sourceUriString.isBlank()) return@withContext ""
            runCatching {
                if (!profileDir.exists()) profileDir.mkdirs()
                profileDir.listFiles()?.forEach { it.delete() }

                val inputUri = Uri.parse(sourceUriString)
                val targetFile = File(profileDir, "avatar_${System.currentTimeMillis()}.jpg")

                val rawBytes = appContext.contentResolver.openInputStream(inputUri)?.use { it.readBytes() }
                    ?: return@withContext ""
                if (rawBytes.isEmpty()) return@withContext ""

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > 512 || bounds.outHeight / sampleSize > 512) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                if (decoded != null) {
                    targetFile.outputStream().use { out ->
                        decoded.compress(Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    decoded.recycle()
                } else {
                    targetFile.writeBytes(rawBytes)
                }

                if (targetFile.exists() && targetFile.length() > 0L) targetFile.absolutePath else ""
            }.getOrDefault("")
        }

    suspend fun clearProfileAvatars() = withContext(Dispatchers.IO) {
        runCatching {
            if (profileDir.exists()) {
                profileDir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun cacheBookPdfLocally(bookId: String, sourceUriString: String): String =
        withContext(Dispatchers.IO) {
            if (sourceUriString.isBlank()) return@withContext ""
            runCatching {
                if (!cacheDir.exists()) cacheDir.mkdirs()
                val safeId = sanitizeFileName(bookId)
                val targetFile = File(cacheDir, "book_$safeId.pdf")
                val inputUri = Uri.parse(sourceUriString)
                appContext.contentResolver.openInputStream(inputUri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext ""
                if (targetFile.exists() && targetFile.length() > 0L) targetFile.absolutePath else ""
            }.getOrDefault("")
        }

    suspend fun cachePastQuestionBundle(pdf: PastQuestionPdfEntity): String =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!cacheDir.exists()) cacheDir.mkdirs()
                val safeId = sanitizeFileName(pdf.id)
                val targetFile = File(cacheDir, "pq_$safeId.txt")
                val body = buildString {
                    appendLine("ATU ONE OFFLINE PAST QUESTION PAPER")
                    appendLine("File: ${pdf.fileName}")
                    appendLine("Year: ${pdf.year} | ${pdf.semester} | ${pdf.pages} pages")
                    appendLine("------------------------------------------------------------")
                    pdf.sampleQuestionsList().forEachIndexed { idx, question ->
                        appendLine("${idx + 1}. $question")
                        appendLine()
                    }
                }
                targetFile.writeText(body, Charsets.UTF_8)
                targetFile.absolutePath
            }.getOrDefault("")
        }

    suspend fun removeCachedFile(filePath: String) = withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext
        runCatching {
            val file = File(filePath)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_").take(48)
}
