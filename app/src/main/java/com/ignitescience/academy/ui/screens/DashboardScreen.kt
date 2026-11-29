package com.ignitescience.academy.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.ui.navigation.AcademyLogoAvatar
import com.ignitescience.academy.ui.navigation.AcademyRoute
import com.ignitescience.academy.ui.theme.AmberWarning
import com.ignitescience.academy.ui.theme.CrimsonDanger
import com.ignitescience.academy.ui.theme.EmeraldSuccess
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.ui.theme.parseComposeColor
import com.ignitescience.academy.viewmodel.AcademyUiState

@Composable
fun DashboardScreen(
    state: AcademyUiState,
    onNavigate: (String) -> Unit,
    onOpenStudent: (Long) -> Unit
) {
    val strings = LocalStrings.current
    val academy = state.activeAcademy
    val currency = academy.currency
    val primaryColor = parseComposeColor(academy.primaryColorHex, MaterialTheme.colorScheme.primary)
    val secondaryColor = parseComposeColor(academy.secondaryColorHex, MaterialTheme.colorScheme.secondary)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(primaryColor, secondaryColor)))
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AcademyLogoAvatar(
                            logoPath = academy.logoPath,
                            contentDescription = academy.name,
                            sizeDp = 52
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            academy.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${academy.address} • ${state.todayDate}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (academy.pdfHeaderNote.isNotBlank()) {
                            Text(
                                academy.pdfHeaderNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(strings.quickActions, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    QuickActionButton(strings.addStudent, Icons.Rounded.Add) {
                        onNavigate(AcademyRoute.Students.route)
                    }
                }
                item {
                    QuickActionButton(strings.markAttendance, Icons.Rounded.CheckCircle) {
                        onNavigate(AcademyRoute.Attendance.route)
                    }
                }
                item {
                    QuickActionButton(strings.collectFee, Icons.Rounded.Payments) {
                        onNavigate(AcademyRoute.Fees.route)
                    }
                }
                item {
                    QuickActionButton(strings.studyPlanner, Icons.Rounded.EventNote) {
                        onNavigate(AcademyRoute.StudyPlanner.route)
                    }
                }
                item {
                    QuickActionButton(strings.curriculumSubjects, Icons.Rounded.AutoStories) {
                        onNavigate(AcademyRoute.ClassSubjects.route)
                    }
                }
                item {
                    QuickActionButton(strings.addNotice, Icons.Rounded.Campaign) {
                        onNavigate(AcademyRoute.Notices.route)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardStatCard(
                        title = strings.totalStudents,
                        value = "${state.students.size}",
                        sub = "${strings.activeStudents}: ${state.activeStudents.size}",
                        accent = primaryColor,
                        icon = Icons.Rounded.Group,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = strings.presentToday,
                        value = "${state.presentTodayCount}",
                        sub = "${strings.absentToday}: ${state.absentTodayCount}",
                        accent = EmeraldSuccess,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DashboardStatCard(
                        title = strings.monthlyCollection,
                        value = "$currency ${state.monthlyCollectionAmount.toInt()}",
                        sub = state.currentMonth,
                        accent = secondaryColor,
                        icon = Icons.Rounded.Payments,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = strings.pendingFees,
                        value = "$currency ${state.pendingFeesTotal.toInt()}",
                        sub = state.currentMonth,
                        accent = if (state.pendingFeesTotal > 0) CrimsonDanger else EmeraldSuccess,
                        icon = Icons.Rounded.PendingActions,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            SectionCard(title = strings.upcomingStudyTasks) {
                val pendingTasks = state.studyPlans.filter { !it.isCompleted }.take(4)
                if (pendingTasks.isEmpty()) {
                    EmptyHint("No pending study plans (${state.completedStudyTasksCount} completed). Add plans from Study Planner.")
                } else {
                    pendingTasks.forEach { task ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(AcademyRoute.StudyPlanner.route) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EventNote, null, tint = primaryColor, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.title, fontWeight = FontWeight.Medium)
                                Text(
                                    "${task.className} • ${task.subjectName} • Due ${task.deadline}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(task.priority.name, style = MaterialTheme.typography.labelMedium, color = secondaryColor)
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = strings.recentAdmissions) {
                val recent = state.students.sortedByDescending { it.createdAt }.take(4)
                if (recent.isEmpty()) {
                    EmptyHint("No students admitted yet. Add your first student from the Students tab.")
                } else {
                    recent.forEach { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenStudent(s.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.fullName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${s.className} • Roll #${s.rollNumber} • ${s.admissionDate}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                s.studentCode,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = strings.upcomingTests) {
                val upcoming = state.exams.filter { it.isUpcoming || it.examDate >= state.todayDate }.take(4)
                if (upcoming.isEmpty()) {
                    EmptyHint("No upcoming tests scheduled.")
                } else {
                    upcoming.forEach { exam ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Quiz, null, tint = secondaryColor, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${exam.title} (${exam.examType.displayName})", fontWeight = FontWeight.Medium)
                                Text(
                                    "${exam.className} • ${exam.examDate}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = strings.topPerformers) {
                if (state.topPerformers.isEmpty()) {
                    EmptyHint("Top performers appear automatically after examination marks are recorded.")
                } else {
                    state.topPerformers.forEachIndexed { idx, top ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenStudent(top.student.id) }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = AmberWarning, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#${idx + 1}  ${top.student.fullName}", fontWeight = FontWeight.SemiBold)
                                Text(
                                    top.student.className,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${"%.1f".format(top.averagePct)}%",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = strings.latestNotices) {
                if (state.notices.isEmpty()) {
                    EmptyHint("No notices published yet.")
                } else {
                    state.notices.take(3).forEach { notice ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                "${notice.title}  •  ${notice.category.name}",
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                notice.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(label: String, icon: ImageVector, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, shape = RoundedCornerShape(14.dp)) {
        Icon(icon, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, maxLines = 1)
    }
}

@Composable
fun DashboardStatCard(
    title: String,
    value: String,
    sub: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
fun EmptyHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
