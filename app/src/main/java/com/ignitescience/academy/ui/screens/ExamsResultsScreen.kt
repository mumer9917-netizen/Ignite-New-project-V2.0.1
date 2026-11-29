package com.ignitescience.academy.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.ui.theme.BrandBlue
import com.ignitescience.academy.ui.theme.BrandPurple
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun ExamsResultsScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var selectedExamId by remember(state.exams) { mutableStateOf(state.exams.firstOrNull()?.id) }
    var showCreateExam by remember { mutableStateOf(false) }
    var deletingExam by remember { mutableStateOf<ExamEntity?>(null) }
    var showAddSubject by remember { mutableStateOf(false) }

    val selectedExam = state.exams.firstOrNull { it.id == selectedExamId } ?: state.exams.firstOrNull()
    val subjects = remember(state.subjects, selectedExam) {
        if (selectedExam == null) emptyList() else state.subjects.filter { it.examId == selectedExam.id }
    }
    val classStudents = remember(state.students, selectedExam) {
        if (selectedExam == null) emptyList() else state.students.filter { it.className == selectedExam.className }
    }

    val rankedResults = remember(selectedExam, subjects, classStudents, state.marks) {
        if (selectedExam == null) emptyList()
        else {
            val maxTotal = subjects.sumOf { it.totalMarks }
            classStudents.map { student ->
                val obt = subjects.sumOf { sub ->
                    state.marks.firstOrNull {
                        it.examId == selectedExam.id && it.subjectId == sub.id && it.studentId == student.id
                    }?.obtainedMarks ?: 0.0
                }
                val pct = if (maxTotal > 0) (obt / maxTotal) * 100.0 else 0.0
                Triple(student, obt, pct)
            }.sortedByDescending { it.second }
        }
    }

    Scaffold(
        floatingActionButton = {
            if (tab == 0) {
                FloatingActionButton(onClick = { showCreateExam = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create Exam")
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Exams & Marks") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Result Cards") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Analytics") })
            }

            if (state.exams.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyHint("No examinations created yet. Tap + to create an exam or monthly test.")
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.exams, key = { it.id }) { ex ->
                        FilterChip(
                            selected = selectedExam?.id == ex.id,
                            onClick = { selectedExamId = ex.id },
                            label = { Text("${ex.title} (${ex.className})") }
                        )
                    }
                }

                when (tab) {
                    0 -> if (selectedExam != null) {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { showAddSubject = true }) { Text("+ Subject") }
                                    OutlinedButton(onClick = { viewModel.exportExamReportPdf(selectedExam) }) {
                                        Icon(Icons.Rounded.PictureAsPdf, null)
                                        Text(" Class PDF")
                                    }
                                    IconButton(onClick = { deletingExam = selectedExam }) {
                                        Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            items(classStudents, key = { it.id }) { student ->
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("${student.fullName} (Roll #${student.rollNumber})", fontWeight = FontWeight.SemiBold)
                                        subjects.forEach { sub ->
                                            val currentMark = state.marks.firstOrNull {
                                                it.examId == selectedExam.id && it.subjectId == sub.id && it.studentId == student.id
                                            }?.obtainedMarks
                                            val formatted = currentMark?.let {
                                                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                            } ?: ""
                                            var markText by remember(student.id, sub.id) {
                                                mutableStateOf(formatted)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("${sub.subjectName} (/${sub.totalMarks.toInt()})", modifier = Modifier.weight(1f))
                                                OutlinedTextField(
                                                    value = markText,
                                                    onValueChange = { next ->
                                                        markText = next
                                                        viewModel.saveExamMark(selectedExam.id, sub.id, student.id, next, sub.totalMarks)
                                                    },
                                                    singleLine = true,
                                                    modifier = Modifier.width(96.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> if (selectedExam != null) {
                        val maxTotal = subjects.sumOf { it.totalMarks }
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(rankedResults.size) { idx ->
                                val (student, obt, pct) = rankedResults[idx]
                                val rank = idx + 1
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Pos #$rank  •  ${student.fullName}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "Obtained: ${obt.toInt()} / ${maxTotal.toInt()}  •  ${"%.1f".format(pct)}%  •  Grade ${AcademyViewModel.gradeFor(pct)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Button(onClick = { viewModel.exportResultCardPdf(selectedExam, student, rank) }, shape = RoundedCornerShape(12.dp)) {
                                            Icon(Icons.Rounded.PictureAsPdf, null)
                                            Text(" Card")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> if (selectedExam != null) {
                        val maxTotal = subjects.sumOf { it.totalMarks }
                        val percentages = rankedResults.map { it.third }
                        val highest = percentages.maxOrNull() ?: 0.0
                        val average = if (percentages.isEmpty()) 0.0 else percentages.average()

                        val subjectAvgs = subjects.map { sub ->
                            val subMarks = state.marks.filter { it.examId == selectedExam.id && it.subjectId == sub.id }
                            val avgPct = if (subMarks.isEmpty() || sub.totalMarks <= 0) 0.0
                            else (subMarks.map { it.obtainedMarks }.average() / sub.totalMarks) * 100.0
                            sub.subjectName to avgPct.toFloat()
                        }

                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text("Highest Score", style = MaterialTheme.typography.labelMedium)
                                            Text("${"%.1f".format(highest)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BrandBlue)
                                        }
                                    }
                                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text("Class Average", style = MaterialTheme.typography.labelMedium)
                                            Text("${"%.1f".format(average)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = BrandPurple)
                                        }
                                    }
                                }
                            }
                            item {
                                SectionCard("Subject-Wise Performance (%)") {
                                    if (subjectAvgs.isEmpty()) {
                                        EmptyHint("Add subjects to view subject-wise analytics.")
                                    } else {
                                        SubjectBarChart(subjectAvgs)
                                    }
                                }
                            }
                            item {
                                SectionCard("Class-Wise Exam Trend (Max ${maxTotal.toInt()} Marks)") {
                                    val examTrend = state.exams.filter { it.className == selectedExam.className }.map { ex ->
                                        val subs = state.subjects.filter { it.examId == ex.id }
                                        val tot = subs.sumOf { it.totalMarks }
                                        val exMarks = state.marks.filter { it.examId == ex.id }
                                        val avg = if (tot <= 0 || exMarks.isEmpty() || classStudents.isEmpty()) 0f
                                        else ((exMarks.sumOf { it.obtainedMarks } / classStudents.size) / tot * 100.0).toFloat()
                                        avg
                                    }
                                    if (examTrend.isEmpty()) EmptyHint("No exam history yet.")
                                    else PerformanceLineChart(examTrend)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateExam) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(state.todayDate) }
        var className by remember { mutableStateOf(state.students.firstOrNull()?.className ?: "9th Science") }
        var isUpcoming by remember { mutableStateOf(false) }
        var subjectsCsv by remember { mutableStateOf("Physics:100, Chemistry:100, Mathematics:100") }

        AlertDialog(
            onDismissRequest = { showCreateExam = false },
            title = { Text("Create Examination / Test") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title*") }, singleLine = true)
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class*") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Exam Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = subjectsCsv, onValueChange = { subjectsCsv = it }, label = { Text("Subjects (Name:Marks, ...)") })
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Mark as Upcoming Test")
                        Switch(checked = isUpcoming, onCheckedChange = { isUpcoming = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = subjectsCsv.split(",").mapNotNull { part ->
                        val pieces = part.split(":")
                        val sName = pieces.getOrNull(0)?.trim().orEmpty()
                        val marks = pieces.getOrNull(1)?.trim()?.toDoubleOrNull() ?: 100.0
                        if (sName.isNotBlank()) sName to marks else null
                    }
                    viewModel.createExam(title, date, className, isUpcoming, parsed)
                    showCreateExam = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateExam = false }) { Text("Cancel") } }
        )
    }

    if (showAddSubject && selectedExam != null) {
        var subName by remember { mutableStateOf("") }
        var maxMarks by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("Add Subject to ${selectedExam.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text("Subject Name") }, singleLine = true)
                    OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it }, label = { Text("Total Marks") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addSubjectToExam(selectedExam.id, subName, maxMarks)
                    showAddSubject = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddSubject = false }) { Text("Cancel") } }
        )
    }

    deletingExam?.let { ex ->
        AlertDialog(
            onDismissRequest = { deletingExam = null },
            title = { Text("Delete Examination") },
            text = { Text("Delete ${ex.title} and all recorded marks?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteExam(ex)
                    deletingExam = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingExam = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SubjectBarChart(items: List<Pair<String, Float>>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val barWidth = (size.width / items.size.coerceAtLeast(1)) * 0.55f
            val spacing = size.width / items.size.coerceAtLeast(1)
            items.forEachIndexed { idx, (_, pct) ->
                val h = size.height * (pct / 100f).coerceIn(0f, 1f)
                val left = idx * spacing + (spacing - barWidth) / 2f
                drawRect(
                    color = if (idx % 2 == 0) BrandBlue else BrandPurple,
                    topLeft = Offset(left, size.height - h),
                    size = Size(barWidth, h)
                )
            }
        }
        items.forEach { (name, pct) ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, style = MaterialTheme.typography.bodyMedium)
                Text("${"%.1f".format(pct)}%", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
