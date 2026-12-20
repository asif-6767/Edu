package edu.education.eduapp.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuAmberSoft
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.UiState
import edu.education.eduapp.ui.components.ConfirmDeleteDialog
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.LoadingSkeletonList
import edu.education.eduapp.ui.components.StatusBadge
import edu.education.eduapp.ui.components.UrlImageBox

@Composable
fun AdminCoursesScreen(
    coursesState: UiState<List<Course>>,
    onSaveCourse: (
        id: String?, title: String, shortDesc: String, desc: String, category: String,
        thumbUrl: String, features: List<String>, sortOrder: Long, published: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onManageContent: (Course) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var editingCourse by remember { mutableStateOf<Course?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingCourse by remember { mutableStateOf<Course?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DarkHeaderBar(
                title = "Course Management",
                subtitle = "Create courses & organize content",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingCourse = null; showDialog = true },
                containerColor = EduuPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("admin_add_course_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create course")
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            when (coursesState) {
                UiState.Loading -> LoadingSkeletonList(3)
                is UiState.Error -> ErrorStateView(coursesState.message)
                is UiState.Success -> {
                    if (coursesState.data.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.School,
                            title = "No courses created yet",
                            subtitle = "Tap + to create your first course, then add nested folders, YouTube lessons, and PDFs."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(coursesState.data, key = { it.id }) { course ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            UrlImageBox(
                                                url = course.thumbnailUrl,
                                                contentDescription = course.title,
                                                modifier = Modifier
                                                    .size(66.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    course.title,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "${course.category} • ${course.folderCount} folders • ${course.lessonCount} lessons",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                StatusBadge(
                                                    text = if (course.published) "PUBLISHED" else "DRAFT",
                                                    backgroundColor = if (course.published) EduuEmerald.copy(alpha = 0.14f) else EduuAmberSoft,
                                                    contentColor = if (course.published) EduuEmerald else EduuAmber
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { onManageContent(course) },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Manage Content", maxLines = 1)
                                            }
                                            IconButton(onClick = { editingCourse = course; showDialog = true }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit course")
                                            }
                                            IconButton(onClick = { deletingCourse = course }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete course", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        CourseFormDialog(
            initial = editingCourse,
            onDismiss = { showDialog = false },
            onSave = { title, shortDesc, desc, category, thumb, features, order, published ->
                onSaveCourse(editingCourse?.id, title, shortDesc, desc, category, thumb, features, order, published) {
                    showDialog = false
                }
            }
        )
    }

    deletingCourse?.let { c ->
        ConfirmDeleteDialog(
            title = "Delete Course?",
            message = "This permanently deletes '${c.title}' along with ALL its folders, video lessons, and PDF records.",
            confirmText = "Delete All",
            onConfirm = { onDeleteCourse(c.id); deletingCourse = null },
            onDismiss = { deletingCourse = null }
        )
    }
}

@Composable
private fun CourseFormDialog(
    initial: Course?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, List<String>, Long, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var shortDesc by remember { mutableStateOf(initial?.shortDescription.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "SSC") }
    var thumbnailUrl by remember { mutableStateOf(initial?.thumbnailUrl.orEmpty()) }
    var featuresText by remember { mutableStateOf(initial?.features?.joinToString("\n").orEmpty()) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 0L).toString()) }
    var published by remember { mutableStateOf(initial?.published ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Course" else "Edit Course") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Course Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(category, { category = it }, label = { Text("Category (e.g., SSC, HSC) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(shortDesc, { shortDesc = it }, label = { Text("Short Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Full Description") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(thumbnailUrl, { thumbnailUrl = it }, label = { Text("Thumbnail Image URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(featuresText, { featuresText = it }, label = { Text("Features (one per line)") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Display Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Published for Students", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val features = featuresText.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(15)
                    onSave(title, shortDesc, description, category, thumbnailUrl, features, sortOrder.toLongOrNull() ?: 0L, published)
                },
                enabled = title.isNotBlank() && category.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
