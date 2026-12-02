package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.firebase.InstituteProfileModel
import com.example.data.firebase.UserRole
import com.example.localization.LocalStrings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import com.example.ui.viewmodel.SmartCoachingUiState
import com.example.util.IntentHelper

@Composable
fun WebsiteScreen(
    state: SmartCoachingUiState,
    onUpdateProfile: (InstituteProfileModel) -> Unit,
    onAddCourse: (String, String, String, String) -> Unit,
    onDeleteCourse: (String) -> Unit,
    onAddTeacher: (String, String, String, String, String, String) -> Unit,
    onDeleteTeacher: (String) -> Unit,
    onApplyOnline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val isAdmin = state.activeRole == UserRole.ADMIN

    var editMode by remember { mutableStateOf(false) }
    var showCourseDialog by remember { mutableStateOf(false) }
    var showTeacherDialog by remember { mutableStateOf(false) }

    val profile = state.instituteProfile ?: InstituteProfileModel(
        instituteName = "Apex Smart Coaching Academy",
        tagline = "Excellence in Science & Competitive Exams",
        aboutText = "Concept mastery and analytics-driven preparation.",
        admissionInfo = "Admissions Open for 2026-27",
        contactPhone = "+91 98300 45120",
        contactEmail = "admissions@apexsmartcoaching.in",
        address = "24 Knowledge Park, Kolkata",
        upiId = "apexcoaching@okicici",
        upiMerchantName = "Apex Smart Coaching"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(IceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isAdmin) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !editMode,
                        onClick = { editMode = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(strings.publicPreview) }
                    SegmentedButton(
                        selected = editMode,
                        onClick = { editMode = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(strings.manageWebsite) }
                }
            }
        }

        if (!editMode) {
            // Public Coaching Website Preview
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(HeroBlueGradient)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_coaching_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_institute_crest),
                                contentDescription = "Institute Emblem",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(profile.instituteName, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(profile.tagline, style = MaterialTheme.typography.bodySmall, color = Color(0xFFDBEAFE))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(profile.aboutText, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onApplyOnline,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RoyalBlue),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Apply Online Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { SectionHeader(title = strings.courses) }
            items(state.websiteCourses, key = { it.id }) { course ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(course.title, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(text = course.feeText, containerColor = SoftIceBlue, contentColor = PrimaryBlue)
                        }
                        Text(course.duration, style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                        Text(course.highlights, style = MaterialTheme.typography.bodySmall, color = SlateText)
                    }
                }
            }

            item { SectionHeader(title = strings.teachers) }
            items(state.websiteTeachers, key = { it.id }) { t ->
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
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SoftIceBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = PrimaryBlue)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall, color = DeepNavy, fontWeight = FontWeight.Bold)
                            Text("${t.subject} • ${t.qualification}", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue)
                            Text(t.experience, style = MaterialTheme.typography.bodySmall, color = SlateText)
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderBlue)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.admissionInfo, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                        Text(profile.admissionInfo, style = MaterialTheme.typography.bodySmall, color = SlateText)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = BorderBlue)
                        Text(strings.contactInfo, style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
                        Text("Phone: ${profile.contactPhone}", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                        Text("Email: ${profile.contactEmail}", style = MaterialTheme.typography.bodySmall, color = DeepNavy)
                        Text("Address: ${profile.address}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { IntentHelper.dialPhone(context, profile.contactPhone) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call Admissions")
                            }
                            FilledTonalButton(
                                onClick = { IntentHelper.shareInstalledApk(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_app_apk_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share App APK")
                            }
                        }
                    }
                }
            }
        } else {
            // Admin Website CMS Editor
            item {
                WebsiteEditorCard(profile = profile, onSave = onUpdateProfile)
            }
            item {
                SectionHeader(
                    title = "${strings.courses} (${state.websiteCourses.size})",
                    actionLabel = "+ Add",
                    onActionClick = { showCourseDialog = true }
                )
            }
            items(state.websiteCourses, key = { it.id }) { c ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), border = BorderStroke(1.dp, BorderBlue)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.title, fontWeight = FontWeight.Bold, color = DeepNavy)
                            Text("${c.duration} • ${c.feeText}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        }
                        IconButton(onClick = { onDeleteCourse(c.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = ErrorCrimson)
                        }
                    }
                }
            }
            item {
                SectionHeader(
                    title = "${strings.teachers} (${state.websiteTeachers.size})",
                    actionLabel = "+ Add",
                    onActionClick = { showTeacherDialog = true }
                )
            }
            items(state.websiteTeachers, key = { it.id }) { t ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), border = BorderStroke(1.dp, BorderBlue)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, fontWeight = FontWeight.Bold, color = DeepNavy)
                            Text("${t.subject} • ${t.qualification}", style = MaterialTheme.typography.bodySmall, color = SlateText)
                        }
                        IconButton(onClick = { onDeleteTeacher(t.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = strings.delete, tint = ErrorCrimson)
                        }
                    }
                }
            }
        }
    }

    if (showCourseDialog) {
        var title by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("12 Months") }
        var feeText by remember { mutableStateOf("₹3,000 / month") }
        var highlights by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCourseDialog = false },
            title = { Text("Add Website Course", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = feeText, onValueChange = { feeText = it }, label = { Text("Fee Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = highlights, onValueChange = { highlights = it }, label = { Text("Highlights") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddCourse(title, duration, feeText, highlights)
                    showCourseDialog = false
                }, enabled = title.isNotBlank()) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCourseDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showTeacherDialog) {
        var name by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var qual by remember { mutableStateOf("") }
        var exp by remember { mutableStateOf("5+ Years") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTeacherDialog = false },
            title = { Text("Add Faculty Teacher", fontWeight = FontWeight.Bold) },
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
                Button(onClick = {
                    onAddTeacher(name, subject, qual, exp, phone, email)
                    showTeacherDialog = false
                }, enabled = name.isNotBlank() && subject.isNotBlank()) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showTeacherDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun WebsiteEditorCard(
    profile: InstituteProfileModel,
    onSave: (InstituteProfileModel) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember(profile) { mutableStateOf(profile.instituteName) }
    var tagline by remember(profile) { mutableStateOf(profile.tagline) }
    var about by remember(profile) { mutableStateOf(profile.aboutText) }
    var admissionInfo by remember(profile) { mutableStateOf(profile.admissionInfo) }
    var phone by remember(profile) { mutableStateOf(profile.contactPhone) }
    var email by remember(profile) { mutableStateOf(profile.contactEmail) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var upiId by remember(profile) { mutableStateOf(profile.upiId) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderBlue)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Institute Website & Payment Config", style = MaterialTheme.typography.titleMedium, color = DeepNavy, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Institute Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("About") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = admissionInfo, onValueChange = { admissionInfo = it }, label = { Text(strings.admissionInfo) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Contact Email") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("Institute UPI ID") }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    onSave(
                        profile.copy(
                            instituteName = name,
                            tagline = tagline,
                            aboutText = about,
                            admissionInfo = admissionInfo,
                            contactPhone = phone,
                            contactEmail = email,
                            address = address,
                            upiId = upiId
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_website_profile_button")
            ) {
                Text(strings.save)
            }
        }
    }
}
