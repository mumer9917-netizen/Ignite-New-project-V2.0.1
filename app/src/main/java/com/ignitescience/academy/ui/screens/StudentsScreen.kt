package com.ignitescience.academy.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.curriculum.PunjabCurriculum
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel
import java.io.File
import java.io.FileOutputStream

@Composable
fun StudentsScreen(
    state: AcademyUiState,
    viewModel: AcademyViewModel,
    onOpenProfile: (Long) -> Unit
) {
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf("All") }
    var sortBy by remember { mutableStateOf("Name") }
    var showForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var deletingStudent by remember { mutableStateOf<StudentEntity?>(null) }

    val classes = remember(state.students) {
        listOf("All") + state.students.map { it.className }.distinct().sorted()
    }

    val filtered = remember(state.students, query, selectedClass, sortBy) {
        state.students
            .filter { s ->
                val q = query.trim().lowercase()
                val matchesQuery = q.isBlank() ||
                    s.fullName.lowercase().contains(q) ||
                    s.fatherName.lowercase().contains(q) ||
                    s.rollNumber.lowercase().contains(q) ||
                    s.studentCode.lowercase().contains(q)
                val matchesClass = selectedClass == "All" || s.className == selectedClass
                matchesQuery && matchesClass
            }
            .let { list ->
                when (sortBy) {
                    "Roll" -> list.sortedBy { it.rollNumber }
                    "Recent" -> list.sortedByDescending { it.admissionDate }
                    else -> list.sortedBy { it.fullName.lowercase() }
                }
            }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingStudent = null
                    showForm = true
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = strings.addStudent)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(classes) { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = { selectedClass = cls },
                        label = { Text(cls) }
                    )
                }
                items(listOf("Name", "Roll", "Recent")) { mode ->
                    FilterChip(
                        selected = sortBy == mode,
                        onClick = { sortBy = mode },
                        label = { Text("Sort: $mode") }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyHint("No matching students found. Tap + to admit a student.")
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(filtered, key = { it.id }) { student ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProfile(student.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StudentAvatar(photoPath = student.photoPath, sizeDp = 48)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(student.fullName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "S/D of ${student.fatherName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "${student.className}${if (student.section.isNotBlank()) " (${student.section})" else ""} • ${student.studyGroup} • Roll #${student.rollNumber} • ${if (student.isActive) "Active" else "Inactive"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = {
                                    editingStudent = student
                                    showForm = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { deletingStudent = student }) {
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
        StudentFormDialog(
            initial = editingStudent,
            defaultFee = state.activeAcademy.defaultMonthlyFee,
            defaultDate = state.todayDate,
            onDismiss = { showForm = false },
            onSave = { name, father, cls, section, studyGroup, roll, phone, parentPhone, admDate, fee, address, notes, photo, active ->
                viewModel.saveStudent(
                    existingId = editingStudent?.id ?: 0L,
                    fullName = name,
                    fatherName = father,
                    className = cls,
                    section = section,
                    studyGroup = studyGroup,
                    rollNumber = roll,
                    contact = phone,
                    parentContact = parentPhone,
                    admissionDate = admDate,
                    monthlyFeeText = fee,
                    address = address,
                    notes = notes,
                    photoPath = photo,
                    isActive = active
                )
                showForm = false
            }
        )
    }

    deletingStudent?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingStudent = null },
            title = { Text(strings.confirmDelete) },
            text = { Text("Delete ${target.fullName} (${target.studentCode}) and all linked attendance, fee, and exam records?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteStudent(target)
                    deletingStudent = null
                }) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingStudent = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun StudentAvatar(photoPath: String?, sizeDp: Int) {
    val bmp = remember(photoPath) {
        if (!photoPath.isNullOrBlank() && File(photoPath).exists()) {
            BitmapFactory.decodeFile(photoPath)
        } else null
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "Student Photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(sizeDp.dp).clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun StudentFormDialog(
    initial: StudentEntity?,
    defaultFee: Double,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (
        String, String, String, String, String, String, String, String, String, String, String, String, String?, Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
    var fatherName by remember { mutableStateOf(initial?.fatherName ?: "") }
    var className by remember { mutableStateOf(initial?.className ?: "Class 9") }
    var section by remember { mutableStateOf(initial?.section ?: "") }
    var studyGroup by remember { mutableStateOf(initial?.studyGroup ?: "Science") }
    var rollNumber by remember { mutableStateOf(initial?.rollNumber ?: "") }
    var contact by remember { mutableStateOf(initial?.contactNumber ?: "") }
    var parentContact by remember { mutableStateOf(initial?.parentContactNumber ?: "") }
    var admissionDate by remember { mutableStateOf(initial?.admissionDate ?: defaultDate) }
    var monthlyFee by remember { mutableStateOf((initial?.monthlyFee ?: defaultFee).toInt().toString()) }
    var address by remember { mutableStateOf(initial?.address ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var photoPath by remember { mutableStateOf(initial?.photoPath) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dir = File(context.filesDir, "photos").apply { mkdirs() }
                val dest = File(dir, "student_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                photoPath = dest.absolutePath
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Student" else "Edit Student") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudentAvatar(photoPath = photoPath, sizeDp = 48)
                    OutlinedButton(onClick = { picker.launch("image/*") }) {
                        Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Select Photo")
                    }
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Student Name*") }, singleLine = true)
                OutlinedTextField(value = fatherName, onValueChange = { fatherName = it }, label = { Text("Father Name*") }, singleLine = true)
                Text("Quick Select Class (Nursery - 12)", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PunjabCurriculum.allClasses) { cls ->
                        FilterChip(selected = className == cls, onClick = { className = cls }, label = { Text(cls) })
                    }
                }
                OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class*") }, singleLine = true)
                OutlinedTextField(value = section, onValueChange = { section = it }, label = { Text("Section (e.g. A / B)") }, singleLine = true)
                Text("Study Group", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PunjabCurriculum.studyGroups) { grp ->
                        FilterChip(selected = studyGroup == grp, onClick = { studyGroup = grp }, label = { Text(grp) })
                    }
                }
                OutlinedTextField(value = rollNumber, onValueChange = { rollNumber = it }, label = { Text("Roll Number*") }, singleLine = true)
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Student Contact") }, singleLine = true)
                OutlinedTextField(value = parentContact, onValueChange = { parentContact = it }, label = { Text("Parent WhatsApp / Phone") }, singleLine = true)
                OutlinedTextField(value = admissionDate, onValueChange = { admissionDate = it }, label = { Text("Admission Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = monthlyFee, onValueChange = { monthlyFee = it }, label = { Text("Monthly Fee") }, singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Additional Notes") })
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Active Student")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(fullName, fatherName, className, section, studyGroup, rollNumber, contact, parentContact, admissionDate, monthlyFee, address, notes, photoPath, isActive)
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
