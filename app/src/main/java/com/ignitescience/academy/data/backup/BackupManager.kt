package com.ignitescience.academy.data.backup

import android.content.Context
import androidx.room.withTransaction
import com.ignitescience.academy.data.db.AcademyDatabase
import com.ignitescience.academy.data.entity.AttendanceEntity
import com.ignitescience.academy.data.entity.AttendanceStatus
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.data.entity.ExamMarkEntity
import com.ignitescience.academy.data.entity.ExamSubjectEntity
import com.ignitescience.academy.data.entity.FeePaymentEntity
import com.ignitescience.academy.data.entity.NoticeCategory
import com.ignitescience.academy.data.entity.NoticeEntity
import com.ignitescience.academy.data.entity.StudentEntity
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
    val noticeCount: Int
)

class BackupManager(
    private val context: Context,
    private val db: AcademyDatabase,
    private val prefs: AcademyPreferences
) {
    suspend fun exportBackupJson(): Pair<File, BackupSummary> {
        val students = db.studentDao().getAllOnce()
        val attendance = db.attendanceDao().getAllOnce()
        val fees = db.feeDao().getAllOnce()
        val exams = db.examDao().getAllExamsOnce()
        val subjects = db.examDao().getAllSubjectsOnce()
        val marks = db.examDao().getAllMarksOnce()
        val timetable = db.timetableDao().getAllOnce()
        val notices = db.noticeDao().getAllOnce()
        val users = db.userDao().getAllOnce()
        val settings = prefs.settingsFlow.first()

        val exportedAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        val root = JSONObject().apply {
            put("app", "Ignite Science Academy")
            put("version", "2.0.0")
            put("schemaVersion", 1)
            put("exportedAt", exportedAt)

            put("settings", JSONObject().apply {
                put("academyName", settings.academyName)
                put("academyContact", settings.academyContact)
                put("academyAddress", settings.academyAddress)
                put("language", settings.language)
                put("isDarkMode", settings.isDarkMode)
                put("currency", settings.currency)
                put("defaultMonthlyFee", settings.defaultMonthlyFee)
                put("sessionTimeoutMinutes", settings.sessionTimeoutMinutes)
            })

            put("students", JSONArray().apply {
                students.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("studentCode", s.studentCode)
                        put("fullName", s.fullName)
                        put("fatherName", s.fatherName)
                        put("photoPath", s.photoPath ?: "")
                        put("className", s.className)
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
                        put("title", e.title)
                        put("examDate", e.examDate)
                        put("className", e.className)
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

            put("timetable_entries", JSONArray().apply {
                timetable.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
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
        val file = File(backupsDir, "ignite_academy_backup_$stamp.json")
        file.writeText(root.toString(2))

        prefs.setLastBackupDate(exportedAt)

        return file to BackupSummary(
            exportedAt = exportedAt,
            studentCount = students.size,
            attendanceCount = attendance.size,
            feeCount = fees.size,
            examCount = exams.size,
            noticeCount = notices.size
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
            noticeCount = root.optJSONArray("notices")?.length() ?: 0
        )
    }

    suspend fun restoreFromJson(jsonString: String): BackupSummary {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "Ignite Science Academy") {
            "Unrecognized backup file."
        }

        val students = parseStudents(root.optJSONArray("students"))
        val attendance = parseAttendance(root.optJSONArray("attendance"))
        val fees = parseFees(root.optJSONArray("fee_payments"))
        val exams = parseExams(root.optJSONArray("exams"))
        val subjects = parseSubjects(root.optJSONArray("exam_subjects"))
        val marks = parseMarks(root.optJSONArray("exam_marks"))
        val timetable = parseTimetable(root.optJSONArray("timetable_entries"))
        val notices = parseNotices(root.optJSONArray("notices"))
        val users = parseUsers(root.optJSONArray("user_accounts"))

        db.withTransaction {
            db.examDao().deleteAllMarks()
            db.examDao().deleteAllSubjects()
            db.examDao().deleteAllExams()
            db.attendanceDao().deleteAll()
            db.feeDao().deleteAll()
            db.timetableDao().deleteAll()
            db.noticeDao().deleteAll()
            db.studentDao().deleteAll()
            db.userDao().deleteAll()

            if (students.isNotEmpty()) db.studentDao().insertAll(students)
            if (attendance.isNotEmpty()) db.attendanceDao().insertAll(attendance)
            if (fees.isNotEmpty()) db.feeDao().insertAll(fees)
            if (exams.isNotEmpty()) db.examDao().insertExams(exams)
            if (subjects.isNotEmpty()) db.examDao().insertSubjects(subjects)
            if (marks.isNotEmpty()) db.examDao().insertMarks(marks)
            if (timetable.isNotEmpty()) db.timetableDao().insertAll(timetable)
            if (notices.isNotEmpty()) db.noticeDao().insertAll(notices)
            if (users.isNotEmpty()) db.userDao().insertAll(users)
        }

        root.optJSONObject("settings")?.let { s ->
            prefs.updateSettings(
                academyName = s.optString("academyName", "Ignite Science Academy"),
                academyContact = s.optString("academyContact", ""),
                academyAddress = s.optString("academyAddress", ""),
                language = s.optString("language", "en"),
                isDarkMode = s.optBoolean("isDarkMode", false),
                currency = s.optString("currency", "PKR"),
                defaultMonthlyFee = s.optDouble("defaultMonthlyFee", 3500.0),
                sessionTimeoutMinutes = s.optInt("sessionTimeoutMinutes", 10)
            )
        }

        return BackupSummary(
            exportedAt = root.optString("exportedAt", "Restored"),
            studentCount = students.size,
            attendanceCount = attendance.size,
            feeCount = fees.size,
            examCount = exams.size,
            noticeCount = notices.size
        )
    }

    private fun parseStudents(arr: JSONArray?): List<StudentEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                StudentEntity(
                    id = o.getLong("id"),
                    studentCode = o.getString("studentCode"),
                    fullName = o.getString("fullName"),
                    fatherName = o.getString("fatherName"),
                    photoPath = o.optString("photoPath").ifBlank { null },
                    className = o.getString("className"),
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
                    status = AttendanceStatus.valueOf(o.getString("status")),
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
                    title = o.getString("title"),
                    examDate = o.getString("examDate"),
                    className = o.getString("className"),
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

    private fun parseTimetable(arr: JSONArray?): List<TimetableEntryEntity> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                TimetableEntryEntity(
                    id = o.getLong("id"),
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
                    title = o.getString("title"),
                    body = o.getString("body"),
                    category = NoticeCategory.valueOf(o.getString("category")),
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
                    role = UserRole.valueOf(o.getString("role")),
                    passwordHash = o.getString("passwordHash"),
                    passwordSalt = o.getString("passwordSalt"),
                    isActive = o.optBoolean("isActive", true),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }
}
