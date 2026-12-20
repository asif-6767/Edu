package edu.education.eduapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.Announcement
import edu.education.eduapp.data.AppSettings
import edu.education.eduapp.data.Banner
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.DownloadedPdfEntity
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.PdfMaterial
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.UserProfile
import edu.education.eduapp.data.friendlyFirestoreMessage
import edu.education.eduapp.repository.EduuRepository
import edu.education.eduapp.utils.PdfDownloadManager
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

class StudentViewModel(
    private val repository: EduuRepository,
    private val pdfDownloadManager: PdfDownloadManager,
    downloadedPdfsFlow: Flow<List<DownloadedPdfEntity>>,
    private val currentUserId: String
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _enrollingCourseId = MutableStateFlow<String?>(null)
    val enrollingCourseId: StateFlow<String?> = _enrollingCourseId.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _refreshTick = MutableStateFlow(0)
    val refreshTick: StateFlow<Int> = _refreshTick.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiState("Failed to load profile")

    val adminRecord: StateFlow<AdminRecord?> = repository.observeAdminRecord(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val adminResolved: StateFlow<Boolean> = repository.observeAdminRecord(currentUserId)
        .map { true }
        .catch { error ->
            if (isPureCancellation(error)) throw error
            emit(true)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val settings: StateFlow<AppSettings> = repository.observeSettings()
        .catch { error ->
            if (isPureCancellation(error)) throw error
            emit(AppSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val banners: StateFlow<UiState<List<Banner>>> = repository.observeActiveBanners()
        .toUiState("Failed to load banners")

    val courses: StateFlow<UiState<List<Course>>> = repository.observePublishedCourses()
        .toUiState("Failed to load courses")

    val enrollments: StateFlow<UiState<List<Enrollment>>> = repository.observeEnrollments(currentUserId)
        .toUiState("Failed to load enrollments")

    val announcements: StateFlow<UiState<List<Announcement>>> = repository.observePublishedAnnouncements()
        .toUiState("Failed to load announcements")

    val downloadedPdfs: StateFlow<List<DownloadedPdfEntity>> = downloadedPdfsFlow
        .catch { error ->
            if (isPureCancellation(error)) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun ensureProfileExists(user: FirebaseUser) {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(user)
            if (res.isFailure) {
                _message.value = res.exceptionOrNull()?.let {
                    friendlyFirestoreMessage(it, "Could not initialize user profile.")
                }
            }
        }
    }

    fun refresh() {
        _refreshTick.value += 1
    }

    fun clearMessage() {
        _message.value = null
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun enroll(course: Course, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _enrollingCourseId.value = course.id
            val result = repository.enrollInCourse(course)
            _enrollingCourseId.value = null
            result.onSuccess {
                _message.value = "Enrolled in ${course.title}!"
                onSuccess()
            }.onFailure { err ->
                _message.value = friendlyFirestoreMessage(err, "Enrollment failed. Please try again.")
            }
        }
    }

    fun updateProfile(name: String, phone: String, bio: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.updateOwnProfile(name = name, phone = phone, bio = bio)
            result.onSuccess {
                _message.value = "Profile updated successfully."
                onSuccess()
            }.onFailure { err ->
                _message.value = friendlyFirestoreMessage(err, "Could not update profile.")
            }
        }
    }

    fun downloadMaterial(courseTitle: String, material: PdfMaterial) {
        val key = pdfDownloadManager.materialKey(material.courseId, material.id)
        if (_downloadProgress.value.containsKey(key)) return
        viewModelScope.launch {
            _downloadProgress.value = _downloadProgress.value + (key to 0.02f)
            val result = pdfDownloadManager.downloadPdf(
                courseId = material.courseId,
                courseTitle = courseTitle,
                materialId = material.id,
                title = material.title,
                driveUrl = material.driveUrl,
                onProgress = { progress ->
                    _downloadProgress.value = _downloadProgress.value + (key to progress)
                }
            )
            _downloadProgress.value = _downloadProgress.value - key
            result.onSuccess {
                _message.value = "Downloaded '${material.title}'. Find it in Profile → Downloaded PDFs."
            }.onFailure { err ->
                _message.value = err.message ?: "Failed to download PDF."
            }
        }
    }

    fun deleteDownloadedPdf(entity: DownloadedPdfEntity) {
        viewModelScope.launch {
            val result = pdfDownloadManager.deleteDownload(entity)
            result.onSuccess {
                _message.value = "Removed '${entity.title}' from device storage."
            }.onFailure { err ->
                _message.value = err.message ?: "Could not delete file."
            }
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
