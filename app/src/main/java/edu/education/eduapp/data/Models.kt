package edu.education.eduapp.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val phone: String = "",
    val bio: String = "",
    val role: String = "student",
    val status: String = "active",
    val banned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val name: String = "",
    val role: String = "editor", // "owner", "admin", "editor"
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isOwnerRole: Boolean get() = active && role == "owner"
    val isActiveAdmin: Boolean get() = active && role in listOf("owner", "admin", "editor")
}

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val targetType: String = "COURSE", // "URL" or "COURSE"
    val targetValue: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val shortDescription: String = "",
    val description: String = "",
    val category: String = "General",
    val thumbnailUrl: String = "",
    val features: List<String> = emptyList(),
    val lessonCount: Long = 0L,
    val folderCount: Long = 0L,
    val sortOrder: Long = 0L,
    val published: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseFolder(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val parentId: String = "", // "" means root folder
    val title: String = "",
    val description: String = "",
    val thumbnailUrl: String = "",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoLesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val folderId: String = "",
    val title: String = "",
    val youtubeUrl: String = "",
    val youtubeVideoId: String = "",
    val thumbnailUrl: String = "",
    val description: String = "",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PdfMaterial(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val folderId: String = "",
    val title: String = "",
    val driveUrl: String = "",
    val description: String = "",
    val sortOrder: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val courseThumbnailUrl: String = "",
    val courseCategory: String = "",
    val lastLessonId: String = "",
    val lastLessonTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "General",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val appName: String = "EDUU",
    val logoUrl: String = "",
    val contactEmail: String = "",
    val contactPhone: String = "",
    val supportUrl: String = "",
    val aboutText: String = "EDUU is a modern education platform designed for structured video classes and PDF study materials.",
    val homeGreeting: String = "Welcome back!",
    val homeBannerNote: String = "Free learning courses for students",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminStats(
    val totalStudents: Long = 0L,
    val totalCourses: Long = 0L,
    val totalEnrollments: Long = 0L,
    val totalLessons: Long = 0L,
    val activeUsers: Long = 0L,
    val bannedUsers: Long = 0L
)
