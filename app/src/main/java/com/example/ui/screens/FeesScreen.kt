package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.firebase.FeeRecordModel
import com.example.data.firebase.StudentModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FeesScreen(
    state: SmartCoachingUiState,
    onCreateInvoice: (StudentModel, String, Long, String) -> Unit,
    onCompletePayment: (FeeRecordModel, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val canCreateInvoice = state.activeRole == UserRole.ADMIN

    var filterTab by remember { mutableStateOf("ALL") } // ALL, PAID, UNPAID
    var showInvoiceDialog by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<FeeRecordModel?>(null) }
    var receiptTarget by remember { mutableStateOf<FeeRecordModel?>(null) }

    val visibleRecords = remember(state.feeRecords, filterTab, state.userProfile, state.activeRole) {
        val base = if (state.activeRole == UserRole.STUDENT || state.activeRole == UserRole.PARENT) {
            val linkedId = state.userProfile?.linkedStudentId?.takeIf { it.isNotBlank() }
            if (linkedId != null) state.feeRecords.filter { it.studentId == linkedId }
            else state.feeRecords
        } else state.feeRecords

        when (filterTab) {
            "PAID" -> base.filter { it.status == "PAID" }
            "UNPAID" -> base.filter { it.status != "PAID" }
            else -> base
        }
    }

    val totalPaid = visibleRecords.filter { it.status == "PAID" }.sumOf { it.amount }
    val totalUnpaid = visibleRecords.filter { it.status != "PAID" }.sumOf { it.amount }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = IceBackground,
        floatingActionButton = {
            if (canCreateInvoice && state.students.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showInvoiceDialog = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("create_invoice_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.createInvoice)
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
                    title = strings.fees,
                    subtitle = "Collected: ₹$totalPaid  •  Pending Dues: ₹$totalUnpaid"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to strings.all, "PAID" to strings.paid, "UNPAID" to strings.unpaid).forEach { (key, label) ->
                        FilterChip(
                            selected = filterTab == key,
                            onClick = { filterTab = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("fee_filter_${key.lowercase()}")
                        )
                    }
                }
            }

            if (visibleRecords.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = strings.noRecordsYet,
                        subtitle = "No fee invoices match this filter."
                    )
                }
            } else {
                items(visibleRecords, key = { it.id }) { fee ->
                    val isPaid = fee.status == "PAID"
                    Card(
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
                                    Text(fee.title, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                    Text("${fee.studentName} (${fee.studentCode}) • ${fee.batchName}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                }
                                StatusPill(
                                    text = if (isPaid) strings.paid else strings.unpaid,
                                    containerColor = if (isPaid) SuccessSurface else ErrorSurface,
                                    contentColor = if (isPaid) SuccessTeal else ErrorCrimson
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("₹${fee.amount}", style = MaterialTheme.typography.titleLarge, color = PrimaryBlue, fontWeight = FontWeight.Bold)
                                    val dateText = if (fee.paidAtMillis > 0L) {
                                        "Paid ${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(fee.paidAtMillis))} • ${fee.paymentMethod}"
                                    } else {
                                        "Due: ${fee.dueDate} • ${fee.receiptNumber}"
                                    }
                                    Text(dateText, style = MaterialTheme.typography.bodySmall, color = MutedText)
                                }

                                if (isPaid) {
                                    FilledTonalButton(
                                        onClick = { receiptTarget = fee },
                                        modifier = Modifier.testTag("fee_pdf_btn_${fee.id}")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.pdfReceipt)
                                    }
                                } else {
                                    Button(
                                        onClick = { paymentTarget = fee },
                                        modifier = Modifier.testTag("pay_upi_btn_${fee.id}")
                                    ) {
                                        Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.payViaUpi)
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

    if (showInvoiceDialog && state.students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(state.students.first()) }
        var studentMenu by remember { mutableStateOf(false) }
        var title by remember { mutableStateOf("Monthly Tuition Fee") }
        var amountText by remember { mutableStateOf("3500") }
        var dueDate by remember { mutableStateOf("2026-12-15") }

        AlertDialog(
            onDismissRequest = { showInvoiceDialog = false },
            title = { Text(strings.createInvoice, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { studentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Student: ${selectedStudent.name}")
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
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Fee Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amountText, onValueChange = { amountText = it.filter { c -> c.isDigit() } }, label = { Text("Amount (₹)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateInvoice(selectedStudent, title, amountText.toLongOrNull() ?: 3000L, dueDate)
                        showInvoiceDialog = false
                    },
                    enabled = title.isNotBlank() && (amountText.toLongOrNull() ?: 0L) > 0L
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showInvoiceDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (paymentTarget != null) {
        UpiPaymentGatewayDialog(
            fee = paymentTarget!!,
            institute = state.instituteProfile,
            onDismiss = { paymentTarget = null },
            onPaymentConfirmed = { method, txnRef ->
                onCompletePayment(paymentTarget!!, method, txnRef)
                paymentTarget = null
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
}
