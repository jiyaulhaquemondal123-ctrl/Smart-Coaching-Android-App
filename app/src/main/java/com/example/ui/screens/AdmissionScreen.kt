package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.firebase.AdmissionModel
import com.example.data.firebase.BatchModel
import com.example.localization.LocalStrings
import com.example.ui.components.AdmissionReceiptDialog
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState

@Composable
fun AdmissionScreen(
    state: SmartCoachingUiState,
    onSubmitAdmission: (
        studentName: String,
        gradeClass: String,
        batch: BatchModel,
        phone: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        admissionFee: Long,
        paymentMode: String,
        onComplete: (AdmissionModel) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val batches = state.batches

    var studentName by remember { mutableStateOf("") }
    var gradeClass by remember { mutableStateOf("Class 12") }
    var selectedBatch by remember(batches) { mutableStateOf(batches.firstOrNull()) }
    var studentPhone by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf("") }
    var parentPhone by remember { mutableStateOf("") }
    var parentEmail by remember { mutableStateOf("") }
    var admissionFeeText by remember { mutableStateOf("5000") }
    var paymentMode by remember { mutableStateOf("UPI") }
    var batchMenuExpanded by remember { mutableStateOf(false) }

    var receiptToShow by remember { mutableStateOf<AdmissionModel?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(IceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BlueGradientHeader(
                title = strings.admissions,
                subtitle = "${strings.onlineAdmissionForm} • Instant Registration No & PDF Receipt"
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HowToReg, contentDescription = null, tint = PrimaryBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            strings.onlineAdmissionForm,
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Student Full Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admission_student_name")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = gradeClass,
                            onValueChange = { gradeClass = it },
                            label = { Text("Class / Grade *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = studentPhone,
                            onValueChange = { studentPhone = it },
                            label = { Text("Student Phone") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (batches.isNotEmpty()) {
                        Box {
                            OutlinedButton(
                                onClick = { batchMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Batch: ${selectedBatch?.name ?: batches.first().name}")
                            }
                            DropdownMenu(
                                expanded = batchMenuExpanded,
                                onDismissRequest = { batchMenuExpanded = false }
                            ) {
                                batches.forEach { b ->
                                    DropdownMenuItem(
                                        text = { Text("${b.name} • ${b.timing} (₹${b.monthlyFee}/mo)") },
                                        onClick = {
                                            selectedBatch = b
                                            batchMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = parentName,
                        onValueChange = { parentName = it },
                        label = { Text("Parent / Guardian Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admission_parent_name")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = parentPhone,
                            onValueChange = { parentPhone = it },
                            label = { Text("Parent Phone *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admission_parent_phone")
                        )
                        OutlinedTextField(
                            value = admissionFeeText,
                            onValueChange = { admissionFeeText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Admission Fee (₹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = parentEmail,
                        onValueChange = { parentEmail = it },
                        label = { Text("Parent Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("UPI", "CASH", "CARD").forEach { mode ->
                            FilterChip(
                                selected = paymentMode == mode,
                                onClick = { paymentMode = mode },
                                label = { Text(mode) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val batch = selectedBatch ?: batches.firstOrNull() ?: return@Button
                            val fee = admissionFeeText.toLongOrNull() ?: 5000L
                            onSubmitAdmission(
                                studentName,
                                gradeClass,
                                batch,
                                studentPhone,
                                parentName,
                                parentPhone,
                                parentEmail,
                                fee,
                                paymentMode
                            ) { created ->
                                receiptToShow = created
                                studentName = ""
                                studentPhone = ""
                                parentName = ""
                                parentPhone = ""
                                parentEmail = ""
                            }
                        },
                        enabled = studentName.isNotBlank() && parentName.isNotBlank() && parentPhone.isNotBlank() && batches.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_admission_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.submitAdmission)
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Confirmed Admissions (${state.admissions.size})")
        }

        items(state.admissions, key = { it.id }) { adm ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(
                            text = adm.registrationNumber,
                            containerColor = SuccessSurface,
                            contentColor = SuccessTeal
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(adm.studentName, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                        Text("${adm.gradeClass} • ${adm.batchName}", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                        Text("Fee: ₹${adm.admissionFee} (${adm.paymentMode}) • Parent: ${adm.parentName}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                    FilledTonalIconButton(
                        onClick = { receiptToShow = adm },
                        modifier = Modifier.testTag("admission_receipt_btn_${adm.id}")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = strings.admissionReceipt, tint = PrimaryBlue)
                    }
                }
            }
        }
    }

    if (receiptToShow != null) {
        AdmissionReceiptDialog(
            admission = receiptToShow!!,
            institute = state.instituteProfile,
            onDismiss = { receiptToShow = null }
        )
    }
}
