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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayLesson
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EduuAmber
import com.example.ui.theme.EduuCrimson
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuInk
import com.example.ui.theme.EduuInkLight
import com.example.ui.theme.EduuPrimary
import edu.education.eduapp.data.AdminRecord
import edu.education.eduapp.data.AdminStats
import edu.education.eduapp.data.UiState
import edu.education.eduapp.ui.components.ErrorStateView
import edu.education.eduapp.ui.components.StatusBadge

enum class AdminModule {
    OVERVIEW, BANNERS, COURSES, STUDENTS, ADMINS, ANNOUNCEMENTS, SETTINGS
}

@Composable
fun AdminDashboardScreen(
    adminRecord: AdminRecord,
    statsState: UiState<AdminStats>,
    onRefreshStats: () -> Unit,
    onOpenModule: (AdminModule) -> Unit,
    onSwitchToStudent: () -> Unit
) {
    BackHandler(onBack = onSwitchToStudent)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Executive Dark Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EduuInk, EduuInkLight)))
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = "ADMIN • ${adminRecord.role.uppercase()}",
                        backgroundColor = EduuAmber.copy(alpha = 0.22f),
                        contentColor = Color(0xFFFCD34D),
                        icon = Icons.Default.AdminPanelSettings
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRefreshStats) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh stats", tint = Color.White)
                        }
                        TextButton(
                            onClick = onSwitchToStudent,
                            modifier = Modifier.testTag("admin_switch_student_button")
                        ) {
                            Text("Student View", color = Color(0xFF93C5FD), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Text(
                    text = "EDUU Control Center",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "Live Firestore analytics & content administration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Live Platform Statistics",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            item {
                when (statsState) {
                    UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is UiState.Error -> {
                        ErrorStateView(message = statsState.message, onRetry = onRefreshStats)
                    }

                    is UiState.Success -> {
                        val s = statsState.data
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatTile("Total Students", s.totalStudents, Icons.Default.People, EduuPrimary, Modifier.weight(1f))
                                StatTile("Total Courses", s.totalCourses, Icons.Default.School, EduuInk, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatTile("Enrollments", s.totalEnrollments, Icons.Default.HowToReg, EduuEmerald, Modifier.weight(1f))
                                StatTile("Total Lessons", s.totalLessons, Icons.Default.PlayLesson, Color(0xFF7C3AED), Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatTile("Active Users", s.activeUsers, Icons.Default.Group, EduuEmerald, Modifier.weight(1f))
                                StatTile("Banned Users", s.bannedUsers, Icons.Default.Block, EduuCrimson, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Management Modules",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            item {
                AdminModuleCard(
                    title = "Course & Content Management",
                    subtitle = "Create courses, unlimited nested folders, YouTube lessons & Google Drive PDFs.",
                    icon = Icons.Default.School,
                    accent = EduuPrimary,
                    tag = "admin_mod_courses",
                    onClick = { onOpenModule(AdminModule.COURSES) }
                )
            }
            item {
                AdminModuleCard(
                    title = "Banner Management",
                    subtitle = "Configure home carousel slides, target URLs or courses, order & status.",
                    icon = Icons.Default.ViewCarousel,
                    accent = Color(0xFF0284C7),
                    tag = "admin_mod_banners",
                    onClick = { onOpenModule(AdminModule.BANNERS) }
                )
            }
            item {
                AdminModuleCard(
                    title = "Student Management",
                    subtitle = "Search students, inspect enrollments, and ban or unban accounts.",
                    icon = Icons.Default.People,
                    accent = EduuEmerald,
                    tag = "admin_mod_students",
                    onClick = { onOpenModule(AdminModule.STUDENTS) }
                )
            }
            item {
                AdminModuleCard(
                    title = "Announcements & Notices",
                    subtitle = "Publish or draft in-app student announcements.",
                    icon = Icons.Default.Campaign,
                    accent = EduuAmber,
                    tag = "admin_mod_announcements",
                    onClick = { onOpenModule(AdminModule.ANNOUNCEMENTS) }
                )
            }
            if (adminRecord.isOwnerRole) {
                item {
                    AdminModuleCard(
                        title = "Admin Management (Owner Only)",
                        subtitle = "Add, edit, disable, or remove authorized admin accounts.",
                        icon = Icons.Default.AdminPanelSettings,
                        accent = EduuInk,
                        tag = "admin_mod_admins",
                        onClick = { onOpenModule(AdminModule.ADMINS) }
                    )
                }
            }
            item {
                AdminModuleCard(
                    title = "App Settings",
                    subtitle = "Edit app name, logo URL, greeting, contact info & about text.",
                    icon = Icons.Default.Settings,
                    accent = Color(0xFF475569),
                    tag = "admin_mod_settings",
                    onClick = { onOpenModule(AdminModule.SETTINGS) }
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: Long,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = color.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = "$value",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminModuleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
