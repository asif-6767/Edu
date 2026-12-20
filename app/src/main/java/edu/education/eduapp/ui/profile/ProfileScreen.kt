package edu.education.eduapp.ui.profile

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuCrimson
import com.example.ui.theme.EduuCrimsonSoft
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuEmeraldSoft
import com.example.ui.theme.EduuInk
import com.example.ui.theme.EduuInkLight
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.AppSettings
import edu.education.eduapp.data.DownloadedPdfEntity
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.UserProfile
import edu.education.eduapp.ui.components.ConfirmDeleteDialog
import edu.education.eduapp.ui.components.InitialsAvatar
import edu.education.eduapp.ui.components.StatusBadge
import edu.education.eduapp.ui.components.UrlImageBox
import edu.education.eduapp.utils.MediaUtils

@Composable
fun ProfileScreen(
    uid: String,
    profile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    fallbackPhotoUrl: String,
    adminRecord: AdminRecord?,
    settings: AppSettings,
    enrollmentsState: UiState<List<Enrollment>>,
    downloadedPdfs: List<DownloadedPdfEntity>,
    onUpdateProfile: (name: String, phone: String, bio: String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenDownloadedPdf: (DownloadedPdfEntity) -> Unit,
    onDeleteDownloadedPdf: (DownloadedPdfEntity) -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSendPasswordReset: (email: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onLogout: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val displayName = profile?.name?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Student" }
    val displayEmail = profile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail
    val displayPhoto = profile?.photoUrl?.ifBlank { fallbackPhotoUrl } ?: fallbackPhotoUrl

    var showEditDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pdfToDelete by remember { mutableStateOf<DownloadedPdfEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Dark Profile Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(EduuInk, EduuInkLight)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InitialsAvatar(name = displayName, photoUrl = displayPhoto, size = 64.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displayEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(
                                    text = if (profile?.banned == true) "BANNED" else "ACTIVE",
                                    backgroundColor = if (profile?.banned == true) EduuCrimson else EduuEmerald,
                                    contentColor = Color.White
                                )
                                if (adminRecord?.isActiveAdmin == true) {
                                    StatusBadge(
                                        text = adminRecord.role.uppercase(),
                                        backgroundColor = EduuAmber,
                                        contentColor = EduuInk
                                    )
                                }
                            }
                        }
                    }

                    // Copyable Auth UID (vital for first-owner Firestore bootstrap!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable {
                                clipboard.setText(AnnotatedString(uid))
                                onShowMessage("Account UID copied to clipboard.")
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Firebase UID",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                            Text(
                                text = uid,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy UID",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Switch to Admin Dashboard button if verified Admin
        if (adminRecord?.isActiveAdmin == true) {
            item {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onOpenAdminDashboard,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EduuInk),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp)
                        .testTag("profile_admin_dashboard_button")
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = Color(0xFFFCD34D))
                    Spacer(Modifier.width(10.dp))
                    Text("OPEN ADMIN DASHBOARD (${adminRecord.role.uppercase()})")
                }
            }
        }

        // My Courses
        item {
            SectionTitle("My Courses")
        }
        when (enrollmentsState) {
            UiState.Loading -> item {
                Text(
                    "Loading courses...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            is UiState.Error -> item {
                Text(
                    enrollmentsState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            is UiState.Success -> {
                if (enrollmentsState.data.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "You haven't enrolled in any courses yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(enrollmentsState.data, key = { "en_${it.courseId}" }) { en ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenCourse(en.courseId) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UrlImageBox(
                                    url = en.courseThumbnailUrl,
                                    contentDescription = en.courseTitle,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    placeholderIcon = Icons.Default.School
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = en.courseTitle,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = en.lastLessonTitle.ifBlank { "Tap to start learning" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EduuEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open course",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Downloaded PDFs (Strictly PDFs ONLY — no video downloads!)
        item {
            SectionTitle("Downloaded PDFs (${downloadedPdfs.size})")
        }
        if (downloadedPdfs.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "No PDFs downloaded yet. Use the DOWNLOAD button on any PDF material inside your enrolled courses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(downloadedPdfs, key = { it.materialKey }) { pdf ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenDownloadedPdf(pdf) },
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
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(EduuCrimsonSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF", tint = EduuCrimson)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pdf.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${pdf.courseTitle} • ${MediaUtils.formatFileSize(pdf.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { pdfToDelete = pdf }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete downloaded PDF",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Account & Settings Menu
        item {
            SectionTitle("Account")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    ProfileMenuRow(Icons.Default.Edit, "Edit Profile", "Update your display name, phone, and bio") {
                        showEditDialog = true
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ProfileMenuRow(Icons.Default.LockReset, "Reset Password", "Send a password reset link to your email") {
                        showPasswordDialog = true
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ProfileMenuRow(Icons.Default.Campaign, "Announcements", "View published notices & updates", onOpenAnnouncements)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    ProfileMenuRow(Icons.Default.Info, "About & Support", settings.appName.ifBlank { "EDUU" }) {
                        showAboutDialog = true
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(52.dp)
                    .testTag("profile_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Logout", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = displayName,
            initialPhone = profile?.phone.orEmpty(),
            initialBio = profile?.bio.orEmpty(),
            onDismiss = { showEditDialog = false },
            onSave = { n, p, b ->
                onUpdateProfile(n, p, b)
                showEditDialog = false
            }
        )
    }

    if (showPasswordDialog) {
        var sending by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!sending) showPasswordDialog = false },
            title = { Text("Reset Password") },
            text = {
                Text(
                    if (displayEmail.isNotBlank()) {
                        "Send a password reset email to $displayEmail? You can choose a new password from the link in your inbox."
                    } else {
                        "No email address is associated with this account."
                    }
                )
            },
            confirmButton = {
                Button(
                    enabled = !sending && displayEmail.isNotBlank(),
                    onClick = {
                        sending = true
                        onSendPasswordReset(displayEmail) { result ->
                            sending = false
                            showPasswordDialog = false
                            result.onSuccess {
                                onShowMessage("Password reset email sent to $displayEmail.")
                            }.onFailure { err ->
                                onShowMessage(err.message ?: "Could not send password reset email.")
                            }
                        }
                    }
                ) {
                    Text(if (sending) "Sending..." else "Send Reset Link")
                }
            },
            dismissButton = {
                TextButton(enabled = !sending, onClick = { showPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About ${settings.appName.ifBlank { "EDUU" }}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(settings.aboutText.ifBlank { "EDUU native Android education platform." })
                    if (settings.contactEmail.isNotBlank()) {
                        Text("Email: ${settings.contactEmail}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (settings.contactPhone.isNotBlank()) {
                        Text("Phone: ${settings.contactPhone}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (settings.supportUrl.isNotBlank()) {
                        Text("Support: ${settings.supportUrl}", style = MaterialTheme.typography.bodySmall, color = EduuPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    pdfToDelete?.let { pdf ->
        ConfirmDeleteDialog(
            title = "Remove downloaded PDF?",
            message = "This will delete '${pdf.title}' from your device storage. You can re-download it anytime from the course.",
            confirmText = "Remove",
            onConfirm = {
                onDeleteDownloadedPdf(pdf)
                pdfToDelete = null
            },
            onDismiss = { pdfToDelete = null }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = EduuPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialPhone: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, bio: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, bio) },
                enabled = name.trim().isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
