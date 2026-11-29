package com.ignitescience.academy.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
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
import com.ignitescience.academy.data.curriculum.PunjabCurriculum
import com.ignitescience.academy.data.entity.ClassSubjectTemplateEntity
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun ClassSubjectsScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    val strings = LocalStrings.current
    var selectedClass by remember { mutableStateOf("Class 9") }
    val suggestedGroups = remember(selectedClass) { PunjabCurriculum.suggestedGroupsForClass(selectedClass) }
    var selectedGroup by remember(selectedClass) { mutableStateOf(suggestedGroups.first()) }
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ClassSubjectTemplateEntity?>(null) }
    var deleting by remember { mutableStateOf<ClassSubjectTemplateEntity?>(null) }

    val subjects = remember(state.classSubjects, selectedClass, selectedGroup) {
        state.classSubjects.filter { it.className == selectedClass && it.studyGroup == selectedGroup }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showForm = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Subject")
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
            Text("Class (Nursery to Class 12)", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PunjabCurriculum.allClasses) { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = { selectedClass = cls },
                        label = { Text(cls) }
                    )
                }
            }

            Text("Study Group", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PunjabCurriculum.studyGroups) { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                        label = { Text(grp) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${subjects.size} Subjects Configured", fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { viewModel.loadPunjabPresetForClass(selectedClass, selectedGroup) }) {
                    Icon(Icons.Rounded.Refresh, null)
                    Text(" Load Punjab Board Preset")
                }
            }

            if (subjects.isEmpty()) {
                EmptyHint("No subjects configured for $selectedClass ($selectedGroup). Tap + to add or load the Punjab Board preset.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(subjects, key = { it.id }) { sub ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sub.subjectName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Max Marks: ${sub.maxMarks.toInt()}  •  ${if (sub.isCompulsory) "Compulsory" else "Optional"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editing = sub; showForm = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { deleting = sub }) {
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
        var subjectName by remember { mutableStateOf(editing?.subjectName ?: "") }
        var maxMarks by remember { mutableStateOf((editing?.maxMarks ?: 100.0).toInt().toString()) }
        var isCompulsory by remember { mutableStateOf(editing?.isCompulsory ?: true) }

        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "Add Subject ($selectedClass)" else "Edit Subject") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("$selectedClass • $selectedGroup", color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = subjectName, onValueChange = { subjectName = it }, label = { Text("Subject Name*") }, singleLine = true)
                    OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it }, label = { Text("Total / Max Marks*") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Compulsory Subject")
                        Switch(checked = isCompulsory, onCheckedChange = { isCompulsory = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveClassSubjectTemplate(
                        id = editing?.id ?: 0L,
                        className = selectedClass,
                        studyGroup = selectedGroup,
                        subjectName = subjectName,
                        maxMarksText = maxMarks,
                        isCompulsory = isCompulsory
                    )
                    showForm = false
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showForm = false }) { Text(strings.cancel) }
            }
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(strings.confirmDelete) },
            text = { Text("Remove ${target.subjectName} from $selectedClass ($selectedGroup)?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteClassSubjectTemplate(target)
                    deleting = null
                }) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text(strings.cancel) }
            }
        )
    }
}
