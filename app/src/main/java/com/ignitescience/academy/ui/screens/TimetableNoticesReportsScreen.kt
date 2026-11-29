package com.ignitescience.academy.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PictureAsPdf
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.entity.NoticeCategory
import com.ignitescience.academy.data.entity.NoticeEntity
import com.ignitescience.academy.data.entity.TimetableEntryEntity
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun TimetableScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY")
    var selectedDay by remember { mutableStateOf("MONDAY") }
    var selectedClass by remember { mutableStateOf("All") }
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TimetableEntryEntity?>(null) }
    var deleting by remember { mutableStateOf<TimetableEntryEntity?>(null) }

    val classes = remember(state.students, state.timetable) {
        (listOf("All") + (state.students.map { it.className } + state.timetable.map { it.className }).distinct().sorted())
    }
    val entries = state.timetable.filter {
        it.dayOfWeek == selectedDay && (selectedClass == "All" || it.className == selectedClass)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editing = null
                showDialog = true
            }) { Icon(Icons.Rounded.Add, "Add Slot") }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(days) { d ->
                    FilterChip(selected = selectedDay == d, onClick = { selectedDay = d }, label = { Text(d.take(3)) })
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(classes) { c ->
                    FilterChip(selected = selectedClass == c, onClick = { selectedClass = c }, label = { Text(c) })
                }
            }
            if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyHint("No classes scheduled on $selectedDay.")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 84.dp)) {
                    items(entries, key = { it.id }) { e ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${e.subjectName}  •  ${e.className}", fontWeight = FontWeight.SemiBold)
                                    Text("${e.startTime} - ${e.endTime}  |  Teacher: ${e.teacherName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { editing = e; showDialog = true }) { Icon(Icons.Rounded.Edit, null) }
                                IconButton(onClick = { deleting = e }) { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var cls by remember { mutableStateOf(editing?.className ?: (if (selectedClass == "All") "9th Science" else selectedClass)) }
        var day by remember { mutableStateOf(editing?.dayOfWeek ?: selectedDay) }
        var sub by remember { mutableStateOf(editing?.subjectName ?: "") }
        var teacher by remember { mutableStateOf(editing?.teacherName ?: "") }
        var start by remember { mutableStateOf(editing?.startTime ?: "04:00 PM") }
        var end by remember { mutableStateOf(editing?.endTime ?: "04:45 PM") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "Add Timetable Slot" else "Edit Timetable Slot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cls, onValueChange = { cls = it }, label = { Text("Class") }, singleLine = true)
                    OutlinedTextField(value = day, onValueChange = { day = it.uppercase() }, label = { Text("Day (MONDAY..SATURDAY)") }, singleLine = true)
                    OutlinedTextField(value = sub, onValueChange = { sub = it }, label = { Text("Subject") }, singleLine = true)
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher Name") }, singleLine = true)
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start Time") }, singleLine = true)
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End Time") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveTimetableEntry(editing?.id ?: 0L, cls, day, sub, teacher, start, end)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete Timetable Slot") },
            text = { Text("Delete ${target.subjectName} (${target.className}) on ${target.dayOfWeek}?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteTimetableEntry(target)
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NoticesScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<NoticeEntity?>(null) }
    var deleting by remember { mutableStateOf<NoticeEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Rounded.Add, "Add Notice")
            }
        }
    ) { padding ->
        if (state.notices.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyHint("No announcements yet. Tap + to post a notice.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.notices, key = { it.id }) { n ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, fontWeight = FontWeight.Bold)
                                    Text(n.category.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { editing = n; showDialog = true }) { Icon(Icons.Rounded.Edit, null) }
                                IconButton(onClick = { deleting = n }) { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(n.body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf(editing?.title ?: "") }
        var body by remember { mutableStateOf(editing?.body ?: "") }
        var category by remember { mutableStateOf(editing?.category ?: NoticeCategory.GENERAL) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "Publish Notice" else "Edit Notice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(NoticeCategory.entries) { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.name) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Announcement Text") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveNotice(editing?.id ?: 0L, title, body, category)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete Notice") },
            text = { Text("Delete notice \"${target.title}\"?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteNotice(target)
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ReportsScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ReportCard("Student Directory PDF", "Complete list of admitted students with roll numbers & fee status") {
                viewModel.exportStudentListPdf()
            }
        }
        item {
            ReportCard("Today's Attendance Report", "Present, Absent, and Leave status for ${state.todayDate}") {
                viewModel.exportAttendancePdf(state.todayDate)
            }
        }
        item {
            ReportCard("Monthly Fee Collection Report", "All fee receipts collected in ${state.currentMonth}") {
                viewModel.exportCollectionReportPdf(state.currentMonth)
            }
        }
        item {
            ReportCard("Pending Fee Report", "Students with unpaid or partial balance for ${state.currentMonth}") {
                viewModel.exportPendingFeeReportPdf(state.currentMonth)
            }
        }
        item {
            ReportCard("Class Timetable PDF", "Weekly class schedule across all classes") {
                viewModel.exportTimetablePdf("All")
            }
        }
        state.exams.firstOrNull()?.let { latestExam ->
            item {
                ReportCard("Latest Exam Report (${latestExam.title})", "Ranked class performance & grades") {
                    viewModel.exportExamReportPdf(latestExam)
                }
            }
        }
    }
}

@Composable
private fun ReportCard(title: String, subtitle: String, onGenerate: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onGenerate, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Rounded.PictureAsPdf, null)
                Text(" PDF")
            }
        }
    }
}
