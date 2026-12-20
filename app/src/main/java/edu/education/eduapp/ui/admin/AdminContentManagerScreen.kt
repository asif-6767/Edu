package edu.education.eduapp.ui.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuAmberSoft
import com.example.ui.theme.EduuCrimson
import com.example.ui.theme.EduuCrimsonSoft
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.Course
import edu.education.eduapp.data.CourseFolder
import edu.education.eduapp.data.PdfMaterial
import edu.education.eduapp.data.VideoLesson
import edu.education.eduapp.ui.components.BreadcrumbRow
import edu.education.eduapp.ui.components.ConfirmDeleteDialog
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.StatusBadge
import edu.education.eduapp.utils.MediaUtils

@Composable
fun AdminContentManagerScreen(
    course: Course,
    allFolders: List<CourseFolder>,
    allLessons: List<VideoLesson>,
    allMaterials: List<PdfMaterial>,
    onSaveFolder: (
        folderId: String?, parentId: String, title: String, desc: String,
        thumbUrl: String, sortOrder: Long, published: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteFolderSubtree: (String) -> Unit,
    onSaveLesson: (
        lessonId: String?, folderId: String, title: String, youtubeUrl: String,
        thumbUrl: String, desc: String, sortOrder: Long, published: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onSaveMaterial: (
        materialId: String?, folderId: String, title: String, driveUrl: String,
        desc: String, sortOrder: Long, published: Boolean, onDone: () -> Unit
    ) -> Unit,
    onDeleteMaterial: (String) -> Unit,
    onBack: () -> Unit
) {
    var folderStack by remember { mutableStateOf<List<CourseFolder>>(emptyList()) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Folders, 1=Videos, 2=PDFs

    val currentFolderId = folderStack.lastOrNull()?.id ?: ""
    val childFolders = remember(allFolders, currentFolderId) {
        allFolders.filter { it.parentId == currentFolderId }.sortedBy { it.sortOrder }
    }
    val folderLessons = remember(allLessons, currentFolderId) {
        allLessons.filter { it.folderId == currentFolderId }.sortedBy { it.sortOrder }
    }
    val folderMaterials = remember(allMaterials, currentFolderId) {
        allMaterials.filter { it.folderId == currentFolderId }.sortedBy { it.sortOrder }
    }

    BackHandler {
        if (folderStack.isNotEmpty()) folderStack = folderStack.dropLast(1) else onBack()
    }

    var showFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<CourseFolder?>(null) }
    var deletingFolder by remember { mutableStateOf<CourseFolder?>(null) }

    var showLessonDialog by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<VideoLesson?>(null) }
    var deletingLesson by remember { mutableStateOf<VideoLesson?>(null) }

    var showMaterialDialog by remember { mutableStateOf(false) }
    var editingMaterial by remember { mutableStateOf<PdfMaterial?>(null) }
    var deletingMaterial by remember { mutableStateOf<PdfMaterial?>(null) }

    val breadcrumbs = remember(course.title, folderStack) {
        buildList {
            add("Root" to { folderStack = emptyList() })
            folderStack.forEachIndexed { idx, f ->
                add(f.title to { folderStack = folderStack.take(idx + 1) })
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                DarkHeaderBar(
                    title = folderStack.lastOrNull()?.title ?: course.title,
                    subtitle = "Content Manager • ${course.title}",
                    onBack = {
                        if (folderStack.isNotEmpty()) folderStack = folderStack.dropLast(1) else onBack()
                    }
                )
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
                    BreadcrumbRow(items = breadcrumbs)
                }
                PrimaryTabRow(selectedTabIndex = activeTab) {
                    Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Folders (${childFolders.size})") })
                    Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Videos (${folderLessons.size})") })
                    Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("PDFs (${folderMaterials.size})") })
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (activeTab) {
                        0 -> { editingFolder = null; showFolderDialog = true }
                        1 -> { editingLesson = null; showLessonDialog = true }
                        else -> { editingMaterial = null; showMaterialDialog = true }
                    }
                },
                containerColor = EduuPrimary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add item")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                0 -> {
                    if (childFolders.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Folder,
                                title = "No subfolders here",
                                subtitle = "Tap + to create a folder inside '${folderStack.lastOrNull()?.title ?: "Course Root"}'."
                            )
                        }
                    } else {
                        items(childFolders, key = { it.id }) { folder ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { folderStack = folderStack + folder },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(EduuAmberSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Folder, contentDescription = null, tint = EduuAmber)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Order ${folder.sortOrder} • Tap to open inside", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        StatusBadge(
                                            text = if (folder.published) "PUBLISHED" else "HIDDEN",
                                            backgroundColor = if (folder.published) EduuEmerald.copy(alpha = 0.14f) else EduuAmberSoft,
                                            contentColor = if (folder.published) EduuEmerald else EduuAmber
                                        )
                                    }
                                    IconButton(onClick = { editingFolder = folder; showFolderDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit folder")
                                    }
                                    IconButton(onClick = { deletingFolder = folder }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete folder", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (folderLessons.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.PlayCircle,
                                title = "No video lessons here",
                                subtitle = "Tap + to add a YouTube video lesson inside this folder."
                            )
                        }
                    } else {
                        items(folderLessons, key = { it.id }) { lesson ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = EduuPrimary, modifier = Modifier.size(34.dp))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(lesson.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("YT ID: ${lesson.youtubeVideoId} • Order ${lesson.sortOrder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingLesson = lesson; showLessonDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit lesson")
                                    }
                                    IconButton(onClick = { deletingLesson = lesson }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete lesson", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (folderMaterials.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.PictureAsPdf,
                                title = "No PDF materials here",
                                subtitle = "Tap + to attach a Google Drive PDF link inside this folder."
                            )
                        }
                    } else {
                        items(folderMaterials, key = { it.id }) { mat ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(EduuCrimsonSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = EduuCrimson)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mat.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Order ${mat.sortOrder}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingMaterial = mat; showMaterialDialog = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit PDF")
                                    }
                                    IconButton(onClick = { deletingMaterial = mat }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete PDF", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showFolderDialog) {
        FolderFormDialog(
            initial = editingFolder,
            defaultParentId = currentFolderId,
            allFolders = allFolders,
            onDismiss = { showFolderDialog = false },
            onSave = { parentId, title, desc, thumb, order, published ->
                onSaveFolder(editingFolder?.id, parentId, title, desc, thumb, order, published) {
                    showFolderDialog = false
                }
            }
        )
    }

    if (showLessonDialog) {
        LessonFormDialog(
            initial = editingLesson,
            defaultFolderId = currentFolderId,
            allFolders = allFolders,
            onDismiss = { showLessonDialog = false },
            onSave = { folderId, title, ytUrl, thumb, desc, order, published ->
                onSaveLesson(editingLesson?.id, folderId, title, ytUrl, thumb, desc, order, published) {
                    showLessonDialog = false
                }
            }
        )
    }

    if (showMaterialDialog) {
        MaterialFormDialog(
            initial = editingMaterial,
            defaultFolderId = currentFolderId,
            allFolders = allFolders,
            onDismiss = { showMaterialDialog = false },
            onSave = { folderId, title, url, desc, order, published ->
                onSaveMaterial(editingMaterial?.id, folderId, title, url, desc, order, published) {
                    showMaterialDialog = false
                }
            }
        )
    }

    deletingFolder?.let { f ->
        val descendantCount = remember(f.id, allFolders) {
            var count = 0
            val queue = ArrayDeque<String>()
            queue.add(f.id)
            val seen = mutableSetOf<String>()
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                if (seen.add(cur)) {
                    allFolders.filter { it.parentId == cur }.forEach {
                        count++
                        queue.add(it.id)
                    }
                }
            }
            count
        }
        ConfirmDeleteDialog(
            title = "Delete Folder Tree?",
            message = "Delete '${f.title}' and its $descendantCount nested subfolders, plus all video lessons and PDF records inside them? This cannot be undone.",
            confirmText = "Delete Tree",
            onConfirm = { onDeleteFolderSubtree(f.id); deletingFolder = null },
            onDismiss = { deletingFolder = null }
        )
    }

    deletingLesson?.let { l ->
        ConfirmDeleteDialog(
            title = "Delete Video Lesson?",
            message = "Remove '${l.title}' from this course?",
            onConfirm = { onDeleteLesson(l.id); deletingLesson = null },
            onDismiss = { deletingLesson = null }
        )
    }

    deletingMaterial?.let { m ->
        ConfirmDeleteDialog(
            title = "Delete PDF Material?",
            message = "Remove '${m.title}' from this course?",
            onConfirm = { onDeleteMaterial(m.id); deletingMaterial = null },
            onDismiss = { deletingMaterial = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderPickerDropdown(
    label: String,
    selectedFolderId: String,
    options: List<Pair<String, String>>, // id to display name
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedFolderId }?.second ?: "Course Root"
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = { onSelect(id); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun FolderFormDialog(
    initial: CourseFolder?,
    defaultParentId: String,
    allFolders: List<CourseFolder>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var thumb by remember { mutableStateOf(initial?.thumbnailUrl.orEmpty()) }
    var parentId by remember { mutableStateOf(initial?.parentId ?: defaultParentId) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 0L).toString()) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

    val excludedIds = remember(initial, allFolders) {
        if (initial == null) emptySet()
        else {
            val out = mutableSetOf(initial.id)
            val queue = ArrayDeque<String>()
            queue.add(initial.id)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                allFolders.filter { it.parentId == cur }.forEach {
                    if (out.add(it.id)) queue.add(it.id)
                }
            }
            out
        }
    }
    val parentOptions = remember(allFolders, excludedIds) {
        listOf("" to "Course Root") + allFolders.filter { it.id !in excludedIds }.map { it.id to it.title }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Folder" else "Edit / Move Folder") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Folder Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FolderPickerDropdown("Parent Folder", parentId, parentOptions) { parentId = it }
                OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(thumb, { thumb = it }, label = { Text("Thumbnail URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    sortOrder, { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Sort Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parentId, title, desc, thumb, sortOrder.toLongOrNull() ?: 0L, published) },
                enabled = title.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LessonFormDialog(
    initial: VideoLesson?,
    defaultFolderId: String,
    allFolders: List<CourseFolder>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var ytUrl by remember { mutableStateOf(initial?.youtubeUrl.orEmpty()) }
    var thumb by remember { mutableStateOf(initial?.thumbnailUrl.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var folderId by remember { mutableStateOf(initial?.folderId ?: defaultFolderId) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 0L).toString()) }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    val validId = MediaUtils.extractYouTubeVideoId(ytUrl)
    val folderOptions = remember(allFolders) {
        listOf("" to "Course Root") + allFolders.map { it.id to it.title }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Video Lesson" else "Edit Video Lesson") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Lesson Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    ytUrl, { ytUrl = it },
                    label = { Text("YouTube Video URL *") },
                    supportingText = {
                        if (ytUrl.isNotBlank()) {
                            Text(
                                if (validId != null) "Detected Video ID: $validId" else "Invalid YouTube URL",
                                color = if (validId != null) EduuEmerald else MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FolderPickerDropdown("Folder Location", folderId, folderOptions) { folderId = it }
                OutlinedTextField(thumb, { thumb = it }, label = { Text("Thumbnail URL (auto if blank)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    sortOrder, { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Sort Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(folderId, title, ytUrl, thumb, desc, sortOrder.toLongOrNull() ?: 0L, published) },
                enabled = title.isNotBlank() && validId != null
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MaterialFormDialog(
    initial: PdfMaterial?,
    defaultFolderId: String,
    allFolders: List<CourseFolder>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var driveUrl by remember { mutableStateOf(initial?.driveUrl.orEmpty()) }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var folderId by remember { mutableStateOf(initial?.folderId ?: defaultFolderId) }
    var sortOrder by remember { mutableStateOf((initial?.sortOrder ?: 0L).toString()) }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    val folderOptions = remember(allFolders) {
        listOf("" to "Course Root") + allFolders.map { it.id to it.title }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add PDF Material" else "Edit PDF Material") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("PDF Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(driveUrl, { driveUrl = it }, label = { Text("Google Drive PDF URL *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FolderPickerDropdown("Folder Location", folderId, folderOptions) { folderId = it }
                OutlinedTextField(desc, { desc = it }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    sortOrder, { sortOrder = it.filter(Char::isDigit) },
                    label = { Text("Sort Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published")
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(folderId, title, driveUrl, desc, sortOrder.toLongOrNull() ?: 0L, published) },
                enabled = title.isNotBlank() && MediaUtils.isValidWebUrl(driveUrl)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
