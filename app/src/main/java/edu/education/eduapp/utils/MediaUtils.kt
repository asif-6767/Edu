package edu.education.eduapp.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object MediaUtils {
    private val YOUTUBE_PATTERNS = listOf(
        Regex("(?:youtube\\.com/watch\\?(?:.*&)?v=|youtu\\.be/|youtube\\.com/embed/|youtube\\.com/shorts/|youtube\\.com/live/)([A-Za-z0-9_-]{11})")
    )

    fun extractYouTubeVideoId(url: String): String? {
        val trimmed = url.trim()
        if (Regex("^[A-Za-z0-9_-]{11}$").matches(trimmed)) {
            return trimmed
        }
        for (pattern in YOUTUBE_PATTERNS) {
            val match = pattern.find(trimmed)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        return null
    }

    fun getYouTubeThumbnailUrl(videoId: String): String =
        if (videoId.isNotBlank()) "https://img.youtube.com/vi/$videoId/hqdefault.jpg" else ""

    fun getYouTubeEmbedUrl(videoId: String): String =
        "https://www.youtube-nocookie.com/embed/$videoId?playsinline=1&rel=0&modestbranding=1&enablejsapi=1"

    fun extractGoogleDriveFileId(url: String): String? {
        val trimmed = url.trim()
        val patterns = listOf(
            Regex("/file/d/([a-zA-Z0-9_-]+)"),
            Regex("/d/([a-zA-Z0-9_-]+)"),
            Regex("[?&]id=([a-zA-Z0-9_-]+)")
        )
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        return null
    }

    fun getDriveDirectDownloadUrl(url: String): String {
        val fileId = extractGoogleDriveFileId(url)
        return if (fileId != null) {
            "https://drive.google.com/uc?export=download&id=$fileId"
        } else {
            url.trim()
        }
    }

    fun getDrivePreviewUrl(url: String): String {
        val fileId = extractGoogleDriveFileId(url)
        return if (fileId != null) {
            "https://drive.google.com/file/d/$fileId/preview"
        } else {
            url.trim()
        }
    }

    fun isValidWebUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val uri = Uri.parse(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US)
            (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb)
        else String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return ""
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(Date(millis))
    }

    fun sanitizeFileName(name: String): String =
        name.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(64).ifBlank { "document" }
}
