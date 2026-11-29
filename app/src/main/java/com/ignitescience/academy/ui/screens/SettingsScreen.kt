package com.ignitescience.academy.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.entity.AcademyProfileEntity
import com.ignitescience.academy.ui.navigation.AcademyLogoAvatar
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val active = state.activeAcademy

    var academyName by remember(active.id, active.name) { mutableStateOf(active.name) }
    var contact by remember(active.id, active.contactNumber) { mutableStateOf(active.contactNumber) }
    var whatsapp by remember(active.id, active.whatsappNumber) { mutableStateOf(active.whatsappNumber) }
    var address by remember(active.id, active.address) { mutableStateOf(active.address) }
    var pdfNote by remember(active.id, active.pdfHeaderNote) { mutableStateOf(active.pdfHeaderNote) }
    var primaryHex by remember(active.id, active.primaryColorHex) { mutableStateOf(active.primaryColorHex) }
    var secondaryHex by remember(active.id, active.secondaryColorHex) { mutableStateOf(active.secondaryColorHex) }
    var logoPath by remember(active.id, active.logoPath) { mutableStateOf(active.logoPath) }
    var profileImagePath by remember(active.id, active.profileImagePath) { mutableStateOf(active.profileImagePath) }
    var currency by remember(active.id, active.currency) { mutableStateOf(active.currency) }
    var defaultFee by remember(active.id, active.defaultMonthlyFee) { mutableStateOf(active.defaultMonthlyFee.toInt().toString()) }
    var passingPct by remember(active.id, active.passingPercentage) { mutableStateOf(active.passingPercentage.toInt().toString()) }
    var gradeAPlus by remember(active.id, active.gradeAPlusThreshold) { mutableStateOf(active.gradeAPlusThreshold.toInt().toString()) }
    var gradeA by remember(active.id, active.gradeAThreshold) { mutableStateOf(active.gradeAThreshold.toInt().toString()) }
    var gradeB by remember(active.id, active.gradeBThreshold) { mutableStateOf(active.gradeBThreshold.toInt().toString()) }
    var gradeC by remember(active.id, active.gradeCThreshold) { mutableStateOf(active.gradeCThreshold.toInt().toString()) }
    var gradeD by remember(active.id, active.gradeDThreshold) { mutableStateOf(active.gradeDThreshold.toInt().toString()) }

    var timeoutMins by remember(state.settings.sessionTimeoutMinutes) { mutableStateOf(state.settings.sessionTimeoutMinutes.toString()) }
    var language by remember(state.settings.language) { mutableStateOf(state.settings.language) }
    var darkMode by remember(state.settings.isDarkMode) { mutableStateOf(state.settings.isDarkMode) }

    var showChangePin by remember { mutableStateOf(false) }
    var showNewAcademy by remember { mutableStateOf(false) }
    var deletingAcademy by remember { mutableStateOf<AcademyProfileEntity?>(null) }

    fun copyPickedImage(uri: Uri, prefix: String): String? = runCatching {
        val dir = File(context.filesDir, "branding").apply { mkdirs() }
        val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        }
        dest.absolutePath
    }.getOrNull()

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) logoPath = copyPickedImage(uri, "logo")
    }
    val profilePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) profileImagePath = copyPickedImage(uri, "profile")
    }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                viewModel.inspectBackupForConfirmation(text)
            }
        }
    }

    val colorPresets = listOf(
        "Royal Blue / Purple" to ("#1D4ED8" to "#6D28D9"),
        "Emerald / Teal" to ("#047857" to "#0F766E"),
        "Indigo / Rose" to ("#4338CA" to "#BE123C"),
        "Amber / Slate" to ("#B45309" to "#1E293B")
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionCard(strings.academyProfiles) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Switch between independent offline academy profiles. Each academy has isolated students, attendance, fees, exams, and branding.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.academyProfiles, key = { it.id }) { prof ->
                            FilterChip(
                                selected = prof.id == active.id,
                                onClick = { viewModel.switchAcademy(prof.id) },
                                label = { Text(prof.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showNewAcademy = true }) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(4.dp))
                            Text("New Academy Profile")
                        }
                        if (state.academyProfiles.size > 1) {
                            IconButton(onClick = { deletingAcademy = active }) {
                                Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(strings.brandingSettings) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AcademyLogoAvatar(logoPath = logoPath, contentDescription = academyName, sizeDp = 52)
                        OutlinedButton(onClick = { logoPicker.launch("image/*") }) {
                            Icon(Icons.Rounded.PhotoCamera, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Academy Logo")
                        }
                        OutlinedButton(onClick = { profilePicker.launch("image/*") }) {
                            Icon(Icons.Rounded.PhotoCamera, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Profile Photo")
                        }
                    }
                    OutlinedTextField(value = academyName, onValueChange = { academyName = it }, label = { Text("Academy Name*") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Phone Contact") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp Number") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Campus Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pdfNote, onValueChange = { pdfNote = it }, label = { Text("PDF Motto / Header Note") }, modifier = Modifier.fillMaxWidth())

                    Text("Theme Palette Presets", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(colorPresets) { (label, pair) ->
                            FilterChip(
                                selected = primaryHex.equals(pair.first, true) && secondaryHex.equals(pair.second, true),
                                onClick = { primaryHex = pair.first; secondaryHex = pair.second },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = primaryHex, onValueChange = { primaryHex = it }, label = { Text("Primary Hex") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = secondaryHex, onValueChange = { secondaryHex = it }, label = { Text("Secondary Hex") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = defaultFee, onValueChange = { defaultFee = it }, label = { Text("Default Fee") }, modifier = Modifier.weight(1f))
                    }

                    Text("Configurable Grading & Passing Rules (%)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = passingPct, onValueChange = { passingPct = it }, label = { Text("Pass %") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gradeAPlus, onValueChange = { gradeAPlus = it }, label = { Text("A+ >=") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gradeA, onValueChange = { gradeA = it }, label = { Text("A >=") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = gradeB, onValueChange = { gradeB = it }, label = { Text("B >=") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gradeC, onValueChange = { gradeC = it }, label = { Text("C >=") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = gradeD, onValueChange = { gradeD = it }, label = { Text("D >=") }, modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = {
                            viewModel.saveAcademyProfile(
                                active.copy(
                                    name = academyName.trim(),
                                    logoPath = logoPath,
                                    profileImagePath = profileImagePath,
                                    address = address.trim(),
                                    contactNumber = contact.trim(),
                                    whatsappNumber = whatsapp.trim(),
                                    pdfHeaderNote = pdfNote.trim(),
                                    primaryColorHex = primaryHex.trim(),
                                    secondaryColorHex = secondaryHex.trim(),
                                    currency = currency.trim().ifBlank { "PKR" },
                                    defaultMonthlyFee = defaultFee.toDoubleOrNull() ?: 3500.0,
                                    passingPercentage = passingPct.toDoubleOrNull() ?: 33.0,
                                    gradeAPlusThreshold = gradeAPlus.toDoubleOrNull() ?: 90.0,
                                    gradeAThreshold = gradeA.toDoubleOrNull() ?: 80.0,
                                    gradeBThreshold = gradeB.toDoubleOrNull() ?: 70.0,
                                    gradeCThreshold = gradeC.toDoubleOrNull() ?: 60.0,
                                    gradeDThreshold = gradeD.toDoubleOrNull() ?: 50.0
                                ),
                                switchToNew = false
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save Branding & Grading Settings") }
                }
            }
        }

        item {
            SectionCard("App Preferences (Language, Theme, Timeout)") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = timeoutMins, onValueChange = { timeoutMins = it }, label = { Text("Auto-Lock Timeout (Minutes)") }, modifier = Modifier.fillMaxWidth())

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.language)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = language == "en", onClick = { language = "en" }, label = { Text("English") })
                            FilterChip(selected = language == "ur", onClick = { language = "ur" }, label = { Text("اردو (RTL)") })
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.darkMode)
                        Switch(checked = darkMode, onCheckedChange = { darkMode = it })
                    }

                    Button(
                        onClick = { viewModel.updatePreferences(language, darkMode, timeoutMins) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Save Preferences") }
                }
            }
        }

        item {
            SectionCard(strings.backupRestore) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Last Backup: ${state.settings.lastBackupDate.ifBlank { "Never backed up" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.exportAndShareBackup() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(strings.exportBackup) }
                    OutlinedButton(
                        onClick = { restorePicker.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(strings.importBackup) }
                }
            }
        }

        item {
            SectionCard("Security & Access") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Active Role: Administrator (Offline Encrypted PIN).", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = { showChangePin = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(strings.changePin)
                    }
                    OutlinedButton(onClick = { viewModel.logout() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(strings.logout)
                    }
                }
            }
        }

        item {
            SectionCard("About Application") {
                Text("Ignite Academy Management System — Version 3.0.0", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Commercial-ready offline multi-academy suite featuring dynamic branding, Study Planner, Nursery–Class 12 Punjab Curriculum, Exam Analytics, Result Card PDFs with WhatsApp sharing, Urdu RTL, and JSON Backup/Restore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showNewAcademy) {
        var newName by remember { mutableStateOf("") }
        var newAddress by remember { mutableStateOf("") }
        var newPhone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewAcademy = false },
            title = { Text("Create New Academy Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Academy Name*") }, singleLine = true)
                    OutlinedTextField(value = newAddress, onValueChange = { newAddress = it }, label = { Text("Campus Address") }, singleLine = true)
                    OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("Contact / WhatsApp") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveAcademyProfile(
                        AcademyProfileEntity(
                            name = newName.trim(),
                            address = newAddress.trim().ifBlank { "Campus Branch" },
                            contactNumber = newPhone.trim(),
                            whatsappNumber = newPhone.trim()
                        ),
                        switchToNew = true
                    )
                    showNewAcademy = false
                }) { Text("Create & Switch") }
            },
            dismissButton = { TextButton(onClick = { showNewAcademy = false }) { Text(strings.cancel) } }
        )
    }

    deletingAcademy?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingAcademy = null },
            title = { Text("Delete Academy Profile") },
            text = { Text("Remove academy profile \"${target.name}\"?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteAcademyProfile(target)
                    deletingAcademy = null
                }) { Text(strings.delete) }
            },
            dismissButton = { TextButton(onClick = { deletingAcademy = null }) { Text(strings.cancel) } }
        )
    }

    if (showChangePin) {
        var current by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePin = false },
            title = { Text(strings.changePin) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = current, onValueChange = { current = it }, label = { Text("Current PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = next, onValueChange = { next = it }, label = { Text("New PIN (min 4 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm New PIN") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.changeAdminPin(current, next, confirm)
                    showChangePin = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showChangePin = false }) { Text(strings.cancel) } }
        )
    }

    state.pendingRestoreSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelRestore() },
            title = { Text("Confirm Database Restore") },
            text = {
                Text("Backup Date: ${summary.exportedAt}\nAcademies: ${summary.academyCount}\nStudents: ${summary.studentCount}\nAttendance: ${summary.attendanceCount}\nFee Records: ${summary.feeCount}\nExams: ${summary.examCount}\nStudy Plans: ${summary.studyPlanCount}\n\nRestoring will replace current local records. Continue?")
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmRestore() }) { Text("Restore Data") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelRestore() }) { Text(strings.cancel) }
            }
        )
    }
}
