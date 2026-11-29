package com.ignitescience.academy.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.entity.AttendanceStatus
import com.ignitescience.academy.ui.theme.CrimsonDanger
import com.ignitescience.academy.ui.theme.EmeraldSuccess
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun StudentProfileScreen(
    studentId: Long,
    state: AcademyUiState,
    viewModel: AcademyViewModel,
    onBack: () -> Unit
) {
    val student = state.students.firstOrNull { it.id == studentId }
    if (student == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("Student record not found.")
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back") }
        }
        return
    }

    val attendance = state.attendance.filter { it.studentId == student.id }.sortedByDescending { it.date }
    val presentCount = attendance.count { it.status == AttendanceStatus.PRESENT }
    val attendancePct = if (attendance.isEmpty()) 0.0 else (presentCount * 100.0 / attendance.size)
    val fees = state.fees.filter { it.studentId == student.id }.sortedByDescending { it.feeMonth }
    val performance = state.computeStudentPerformance(student.id)

    val examHistory = state.exams.mapNotNull { exam ->
        val subs = state.subjects.filter { it.examId == exam.id }
        val marks = state.marks.filter { it.examId == exam.id && it.studentId == student.id }
        if (subs.isEmpty() || marks.isEmpty()) null
        else {
            val tot = subs.sumOf { it.totalMarks }
            val obt = subs.sumOf { s -> marks.firstOrNull { it.subjectId == s.id }?.obtainedMarks ?: 0.0 }
            val pct = if (tot > 0) (obt / tot) * 100.0 else 0.0
            Triple(exam.title, obt to tot, pct)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Student Performance & Profile", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(onClick = { viewModel.exportStudentProfilePdf(student) }, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Rounded.PictureAsPdf, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Report PDF")
                }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    StudentAvatar(photoPath = student.photoPath, sizeDp = 64)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(student.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Father: ${student.fatherName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${student.className}${if (student.section.isNotBlank()) " (${student.section})" else ""} • ${student.studyGroup} • Roll #${student.rollNumber}",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            SectionCard("Performance Report Summary") {
                InfoLine("Overall Exam Average", "${"%.1f".format(performance.averageExamPct)}%")
                InfoLine("Overall Attendance", "${"%.1f".format(attendancePct)}%")
                Spacer(Modifier.height(6.dp))
                Text("Subject Strengths (>=75%)", fontWeight = FontWeight.SemiBold, color = EmeraldSuccess, style = MaterialTheme.typography.labelMedium)
                Text(
                    if (performance.strengths.isEmpty()) "No subjects >=75% recorded yet." else performance.strengths.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Text("Areas Needing Improvement (<50%)", fontWeight = FontWeight.SemiBold, color = CrimsonDanger, style = MaterialTheme.typography.labelMedium)
                Text(
                    if (performance.improvementAreas.isEmpty()) "No weak subjects identified." else performance.improvementAreas.joinToString(", "),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (performance.monthlySummaries.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Monthly Exam Summaries", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                    performance.monthlySummaries.forEach { (ym, avg) ->
                        InfoLine(ym, "${"%.1f".format(avg)}% • Grade ${AcademyViewModel.gradeFor(avg, state.activeAcademy)}")
                    }
                }
            }
        }

        item {
            SectionCard("Personal & Admission Details") {
                InfoLine("Student Code", student.studentCode)
                InfoLine("Admission Date", student.admissionDate)
                InfoLine("Monthly Fee", "${state.activeAcademy.currency} ${student.monthlyFee.toInt()}")
                InfoLine("Contact", student.contactNumber.ifBlank { "—" })
                InfoLine("Parent Contact", student.parentContactNumber.ifBlank { "—" })
                InfoLine("Address", student.address.ifBlank { "—" })
                InfoLine("Status", if (student.isActive) "Active" else "Inactive")
                if (student.notes.isNotBlank()) InfoLine("Notes", student.notes)
            }
        }

        item {
            SectionCard("Attendance History (${"%.1f".format(attendancePct)}% Present)") {
                if (attendance.isEmpty()) {
                    EmptyHint("No attendance entries yet.")
                } else {
                    attendance.take(10).forEach { a ->
                        InfoLine(a.date, a.status.name)
                    }
                }
            }
        }

        item {
            SectionCard("Fee Payment History") {
                if (fees.isEmpty()) {
                    EmptyHint("No fee payments recorded.")
                } else {
                    fees.forEach { f ->
                        InfoLine(
                            "${f.feeMonth} (#${f.receiptNumber})",
                            "Paid ${state.activeAcademy.currency} ${f.amountPaid.toInt()} • Bal ${f.remainingBalance.toInt()}"
                        )
                    }
                }
            }
        }

        item {
            SectionCard("Academic Performance Chart") {
                if (examHistory.isEmpty()) {
                    EmptyHint("Academic performance chart populates once examination marks are entered.")
                } else {
                    val values = examHistory.reversed().map { it.third.toFloat() }
                    PerformanceLineChart(values = values)
                    Spacer(Modifier.height(10.dp))
                    examHistory.forEach { (title, scores, pct) ->
                        InfoLine(title, "${scores.first.toInt()} / ${scores.second.toInt()} (${"%.1f".format(pct)}%)")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(value, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun PerformanceLineChart(values: List<Float>) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp).padding(8.dp)) {
        if (values.size == 1) {
            val y = size.height * (1f - (values[0] / 100f).coerceIn(0f, 1f))
            drawCircle(secondary, radius = 8f, center = Offset(size.width / 2f, y))
            return@Canvas
        }
        val path = Path()
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
        values.forEachIndexed { idx, v ->
            val x = idx * stepX
            val y = size.height * (1f - (v / 100f).coerceIn(0f, 1f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(primary, radius = 6f, center = Offset(x, y))
        }
        drawPath(path, color = secondary, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}
