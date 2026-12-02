package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.BatchModel
import com.example.data.firebase.StudentModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import com.example.util.IntentHelper

private enum class DirectoryTab {
    STUDENTS,
    PARENTS,
    TEACHERS
}

@Composable
fun StudentsScreen(
    state: SmartCoachingUiState,
    onSaveStudent: (
        existingId: String?,
        name: String,
        gradeClass: String,
        batch: BatchModel,
        phone: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String
    ) -> Unit,
    onDeleteStudent: (String) -> Unit,
    onAddTeacher: (String, String, String, String, String, String) -> Unit,
    onDeleteTeacher: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val canEdit = state.activeRole == UserRole.ADMIN || state.activeRole == UserRole.TEACHER

    var activeTab by remember { mutableStateOf(DirectoryTab.STUDENTS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedBatchId by remember { mutableStateOf<String?>(null) }
    var editingStudent by remember { mutableStateOf<StudentModel?>(null) }
    var showStudentFormDialog by remember { mutableStateOf(false) }
    var showTeacherFormDialog by remember { mutableStateOf(false) }
    var profileStudent by remember { mutableStateOf<StudentModel?>(null) }

    val filteredStudents = remember(state.students, searchQuery, selectedBatchId) {
        state.students.filter { student ->
            val matchesBatch = selectedBatchId == null || student.batchId == selectedBatchId
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                student.name.lowercase().contains(q) ||
                student.studentCode.lowercase().contains(q) ||
                student.parentName.lowercase().contains(q) ||
                student.parentPhone.lowercase().contains(q)
            matchesBatch && matchesQuery
        }
    }

    val parentGroups = remember(filteredStudents) {
        filteredStudents.groupBy { it.parentPhone.ifBlank { it.parentName } }.values.toList()
    }

    val filteredTeachers = remember(state.websiteTeachers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.websiteTeachers
        else state.websiteTeachers.filter {
            it.name.lowercase().contains(q) || it.subject.lowercase().contains(q)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = IceBackground,
        floatingActionButton = {
            if (canEdit) {
                when (activeTab) {
                    DirectoryTab.STUDENTS -> if (state.batches.isNotEmpty()) {
                        FloatingActionButton(
                            onClick = {
                                editingStudent = null
                                showStudentFormDialog = true
                            },
                            containerColor = PrimaryBlue,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_student_fab")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = strings.addStudent)
                        }
                    }
                    DirectoryTab.TEACHERS -> if (state.activeRole == UserRole.ADMIN) {
                        FloatingActionButton(
                            onClick = { showTeacherFormDialog = true },
                            containerColor = PrimaryBlue,
                            contentColor = Color.White,
                            modifier = Modifier.testTag("add_teacher_fab")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = "Add Teacher")
                        }
                    }
                    DirectoryTab.PARENTS -> Unit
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
                    title = when (activeTab) {
                        DirectoryTab.STUDENTS -> strings.students
                        DirectoryTab.PARENTS -> "Parent Management"
                        DirectoryTab.TEACHERS -> strings.teachers
                    },
                    subtitle = "${state.students.size} Students • ${state.metrics.totalParents} Parents • ${state.websiteTeachers.size} Teachers"
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = activeTab == DirectoryTab.STUDENTS,
                        onClick = { activeTab = DirectoryTab.STUDENTS },
                        shape = SegmentedButtonDefaults.itemShape(0, 3)
                    ) { Text(strings.students) }
                    SegmentedButton(
                        selected = activeTab == DirectoryTab.PARENTS,
                        onClick = { activeTab = DirectoryTab.PARENTS },
                        shape = SegmentedButtonDefaults.itemShape(1, 3)
                    ) { Text("Parents") }
                    SegmentedButton(
                        selected = activeTab == DirectoryTab.TEACHERS,
                        onClick = { activeTab = DirectoryTab.TEACHERS },
                        shape = SegmentedButtonDefaults.itemShape(2, 3)
                    ) { Text(strings.teachers) }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchStudents) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_search_input")
                )
            }

            if (activeTab == DirectoryTab.STUDENTS) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedBatchId == null,
                                onClick = { selectedBatchId = null },
                                label = { Text(strings.all) }
                            )
                        }
                        items(state.batches, key = { it.id }) { batch ->
                            FilterChip(
                                selected = selectedBatchId == batch.id,
                                onClick = { selectedBatchId = batch.id },
                                label = { Text(batch.name) }
                            )
                        }
                    }
                }

                if (filteredStudents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.PersonSearch,
                            title = strings.noRecordsYet,
                            subtitle = "Add a new student or adjust your search filter."
                        )
                    }
                } else {
                    items(filteredStudents, key = { it.id }) { student ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { profileStudent = student }
                                .testTag("student_card_${student.id}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderBlue)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(SoftIceBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = student.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            student.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = DeepNavy,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusPill(
                                            text = student.studentCode,
                                            containerColor = SoftIceBlue,
                                            contentColor = RoyalBlue
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "${student.gradeClass} • ${student.batchName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PrimaryBlue,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "Parent: ${student.parentName} (${student.parentPhone})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateText
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (activeTab == DirectoryTab.PARENTS) {
                if (parentGroups.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.FamilyRestroom,
                            title = strings.noRecordsYet,
                            subtitle = "Parent contacts appear here as students register."
                        )
                    }
                } else {
                    items(parentGroups, key = { it.first().id }) { children ->
                        val primary = children.first()
                        val dueSum = state.feeRecords
                            .filter { fee -> children.any { it.id == fee.studentId } && fee.status != "PAID" }
                            .sumOf { it.amount }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderBlue)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(primary.parentName, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                        Text("${primary.parentPhone} • ${primary.parentEmail}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                    }
                                    StatusPill(
                                        text = if (dueSum > 0) "₹$dueSum Due" else "Fees Clear",
                                        containerColor = if (dueSum > 0) ErrorSurface else SuccessSurface,
                                        contentColor = if (dueSum > 0) ErrorCrimson else SuccessTeal
                                    )
                                }
                                Text(
                                    "Students: ${children.joinToString { "${it.name} (${it.batchName})" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrimaryBlue
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { IntentHelper.dialPhone(context, primary.parentPhone) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Call")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            IntentHelper.openSmsComposer(
                                                context,
                                                primary.parentPhone,
                                                "Dear ${primary.parentName}, update from Smart Coaching regarding ${primary.name}."
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("SMS")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (filteredTeachers.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.School,
                            title = strings.noRecordsYet,
                            subtitle = "Add coaching faculty members here."
                        )
                    }
                } else {
                    items(filteredTeachers, key = { it.id }) { teacher ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                            border = BorderStroke(1.dp, BorderBlue)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(SoftIceBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = PrimaryBlue)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(teacher.name, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                    Text("${teacher.subject} • ${teacher.qualification}", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                                    Text("${teacher.experience} • ${teacher.phone}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                }
                                if (teacher.phone.isNotBlank()) {
                                    IconButton(onClick = { IntentHelper.dialPhone(context, teacher.phone) }) {
                                        Icon(Icons.Default.Call, contentDescription = "Call Teacher", tint = PrimaryBlue)
                                    }
                                }
                                if (state.activeRole == UserRole.ADMIN) {
                                    IconButton(onClick = { onDeleteTeacher(teacher.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = ErrorCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (profileStudent != null) {
        val student = profileStudent!!
        val attRecords = state.attendanceRecords.filter { it.studentId == student.id }
        val presentCnt = attRecords.count { it.status == "PRESENT" || it.status == "LATE" }
        val attPct = if (attRecords.isNotEmpty()) (presentCnt * 100) / attRecords.size else 100
        val pendingFees = state.feeRecords.filter { it.studentId == student.id && it.status != "PAID" }.sumOf { it.amount }

        AlertDialog(
            onDismissRequest = { profileStudent = null },
            title = { Text(student.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftIceBlue,
                        border = BorderStroke(1.dp, BorderBlue)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Student ID: ${student.studentCode}", fontWeight = FontWeight.Bold, color = RoyalBlue)
                            Text("Admission Reg: ${student.admissionRegNo}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            Text("Class & Batch: ${student.gradeClass} • ${student.batchName}", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                            Text("Student Phone: ${student.phone}", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = BorderBlue)
                            Text("Parent: ${student.parentName}", fontWeight = FontWeight.SemiBold, color = DeepNavy)
                            Text("Parent Phone: ${student.parentPhone}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            Text("Parent Email: ${student.parentEmail}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = BorderBlue)
                            Text("Attendance: $attPct% (${attRecords.size} sessions)", style = MaterialTheme.typography.bodySmall, color = SuccessTeal, fontWeight = FontWeight.SemiBold)
                            Text("Pending Fees: ₹$pendingFees", style = MaterialTheme.typography.bodySmall, color = if (pendingFees > 0) ErrorCrimson else SuccessTeal, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { IntentHelper.dialPhone(context, student.parentPhone) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call Parent")
                        }
                        OutlinedButton(
                            onClick = {
                                IntentHelper.openSmsComposer(
                                    context,
                                    student.parentPhone,
                                    "Hello ${student.parentName}, update regarding ${student.name} (${student.batchName})."
                                )
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SMS")
                        }
                    }
                }
            },
            confirmButton = {
                if (canEdit) {
                    TextButton(onClick = {
                        editingStudent = student
                        profileStudent = null
                        showStudentFormDialog = true
                    }) {
                        Text("Edit")
                    }
                }
            },
            dismissButton = {
                Row {
                    if (state.activeRole == UserRole.ADMIN) {
                        TextButton(onClick = {
                            onDeleteStudent(student.id)
                            profileStudent = null
                        }) {
                            Text(strings.delete, color = ErrorCrimson)
                        }
                    }
                    TextButton(onClick = { profileStudent = null }) {
                        Text(strings.close)
                    }
                }
            }
        )
    }

    if (showStudentFormDialog && state.batches.isNotEmpty()) {
        StudentFormDialog(
            initial = editingStudent,
            batches = state.batches,
            onDismiss = { showStudentFormDialog = false },
            onSave = { name, grade, batch, phone, pName, pPhone, pEmail ->
                onSaveStudent(editingStudent?.id, name, grade, batch, phone, pName, pPhone, pEmail)
                showStudentFormDialog = false
            }
        )
    }

    if (showTeacherFormDialog) {
        var name by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var qual by remember { mutableStateOf("") }
        var exp by remember { mutableStateOf("5+ Years") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTeacherFormDialog = false },
            title = { Text("Add Teacher", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Teacher Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = qual, onValueChange = { qual = it }, label = { Text("Qualification") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = exp, onValueChange = { exp = it }, label = { Text("Experience") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddTeacher(name, subject, qual, exp, phone, email)
                        showTeacherFormDialog = false
                    },
                    enabled = name.isNotBlank() && subject.isNotBlank()
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showTeacherFormDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun StudentFormDialog(
    initial: StudentModel?,
    batches: List<BatchModel>,
    onDismiss: () -> Unit,
    onSave: (String, String, BatchModel, String, String, String, String) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var grade by remember { mutableStateOf(initial?.gradeClass ?: "Class 12") }
    var selectedBatch by remember { mutableStateOf(batches.firstOrNull { it.id == initial?.batchId } ?: batches.first()) }
    var phone by remember { mutableStateOf(initial?.phone ?: "") }
    var parentName by remember { mutableStateOf(initial?.parentName ?: "") }
    var parentPhone by remember { mutableStateOf(initial?.parentPhone ?: "") }
    var parentEmail by remember { mutableStateOf(initial?.parentEmail ?: "") }
    var batchDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.addStudent else "Edit Student", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Student Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Class / Grade *") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Box {
                    OutlinedButton(onClick = { batchDropdown = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Batch: ${selectedBatch.name}")
                    }
                    DropdownMenu(expanded = batchDropdown, onDismissRequest = { batchDropdown = false }) {
                        batches.forEach { b ->
                            DropdownMenuItem(
                                text = { Text("${b.name} (${b.timing})") },
                                onClick = { selectedBatch = b; batchDropdown = false }
                            )
                        }
                    }
                }

                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Student Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentName, onValueChange = { parentName = it }, label = { Text("Parent Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentPhone, onValueChange = { parentPhone = it }, label = { Text("Parent Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = parentEmail, onValueChange = { parentEmail = it }, label = { Text("Parent Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && parentName.isNotBlank() && parentPhone.isNotBlank()) {
                        onSave(name, grade, selectedBatch, phone, parentName, parentPhone, parentEmail)
                    }
                },
                enabled = name.isNotBlank() && parentName.isNotBlank() && parentPhone.isNotBlank(),
                modifier = Modifier.testTag("save_student_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
