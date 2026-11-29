package com.ignitescience.academy.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.ignitescience.academy.data.db.AcademyDatabase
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
import com.ignitescience.academy.data.prefs.AcademyPreferences
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupSummary(
    val exportedAt: String,
    val studentCount: Int,
    val attendanceCount: Int,
    val feeCount: Int,
    val examCount: Int,
    val noticeCount: Int,
    val studyPlanCount: Int = 0,
    val academyCount: Int = 1
)

class BackupManager(
    private val context: Context,
    private val db: AcademyDatabase,
    private val prefs: AcademyPreferences
) {
    suspend fun exportBackupJson(): Pair<File, BackupSummary> {
        val academies = db.academyProfileDao().getAllOnce()
        val students = db.studentDao().getAllOnce()
        val attendance = db.attendanceDao().getAllOnce()
        val fees = db.feeDao().getAllOnce()
        val exams = db.examDao().getAllExamsOnce()
        val subjects = db.examDao().getAllSubjectsOnce()
        val marks = db.examDao().getAllMarksOnce()
        val remarks = db.examDao().getAllRemarksOnce()
        val classSubjects = db.classSubjectDao().getAllOnce()
        val studyPlans = db.studyPlanDao().getAllOnce()
        val timetable = db.timetableDao().getAllOnce()
        val notices = db.noticeDao().getAllOnce()
        val users = db.userDao().getAllOnce()
        val settings = prefs.settingsFlow.first()

        val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        val root = JSONObject().apply {
            put("app", "Ignite Science Academy")
            put("version", "3.0.0")
            put("schemaVersion", 2)
            put("exportedAt", exportedAt)

            put("settings", JSONObject().apply {
                put("activeAcademyId", settings.activeAcademyId)
                put("academyName", settings.academyName)
                put("academyContact", settings.academyContact)
                put("academyAddress", settings.academyAddress)
                put("language", settings.language)
                put("isDarkMode", settings.isDarkMode)
                put("currency", settings.currency)
                put("defaultMonthlyFee", settings.defaultMonthlyFee)
                put("sessionTimeoutMinutes", settings.sessionTimeoutMinutes)
            })

            put("academy_profiles", JSONArray().apply {
                academies.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("logoPath", a.logoPath ?: "")
                        put("profileImagePath", a.profileImagePath ?: "")
                        put("address", a.address)
                        put("contactNumber", a.contactNumber)
                        put("whatsappNumber", a.whatsappNumber)
                        put("pdfHeaderNote", a.pdfHeaderNote)
                        put("primaryColorHex", a.primaryColorHex)
                        put("secondaryColorHex", a.secondaryColorHex)
                        put("currency", a.currency)
                        put("defaultMonthlyFee", a.defaultMonthlyFee)
                        put("passingPercentage", a.passingPercentage)
                        put("gradeAPlusThreshold", a.gradeAPlusThreshold)
                        put("gradeAThreshold", a.gradeAThreshold)
                        put("gradeBThreshold", a.gradeBThreshold)
                        put("gradeCThreshold", a.gradeCThreshold)
                        put("gradeDThreshold", a.gradeDThreshold)
                        put("createdAt", a.createdAt)
                    })
                }
            })

            put("students", JSONArray().apply {
                students.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("academyId", s.academyId)
                        put("studentCode", s.studentCode)
                        put("fullName", s.fullName)
                        put("fatherName", s.fatherName)
                        put("photoPath", s.photoPath ?: "")
                        put("className", s.className)
                        put("section", s.section)
                        put("studyGroup", s.studyGroup)
                        put("rollNumber", s.rollNumber)
                        put("contactNumber", s.contactNumber)
                        put("parentContactNumber", s.parentContactNumber)
                        put("admissionDate", s.admissionDate)
                        put("monthlyFee", s.monthlyFee)
                        put("address", s.address)
                        put("notes", s.notes)
                        put("isActive", s.isActive)
                        put("createdAt", s.createdAt)
                    })
                }
            })

            put("attendance", JSONArray().apply {
                attendance.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("studentId", a.studentId)
                        put("date", a.date)
                        put("status", a.status.name)
                        put("remarks", a.remarks)
                    })
                }
            })

            put("fee_payments", JSONArray().apply {
                fees.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("studentId", f.studentId)
                        put("feeMonth", f.feeMonth)
                        put("totalFee", f.totalFee)
                        put("amountPaid", f.amountPaid)
                        put("remainingBalance", f.remainingBalance)
                        put("paymentDate", f.paymentDate)
                        put("receiptNumber", f.receiptNumber)
                        put("notes", f.notes)
                    })
                }
            })

            put("exams", JSONArray().apply {
                exams.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("academyId", e.academyId)
                        put("title", e.title)
                        put("examType", e.examType.name)
                        put("examDate", e.examDate)
                        put("className", e.className)
                        put("section", e.section)
                        put("studyGroup", e.studyGroup)
                        put("isUpcoming", e.isUpcoming)
                        put("createdAt", e.createdAt)
                    })
                }
            })

            put("exam_subjects", JSONArray().apply {
                subjects.forEach { sub ->
                    put(JSONObject().apply {
                        put("id", sub.id)
                        put("examId", sub.examId)
                        put("subjectName", sub.subjectName)
                        put("totalMarks", sub.totalMarks)
                    })
                }
            })

            put("exam_marks", JSONArray().apply {
                marks.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("examId", m.examId)
                        put("subjectId", m.subjectId)
                        put("studentId", m.studentId)
                        put("obtainedMarks", m.obtainedMarks)
                    })
                }
            })

            put("exam_remarks", JSONArray().apply {
                remarks.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("examId", r.examId)
                        put("studentId", r.studentId)
                        put("remarks", r.remarks)
                    })
                }
            })

            put("class_subject_templates", JSONArray().apply {
                classSubjects.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("academyId", t.academyId)
                        put("className", t.className)
                        put("studyGroup", t.studyGroup)
                        put("subjectName", t.subjectName)
                        put("maxMarks", t.maxMarks)
                        put("isCompulsory", t.isCompulsory)
                    })
                }
            })

            put("study_plans", JSONArray().apply {
                studyPlans.forEach { sp ->
                    put(JSONObject().apply {
                        put("id", sp.id)
                        put("academyId", sp.academyId)
                        put("period", sp.period.name)
                        put("className", sp.className)
                        put("studentId", sp.studentId ?: -1L)
                        put("subjectName", sp.subjectName)
                        put("chapter", sp.chapter)
                        put("title", sp.title)
                        put("description", sp.description)
                        put("deadline", sp.deadline)
                        put("priority", sp.priority.name)
                        put("isCompleted", sp.isCompleted)
                        put("createdAt", sp.createdAt)
                    })
                }
            })

            put("timetable_entries", JSONArray().apply {
                timetable.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("academyId", t.academyId)
                        put("className", t.className)
                        put("dayOfWeek", t.dayOfWeek)
                        put("subjectName", t.subjectName)
                        put("teacherName", t.teacherName)
                        put("startTime", t.startTime)
                        put("endTime", t.endTime)
                    })
                }
            })

            put("notices", JSONArray().apply {
                notices.forEach { n ->
                    put(JSONObject().apply {
                        put("id", n.id)
                        put("academyId", n.academyId)
                        put("title", n.title)
                        put("body", n.body)
                        put("category", n.category.name)
                        put("createdAt", n.createdAt)
                    })
                }
            })

            put("user_accounts", JSONArray().apply {
                users.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("username", u.username)
                        put("displayName", u.displayName)
                        put("role", u.role.name)
                        put("passwordHash", u.passwordHash)
                        put("passwordSalt", u.passwordSalt)
                        put("isActive", u.isActive)
                        put("createdAt", u.createdAt)
                    })
                }
            })
        }

        val backupsDir = File(context.filesDir, "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(backupsDir, "ignite_academy_v3_backup_$stamp.json")
        file.writeText(root.toString(2))

        prefs.setLastBackupDate(exportedAt)

        return file to BackupSummary(
            exportedAt = exportedAt,
            studentCount = students.size,
            attendanceCount = attendance.size,
            feeCount = fees.size,
            examCount = exams.size,
            noticeCount = notices.size,
            studyPlanCount = studyPlans.size,
            academyCount = academies.size.coerceAtLeast(1)
        )
    }

    fun inspectBackup(jsonString: String): BackupSummary {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "Ignite Science Academy") {
            "Invalid backup file format."
        }
        return BackupSummary(
            exportedAt = root.optString("exportedAt", "Unknown"),
            studentCount = root.optJSONArray("students")?.length() ?: 0,
            attendanceCount = root.optJSONArray("attendance")?.length() ?: 0,
            feeCount = root.optJSONArray("fee_payments")?.length() ?: 0,
            examCount = root.optJSONArray("exams")?.length() ?: 0,
            noticeCount = root.optJSONArray("notices")?.length() ?: 0,
            studyPlanCount = root.optJSONArray("study_plans")?.length() ?: 0,
            academyCount = (root.optJSONArray("academy_profiles")?.length() ?: 1).coerceAtLeast(1)
        )
    }

    suspend fun restoreFromJson(jsonString: String): BackupSummary {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "Ignite Science Academy") {
            "Unrecognized backup file."
        }

        val settingsObj = root.optJSONObject("settings")
        val parsedAcademies = parseAcademies(root.optJSONArray("academy_profiles"))
        val academies = if (parsedAcademies.isNotEmpty()) parsedAcademies else listOf(
            AcademyProfileEntity(
                id = 1L,
                name = settingsObj?.optString("academyName", "Ignite Science Academy") ?: "Ignite Science Academy",
                contactNumber = settingsObj?.optString("academyContact", "+92 300 0000000") ?: "+92 300 0000000",
                address = settingsObj?.optString("academyAddress", "Main Science Campus, Lahore") ?: "Main Science Campus, Lahore",
                currency = settingsObj?.optString("currency", "PKR") ?: "PKR",
                defaultMonthlyFee = settingsObj?.optDouble("defaultMonthlyFee", 3500.0) ?: 3500.0
            )
        )

        val students = parseStudents(root.optJSONArray("students"))
        val attendance = parseAttendance(root.optJSONArray("attendance"))
        val fees = parseFees(root.optJSONArray("fee_payments"))
        val exams = parseExams(root.optJSONArray("exams"))
        val subjects = parseSubjects(root.optJSONArray("exam_subjects"))
        val marks = parseMarks(root.optJSONArray("exam_marks"))
        val remarks = parseRemarks(root.optJSONArray("exam_remarks"))
        val classSubjects = parseClassSubjects(root.optJSONArray("class_subject_templates"))
        val studyPlans = parseStudyPlans(root.optJSONArray("study_plans"))
        val timetable = parseTimetable(root.optJSONArray("timetable_entries"))
        val notices = parseNotices(root.optJSONArray("notices"))
        val users = parseUsers(root.optJSONArray("user_accounts"))

        db.withTransaction {
            db.examDao().deleteAllRemarks()
            db.examDao().deleteAllMarks()
            db.examDao().deleteAllSubjects()
            db.examDao().deleteAllExams()
            db.attendanceDao().deleteAll()
            db.feeDao().deleteAll()
            db.studyPlanDao().deleteAll()
            db.classSubjectDao().deleteAll()
            db.timetableDao().deleteAll()
            db.noticeDao().deleteAll()
            db.studentDao().deleteAll()
            db.academyProfileDao().deleteAll()
            db.userDao().deleteAll()

            db.academyProfileDao().insertAll(academies)
            if (students.isNotEmpty()) db.studentDao().insertAll(students)
            if (attendance.isNotEmpty()) db.attendanceDao().insertAll(attendance)
            if (fees.isNotEmpty()) db.feeDao().insertAll(fees)
            if (exams.isNotEmpty()) db.examDao().insertExams(exams)
            if (subjects.isNotEmpty()) db.examDao().insertSubjects(subjects)
            if (marks.isNotEmpty()) db.examDao().insertMarks(marks)
            if (remarks.isNotEmpty()) db.examDao().insertRemarks(remarks)
            if (classSubjects.isNotEmpty()) db.classSubjectDao().insertAll(classSubjects)
            if (studyPlans.isNotEmpty()) db.studyPlanDao().insertAll(studyPlans)
            if (timetable.isNotEmpty()) db.timetableDao().insertAll(timetable)
            if (notices.isNotEmpty()) db.noticeDao().insertAll(notices)
            if (users.isNotEmpty()) db.userDao().insertAll(users)
        }

        settingsObj?.let { s ->
            prefs.updateSettings(
                academyName = s.optString("academyName", academies.first().name),
                academyContact = s.optString("academyContact", academies.first().contactNumber),
                academyAddress = s.optString("academyAddress", academies.first().address),
                language = s.optString("language", "en"),
                isDarkMode = s.optBoolean("isDarkMode", false),
                currency = s.optString("currency", academies.first().currency),
                defaultMonthlyFee = s.optDouble("defaultMonthlyFee", academies.first().defaultMonthlyFee),
                sessionTimeoutMinutes = s.optInt("sessionTimeoutMinutes", 10),
                activeAcademyId = s.optLong("activeAcademyId", academies.first().id)
            )
        }

        return BackupSummary(
            exportedAt = root.optString("exportedAt", "Restored"),
            studentCount = students.size,
            attendanceCount = attendance.size,
            feeCount = fees.size,
            examCount = exams.size,
            noticeCount = notices.size,
            studyPlanCount = studyPlans.size,
            academyCount = academies.size
        )
    }

    private fun parseAcademies(arr: JSONArray?): List<AcademyProfileEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                AcademyProfileEntity(
                    id = o.optLong("id", 1L),
                    name = o.optString("name", "Ignite Science Academy"),
                    logoPath = o.optString("logoPath").ifBlank { null },
                    profileImagePath = o.optString("profileImagePath").ifBlank { null },
                    address = o.optString("address", "Main Science Campus, Lahore"),
                    contactNumber = o.optString("contactNumber", "+92 300 0000000"),
                    whatsappNumber = o.optString("whatsappNumber", "+92 300 0000000"),
                    pdfHeaderNote = o.optString("pdfHeaderNote", "Excellence in Science & Character"),
                    primaryColorHex = o.optString("primaryColorHex", "#1D4ED8"),
                    secondaryColorHex = o.optString("secondaryColorHex", "#6D28D9"),
                    currency = o.optString("currency", "PKR"),
                    defaultMonthlyFee = o.optDouble("defaultMonthlyFee", 3500.0),
                    passingPercentage = o.optDouble("passingPercentage", 33.0),
                    gradeAPlusThreshold = o.optDouble("gradeAPlusThreshold", 90.0),
                    gradeAThreshold = o.optDouble("gradeAThreshold", 80.0),
                    gradeBThreshold = o.optDouble("gradeBThreshold", 70.0),
                    gradeCThreshold = o.optDouble("gradeCThreshold", 60.0),
                    gradeDThreshold = o.optDouble("gradeDThreshold", 50.0),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseStudents(arr: JSONArray?): List<StudentEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                StudentEntity(
                    id = o.getLong("id"),
                    academyId = o.optLong("academyId", 1L),
                    studentCode = o.getString("studentCode"),
                    fullName = o.getString("fullName"),
                    fatherName = o.getString("fatherName"),
                    photoPath = o.optString("photoPath").ifBlank { null },
                    className = o.getString("className"),
                    section = o.optString("section", ""),
                    studyGroup = o.optString("studyGroup", "Science"),
                    rollNumber = o.getString("rollNumber"),
                    contactNumber = o.optString("contactNumber"),
                    parentContactNumber = o.optString("parentContactNumber"),
                    admissionDate = o.optString("admissionDate"),
                    monthlyFee = o.optDouble("monthlyFee", 0.0),
                    address = o.optString("address"),
                    notes = o.optString("notes"),
                    isActive = o.optBoolean("isActive", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseAttendance(arr: JSONArray?): List<AttendanceEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                AttendanceEntity(
                    id = o.getLong("id"),
                    studentId = o.getLong("studentId"),
                    date = o.getString("date"),
                    status = runCatching { AttendanceStatus.valueOf(o.getString("status")) }.getOrDefault(AttendanceStatus.PRESENT),
                    remarks = o.optString("remarks")
                )
            )
        }
    }

    private fun parseFees(arr: JSONArray?): List<FeePaymentEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                FeePaymentEntity(
                    id = o.getLong("id"),
                    studentId = o.getLong("studentId"),
                    feeMonth = o.getString("feeMonth"),
                    totalFee = o.getDouble("totalFee"),
                    amountPaid = o.getDouble("amountPaid"),
                    remainingBalance = o.getDouble("remainingBalance"),
                    paymentDate = o.getString("paymentDate"),
                    receiptNumber = o.getString("receiptNumber"),
                    notes = o.optString("notes")
                )
            )
        }
    }

    private fun parseExams(arr: JSONArray?): List<ExamEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ExamEntity(
                    id = o.getLong("id"),
                    academyId = o.optLong("academyId", 1L),
                    title = o.getString("title"),
                    examType = runCatching { ExamType.valueOf(o.optString("examType", "MONTHLY")) }.getOrDefault(ExamType.MONTHLY),
                    examDate = o.getString("examDate"),
                    className = o.getString("className"),
                    section = o.optString("section", ""),
                    studyGroup = o.optString("studyGroup", "Science"),
                    isUpcoming = o.optBoolean("isUpcoming", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseSubjects(arr: JSONArray?): List<ExamSubjectEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ExamSubjectEntity(
                    id = o.getLong("id"),
                    examId = o.getLong("examId"),
                    subjectName = o.getString("subjectName"),
                    totalMarks = o.getDouble("totalMarks")
                )
            )
        }
    }

    private fun parseMarks(arr: JSONArray?): List<ExamMarkEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ExamMarkEntity(
                    id = o.getLong("id"),
                    examId = o.getLong("examId"),
                    subjectId = o.getLong("subjectId"),
                    studentId = o.getLong("studentId"),
                    obtainedMarks = o.getDouble("obtainedMarks")
                )
            )
        }
    }

    private fun parseRemarks(arr: JSONArray?): List<ExamRemarkEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ExamRemarkEntity(
                    id = o.getLong("id"),
                    examId = o.getLong("examId"),
                    studentId = o.getLong("studentId"),
                    remarks = o.optString("remarks", "")
                )
            )
        }
    }

    private fun parseClassSubjects(arr: JSONArray?): List<ClassSubjectTemplateEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                ClassSubjectTemplateEntity(
                    id = o.getLong("id"),
                    academyId = o.optLong("academyId", 1L),
                    className = o.getString("className"),
                    studyGroup = o.optString("studyGroup", "General"),
                    subjectName = o.getString("subjectName"),
                    maxMarks = o.optDouble("maxMarks", 100.0),
                    isCompulsory = o.optBoolean("isCompulsory", true)
                )
            )
        }
    }

    private fun parseStudyPlans(arr: JSONArray?): List<StudyPlanEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val rawSid = o.optLong("studentId", -1L)
            add(
                StudyPlanEntity(
                    id = o.getLong("id"),
                    academyId = o.optLong("academyId", 1L),
                    period = runCatching { StudyPlanPeriod.valueOf(o.optString("period", "DAILY")) }.getOrDefault(StudyPlanPeriod.DAILY),
                    className = o.optString("className", ""),
                    studentId = if (rawSid > 0L) rawSid else null,
                    subjectName = o.optString("subjectName", ""),
                    chapter = o.optString("chapter", ""),
                    title = o.getString("title"),
                    description = o.optString("description", ""),
                    deadline = o.optString("deadline", ""),
                    priority = runCatching { TaskPriority.valueOf(o.optString("priority", "MEDIUM")) }.getOrDefault(TaskPriority.MEDIUM),
                    isCompleted = o.optBoolean("isCompleted", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseTimetable(arr: JSONArray?): List<TimetableEntryEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                TimetableEntryEntity(
                    id = o.getLong("id"),
                    academyId = o.optLong("academyId", 1L),
                    className = o.getString("className"),
                    dayOfWeek = o.getString("dayOfWeek"),
                    subjectName = o.getString("subjectName"),
                    teacherName = o.getString("teacherName"),
                    startTime = o.getString("startTime"),
                    endTime = o.getString("endTime")
                )
            )
        }
    }

    private fun parseNotices(arr: JSONArray?): List<NoticeEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                NoticeEntity(
                    id = o.getLong("id"),
                    academyId = o.optLong("academyId", 1L),
                    title = o.getString("title"),
                    body = o.getString("body"),
                    category = runCatching { NoticeCategory.valueOf(o.getString("category")) }.getOrDefault(NoticeCategory.GENERAL),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private fun parseUsers(arr: JSONArray?): List<UserAccountEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                UserAccountEntity(
                    id = o.getLong("id"),
                    username = o.getString("username"),
                    displayName = o.getString("displayName"),
                    role = runCatching { UserRole.valueOf(o.getString("role")) }.getOrDefault(UserRole.ADMIN),
                    passwordHash = o.getString("passwordHash"),
                    passwordSalt = o.getString("passwordSalt"),
                    isActive = o.optBoolean("isActive", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }
}
