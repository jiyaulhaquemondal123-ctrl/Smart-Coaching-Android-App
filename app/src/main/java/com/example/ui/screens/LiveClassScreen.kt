package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.firebase.BatchModel
import com.example.data.firebase.LiveClassModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import com.example.util.IntentHelper

@Composable
fun LiveClassScreen(
    state: SmartCoachingUiState,
    onAddLiveClass: (String, String, BatchModel, String, String, String, Boolean, Long, String) -> Unit,
    onNotifyClass: (LiveClassModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val canManage = state.activeRole == UserRole.ADMIN || state.activeRole == UserRole.TEACHER

    var showRecordedOnly by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var linkWarning by remember { mutableStateOf<String?>(null) }

    val filtered = remember(state.liveClasses, showRecordedOnly) {
        state.liveClasses.filter { it.recorded == showRecordedOnly }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = IceBackground,
        floatingActionButton = {
            if (canManage && state.batches.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_live_class_fab")
                ) {
                    Icon(Icons.Default.VideoCall, contentDescription = strings.addLiveClass)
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
                    title = strings.liveClasses,
                    subtitle = "Live Class Schedule, Meeting Links & Recorded Lectures"
                )
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !showRecordedOnly,
                        onClick = { showRecordedOnly = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(strings.liveSchedule) }
                    SegmentedButton(
                        selected = showRecordedOnly,
                        onClick = { showRecordedOnly = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.recordedClasses) }
                }
            }

            if (linkWarning != null) {
                item {
                    Surface(shape = RoundedCornerShape(12.dp), color = WarningSurface) {
                        Text(linkWarning!!, color = WarningAmber, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = if (showRecordedOnly) Icons.Default.VideoLibrary else Icons.Default.LiveTv,
                        title = strings.noRecordsYet,
                        subtitle = if (showRecordedOnly) "No recorded lectures uploaded yet." else "No live classes scheduled right now."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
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
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(
                                    text = if (item.recorded) "RECORDED" else "LIVE",
                                    containerColor = if (item.recorded) SoftIceBlue else ErrorSurface,
                                    contentColor = if (item.recorded) PrimaryBlue else ErrorCrimson
                                )
                            }
                            Text("${item.subject} • ${item.batchName} • ${item.teacherName}", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                            Text("${item.scheduleDateTime} (${item.durationMinutes} min)", style = MaterialTheme.typography.bodySmall, color = SlateText)
                            if (item.notes.isNotBlank()) {
                                Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MutedText)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val ok = IntentHelper.openExternalUrl(context, item.meetingLink)
                                        if (!ok) linkWarning = "Invalid or unsupported URL: ${item.meetingLink}"
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_class_btn_${item.id}")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (item.recorded) "Watch Recording" else strings.joinClass)
                                }
                                if (canManage && !item.recorded) {
                                    FilledTonalButton(onClick = { onNotifyClass(item) }) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Notify")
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

    if (showCreateDialog && state.batches.isNotEmpty()) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("Physics") }
        var selectedBatch by remember { mutableStateOf(state.batches.first()) }
        var batchDropdown by remember { mutableStateOf(false) }
        var teacher by remember { mutableStateOf(state.currentUserName.ifBlank { "Dr. Anirban Sen" }) }
        var schedule by remember { mutableStateOf("Today • 06:00 PM") }
        var link by remember { mutableStateOf("https://meet.google.com/new") }
        var isRecorded by remember { mutableStateOf(false) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.addLiveClass, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Class Topic *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                    OutlinedTextField(value = teacher, onValueChange = { teacher = it }, label = { Text("Teacher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Date & Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("Meeting / Recording HTTPS Link *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isRecorded, onCheckedChange = { isRecorded = it })
                        Text("Mark as Recorded Lecture")
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Class Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddLiveClass(title, subject, selectedBatch, teacher, schedule, link, isRecorded, 60L, notes)
                        showCreateDialog = false
                    },
                    enabled = title.isNotBlank() && link.startsWith("http")
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }
}
