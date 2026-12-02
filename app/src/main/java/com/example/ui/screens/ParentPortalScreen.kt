package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.ExamResultModel
import com.example.data.firebase.FeeRecordModel
import com.example.localization.LocalStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import com.example.util.IntentHelper
import java.util.Locale

@Composable
fun ParentPortalScreen(
    state: SmartCoachingUiState,
    rankResolver: (ExamResultModel) -> Int,
    onCompletePayment: (FeeRecordModel, String, String) -> Unit,
    onSendTeacherMessage: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    val linkedOrFirst = remember(state.students, state.userProfile) {
        val linkedId = state.userProfile?.linkedStudentId?.takeIf { it.isNotBlank() }
        state.students.firstOrNull { it.id == linkedId } ?: state.students.firstOrNull()
    }
    var selectedStudent by remember(linkedOrFirst) { mutableStateOf(linkedOrFirst) }
    var studentMenu by remember { mutableStateOf(false) }

    var payTarget by remember { mutableStateOf<FeeRecordModel?>(null) }
    var receiptTarget by remember { mutableStateOf<FeeRecordModel?>(null) }
    var marksheetTarget by remember { mutableStateOf<ExamResultModel?>(null) }
    var contactTeacherName by remember { mutableStateOf<String?>(null) }
    var contactTeacherPhone by remember { mutableStateOf("") }

    val student = selectedStudent
    val studentAttendance = remember(state.attendanceRecords, student) {
        if (student == null) emptyList()
        else state.attendanceRecords.filter { it.studentId == student.id }
    }
    val attPct = if (studentAttendance.isNotEmpty()) {
        (studentAttendance.count { it.status == "PRESENT" || it.status == "LATE" } * 100) / studentAttendance.size
    } else 100

    val studentFees = remember(state.feeRecords, student) {
        if (student == null) emptyList()
        else state.feeRecords.filter { it.studentId == student.id }
    }
    val studentResults = remember(state.examResults, student) {
        if (student == null) emptyList()
        else state.examResults.filter { it.studentId == student.id }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(IceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BlueGradientHeader(
                title = strings.parentApp,
                subtitle = student?.let { "${it.name} (${it.studentCode}) • ${it.batchName}" } ?: "Parent Overview"
            )
        }

        if (state.students.size > 1) {
            item {
                Box {
                    OutlinedButton(onClick = { studentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Viewing Student: ${student?.name ?: "Select"}")
                    }
                    DropdownMenu(expanded = studentMenu, onDismissRequest = { studentMenu = false }) {
                        state.students.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.name} (${st.batchName})") },
                                onClick = { selectedStudent = st; studentMenu = false }
                            )
                        }
                    }
                }
            }
        }

        // Quick Attendance + Fees Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                KpiMetricCard(
                    title = strings.checkAttendance,
                    value = "$attPct%",
                    caption = "${studentAttendance.size} Days",
                    icon = Icons.Default.FactCheck,
                    accentColor = SuccessTeal,
                    modifier = Modifier.weight(1f)
                )
                val dues = studentFees.filter { it.status != "PAID" }.sumOf { it.amount }
                KpiMetricCard(
                    title = strings.checkFees,
                    value = if (dues > 0L) "₹$dues Due" else "All Clear",
                    caption = "${studentFees.count { it.status == "PAID" }} Paid",
                    icon = Icons.Default.CurrencyRupee,
                    accentColor = if (dues > 0L) WarningAmber else PrimaryBlue,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Fees Status Section
        item { SectionHeader(title = strings.checkFees) }
        items(studentFees, key = { it.id }) { fee ->
            val isPaid = fee.status == "PAID"
            Card(
                shape = RoundedCornerShape(16.dp),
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
                        Text(fee.title, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.Bold)
                        Text("₹${fee.amount} • ${fee.receiptNumber}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                    if (isPaid) {
                        FilledTonalButton(onClick = { receiptTarget = fee }) {
                            Text(strings.pdfReceipt)
                        }
                    } else {
                        Button(onClick = { payTarget = fee }) {
                            Text(strings.payViaUpi)
                        }
                    }
                }
            }
        }

        // Exam Results Section
        item { SectionHeader(title = strings.viewResults) }
        if (studentResults.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Assessment,
                    title = strings.noRecordsYet,
                    subtitle = "No exam marks published yet."
                )
            }
        } else {
            items(studentResults, key = { it.id }) { res ->
                val rank = rankResolver(res)
                Card(
                    shape = RoundedCornerShape(16.dp),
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
                            Text(res.examName, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.Bold)
                            Text(
                                "${res.obtainedMarks}/${res.totalMaxMarks} (${String.format(Locale.US, "%.1f", res.percentage)}%) • Rank #$rank",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrimaryBlue
                            )
                        }
                        FilledTonalButton(onClick = { marksheetTarget = res }) {
                            Text(strings.marksheet)
                        }
                    }
                }
            }
        }

        // Contact Teachers Section
        item { SectionHeader(title = strings.contactTeachers) }
        items(state.websiteTeachers, key = { it.id }) { teacher ->
            Card(
                shape = RoundedCornerShape(16.dp),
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
                        Text(teacher.name, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.Bold)
                        Text("${teacher.subject} • ${teacher.phone}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                    Row {
                        IconButton(onClick = { IntentHelper.dialPhone(context, teacher.phone) }) {
                            Icon(Icons.Default.Call, contentDescription = "Call Teacher", tint = PrimaryBlue)
                        }
                        IconButton(onClick = {
                            IntentHelper.openSmsComposer(context, teacher.phone, "Hello ${teacher.name}, parent of ${student?.name ?: "student"} here.")
                        }) {
                            Icon(Icons.Default.Sms, contentDescription = "SMS Teacher", tint = SuccessTeal)
                        }
                        IconButton(onClick = {
                            contactTeacherName = teacher.name
                            contactTeacherPhone = teacher.phone
                        }) {
                            Icon(Icons.Default.Chat, contentDescription = "Message Teacher", tint = IndigoAccent)
                        }
                    }
                }
            }
        }

        // Notifications Inbox
        item { SectionHeader(title = strings.notifications) }
        items(state.notifications.take(6), key = { it.id }) { note ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(note.title, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(note.message, style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
            }
        }
    }

    if (payTarget != null) {
        UpiPaymentGatewayDialog(
            fee = payTarget!!,
            institute = state.instituteProfile,
            onDismiss = { payTarget = null },
            onPaymentConfirmed = { method, ref ->
                onCompletePayment(payTarget!!, method, ref)
                payTarget = null
            }
        )
    }

    if (receiptTarget != null) {
        FeeReceiptDialog(
            fee = receiptTarget!!,
            institute = state.instituteProfile,
            onDismiss = { receiptTarget = null }
        )
    }

    if (marksheetTarget != null) {
        MarksheetDialog(
            result = marksheetTarget!!,
            rank = rankResolver(marksheetTarget!!),
            institute = state.instituteProfile,
            onDismiss = { marksheetTarget = null }
        )
    }

    if (contactTeacherName != null) {
        var msgBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { contactTeacherName = null },
            title = { Text("Message $contactTeacherName", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = msgBody,
                    onValueChange = { msgBody = it },
                    label = { Text("Your message about ${student?.name ?: "student"}") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendTeacherMessage(
                            "Parent Inquiry -> $contactTeacherName",
                            "${student?.parentName ?: "Parent"}: $msgBody",
                            "TEACHER",
                            contactTeacherPhone
                        )
                        contactTeacherName = null
                    },
                    enabled = msgBody.isNotBlank()
                ) {
                    Text(strings.sendMessage)
                }
            },
            dismissButton = {
                TextButton(onClick = { contactTeacherName = null }) { Text(strings.cancel) }
            }
        )
    }
}
