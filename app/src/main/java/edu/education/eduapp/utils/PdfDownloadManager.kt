package edu.education.eduapp.utils

import android.content.Context
import edu.education.eduapp.data.DownloadedPdfDao
import edu.education.eduapp.data.DownloadedPdfEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class PdfDownloadManager(
    private val context: Context,
    private val dao: DownloadedPdfDao
) {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val pdfDir: File
        get() = File(context.applicationContext.filesDir, "pdfs").apply {
            if (!exists()) mkdirs()
        }

    fun materialKey(courseId: String, materialId: String): String = "$courseId::$materialId"

    suspend fun downloadPdf(
        courseId: String,
        courseTitle: String,
        materialId: String,
        title: String,
        driveUrl: String,
        onProgress: (Float) -> Unit
    ): Result<DownloadedPdfEntity> = withContext(Dispatchers.IO) {
        val key = materialKey(courseId, materialId)
        val existing = dao.getByKey(key)
        if (existing != null && File(existing.localPath).exists() && File(existing.localPath).length() > 0L) {
            return@withContext Result.success(existing)
        }

        val downloadUrl = MediaUtils.getDriveDirectDownloadUrl(driveUrl)
        if (!MediaUtils.isValidWebUrl(downloadUrl)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid PDF download URL."))
        }

        val fileName = "${MediaUtils.sanitizeFileName(courseId)}_${MediaUtils.sanitizeFileName(materialId)}.pdf"
        val tempFile = File(pdfDir, "$fileName.part")
        val finalFile = File(pdfDir, fileName)

        try {
            val request = Request.Builder()
                .url(downloadUrl)
                .header("User-Agent", "EDUU-Android/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Download failed (HTTP ${response.code}). Verify Google Drive sharing permissions.")
                    )
                }
                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("Empty response from server."))

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Drive returned a permission or confirmation page instead of a PDF. Ensure the link is shared as 'Anyone with the link can view' and smaller than the virus-scan limit.")
                    )
                }

                val totalBytes = body.contentLength()
                var bytesReadTotal = 0L
                val buffer = ByteArray(8 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        var read: Int
                        var headerChecked = false
                        while (input.read(buffer).also { read = it } != -1) {
                            if (!headerChecked && read >= 4) {
                                headerChecked = true
                                val magic = String(buffer, 0, 4, Charsets.US_ASCII)
                                if (magic != "%PDF" && !contentType.contains("application/pdf")) {
                                    tempFile.delete()
                                    return@withContext Result.failure(
                                        IllegalStateException("Downloaded file is not a valid PDF. Check the Google Drive link permissions.")
                                    )
                                }
                            }
                            output.write(buffer, 0, read)
                            bytesReadTotal += read
                            if (totalBytes > 0L) {
                                onProgress((bytesReadTotal.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (tempFile.length() == 0L) {
                tempFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded file was empty."))
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            val entity = DownloadedPdfEntity(
                materialKey = key,
                courseId = courseId,
                courseTitle = courseTitle,
                materialId = materialId,
                title = title,
                sourceUrl = driveUrl,
                localPath = finalFile.absolutePath,
                sizeBytes = finalFile.length(),
                downloadedAtMillis = System.currentTimeMillis()
            )
            dao.upsert(entity)
            onProgress(1f)
            Result.success(entity)
        } catch (e: CancellationException) {
            tempFile.delete()
            throw e
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        }
    }

    suspend fun deleteDownload(entity: DownloadedPdfEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = File(entity.localPath)
            if (file.exists()) file.delete()
            dao.deleteByKey(entity.materialKey)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
