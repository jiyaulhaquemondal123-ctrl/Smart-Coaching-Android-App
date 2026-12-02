package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.AdmissionModel
import com.example.data.firebase.ExamResultModel
import com.example.data.firebase.FeeRecordModel
import com.example.data.firebase.InstituteProfileModel
import com.example.localization.LocalStrings
import com.example.ui.theme.*
import com.example.util.IntentHelper
import com.example.util.PdfGenerator
import java.util.Locale

@Composable
fun FeeReceiptDialog(
    fee: FeeRecordModel,
    institute: InstituteProfileModel?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessTeal)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.pdfReceipt, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            institute?.instituteName ?: "Apex Smart Coaching",
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ReceiptRow("Receipt No", fee.receiptNumber)
                        ReceiptRow("Student", "${fee.studentName} (${fee.studentCode})")
                        ReceiptRow("Batch", fee.batchName)
                        ReceiptRow("Fee", fee.title)
                        ReceiptRow("Amount", "₹${fee.amount}")
                        ReceiptRow("Status", fee.status)
                        ReceiptRow("Mode", fee.paymentMethod)
                        if (fee.transactionId.isNotBlank()) {
                            ReceiptRow("Txn Ref", fee.transactionId)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = PdfGenerator.generateFeeReceiptPdf(context, fee, institute)
                    PdfGenerator.openOrSharePdf(context, uri, shareOnly = false)
                },
                modifier = Modifier.testTag("download_fee_pdf_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.downloadPdf)
            }
        },
        dismissButton = {
            Row {
                IconButton(
                    onClick = {
                        val uri = PdfGenerator.generateFeeReceiptPdf(context, fee, institute)
                        PdfGenerator.openOrSharePdf(context, uri, shareOnly = true)
                    },
                    modifier = Modifier.testTag("share_fee_pdf_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = strings.sharePdf, tint = PrimaryBlue)
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.close)
                }
            }
        }
    )
}

@Composable
fun AdmissionReceiptDialog(
    admission: AdmissionModel,
    institute: InstituteProfileModel?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessTeal)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.admissionReceipt, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Reg No: ${admission.registrationNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ReceiptRow("Student", admission.studentName)
                        ReceiptRow("Class", admission.gradeClass)
                        ReceiptRow("Batch", admission.batchName)
                        ReceiptRow("Parent", admission.parentName)
                        ReceiptRow("Phone", admission.parentPhone)
                        ReceiptRow("Fee Paid", "₹${admission.admissionFee} (${admission.paymentMode})")
                        ReceiptRow("Status", admission.status)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = PdfGenerator.generateAdmissionReceiptPdf(context, admission, institute)
                    PdfGenerator.openOrSharePdf(context, uri, shareOnly = false)
                },
                modifier = Modifier.testTag("download_admission_pdf_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.downloadPdf)
            }
        },
        dismissButton = {
            Row {
                IconButton(
                    onClick = {
                        val uri = PdfGenerator.generateAdmissionReceiptPdf(context, admission, institute)
                        PdfGenerator.openOrSharePdf(context, uri, shareOnly = true)
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = strings.sharePdf, tint = PrimaryBlue)
                }
                TextButton(onClick = onDismiss) { Text(strings.close) }
            }
        }
    )
}

@Composable
fun MarksheetDialog(
    result: ExamResultModel,
    rank: Int,
    institute: InstituteProfileModel?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.marksheet}: ${result.examName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(result.studentName, style = MaterialTheme.typography.titleMedium, color = DeepNavy)
                                Text("${result.studentCode} • ${result.batchName}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            }
                            StatusPill(
                                text = "${strings.rank} #$rank",
                                containerColor = PrimaryBlue,
                                contentColor = Color.White
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = BorderBlue)
                        val rows = result.subjectScoresSpec.split("|").filter { it.isNotBlank() }
                        rows.forEach { item ->
                            val parts = item.split(":")
                            val sub = parts.getOrElse(0) { "" }
                            val score = parts.getOrElse(1) { "" }
                            ReceiptRow(sub, score)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = BorderBlue)
                        ReceiptRow(strings.totalMarks, "${result.obtainedMarks} / ${result.totalMaxMarks}")
                        ReceiptRow(strings.percentage, "${String.format(Locale.US, "%.1f", result.percentage)}% (${result.grade})")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = PdfGenerator.generateMarksheetPdf(context, result, rank, institute)
                    PdfGenerator.openOrSharePdf(context, uri, shareOnly = false)
                },
                modifier = Modifier.testTag("download_marksheet_pdf_button")
            ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.downloadResultPdf)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun UpiPaymentGatewayDialog(
    fee: FeeRecordModel,
    institute: InstituteProfileModel?,
    onDismiss: () -> Unit,
    onPaymentConfirmed: (method: String, txnRef: String) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val upiId = institute?.upiId?.ifBlank { "apexcoaching@okicici" } ?: "apexcoaching@okicici"
    val merchant = institute?.upiMerchantName?.ifBlank { "Smart Coaching" } ?: "Smart Coaching"

    var txnRef by remember { mutableStateOf("UPI${System.currentTimeMillis().toString().takeLast(8)}") }
    var selectedMethod by remember { mutableStateOf("UPI") }
    var noAppNotice by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Payment, contentDescription = null, tint = PrimaryBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text("UPI & Online Checkout", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftIceBlue,
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(fee.title, style = MaterialTheme.typography.titleSmall, color = DeepNavy)
                        Text("${fee.studentName} • ${fee.studentCode}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "₹${fee.amount}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("UPI ID: $upiId", style = MaterialTheme.typography.labelMedium, color = RoyalBlue)
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        IntentHelper.launchUpiPayment(
                            context = context,
                            upiId = upiId,
                            merchantName = merchant,
                            note = "${fee.title} (${fee.studentCode})",
                            amount = fee.amount.toInt(),
                            onNoUpiAppFound = { noAppNotice = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_upi_intent_button")
                ) {
                    Text("Open UPI App (GPay / PhonePe / Paytm)")
                }

                if (noAppNotice) {
                    Text(
                        "No external UPI app detected on this device. Verify reference below to record payment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarningAmber
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI", "CARD", "CASH").forEach { mode ->
                        FilterChip(
                            selected = selectedMethod == mode,
                            onClick = { selectedMethod = mode },
                            label = { Text(mode) }
                        )
                    }
                }

                OutlinedTextField(
                    value = txnRef,
                    onValueChange = { txnRef = it },
                    label = { Text("Transaction / UTR Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPaymentConfirmed(selectedMethod, txnRef) },
                modifier = Modifier.testTag("confirm_upi_payment_button")
            ) {
                Text("${strings.confirm} ₹${fee.amount}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SlateText)
        Text(value, style = MaterialTheme.typography.bodySmall, color = DeepNavy, fontWeight = FontWeight.SemiBold)
    }
}
