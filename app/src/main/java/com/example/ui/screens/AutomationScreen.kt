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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AutomationSettings
import com.example.localization.LocalStrings
import com.example.ui.components.BlueGradientHeader
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import com.example.util.IntentHelper

@Composable
fun AutomationScreen(
    state: SmartCoachingUiState,
    onUpdateSettings: (AutomationSettings) -> Unit,
    onSendBulkFeeReminders: () -> Unit,
    onSendParentMessage: (String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val settings = state.automationSettings

    var msgTitle by remember { mutableStateOf("Important Institute Update") }
    var msgBody by remember { mutableStateOf("") }
    var selectedPhone by remember {
        mutableStateOf(state.students.firstOrNull()?.parentPhone ?: "+91 98301 55101")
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
                title = strings.automation,
                subtitle = "Smart SMS Rules, Fee Reminders, Attendance & Result Alerts"
            )
        }

        // Automation Switches Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AutomationToggleRow(
                        label = strings.autoSmsNotifications,
                        checked = settings.autoSmsEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoSmsEnabled = it)) }
                    )
                    HorizontalDivider(color = SoftIceBlue)
                    AutomationToggleRow(
                        label = strings.autoFeeReminders,
                        checked = settings.autoFeeReminderEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoFeeReminderEnabled = it)) }
                    )
                    HorizontalDivider(color = SoftIceBlue)
                    AutomationToggleRow(
                        label = strings.attendanceAlerts,
                        checked = settings.autoAttendanceAlertEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoAttendanceAlertEnabled = it)) }
                    )
                    HorizontalDivider(color = SoftIceBlue)
                    AutomationToggleRow(
                        label = strings.resultNotifications,
                        checked = settings.autoResultNotifyEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoResultNotifyEnabled = it)) }
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onSendBulkFeeReminders,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("bulk_fee_reminder_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.sendFeeRemindersNow)
                    }
                }
            }
        }

        // Parent Messaging Composer
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.parentMessaging, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = selectedPhone,
                        onValueChange = { selectedPhone = it },
                        label = { Text("Parent Phone (for SMS)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = msgTitle,
                        onValueChange = { msgTitle = it },
                        label = { Text("Alert Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = msgBody,
                        onValueChange = { msgBody = it },
                        label = { Text("Message Content") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSendParentMessage(msgTitle, msgBody, "PARENT", selectedPhone)
                                msgBody = ""
                            },
                            enabled = msgTitle.isNotBlank() && msgBody.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.sendMessage)
                        }
                        OutlinedButton(
                            onClick = {
                                IntentHelper.openSmsComposer(context, selectedPhone, "$msgTitle: $msgBody")
                            },
                            enabled = selectedPhone.isNotBlank() && msgBody.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open SMS App")
                        }
                    }
                }
            }
        }

        item { SectionHeader(title = "Automation & Notification Log (${state.notifications.size})") }
        items(state.notifications, key = { it.id }) { log ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderBlue)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(log.title, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(text = log.channel, containerColor = SoftIceBlue, contentColor = PrimaryBlue)
                    }
                    Text(log.message, style = MaterialTheme.typography.bodySmall, color = SlateText)
                }
            }
        }
    }
}

@Composable
private fun AutomationToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = DeepNavy, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
