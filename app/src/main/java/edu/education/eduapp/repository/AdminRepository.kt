package edu.education.eduapp.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.AdminStats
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
import edu.education.eduapp.utils.MediaUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = EduuFirebaseInitializer.getAuth()
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must be signed in.")

    // ---- Live Dashboard Statistics (Firestore count() aggregation — zero-cost Spark efficient) ----
    suspend fun fetchDashboardStats(): Result<AdminStats> {
        return try {
            requireUserId()
            val totalStudents = db.collection("users").count().get(AggregateSource.SERVER).await().count
            val bannedUsers = db.collection("users").whereEqualTo("banned", true).count()
                .get(AggregateSource.SERVER).await().count
            val totalCourses = db.collection("courses").count().get(AggregateSource.SERVER).await().count
            val totalEnrollments = db.collectionGroup("enrollments").count()
                .get(AggregateSource.SERVER).await().count
            val totalLessons = db.collectionGroup("lessons").count()
                .get(AggregateSource.SERVER).await().count
            Result.success(
                AdminStats(
                    totalStudents = totalStudents,
                    totalCourses = totalCourses,
                    totalEnrollments = totalEnrollments,
                    totalLessons = totalLessons,
                    activeUsers = (totalStudents - bannedUsers).coerceAtLeast(0L),
                    bannedUsers = bannedUsers
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admin_stats")
            Result.failure(e)
        }
    }

    // ---- Banner CRUD ----
    fun observeAllBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .snapshots()
            .map { snap -> snap.toObjects(Banner::class.java, estimate).sortedBy { it.sortOrder } }

    suspend fun saveBanner(
        bannerId: String?,
        title: String,
        description: String,
        imageUrl: String,
        targetType: String,
        targetValue: String,
        sortOrder: Long,
        active: Boolean
    ): Result<Unit> {
        var path = "banners"
        return try {
            requireUserId()
            require(title.trim().length in 1..120) { "Banner title is required (max 120 chars)." }
            require(MediaUtils.isValidWebUrl(imageUrl)) { "Please enter a valid http/https image URL." }
            require(targetType == "URL" || targetType == "COURSE") { "Invalid target type." }
            require(targetValue.trim().isNotBlank()) { "Target URL or Course ID is required." }

            val col = db.collection("banners")
            if (bannerId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "title" to title.trim().take(120),
                        "description" to description.trim().take(300),
                        "imageUrl" to imageUrl.trim().take(1000),
                        "targetType" to targetType,
                        "targetValue" to targetValue.trim().take(1000),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = col.document(bannerId)
                path = ref.path
                ref.update(
                    mapOf(
                        "title" to title.trim().take(120),
                        "description" to description.trim().take(300),
                        "imageUrl" to imageUrl.trim().take(1000),
                        "targetType" to targetType,
                        "targetValue" to targetValue.trim().take(1000),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> = deleteDoc("banners", bannerId)

    // ---- Course CRUD ----
    fun observeAllCourses(): Flow<List<Course>> =
        db.collection("courses")
            .snapshots()
            .map { snap -> snap.toObjects(Course::class.java, estimate).sortedBy { it.sortOrder } }

    suspend fun saveCourse(
        courseId: String?,
        title: String,
        shortDescription: String,
        description: String,
        category: String,
        thumbnailUrl: String,
        features: List<String>,
        sortOrder: Long,
        published: Boolean
    ): Result<String> {
        var path = "courses"
        return try {
            requireUserId()
            require(title.trim().length in 1..140) { "Course title is required." }
            require(category.trim().length in 1..80) { "Course category is required." }
            if (thumbnailUrl.isNotBlank()) {
                require(MediaUtils.isValidWebUrl(thumbnailUrl)) { "Thumbnail URL must be a valid http/https link." }
            }
            val cleanFeatures = features.map { it.trim() }.filter { it.isNotEmpty() }.take(15)
            val col = db.collection("courses")
            if (courseId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "title" to title.trim().take(140),
                        "shortDescription" to shortDescription.trim().take(260),
                        "description" to description.trim().take(4000),
                        "category" to category.trim().take(80),
                        "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                        "features" to cleanFeatures,
                        "lessonCount" to 0L,
                        "folderCount" to 0L,
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(ref.id)
            } else {
                val ref = col.document(courseId)
                path = ref.path
                ref.update(
                    mapOf(
                        "title" to title.trim().take(140),
                        "shortDescription" to shortDescription.trim().take(260),
                        "description" to description.trim().take(4000),
                        "category" to category.trim().take(80),
                        "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                        "features" to cleanFeatures,
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(courseId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCourseWithContent(courseId: String): Result<Unit> {
        val path = "courses/$courseId"
        return try {
            requireUserId()
            val courseRef = db.collection("courses").document(courseId)
            val folders = courseRef.collection("folders").get().await().documents.map { it.reference }
            val lessons = courseRef.collection("lessons").get().await().documents.map { it.reference }
            val materials = courseRef.collection("materials").get().await().documents.map { it.reference }
            deleteInBatches(folders + lessons + materials + listOf(courseRef))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Unlimited Nested Folder CRUD ----
    fun observeAllFolders(courseId: String): Flow<List<CourseFolder>> =
        db.collection("courses").document(courseId).collection("folders")
            .snapshots()
            .map { snap -> snap.toObjects(CourseFolder::class.java, estimate).sortedBy { it.sortOrder } }

    suspend fun saveFolder(
        courseId: String,
        folderId: String?,
        parentId: String,
        title: String,
        description: String,
        thumbnailUrl: String,
        sortOrder: Long,
        published: Boolean
    ): Result<Unit> {
        var path = "courses/$courseId/folders"
        return try {
            requireUserId()
            require(title.trim().length in 1..140) { "Folder title is required." }
            if (thumbnailUrl.isNotBlank()) {
                require(MediaUtils.isValidWebUrl(thumbnailUrl)) { "Thumbnail URL must be a valid http/https link." }
            }
            if (!folderId.isNullOrBlank()) {
                require(parentId != folderId) { "A folder cannot be moved inside itself." }
            }
            val col = db.collection("courses").document(courseId).collection("folders")
            if (folderId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "parentId" to parentId.trim().take(128),
                        "title" to title.trim().take(140),
                        "description" to description.trim().take(600),
                        "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recalculateCourseCounts(courseId)
            } else {
                val ref = col.document(folderId)
                path = ref.path
                ref.update(
                    mapOf(
                        "parentId" to parentId.trim().take(128),
                        "title" to title.trim().take(140),
                        "description" to description.trim().take(600),
                        "thumbnailUrl" to thumbnailUrl.trim().take(1000),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFolderSubtree(courseId: String, targetFolderId: String): Result<Unit> {
        val path = "courses/$courseId/folders/$targetFolderId"
        return try {
            requireUserId()
            val courseRef = db.collection("courses").document(courseId)
            val allFolders = courseRef.collection("folders").get().await()
                .toObjects(CourseFolder::class.java, estimate)
            val toDeleteFolderIds = collectDescendantFolderIds(targetFolderId, allFolders)

            val allLessons = courseRef.collection("lessons").get().await()
            val allMaterials = courseRef.collection("materials").get().await()

            val refsToDelete = buildList {
                toDeleteFolderIds.forEach { fid -> add(courseRef.collection("folders").document(fid)) }
                allLessons.documents.forEach { doc ->
                    if (doc.getString("folderId") in toDeleteFolderIds) add(doc.reference)
                }
                allMaterials.documents.forEach { doc ->
                    if (doc.getString("folderId") in toDeleteFolderIds) add(doc.reference)
                }
            }
            deleteInBatches(refsToDelete)
            recalculateCourseCounts(courseId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun collectDescendantFolderIds(rootId: String, allFolders: List<CourseFolder>): Set<String> {
        val childrenByParent = allFolders.groupBy { it.parentId }
        val result = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (result.add(current)) {
                childrenByParent[current]?.forEach { child ->
                    if (child.id.isNotBlank() && child.id !in result) {
                        queue.add(child.id)
                    }
                }
            }
        }
        return result
    }

    // ---- Video Lessons CRUD ----
    fun observeAllLessons(courseId: String): Flow<List<VideoLesson>> =
        db.collection("courses").document(courseId).collection("lessons")
            .snapshots()
            .map { snap -> snap.toObjects(VideoLesson::class.java, estimate).sortedBy { it.sortOrder } }

    suspend fun saveLesson(
        courseId: String,
        lessonId: String?,
        folderId: String,
        title: String,
        youtubeUrl: String,
        thumbnailUrl: String,
        description: String,
        sortOrder: Long,
        published: Boolean
    ): Result<Unit> {
        var path = "courses/$courseId/lessons"
        return try {
            requireUserId()
            require(title.trim().length in 1..160) { "Lesson title is required." }
            val videoId = MediaUtils.extractYouTubeVideoId(youtubeUrl)
                ?: throw IllegalArgumentException("Invalid YouTube URL. Paste a valid youtube.com or youtu.be video link.")
            if (thumbnailUrl.isNotBlank()) {
                require(MediaUtils.isValidWebUrl(thumbnailUrl)) { "Thumbnail URL must be a valid http/https link." }
            }
            val effectiveThumb = thumbnailUrl.trim().ifBlank { MediaUtils.getYouTubeThumbnailUrl(videoId) }
            val col = db.collection("courses").document(courseId).collection("lessons")
            if (lessonId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "folderId" to folderId.trim().take(128),
                        "title" to title.trim().take(160),
                        "youtubeUrl" to youtubeUrl.trim().take(500),
                        "youtubeVideoId" to videoId,
                        "thumbnailUrl" to effectiveThumb.take(1000),
                        "description" to description.trim().take(1500),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                recalculateCourseCounts(courseId)
            } else {
                val ref = col.document(lessonId)
                path = ref.path
                ref.update(
                    mapOf(
                        "folderId" to folderId.trim().take(128),
                        "title" to title.trim().take(160),
                        "youtubeUrl" to youtubeUrl.trim().take(500),
                        "youtubeVideoId" to videoId,
                        "thumbnailUrl" to effectiveThumb.take(1000),
                        "description" to description.trim().take(1500),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLesson(courseId: String, lessonId: String): Result<Unit> {
        val result = deleteDoc("courses/$courseId/lessons", lessonId)
        if (result.isSuccess) recalculateCourseCounts(courseId)
        return result
    }

    // ---- PDF Materials CRUD ----
    fun observeAllMaterials(courseId: String): Flow<List<PdfMaterial>> =
        db.collection("courses").document(courseId).collection("materials")
            .snapshots()
            .map { snap -> snap.toObjects(PdfMaterial::class.java, estimate).sortedBy { it.sortOrder } }

    suspend fun saveMaterial(
        courseId: String,
        materialId: String?,
        folderId: String,
        title: String,
        driveUrl: String,
        description: String,
        sortOrder: Long,
        published: Boolean
    ): Result<Unit> {
        var path = "courses/$courseId/materials"
        return try {
            requireUserId()
            require(title.trim().length in 1..160) { "PDF title is required." }
            require(MediaUtils.isValidWebUrl(driveUrl)) { "Please enter a valid Google Drive or PDF URL." }
            val col = db.collection("courses").document(courseId).collection("materials")
            if (materialId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "courseId" to courseId,
                        "folderId" to folderId.trim().take(128),
                        "title" to title.trim().take(160),
                        "driveUrl" to driveUrl.trim().take(1000),
                        "description" to description.trim().take(1000),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = col.document(materialId)
                path = ref.path
                ref.update(
                    mapOf(
                        "folderId" to folderId.trim().take(128),
                        "title" to title.trim().take(160),
                        "driveUrl" to driveUrl.trim().take(1000),
                        "description" to description.trim().take(1000),
                        "sortOrder" to sortOrder.coerceIn(0L, 100000L),
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMaterial(courseId: String, materialId: String): Result<Unit> =
        deleteDoc("courses/$courseId/materials", materialId)

    // ---- Student Management ----
    fun observeAllStudents(): Flow<List<UserProfile>> =
        db.collection("users")
            .limit(200)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun getStudentEnrollments(userId: String): Result<List<Enrollment>> {
        val path = "users/$userId/enrollments"
        return try {
            requireUserId()
            val list = db.collection("users").document(userId).collection("enrollments")
                .get().await().toObjects(Enrollment::class.java, estimate)
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun setUserBanned(userId: String, banned: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId)
                .update(
                    mapOf(
                        "banned" to banned,
                        "status" to if (banned) "banned" else "active",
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

    // ---- Owner-only Admin Management ----
    fun observeAllAdmins(): Flow<List<AdminRecord>> =
        db.collection("admins")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminRecord::class.java, estimate)
                    .sortedWith(compareBy<AdminRecord> { if (it.role == "owner") 0 else 1 }.thenBy { it.name })
            }

    suspend fun saveAdmin(
        targetUid: String,
        email: String,
        name: String,
        role: String,
        active: Boolean,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "admins/$targetUid"
        return try {
            requireUserId()
            val uid = targetUid.trim()
            require(uid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "Invalid Firebase Auth UID format." }
            require(role == "admin" || role == "editor") { "Only 'admin' or 'editor' roles can be assigned in-app." }
            require(name.trim().isNotBlank() && email.trim().contains("@")) { "Valid name and email are required." }
            val ref = db.collection("admins").document(uid)
            path = ref.path
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "name" to name.trim().take(100),
                        "email" to email.trim().take(150),
                        "role" to role,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(100),
                        "email" to email.trim().take(150),
                        "role" to role,
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(targetUid: String): Result<Unit> = deleteDoc("admins", targetUid)

    // ---- Announcements CRUD ----
    fun observeAllAnnouncements(): Flow<List<Announcement>> =
        db.collection("announcements")
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun saveAnnouncement(
        announcementId: String?,
        title: String,
        body: String,
        category: String,
        published: Boolean
    ): Result<Unit> {
        var path = "announcements"
        return try {
            requireUserId()
            require(title.trim().length in 1..160) { "Announcement title is required." }
            require(body.trim().length in 1..2000) { "Announcement body is required." }
            val col = db.collection("announcements")
            if (announcementId.isNullOrBlank()) {
                val ref = col.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "title" to title.trim().take(160),
                        "body" to body.trim().take(2000),
                        "category" to category.trim().ifBlank { "General" }.take(60),
                        "published" to published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val ref = col.document(announcementId)
                path = ref.path
                ref.update(
                    mapOf(
                        "title" to title.trim().take(160),
                        "body" to body.trim().take(2000),
                        "category" to category.trim().ifBlank { "General" }.take(60),
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Result<Unit> =
        deleteDoc("announcements", announcementId)

    // ---- Dynamic Settings ----
    suspend fun saveSettings(settings: AppSettings): Result<Unit> {
        val path = "settings/app"
        return try {
            requireUserId()
            require(settings.appName.trim().length in 1..60) { "App name is required (max 60 chars)." }
            db.collection("settings").document("app").set(
                mapOf(
                    "appName" to settings.appName.trim().take(60),
                    "logoUrl" to settings.logoUrl.trim().take(1000),
                    "contactEmail" to settings.contactEmail.trim().take(150),
                    "contactPhone" to settings.contactPhone.trim().take(40),
                    "supportUrl" to settings.supportUrl.trim().take(500),
                    "aboutText" to settings.aboutText.trim().take(2000),
                    "homeGreeting" to settings.homeGreeting.trim().take(120),
                    "homeBannerNote" to settings.homeBannerNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- Internal Helpers ----
    private suspend fun recalculateCourseCounts(courseId: String) {
        try {
            val courseRef = db.collection("courses").document(courseId)
            val foldersCount = courseRef.collection("folders").count().get(AggregateSource.SERVER).await().count
            val lessonsCount = courseRef.collection("lessons").count().get(AggregateSource.SERVER).await().count
            courseRef.update(
                mapOf(
                    "folderCount" to foldersCount,
                    "lessonCount" to lessonsCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "courses/$courseId")
        }
    }

    private suspend fun deleteDoc(collectionPath: String, docId: String): Result<Unit> {
        val path = "$collectionPath/$docId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteInBatches(refs: List<com.google.firebase.firestore.DocumentReference>) {
        refs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }
}
