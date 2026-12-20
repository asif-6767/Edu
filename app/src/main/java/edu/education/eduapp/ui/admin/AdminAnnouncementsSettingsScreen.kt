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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuAmberSoft
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.Announcement
import edu.education.eduapp.data.AppSettings
import edu.education.eduapp.data.UiState
import edu.education.eduapp.ui.components.ConfirmDeleteDialog
import edu.education.eduapp.ui.components.DarkHeaderBar
import edu.education.eduapp.ui.components.EmptyStateView
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.LoadingSkeletonList
import edu.education.eduapp.ui.components.StatusBadge

@Composable
fun AdminAnnouncementsScreen(
    announcementsState: UiState<List<Announcement>>,
    onSave: (id: String?, title: String, body: String, category: String, published: Boolean, onDone: () -> Unit) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var editing by remember { mutableStateOf<Announcement?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Announcement?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DarkHeaderBar(
                title = "Announcements",
                subtitle = "Firestore in-app notices",
                onBack = onBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                containerColor = EduuPrimary,
                contentColor = Color.White
            ) { Icon(Icons.Default.Add, contentDescription = "Add announcement") }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            when (announcementsState) {
                UiState.Loading -> LoadingSkeletonList(3)
                is UiState.Error -> ErrorStateView(announcementsState.message)
                is UiState.Success -> {
                    if (announcementsState.data.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.Campaign,
                            title = "No announcements yet",
                            subtitle = "Tap + to publish an update for all students."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(announcementsState.data, key = { it.id }) { ann ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(ann.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            StatusBadge(
                                                text = if (ann.published) "PUBLISHED" else "DRAFT",
                                                backgroundColor = if (ann.published) EduuEmerald.copy(alpha = 0.14f) else EduuAmberSoft,
                                                contentColor = if (ann.published) EduuEmerald else EduuAmber
                                            )
                                        }
                                        IconButton(onClick = { editing = ann; showDialog = true }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit announcement")
                                        }
                                        IconButton(onClick = { deleting = ann }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete announcement", tint = MaterialTheme.colorScheme.error)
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
        var title by remember { mutableStateOf(editing?.title.orEmpty()) }
        var body by remember { mutableStateOf(editing?.body.orEmpty()) }
        var category by remember { mutableStateOf(editing?.category ?: "General") }
        var published by remember { mutableStateOf(editing?.published ?: true) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "New Announcement" else "Edit Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(body, { body = it }, label = { Text("Message *") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Published")
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSave(editing?.id, title, body, category, published) { showDialog = false } },
                    enabled = title.isNotBlank() && body.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    deleting?.let { ann ->
        ConfirmDeleteDialog(
            title = "Delete Announcement?",
            message = "Delete '${ann.title}' permanently?",
            onConfirm = { onDelete(ann.id); deleting = null },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
fun AdminSettingsScreen(
    initialSettings: AppSettings,
    onSave: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var appName by remember(initialSettings.appName) { mutableStateOf(initialSettings.appName) }
    var logoUrl by remember(initialSettings.logoUrl) { mutableStateOf(initialSettings.logoUrl) }
    var greeting by remember(initialSettings.homeGreeting) { mutableStateOf(initialSettings.homeGreeting) }
    var bannerNote by remember(initialSettings.homeBannerNote) { mutableStateOf(initialSettings.homeBannerNote) }
    var email by remember(initialSettings.contactEmail) { mutableStateOf(initialSettings.contactEmail) }
    var phone by remember(initialSettings.contactPhone) { mutableStateOf(initialSettings.contactPhone) }
    var supportUrl by remember(initialSettings.supportUrl) { mutableStateOf(initialSettings.supportUrl) }
    var aboutText by remember(initialSettings.aboutText) { mutableStateOf(initialSettings.aboutText) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        DarkHeaderBar(
            title = "App Settings",
            subtitle = "Dynamic branding & contact info",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(appName, { appName = it }, label = { Text("App Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(logoUrl, { logoUrl = it }, label = { Text("Logo URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(greeting, { greeting = it }, label = { Text("Home Greeting") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bannerNote, { bannerNote = it }, label = { Text("Home Sub-banner Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Contact Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Contact Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(supportUrl, { supportUrl = it }, label = { Text("Support Link URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(aboutText, { aboutText = it }, label = { Text("About EDUU Text") }, maxLines = 5, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(
                        AppSettings(
                            appName = appName,
                            logoUrl = logoUrl,
                            homeGreeting = greeting,
                            homeBannerNote = bannerNote,
                            contactEmail = email,
                            contactPhone = phone,
                            supportUrl = supportUrl,
                            aboutText = aboutText
                        )
                    )
                },
                enabled = appName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Save Settings")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
