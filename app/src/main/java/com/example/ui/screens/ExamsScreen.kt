package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.firebase.BatchModel
import com.example.data.firebase.ExamModel
import com.example.data.firebase.ExamResultModel
import com.example.data.firebase.StudentModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.AnimatedProgressBarCard
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MarksheetDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExamsScreen(
    state: SmartCoachingUiState,
    rankResolver: (ExamResultModel) -> Int,
    onCreateExam: (String, BatchModel, String, String) -> Unit,
    onSaveMarks: (ExamModel, StudentModel, List<Triple<String, Int, Int>>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val canEdit = state.activeRole == UserRole.ADMIN || state.activeRole == UserRole.TEACHER

    var showCreateExamDialog by remember { mutableStateOf(false) }
    var marksDialogExam by remember { mutableStateOf<ExamModel?>(null) }
    var selectedMarksheet by remember { mutableStateOf<ExamResultModel?>(null) }

    val visibleResults = remember(state.examResults, state.userProfile, state.activeRole) {
        if (state.activeRole == UserRole.STUDENT || state.activeRole == UserRole.PARENT) {
            val linkedId = state.userProfile?.linkedStudentId?.takeIf { it.isNotBlank() }
            if (linkedId != null) state.examResults.filter { it.studentId == linkedId }
            else state.examResults
        } else state.examResults
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = IceBackground,
        floatingActionButton = {
            if (canEdit && state.batches.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showCreateExamDialog = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("create_exam_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.createExam)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                BlueGradientHeader(
                    title = strings.exams,
                    subtitle = "${state.exams.size} Exams • Marksheets, Class Ranks & PDF Reports"
                )
            }

            if (canEdit && state.exams.isNotEmpty()) {
                item {
                    SectionHeader(title = "Scheduled Exams (Tap to Enter Marks)")
                }
                items(state.exams, key = { it.id }) { exam ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { marksDialogExam = exam },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderBlue)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exam.examName, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                Text("${exam.batchName} • ${exam.examDate}", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                            }
                            FilledTonalButton(onClick = { marksDialogExam = exam }) {
                                Text(strings.addExamMarks)
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = "Performance Report & Marksheets")
            }

            if (visibleResults.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Assessment,
                        title = strings.noRecordsYet,
                        subtitle = "Exam marksheets and ranks will appear here once published."
                    )
                }
            } else {
                items(visibleResults, key = { it.id }) { res ->
                    val rank = rankResolver(res)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMarksheet = res }
                            .testTag("result_card_${res.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderBlue)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.studentName, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                    Text("${res.examName} • ${res.batchName}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = "${strings.rank} #$rank",
                                        containerColor = if (rank == 1) WarningSurface else SoftIceBlue,
                                        contentColor = if (rank == 1) WarningAmber else RoyalBlue
                                    )
                                    StatusPill(
                                        text = res.grade,
                                        containerColor = SuccessSurface,
                                        contentColor = SuccessTeal
                                    )
                                }
                            }

                            AnimatedProgressBarCard(
                                label = "${strings.totalMarks}: ${res.obtainedMarks}/${res.totalMaxMarks}",
                                percent = res.percentage.toFloat(),
                                valueText = "${String.format(Locale.US, "%.1f", res.percentage)}%",
                                accentColor = PrimaryBlue
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                FilledTonalButton(onClick = { selectedMarksheet = res }) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.downloadResultPdf)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showCreateExamDialog && state.batches.isNotEmpty()) {
        var examName by remember { mutableStateOf("") }
        var selectedBatch by remember { mutableStateOf(state.batches.first()) }
        var batchDropdown by remember { mutableStateOf(false) }
        var examDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
        var subjectsSpec by remember { mutableStateOf("Physics:100|Chemistry:100|Mathematics:100") }

        AlertDialog(
            onDismissRequest = { showCreateExamDialog = false },
            title = { Text(strings.createExam, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = examName, onValueChange = { examName = it }, label = { Text("Exam Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Box {
                        OutlinedButton(onClick = { batchDropdown = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Batch: ${selectedBatch.name}")
                        }
                        DropdownMenu(expanded = batchDropdown, onDismissRequest = { batchDropdown = false }) {
                            state.batches.forEach { b ->
                                DropdownMenuItem(text = { Text(b.name) }, onClick = { selectedBatch = b; batchDropdown = false })
                            }
                        }
                    }
                    OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Exam Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subjectsSpec, onValueChange = { subjectsSpec = it }, label = { Text("Subjects (Name:Max|...)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateExam(examName, selectedBatch, examDate, subjectsSpec)
                        showCreateExamDialog = false
                    },
                    enabled = examName.isNotBlank() && subjectsSpec.isNotBlank()
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateExamDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (marksDialogExam != null) {
        val exam = marksDialogExam!!
        val batchStudents = state.students.filter { it.batchId == exam.batchId }.ifEmpty { state.students }
        if (batchStudents.isNotEmpty()) {
            AddMarksDialog(
                exam = exam,
                students = batchStudents,
                onDismiss = { marksDialogExam = null },
                onSave = { student, scores ->
                    onSaveMarks(exam, student, scores)
                    marksDialogExam = null
                }
            )
        }
    }

    if (selectedMarksheet != null) {
        MarksheetDialog(
            result = selectedMarksheet!!,
            rank = rankResolver(selectedMarksheet!!),
            institute = state.instituteProfile,
            onDismiss = { selectedMarksheet = null }
        )
    }
}

@Composable
private fun AddMarksDialog(
    exam: ExamModel,
    students: List<StudentModel>,
    onDismiss: () -> Unit,
    onSave: (StudentModel, List<Triple<String, Int, Int>>) -> Unit
) {
    val strings = LocalStrings.current
    var selectedStudent by remember { mutableStateOf(students.first()) }
    var studentMenu by remember { mutableStateOf(false) }

    val subjectPairs = remember(exam) {
        exam.subjectsSpec.split("|").filter { it.isNotBlank() }.map { entry ->
            val parts = entry.split(":")
            parts.getOrElse(0) { "Subject" } to (parts.getOrElse(1) { "100" }.toIntOrNull() ?: 100)
        }
    }

    val marksMap = remember(exam) {
        mutableStateMapOf<String, String>().apply {
            subjectPairs.forEach { (name, _) -> put(name, "85") }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.addExamMarks}: ${exam.examName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    OutlinedButton(onClick = { studentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Student: ${selectedStudent.name}")
                    }
                    DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                        students.forEach { st ->
                            DropdownMenuItem(text = { Text("${st.name} (${st.studentCode})") }, onClick = { selectedStudent = st; studentMenu = false })
                        }
                    }
                }
                subjectPairs.forEach { (subjectName, maxMarks) ->
                    OutlinedTextField(
                        value = marksMap[subjectName] ?: "",
                        onValueChange = { raw -> marksMap[subjectName] = raw.filter { it.isDigit() } },
                        label = { Text("$subjectName (out of $maxMarks)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val scores = subjectPairs.map { (sub, max) ->
                    val obtained = (marksMap[sub]?.toIntOrNull() ?: 0).coerceIn(0, max)
                    Triple(sub, obtained, max)
                }
                onSave(selectedStudent, scores)
            }) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
