package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.*
import com.example.data.local.AutomationSettings
import com.example.data.local.UserPreferencesRepository
import com.example.localization.AppLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DashboardMetrics(
    val totalStudents: Int = 0,
    val totalParents: Int = 0,
    val totalBatches: Int = 0,
    val totalFeesCollected: Long = 0L,
    val totalFeesPending: Long = 0L,
    val attendancePercent: Int = 0,
    val presentTodayCount: Int = 0,
    val absentTodayCount: Int = 0,
    val avgExamPercent: Double = 0.0,
    val unreadNotifications: Int = 0
)

data class SmartCoachingUiState(
    val isLoadingWorkspace: Boolean = true,
    val userProfile: UserProfileModel? = null,
    val currentUserName: String = "",
    val currentUserEmail: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val automationSettings: AutomationSettings = AutomationSettings(),
    val students: List<StudentModel> = emptyList(),
    val batches: List<BatchModel> = emptyList(),
    val admissions: List<AdmissionModel> = emptyList(),
    val feeRecords: List<FeeRecordModel> = emptyList(),
    val attendanceRecords: List<AttendanceModel> = emptyList(),
    val exams: List<ExamModel> = emptyList(),
    val examResults: List<ExamResultModel> = emptyList(),
    val liveClasses: List<LiveClassModel> = emptyList(),
    val notifications: List<NotificationLogModel> = emptyList(),
    val instituteProfile: InstituteProfileModel? = null,
    val websiteCourses: List<WebsiteCourseModel> = emptyList(),
    val websiteTeachers: List<WebsiteTeacherModel> = emptyList(),
    val metrics: DashboardMetrics = DashboardMetrics(),
    val syncError: String? = null,
    val statusBanner: String? = null
) {
    val activeRole: UserRole
        get() = UserRole.entries.firstOrNull { it.name == userProfile?.activePortal } ?: UserRole.ADMIN
}

class CoachingViewModel(
    private val uid: String,
    private val displayName: String,
    private val email: String,
    private val repository: FirestoreRepository,
    private val prefs: UserPreferencesRepository
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _syncError = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val preferred = prefs.preferredPortal.first()
            repository.ensureWorkspaceSeeded(uid, displayName, email, preferred)
                .onFailure { err ->
                    _syncError.value = err.localizedMessage ?: "Failed to initialize cloud workspace."
                }
        }
    }

    private fun <T> Flow<T>.safeOrDefault(default: T): Flow<T> = catch { error ->
        if (error is CancellationException) throw error
        _syncError.value = error.localizedMessage ?: "Firestore sync error"
        emit(default)
    }

    private val coreDataFlow = combine(
        repository.observeStudents(uid).safeOrDefault(emptyList()),
        repository.observeBatches(uid).safeOrDefault(emptyList()),
        repository.observeAdmissions(uid).safeOrDefault(emptyList()),
        repository.observeFeeRecords(uid).safeOrDefault(emptyList()),
        repository.observeAttendance(uid).safeOrDefault(emptyList())
    ) { students, batches, admissions, fees, attendance ->
        CoreDataBundle(students, batches, admissions, fees, attendance)
    }

    private val secondaryDataFlow = combine(
        repository.observeExams(uid).safeOrDefault(emptyList()),
        repository.observeExamResults(uid).safeOrDefault(emptyList()),
        repository.observeLiveClasses(uid).safeOrDefault(emptyList()),
        repository.observeNotifications(uid).safeOrDefault(emptyList()),
        repository.observeInstituteProfile(uid).safeOrDefault(null)
    ) { exams, results, liveClasses, notifications, profile ->
        SecondaryDataBundle(exams, results, liveClasses, notifications, profile)
    }

    private val webAndPrefFlow = combine(
        repository.observeCourses(uid).safeOrDefault(emptyList()),
        repository.observeTeachers(uid).safeOrDefault(emptyList()),
        prefs.selectedLanguage,
        prefs.automationSettings,
        repository.observeUserProfile(uid).safeOrDefault(null)
    ) { courses, teachers, language, automation, profile ->
        WebPrefBundle(courses, teachers, language, automation, profile)
    }

    val uiState: StateFlow<SmartCoachingUiState> = combine(
        coreDataFlow,
        secondaryDataFlow,
        webAndPrefFlow,
        _statusBanner,
        _syncError
    ) { core, secondary, webPref, banner, syncErr ->
        val uniqueParents = core.students.map { it.parentPhone.trim() }.filter { it.isNotBlank() }.distinct().size
        val collected = core.fees.filter { it.status == "PAID" }.sumOf { it.amount }
        val pending = core.fees.filter { it.status != "PAID" }.sumOf { it.amount }
        val totalAtt = core.attendance.size
        val presentOrLate = core.attendance.count { it.status == "PRESENT" || it.status == "LATE" }
        val attPercent = if (totalAtt > 0) (presentOrLate * 100) / totalAtt else 100
        val latestDate = core.attendance.maxOfOrNull { it.date }
        val latestRecords = if (latestDate != null) core.attendance.filter { it.date == latestDate } else emptyList()
        val avgExam = if (secondary.results.isNotEmpty()) secondary.results.map { it.percentage }.average() else 0.0
        val sortedNotifications = secondary.notifications.sortedByDescending { it.createdAt?.seconds ?: 0L }
        val unread = sortedNotifications.count { !it.readFlag }

        SmartCoachingUiState(
            isLoadingWorkspace = webPref.userProfile == null && syncErr == null,
            userProfile = webPref.userProfile,
            currentUserName = webPref.userProfile?.displayName?.ifBlank { displayName } ?: displayName,
            currentUserEmail = webPref.userProfile?.email?.ifBlank { email } ?: email,
            language = webPref.language,
            automationSettings = webPref.automation,
            students = core.students.sortedBy { it.name },
            batches = core.batches.sortedBy { it.name },
            admissions = core.admissions.sortedByDescending { it.createdAt?.seconds ?: 0L },
            feeRecords = core.fees.sortedByDescending { it.createdAt?.seconds ?: 0L },
            attendanceRecords = core.attendance,
            exams = secondary.exams.sortedByDescending { it.createdAt?.seconds ?: 0L },
            examResults = secondary.results.sortedByDescending { it.percentage },
            liveClasses = secondary.liveClasses.sortedByDescending { it.createdAt?.seconds ?: 0L },
            notifications = sortedNotifications,
            instituteProfile = secondary.profile,
            websiteCourses = webPref.courses,
            websiteTeachers = webPref.teachers,
            metrics = DashboardMetrics(
                totalStudents = core.students.size,
                totalParents = uniqueParents,
                totalBatches = core.batches.size,
                totalFeesCollected = collected,
                totalFeesPending = pending,
                attendancePercent = attPercent,
                presentTodayCount = latestRecords.count { it.status == "PRESENT" || it.status == "LATE" },
                absentTodayCount = latestRecords.count { it.status == "ABSENT" },
                avgExamPercent = avgExam,
                unreadNotifications = unread
            ),
            syncError = syncErr,
            statusBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SmartCoachingUiState(
            currentUserName = displayName,
            currentUserEmail = email
        )
    )

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearSyncError() {
        _syncError.value = null
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(language) }
    }

    fun switchPortal(role: UserRole) {
        viewModelScope.launch {
            prefs.setPreferredPortal(role)
            repository.switchActivePortal(uid, role)
                .onSuccess { _statusBanner.value = "Switched to ${role.name} Portal" }
                .onFailure { _statusBanner.value = "Failed to switch portal: ${it.localizedMessage}" }
        }
    }

    // --- Student CRUD ---
    fun registerOrUpdateStudent(
        existingId: String?,
        name: String,
        gradeClass: String,
        batch: BatchModel,
        phone: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String
    ) {
        viewModelScope.launch {
            repository.saveOrUpdateStudent(
                uid = uid,
                existingId = existingId,
                name = name,
                gradeClass = gradeClass,
                batch = batch,
                phone = phone,
                parentName = parentName,
                parentPhone = parentPhone,
                parentEmail = parentEmail
            ).onSuccess {
                _statusBanner.value = if (existingId == null) {
                    "Registered student ${name.trim()}"
                } else {
                    "Updated profile for ${name.trim()}"
                }
            }.onFailure { err ->
                _statusBanner.value = "Save failed: ${err.localizedMessage}"
            }
        }
    }

    fun deleteStudent(studentId: String) {
        viewModelScope.launch {
            repository.deleteStudent(uid, studentId)
                .onSuccess { _statusBanner.value = "Student record removed" }
                .onFailure { _statusBanner.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    // --- Online Admission ---
    fun submitAdmission(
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
    ) {
        viewModelScope.launch {
            repository.submitAdmission(
                uid = uid,
                studentName = studentName,
                gradeClass = gradeClass,
                batch = batch,
                phone = phone,
                parentName = parentName,
                parentPhone = parentPhone,
                parentEmail = parentEmail,
                admissionFee = admissionFee,
                paymentMode = paymentMode,
                autoSmsEnabled = uiState.value.automationSettings.autoSmsEnabled
            ).onSuccess { savedAdmission ->
                _statusBanner.value = "Admission Confirmed! Reg No: ${savedAdmission.registrationNumber}"
                onComplete(savedAdmission)
            }.onFailure { err ->
                _statusBanner.value = "Admission error: ${err.localizedMessage}"
            }
        }
    }

    // --- Batch Management ---
    fun createBatch(
        name: String,
        subject: String,
        timing: String,
        days: String,
        teacherName: String,
        teacherPhone: String,
        monthlyFee: Long,
        capacity: Long
    ) {
        viewModelScope.launch {
            repository.createBatch(
                uid = uid,
                name = name,
                subject = subject,
                timing = timing,
                days = days,
                teacherName = teacherName,
                teacherPhone = teacherPhone,
                monthlyFee = monthlyFee,
                capacity = capacity
            ).onSuccess {
                _statusBanner.value = "Batch \"$name\" created"
            }.onFailure {
                _statusBanner.value = "Batch creation failed: ${it.localizedMessage}"
            }
        }
    }

    fun sendBatchNotification(batch: BatchModel, title: String, message: String) {
        viewModelScope.launch {
            val batchStudents = uiState.value.students.filter { it.batchId == batch.id }
            repository.addNotification(
                uid = uid,
                title = "[${batch.name}] $title",
                message = "$message (Sent to ${batchStudents.size} students/parents)",
                category = "BATCH",
                recipientRole = "STUDENT",
                recipientPhone = batchStudents.firstOrNull()?.parentPhone ?: "",
                channel = "IN_APP"
            ).onSuccess {
                _statusBanner.value = "Batch notification sent to ${batch.name}"
            }
        }
    }

    // --- Fees & UPI ---
    fun createFeeInvoice(student: StudentModel, title: String, amount: Long, dueDate: String) {
        viewModelScope.launch {
            repository.createFeeInvoice(uid, student, title, amount, dueDate)
                .onSuccess { invNum -> _statusBanner.value = "Invoice $invNum created for ${student.name}" }
                .onFailure { _statusBanner.value = "Invoice failed: ${it.localizedMessage}" }
        }
    }

    fun completeFeePayment(fee: FeeRecordModel, method: String, transactionRef: String) {
        viewModelScope.launch {
            repository.completeFeePayment(
                uid = uid,
                fee = fee,
                method = method,
                transactionRef = transactionRef,
                autoSmsEnabled = uiState.value.automationSettings.autoSmsEnabled
            ).onSuccess { rcpNo ->
                _statusBanner.value = "Payment recorded! Receipt $rcpNo ready."
            }.onFailure {
                _statusBanner.value = "Payment update failed: ${it.localizedMessage}"
            }
        }
    }

    // --- Attendance ---
    fun saveDailyAttendance(
        batch: BatchModel,
        date: String,
        statusMap: Map<String, String>
    ) {
        viewModelScope.launch {
            val marker = uiState.value.currentUserName.ifBlank { "Admin" }
            val batchStudents = uiState.value.students.filter { it.batchId == batch.id }
            repository.saveDailyAttendance(
                uid = uid,
                batch = batch,
                date = date,
                students = batchStudents,
                statusMap = statusMap,
                markedBy = marker,
                autoAttendanceAlert = uiState.value.automationSettings.autoAttendanceAlertEnabled
            ).onSuccess { absentCount ->
                _statusBanner.value = "Attendance saved for ${batch.name} ($date). $absentCount absent alerts logged."
            }.onFailure {
                _statusBanner.value = "Attendance save failed: ${it.localizedMessage}"
            }
        }
    }

    // --- Exams & Results ---
    fun createExam(examName: String, batch: BatchModel, examDate: String, subjectsSpec: String) {
        viewModelScope.launch {
            repository.createExam(uid, examName, batch, examDate, subjectsSpec)
                .onSuccess { _statusBanner.value = "Exam \"$examName\" scheduled for ${batch.name}" }
                .onFailure { _statusBanner.value = "Exam creation failed: ${it.localizedMessage}" }
        }
    }

    fun saveExamResult(
        exam: ExamModel,
        student: StudentModel,
        subjectScores: List<Triple<String, Int, Int>>
    ) {
        viewModelScope.launch {
            repository.saveExamResult(
                uid = uid,
                exam = exam,
                student = student,
                subjectScores = subjectScores,
                autoResultNotify = uiState.value.automationSettings.autoResultNotifyEnabled
            ).onSuccess { grade ->
                _statusBanner.value = "Marksheet saved for ${student.name} ($grade)"
            }.onFailure {
                _statusBanner.value = "Result save failed: ${it.localizedMessage}"
            }
        }
    }

    fun rankForResult(result: ExamResultModel): Int {
        val sorted = uiState.value.examResults
            .filter { it.examId == result.examId }
            .sortedByDescending { it.percentage }
        val index = sorted.indexOfFirst { it.id == result.id }
        return if (index >= 0) index + 1 else 1
    }

    // --- Live & Recorded Classes ---
    fun addLiveClass(
        title: String,
        subject: String,
        batch: BatchModel,
        teacherName: String,
        scheduleDateTime: String,
        meetingLink: String,
        recorded: Boolean,
        durationMinutes: Long,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addLiveClass(
                uid = uid,
                title = title,
                subject = subject,
                batch = batch,
                teacherName = teacherName,
                scheduleDateTime = scheduleDateTime,
                meetingLink = meetingLink,
                recorded = recorded,
                durationMinutes = durationMinutes,
                notes = notes
            ).onSuccess {
                _statusBanner.value = if (recorded) "Recorded lecture added" else "Live class scheduled & students notified"
            }.onFailure {
                _statusBanner.value = "Class creation failed: ${it.localizedMessage}"
            }
        }
    }

    fun notifyClassReminder(liveClass: LiveClassModel) {
        viewModelScope.launch {
            repository.addNotification(
                uid = uid,
                title = "Class Reminder: ${liveClass.title}",
                message = "Join ${liveClass.batchName} (${liveClass.scheduleDateTime}) with ${liveClass.teacherName}. Link: ${liveClass.meetingLink}",
                category = "LIVE_CLASS",
                recipientRole = "STUDENT",
                recipientPhone = "",
                channel = "AUTO_ALERT"
            ).onSuccess {
                _statusBanner.value = "Class reminder sent to ${liveClass.batchName}"
            }
        }
    }

    // --- Website & Teacher Management ---
    fun updateInstituteProfile(profile: InstituteProfileModel) {
        viewModelScope.launch {
            repository.updateInstituteProfile(uid, profile)
                .onSuccess { _statusBanner.value = "Institute website info updated" }
                .onFailure { _statusBanner.value = "Update failed: ${it.localizedMessage}" }
        }
    }

    fun addWebsiteCourse(title: String, duration: String, feeText: String, highlights: String) {
        viewModelScope.launch {
            repository.addWebsiteCourse(uid, title, duration, feeText, highlights)
                .onSuccess { _statusBanner.value = "Course added to coaching website" }
        }
    }

    fun deleteWebsiteCourse(courseId: String) {
        viewModelScope.launch { repository.deleteWebsiteCourse(uid, courseId) }
    }

    fun addWebsiteTeacher(name: String, subject: String, qualification: String, experience: String, phone: String, email: String) {
        viewModelScope.launch {
            repository.addTeacher(uid, name, subject, qualification, experience, phone, email)
                .onSuccess { _statusBanner.value = "Teacher profile added" }
        }
    }

    fun deleteWebsiteTeacher(teacherId: String) {
        viewModelScope.launch {
            repository.deleteTeacher(uid, teacherId)
                .onSuccess { _statusBanner.value = "Teacher removed" }
        }
    }

    // --- Automation & Parent Messaging ---
    fun updateAutomationSettings(settings: AutomationSettings) {
        viewModelScope.launch {
            prefs.updateAutomationSettings(settings)
            _statusBanner.value = "Automation preferences updated"
        }
    }

    fun sendBulkFeeReminders() {
        viewModelScope.launch {
            val unpaid = uiState.value.feeRecords.filter { it.status != "PAID" }
            if (unpaid.isEmpty()) {
                _statusBanner.value = "All fees are paid! No reminders needed."
                return@launch
            }
            unpaid.forEach { fee ->
                repository.addNotification(
                    uid = uid,
                    title = "Fee Reminder: ${fee.studentName}",
                    message = "Dear Parent, ₹${fee.amount} for ${fee.title} (${fee.receiptNumber}) is due by ${fee.dueDate}. Pay easily via UPI in Smart Coaching App.",
                    category = "FEE",
                    recipientRole = "PARENT",
                    recipientPhone = fee.parentPhone,
                    channel = "AUTO_ALERT"
                )
            }
            _statusBanner.value = "Dispatched ${unpaid.size} automated fee reminders!"
        }
    }

    fun sendParentOrTeacherMessage(title: String, message: String, recipientRole: String, recipientPhone: String) {
        viewModelScope.launch {
            repository.addNotification(
                uid = uid,
                title = title,
                message = message,
                category = "PARENT_MSG",
                recipientRole = recipientRole,
                recipientPhone = recipientPhone,
                channel = "IN_APP"
            ).onSuccess {
                _statusBanner.value = "Message sent!"
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead(uid, uiState.value.notifications)
        }
    }

    private data class CoreDataBundle(
        val students: List<StudentModel>,
        val batches: List<BatchModel>,
        val admissions: List<AdmissionModel>,
        val fees: List<FeeRecordModel>,
        val attendance: List<AttendanceModel>
    )

    private data class SecondaryDataBundle(
        val exams: List<ExamModel>,
        val results: List<ExamResultModel>,
        val liveClasses: List<LiveClassModel>,
        val notifications: List<NotificationLogModel>,
        val profile: InstituteProfileModel?
    )

    private data class WebPrefBundle(
        val courses: List<WebsiteCourseModel>,
        val teachers: List<WebsiteTeacherModel>,
        val language: AppLanguage,
        val automation: AutomationSettings,
        val userProfile: UserProfileModel?
    )
}
