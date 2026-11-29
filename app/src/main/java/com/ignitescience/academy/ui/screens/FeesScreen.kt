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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.entity.FeePaymentEntity
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.ui.theme.CrimsonDanger
import com.ignitescience.academy.ui.theme.EmeraldSuccess
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun FeesScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var month by remember { mutableStateOf(state.currentMonth) }
    var query by remember { mutableStateOf("") }
    var payingStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var deletingPayment by remember { mutableStateOf<FeePaymentEntity?>(null) }
    var whatsAppTarget by remember { mutableStateOf<Pair<StudentEntity, Double>?>(null) }

    val currency = state.activeAcademy.currency
    val students = remember(state.activeStudents, query) {
        val q = query.trim().lowercase()
        state.activeStudents.filter {
            q.isBlank() || it.fullName.lowercase().contains(q) || it.rollNumber.lowercase().contains(q)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Fee Collection") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Pending & Reminders") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("History") })
        }

        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = month,
                    onValueChange = { month = it },
                    label = { Text("Fee Month (YYYY-MM)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }

            when (tab) {
                0 -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(students, key = { it.id }) { s ->
                            val payment = state.fees.firstOrNull { it.studentId == s.id && it.feeMonth == month }
                            val paid = payment?.amountPaid ?: 0.0
                            val bal = (s.monthlyFee - paid).coerceAtLeast(0.0)
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.fullName, fontWeight = FontWeight.SemiBold)
                                        Text("${s.className} • Roll #${s.rollNumber}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "Paid: $currency ${paid.toInt()} / ${s.monthlyFee.toInt()}  •  Bal: $currency ${bal.toInt()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (bal > 0) CrimsonDanger else EmeraldSuccess
                                        )
                                    }
                                    if (payment != null) {
                                        IconButton(onClick = { viewModel.shareExistingReceiptPdf(s, payment) }) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Receipt PDF")
                                        }
                                    }
                                    Button(onClick = { payingStudent = s }, shape = RoundedCornerShape(12.dp)) {
                                        Text(if (bal > 0) "Pay" else "Add")
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val pendingList = students.mapNotNull { s ->
                        val paid = state.fees.firstOrNull { it.studentId == s.id && it.feeMonth == month }?.amountPaid ?: 0.0
                        val bal = (s.monthlyFee - paid).coerceAtLeast(0.0)
                        if (bal > 0) s to bal else null
                    }
                    if (pendingList.isEmpty()) {
                        EmptyHint("No pending fees for $month.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(pendingList, key = { it.first.id }) { (s, bal) ->
                                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.fullName, fontWeight = FontWeight.SemiBold)
                                            Text("${s.className} • Parent: ${s.parentContactNumber.ifBlank { s.contactNumber }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Pending: $currency ${bal.toInt()}", color = CrimsonDanger, fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(onClick = { whatsAppTarget = s to bal }) {
                                            Icon(Icons.Rounded.Send, null)
                                            Text(" Remind")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val history = state.fees.filter { f ->
                        val st = state.students.firstOrNull { it.id == f.studentId }
                        query.isBlank() || (st?.fullName?.lowercase()?.contains(query.lowercase()) == true)
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history, key = { it.id }) { f ->
                            val st = state.students.firstOrNull { it.id == f.studentId }
                            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${st?.fullName ?: "Student"} • #${f.receiptNumber}", fontWeight = FontWeight.SemiBold)
                                        Text("${f.feeMonth} • Paid $currency ${f.amountPaid.toInt()} • Date: ${f.paymentDate}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (st != null) {
                                        IconButton(onClick = { viewModel.shareExistingReceiptPdf(st, f) }) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Share Receipt")
                                        }
                                    }
                                    IconButton(onClick = { deletingPayment = f }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Fee Record", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    payingStudent?.let { s ->
        val existingPaid = state.fees.firstOrNull { it.studentId == s.id && it.feeMonth == month }?.amountPaid ?: 0.0
        val remaining = (s.monthlyFee - existingPaid).coerceAtLeast(0.0)
        var amountText by remember { mutableStateOf(remaining.toInt().coerceAtLeast(0).toString()) }
        var paymentDate by remember { mutableStateOf(state.todayDate) }
        var notes by remember { mutableStateOf("") }
        var generatePdf by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { payingStudent = null },
            title = { Text("Record Fee Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${s.fullName} (${s.className}) — Month: $month")
                    Text("Remaining Balance: $currency ${remaining.toInt()}", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it }, label = { Text("Payment Amount ($currency)") }, singleLine = true)
                    OutlinedTextField(value = paymentDate, onValueChange = { paymentDate = it }, label = { Text("Payment Date") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = generatePdf, onCheckedChange = { generatePdf = it })
                        Text("Generate & Share PDF Receipt")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.recordFeePayment(s, month, amountText, paymentDate, notes, generatePdf)
                    payingStudent = null
                }) { Text("Save Payment") }
            },
            dismissButton = {
                TextButton(onClick = { payingStudent = null }) { Text("Cancel") }
            }
        )
    }

    whatsAppTarget?.let { (student, pending) ->
        AlertDialog(
            onDismissRequest = { whatsAppTarget = null },
            title = { Text("Confirm WhatsApp Reminder") },
            text = {
                Text("Send fee reminder for ${student.fullName} ($currency ${pending.toInt()} pending for $month) via WhatsApp to ${student.parentContactNumber.ifBlank { student.contactNumber }}?")
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.launchWhatsAppReminder(student, month, pending)
                    whatsAppTarget = null
                }) { Text("Open WhatsApp") }
            },
            dismissButton = {
                TextButton(onClick = { whatsAppTarget = null }) { Text("Cancel") }
            }
        )
    }

    deletingPayment?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPayment = null },
            title = { Text("Delete Fee Payment") },
            text = { Text("Delete fee receipt #${target.receiptNumber} (${target.feeMonth})? This will recalculate pending balances.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.deleteFeePayment(target)
                    deletingPayment = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingPayment = null }) { Text("Cancel") }
            }
        )
    }
}
