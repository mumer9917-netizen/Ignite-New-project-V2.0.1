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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.curriculum.PunjabCurriculum
import com.ignitescience.academy.data.entity.StudyPlanEntity
import com.ignitescience.academy.data.entity.StudyPlanPeriod
import com.ignitescience.academy.data.entity.TaskPriority
import com.ignitescience.academy.ui.theme.AmberWarning
import com.ignitescience.academy.ui.theme.CrimsonDanger
import com.ignitescience.academy.ui.theme.EmeraldSuccess
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun StudyPlannerScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    val strings = LocalStrings.current
    var selectedPeriod by remember { mutableStateOf<StudyPlanPeriod?>(null) }
    var selectedStatus by remember { mutableStateOf("ALL") } // ALL, PENDING, COMPLETED
    var selectedClass by remember { mutableStateOf("All") }
    var showForm by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<StudyPlanEntity?>(null) }
    var deletingPlan by remember { mutableStateOf<StudyPlanEntity?>(null) }

    val availableClasses = remember(state.students, state.studyPlans) {
        (listOf("All") + (PunjabCurriculum.allClasses + state.students.map { it.className } + state.studyPlans.map { it.className }).distinct())
    }

    val filtered = remember(state.studyPlans, selectedPeriod, selectedStatus, selectedClass) {
        state.studyPlans.filter { p ->
            (selectedPeriod == null || p.period == selectedPeriod) &&
                (selectedClass == "All" || p.className == selectedClass) &&
                when (selectedStatus) {
                    "PENDING" -> !p.isCompleted
                    "COMPLETED" -> p.isCompleted
                    else -> true
                }
        }
    }

    val total = state.studyPlans.size
    val completed = state.completedStudyTasksCount
    val remaining = state.pendingStudyTasksCount
    val progress = if (total == 0) 0f else completed.toFloat() / total.toFloat()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editingPlan = null; showForm = true }) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addStudyPlan)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Study Progress", fontWeight = FontWeight.SemiBold)
                        Text("$completed / $total Completed ($remaining Remaining)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = selectedPeriod == null, onClick = { selectedPeriod = null }, label = { Text("All Plans") })
                }
                items(StudyPlanPeriod.entries) { per ->
                    FilterChip(
                        selected = selectedPeriod == per,
                        onClick = { selectedPeriod = per },
                        label = { Text(per.name.replace("_", " ")) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL" to "All", "PENDING" to "Remaining ($remaining)", "COMPLETED" to "Done ($completed)")) { (key, label) ->
                    FilterChip(selected = selectedStatus == key, onClick = { selectedStatus = key }, label = { Text(label) })
                }
                items(availableClasses.take(8)) { cls ->
                    FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyHint("No study tasks found. Tap + to create daily, weekly, monthly, or exam prep schedules.")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { plan ->
                        val studentName = plan.studentId?.let { sid -> state.students.firstOrNull { it.id == sid }?.fullName }
                        val priorityColor = when (plan.priority) {
                            TaskPriority.HIGH -> CrimsonDanger
                            TaskPriority.MEDIUM -> AmberWarning
                            TaskPriority.LOW -> EmeraldSuccess
                        }
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = plan.isCompleted,
                                    onCheckedChange = { viewModel.toggleStudyPlanCompleted(plan) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = plan.title,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (plan.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${plan.className} • ${plan.subjectName}${if (plan.chapter.isNotBlank()) " (${plan.chapter})" else ""}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (plan.description.isNotBlank()) {
                                        Text(plan.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = "${plan.period.name.replace("_", " ")} • Due ${plan.deadline} • ${plan.priority.name}${if (studentName != null) " • $studentName" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = priorityColor
                                    )
                                }
                                IconButton(onClick = { editingPlan = plan; showForm = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { deletingPlan = plan }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        var period by remember { mutableStateOf(editingPlan?.period ?: StudyPlanPeriod.DAILY) }
        var className by remember { mutableStateOf(editingPlan?.className ?: state.students.firstOrNull()?.className ?: "Class 9") }
        var selectedStudentId by remember { mutableStateOf(editingPlan?.studentId) }
        var subjectName by remember { mutableStateOf(editingPlan?.subjectName ?: "") }
        var chapter by remember { mutableStateOf(editingPlan?.chapter ?: "") }
        var title by remember { mutableStateOf(editingPlan?.title ?: "") }
        var description by remember { mutableStateOf(editingPlan?.description ?: "") }
        var deadline by remember { mutableStateOf(editingPlan?.deadline ?: state.todayDate) }
        var priority by remember { mutableStateOf(editingPlan?.priority ?: TaskPriority.MEDIUM) }

        val classStudents = state.students.filter { it.className == className }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editingPlan == null) "Create Study Plan" else "Edit Study Plan") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Plan Type", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(StudyPlanPeriod.entries) { p ->
                            FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.name.replace("_", " ")) })
                        }
                    }
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class (e.g. Class 9)*") }, singleLine = true)
                    if (classStudents.isNotEmpty()) {
                        Text("Assign to Student (Optional)", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(selected = selectedStudentId == null, onClick = { selectedStudentId = null }, label = { Text("Entire Class") })
                            }
                            items(classStudents, key = { it.id }) { st ->
                                FilterChip(selected = selectedStudentId == st.id, onClick = { selectedStudentId = st.id }, label = { Text(st.fullName) })
                            }
                        }
                    }
                    OutlinedTextField(value = subjectName, onValueChange = { subjectName = it }, label = { Text("Subject*") }, singleLine = true)
                    OutlinedTextField(value = chapter, onValueChange = { chapter = it }, label = { Text("Chapter / Unit") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Study Task Title*") }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description / Topics") })
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Deadline (YYYY-MM-DD)") }, singleLine = true)
                    Text("Priority", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskPriority.entries.forEach { pr ->
                            FilterChip(selected = priority == pr, onClick = { priority = pr }, label = { Text(pr.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveStudyPlan(
                        id = editingPlan?.id ?: 0L,
                        period = period,
                        className = className,
                        studentId = selectedStudentId,
                        subjectName = subjectName,
                        chapter = chapter,
                        title = title,
                        description = description,
                        deadline = deadline,
                        priority = priority,
                        isCompleted = editingPlan?.isCompleted ?: false
                    )
                    showForm = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(strings.cancel) }
            }
        )
    }

    deletingPlan?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPlan = null },
            title = { Text(strings.confirmDelete) },
            text = { Text("Delete study task \"${target.title}\"?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteStudyPlan(target)
                    deletingPlan = null
                }) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlan = null }) { Text(strings.cancel) }
            }
        )
    }
}
