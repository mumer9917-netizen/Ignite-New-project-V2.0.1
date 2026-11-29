package com.ignitescience.academy.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Send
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
import com.ignitescience.academy.data.curriculum.PunjabCurriculum
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.data.entity.ExamType
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.ui.theme.CrimsonDanger
import com.ignitescience.academy.ui.theme.EmeraldSuccess
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun ExamsResultsScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var selectedExamId by remember(state.exams) { mutableStateOf(state.exams.firstOrNull()?.id) }
    var showCreateExam by remember { mutableStateOf(false) }
    var deletingExam by remember { mutableStateOf<ExamEntity?>(null) }
    var showAddSubject by remember { mutableStateOf(false) }
    var whatsAppShareTarget by remember { mutableStateOf<Triple<ExamEntity, StudentEntity, Int>?>(null) }

    val selectedExam = state.exams.firstOrNull { it.id == selectedExamId } ?: state.exams.firstOrNull()
    val subjects = remember(state.subjects, selectedExam) {
        if (selectedExam == null) emptyList() else state.subjects.filter { it.examId == selectedExam.id }
    }
    val classStudents = remember(state.students, selectedExam) {
        if (selectedExam == null) emptyList()
        else state.students.filter {
            it.className == selectedExam.className &&
                (selectedExam.section.isBlank() || it.section.equals(selectedExam.section, ignoreCase = true))
        }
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
                    EmptyHint("No examinations created yet. Tap + to create a monthly, weekly, daily, midterm, or final exam.")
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
                            label = { Text("${ex.title} • ${ex.className}") }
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
                                Text(
                                    "${selectedExam.examType.displayName} • ${selectedExam.className}${if (selectedExam.section.isNotBlank()) " (${selectedExam.section})" else ""} • ${selectedExam.examDate}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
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
                            if (classStudents.isEmpty()) {
                                item {
                                    EmptyHint("No students enrolled in ${selectedExam.className}${if (selectedExam.section.isNotBlank()) " section ${selectedExam.section}" else ""}.")
                                }
                            }
                            items(classStudents, key = { it.id }) { student ->
                                val existingRemark = state.remarks.firstOrNull {
                                    it.examId == selectedExam.id && it.studentId == student.id
                                }?.remarks ?: ""
                                var remarkText by remember(selectedExam.id, student.id, existingRemark) {
                                    mutableStateOf(existingRemark)
                                }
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
                                            var markText by remember(selectedExam.id, student.id, sub.id, formatted) {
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
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = remarkText,
                                                onValueChange = { remarkText = it },
                                                label = { Text("Teacher Remarks") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(onClick = {
                                                viewModel.saveExamRemark(selectedExam.id, student.id, remarkText)
                                            }) {
                                                Text("Save")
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
                                val passed = pct >= state.activeAcademy.passingPercentage
                                val grade = AcademyViewModel.gradeFor(pct, state.activeAcademy)
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Pos #$rank  •  ${student.fullName}", fontWeight = FontWeight.Bold)
                                                Text(
                                                    "Obtained: ${"%.1f".format(obt)} / ${maxTotal.toInt()}  •  ${"%.1f".format(pct)}%  •  Grade $grade",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    if (passed) "PASSED" else "FAILED",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (passed) EmeraldSuccess else CrimsonDanger
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { viewModel.exportResultCardPdf(selectedExam, student, rank) }, shape = RoundedCornerShape(12.dp)) {
                                                Icon(Icons.Rounded.PictureAsPdf, null)
                                                Text(" Result Card PDF")
                                            }
                                            OutlinedButton(
                                                onClick = { whatsAppShareTarget = Triple(selectedExam, student, rank) },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Rounded.Send, null)
                                                Text(" WhatsApp PDF")
                                            }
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
                        val lowest = percentages.minOrNull() ?: 0.0
                        val average = if (percentages.isEmpty()) 0.0 else percentages.average()
                        val passCount = percentages.count { it >= state.activeAcademy.passingPercentage }
                        val failCount = percentages.size - passCount

                        val classExamsOrdered = state.exams.filter { it.className == selectedExam.className }.sortedBy { it.examDate }
                        val prevExam = classExamsOrdered.lastOrNull { it.id != selectedExam.id && it.examDate <= selectedExam.examDate }
                        val prevAvg = prevExam?.let { pe ->
                            val pSubs = state.subjects.filter { it.examId == pe.id }
                            val pTot = pSubs.sumOf { it.totalMarks }
                            val pScores = classStudents.mapNotNull { st ->
                                val ms = state.marks.filter { it.examId == pe.id && it.studentId == st.id }
                                if (ms.isEmpty() || pTot <= 0) null
                                else (ms.sumOf { it.obtainedMarks } / pTot) * 100.0
                            }
                            if (pScores.isEmpty()) null else pScores.average()
                        }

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
                                            Text("Highest / Lowest", style = MaterialTheme.typography.labelMedium)
                                            Text("${"%.1f".format(highest)}% / ${"%.1f".format(lowest)}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(Modifier.padding(14.dp)) {
                                            Text("Class Average", style = MaterialTheme.typography.labelMedium)
                                            Text("${"%.1f".format(average)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                                        }
                                    }
                                }
                            }
                            item {
                                SectionCard("Class Summary & Comparison") {
                                    Text("Passed: $passCount  •  Failed: $failCount  (Passing threshold: ${state.activeAcademy.passingPercentage.toInt()}%)")
                                    if (prevExam != null && prevAvg != null) {
                                        val delta = average - prevAvg
                                        val sign = if (delta >= 0) "+" else ""
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Compared to ${prevExam.title} (${"%.1f".format(prevAvg)}%): $sign${"%.1f".format(delta)}%",
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (delta >= 0) EmeraldSuccess else CrimsonDanger
                                        )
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
                                    val examTrend = classExamsOrdered.map { ex ->
                                        val subs = state.subjects.filter { it.examId == ex.id }
                                        val tot = subs.sumOf { it.totalMarks }
                                        val exMarks = state.marks.filter { it.examId == ex.id }
                                        if (tot <= 0 || exMarks.isEmpty() || classStudents.isEmpty()) 0f
                                        else ((exMarks.sumOf { it.obtainedMarks } / classStudents.size) / tot * 100.0).toFloat()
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
        var examType by remember { mutableStateOf(ExamType.MONTHLY) }
        var date by remember { mutableStateOf(state.todayDate) }
        var className by remember { mutableStateOf(state.students.firstOrNull()?.className ?: "Class 9") }
        var section by remember { mutableStateOf("") }
        var studyGroup by remember { mutableStateOf("Science") }
        var isUpcoming by remember { mutableStateOf(false) }
        var subjectsCsv by remember { mutableStateOf("Physics:75, Chemistry:75, Mathematics:75") }

        AlertDialog(
            onDismissRequest = { showCreateExam = false },
            title = { Text("Create Examination / Test") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Test Type", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExamType.entries) { et ->
                            FilterChip(selected = examType == et, onClick = { examType = et }, label = { Text(et.displayName) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Exam Title*") }, singleLine = true)
                    Text("Class (Nursery - 12)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PunjabCurriculum.allClasses) { cls ->
                            FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                        }
                    }
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class*") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = studyGroup, onValueChange = { studyGroup = it }, label = { Text("Study Group") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Exam Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedButton(onClick = {
                        val templates = state.classSubjects.filter { it.className == className && it.studyGroup == studyGroup }
                        val list = if (templates.isNotEmpty()) {
                            templates.map { "${it.subjectName}:${it.maxMarks.toInt()}" }
                        } else {
                            PunjabCurriculum.defaultSubjectsFor(className, studyGroup).map { "${it.subjectName}:${it.maxMarks.toInt()}" }
                        }
                        subjectsCsv = list.joinToString(", ")
                    }) {
                        Text("Load Class Subjects ($className • $studyGroup)")
                    }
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
                    viewModel.createExam(title, examType, date, className, section, studyGroup, isUpcoming, parsed)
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

    whatsAppShareTarget?.let { (exam, student, rank) ->
        AlertDialog(
            onDismissRequest = { whatsAppShareTarget = null },
            title = { Text("Share Result Card via WhatsApp") },
            text = {
                Text(
                    "Generate official PDF Result Card for ${student.fullName} (Roll #${student.rollNumber}) and open WhatsApp share sheet?\n\nParent Contact: ${student.parentContactNumber.ifBlank { student.contactNumber.ifBlank { "Not specified (select chat in WhatsApp)" } }}"
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.shareResultCardViaWhatsApp(exam, student, rank)
                    whatsAppShareTarget = null
                }) { Text("Share PDF") }
            },
            dismissButton = {
                TextButton(onClick = { whatsAppShareTarget = null }) { Text("Cancel") }
            }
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
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            val barWidth = (size.width / items.size.coerceAtLeast(1)) * 0.55f
            val spacing = size.width / items.size.coerceAtLeast(1)
            items.forEachIndexed { idx, (_, pct) ->
                val h = size.height * (pct / 100f).coerceIn(0f, 1f)
                val left = idx * spacing + (spacing - barWidth) / 2f
                drawRect(
                    color = if (idx % 2 == 0) primary else secondary,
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
