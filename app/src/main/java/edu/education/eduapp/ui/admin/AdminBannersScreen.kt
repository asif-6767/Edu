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
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuInk
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.Banner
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
fun AdminBannersScreen(
    bannersState: UiState<List<Banner>>,
    courses: List<Course>,
    onSaveBanner: (
        id: String?, title: String, desc: String, imageUrl: String,
        targetType: String, targetValue: String, sortOrder: Long, active: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var editingBanner by remember { mutableStateOf<Banner?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingBanner by remember { mutableStateOf<Banner?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DarkHeaderBar(
                title = "Banner Management",
                subtitle = "Home carousel slides & targets",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingBanner = null; showDialog = true },
                containerColor = EduuPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add banner")
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            when (bannersState) {
                UiState.Loading -> LoadingSkeletonList(3)
                is UiState.Error -> ErrorStateView(bannersState.message)
                is UiState.Success -> {
                    if (bannersState.data.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.ViewCarousel,
                            title = "No banners configured",
                            subtitle = "Tap + to add a home carousel banner linking to a course or URL."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(bannersState.data, key = { it.id }) { banner ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UrlImageBox(
                                            url = banner.imageUrl,
                                            contentDescription = banner.title,
                                            modifier = Modifier
                                                .width(86.dp)
                                                .height(60.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                banner.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${banner.targetType} • Order ${banner.sortOrder}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            StatusBadge(
                                                text = if (banner.active) "ACTIVE" else "INACTIVE",
                                                backgroundColor = if (banner.active) EduuEmerald.copy(alpha = 0.14f) else Color(0xFFE2E8F0),
                                                contentColor = if (banner.active) EduuEmerald else EduuInk
                                            )
                                        }
                                        IconButton(onClick = { editingBanner = banner; showDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit banner")
                                        }
                                        IconButton(onClick = { deletingBanner = banner }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete banner", tint = MaterialTheme.colorScheme.error)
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
        BannerFormDialog(
            initial = editingBanner,
            courses = courses,
            onDismiss = { showDialog = false },
            onSave = { title, desc, img, type, target, order, active ->
                onSaveBanner(editingBanner?.id, title, desc, img, type, target, order, active) {
                    showDialog = false
                }
            }
        )
    }

    deletingBanner?.let { b ->
        ConfirmDeleteDialog(
            title = "Delete Banner?",
            message = "Remove '${b.title}' from the home carousel?",
            onConfirm = { onDeleteBanner(b.id); deletingBanner = null },
            onDismiss = { deletingBanner = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BannerFormDialog(
    initial: Banner?,
    courses: List<Course>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var targetType by remember { mutableStateOf(initial?.targetType ?: "COURSE") }
    var targetValue by remember { mutableStateOf(initial?.targetValue.orEmpty()) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 0L).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var courseMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Banner" else "Edit Banner") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text("Banner Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Image URL (https://...) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = targetType == "COURSE", onClick = { targetType = "COURSE"; targetValue = "" }, label = { Text("Course") })
                    FilterChip(selected = targetType == "URL", onClick = { targetType = "URL"; targetValue = "" }, label = { Text("External URL") })
                }
                if (targetType == "COURSE" && courses.isNotEmpty()) {
                    val selectedName = courses.firstOrNull { it.id == targetValue }?.title ?: "Select a course"
                    ExposedDropdownMenuBox(
                        expanded = courseMenuExpanded,
                        onExpandedChange = { courseMenuExpanded = !courseMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Course *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseMenuExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = courseMenuExpanded,
                            onDismissRequest = { courseMenuExpanded = false }
                        ) {
                            courses.forEach { course ->
                                DropdownMenuItem(
                                    text = { Text(course.title) },
                                    onClick = {
                                        targetValue = course.id
                                        courseMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = targetValue,
                        onValueChange = { targetValue = it },
                        label = { Text(if (targetType == "COURSE") "Course ID *" else "Destination URL *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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
                    Text("Active on Home", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description, imageUrl, targetType, targetValue, sortOrder.toLongOrNull() ?: 0L, active) },
                enabled = title.isNotBlank() && imageUrl.isNotBlank() && targetValue.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
