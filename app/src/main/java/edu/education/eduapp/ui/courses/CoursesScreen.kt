package edu.education.eduapp.ui.courses

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.UiState
import edu.education.eduapp.ui.components.CourseCard
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.LoadingSkeletonList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoursesScreen(
    coursesState: UiState<List<Course>>,
    enrollmentsState: UiState<List<Enrollment>>,
    onOpenCourse: (String) -> Unit,
    onRefresh: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val enrolledIds = remember(enrollmentsState) {
        if (enrollmentsState is UiState.Success) enrollmentsState.data.map { it.courseId }.toSet()
        else emptySet()
    }

    val categories = remember(coursesState) {
        if (coursesState is UiState.Success) {
            listOf("All") + coursesState.data.map { it.category.ifBlank { "General" } }.distinct().sorted()
        } else listOf("All")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DarkHeaderBar(
            title = "Courses",
            subtitle = "All courses are free for students"
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search courses or subjects...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("courses_search_input")
        )

        if (categories.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                onRefresh()
                scope.launch {
                    delay(500)
                    refreshing = false
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            when (coursesState) {
                UiState.Loading -> LoadingSkeletonList(4)
                is UiState.Error -> ErrorStateView(message = coursesState.message, onRetry = onRefresh)
                is UiState.Success -> {
                    val filtered = coursesState.data.filter { course ->
                        val catMatch = selectedCategory == "All" || course.category.equals(selectedCategory, ignoreCase = true)
                        val queryMatch = searchQuery.isBlank() ||
                            course.title.contains(searchQuery, ignoreCase = true) ||
                            course.shortDescription.contains(searchQuery, ignoreCase = true) ||
                            course.category.contains(searchQuery, ignoreCase = true)
                        catMatch && queryMatch
                    }
                    if (filtered.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.School,
                            title = "No courses found",
                            subtitle = "Try a different keyword or category filter."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.id }) { course ->
                                CourseCard(
                                    course = course,
                                    enrolled = course.id in enrolledIds,
                                    onClick = { onOpenCourse(course.id) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
