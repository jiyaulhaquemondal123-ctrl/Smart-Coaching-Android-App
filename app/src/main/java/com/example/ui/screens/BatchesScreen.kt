package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import com.example.data.firebase.BatchModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.AnimatedProgressBarCard
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState

@Composable
fun BatchesScreen(
    state: SmartCoachingUiState,
    onCreateBatch: (String, String, String, String, String, String, Long, Long) -> Unit,
    onSendBatchNotice: (BatchModel, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val canManage = state.activeRole == UserRole.ADMIN || state.activeRole == UserRole.TEACHER

    var showCreateDialog by remember { mutableStateOf(false) }
    var rosterBatch by remember { mutableStateOf<BatchModel?>(null) }
    var notifyBatch by remember { mutableStateOf<BatchModel?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = IceBackground,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("create_batch_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.createBatch)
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
                    title = strings.batches,
                    subtitle = "${state.batches.size} Active Batches • Schedule, Roster & Notices"
                )
            }

            items(state.batches, key = { it.id }) { batch ->
                val enrolled = state.students.filter { it.batchId == batch.id }
                val fillPct = ((enrolled.size.toFloat() / batch.capacity.coerceAtLeast(1L).toFloat()) * 100f).coerceIn(0f, 100f)

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(batch.name, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                                Text(batch.subject, style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                            }
                            StatusPill(
                                text = "₹${batch.monthlyFee}/mo",
                                containerColor = SoftIceBlue,
                                contentColor = RoyalBlue
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = SlateText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${batch.timing} • ${batch.days}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.School, contentDescription = null, tint = SlateText, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Faculty: ${batch.teacherName}", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                        }

                        AnimatedProgressBarCard(
                            label = "Batch Capacity",
                            percent = fillPct,
                            valueText = "${enrolled.size} / ${batch.capacity} Students",
                            accentColor = PrimaryBlue
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { rosterBatch = batch },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("batch_roster_btn_${batch.id}")
                            ) {
                                Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Students (${enrolled.size})")
                            }
                            if (canManage) {
                                FilledTonalButton(
                                    onClick = { notifyBatch = batch },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("batch_notify_btn_${batch.id}")
                                ) {
                                    Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.sendBatchNotice)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var timing by remember { mutableStateOf("04:00 PM - 05:30 PM") }
        var days by remember { mutableStateOf("Mon, Wed, Fri") }
        var teacher by remember { mutableStateOf("Dr. Anirban Sen") }
        var teacherPhone by remember { mutableStateOf("+91 98311 22014") }
        var fee by remember { mutableStateOf("3000") }
        var cap by remember { mutableStateOf("40") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.createBatch, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("${strings.batchName} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subjects *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timing, onValueChange = { timing = it }, label = { Text("${strings.batchTiming} *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Days") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fee, onValueChange = { fee = it.filter { c -> c.isDigit() } }, label = { Text("Monthly Fee (₹)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cap, onValueChange = { cap = it.filter { c -> c.isDigit() } }, label = { Text("Capacity") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateBatch(name, subject, timing, days, teacher, teacherPhone, fee.toLongOrNull() ?: 3000L, cap.toLongOrNull() ?: 40L)
                        showCreateDialog = false
                    },
                    enabled = name.isNotBlank() && subject.isNotBlank(),
                    modifier = Modifier.testTag("confirm_create_batch_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (rosterBatch != null) {
        val b = rosterBatch!!
        val list = state.students.filter { it.batchId == b.id }
        AlertDialog(
            onDismissRequest = { rosterBatch = null },
            title = { Text("${b.name} — Student Roster", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (list.isEmpty()) {
                        Text("No students enrolled in this batch yet.", color = MutedText)
                    } else {
                        list.forEach { st ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftIceBlue
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(st.name, fontWeight = FontWeight.SemiBold, color = DeepNavy)
                                        Text("${st.studentCode} • Parent: ${st.parentName}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                                    }
                                    Text(st.gradeClass, style = MaterialTheme.typography.labelSmall, color = PrimaryBlue)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { rosterBatch = null }) { Text(strings.close) }
            }
        )
    }

    if (notifyBatch != null) {
        val b = notifyBatch!!
        var noticeTitle by remember { mutableStateOf("Class Schedule Update") }
        var noticeBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { notifyBatch = null },
            title = { Text("${strings.sendBatchNotice}: ${b.name}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = noticeTitle, onValueChange = { noticeTitle = it }, label = { Text("Notice Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = noticeBody, onValueChange = { noticeBody = it }, label = { Text("Message for Students & Parents") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendBatchNotice(b, noticeTitle, noticeBody)
                        notifyBatch = null
                    },
                    enabled = noticeTitle.isNotBlank() && noticeBody.isNotBlank()
                ) {
                    Text(strings.sendMessage)
                }
            },
            dismissButton = {
                TextButton(onClick = { notifyBatch = null }) { Text(strings.cancel) }
            }
        )
    }
}
