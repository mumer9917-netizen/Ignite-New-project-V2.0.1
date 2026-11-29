package com.ignitescience.academy.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun SettingsScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    val context = LocalContext.current
    val strings = LocalStrings.current

    var academyName by remember(state.settings.academyName) { mutableStateOf(state.settings.academyName) }
    var contact by remember(state.settings.academyContact) { mutableStateOf(state.settings.academyContact) }
    var address by remember(state.settings.academyAddress) { mutableStateOf(state.settings.academyAddress) }
    var currency by remember(state.settings.currency) { mutableStateOf(state.settings.currency) }
    var defaultFee by remember(state.settings.defaultMonthlyFee) { mutableStateOf(state.settings.defaultMonthlyFee.toInt().toString()) }
    var timeoutMins by remember(state.settings.sessionTimeoutMinutes) { mutableStateOf(state.settings.sessionTimeoutMinutes.toString()) }
    var language by remember(state.settings.language) { mutableStateOf(state.settings.language) }
    var darkMode by remember(state.settings.isDarkMode) { mutableStateOf(state.settings.isDarkMode) }

    var showChangePin by remember { mutableStateOf(false) }

    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                viewModel.inspectBackupForConfirmation(text)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionCard("Academy Profile & Preferences") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = academyName, onValueChange = { academyName = it }, label = { Text("Academy Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = defaultFee, onValueChange = { defaultFee = it }, label = { Text("Default Fee") }, modifier = Modifier.weight(1f))
                    }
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
                        onClick = {
                            viewModel.updateSettings(academyName, contact, address, language, darkMode, currency, defaultFee, timeoutMins)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(strings.save) }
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
            SectionCard("Security & Multi-Role Architecture") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Active Role: Administrator (Full Access). Database schema is ready for Teacher and Accountant roles.", style = MaterialTheme.typography.bodyMedium)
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
                Text("Ignite Science Academy — Version 2.0.0", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text("Offline-first Room + DataStore architecture with Urdu RTL, PDF reporting, and JSON Backup/Restore.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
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
                Text("Backup Date: ${summary.exportedAt}\nStudents: ${summary.studentCount}\nAttendance: ${summary.attendanceCount}\nFee Records: ${summary.feeCount}\nExams: ${summary.examCount}\n\nRestoring will replace current local records. Continue?")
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
