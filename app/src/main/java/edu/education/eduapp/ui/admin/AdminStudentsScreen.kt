package edu.education.eduapp.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuCrimson
import com.example.ui.theme.EduuEmerald
import edu.education.eduapp.data.Enrollment
import edu.education.eduapp.data.UiState
import edu.education.eduapp.data.UserProfile
import edu.education.eduapp.ui.components.ConfirmDeleteDialog
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.InitialsAvatar
import edu.education.eduapp.ui.components.LoadingSkeletonList
import edu.education.eduapp.ui.components.StatusBadge

@Composable
fun AdminStudentsScreen(
    studentsState: UiState<List<UserProfile>>,
    onLoadEnrollments: (String, (List<Enrollment>) -> Unit) -> Unit,
    onSetBanned: (String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var query by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf<UserProfile?>(null) }
    var pendingBanToggle by remember { mutableStateOf<UserProfile?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DarkHeaderBar(
            title = "Student Management",
            subtitle = "Search, enrollments & ban controls",
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search by name, email, or UID...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )

        when (studentsState) {
            UiState.Loading -> LoadingSkeletonList(4)
            is UiState.Error -> ErrorStateView(studentsState.message)
            is UiState.Success -> {
                val filtered = studentsState.data.filter { s ->
                    query.isBlank() ||
                        s.name.contains(query, ignoreCase = true) ||
                        s.email.contains(query, ignoreCase = true) ||
                        s.userId.contains(query, ignoreCase = true)
                }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Default.People,
                        title = "No matching students",
                        subtitle = "Registered student accounts appear here automatically."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.userId.ifBlank { it.id } }) { student ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selectedStudent = student },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InitialsAvatar(student.name, student.photoUrl, 46.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            student.name.ifBlank { "Student" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            student.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        StatusBadge(
                                            text = if (student.banned) "BANNED" else "ACTIVE",
                                            backgroundColor = if (student.banned) EduuCrimson.copy(alpha = 0.14f) else EduuEmerald.copy(alpha = 0.14f),
                                            contentColor = if (student.banned) EduuCrimson else EduuEmerald
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { pendingBanToggle = student },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = if (student.banned) EduuEmerald else EduuCrimson
                                        )
                                    ) {
                                        Text(if (student.banned) "Unban" else "Ban")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedStudent?.let { st ->
        var enrollments by remember(st.userId) { mutableStateOf<List<Enrollment>?>(null) }
        LaunchedEffect(st.userId) {
            onLoadEnrollments(st.userId) { list -> enrollments = list }
        }
        AlertDialog(
            onDismissRequest = { selectedStudent = null },
            title = { Text(st.name.ifBlank { "Student Details" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Email: ${st.email}", style = MaterialTheme.typography.bodySmall)
                    Text("UID: ${st.userId}", style = MaterialTheme.typography.bodySmall)
                    if (st.phone.isNotBlank()) Text("Phone: ${st.phone}", style = MaterialTheme.typography.bodySmall)
                    if (st.bio.isNotBlank()) Text("Bio: ${st.bio}", style = MaterialTheme.typography.bodySmall)
                    Text("Status: ${if (st.banned) "Banned" else "Active"}", style = MaterialTheme.typography.labelMedium)
                    Text("Enrollments:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    val list = enrollments
                    if (list == null) {
                        CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                    } else if (list.isEmpty()) {
                        Text("No course enrollments yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        list.forEach { e ->
                            Text("• ${e.courseTitle}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedStudent = null }) { Text("Close") }
            }
        )
    }

    pendingBanToggle?.let { st ->
        val banning = !st.banned
        ConfirmDeleteDialog(
            title = if (banning) "Ban Student?" else "Unban Student?",
            message = if (banning) {
                "Banning '${st.name}' immediately blocks access to courses, folders, videos, and PDFs via Firestore Security Rules."
            } else {
                "Restore full course access for '${st.name}'?"
            },
            confirmText = if (banning) "Ban User" else "Unban",
            onConfirm = {
                onSetBanned(st.userId, banning)
                pendingBanToggle = null
            },
            onDismiss = { pendingBanToggle = null }
        )
    }
}
