package edu.education.eduapp.ui.folders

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import edu.education.eduapp.data.DownloadedPdfEntity
import edu.education.eduapp.data.PdfMaterial
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.VideoLesson
import edu.education.eduapp.ui.components.BreadcrumbRow
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.LoadingSkeletonList
import edu.education.eduapp.ui.components.UrlImageBox

@Composable
fun CourseContentScreen(
    course: Course,
    foldersState: UiState<List<CourseFolder>>,
    lessonsState: UiState<List<VideoLesson>>,
    materialsState: UiState<List<PdfMaterial>>,
    folderStack: List<CourseFolder>,
    downloadedPdfs: List<DownloadedPdfEntity>,
    downloadProgress: Map<String, Float>,
    onBack: () -> Unit,
    onOpenFolder: (CourseFolder) -> Unit,
    onJumpBreadcrumb: (Int) -> Unit,
    onPlayLesson: (VideoLesson, List<VideoLesson>) -> Unit,
    onOpenPdf: (PdfMaterial, DownloadedPdfEntity?) -> Unit,
    onDownloadPdf: (PdfMaterial) -> Unit
) {
    BackHandler {
        onBack()
    }

    val currentFolderId = folderStack.lastOrNull()?.id ?: ""
    val downloadedByKey = remember(downloadedPdfs) {
        downloadedPdfs.associateBy { it.materialKey }
    }

    val childFolders = remember(foldersState, currentFolderId) {
        if (foldersState is UiState.Success) {
            foldersState.data.filter { it.parentId == currentFolderId }
        } else emptyList()
    }
    val folderLessons = remember(lessonsState, currentFolderId) {
        if (lessonsState is UiState.Success) {
            lessonsState.data.filter { it.folderId == currentFolderId }
        } else emptyList()
    }
    val folderMaterials = remember(materialsState, currentFolderId) {
        if (materialsState is UiState.Success) {
            materialsState.data.filter { it.folderId == currentFolderId }
        } else emptyList()
    }

    val breadcrumbs = remember(course.title, folderStack) {
        buildList {
            add(course.title to { onJumpBreadcrumb(-1) })
            folderStack.forEachIndexed { index, folder ->
                add(folder.title to { onJumpBreadcrumb(index) })
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DarkHeaderBar(
            title = folderStack.lastOrNull()?.title ?: course.title,
            subtitle = if (folderStack.isEmpty()) "Course Content" else course.title,
            onBack = onBack
        )

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp
        ) {
            BreadcrumbRow(items = breadcrumbs)
        }

        val isLoading = foldersState is UiState.Loading ||
            lessonsState is UiState.Loading ||
            materialsState is UiState.Loading
        val errorMsg = listOf(foldersState, lessonsState, materialsState)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()?.message

        when {
            isLoading -> LoadingSkeletonList(4)
            errorMsg != null -> ErrorStateView(message = errorMsg)
            childFolders.isEmpty() && folderLessons.isEmpty() && folderMaterials.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Default.FolderOpen,
                    title = "This folder is empty",
                    subtitle = "No published subfolders, video classes, or PDF notes are inside this folder yet."
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (childFolders.isNotEmpty()) {
                        item { SectionLabel("Folders (${childFolders.size})") }
                        items(childFolders, key = { "f_${it.id}" }) { folder ->
                            FolderRowCard(
                                folder = folder,
                                subItemCount = (foldersState as? UiState.Success)?.data
                                    ?.count { it.parentId == folder.id } ?: 0,
                                onClick = { onOpenFolder(folder) }
                            )
                        }
                    }

                    if (folderLessons.isNotEmpty()) {
                        item { SectionLabel("Video Classes (${folderLessons.size})") }
                        items(folderLessons, key = { "l_${it.id}" }) { lesson ->
                            LessonRowCard(
                                lesson = lesson,
                                onClick = { onPlayLesson(lesson, folderLessons) }
                            )
                        }
                    }

                    if (folderMaterials.isNotEmpty()) {
                        item { SectionLabel("PDF Materials (${folderMaterials.size})") }
                        items(folderMaterials, key = { "m_${it.id}" }) { material ->
                            val key = "${material.courseId}::${material.id}"
                            val downloaded = downloadedByKey[key]
                            val progress = downloadProgress[key]
                            PdfMaterialRowCard(
                                material = material,
                                downloaded = downloaded,
                                progress = progress,
                                onOpen = { onOpenPdf(material, downloaded) },
                                onDownload = { onDownloadPdf(material) }
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun FolderRowCard(
    folder: CourseFolder,
    subItemCount: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("folder_row_${folder.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (folder.thumbnailUrl.isNotBlank()) {
                UrlImageBox(
                    url = folder.thumbnailUrl,
                    contentDescription = folder.title,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    placeholderIcon = Icons.Default.Folder
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EduuAmberSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = "Folder",
                        tint = EduuAmber,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (folder.description.isNotBlank()) {
                    Text(
                        text = folder.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (subItemCount > 0) {
                    Text(
                        text = "$subItemCount subfolders",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open folder",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LessonRowCard(
    lesson: VideoLesson,
    onClick: () -> Unit
) {
    // STRICTLY NO video download button anywhere!
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("lesson_row_${lesson.id}"),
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
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(60.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                UrlImageBox(
                    url = lesson.thumbnailUrl,
                    contentDescription = lesson.title,
                    modifier = Modifier.fillMaxSize(),
                    placeholderIcon = Icons.Default.PlayCircleFilled
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleFilled,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (lesson.description.isNotBlank()) {
                    Text(
                        text = lesson.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Watch Video Lesson",
                        style = MaterialTheme.typography.labelSmall,
                        color = EduuPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfMaterialRowCard(
    material: PdfMaterial,
    downloaded: DownloadedPdfEntity?,
    progress: Float?,
    onOpen: () -> Unit,
    onDownload: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_row_${material.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(EduuCrimsonSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "PDF Document",
                        tint = EduuCrimson,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = material.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (material.description.isNotBlank()) {
                        Text(
                            text = material.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (downloaded != null) {
                        Text(
                            text = "Saved on device",
                            style = MaterialTheme.typography.labelSmall,
                            color = EduuEmerald
                        )
                    }
                }
            }

            if (progress != null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = "Downloading... ${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = EduuPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpen,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pdf_open_${material.id}")
                ) {
                    Text("OPEN", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onDownload,
                    enabled = progress == null && downloaded == null,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (downloaded != null) EduuEmerald else EduuPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pdf_download_${material.id}")
                ) {
                    Icon(
                        imageVector = if (downloaded != null) Icons.Default.CheckCircle else Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (downloaded != null) "SAVED" else "DOWNLOAD",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
