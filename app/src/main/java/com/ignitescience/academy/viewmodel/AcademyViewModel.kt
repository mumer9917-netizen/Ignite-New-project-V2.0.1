package com.ignitescience.academy.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ignitescience.academy.IgniteAcademyApp
import com.ignitescience.academy.data.backup.BackupSummary
import com.ignitescience.academy.data.entity.AcademyProfileEntity
import com.ignitescience.academy.data.entity.AttendanceEntity
import com.ignitescience.academy.data.entity.AttendanceStatus
import com.ignitescience.academy.data.entity.ClassSubjectTemplateEntity
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.data.entity.ExamMarkEntity
import com.ignitescience.academy.data.entity.ExamRemarkEntity
import com.ignitescience.academy.data.entity.ExamSubjectEntity
import com.ignitescience.academy.data.entity.ExamType
import com.ignitescience.academy.data.entity.FeePaymentEntity
import com.ignitescience.academy.data.entity.NoticeCategory
import com.ignitescience.academy.data.entity.NoticeEntity
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.data.entity.StudyPlanEntity
import com.ignitescience.academy.data.entity.StudyPlanPeriod
import com.ignitescience.academy.data.entity.TaskPriority
import com.ignitescience.academy.data.entity.TimetableEntryEntity
import com.ignitescience.academy.data.entity.UserAccountEntity
import com.ignitescience.academy.data.entity.UserRole
import com.ignitescience.academy.data.pdf.PdfReportGenerator
import com.ignitescience.academy.data.prefs.AcademySettings
import com.ignitescience.academy.data.security.PasswordHasher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AuthStage {
    SPLASH, FIRST_RUN_SETUP, LOCKED, UNLOCKED
}

data class TopPerformer(
    val student: StudentEntity,
    val averagePct: Double
)

data class SubjectAverage(
    val subjectName: String,
    val averagePct: Double
)

data class StudentPerformanceReport(
    val attendancePct: Double,
    val averageExamPct: Double,
    val subjectAverages: List<SubjectAverage>,
    val strengths: List<String>,
    val improvementAreas: List<String>,
    val monthlySummaries: List<Pair<String, Double>>
)

data class AcademyUiState(
    val authStage: AuthStage = AuthStage.SPLASH,
    val settings: AcademySettings = AcademySettings(),
    val academyProfiles: List<AcademyProfileEntity> = listOf(AcademyProfileEntity(id = 1L)),
    val activeAcademy: AcademyProfileEntity = AcademyProfileEntity(id = 1L),
    val allStudentCodes: Set<String> = emptySet(),
    val maxStudentId: Long = 0L,
    val students: List<StudentEntity> = emptyList(),
    val attendance: List<AttendanceEntity> = emptyList(),
    val fees: List<FeePaymentEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val subjects: List<ExamSubjectEntity> = emptyList(),
    val marks: List<ExamMarkEntity> = emptyList(),
    val remarks: List<ExamRemarkEntity> = emptyList(),
    val classSubjects: List<ClassSubjectTemplateEntity> = emptyList(),
    val studyPlans: List<StudyPlanEntity> = emptyList(),
    val timetable: List<TimetableEntryEntity> = emptyList(),
    val notices: List<NoticeEntity> = emptyList(),
    val users: List<UserAccountEntity> = emptyList(),
    val feedbackMessage: String? = null,
    val isError: Boolean = false,
    val pendingRestoreJson: String? = null,
    val pendingRestoreSummary: BackupSummary? = null
) {
    val todayDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val currentMonth: String
        get() = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    val activeStudents: List<StudentEntity>
        get() = students.filter { it.isActive }

    val todayAttendance: List<AttendanceEntity>
        get() = attendance.filter { it.date == todayDate }

    val presentTodayCount: Int
        get() = todayAttendance.count { it.status == AttendanceStatus.PRESENT }

    val absentTodayCount: Int
        get() = todayAttendance.count { it.status == AttendanceStatus.ABSENT }

    val monthlyCollectionAmount: Double
        get() = fees.filter { it.feeMonth == currentMonth }.sumOf { it.amountPaid }

    val pendingFeesTotal: Double
        get() = activeStudents.sumOf { s ->
            val paid = fees.firstOrNull { it.studentId == s.id && it.feeMonth == currentMonth }?.amountPaid ?: 0.0
            (s.monthlyFee - paid).coerceAtLeast(0.0)
        }

    val pendingStudyTasksCount: Int
        get() = studyPlans.count { !it.isCompleted }

    val completedStudyTasksCount: Int
        get() = studyPlans.count { it.isCompleted }

    val topPerformers: List<TopPerformer>
        get() {
            if (exams.isEmpty() || marks.isEmpty()) return emptyList()
            return activeStudents.mapNotNull { student ->
                val studentMarks = marks.filter { it.studentId == student.id }
                if (studentMarks.isEmpty()) return@mapNotNull null
                val examIds = studentMarks.map { it.examId }.distinct()
                val pcts = examIds.mapNotNull { eid ->
                    val subs = subjects.filter { it.examId == eid }
                    val maxTot = subs.sumOf { it.totalMarks }
                    if (maxTot <= 0) return@mapNotNull null
                    val obtTot = subs.sumOf { sub ->
                        studentMarks.firstOrNull { it.examId == eid && it.subjectId == sub.id }?.obtainedMarks ?: 0.0
                    }
                    (obtTot / maxTot) * 100.0
                }
                if (pcts.isEmpty()) null else TopPerformer(student, pcts.average())
            }.sortedByDescending { it.averagePct }.take(5)
        }

    fun computeStudentPerformance(studentId: Long): StudentPerformanceReport {
        val att = attendance.filter { it.studentId == studentId }
        val present = att.count { it.status == AttendanceStatus.PRESENT }
        val attPct = if (att.isEmpty()) 0.0 else (present * 100.0 / att.size)

        val studentMarks = marks.filter { it.studentId == studentId }
        val perSubject = mutableMapOf<String, MutableList<Double>>()
        val monthly = mutableMapOf<String, MutableList<Double>>()
        val examPcts = mutableListOf<Double>()

        exams.forEach { ex ->
            val subs = subjects.filter { it.examId == ex.id }
            val exMarks = studentMarks.filter { it.examId == ex.id }
            if (subs.isNotEmpty() && exMarks.isNotEmpty()) {
                val totMax = subs.sumOf { it.totalMarks }
                var totObt = 0.0
                subs.forEach { sub ->
                    val m = exMarks.firstOrNull { it.subjectId == sub.id }
                    if (m != null && sub.totalMarks > 0) {
                        totObt += m.obtainedMarks
                        val subPct = (m.obtainedMarks / sub.totalMarks) * 100.0
                        perSubject.getOrPut(sub.subjectName) { mutableListOf() }.add(subPct)
                    }
                }
                if (totMax > 0) {
                    val pct = (totObt / totMax) * 100.0
                    examPcts.add(pct)
                    val ym = ex.examDate.take(7)
                    if (ym.length == 7) {
                        monthly.getOrPut(ym) { mutableListOf() }.add(pct)
                    }
                }
            }
        }

        val subAvgs = perSubject.map { (name, list) -> SubjectAverage(name, list.average()) }
            .sortedByDescending { it.averagePct }
        val strengths = subAvgs.filter { it.averagePct >= 75.0 }.map { "${it.subjectName} (${"%.0f".format(it.averagePct)}%)" }
        val weaknesses = subAvgs.filter { it.averagePct < 50.0 }.map { "${it.subjectName} (${"%.0f".format(it.averagePct)}%)" }
        val monthList = monthly.entries.sortedBy { it.key }.map { it.key to it.value.average() }

        return StudentPerformanceReport(
            attendancePct = attPct,
            averageExamPct = if (examPcts.isEmpty()) 0.0 else examPcts.average(),
            subjectAverages = subAvgs,
            strengths = strengths,
            improvementAreas = weaknesses,
            monthlySummaries = monthList
        )
    }
}

class AcademyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as IgniteAcademyApp
    private val repo = app.repository
    private val prefs = app.preferences
    private val backupManager = app.backupManager
    private val pdfGenerator = app.pdfGenerator

    private val authStage = MutableStateFlow(AuthStage.SPLASH)
    private val feedback = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val pendingRestore = MutableStateFlow<Pair<String, BackupSummary>?>(null)
    private var lastActivityMs = System.currentTimeMillis()

    @Suppress("UNCHECKED_CAST")
    val uiState: StateFlow<AcademyUiState> = combine(
        authStage,
        prefs.settingsFlow,
        repo.academyProfiles,
        repo.students,
        repo.attendance,
        repo.fees,
        repo.exams,
        repo.examSubjects,
        repo.examMarks,
        repo.examRemarks,
        repo.classSubjects,
        repo.studyPlans,
        repo.timetable,
        repo.notices,
        repo.users,
        feedback,
        pendingRestore
    ) { values ->
        val currentAuth = values[0] as AuthStage
        val settings = values[1] as AcademySettings
        val profiles = (values[2] as List<AcademyProfileEntity>).ifEmpty { listOf(AcademyProfileEntity(id = 1L)) }
        val activeAcademy = profiles.firstOrNull { it.id == settings.activeAcademyId } ?: profiles.first()
        val academyId = activeAcademy.id

        val allStudents = values[3] as List<StudentEntity>
        val scopedStudents = allStudents.filter { it.academyId == academyId }
        val scopedStudentIds = scopedStudents.map { it.id }.toSet()

        val allAttendance = values[4] as List<AttendanceEntity>
        val scopedAttendance = allAttendance.filter { it.studentId in scopedStudentIds }

        val allFees = values[5] as List<FeePaymentEntity>
        val scopedFees = allFees.filter { it.studentId in scopedStudentIds }

        val allExams = values[6] as List<ExamEntity>
        val scopedExams = allExams.filter { it.academyId == academyId }
        val scopedExamIds = scopedExams.map { it.id }.toSet()

        val allSubjects = values[7] as List<ExamSubjectEntity>
        val scopedSubjects = allSubjects.filter { it.examId in scopedExamIds }

        val allMarks = values[8] as List<ExamMarkEntity>
        val scopedMarks = allMarks.filter { it.examId in scopedExamIds }

        val allRemarks = values[9] as List<ExamRemarkEntity>
        val scopedRemarks = allRemarks.filter { it.examId in scopedExamIds }

        val allClassSubjects = values[10] as List<ClassSubjectTemplateEntity>
        val scopedClassSubjects = allClassSubjects.filter { it.academyId == academyId }

        val allStudyPlans = values[11] as List<StudyPlanEntity>
        val scopedStudyPlans = allStudyPlans.filter { it.academyId == academyId }

        val allTimetable = values[12] as List<TimetableEntryEntity>
        val scopedTimetable = allTimetable.filter { it.academyId == academyId }

        val allNotices = values[13] as List<NoticeEntity>
        val scopedNotices = allNotices.filter { it.academyId == academyId }

        val users = values[14] as List<UserAccountEntity>
        val fb = values[15] as? Pair<String, Boolean>
        val pr = values[16] as? Pair<String, BackupSummary>

        AcademyUiState(
            authStage = currentAuth,
            settings = settings,
            academyProfiles = profiles,
            activeAcademy = activeAcademy,
            allStudentCodes = allStudents.map { it.studentCode }.toSet(),
            maxStudentId = allStudents.maxOfOrNull { it.id } ?: 0L,
            students = scopedStudents,
            attendance = scopedAttendance,
            fees = scopedFees,
            exams = scopedExams,
            subjects = scopedSubjects,
            marks = scopedMarks,
            remarks = scopedRemarks,
            classSubjects = scopedClassSubjects,
            studyPlans = scopedStudyPlans,
            timetable = scopedTimetable,
            notices = scopedNotices,
            users = users,
            feedbackMessage = fb?.first,
            isError = fb?.second ?: false,
            pendingRestoreJson = pr?.first,
            pendingRestoreSummary = pr?.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AcademyUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureDefaultAcademyAndCurriculum()
            delay(1300)
            val currentSettings = prefs.settingsFlow.first()
            authStage.value = if (currentSettings.adminPinHash.isBlank()) {
                AuthStage.FIRST_RUN_SETUP
            } else {
                AuthStage.LOCKED
            }
        }
        startSessionTimeoutMonitor()
    }

    private fun startSessionTimeoutMonitor() {
        viewModelScope.launch {
            while (true) {
                delay(15_000)
                if (authStage.value == AuthStage.UNLOCKED) {
                    val timeoutMs = uiState.value.settings.sessionTimeoutMinutes.coerceAtLeast(1) * 60_000L
                    if (System.currentTimeMillis() - lastActivityMs > timeoutMs) {
                        authStage.value = AuthStage.LOCKED
                        showMessage("Session locked due to inactivity", isError = false)
                    }
                }
            }
        }
    }

    fun touchActivity() {
        lastActivityMs = System.currentTimeMillis()
    }

    fun clearFeedback() {
        feedback.value = null
    }

    private fun showMessage(msg: String, isError: Boolean = false) {
        feedback.value = msg to isError
    }

    fun setupAdminPin(pin: String, confirmPin: String) {
        if (pin.length < 4) {
            showMessage("PIN/Password must be at least 4 characters", true)
            return
        }
        if (pin != confirmPin) {
            showMessage("PIN confirmation does not match", true)
            return
        }
        viewModelScope.launch {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashSecret(pin, salt)
            prefs.saveAdminCredentials(hash, salt)
            repo.ensureUserAccount(
                UserAccountEntity(
                    id = 1L,
                    username = "admin",
                    displayName = "Administrator",
                    role = UserRole.ADMIN,
                    passwordHash = hash,
                    passwordSalt = salt
                )
            )
            lastActivityMs = System.currentTimeMillis()
            authStage.value = AuthStage.UNLOCKED
            showMessage("Administrator security configured")
        }
    }

    fun login(pin: String) {
        val settings = uiState.value.settings
        if (PasswordHasher.verifySecret(pin, settings.adminPinSalt, settings.adminPinHash)) {
            lastActivityMs = System.currentTimeMillis()
            authStage.value = AuthStage.UNLOCKED
            clearFeedback()
        } else {
            showMessage("Invalid PIN or password", true)
        }
    }

    fun changeAdminPin(currentPin: String, newPin: String, confirmPin: String) {
        val settings = uiState.value.settings
        if (!PasswordHasher.verifySecret(currentPin, settings.adminPinSalt, settings.adminPinHash)) {
            showMessage("Current PIN is incorrect", true)
            return
        }
        if (newPin.length < 4 || newPin != confirmPin) {
            showMessage("New PIN must be at least 4 characters and match confirmation", true)
            return
        }
        viewModelScope.launch {
            val salt = PasswordHasher.generateSalt()
            val hash = PasswordHasher.hashSecret(newPin, salt)
            prefs.saveAdminCredentials(hash, salt)
            showMessage("PIN updated successfully")
        }
    }

    fun logout() {
        authStage.value = AuthStage.LOCKED
    }

    fun switchAcademy(academyId: Long) {
        touchActivity()
        viewModelScope.launch {
            prefs.setActiveAcademyId(academyId)
            val target = uiState.value.academyProfiles.firstOrNull { it.id == academyId }
            if (target != null) {
                prefs.updateSettings(
                    academyName = target.name,
                    academyContact = target.contactNumber,
                    academyAddress = target.address,
                    language = uiState.value.settings.language,
                    isDarkMode = uiState.value.settings.isDarkMode,
                    currency = target.currency,
                    defaultMonthlyFee = target.defaultMonthlyFee,
                    sessionTimeoutMinutes = uiState.value.settings.sessionTimeoutMinutes,
                    activeAcademyId = target.id
                )
                showMessage("Switched to ${target.name}")
            }
        }
    }

    fun saveAcademyProfile(profile: AcademyProfileEntity, switchToNew: Boolean = true) {
        touchActivity()
        if (profile.name.isBlank()) {
            showMessage("Academy name is required", true)
            return
        }
        viewModelScope.launch {
            val savedId = repo.saveAcademyProfile(profile)
            if (switchToNew || profile.id == uiState.value.activeAcademy.id) {
                prefs.updateSettings(
                    academyName = profile.name.trim(),
                    academyContact = profile.contactNumber.trim(),
                    academyAddress = profile.address.trim(),
                    language = uiState.value.settings.language,
                    isDarkMode = uiState.value.settings.isDarkMode,
                    currency = profile.currency.trim().ifBlank { "PKR" },
                    defaultMonthlyFee = profile.defaultMonthlyFee,
                    sessionTimeoutMinutes = uiState.value.settings.sessionTimeoutMinutes,
                    activeAcademyId = savedId
                )
            }
            showMessage("Academy branding & settings saved")
        }
    }

    fun deleteAcademyProfile(profile: AcademyProfileEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteAcademyProfile(profile)
                .onSuccess {
                    val remaining = uiState.value.academyProfiles.firstOrNull { it.id != profile.id }
                    if (remaining != null) {
                        prefs.setActiveAcademyId(remaining.id)
                    }
                    showMessage("Removed academy profile ${profile.name}")
                }
                .onFailure {
                    showMessage(it.message ?: "Cannot delete last academy profile", true)
                }
        }
    }

    fun saveStudent(
        existingId: Long,
        fullName: String,
        fatherName: String,
        className: String,
        section: String,
        studyGroup: String,
        rollNumber: String,
        contact: String,
        parentContact: String,
        admissionDate: String,
        monthlyFeeText: String,
        address: String,
        notes: String,
        photoPath: String?,
        isActive: Boolean
    ) {
        touchActivity()
        if (fullName.isBlank() || fatherName.isBlank() || className.isBlank() || rollNumber.isBlank()) {
            showMessage("Name, father name, class, and roll number are required", true)
            return
        }
        val fee = monthlyFeeText.toDoubleOrNull()
        if (fee == null || fee < 0) {
            showMessage("Enter a valid monthly fee", true)
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val existing = state.students.firstOrNull { it.id == existingId }
            val year = admissionDate.take(4).ifBlank { "2026" }
            var nextSeq = state.maxStudentId + 1
            var generatedCode = "ISA-$year-${nextSeq.toString().padStart(3, '0')}"
            while (existing == null && generatedCode in state.allStudentCodes) {
                nextSeq++
                generatedCode = "ISA-$year-${nextSeq.toString().padStart(3, '0')}"
            }
            val code = existing?.studentCode ?: generatedCode

            val result = repo.saveStudent(
                StudentEntity(
                    id = existingId,
                    academyId = existing?.academyId ?: state.activeAcademy.id,
                    studentCode = code,
                    fullName = fullName.trim(),
                    fatherName = fatherName.trim(),
                    photoPath = photoPath,
                    className = className.trim(),
                    section = section.trim(),
                    studyGroup = studyGroup.trim().ifBlank { "General" },
                    rollNumber = rollNumber.trim(),
                    contactNumber = contact.trim(),
                    parentContactNumber = parentContact.trim(),
                    admissionDate = admissionDate.trim(),
                    monthlyFee = fee,
                    address = address.trim(),
                    notes = notes.trim(),
                    isActive = isActive
                )
            )
            result.onSuccess {
                showMessage(if (existingId == 0L) "Student admitted ($code)" else "Student record updated")
            }.onFailure { err ->
                showMessage(err.message ?: "Unable to save student", true)
            }
        }
    }

    fun deleteStudent(student: StudentEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteStudent(student)
            showMessage("Removed ${student.fullName}")
        }
    }

    private val isoDateRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val isoMonthRegex = Regex("""^\d{4}-\d{2}$""")

    fun markAttendance(studentId: Long, date: String, status: AttendanceStatus) {
        touchActivity()
        if (!isoDateRegex.matches(date.trim())) {
            showMessage("Enter a valid date (YYYY-MM-DD)", true)
            return
        }
        viewModelScope.launch {
            repo.markAttendance(studentId, date.trim(), status)
        }
    }

    fun markClassAttendanceBulk(className: String, date: String, status: AttendanceStatus) {
        touchActivity()
        if (!isoDateRegex.matches(date.trim())) {
            showMessage("Enter a valid date (YYYY-MM-DD)", true)
            return
        }
        viewModelScope.launch {
            uiState.value.activeStudents
                .filter { className == "All" || it.className == className }
                .forEach { student ->
                    repo.markAttendance(student.id, date.trim(), status)
                }
            showMessage("Marked $className as ${status.name} for ${date.trim()}")
        }
    }

    fun recordFeePayment(
        student: StudentEntity,
        feeMonth: String,
        amountText: String,
        paymentDate: String,
        notes: String,
        shareReceiptPdf: Boolean = false
    ) {
        touchActivity()
        if (!isoMonthRegex.matches(feeMonth.trim())) {
            showMessage("Enter a valid fee month (YYYY-MM)", true)
            return
        }
        val amount = amountText.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            showMessage("Enter a valid payment amount", true)
            return
        }
        viewModelScope.launch {
            val saved = repo.recordFeePayment(
                studentId = student.id,
                feeMonth = feeMonth.trim(),
                totalFee = student.monthlyFee,
                additionalPayment = amount,
                paymentDate = paymentDate.trim(),
                notes = notes
            )
            showMessage("Receipt #${saved.receiptNumber} recorded")
            if (shareReceiptPdf) {
                val pdf = pdfGenerator.generateFeeReceiptPdf(uiState.value.activeAcademy, student, saved)
                pdfGenerator.shareFile(pdf, "application/pdf", "Share Fee Receipt")
            }
        }
    }

    fun deleteFeePayment(payment: FeePaymentEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteFeePayment(payment)
            showMessage("Fee record #${payment.receiptNumber} deleted")
        }
    }

    fun shareExistingReceiptPdf(student: StudentEntity, payment: FeePaymentEntity) {
        touchActivity()
        viewModelScope.launch {
            val pdf = pdfGenerator.generateFeeReceiptPdf(uiState.value.activeAcademy, student, payment)
            pdfGenerator.shareFile(pdf, "application/pdf", "Share Fee Receipt")
        }
    }

    fun launchWhatsAppReminder(student: StudentEntity, month: String, pendingAmount: Double) {
        touchActivity()
        val academy = uiState.value.activeAcademy
        val phone = (student.parentContactNumber.ifBlank { student.contactNumber })
            .replace(Regex("[^0-9+]"), "")
        val message = buildString {
            append("Assalam-o-Alaikum,\n")
            append("${academy.name} Fee Reminder\n")
            append("Student: ${student.fullName} (${student.className})\n")
            append("Month: $month\n")
            append("Pending Fee: ${academy.currency} ${pendingAmount.toInt()}\n")
            append("Please submit the fee at your earliest convenience. Thank you.")
        }
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = if (phone.isNotBlank()) {
            Uri.parse("https://wa.me/${phone.trimStart('+')}?text=$encoded")
        } else {
            Uri.parse("https://wa.me/?text=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { app.startActivity(intent) }
            .onFailure { showMessage("WhatsApp or browser not available", true) }
    }

    fun createExam(
        title: String,
        examType: ExamType,
        date: String,
        className: String,
        section: String,
        studyGroup: String,
        isUpcoming: Boolean,
        subjects: List<Pair<String, Double>>
    ) {
        touchActivity()
        if (title.isBlank() || className.isBlank() || subjects.isEmpty()) {
            showMessage("Exam title, class, and at least one subject required", true)
            return
        }
        viewModelScope.launch {
            repo.saveExamWithSubjects(
                ExamEntity(
                    academyId = uiState.value.activeAcademy.id,
                    title = title.trim(),
                    examType = examType,
                    examDate = date.trim(),
                    className = className.trim(),
                    section = section.trim(),
                    studyGroup = studyGroup.trim().ifBlank { "General" },
                    isUpcoming = isUpcoming
                ),
                subjects
            )
            showMessage("Examination created")
        }
    }

    fun addSubjectToExam(examId: Long, subjectName: String, maxMarksText: String) {
        touchActivity()
        val max = maxMarksText.toDoubleOrNull()
        if (subjectName.isBlank() || max == null || max <= 0) {
            showMessage("Valid subject name and total marks required", true)
            return
        }
        viewModelScope.launch {
            repo.addExamSubject(examId, subjectName, max)
            showMessage("Subject added")
        }
    }

    fun saveExamMark(examId: Long, subjectId: Long, studentId: Long, obtainedText: String, maxMarks: Double) {
        touchActivity()
        if (obtainedText.isBlank()) return
        val obt = obtainedText.toDoubleOrNull()
        if (obt == null) {
            showMessage("Enter a numeric mark", true)
            return
        }
        if (obt < 0 || obt > maxMarks) {
            showMessage("Marks must be between 0 and ${maxMarks.toInt()}", true)
            return
        }
        viewModelScope.launch {
            repo.saveMark(examId, subjectId, studentId, obt)
        }
    }

    fun saveExamRemark(examId: Long, studentId: Long, remarks: String) {
        touchActivity()
        viewModelScope.launch {
            repo.saveExamRemark(examId, studentId, remarks)
            showMessage("Teacher remarks saved")
        }
    }

    fun deleteExam(exam: ExamEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteExam(exam)
            showMessage("Examination deleted")
        }
    }

    fun saveClassSubjectTemplate(
        id: Long,
        className: String,
        studyGroup: String,
        subjectName: String,
        maxMarksText: String,
        isCompulsory: Boolean
    ) {
        touchActivity()
        val max = maxMarksText.toDoubleOrNull()
        if (className.isBlank() || subjectName.isBlank() || max == null || max <= 0) {
            showMessage("Valid class, subject name, and total marks required", true)
            return
        }
        viewModelScope.launch {
            repo.saveClassSubject(
                ClassSubjectTemplateEntity(
                    id = id,
                    academyId = uiState.value.activeAcademy.id,
                    className = className.trim(),
                    studyGroup = studyGroup.trim().ifBlank { "General" },
                    subjectName = subjectName.trim(),
                    maxMarks = max,
                    isCompulsory = isCompulsory
                )
            )
            showMessage("Subject curriculum saved")
        }
    }

    fun deleteClassSubjectTemplate(item: ClassSubjectTemplateEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteClassSubject(item)
            showMessage("Removed ${item.subjectName}")
        }
    }

    fun loadPunjabPresetForClass(className: String, studyGroup: String) {
        touchActivity()
        viewModelScope.launch {
            repo.resetPunjabTemplatesForClass(uiState.value.activeAcademy.id, className, studyGroup)
            showMessage("Punjab curriculum templates loaded for $className ($studyGroup)")
        }
    }

    fun saveStudyPlan(
        id: Long,
        period: StudyPlanPeriod,
        className: String,
        studentId: Long?,
        subjectName: String,
        chapter: String,
        title: String,
        description: String,
        deadline: String,
        priority: TaskPriority,
        isCompleted: Boolean
    ) {
        touchActivity()
        if (title.isBlank() || className.isBlank() || subjectName.isBlank()) {
            showMessage("Task title, class, and subject are required", true)
            return
        }
        viewModelScope.launch {
            repo.saveStudyPlan(
                StudyPlanEntity(
                    id = id,
                    academyId = uiState.value.activeAcademy.id,
                    period = period,
                    className = className.trim(),
                    studentId = studentId,
                    subjectName = subjectName.trim(),
                    chapter = chapter.trim(),
                    title = title.trim(),
                    description = description.trim(),
                    deadline = deadline.trim(),
                    priority = priority,
                    isCompleted = isCompleted
                )
            )
            showMessage(if (id == 0L) "Study plan added" else "Study plan updated")
        }
    }

    fun toggleStudyPlanCompleted(plan: StudyPlanEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.saveStudyPlan(plan.copy(isCompleted = !plan.isCompleted))
        }
    }

    fun deleteStudyPlan(plan: StudyPlanEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteStudyPlan(plan)
            showMessage("Study task deleted")
        }
    }

    fun saveTimetableEntry(
        id: Long,
        className: String,
        dayOfWeek: String,
        subjectName: String,
        teacherName: String,
        startTime: String,
        endTime: String
    ) {
        touchActivity()
        if (className.isBlank() || subjectName.isBlank() || teacherName.isBlank() || startTime.isBlank()) {
            showMessage("All timetable fields are required", true)
            return
        }
        viewModelScope.launch {
            repo.saveTimetableEntry(
                TimetableEntryEntity(
                    id = id,
                    academyId = uiState.value.activeAcademy.id,
                    className = className.trim(),
                    dayOfWeek = dayOfWeek,
                    subjectName = subjectName.trim(),
                    teacherName = teacherName.trim(),
                    startTime = startTime.trim(),
                    endTime = endTime.trim()
                )
            )
            showMessage("Timetable entry saved")
        }
    }

    fun deleteTimetableEntry(entry: TimetableEntryEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteTimetableEntry(entry)
            showMessage("Timetable entry removed")
        }
    }

    fun saveNotice(id: Long, title: String, body: String, category: NoticeCategory) {
        touchActivity()
        if (title.isBlank() || body.isBlank()) {
            showMessage("Title and message are required", true)
            return
        }
        viewModelScope.launch {
            repo.saveNotice(
                NoticeEntity(
                    id = id,
                    academyId = uiState.value.activeAcademy.id,
                    title = title.trim(),
                    body = body.trim(),
                    category = category
                )
            )
            showMessage("Notice published")
        }
    }

    fun deleteNotice(notice: NoticeEntity) {
        touchActivity()
        viewModelScope.launch {
            repo.deleteNotice(notice)
            showMessage("Notice deleted")
        }
    }

    fun exportAndShareBackup() {
        touchActivity()
        viewModelScope.launch {
            runCatching { backupManager.exportBackupJson() }
                .onSuccess { (file, summary) ->
                    showMessage("Backup saved (${summary.studentCount} students, ${summary.studyPlanCount} study plans)")
                    pdfGenerator.shareFile(file, "application/json", "Export Academy Backup")
                }
                .onFailure {
                    showMessage(it.message ?: "Backup failed", true)
                }
        }
    }

    fun inspectBackupForConfirmation(jsonContent: String) {
        touchActivity()
        runCatching { backupManager.inspectBackup(jsonContent) }
            .onSuccess { summary -> pendingRestore.value = jsonContent to summary }
            .onFailure { showMessage(it.message ?: "Invalid backup file", true) }
    }

    fun cancelRestore() {
        pendingRestore.value = null
    }

    fun confirmRestore() {
        val json = pendingRestore.value?.first ?: return
        pendingRestore.value = null
        viewModelScope.launch {
            runCatching { backupManager.restoreFromJson(json) }
                .onSuccess { summary ->
                    showMessage("Restored ${summary.academyCount} academies, ${summary.studentCount} students, ${summary.studyPlanCount} plans")
                }
                .onFailure { showMessage(it.message ?: "Restore failed", true) }
        }
    }

    fun updatePreferences(language: String, darkMode: Boolean, timeoutText: String) {
        touchActivity()
        val timeout = (timeoutText.toIntOrNull() ?: 10).coerceIn(1, 120)
        val academy = uiState.value.activeAcademy
        viewModelScope.launch {
            prefs.updateSettings(
                academyName = academy.name,
                academyContact = academy.contactNumber,
                academyAddress = academy.address,
                language = language,
                isDarkMode = darkMode,
                currency = academy.currency,
                defaultMonthlyFee = academy.defaultMonthlyFee,
                sessionTimeoutMinutes = timeout,
                activeAcademyId = academy.id
            )
            showMessage("App preferences updated")
        }
    }

    fun toggleLanguage() {
        touchActivity()
        val next = if (uiState.value.settings.language == "ur") "en" else "ur"
        viewModelScope.launch { prefs.setLanguage(next) }
    }

    fun toggleDarkMode() {
        touchActivity()
        viewModelScope.launch { prefs.setDarkMode(!uiState.value.settings.isDarkMode) }
    }

    fun exportStudentListPdf() = exportPdf {
        pdfGenerator.generateStudentListPdf(uiState.value.activeAcademy, uiState.value.students)
    }

    fun exportStudentProfilePdf(student: StudentEntity) = exportPdf {
        val state = uiState.value
        val att = state.attendance.filter { it.studentId == student.id }
        val fees = state.fees.filter { it.studentId == student.id }
        val examRows = state.exams.mapNotNull { ex ->
            val subs = state.subjects.filter { it.examId == ex.id }
            val marks = state.marks.filter { it.examId == ex.id && it.studentId == student.id }
            if (subs.isEmpty() || marks.isEmpty()) null
            else Triple(ex.title, marks.sumOf { it.obtainedMarks }, subs.sumOf { it.totalMarks })
        }
        val report = state.computeStudentPerformance(student.id)
        pdfGenerator.generateStudentProfilePdf(
            state.activeAcademy,
            student,
            att,
            fees,
            examRows,
            report.strengths,
            report.improvementAreas
        )
    }

    fun exportAttendancePdf(date: String) = exportPdf {
        val state = uiState.value
        val map = state.attendance.filter { it.date == date }.associateBy { it.studentId }
        val rows = state.activeStudents.map { it to map[it.id]?.status }
        pdfGenerator.generateAttendanceReportPdf(state.activeAcademy, date, rows)
    }

    fun exportCollectionReportPdf(month: String) = exportPdf {
        val state = uiState.value
        val monthFees = state.fees.filter { it.feeMonth == month }
        val lines = monthFees.map { f ->
            val name = state.students.firstOrNull { it.id == f.studentId }?.fullName ?: "Student #${f.studentId}"
            "${f.paymentDate}  |  $name  |  Paid: ${state.activeAcademy.currency} ${f.amountPaid.toInt()}  |  Bal: ${f.remainingBalance.toInt()}  |  #${f.receiptNumber}"
        }.ifEmpty { listOf("No fee payments recorded for $month.") }
        pdfGenerator.generateFeeReportPdf(state.activeAcademy, "Fee Collection Report", month, lines)
    }

    fun exportPendingFeeReportPdf(month: String) = exportPdf {
        val state = uiState.value
        val lines = state.activeStudents.mapNotNull { s ->
            val paid = state.fees.firstOrNull { it.studentId == s.id && it.feeMonth == month }?.amountPaid ?: 0.0
            val pending = (s.monthlyFee - paid).coerceAtLeast(0.0)
            if (pending <= 0) null
            else "${s.fullName} (${s.className} - Roll #${s.rollNumber})  |  Pending: ${state.activeAcademy.currency} ${pending.toInt()}  |  Parent: ${s.parentContactNumber}"
        }.ifEmpty { listOf("No pending fees for $month.") }
        pdfGenerator.generateFeeReportPdf(state.activeAcademy, "Pending Fee Report", month, lines)
    }

    fun exportExamReportPdf(exam: ExamEntity) = exportPdf {
        val state = uiState.value
        val subs = state.subjects.filter { it.examId == exam.id }
        val classStudents = state.students.filter {
            it.className == exam.className && (exam.section.isBlank() || it.section.equals(exam.section, ignoreCase = true))
        }
        val ranked = classStudents.map { s ->
            val mMap = state.marks.filter { it.examId == exam.id && it.studentId == s.id }
                .associate { it.subjectId to it.obtainedMarks }
            val totalObt = subs.sumOf { mMap[it.id] ?: 0.0 }
            Triple(s, mMap, totalObt)
        }.sortedByDescending { it.third }
            .mapIndexed { idx, (s, map, _) -> Triple(s, map, idx + 1) }
        pdfGenerator.generateExamResultPdf(state.activeAcademy, exam, subs, ranked)
    }

    fun exportResultCardPdf(exam: ExamEntity, student: StudentEntity, rank: Int) = exportPdf {
        val state = uiState.value
        val subs = state.subjects.filter { it.examId == exam.id }
        val studentMarks = state.marks.filter { it.examId == exam.id && it.studentId == student.id }
        val remark = state.remarks.firstOrNull { it.examId == exam.id && it.studentId == student.id }?.remarks.orEmpty()
        pdfGenerator.generateIndividualResultCardPdf(state.activeAcademy, exam, student, subs, studentMarks, rank, remark)
    }

    fun shareResultCardViaWhatsApp(exam: ExamEntity, student: StudentEntity, rank: Int) {
        touchActivity()
        viewModelScope.launch {
            runCatching {
                val state = uiState.value
                val subs = state.subjects.filter { it.examId == exam.id }
                val studentMarks = state.marks.filter { it.examId == exam.id && it.studentId == student.id }
                val remark = state.remarks.firstOrNull { it.examId == exam.id && it.studentId == student.id }?.remarks.orEmpty()
                val pdf = pdfGenerator.generateIndividualResultCardPdf(
                    state.activeAcademy, exam, student, subs, studentMarks, rank, remark
                )
                val maxTot = subs.sumOf { it.totalMarks }
                val obtTot = subs.sumOf { s -> studentMarks.firstOrNull { it.subjectId == s.id }?.obtainedMarks ?: 0.0 }
                val pct = if (maxTot > 0) (obtTot / maxTot) * 100.0 else 0.0
                val grade = gradeFor(pct, state.activeAcademy)
                val msg = buildString {
                    append("${state.activeAcademy.name} — Result Card\n")
                    append("Student: ${student.fullName} (Roll #${student.rollNumber})\n")
                    append("Exam: ${exam.title} (${exam.examDate})\n")
                    append("Score: ${"%.1f".format(obtTot)} / ${maxTot.toInt()} (${"%.1f".format(pct)}% • Grade $grade • Pos #$rank)\n")
                    if (student.parentContactNumber.isNotBlank()) {
                        append("Parent Contact: ${student.parentContactNumber}\n")
                    }
                    append("Please find the official PDF Result Card attached.")
                }
                pdfGenerator.sharePdfViaWhatsAppOrChooser(
                    pdf,
                    msg,
                    "Share Result Card PDF to WhatsApp (${student.parentContactNumber.ifBlank { student.fullName }})"
                )
            }.onFailure {
                showMessage(it.message ?: "Unable to share result PDF", true)
            }
        }
    }

    fun exportTimetablePdf(className: String) = exportPdf {
        val state = uiState.value
        val entries = state.timetable.filter { className == "All" || it.className == className }
        pdfGenerator.generateTimetablePdf(state.activeAcademy, className, entries)
    }

    private fun exportPdf(builder: () -> File) {
        touchActivity()
        viewModelScope.launch {
            runCatching { builder() }
                .onSuccess { file ->
                    pdfGenerator.shareFile(file, "application/pdf", "Share PDF Report")
                }
                .onFailure { showMessage(it.message ?: "PDF generation failed", true) }
        }
    }

    companion object {
        fun gradeFor(pct: Double, academy: AcademyProfileEntity? = null): String =
            PdfReportGenerator.gradeForPercentage(pct, academy)
    }
}
