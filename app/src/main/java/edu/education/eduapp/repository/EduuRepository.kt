package edu.education.eduapp.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.Announcement
import edu.education.eduapp.data.AppSettings
import edu.education.eduapp.data.Banner
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.CourseFolder
import edu.education.eduapp.data.EduuFirebaseInitializer
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.OperationType
import edu.education.eduapp.data.PdfMaterial
import edu.education.eduapp.data.UserProfile
import edu.education.eduapp.data.VideoLesson
import edu.education.eduapp.data.handleFirestoreError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class EduuRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = EduuFirebaseInitializer.getAuth()
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    // ---- Auth Profile & Admin Role ----
    suspend fun ensureUserProfile(user: FirebaseUser, fullNameOverride: String? = null): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val displayName = fullNameOverride?.trim().takeUnless { it.isNullOrBlank() }
                    ?: user.displayName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: "Student"
                val email = user.email?.trim().takeUnless { it.isNullOrBlank() } ?: "user@eduu.app"
                val payload = mapOf(
                    "userId" to uid,
                    "name" to displayName.take(100),
                    "email" to email.take(150),
                    "photoUrl" to (user.photoUrl?.toString()?.take(600) ?: ""),
                    "phone" to "",
                    "bio" to "",
                    "role" to "student",
                    "status" to "active",
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null
            }

    fun observeAdminRecord(userId: String): Flow<AdminRecord?> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(AdminRecord::class.java, estimate) else null
            }

    suspend fun updateOwnProfile(
        name: String,
        phone: String,
        bio: String,
        photoUrl: String? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..100) { "Name must be between 1 and 100 characters." }
            val ref = db.collection("users").document(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "phone" to phone.trim().take(40),
                "bio" to bio.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) {
                updates["photoUrl"] = photoUrl.trim().take(600)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Dynamic Settings ----
    fun observeSettings(): Flow<AppSettings> =
        db.collection("settings").document("app")
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(AppSettings::class.java, estimate) ?: AppSettings()
                else AppSettings()
            }

    // ---- Banners ----
    fun observeActiveBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, estimate).sortedBy { it.sortOrder }
            }

    // ---- Courses ----
    fun observePublishedCourses(): Flow<List<Course>> =
        db.collection("courses")
            .whereEqualTo("published", true)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.toObjects(Course::class.java, estimate).sortedBy { it.sortOrder }
            }

    fun observeCourse(courseId: String): Flow<Course?> =
        db.collection("courses").document(courseId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(Course::class.java, estimate) else null
            }

    // ---- Enrollments ----
    fun observeEnrollments(userId: String): Flow<List<Enrollment>> =
        db.collection("users").document(userId).collection("enrollments")
            .snapshots()
            .map { snap ->
                snap.toObjects(Enrollment::class.java, estimate)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    suspend fun enrollInCourse(course: Course): Result<Unit> {
        var path = "users/unknown/enrollments/${course.id}"
        return try {
            val uid = requireUserId()
            require(course.id.isNotBlank()) { "Invalid course ID." }
            val ref = db.collection("users").document(uid)
                .collection("enrollments").document(course.id)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                return Result.success(Unit) // Prevent duplicate enrollment cleanly
            }
            val payload = mapOf(
                "userId" to uid,
                "courseId" to course.id,
                "courseTitle" to course.title.take(140),
                "courseThumbnailUrl" to course.thumbnailUrl.take(1000),
                "courseCategory" to course.category.take(80),
                "lastLessonId" to "",
                "lastLessonTitle" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateResumeLesson(courseId: String, lessonId: String, lessonTitle: String): Result<Unit> {
        var path = "users/unknown/enrollments/$courseId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("enrollments").document(courseId)
            path = ref.path
            ref.update(
                mapOf(
                    "lastLessonId" to lessonId.take(128),
                    "lastLessonTitle" to lessonTitle.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Course Content (Published Only for Students; Gated by Enrollment + Not Banned in Rules) ----
    fun observePublishedFolders(courseId: String): Flow<List<CourseFolder>> =
        db.collection("courses").document(courseId).collection("folders")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CourseFolder::class.java, estimate).sortedBy { it.sortOrder }
            }

    fun observePublishedLessons(courseId: String): Flow<List<VideoLesson>> =
        db.collection("courses").document(courseId).collection("lessons")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(VideoLesson::class.java, estimate).sortedBy { it.sortOrder }
            }

    fun observePublishedMaterials(courseId: String): Flow<List<PdfMaterial>> =
        db.collection("courses").document(courseId).collection("materials")
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(PdfMaterial::class.java, estimate).sortedBy { it.sortOrder }
            }

    // ---- Announcements ----
    fun observePublishedAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .whereEqualTo("published", true)
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
}
