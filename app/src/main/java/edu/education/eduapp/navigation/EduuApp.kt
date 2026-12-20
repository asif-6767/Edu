package edu.education.eduapp.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.EduuFirebaseInitializer
import edu.education.eduapp.data.EduuLocalDatabase
import edu.education.eduapp.data.FirebaseInitState
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.VideoLesson
import edu.education.eduapp.repository.AdminRepository
import edu.education.eduapp.repository.EduuRepository
import edu.education.eduapp.ui.admin.AdminAnnouncementsScreen
import edu.education.eduapp.ui.admin.AdminBannersScreen
import edu.education.eduapp.ui.admin.AdminContentManagerScreen
import edu.education.eduapp.ui.admin.AdminCoursesScreen
import edu.education.eduapp.ui.admin.AdminDashboardScreen
import edu.education.eduapp.ui.admin.AdminModule
import edu.education.eduapp.ui.admin.AdminRolesScreen
import edu.education.eduapp.ui.admin.AdminSettingsScreen
import edu.education.eduapp.ui.admin.AdminStudentsScreen
import edu.education.eduapp.ui.auth.AuthScreen
import edu.education.eduapp.ui.auth.BannedAccountScreen
import edu.education.eduapp.ui.auth.EmailAuthHelper
import edu.education.eduapp.ui.auth.FirebaseConfigErrorScreen
import edu.education.eduapp.ui.auth.RoleChooserScreen
import edu.education.eduapp.ui.courses.CourseDetailsScreen
import edu.education.eduapp.ui.courses.CoursesScreen
import edu.education.eduapp.ui.exam.ExamScreen
import edu.education.eduapp.ui.folders.CourseContentScreen
import edu.education.eduapp.ui.home.AnnouncementsScreen
import edu.education.eduapp.ui.home.HomeScreen
import edu.education.eduapp.ui.pdf.PdfViewerScreen
import edu.education.eduapp.ui.profile.ProfileScreen
import edu.education.eduapp.ui.video.VideoPlayerScreen
import edu.education.eduapp.utils.MediaUtils
import edu.education.eduapp.utils.PdfDownloadManager
import edu.education.eduapp.viewmodel.AdminViewModel
import edu.education.eduapp.viewmodel.CourseBrowserViewModel
import edu.education.eduapp.viewmodel.StudentViewModel
import kotlinx.coroutines.launch

private enum class StudentTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    COURSES("Courses", Icons.Filled.School, Icons.Outlined.School, "nav_courses"),
    EXAM("Exam", Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_exam"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

private enum class WorkspaceMode {
    CHOOSER, STUDENT, ADMIN
}

private sealed interface StudentOverlay {
    data object None : StudentOverlay
    data object Announcements : StudentOverlay
    data class CourseDetails(val courseId: String) : StudentOverlay
    data class CourseContent(val courseId: String) : StudentOverlay
    data class VideoPlayer(val courseId: String, val lesson: VideoLesson, val playlist: List<VideoLesson>) : StudentOverlay
    data class PdfViewer(
        val title: String,
        val sourceUrl: String,
        val localFilePath: String?,
        val materialToDownload: (() -> Unit)? = null
    ) : StudentOverlay
}

@Composable
fun EduuAppRoot() {
    val context = LocalContext.current
    var initState by remember { mutableStateOf(EduuFirebaseInitializer.initialize(context)) }

    when (val state = initState) {
        is FirebaseInitState.MissingApiKey -> {
            FirebaseConfigErrorScreen(
                message = state.message,
                isMissingApiKey = true,
                onRetry = { initState = EduuFirebaseInitializer.initialize(context) }
            )
            return
        }

        is FirebaseInitState.Error -> {
            FirebaseConfigErrorScreen(
                message = state.message,
                isMissingApiKey = false,
                onRetry = { initState = EduuFirebaseInitializer.initialize(context) }
            )
            return
        }

        FirebaseInitState.Uninitialized -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        is FirebaseInitState.Ready -> {
            val auth = remember(state.app) { EduuFirebaseInitializer.getAuth() }
            val db = remember(state.app) { EduuFirebaseInitializer.getFirestore() }
            EduuAuthorizedContent(auth = auth, db = db)
        }
    }
}

@Composable
private fun EduuAuthorizedContent(
    auth: FirebaseAuth,
    db: FirebaseFirestore
) {
    var currentUser by remember(auth) { mutableStateOf(auth.currentUser) }
    var isRegistering by remember { mutableStateOf(false) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null || isRegistering) {
        AuthScreen(
            auth = auth,
            db = db,
            onRegistrationStateChanged = { registering -> isRegistering = registering },
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedEduuShell(user = user, auth = auth, db = db)
        }
    }
}

@Composable
private fun AuthenticatedEduuShell(
    user: FirebaseUser,
    auth: FirebaseAuth,
    db: FirebaseFirestore
) {
    val studentVm: StudentViewModel = viewModel(
        key = "student_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = EduuLocalDatabase.getInstance(app).downloadedPdfDao()
                StudentViewModel(
                    repository = EduuRepository(db = db, auth = auth),
                    pdfDownloadManager = PdfDownloadManager(app, dao),
                    downloadedPdfsFlow = dao.observeAll(),
                    currentUserId = user.uid
                )
            }
        }
    )

    LaunchedEffect(user.uid) {
        studentVm.ensureProfileExists(user)
    }

    val profileState by studentVm.userProfile.collectAsStateWithLifecycle()
    val adminRecord by studentVm.adminRecord.collectAsStateWithLifecycle()
    val adminResolved by studentVm.adminResolved.collectAsStateWithLifecycle()
    val settings by studentVm.settings.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val isActiveAdmin = adminRecord?.isActiveAdmin == true

    var workspaceMode by remember(user.uid) { mutableStateOf<WorkspaceMode?>(null) }

    val performLogout: () -> Unit = {
        EmailAuthHelper.signOut(auth)
    }

    // Check ban status BEFORE granting access to student/admin content
    val isBanned = profile?.banned == true || profile?.status.equals("banned", ignoreCase = true)
    if (isBanned && !isActiveAdmin) {
        BannedAccountScreen(
            contactEmail = settings.contactEmail,
            onLogout = performLogout
        )
        return
    }

    if (!adminResolved) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Decide initial mode after admin check resolves
    val activeMode = workspaceMode ?: if (isActiveAdmin) WorkspaceMode.CHOOSER else WorkspaceMode.STUDENT

    when (activeMode) {
        WorkspaceMode.CHOOSER -> {
            val adm = adminRecord
            if (adm != null && adm.isActiveAdmin) {
                RoleChooserScreen(
                    adminRecord = adm,
                    userName = profile?.name?.ifBlank { user.displayName.orEmpty() } ?: user.displayName.orEmpty(),
                    appName = settings.appName.ifBlank { "EDUU" },
                    onSelectAdmin = { workspaceMode = WorkspaceMode.ADMIN },
                    onSelectStudent = { workspaceMode = WorkspaceMode.STUDENT },
                    onLogout = performLogout
                )
            } else {
                workspaceMode = WorkspaceMode.STUDENT
            }
        }

        WorkspaceMode.ADMIN -> {
            val adm = adminRecord
            if (adm != null && adm.isActiveAdmin) {
                AdminShell(
                    uid = user.uid,
                    auth = auth,
                    db = db,
                    adminRecord = adm,
                    onSwitchToStudent = { workspaceMode = WorkspaceMode.STUDENT }
                )
            } else {
                workspaceMode = WorkspaceMode.STUDENT
            }
        }

        WorkspaceMode.STUDENT -> {
            StudentShell(
                user = user,
                auth = auth,
                db = db,
                studentVm = studentVm,
                isActiveAdmin = isActiveAdmin,
                adminRecord = adminRecord,
                onOpenAdminDashboard = {
                    if (isActiveAdmin) workspaceMode = WorkspaceMode.ADMIN
                },
                onLogout = performLogout
            )
        }
    }
}

@Composable
private fun StudentShell(
    user: FirebaseUser,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    studentVm: StudentViewModel,
    isActiveAdmin: Boolean,
    adminRecord: AdminRecord?,
    onOpenAdminDashboard: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by studentVm.userProfile.collectAsStateWithLifecycle()
    val settings by studentVm.settings.collectAsStateWithLifecycle()
    val bannersState by studentVm.banners.collectAsStateWithLifecycle()
    val coursesState by studentVm.courses.collectAsStateWithLifecycle()
    val enrollmentsState by studentVm.enrollments.collectAsStateWithLifecycle()
    val announcementsState by studentVm.announcements.collectAsStateWithLifecycle()
    val downloadedPdfs by studentVm.downloadedPdfs.collectAsStateWithLifecycle()
    val downloadProgress by studentVm.downloadProgress.collectAsStateWithLifecycle()
    val enrollingCourseId by studentVm.enrollingCourseId.collectAsStateWithLifecycle()
    val vmMessage by studentVm.message.collectAsStateWithLifecycle()

    LaunchedEffect(vmMessage) {
        vmMessage?.let {
            snackbarHostState.showSnackbar(it)
            studentVm.clearMessage()
        }
    }

    var currentTab by remember { mutableStateOf(StudentTab.HOME) }
    var overlayStack by remember { mutableStateOf<List<StudentOverlay>>(emptyList()) }
    val currentOverlay = overlayStack.lastOrNull() ?: StudentOverlay.None

    val pushOverlay: (StudentOverlay) -> Unit = { overlayStack = overlayStack + it }
    val popOverlay: () -> Unit = {
        if (overlayStack.isNotEmpty()) overlayStack = overlayStack.dropLast(1)
    }

    val openExternalUrl: (String) -> Unit = { url ->
        if (MediaUtils.isValidWebUrl(url)) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                studentVm.showMessage("No browser app available to open this link.")
            }
        } else {
            studentVm.showMessage("Invalid URL configured for this banner.")
        }
    }

    val enrolledIds = remember(enrollmentsState) {
        val state = enrollmentsState
        if (state is UiState.Success) state.data.map { it.courseId }.toSet()
        else emptySet()
    }
    val allCourses = (coursesState as? UiState.Success)?.data ?: emptyList()

    val showChrome = currentOverlay is StudentOverlay.None
    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.name?.ifBlank { user.displayName.orEmpty() } ?: user.displayName.orEmpty().ifBlank { "Student" }
    val displayEmail = profile?.email?.ifBlank { user.email.orEmpty() } ?: user.email.orEmpty()
    val displayPhoto = profile?.photoUrl?.ifBlank { user.photoUrl?.toString().orEmpty() } ?: user.photoUrl?.toString().orEmpty()

    BackHandler(enabled = currentOverlay !is StudentOverlay.None || currentTab != StudentTab.HOME) {
        if (currentOverlay !is StudentOverlay.None) {
            popOverlay()
        } else {
            currentTab = StudentTab.HOME
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && showChrome

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        StudentTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail {
                        StudentTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .padding(bottom = if (showChrome && !useRail) innerPadding.calculateBottomPadding() else 0.dp)
                ) {
                    when (val overlay = currentOverlay) {
                        StudentOverlay.None -> {
                            when (currentTab) {
                                StudentTab.HOME -> HomeScreen(
                                    userName = displayName,
                                    userPhotoUrl = displayPhoto,
                                    settings = settings,
                                    bannersState = bannersState,
                                    coursesState = coursesState,
                                    enrollmentsState = enrollmentsState,
                                    announcementsState = announcementsState,
                                    isActiveAdmin = isActiveAdmin,
                                    onOpenCourse = { id -> pushOverlay(StudentOverlay.CourseDetails(id)) },
                                    onOpenExternalUrl = openExternalUrl,
                                    onOpenAnnouncements = { pushOverlay(StudentOverlay.Announcements) },
                                    onOpenProfile = { currentTab = StudentTab.PROFILE },
                                    onSeeAllCourses = { currentTab = StudentTab.COURSES },
                                    onOpenAdminDashboard = onOpenAdminDashboard,
                                    onRefresh = { studentVm.refresh() }
                                )

                                StudentTab.COURSES -> CoursesScreen(
                                    coursesState = coursesState,
                                    enrollmentsState = enrollmentsState,
                                    onOpenCourse = { id -> pushOverlay(StudentOverlay.CourseDetails(id)) },
                                    onRefresh = { studentVm.refresh() }
                                )

                                StudentTab.EXAM -> ExamScreen()

                                StudentTab.PROFILE -> ProfileScreen(
                                    uid = user.uid,
                                    profile = profile,
                                    fallbackName = displayName,
                                    fallbackEmail = displayEmail,
                                    fallbackPhotoUrl = displayPhoto,
                                    adminRecord = adminRecord,
                                    settings = settings,
                                    enrollmentsState = enrollmentsState,
                                    downloadedPdfs = downloadedPdfs,
                                    onUpdateProfile = { n, p, b -> studentVm.updateProfile(n, p, b) },
                                    onOpenCourse = { id -> pushOverlay(StudentOverlay.CourseDetails(id)) },
                                    onOpenDownloadedPdf = { pdf ->
                                        pushOverlay(
                                            StudentOverlay.PdfViewer(
                                                title = pdf.title,
                                                sourceUrl = pdf.sourceUrl,
                                                localFilePath = pdf.localPath
                                            )
                                        )
                                    },
                                    onDeleteDownloadedPdf = { studentVm.deleteDownloadedPdf(it) },
                                    onOpenAnnouncements = { pushOverlay(StudentOverlay.Announcements) },
                                    onOpenAdminDashboard = onOpenAdminDashboard,
                                    onSendPasswordReset = { email, onDone ->
                                        scope.launch {
                                            val res = EmailAuthHelper.sendPasswordReset(auth = auth, email = email)
                                            onDone(res)
                                        }
                                    },
                                    onShowMessage = { studentVm.showMessage(it) },
                                    onLogout = onLogout
                                )
                            }
                        }

                        StudentOverlay.Announcements -> {
                            AnnouncementsScreen(
                                announcementsState = announcementsState,
                                onBack = popOverlay
                            )
                        }

                        is StudentOverlay.CourseDetails -> {
                            val course = allCourses.firstOrNull { it.id == overlay.courseId }
                            if (course == null) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Course not found or unpublished.")
                                }
                            } else {
                                CourseDetailsScreen(
                                    course = course,
                                    enrolled = course.id in enrolledIds,
                                    isEnrolling = enrollingCourseId == course.id,
                                    onBack = popOverlay,
                                    onEnroll = { studentVm.enroll(course) },
                                    onOpenContent = { pushOverlay(StudentOverlay.CourseContent(course.id)) }
                                )
                            }
                        }

                        is StudentOverlay.CourseContent -> {
                            val course = allCourses.firstOrNull { it.id == overlay.courseId } ?: Course(id = overlay.courseId, title = "Course")
                            val browserVm: CourseBrowserViewModel = viewModel(
                                key = "browser_${user.uid}_${overlay.courseId}",
                                factory = viewModelFactory {
                                    initializer {
                                        CourseBrowserViewModel(EduuRepository(db = db, auth = auth), overlay.courseId)
                                    }
                                }
                            )
                            val foldersState by browserVm.folders.collectAsStateWithLifecycle()
                            val lessonsState by browserVm.lessons.collectAsStateWithLifecycle()
                            val materialsState by browserVm.materials.collectAsStateWithLifecycle()
                            val folderStack by browserVm.folderStack.collectAsStateWithLifecycle()

                            CourseContentScreen(
                                course = course,
                                foldersState = foldersState,
                                lessonsState = lessonsState,
                                materialsState = materialsState,
                                folderStack = folderStack,
                                downloadedPdfs = downloadedPdfs,
                                downloadProgress = downloadProgress,
                                onBack = {
                                    if (!browserVm.navigateUp()) popOverlay()
                                },
                                onOpenFolder = { browserVm.openFolder(it) },
                                onJumpBreadcrumb = { browserVm.jumpToBreadcrumb(it) },
                                onPlayLesson = { lesson, playlist ->
                                    pushOverlay(StudentOverlay.VideoPlayer(course.id, lesson, playlist))
                                },
                                onOpenPdf = { mat, downloaded ->
                                    pushOverlay(
                                        StudentOverlay.PdfViewer(
                                            title = mat.title,
                                            sourceUrl = mat.driveUrl,
                                            localFilePath = downloaded?.localPath,
                                            materialToDownload = if (downloaded == null) {
                                                { studentVm.downloadMaterial(course.title, mat) }
                                            } else null
                                        )
                                    )
                                },
                                onDownloadPdf = { mat -> studentVm.downloadMaterial(course.title, mat) }
                            )
                        }

                        is StudentOverlay.VideoPlayer -> {
                            val browserVm: CourseBrowserViewModel = viewModel(
                                key = "browser_${user.uid}_${overlay.courseId}",
                                factory = viewModelFactory {
                                    initializer {
                                        CourseBrowserViewModel(EduuRepository(db = db, auth = auth), overlay.courseId)
                                    }
                                }
                            )
                            VideoPlayerScreen(
                                lesson = overlay.lesson,
                                playlist = overlay.playlist,
                                onSelectLesson = { next ->
                                    overlayStack = overlayStack.dropLast(1) +
                                        StudentOverlay.VideoPlayer(overlay.courseId, next, overlay.playlist)
                                },
                                onLessonOpened = { browserVm.recordWatchedLesson(it) },
                                onBack = popOverlay
                            )
                        }

                        is StudentOverlay.PdfViewer -> {
                            PdfViewerScreen(
                                title = overlay.title,
                                sourceUrl = overlay.sourceUrl,
                                localFilePath = overlay.localFilePath,
                                onDownloadClick = overlay.materialToDownload,
                                onBack = popOverlay
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminShell(
    uid: String,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    adminRecord: AdminRecord,
    onSwitchToStudent: () -> Unit
) {
    val adminVm: AdminViewModel = viewModel(
        key = "admin_${uid}_${adminRecord.role}",
        factory = viewModelFactory {
            initializer {
                AdminViewModel(
                    adminRepository = AdminRepository(db = db, auth = auth),
                    eduuRepository = EduuRepository(db = db, auth = auth),
                    isOwner = adminRecord.isOwnerRole
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    val message by adminVm.message.collectAsStateWithLifecycle()
    val statsState by adminVm.stats.collectAsStateWithLifecycle()
    val bannersState by adminVm.banners.collectAsStateWithLifecycle()
    val coursesState by adminVm.courses.collectAsStateWithLifecycle()
    val studentsState by adminVm.students.collectAsStateWithLifecycle()
    val adminsState by adminVm.admins.collectAsStateWithLifecycle()
    val announcementsState by adminVm.announcements.collectAsStateWithLifecycle()
    val settings by adminVm.settings.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            adminVm.clearMessage()
        }
    }

    var activeModule by remember { mutableStateOf(AdminModule.OVERVIEW) }
    var managingCourse by remember { mutableStateOf<Course?>(null) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.navigationBars
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val courseToManage = managingCourse
            if (courseToManage != null) {
                val allFolders by remember(courseToManage.id) {
                    adminVm.observeCourseFolders(courseToManage.id)
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val allLessons by remember(courseToManage.id) {
                    adminVm.observeCourseLessons(courseToManage.id)
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                val allMaterials by remember(courseToManage.id) {
                    adminVm.observeCourseMaterials(courseToManage.id)
                }.collectAsStateWithLifecycle(initialValue = emptyList())

                AdminContentManagerScreen(
                    course = courseToManage,
                    allFolders = allFolders,
                    allLessons = allLessons,
                    allMaterials = allMaterials,
                    onSaveFolder = { fId, parentId, title, desc, thumb, order, pub, onDone ->
                        adminVm.saveFolder(courseToManage.id, fId, parentId, title, desc, thumb, order, pub, onDone)
                    },
                    onDeleteFolderSubtree = { fId -> adminVm.deleteFolderSubtree(courseToManage.id, fId) },
                    onSaveLesson = { lId, fId, title, yt, thumb, desc, order, pub, onDone ->
                        adminVm.saveLesson(courseToManage.id, lId, fId, title, yt, thumb, desc, order, pub, onDone)
                    },
                    onDeleteLesson = { lId -> adminVm.deleteLesson(courseToManage.id, lId) },
                    onSaveMaterial = { mId, fId, title, url, desc, order, pub, onDone ->
                        adminVm.saveMaterial(courseToManage.id, mId, fId, title, url, desc, order, pub, onDone)
                    },
                    onDeleteMaterial = { mId -> adminVm.deleteMaterial(courseToManage.id, mId) },
                    onBack = { managingCourse = null }
                )
            } else {
                when (activeModule) {
                    AdminModule.OVERVIEW -> AdminDashboardScreen(
                        adminRecord = adminRecord,
                        statsState = statsState,
                        onRefreshStats = { adminVm.refreshStats() },
                        onOpenModule = { activeModule = it },
                        onSwitchToStudent = onSwitchToStudent
                    )

                    AdminModule.BANNERS -> AdminBannersScreen(
                        bannersState = bannersState,
                        courses = (coursesState as? UiState.Success)?.data ?: emptyList(),
                        onSaveBanner = { id, t, d, i, tt, tv, o, a, done ->
                            adminVm.saveBanner(id, t, d, i, tt, tv, o, a, done)
                        },
                        onDeleteBanner = { adminVm.deleteBanner(it) },
                        onBack = { activeModule = AdminModule.OVERVIEW }
                    )

                    AdminModule.COURSES -> AdminCoursesScreen(
                        coursesState = coursesState,
                        onSaveCourse = { id, t, sd, d, c, th, f, o, p, done ->
                            adminVm.saveCourse(id, t, sd, d, c, th, f, o, p, done)
                        },
                        onDeleteCourse = { adminVm.deleteCourse(it) },
                        onManageContent = { managingCourse = it },
                        onBack = { activeModule = AdminModule.OVERVIEW }
                    )

                    AdminModule.STUDENTS -> AdminStudentsScreen(
                        studentsState = studentsState,
                        onLoadEnrollments = { id, cb -> adminVm.loadStudentEnrollments(id, cb) },
                        onSetBanned = { id, banned -> adminVm.setUserBanned(id, banned) },
                        onBack = { activeModule = AdminModule.OVERVIEW }
                    )

                    AdminModule.ADMINS -> AdminRolesScreen(
                        isOwner = adminRecord.isOwnerRole,
                        adminsState = adminsState,
                        onSaveAdmin = { uidTarget, email, name, role, active, isUpdate, done ->
                            adminVm.saveAdmin(uidTarget, email, name, role, active, isUpdate, done)
                        },
                        onRemoveAdmin = { adminVm.removeAdmin(it) },
                        onBack = { activeModule = AdminModule.OVERVIEW }
                    )

                    AdminModule.ANNOUNCEMENTS -> AdminAnnouncementsScreen(
                        announcementsState = announcementsState,
                        onSave = { id, t, b, c, p, done ->
                            adminVm.saveAnnouncement(id, t, b, c, p, done)
                        },
                        onDelete = { adminVm.deleteAnnouncement(it) },
                        onBack = { activeModule = AdminModule.OVERVIEW }
                    )

                    AdminModule.SETTINGS -> AdminSettingsScreen(
                        initialSettings = settings,
                        onSave = { adminVm.saveSettings(it) },
                        onBack = { activeModule = AdminModule.OVERVIEW }
                    )
                }
            }
        }
    }
}
