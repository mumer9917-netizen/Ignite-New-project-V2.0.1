package com.ignitescience.academy.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ignitescience.academy.data.dao.AttendanceDao
import com.ignitescience.academy.data.dao.ExamDao
import com.ignitescience.academy.data.dao.FeeDao
import com.ignitescience.academy.data.dao.NoticeDao
import com.ignitescience.academy.data.dao.StudentDao
import com.ignitescience.academy.data.dao.TimetableDao
import com.ignitescience.academy.data.dao.UserDao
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
}

@Database(
    entities = [
        StudentEntity::class,
        AttendanceEntity::class,
        FeePaymentEntity::class,
        ExamEntity::class,
        ExamSubjectEntity::class,
        ExamMarkEntity::class,
        TimetableEntryEntity::class,
        NoticeEntity::class,
        UserAccountEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(AcademyTypeConverters::class)
abstract class AcademyDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun feeDao(): FeeDao
    abstract fun examDao(): ExamDao
    abstract fun timetableDao(): TimetableDao
    abstract fun noticeDao(): NoticeDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: AcademyDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema evolution hook for future version upgrades without destructive data loss.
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
