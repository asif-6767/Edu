package edu.education.eduapp.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuInk
import com.example.ui.theme.EduuInkLight
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.Announcement
import edu.education.eduapp.data.AppSettings
import edu.education.eduapp.data.Banner
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.UiState
import edu.education.eduapp.ui.components.CourseCard
import edu.education.eduapp.ui.components.EduuLogoBadge
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.InitialsAvatar
import edu.education.eduapp.ui.components.ShimmerBox
import edu.education.eduapp.ui.components.StatusBadge
import edu.education.eduapp.ui.components.UrlImageBox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    userName: String,
    userPhotoUrl: String,
    settings: AppSettings,
    bannersState: UiState<List<Banner>>,
    coursesState: UiState<List<Course>>,
    enrollmentsState: UiState<List<Enrollment>>,
    announcementsState: UiState<List<Announcement>>,
    isActiveAdmin: Boolean,
    onOpenCourse: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenProfile: () -> Unit,
    onSeeAllCourses: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onRefresh: () -> Unit
) {
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val enrolledIds = remember(enrollmentsState) {
        if (enrollmentsState is UiState.Success) enrollmentsState.data.map { it.courseId }.toSet()
        else emptySet()
    }
    val announcementCount = if (announcementsState is UiState.Success) announcementsState.data.size else 0

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            onRefresh()
            scope.launch {
                delay(600)
                refreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Premium Dark Obsidian Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(EduuInk, EduuInkLight))
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            EduuLogoBadge(
                                logoUrl = settings.logoUrl,
                                appName = settings.appName.ifBlank { "EDUU" },
                                darkSurface = true
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isActiveAdmin) {
                                    IconButton(
                                        onClick = onOpenAdminDashboard,
                                        modifier = Modifier.testTag("home_admin_switch_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AdminPanelSettings,
                                            contentDescription = "Open Admin Dashboard",
                                            tint = Color(0xFFFCD34D)
                                        )
                                    }
                                }
                                Box {
                                    IconButton(
                                        onClick = onOpenAnnouncements,
                                        modifier = Modifier.testTag("home_notifications_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Notifications,
                                            contentDescription = "Announcements",
                                            tint = Color.White
                                        )
                                    }
                                    if (announcementCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 10.dp, end = 10.dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(EduuAmber)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onOpenProfile)
                                        .testTag("home_profile_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    InitialsAvatar(name = userName, photoUrl = userPhotoUrl, size = 36.dp)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = settings.homeGreeting.ifBlank { "Welcome back!" },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Text(
                                text = userName.ifBlank { "Student" },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (settings.homeBannerNote.isNotBlank()) {
                                Text(
                                    text = settings.homeBannerNote,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF93C5FD)
                                )
                            }
                        }
                    }
                }
            }

            // Auto-Sliding Banner Carousel
            item {
                Spacer(Modifier.height(16.dp))
                when (bannersState) {
                    UiState.Loading -> {
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(180.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }

                    is UiState.Error -> {
                        ErrorStateView(message = bannersState.message, onRetry = onRefresh)
                    }

                    is UiState.Success -> {
                        val banners = bannersState.data
                        if (banners.isNotEmpty()) {
                            BannerCarousel(
                                banners = banners,
                                onBannerClick = { banner ->
                                    if (banner.targetType == "COURSE" && banner.targetValue.isNotBlank()) {
                                        onOpenCourse(banner.targetValue)
                                    } else if (banner.targetType == "URL" && banner.targetValue.isNotBlank()) {
                                        onOpenExternalUrl(banner.targetValue)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Latest Announcement Strip
            if (announcementsState is UiState.Success && announcementsState.data.isNotEmpty()) {
                val latest = announcementsState.data.first()
                item {
                    Spacer(Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenAnnouncements)
                            .testTag("home_latest_announcement"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        border = BorderStroke(1.dp, EduuPrimary.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = "Notice",
                                tint = EduuPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = latest.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EduuInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = latest.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Continue Learning Section (Enrolled Courses)
            if (enrollmentsState is UiState.Success && enrollmentsState.data.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Continue Learning",
                        actionLabel = "See All",
                        onAction = onSeeAllCourses
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(enrollmentsState.data, key = { it.courseId }) { enrollment ->
                            Card(
                                modifier = Modifier
                                    .width(248.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenCourse(enrollment.courseId) },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UrlImageBox(
                                        url = enrollment.courseThumbnailUrl,
                                        contentDescription = enrollment.courseTitle,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = enrollment.courseTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = enrollment.lastLessonTitle.ifBlank { "Start watching classes" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EduuEmerald,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Continue",
                                        tint = EduuEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Premium Courses Section (Horizontal Cards)
            item {
                SectionHeader(
                    title = "Premium Courses",
                    actionLabel = "All Courses",
                    onAction = onSeeAllCourses
                )
            }

            when (coursesState) {
                UiState.Loading -> {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(3) {
                                ShimmerBox(
                                    modifier = Modifier
                                        .width(236.dp)
                                        .height(215.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item { ErrorStateView(message = coursesState.message, onRetry = onRefresh) }
                }

                is UiState.Success -> {
                    val courses = coursesState.data
                    if (courses.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.School,
                                title = "No published courses yet",
                                subtitle = "Once courses are published from the Admin Dashboard, they will appear here automatically.",
                                actionLabel = if (isActiveAdmin) "Open Admin Dashboard" else null,
                                onAction = if (isActiveAdmin) onOpenAdminDashboard else null
                            )
                        }
                    } else {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(courses, key = { it.id }) { course ->
                                    CourseCard(
                                        course = course,
                                        enrolled = course.id in enrolledIds,
                                        onClick = { onOpenCourse(course.id) },
                                        modifier = Modifier.width(248.dp),
                                        compactHorizontal = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerCarousel(
    banners: List<Banner>,
    onBannerClick: (Banner) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { banners.size })

    LaunchedEffect(banners.size) {
        if (banners.size > 1) {
            while (true) {
                delay(4200)
                val next = (pagerState.currentPage + 1) % banners.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(184.dp)
        ) { page ->
            val banner = banners[page]
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onBannerClick(banner) }
                    .testTag("banner_item_${banner.id}"),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    UrlImageBox(
                        url = banner.imageUrl,
                        contentDescription = banner.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, EduuInk.copy(alpha = 0.85f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StatusBadge(
                            text = if (banner.targetType == "COURSE") "FEATURED COURSE" else "EXPLORE LINK",
                            backgroundColor = EduuPrimary,
                            contentColor = Color.White
                        )
                        Text(
                            text = banner.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (banner.description.isNotBlank()) {
                            Text(
                                text = banner.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (banners.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { index ->
                    val selected = pagerState.currentPage == index
                    Surface(
                        color = if (selected) EduuPrimary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (selected) 22.dp else 7.dp)
                    ) {}
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 8.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
