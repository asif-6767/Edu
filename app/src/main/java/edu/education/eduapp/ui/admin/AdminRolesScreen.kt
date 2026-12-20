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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuInk
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.UiState
import edu.education.eduapp.ui.components.ConfirmDeleteDialog
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.LoadingSkeletonList
import edu.education.eduapp.ui.components.StatusBadge

@Composable
fun AdminRolesScreen(
    isOwner: Boolean,
    adminsState: UiState<List<AdminRecord>>,
    onSaveAdmin: (uid: String, email: String, name: String, role: String, active: Boolean, isUpdate: Boolean, onDone: () -> Unit) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AdminRecord?>(null) }
    var deleting by remember { mutableStateOf<AdminRecord?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DarkHeaderBar(
                title = "Admin Management",
                subtitle = "Owner-only role access control",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (isOwner) {
                FloatingActionButton(
                    onClick = { editing = null; showDialog = true },
                    containerColor = EduuPrimary,
                    contentColor = Color.White
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add admin")
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (!isOwner) {
                EmptyStateView(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Owner Permission Required",
                    subtitle = "Only the verified Owner account can add, modify, disable, or remove Admin roles."
                )
            } else {
                when (adminsState) {
                    UiState.Loading -> LoadingSkeletonList(3)
                    is UiState.Error -> ErrorStateView(adminsState.message)
                    is UiState.Success -> {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(adminsState.data, key = { it.userId.ifBlank { it.id } }) { admin ->
                                val protectedOwner = admin.role == "owner"
                                Card(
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
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(admin.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            Text(admin.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusBadge(
                                                    text = admin.role.uppercase(),
                                                    backgroundColor = if (protectedOwner) EduuAmber.copy(alpha = 0.2f) else EduuPrimary.copy(alpha = 0.14f),
                                                    contentColor = if (protectedOwner) EduuInk else EduuPrimary
                                                )
                                                StatusBadge(
                                                    text = if (admin.active) "ACTIVE" else "DISABLED",
                                                    backgroundColor = if (admin.active) EduuEmerald.copy(alpha = 0.14f) else Color(0xFFE2E8F0),
                                                    contentColor = if (admin.active) EduuEmerald else EduuInk
                                                )
                                            }
                                        }
                                        if (!protectedOwner) {
                                            IconButton(onClick = { editing = admin; showDialog = true }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit admin")
                                            }
                                            IconButton(onClick = { deleting = admin }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove admin", tint = MaterialTheme.colorScheme.error)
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
        var targetUid by remember { mutableStateOf(editing?.userId.orEmpty()) }
        var name by remember { mutableStateOf(editing?.name.orEmpty()) }
        var email by remember { mutableStateOf(editing?.email.orEmpty()) }
        var role by remember { mutableStateOf(editing?.role?.takeIf { it != "owner" } ?: "admin") }
        var active by remember { mutableStateOf(editing?.active ?: true) }
        val isUpdate = editing != null

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (isUpdate) "Edit Admin" else "Add Admin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        targetUid, { targetUid = it },
                        enabled = !isUpdate,
                        label = { Text("Firebase Auth UID *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(email, { email = it }, label = { Text("Email *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = role == "admin", onClick = { role = "admin" }, label = { Text("Admin") })
                        FilterChip(selected = role == "editor", onClick = { role = "editor" }, label = { Text("Editor") })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active Access")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAdmin(targetUid, email, name, role, active, isUpdate) { showDialog = false }
                    },
                    enabled = targetUid.isNotBlank() && name.isNotBlank() && email.contains("@")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    deleting?.let { adm ->
        ConfirmDeleteDialog(
            title = "Remove Admin Access?",
            message = "Remove admin privileges for '${adm.name}'?",
            confirmText = "Remove",
            onConfirm = { onRemoveAdmin(adm.userId); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}
