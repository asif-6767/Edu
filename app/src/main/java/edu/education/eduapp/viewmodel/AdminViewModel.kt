package edu.education.eduapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.AdminStats
import edu.education.eduapp.data.Announcement
import edu.education.eduapp.data.AppSettings
import edu.education.eduapp.data.Banner
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.CourseFolder
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.PdfMaterial
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.UserProfile
import edu.education.eduapp.data.VideoLesson
import edu.education.eduapp.data.friendlyFirestoreMessage
import edu.education.eduapp.repository.AdminRepository
import edu.education.eduapp.repository.EduuRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepository: AdminRepository,
    private val eduuRepository: EduuRepository,
    val isOwner: Boolean
) : ViewModel() {

    private val _stats = MutableStateFlow<UiState<AdminStats>>(UiState.Loading)
    val stats: StateFlow<UiState<AdminStats>> = _stats.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val banners: StateFlow<UiState<List<Banner>>> = adminRepository.observeAllBanners()
        .toUiState("Failed to load banners")

    val courses: StateFlow<UiState<List<Course>>> = adminRepository.observeAllCourses()
        .toUiState("Failed to load courses")

    val students: StateFlow<UiState<List<UserProfile>>> = adminRepository.observeAllStudents()
        .toUiState("Failed to load students")

    val announcements: StateFlow<UiState<List<Announcement>>> = adminRepository.observeAllAnnouncements()
        .toUiState("Failed to load announcements")

    val settings: StateFlow<AppSettings> = eduuRepository.observeSettings()
        .catch { error ->
            if (isPureCancellation(error)) throw error
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val admins: StateFlow<UiState<List<AdminRecord>>> =
        if (isOwner) adminRepository.observeAllAdmins().toUiState("Failed to load admins")
        else MutableStateFlow<UiState<List<AdminRecord>>>(UiState.Success(emptyList())).asStateFlow()

    init {
        refreshStats()
    }

    fun clearMessage() {
        _message.value = null
    }

    fun refreshStats() {
        viewModelScope.launch {
            _stats.value = UiState.Loading
            adminRepository.fetchDashboardStats()
                .onSuccess { _stats.value = UiState.Success(it) }
                .onFailure { _stats.value = UiState.Error(friendlyFirestoreMessage(it, "Could not fetch statistics.")) }
        }
    }

    // ---- Banners ----
    fun saveBanner(
        bannerId: String?,
        title: String,
        description: String,
        imageUrl: String,
        targetType: String,
        targetValue: String,
        sortOrder: Long,
        active: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("Banner saved.") {
        adminRepository.saveBanner(bannerId, title, description, imageUrl, targetType, targetValue, sortOrder, active)
            .also { if (it.isSuccess) onDone() }
    }

    fun deleteBanner(bannerId: String) = runAction("Banner deleted.") {
        adminRepository.deleteBanner(bannerId)
    }

    // ---- Courses ----
    fun saveCourse(
        courseId: String?,
        title: String,
        shortDescription: String,
        description: String,
        category: String,
        thumbnailUrl: String,
        features: List<String>,
        sortOrder: Long,
        published: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("Course saved.") {
        val r = adminRepository.saveCourse(
            courseId, title, shortDescription, description, category, thumbnailUrl, features, sortOrder, published
        )
        if (r.isSuccess) {
            refreshStats()
            onDone()
        }
        r.map { Unit }
    }

    fun deleteCourse(courseId: String) = runAction("Course and its content deleted.") {
        adminRepository.deleteCourseWithContent(courseId).also { if (it.isSuccess) refreshStats() }
    }

    // ---- Course Content Streams ----
    fun observeCourseFolders(courseId: String): Flow<List<CourseFolder>> =
        adminRepository.observeAllFolders(courseId)

    fun observeCourseLessons(courseId: String): Flow<List<VideoLesson>> =
        adminRepository.observeAllLessons(courseId)

    fun observeCourseMaterials(courseId: String): Flow<List<PdfMaterial>> =
        adminRepository.observeAllMaterials(courseId)

    fun saveFolder(
        courseId: String,
        folderId: String?,
        parentId: String,
        title: String,
        description: String,
        thumbnailUrl: String,
        sortOrder: Long,
        published: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("Folder saved.") {
        adminRepository.saveFolder(courseId, folderId, parentId, title, description, thumbnailUrl, sortOrder, published)
            .also { if (it.isSuccess) onDone() }
    }

    fun deleteFolderSubtree(courseId: String, folderId: String) = runAction("Folder tree deleted.") {
        adminRepository.deleteFolderSubtree(courseId, folderId).also { if (it.isSuccess) refreshStats() }
    }

    fun saveLesson(
        courseId: String,
        lessonId: String?,
        folderId: String,
        title: String,
        youtubeUrl: String,
        thumbnailUrl: String,
        description: String,
        sortOrder: Long,
        published: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("Video lesson saved.") {
        adminRepository.saveLesson(
            courseId, lessonId, folderId, title, youtubeUrl, thumbnailUrl, description, sortOrder, published
        ).also {
            if (it.isSuccess) {
                refreshStats()
                onDone()
            }
        }
    }

    fun deleteLesson(courseId: String, lessonId: String) = runAction("Lesson deleted.") {
        adminRepository.deleteLesson(courseId, lessonId).also { if (it.isSuccess) refreshStats() }
    }

    fun saveMaterial(
        courseId: String,
        materialId: String?,
        folderId: String,
        title: String,
        driveUrl: String,
        description: String,
        sortOrder: Long,
        published: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("PDF material saved.") {
        adminRepository.saveMaterial(courseId, materialId, folderId, title, driveUrl, description, sortOrder, published)
            .also { if (it.isSuccess) onDone() }
    }

    fun deleteMaterial(courseId: String, materialId: String) = runAction("PDF material deleted.") {
        adminRepository.deleteMaterial(courseId, materialId)
    }

    // ---- Students ----
    fun setUserBanned(userId: String, banned: Boolean) =
        runAction(if (banned) "User banned." else "User unbanned.") {
            adminRepository.setUserBanned(userId, banned).also { if (it.isSuccess) refreshStats() }
        }

    fun loadStudentEnrollments(userId: String, onResult: (List<Enrollment>) -> Unit) {
        viewModelScope.launch {
            adminRepository.getStudentEnrollments(userId)
                .onSuccess { onResult(it) }
                .onFailure {
                    _message.value = friendlyFirestoreMessage(it, "Could not load student enrollments.")
                    onResult(emptyList())
                }
        }
    }

    // ---- Owner-only Admins ----
    fun saveAdmin(
        targetUid: String,
        email: String,
        name: String,
        role: String,
        active: Boolean,
        isUpdate: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("Admin saved.") {
        adminRepository.saveAdmin(targetUid, email, name, role, active, isUpdate)
            .also { if (it.isSuccess) onDone() }
    }

    fun removeAdmin(targetUid: String) = runAction("Admin access removed.") {
        adminRepository.removeAdmin(targetUid)
    }

    // ---- Announcements ----
    fun saveAnnouncement(
        announcementId: String?,
        title: String,
        body: String,
        category: String,
        published: Boolean,
        onDone: () -> Unit = {}
    ) = runAction("Announcement saved.") {
        adminRepository.saveAnnouncement(announcementId, title, body, category, published)
            .also { if (it.isSuccess) onDone() }
    }

    fun deleteAnnouncement(announcementId: String) = runAction("Announcement deleted.") {
        adminRepository.deleteAnnouncement(announcementId)
    }

    // ---- Settings ----
    fun saveSettings(settings: AppSettings) = runAction("Settings updated.") {
        adminRepository.saveSettings(settings)
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            val result = block()
            _busy.value = false
            result.onSuccess { _message.value = successMessage }
                .onFailure { _message.value = friendlyFirestoreMessage(it, "Operation failed.") }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(UiState.Error(friendlyFirestoreMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun isPureCancellation(error: Throwable): Boolean {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return firestoreError == null && error is CancellationException
    }
}
