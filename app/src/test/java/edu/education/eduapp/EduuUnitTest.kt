package edu.education.eduapp

import edu.education.eduapp.data.CourseFolder
import edu.education.eduapp.ui.auth.AuthValidator
import edu.education.eduapp.utils.MediaUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EduuUnitTest {
    @Test
    fun extractYouTubeVideoId_handlesStandardFormats() {
        assertEquals("dQw4w9WgXcQ", MediaUtils.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", MediaUtils.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc"))
        assertEquals("dQw4w9WgXcQ", MediaUtils.extractYouTubeVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", MediaUtils.extractYouTubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", MediaUtils.extractYouTubeVideoId("dQw4w9WgXcQ"))
        assertNull(MediaUtils.extractYouTubeVideoId("https://example.com/not-youtube"))
        assertNull(MediaUtils.extractYouTubeVideoId(""))
    }

    @Test
    fun extractGoogleDriveFileId_andUrlsWork() {
        val shareUrl = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQr/view?usp=sharing"
        assertEquals("1AbCdEfGhIjKlMnOpQr", MediaUtils.extractGoogleDriveFileId(shareUrl))
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQr",
            MediaUtils.getDriveDirectDownloadUrl(shareUrl)
        )
        assertEquals(
            "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQr/preview",
            MediaUtils.getDrivePreviewUrl(shareUrl)
        )
        val openUrl = "https://drive.google.com/open?id=XYZ_123-abc"
        assertEquals("XYZ_123-abc", MediaUtils.extractGoogleDriveFileId(openUrl))
    }

    @Test
    fun sanitizeFileName_andFormatSize() {
        assertEquals("Chapter_01_Notes", MediaUtils.sanitizeFileName("Chapter 01/Notes"))
        assertEquals("500 KB", MediaUtils.formatFileSize(500 * 1024L))
        assertEquals("2.5 MB", MediaUtils.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun collectNestedFolderHierarchy_returnsAllDescendants() {
        val folders = listOf(
            CourseFolder(id = "ch1", parentId = ""),
            CourseFolder(id = "p1", parentId = "ch1"),
            CourseFolder(id = "p2", parentId = "ch1"),
            CourseFolder(id = "sub1", parentId = "p1"),
            CourseFolder(id = "ch2", parentId = "")
        )
        val childrenByParent = folders.groupBy { it.parentId }
        val result = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add("ch1")
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (result.add(current)) {
                childrenByParent[current]?.forEach { child ->
                    if (child.id.isNotBlank() && child.id !in result) queue.add(child.id)
                }
            }
        }
        assertEquals(setOf("ch1", "p1", "p2", "sub1"), result)
        assertFalse(result.contains("ch2"))
        assertTrue(result.contains("sub1"))
    }

    @Test
    fun authValidator_validatesRegistrationInputs() {
        val valid = AuthValidator.validateRegistration(
            fullName = "Rahim Uddin",
            email = "rahim@eduu.app",
            password = "password123",
            confirmPassword = "password123"
        )
        assertTrue(valid.isValid)

        val invalid = AuthValidator.validateRegistration(
            fullName = " ",
            email = "not-an-email",
            password = "123",
            confirmPassword = "456"
        )
        assertFalse(invalid.isValid)
        assertTrue(invalid.fullNameError != null)
        assertTrue(invalid.emailError != null)
        assertTrue(invalid.passwordError != null)
        assertTrue(invalid.confirmPasswordError != null)
    }

    @Test
    fun authValidator_validatesLoginInputs() {
        assertTrue(AuthValidator.validateLogin("student@eduu.app", "secret1").isValid)
        assertFalse(AuthValidator.validateLogin("bad-email", "").isValid)
        assertFalse(AuthValidator.validateLogin("", "secret1").isValid)
    }
}
