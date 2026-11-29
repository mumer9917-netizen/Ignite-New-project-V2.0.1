package com.ignitescience.academy.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AttendanceStatus {
    PRESENT, ABSENT, LEAVE
}

enum class NoticeCategory {
    EXAM, HOLIDAY, FEE, GENERAL
}

enum class UserRole {
    ADMIN, TEACHER, ACCOUNTANT
}

enum class ExamType(val displayName: String) {
    MONTHLY("Monthly Test"),
    WEEKLY("Weekly Test"),
    DAILY("Daily Test"),
    REGULAR("Regular Test"),
    SURPRISE("Surprise Test"),
    MIDTERM("Midterm Examination"),
    FINAL("Final Examination"),
    CUSTOM("Custom Examination")
}

enum class StudyPlanPeriod {
    DAILY, WEEKLY, MONTHLY, EXAM_PREP
}

enum class TaskPriority {
    HIGH, MEDIUM, LOW
}

@Entity(tableName = "academy_profiles")
data class AcademyProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "Ignite Science Academy",
    val logoPath: String? = null,
    val profileImagePath: String? = null,
    val address: String = "Main Science Campus, Lahore",
    val contactNumber: String = "+92 300 0000000",
    val whatsappNumber: String = "+92 300 0000000",
    val pdfHeaderNote: String = "Excellence in Science & Character",
    val primaryColorHex: String = "#1D4ED8",
    val secondaryColorHex: String = "#6D28D9",
    val currency: String = "PKR",
    val defaultMonthlyFee: Double = 3500.0,
    val passingPercentage: Double = 33.0,
    val gradeAThreshold: Double = 80.0,
    val gradeAPlusThreshold: Double = 90.0,
    val gradeBThreshold: Double = 70.0,
    val gradeCThreshold: Double = 60.0,
    val gradeDThreshold: Double = 50.0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "students",
    indices = [
        Index(value = ["studentCode"], unique = true),
        Index(value = ["academyId", "className", "rollNumber"], unique = true),
        Index(value = ["academyId"])
    ]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academyId: Long = 1L,
    val studentCode: String,
    val fullName: String,
    val fatherName: String,
    val photoPath: String? = null,
    val className: String,
    val section: String = "",
    val studyGroup: String = "Science",
    val rollNumber: String,
    val contactNumber: String,
    val parentContactNumber: String,
    val admissionDate: String,
    val monthlyFee: Double,
    val address: String,
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["date"]),
        Index(value = ["studentId", "date"], unique = true)
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val date: String,
    val status: AttendanceStatus,
    val remarks: String = ""
)

@Entity(
    tableName = "fee_payments",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["feeMonth"]),
        Index(value = ["receiptNumber"], unique = true)
    ]
)
data class FeePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val feeMonth: String,
    val totalFee: Double,
    val amountPaid: Double,
    val remainingBalance: Double,
    val paymentDate: String,
    val receiptNumber: String,
    val notes: String = ""
)

@Entity(
    tableName = "exams",
    indices = [Index(value = ["academyId"])]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academyId: Long = 1L,
    val title: String,
    val examType: ExamType = ExamType.MONTHLY,
    val examDate: String,
    val className: String,
    val section: String = "",
    val studyGroup: String = "Science",
    val isUpcoming: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exam_subjects",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["examId"])]
)
data class ExamSubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val subjectName: String,
    val totalMarks: Double
)

@Entity(
    tableName = "exam_marks",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExamSubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["examId"]),
        Index(value = ["subjectId"]),
        Index(value = ["studentId"]),
        Index(value = ["examId", "subjectId", "studentId"], unique = true)
    ]
)
data class ExamMarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val subjectId: Long,
    val studentId: Long,
    val obtainedMarks: Double
)

@Entity(
    tableName = "exam_remarks",
    foreignKeys = [
        ForeignKey(
            entity = ExamEntity::class,
            parentColumns = ["id"],
            childColumns = ["examId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["examId", "studentId"], unique = true),
        Index(value = ["studentId"])
    ]
)
data class ExamRemarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val examId: Long,
    val studentId: Long,
    val remarks: String = ""
)

@Entity(
    tableName = "class_subject_templates",
    indices = [
        Index(value = ["academyId", "className", "studyGroup", "subjectName"], unique = true),
        Index(value = ["academyId"])
    ]
)
data class ClassSubjectTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academyId: Long = 1L,
    val className: String,
    val studyGroup: String,
    val subjectName: String,
    val maxMarks: Double = 100.0,
    val isCompulsory: Boolean = true
)

@Entity(
    tableName = "study_plans",
    indices = [
        Index(value = ["academyId"]),
        Index(value = ["studentId"])
    ]
)
data class StudyPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academyId: Long = 1L,
    val period: StudyPlanPeriod = StudyPlanPeriod.DAILY,
    val className: String,
    val studentId: Long? = null,
    val subjectName: String,
    val chapter: String = "",
    val title: String,
    val description: String = "",
    val deadline: String,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "timetable_entries",
    indices = [Index(value = ["academyId"])]
)
data class TimetableEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academyId: Long = 1L,
    val className: String,
    val dayOfWeek: String,
    val subjectName: String,
    val teacherName: String,
    val startTime: String,
    val endTime: String
)

@Entity(
    tableName = "notices",
    indices = [Index(value = ["academyId"])]
)
data class NoticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val academyId: Long = 1L,
    val title: String,
    val body: String,
    val category: NoticeCategory,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "user_accounts",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val displayName: String,
    val role: UserRole,
    val passwordHash: String,
    val passwordSalt: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
