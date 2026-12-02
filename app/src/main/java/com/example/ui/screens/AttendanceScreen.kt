package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.BatchModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.AnimatedProgressBarCard
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import com.example.util.IntentHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AttendanceScreen(
    state: SmartCoachingUiState,
    onSaveAttendance: (BatchModel, String, Map<String, String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val canMark = state.activeRole == UserRole.ADMIN || state.activeRole == UserRole.TEACHER

    val batches = state.batches
    var selectedBatch by remember(batches) { mutableStateOf(batches.firstOrNull()) }
    var dateText by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }

    val batchStudents = remember(state.students, selectedBatch) {
        if (selectedBatch == null) emptyList()
        else state.students.filter { it.batchId == selectedBatch!!.id }
    }

    val statusMap = remember(selectedBatch, dateText, state.attendanceRecords, batchStudents) {
        mutableStateMapOf<String, String>().apply {
            batchStudents.forEach { st ->
                val existing = state.attendanceRecords.firstOrNull {
                    it.batchId == selectedBatch?.id && it.date == dateText && it.studentId == st.id
                }
                put(st.id, existing?.status ?: "PRESENT")
            }
        }
    }

    val presentCount = batchStudents.count { statusMap[it.id] == "PRESENT" || statusMap[it.id] == "LATE" }
    val absentStudents = batchStudents.filter { statusMap[it.id] == "ABSENT" }
    val batchPercent = if (batchStudents.isNotEmpty()) (presentCount * 100f) / batchStudents.size else 100f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(IceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BlueGradientHeader(
                title = strings.attendance,
                subtitle = "${strings.dailyAttendance} • ${state.metrics.attendancePercent}% Overall Institute Rate"
            )
        }

        if (batches.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(batches, key = { it.id }) { batch ->
                        FilterChip(
                            selected = selectedBatch?.id == batch.id,
                            onClick = { selectedBatch = batch },
                            label = { Text(batch.name) }
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedProgressBarCard(
                        label = "Session Attendance (${presentCount}/${batchStudents.size})",
                        percent = batchPercent,
                        valueText = "${batchPercent.toInt()}%",
                        accentColor = SuccessTeal
                    )

                    if (canMark && batchStudents.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    batchStudents.forEach { statusMap[it.id] = "PRESENT" }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Mark All Present")
                            }
                            if (absentStudents.isNotEmpty()) {
                                FilledTonalButton(
                                    onClick = {
                                        val first = absentStudents.first()
                                        IntentHelper.openSmsComposer(
                                            context,
                                            first.parentPhone,
                                            "Absence Alert: ${first.name} was absent for ${selectedBatch?.name ?: "class"} on $dateText."
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.notifyAbsentParents)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (batchStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.FactCheck,
                    title = strings.noRecordsYet,
                    subtitle = "Enroll students in this batch to mark daily attendance."
                )
            }
        } else {
            items(batchStudents, key = { it.id }) { student ->
                val currentStatus = statusMap[student.id] ?: "PRESENT"
                val studentHistory = state.attendanceRecords.filter { it.studentId == student.id }
                val studentPresent = studentHistory.count { it.status == "PRESENT" || it.status == "LATE" }
                val studentPct = if (studentHistory.isNotEmpty()) (studentPresent * 100) / studentHistory.size else 100

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(student.name, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                Text("${student.studentCode} • Overall: $studentPct%", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            }
                            StatusPill(
                                text = currentStatus,
                                containerColor = when (currentStatus) {
                                    "PRESENT" -> SuccessSurface
                                    "LATE" -> WarningSurface
                                    else -> ErrorSurface
                                },
                                contentColor = when (currentStatus) {
                                    "PRESENT" -> SuccessTeal
                                    "LATE" -> WarningAmber
                                    else -> ErrorCrimson
                                }
                            )
                        }

                        if (canMark) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "PRESENT" to strings.present,
                                    "ABSENT" to strings.absent,
                                    "LATE" to strings.late
                                ).forEach { (code, label) ->
                                    val selected = currentStatus == code
                                    FilterChip(
                                        selected = selected,
                                        onClick = { statusMap[student.id] = code },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("att_${student.id}_${code.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (canMark && selectedBatch != null) {
                item {
                    Button(
                        onClick = { onSaveAttendance(selectedBatch!!, dateText, statusMap.toMap()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_attendance_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.saveAttendance)
                    }
                }
            }
        }
    }
}
