package com.ignitescience.academy.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ignitescience.academy.data.dao.AcademyProfileDao
import com.ignitescience.academy.data.dao.AttendanceDao
import com.ignitescience.academy.data.dao.ClassSubjectDao
import com.ignitescience.academy.data.dao.ExamDao
import com.ignitescience.academy.data.dao.FeeDao
import com.ignitescience.academy.data.dao.NoticeDao
import com.ignitescience.academy.data.dao.StudentDao
import com.ignitescience.academy.data.dao.StudyPlanDao
import com.ignitescience.academy.data.dao.TimetableDao
import com.ignitescience.academy.data.dao.UserDao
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

class AcademyTypeConverters {
    @TypeConverter
    fun fromAttendanceStatus(value: AttendanceStatus): String = value.name

    @TypeConverter
    fun toAttendanceStatus(value: String): AttendanceStatus =
        runCatching { AttendanceStatus.valueOf(value) }.getOrDefault(AttendanceStatus.PRESENT)

    @TypeConverter
    fun fromNoticeCategory(value: NoticeCategory): String = value.name

    @TypeConverter
    fun toNoticeCategory(value: String): NoticeCategory =
        runCatching { NoticeCategory.valueOf(value) }.getOrDefault(NoticeCategory.GENERAL)

    @TypeConverter
    fun fromUserRole(value: UserRole): String = value.name

    @TypeConverter
    fun toUserRole(value: String): UserRole =
        runCatching { UserRole.valueOf(value) }.getOrDefault(UserRole.ADMIN)

    @TypeConverter
    fun fromExamType(value: ExamType): String = value.name

    @TypeConverter
    fun toExamType(value: String): ExamType =
        runCatching { ExamType.valueOf(value) }.getOrDefault(ExamType.MONTHLY)

    @TypeConverter
    fun fromStudyPlanPeriod(value: StudyPlanPeriod): String = value.name

    @TypeConverter
    fun toStudyPlanPeriod(value: String): StudyPlanPeriod =
        runCatching { StudyPlanPeriod.valueOf(value) }.getOrDefault(StudyPlanPeriod.DAILY)

    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority =
        runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)
}

@Database(
    entities = [
        AcademyProfileEntity::class,
        StudentEntity::class,
        AttendanceEntity::class,
        FeePaymentEntity::class,
        ExamEntity::class,
        ExamSubjectEntity::class,
        ExamMarkEntity::class,
        ExamRemarkEntity::class,
        ClassSubjectTemplateEntity::class,
        StudyPlanEntity::class,
        TimetableEntryEntity::class,
        NoticeEntity::class,
        UserAccountEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(AcademyTypeConverters::class)
abstract class AcademyDatabase : RoomDatabase() {
    abstract fun academyProfileDao(): AcademyProfileDao
    abstract fun studentDao(): StudentDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun feeDao(): FeeDao
    abstract fun examDao(): ExamDao
    abstract fun classSubjectDao(): ClassSubjectDao
    abstract fun studyPlanDao(): StudyPlanDao
    abstract fun timetableDao(): TimetableDao
    abstract fun noticeDao(): NoticeDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AcademyDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS academy_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        logoPath TEXT,
                        profileImagePath TEXT,
                        address TEXT NOT NULL,
                        contactNumber TEXT NOT NULL,
                        whatsappNumber TEXT NOT NULL,
                        pdfHeaderNote TEXT NOT NULL,
                        primaryColorHex TEXT NOT NULL,
                        secondaryColorHex TEXT NOT NULL,
                        currency TEXT NOT NULL,
                        defaultMonthlyFee REAL NOT NULL,
                        passingPercentage REAL NOT NULL,
                        gradeAThreshold REAL NOT NULL,
                        gradeAPlusThreshold REAL NOT NULL,
                        gradeBThreshold REAL NOT NULL,
                        gradeCThreshold REAL NOT NULL,
                        gradeDThreshold REAL NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO academy_profiles (
                        id, name, logoPath, profileImagePath, address, contactNumber, whatsappNumber,
                        pdfHeaderNote, primaryColorHex, secondaryColorHex, currency, defaultMonthlyFee,
                        passingPercentage, gradeAThreshold, gradeAPlusThreshold, gradeBThreshold,
                        gradeCThreshold, gradeDThreshold, createdAt
                    ) VALUES (
                        1, 'Ignite Science Academy', NULL, NULL, 'Main Science Campus, Lahore',
                        '+92 300 0000000', '+92 300 0000000', 'Excellence in Science & Character',
                        '#1D4ED8', '#6D28D9', 'PKR', 3500.0, 33.0, 80.0, 90.0, 70.0, 60.0, 50.0,
                        strftime('%s','now') * 1000
                    )
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE students ADD COLUMN academyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE students ADD COLUMN section TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE students ADD COLUMN studyGroup TEXT NOT NULL DEFAULT 'Science'")
                db.execSQL("DROP INDEX IF EXISTS index_students_className_rollNumber")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_students_academyId_className_rollNumber ON students(academyId, className, rollNumber)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_students_academyId ON students(academyId)")

                db.execSQL("ALTER TABLE exams ADD COLUMN academyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE exams ADD COLUMN examType TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE exams ADD COLUMN section TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exams ADD COLUMN studyGroup TEXT NOT NULL DEFAULT 'Science'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exams_academyId ON exams(academyId)")

                db.execSQL("ALTER TABLE timetable_entries ADD COLUMN academyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_timetable_entries_academyId ON timetable_entries(academyId)")

                db.execSQL("ALTER TABLE notices ADD COLUMN academyId INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notices_academyId ON notices(academyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exam_remarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        examId INTEGER NOT NULL,
                        studentId INTEGER NOT NULL,
                        remarks TEXT NOT NULL,
                        FOREIGN KEY(examId) REFERENCES exams(id) ON DELETE CASCADE,
                        FOREIGN KEY(studentId) REFERENCES students(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_exam_remarks_examId_studentId ON exam_remarks(examId, studentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_exam_remarks_studentId ON exam_remarks(studentId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS class_subject_templates (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        academyId INTEGER NOT NULL,
                        className TEXT NOT NULL,
                        studyGroup TEXT NOT NULL,
                        subjectName TEXT NOT NULL,
                        maxMarks REAL NOT NULL,
                        isCompulsory INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_class_subject_templates_academyId_className_studyGroup_subjectName ON class_subject_templates(academyId, className, studyGroup, subjectName)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_class_subject_templates_academyId ON class_subject_templates(academyId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_plans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        academyId INTEGER NOT NULL,
                        period TEXT NOT NULL,
                        className TEXT NOT NULL,
                        studentId INTEGER,
                        subjectName TEXT NOT NULL,
                        chapter TEXT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        deadline TEXT NOT NULL,
                        priority TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_plans_academyId ON study_plans(academyId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_plans_studentId ON study_plans(studentId)")
            }
        }

        fun getInstance(context: Context): AcademyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AcademyDatabase::class.java,
                    "ignite_science_academy.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
