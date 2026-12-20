package edu.education.eduapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.CourseFolder
import edu.education.eduapp.data.PdfMaterial
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.VideoLesson
import edu.education.eduapp.data.friendlyFirestoreMessage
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

class CourseBrowserViewModel(
    private val repository: EduuRepository,
    val courseId: String
) : ViewModel() {

    val course: StateFlow<UiState<Course?>> = repository.observeCourse(courseId)
        .toUiState("Failed to load course")

    val folders: StateFlow<UiState<List<CourseFolder>>> = repository.observePublishedFolders(courseId)
        .toUiState("Failed to load course folders")

    val lessons: StateFlow<UiState<List<VideoLesson>>> = repository.observePublishedLessons(courseId)
        .toUiState("Failed to load lessons")

    val materials: StateFlow<UiState<List<PdfMaterial>>> = repository.observePublishedMaterials(courseId)
        .toUiState("Failed to load PDF materials")

    // Unlimited nested folder stack: empty list = course root ("")
    private val _folderStack = MutableStateFlow<List<CourseFolder>>(emptyList())
    val folderStack: StateFlow<List<CourseFolder>> = _folderStack.asStateFlow()

    val currentFolderId: String
        get() = _folderStack.value.lastOrNull()?.id ?: ""

    fun openFolder(folder: CourseFolder) {
        if (_folderStack.value.lastOrNull()?.id != folder.id) {
            _folderStack.value = _folderStack.value + folder
        }
    }

    fun navigateUp(): Boolean {
        return if (_folderStack.value.isNotEmpty()) {
            _folderStack.value = _folderStack.value.dropLast(1)
            true
        } else {
            false
        }
    }

    fun jumpToRoot() {
        _folderStack.value = emptyList()
    }

    fun jumpToBreadcrumb(index: Int) {
        if (index < 0) {
            _folderStack.value = emptyList()
        } else if (index < _folderStack.value.size) {
            _folderStack.value = _folderStack.value.take(index + 1)
        }
    }

    fun recordWatchedLesson(lesson: VideoLesson) {
        viewModelScope.launch {
            repository.updateResumeLesson(
                courseId = courseId,
                lessonId = lesson.id,
                lessonTitle = lesson.title
            )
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
}
