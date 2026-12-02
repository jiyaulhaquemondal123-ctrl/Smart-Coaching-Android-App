package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        uid: String,
        collectionName: String
    ): Flow<List<T>> {
        val path = "users/$uid/$collectionName"
        return userDoc(uid).collection(collectionName)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exToLog = firestoreError ?: (error as? Exception)
                if (exToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserProfile(uid: String): Flow<UserProfileModel?> {
        val path = "users/$uid"
        return userDoc(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(UserProfileModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exToLog = firestoreError ?: (error as? Exception)
                if (exToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    fun observeInstituteProfile(uid: String): Flow<InstituteProfileModel?> =
        observeSubcollection<InstituteProfileModel>(uid, "institute").map { it.firstOrNull() }

    fun observeBatches(uid: String): Flow<List<BatchModel>> =
        observeSubcollection(uid, "batches")

    fun observeStudents(uid: String): Flow<List<StudentModel>> =
        observeSubcollection(uid, "students")

    fun observeAdmissions(uid: String): Flow<List<AdmissionModel>> =
        observeSubcollection(uid, "admissions")

    fun observeFeeRecords(uid: String): Flow<List<FeeRecordModel>> =
        observeSubcollection(uid, "fees")

    fun observeAttendance(uid: String): Flow<List<AttendanceModel>> =
        observeSubcollection(uid, "attendance")

    fun observeExams(uid: String): Flow<List<ExamModel>> =
        observeSubcollection(uid, "exams")

    fun observeExamResults(uid: String): Flow<List<ExamResultModel>> =
        observeSubcollection(uid, "examResults")

    fun observeLiveClasses(uid: String): Flow<List<LiveClassModel>> =
        observeSubcollection(uid, "liveClasses")

    fun observeNotifications(uid: String): Flow<List<NotificationLogModel>> =
        observeSubcollection(uid, "notifications")

    fun observeCourses(uid: String): Flow<List<WebsiteCourseModel>> =
        observeSubcollection(uid, "courses")

    fun observeTeachers(uid: String): Flow<List<WebsiteTeacherModel>> =
        observeSubcollection(uid, "teachers")

    suspend fun switchActivePortal(uid: String, portal: UserRole): Result<Unit> {
        val path = "users/$uid"
        return try {
            requireUserId(uid)
            userDoc(uid).update(
                mapOf(
                    "activePortal" to portal.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureWorkspaceSeeded(
        uid: String,
        displayName: String,
        email: String,
        preferredPortal: UserRole
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            requireUserId(uid)
            val snap = userDoc(uid).get().await()
            val alreadySeeded = snap.exists() && (snap.getBoolean("seeded") == true)
            if (!snap.exists()) {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.ifBlank { "Coaching Director" }.take(100),
                        "email" to email.take(150),
                        "activePortal" to preferredPortal.name,
                        "linkedStudentId" to "st_aarav",
                        "seeded" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (snap.getString("activePortal") != preferredPortal.name) {
                userDoc(uid).update(
                    mapOf(
                        "activePortal" to preferredPortal.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!alreadySeeded) {
                seedStarterWorkspace(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedStarterWorkspace(uid: String) {
        val root = userDoc(uid)
        val batch = db.batch()

        batch.set(
            root.collection("institute").document("info"),
            mapOf(
                "userId" to uid,
                "instituteName" to "Apex Smart Coaching Academy",
                "tagline" to "Excellence in Science, Commerce & Competitive Exams",
                "aboutText" to "Empowering Class 9-12, JEE, NEET & Foundation scholars with concept mastery, real-time Firestore analytics, and caring mentorship.",
                "admissionInfo" to "Admissions Open for 2026-27 Academic Session. Scholarship test every Sunday at 10:00 AM.",
                "contactPhone" to "+91 98300 45120",
                "contactEmail" to "admissions@apexsmartcoaching.in",
                "address" to "24 Knowledge Park, Salt Lake Sector V, Kolkata 700091",
                "upiId" to "apexcoaching@okicici",
                "upiMerchantName" to "Apex Smart Coaching",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Courses
        batch.set(
            root.collection("courses").document("course_jee"),
            mapOf(
                "userId" to uid,
                "title" to "Class 12 Science + JEE/NEET",
                "duration" to "12 Months • 5 Days/Week",
                "feeText" to "₹3,500 / month",
                "highlights" to "Physics, Chemistry, Mathematics & Biology • Weekly Mock Tests",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("courses").document("course_found"),
            mapOf(
                "userId" to uid,
                "title" to "Class 10 Board Foundation",
                "duration" to "10 Months • 4 Days/Week",
                "feeText" to "₹2,400 / month",
                "highlights" to "Mathematics, Science & English • Doubt Clearing Labs",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Teachers
        batch.set(
            root.collection("teachers").document("t_anirban"),
            mapOf(
                "userId" to uid,
                "name" to "Dr. Anirban Sen",
                "subject" to "Physics & Mechanics",
                "qualification" to "Ph.D. Physics, IIT Kharagpur",
                "experience" to "11+ Years Teaching",
                "phone" to "+91 98311 22014",
                "email" to "anirban.sen@apexsmartcoaching.in",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("teachers").document("t_priya"),
            mapOf(
                "userId" to uid,
                "name" to "Prof. Priya Chatterjee",
                "subject" to "Mathematics",
                "qualification" to "M.Sc. Applied Mathematics",
                "experience" to "9+ Years Teaching",
                "phone" to "+91 98311 33098",
                "email" to "priya.c@apexsmartcoaching.in",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("teachers").document("t_rajesh"),
            mapOf(
                "userId" to uid,
                "name" to "Mr. Rajesh Verma",
                "subject" to "Chemistry & Organic Labs",
                "qualification" to "M.Tech Chemical Engg",
                "experience" to "8+ Years Teaching",
                "phone" to "+91 98311 44120",
                "email" to "rajesh.v@apexsmartcoaching.in",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Batches
        batch.set(
            root.collection("batches").document("batch_alpha"),
            mapOf(
                "userId" to uid,
                "name" to "Alpha XII Science",
                "subject" to "Physics, Chemistry & Maths",
                "timing" to "04:00 PM - 06:00 PM",
                "days" to "Mon, Wed, Fri, Sat",
                "teacherName" to "Dr. Anirban Sen",
                "teacherPhone" to "+91 98311 22014",
                "monthlyFee" to 3500L,
                "capacity" to 40L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("batches").document("batch_spark"),
            mapOf(
                "userId" to uid,
                "name" to "Spark X Foundation",
                "subject" to "Science & Mathematics",
                "timing" to "05:30 PM - 07:00 PM",
                "days" to "Tue, Thu, Sat",
                "teacherName" to "Prof. Priya Chatterjee",
                "teacherPhone" to "+91 98311 33098",
                "monthlyFee" to 2400L,
                "capacity" to 35L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Students
        batch.set(
            root.collection("students").document("st_aarav"),
            mapOf(
                "userId" to uid,
                "studentCode" to "SCM-2026-101",
                "name" to "Aarav Mukherjee",
                "gradeClass" to "Class 12",
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "phone" to "+91 90071 11201",
                "parentName" to "Subhashish Mukherjee",
                "parentPhone" to "+91 98301 55101",
                "parentEmail" to "subhashish.m@example.com",
                "admissionRegNo" to "REG-2026-1001",
                "admissionDate" to "2026-04-05",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("students").document("st_riya"),
            mapOf(
                "userId" to uid,
                "studentCode" to "SCM-2026-102",
                "name" to "Riya Sharma",
                "gradeClass" to "Class 12",
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "phone" to "+91 90071 11202",
                "parentName" to "Vikram Sharma",
                "parentPhone" to "+91 98301 55102",
                "parentEmail" to "vikram.sharma@example.com",
                "admissionRegNo" to "REG-2026-1002",
                "admissionDate" to "2026-04-08",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("students").document("st_tanmoy"),
            mapOf(
                "userId" to uid,
                "studentCode" to "SCM-2026-103",
                "name" to "Tanmoy Das",
                "gradeClass" to "Class 10",
                "batchId" to "batch_spark",
                "batchName" to "Spark X Foundation",
                "phone" to "+91 90071 11203",
                "parentName" to "Debashis Das",
                "parentPhone" to "+91 98301 55103",
                "parentEmail" to "debashis.das@example.com",
                "admissionRegNo" to "REG-2026-1003",
                "admissionDate" to "2026-04-12",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Admissions
        batch.set(
            root.collection("admissions").document("adm_1001"),
            mapOf(
                "userId" to uid,
                "registrationNumber" to "REG-2026-1001",
                "studentName" to "Aarav Mukherjee",
                "gradeClass" to "Class 12",
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "phone" to "+91 90071 11201",
                "parentName" to "Subhashish Mukherjee",
                "parentPhone" to "+91 98301 55101",
                "parentEmail" to "subhashish.m@example.com",
                "admissionFee" to 5000L,
                "paymentMode" to "UPI",
                "status" to "CONFIRMED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Fees
        val nowMs = System.currentTimeMillis()
        batch.set(
            root.collection("fees").document("fee_nov_aarav"),
            mapOf(
                "userId" to uid,
                "studentId" to "st_aarav",
                "studentCode" to "SCM-2026-101",
                "studentName" to "Aarav Mukherjee",
                "parentPhone" to "+91 98301 55101",
                "batchName" to "Alpha XII Science",
                "title" to "November Tuition Fee",
                "amount" to 3500L,
                "status" to "PAID",
                "paymentMethod" to "UPI",
                "transactionId" to "UPI4291087421",
                "receiptNumber" to "RCP-2026-881",
                "dueDate" to "2026-11-10",
                "paidAtMillis" to nowMs - 86400000L * 5,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("fees").document("fee_dec_aarav"),
            mapOf(
                "userId" to uid,
                "studentId" to "st_aarav",
                "studentCode" to "SCM-2026-101",
                "studentName" to "Aarav Mukherjee",
                "parentPhone" to "+91 98301 55101",
                "batchName" to "Alpha XII Science",
                "title" to "December Tuition Fee",
                "amount" to 3500L,
                "status" to "UNPAID",
                "paymentMethod" to "PENDING",
                "transactionId" to "",
                "receiptNumber" to "INV-2026-904",
                "dueDate" to "2026-12-10",
                "paidAtMillis" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("fees").document("fee_dec_riya"),
            mapOf(
                "userId" to uid,
                "studentId" to "st_riya",
                "studentCode" to "SCM-2026-102",
                "studentName" to "Riya Sharma",
                "parentPhone" to "+91 98301 55102",
                "batchName" to "Alpha XII Science",
                "title" to "December Tuition Fee",
                "amount" to 3500L,
                "status" to "PAID",
                "paymentMethod" to "UPI",
                "transactionId" to "UPI4291099210",
                "receiptNumber" to "RCP-2026-892",
                "dueDate" to "2026-12-10",
                "paidAtMillis" to nowMs - 86400000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Attendance
        batch.set(
            root.collection("attendance").document("batch_alpha_2026-11-30_st_aarav"),
            mapOf(
                "userId" to uid,
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "studentId" to "st_aarav",
                "studentName" to "Aarav Mukherjee",
                "parentPhone" to "+91 98301 55101",
                "date" to "2026-11-30",
                "status" to "PRESENT",
                "markedBy" to "Dr. Anirban Sen",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("attendance").document("batch_alpha_2026-11-30_st_riya"),
            mapOf(
                "userId" to uid,
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "studentId" to "st_riya",
                "studentName" to "Riya Sharma",
                "parentPhone" to "+91 98301 55102",
                "date" to "2026-11-30",
                "status" to "ABSENT",
                "markedBy" to "Dr. Anirban Sen",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Exams & Results
        batch.set(
            root.collection("exams").document("exam_ut3"),
            mapOf(
                "userId" to uid,
                "examName" to "Unit Test III - Term 2",
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "examDate" to "2026-11-25",
                "subjectsSpec" to "Physics:100|Chemistry:100|Mathematics:100",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("examResults").document("res_ut3_aarav"),
            mapOf(
                "userId" to uid,
                "examId" to "exam_ut3",
                "examName" to "Unit Test III - Term 2",
                "studentId" to "st_aarav",
                "studentCode" to "SCM-2026-101",
                "studentName" to "Aarav Mukherjee",
                "batchName" to "Alpha XII Science",
                "subjectScoresSpec" to "Physics:92/100|Chemistry:86/100|Mathematics:95/100",
                "obtainedMarks" to 273L,
                "totalMaxMarks" to 300L,
                "percentage" to 91.0,
                "grade" to "A+",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("examResults").document("res_ut3_riya"),
            mapOf(
                "userId" to uid,
                "examId" to "exam_ut3",
                "examName" to "Unit Test III - Term 2",
                "studentId" to "st_riya",
                "studentCode" to "SCM-2026-102",
                "studentName" to "Riya Sharma",
                "batchName" to "Alpha XII Science",
                "subjectScoresSpec" to "Physics:84/100|Chemistry:89/100|Mathematics:82/100",
                "obtainedMarks" to 255L,
                "totalMaxMarks" to 300L,
                "percentage" to 85.0,
                "grade" to "A",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Live & Recorded Classes
        batch.set(
            root.collection("liveClasses").document("lc_1"),
            mapOf(
                "userId" to uid,
                "title" to "Electrostatics & Gauss Law Doubt Session",
                "subject" to "Physics",
                "batchId" to "batch_alpha",
                "batchName" to "Alpha XII Science",
                "teacherName" to "Dr. Anirban Sen",
                "scheduleDateTime" to "Today • 04:00 PM",
                "meetingLink" to "https://meet.google.com/abc-defg-hij",
                "recorded" to false,
                "durationMinutes" to 60L,
                "notes" to "Bring NCERT Chapter 1 & DPP-4 questions.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            root.collection("liveClasses").document("lc_2"),
            mapOf(
                "userId" to uid,
                "title" to "Recorded: Quadratic Equations Masterclass",
                "subject" to "Mathematics",
                "batchId" to "batch_spark",
                "batchName" to "Spark X Foundation",
                "teacherName" to "Prof. Priya Chatterjee",
                "scheduleDateTime" to "Recorded • 28 Nov",
                "meetingLink" to "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                "recorded" to true,
                "durationMinutes" to 52L,
                "notes" to "Full board exam revision recording.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Notification Log
        batch.set(
            root.collection("notifications").document("notif_welcome"),
            mapOf(
                "userId" to uid,
                "title" to "Cloud Sync Active",
                "message" to "Smart Coaching workspace synchronized with Firebase Firestore.",
                "category" to "AUTOMATION",
                "recipientRole" to "ADMIN",
                "recipientPhone" to "",
                "channel" to "IN_APP",
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.update(
            root,
            mapOf(
                "seeded" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit().await()
    }

    // --- CRUD Operations ---

    suspend fun saveOrUpdateStudent(
        uid: String,
        existingId: String?,
        name: String,
        gradeClass: String,
        batch: BatchModel,
        phone: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String
    ): Result<String> {
        val col = userDoc(uid).collection("students")
        val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
        return try {
            requireUserId(uid)
            require(name.isNotBlank() && parentName.isNotBlank() && parentPhone.isNotBlank())
            if (existingId.isNullOrBlank()) {
                val suffix = (100 + (System.currentTimeMillis() % 899)).toInt()
                val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "studentCode" to "SCM-2026-$suffix",
                        "name" to name.trim().take(100),
                        "gradeClass" to gradeClass.trim().take(40),
                        "batchId" to batch.id,
                        "batchName" to batch.name.take(100),
                        "phone" to phone.trim().take(40),
                        "parentName" to parentName.trim().take(100),
                        "parentPhone" to parentPhone.trim().take(40),
                        "parentEmail" to parentEmail.trim().take(120),
                        "admissionRegNo" to "REG-2026-$suffix",
                        "admissionDate" to today,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to name.trim().take(100),
                        "gradeClass" to gradeClass.trim().take(40),
                        "batchId" to batch.id,
                        "batchName" to batch.name.take(100),
                        "phone" to phone.trim().take(40),
                        "parentName" to parentName.trim().take(100),
                        "parentPhone" to parentPhone.trim().take(40),
                        "parentEmail" to parentEmail.trim().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(uid: String, studentId: String): Result<Unit> {
        val docRef = userDoc(uid).collection("students").document(studentId)
        return try {
            requireUserId(uid)
            require(studentId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitAdmission(
        uid: String,
        studentName: String,
        gradeClass: String,
        batch: BatchModel,
        phone: String,
        parentName: String,
        parentPhone: String,
        parentEmail: String,
        admissionFee: Long,
        paymentMode: String,
        autoSmsEnabled: Boolean
    ): Result<AdmissionModel> {
        val root = userDoc(uid)
        val admRef = root.collection("admissions").document()
        return try {
            requireUserId(uid)
            val rand = (1000 + (System.currentTimeMillis() % 8999)).toInt()
            val regNo = "REG-2026-$rand"
            val studentCode = "SCM-2026-${rand % 900 + 100}"
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

            val studentRef = root.collection("students").document()
            val feeRef = root.collection("fees").document()
            val writeBatch = db.batch()

            writeBatch.set(
                admRef,
                mapOf(
                    "userId" to uid,
                    "registrationNumber" to regNo,
                    "studentName" to studentName.trim().take(100),
                    "gradeClass" to gradeClass.trim().take(40),
                    "batchId" to batch.id,
                    "batchName" to batch.name.take(100),
                    "phone" to phone.trim().take(40),
                    "parentName" to parentName.trim().take(100),
                    "parentPhone" to parentPhone.trim().take(40),
                    "parentEmail" to parentEmail.trim().take(120),
                    "admissionFee" to admissionFee.coerceAtLeast(0L),
                    "paymentMode" to paymentMode.take(30),
                    "status" to "CONFIRMED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            writeBatch.set(
                studentRef,
                mapOf(
                    "userId" to uid,
                    "studentCode" to studentCode,
                    "name" to studentName.trim().take(100),
                    "gradeClass" to gradeClass.trim().take(40),
                    "batchId" to batch.id,
                    "batchName" to batch.name.take(100),
                    "phone" to phone.trim().take(40),
                    "parentName" to parentName.trim().take(100),
                    "parentPhone" to parentPhone.trim().take(40),
                    "parentEmail" to parentEmail.trim().take(120),
                    "admissionRegNo" to regNo,
                    "admissionDate" to today,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            writeBatch.set(
                feeRef,
                mapOf(
                    "userId" to uid,
                    "studentId" to studentRef.id,
                    "studentCode" to studentCode,
                    "studentName" to studentName.trim().take(100),
                    "parentPhone" to parentPhone.trim().take(40),
                    "batchName" to batch.name.take(100),
                    "title" to "Admission & Registration Fee",
                    "amount" to admissionFee.coerceAtLeast(0L),
                    "status" to "PAID",
                    "paymentMethod" to paymentMode.take(30),
                    "transactionId" to "ADM$rand",
                    "receiptNumber" to "RCP-ADM-$rand",
                    "dueDate" to today,
                    "paidAtMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (autoSmsEnabled) {
                val notifRef = root.collection("notifications").document()
                writeBatch.set(
                    notifRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "Admission Confirmed ($regNo)",
                        "message" to "Welcome ${studentName.trim()} to ${batch.name}. Receipt RCP-ADM-$rand generated.",
                        "category" to "AUTOMATION",
                        "recipientRole" to "PARENT",
                        "recipientPhone" to parentPhone.trim().take(40),
                        "channel" to "AUTO_ALERT",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            writeBatch.commit().await()

            Result.success(
                AdmissionModel(
                    id = admRef.id,
                    userId = uid,
                    registrationNumber = regNo,
                    studentName = studentName.trim(),
                    gradeClass = gradeClass.trim(),
                    batchId = batch.id,
                    batchName = batch.name,
                    phone = phone.trim(),
                    parentName = parentName.trim(),
                    parentPhone = parentPhone.trim(),
                    parentEmail = parentEmail.trim(),
                    admissionFee = admissionFee,
                    paymentMode = paymentMode,
                    status = "CONFIRMED"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, admRef.path)
            Result.failure(e)
        }
    }

    suspend fun createBatch(
        uid: String,
        name: String,
        subject: String,
        timing: String,
        days: String,
        teacherName: String,
        teacherPhone: String,
        monthlyFee: Long,
        capacity: Long
    ): Result<Unit> {
        val docRef = userDoc(uid).collection("batches").document()
        return try {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(100),
                    "subject" to subject.trim().take(150),
                    "timing" to timing.trim().take(100),
                    "days" to days.trim().take(100),
                    "teacherName" to teacherName.trim().take(100),
                    "teacherPhone" to teacherPhone.trim().take(40),
                    "monthlyFee" to monthlyFee.coerceIn(0L, 1000000L),
                    "capacity" to capacity.coerceIn(1L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createFeeInvoice(
        uid: String,
        student: StudentModel,
        title: String,
        amount: Long,
        dueDate: String
    ): Result<String> {
        val docRef = userDoc(uid).collection("fees").document()
        return try {
            requireUserId(uid)
            val invNum = "INV-2026-${(100 + System.currentTimeMillis() % 899).toInt()}"
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "studentId" to student.id,
                    "studentCode" to student.studentCode,
                    "studentName" to student.name,
                    "parentPhone" to student.parentPhone,
                    "batchName" to student.batchName,
                    "title" to title.trim().take(120),
                    "amount" to amount.coerceIn(0L, 1000000L),
                    "status" to "UNPAID",
                    "paymentMethod" to "PENDING",
                    "transactionId" to "",
                    "receiptNumber" to invNum,
                    "dueDate" to dueDate.trim().take(30),
                    "paidAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(invNum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun completeFeePayment(
        uid: String,
        fee: FeeRecordModel,
        method: String,
        transactionRef: String,
        autoSmsEnabled: Boolean
    ): Result<String> {
        val docRef = userDoc(uid).collection("fees").document(fee.id)
        return try {
            requireUserId(uid)
            val rcpNo = fee.receiptNumber.replace("INV", "RCP")
            val finalTxn = transactionRef.ifBlank { "UPI${System.currentTimeMillis().toString().takeLast(8)}" }
            docRef.update(
                mapOf(
                    "status" to "PAID",
                    "paymentMethod" to method.take(30),
                    "transactionId" to finalTxn.take(100),
                    "receiptNumber" to rcpNo.take(60),
                    "paidAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            addNotification(
                uid = uid,
                title = "Fee Payment Received (₹${fee.amount})",
                message = "${fee.studentName} paid ${fee.title} via $method. Receipt: $rcpNo",
                category = "FEE",
                recipientRole = "PARENT",
                recipientPhone = fee.parentPhone,
                channel = if (autoSmsEnabled) "AUTO_ALERT" else "IN_APP"
            )
            Result.success(rcpNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveDailyAttendance(
        uid: String,
        batch: BatchModel,
        date: String,
        students: List<StudentModel>,
        statusMap: Map<String, String>,
        markedBy: String,
        autoAttendanceAlert: Boolean
    ): Result<Int> {
        val colPath = "users/$uid/attendance"
        return try {
            requireUserId(uid)
            val safeDate = date.replace(Regex("[^a-zA-Z0-9_\\-]"), "-")
            val root = userDoc(uid)
            var absentCount = 0

            students.forEach { st ->
                val status = statusMap[st.id] ?: "PRESENT"
                if (status == "ABSENT") absentCount++
                val docId = "${batch.id}_${safeDate}_${st.id}".take(120)
                val docRef = root.collection("attendance").document(docId)
                val existing = docRef.get().await()
                if (existing.exists()) {
                    docRef.update(
                        mapOf(
                            "status" to status,
                            "markedBy" to markedBy.take(100),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "batchId" to batch.id,
                            "batchName" to batch.name,
                            "studentId" to st.id,
                            "studentName" to st.name,
                            "parentPhone" to st.parentPhone,
                            "date" to date.take(20),
                            "status" to status,
                            "markedBy" to markedBy.take(100),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (status == "ABSENT" && autoAttendanceAlert) {
                    addNotification(
                        uid = uid,
                        title = "Absence Alert: ${st.name}",
                        message = "${st.name} was marked ABSENT in ${batch.name} on $date.",
                        category = "ATTENDANCE",
                        recipientRole = "PARENT",
                        recipientPhone = st.parentPhone,
                        channel = "AUTO_ALERT"
                    )
                }
            }
            Result.success(absentCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun createExam(
        uid: String,
        examName: String,
        batch: BatchModel,
        examDate: String,
        subjectsSpec: String
    ): Result<Unit> {
        val docRef = userDoc(uid).collection("exams").document()
        return try {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "examName" to examName.trim().take(120),
                    "batchId" to batch.id,
                    "batchName" to batch.name,
                    "examDate" to examDate.trim().take(30),
                    "subjectsSpec" to subjectsSpec.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExamResult(
        uid: String,
        exam: ExamModel,
        student: StudentModel,
        subjectScores: List<Triple<String, Int, Int>>,
        autoResultNotify: Boolean
    ): Result<String> {
        val docId = "${exam.id}_${student.id}".take(120)
        val docRef = userDoc(uid).collection("examResults").document(docId)
        return try {
            requireUserId(uid)
            val totalObtained = subjectScores.sumOf { it.second }.toLong()
            val totalMax = subjectScores.sumOf { it.third }.coerceAtLeast(1).toLong()
            val pct = (totalObtained.toDouble() / totalMax.toDouble()) * 100.0
            val grade = when {
                pct >= 90 -> "A+"
                pct >= 80 -> "A"
                pct >= 70 -> "B+"
                pct >= 60 -> "B"
                pct >= 50 -> "C"
                pct >= 40 -> "D"
                else -> "F"
            }
            val spec = subjectScores.joinToString("|") { "${it.first}:${it.second}/${it.third}" }
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "subjectScoresSpec" to spec.take(600),
                        "obtainedMarks" to totalObtained,
                        "totalMaxMarks" to totalMax,
                        "percentage" to pct,
                        "grade" to grade,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "examId" to exam.id,
                        "examName" to exam.examName,
                        "studentId" to student.id,
                        "studentCode" to student.studentCode,
                        "studentName" to student.name,
                        "batchName" to exam.batchName,
                        "subjectScoresSpec" to spec.take(600),
                        "obtainedMarks" to totalObtained,
                        "totalMaxMarks" to totalMax,
                        "percentage" to pct,
                        "grade" to grade,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (autoResultNotify) {
                addNotification(
                    uid = uid,
                    title = "Result Published: ${exam.examName}",
                    message = "${student.name} scored $totalObtained/$totalMax (${String.format(java.util.Locale.US, "%.1f", pct)}%, Grade $grade).",
                    category = "RESULT",
                    recipientRole = "PARENT",
                    recipientPhone = student.parentPhone,
                    channel = "AUTO_ALERT"
                )
            }
            Result.success(grade)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addLiveClass(
        uid: String,
        title: String,
        subject: String,
        batch: BatchModel,
        teacherName: String,
        scheduleDateTime: String,
        meetingLink: String,
        recorded: Boolean,
        durationMinutes: Long,
        notes: String
    ): Result<Unit> {
        val docRef = userDoc(uid).collection("liveClasses").document()
        return try {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(150),
                    "subject" to subject.trim().take(100),
                    "batchId" to batch.id,
                    "batchName" to batch.name,
                    "teacherName" to teacherName.trim().take(100),
                    "scheduleDateTime" to scheduleDateTime.trim().take(100),
                    "meetingLink" to meetingLink.trim().take(400),
                    "recorded" to recorded,
                    "durationMinutes" to durationMinutes.coerceIn(1L, 600L),
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotification(
                uid = uid,
                title = if (recorded) "New Recorded Lecture: $title" else "Live Class Scheduled: $title",
                message = "${batch.name} • $scheduleDateTime • $teacherName",
                category = "LIVE_CLASS",
                recipientRole = "STUDENT",
                recipientPhone = "",
                channel = "IN_APP"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addNotification(
        uid: String,
        title: String,
        message: String,
        category: String,
        recipientRole: String,
        recipientPhone: String,
        channel: String
    ): Result<Unit> {
        val docRef = userDoc(uid).collection("notifications").document()
        return try {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(150),
                    "message" to message.trim().take(600),
                    "category" to category.take(40),
                    "recipientRole" to recipientRole.take(30),
                    "recipientPhone" to recipientPhone.trim().take(40),
                    "channel" to channel.take(30),
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(uid: String, notifications: List<NotificationLogModel>): Result<Unit> {
        val path = "users/$uid/notifications"
        return try {
            requireUserId(uid)
            val unread = notifications.filter { !it.readFlag && it.id.isNotBlank() }
            if (unread.isEmpty()) return Result.success(Unit)
            val writeBatch = db.batch()
            unread.forEach { n ->
                writeBatch.update(
                    userDoc(uid).collection("notifications").document(n.id),
                    mapOf("readFlag" to true, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            writeBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInstituteProfile(uid: String, profile: InstituteProfileModel): Result<Unit> {
        val docRef = userDoc(uid).collection("institute").document("info")
        return try {
            requireUserId(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "instituteName" to profile.instituteName.trim().take(120),
                        "tagline" to profile.tagline.trim().take(200),
                        "aboutText" to profile.aboutText.trim().take(1000),
                        "admissionInfo" to profile.admissionInfo.trim().take(1000),
                        "contactPhone" to profile.contactPhone.trim().take(40),
                        "contactEmail" to profile.contactEmail.trim().take(120),
                        "address" to profile.address.trim().take(250),
                        "upiId" to profile.upiId.trim().take(100),
                        "upiMerchantName" to profile.upiMerchantName.trim().take(100),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "instituteName" to profile.instituteName.trim().take(120),
                        "tagline" to profile.tagline.trim().take(200),
                        "aboutText" to profile.aboutText.trim().take(1000),
                        "admissionInfo" to profile.admissionInfo.trim().take(1000),
                        "contactPhone" to profile.contactPhone.trim().take(40),
                        "contactEmail" to profile.contactEmail.trim().take(120),
                        "address" to profile.address.trim().take(250),
                        "upiId" to profile.upiId.trim().take(100),
                        "upiMerchantName" to profile.upiMerchantName.trim().take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addWebsiteCourse(uid: String, title: String, duration: String, feeText: String, highlights: String): Result<Unit> {
        val docRef = userDoc(uid).collection("courses").document()
        return try {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(120),
                    "duration" to duration.trim().take(100),
                    "feeText" to feeText.trim().take(60),
                    "highlights" to highlights.trim().take(400),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWebsiteCourse(uid: String, courseId: String): Result<Unit> {
        val docRef = userDoc(uid).collection("courses").document(courseId)
        return try {
            requireUserId(uid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addTeacher(uid: String, name: String, subject: String, qualification: String, experience: String, phone: String, email: String): Result<Unit> {
        val docRef = userDoc(uid).collection("teachers").document()
        return try {
            requireUserId(uid)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(100),
                    "subject" to subject.trim().take(100),
                    "qualification" to qualification.trim().take(150),
                    "experience" to experience.trim().take(80),
                    "phone" to phone.trim().take(40),
                    "email" to email.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(uid: String, teacherId: String): Result<Unit> {
        val docRef = userDoc(uid).collection("teachers").document(teacherId)
        return try {
            requireUserId(uid)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
