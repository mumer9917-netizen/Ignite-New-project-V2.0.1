package com.ignitescience.academy.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ignitescience.academy.data.entity.AttendanceStatus
import com.ignitescience.academy.ui.theme.AmberWarning
import com.ignitescience.academy.ui.theme.CrimsonDanger
import com.ignitescience.academy.ui.theme.EmeraldSuccess
import com.ignitescience.academy.ui.theme.LocalStrings
import com.ignitescience.academy.viewmodel.AcademyUiState
import com.ignitescience.academy.viewmodel.AcademyViewModel

@Composable
fun AttendanceScreen(state: AcademyUiState, viewModel: AcademyViewModel) {
    val strings = LocalStrings.current
    var tab by remember { mutableIntStateOf(0) }
    var selectedDate by remember { mutableStateOf(state.todayDate) }
    var selectedClass by remember { mutableStateOf("All") }
    var selectedMonth by remember { mutableStateOf(state.currentMonth) }

    val classes = remember(state.activeStudents) {
        listOf("All") + state.activeStudents.map { it.className }.distinct().sorted()
    }
    val students = remember(state.activeStudents, selectedClass) {
        state.activeStudents.filter { selectedClass == "All" || it.className == selectedClass }
    }
    val dateMap = remember(state.attendance, selectedDate) {
        state.attendance.filter { it.date == selectedDate }.associateBy { it.studentId }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Daily Register") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Monthly Calendar") })
        }

        if (tab == 0) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = selectedDate,
                        onValueChange = { selectedDate = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = { viewModel.markClassAttendanceBulk(selectedClass, selectedDate, AttendanceStatus.PRESENT) }) {
                        Text("All Present")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(classes) { cls ->
                        FilterChip(selected = selectedClass == cls, onClick = { selectedClass = cls }, label = { Text(cls) })
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(students, key = { it.id }) { s ->
                        val current = dateMap[s.id]?.status
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.fullName, fontWeight = FontWeight.SemiBold)
                                    Text("${s.className} • Roll #${s.rollNumber}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill("P", current == AttendanceStatus.PRESENT, EmeraldSuccess) {
                                        viewModel.markAttendance(s.id, selectedDate, AttendanceStatus.PRESENT)
                                    }
                                    StatusPill("A", current == AttendanceStatus.ABSENT, CrimsonDanger) {
                                        viewModel.markAttendance(s.id, selectedDate, AttendanceStatus.ABSENT)
                                    }
                                    StatusPill("L", current == AttendanceStatus.LEAVE, AmberWarning) {
                                        viewModel.markAttendance(s.id, selectedDate, AttendanceStatus.LEAVE)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = selectedMonth,
                        onValueChange = { selectedMonth = it },
                        label = { Text("Month (YYYY-MM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    SectionCard("Monthly Calendar ($selectedMonth)") {
                        val monthRecords = state.attendance.filter { it.date.startsWith(selectedMonth) }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (week in 0 until 5) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    for (d in 1..7) {
                                        val day = week * 7 + d
                                        if (day <= 31) {
                                            val dateStr = "$selectedMonth-${day.toString().padStart(2, '0')}"
                                            val dayRecs = monthRecords.filter { it.date == dateStr }
                                            val bg = when {
                                                dayRecs.isEmpty() -> MaterialTheme.colorScheme.surfaceVariant
                                                dayRecs.count { it.status == AttendanceStatus.PRESENT } >= dayRecs.size / 2.0 -> EmeraldSuccess.copy(alpha = 0.25f)
                                                else -> CrimsonDanger.copy(alpha = 0.25f)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(bg)
                                                    .clickable {
                                                        selectedDate = dateStr
                                                        tab = 0
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("$day", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                            }
                                        } else {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                items(students, key = { it.id }) { s ->
                    val recs = state.attendance.filter { it.studentId == s.id && it.date.startsWith(selectedMonth) }
                    val pres = recs.count { it.status == AttendanceStatus.PRESENT }
                    val pct = if (recs.isEmpty()) 0.0 else (pres * 100.0 / recs.size)
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(s.fullName, fontWeight = FontWeight.SemiBold)
                                Text("Present $pres / ${recs.size} days", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${"%.1f".format(pct)}%", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) color else color.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) Color.White else color, fontWeight = FontWeight.Bold)
    }
}
