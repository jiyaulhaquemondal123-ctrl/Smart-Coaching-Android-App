package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    ADMIN,
    TEACHER,
    STUDENT,
    PARENT
}

@Keep
@IgnoreExtraProperties
data class UserProfileModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val activePortal: String = UserRole.ADMIN.name,
    val linkedStudentId: String = "",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InstituteProfileModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val instituteName: String = "",
    val tagline: String = "",
    val aboutText: String = "",
    val admissionInfo: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val address: String = "",
    val upiId: String = "",
    val upiMerchantName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BatchModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val subject: String = "",
    val timing: String = "",
    val days: String = "",
    val teacherName: String = "",
    val teacherPhone: String = "",
    val monthlyFee: Long = 0L,
    val capacity: Long = 40L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentCode: String = "",
    val name: String = "",
    val gradeClass: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val phone: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val parentEmail: String = "",
    val admissionRegNo: String = "",
    val admissionDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdmissionModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val registrationNumber: String = "",
    val studentName: String = "",
    val gradeClass: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val phone: String = "",
    val parentName: String = "",
    val parentPhone: String = "",
    val parentEmail: String = "",
    val admissionFee: Long = 0L,
    val paymentMode: String = "UPI",
    val status: String = "CONFIRMED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FeeRecordModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val parentPhone: String = "",
    val batchName: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val status: String = "UNPAID",
    val paymentMethod: String = "PENDING",
    val transactionId: String = "",
    val receiptNumber: String = "",
    val dueDate: String = "",
    val paidAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val parentPhone: String = "",
    val date: String = "",
    val status: String = "PRESENT",
    val markedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examName: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val examDate: String = "",
    val subjectsSpec: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamResultModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val examId: String = "",
    val examName: String = "",
    val studentId: String = "",
    val studentCode: String = "",
    val studentName: String = "",
    val batchName: String = "",
    val subjectScoresSpec: String = "",
    val obtainedMarks: Long = 0L,
    val totalMaxMarks: Long = 100L,
    val percentage: Double = 0.0,
    val grade: String = "A",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveClassModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val batchId: String = "",
    val batchName: String = "",
    val teacherName: String = "",
    val scheduleDateTime: String = "",
    val meetingLink: String = "",
    val recorded: Boolean = false,
    val durationMinutes: Long = 60L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationLogModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "IN_APP",
    val recipientRole: String = "PARENT",
    val recipientPhone: String = "",
    val channel: String = "IN_APP",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebsiteCourseModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val duration: String = "",
    val feeText: String = "",
    val highlights: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebsiteTeacherModel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val subject: String = "",
    val qualification: String = "",
    val experience: String = "",
    val phone: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
