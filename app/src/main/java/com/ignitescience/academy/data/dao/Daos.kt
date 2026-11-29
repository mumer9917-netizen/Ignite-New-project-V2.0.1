package com.ignitescience.academy.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ignitescience.academy.data.entity.AcademyProfileEntity
import com.ignitescience.academy.data.entity.AttendanceEntity
import com.ignitescience.academy.data.entity.ClassSubjectTemplateEntity
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.data.entity.ExamMarkEntity
import com.ignitescience.academy.data.entity.ExamRemarkEntity
import com.ignitescience.academy.data.entity.ExamSubjectEntity
import com.ignitescience.academy.data.entity.FeePaymentEntity
import com.ignitescience.academy.data.entity.NoticeEntity
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.data.entity.StudyPlanEntity
import com.ignitescience.academy.data.entity.TimetableEntryEntity
import com.ignitescience.academy.data.entity.UserAccountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AcademyProfileDao {
    @Query("SELECT * FROM academy_profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<AcademyProfileEntity>>

    @Query("SELECT * FROM academy_profiles ORDER BY id ASC")
    suspend fun getAllOnce(): List<AcademyProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: AcademyProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(profiles: List<AcademyProfileEntity>)

    @Delete
    suspend fun delete(profile: AcademyProfileEntity)

    @Query("DELETE FROM academy_profiles")
    suspend fun deleteAll()
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY fullName ASC")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY id ASC")
    suspend fun getAllOnce(): List<StudentEntity>

    @Query("SELECT * FROM students WHERE id = :id")
    fun observeById(id: Long): Flow<StudentEntity?>

    @Query("SELECT * FROM students WHERE id = :id")
    suspend fun getById(id: Long): StudentEntity?

    @Query("SELECT COUNT(*) FROM students WHERE academyId = :academyId AND className = :className AND rollNumber = :rollNumber AND id != :excludeId")
    suspend fun countDuplicateRoll(academyId: Long, className: String, rollNumber: String, excludeId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(student: StudentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(students: List<StudentEntity>)

    @Update
    suspend fun update(student: StudentEntity)

    @Delete
    suspend fun delete(student: StudentEntity)

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance ORDER BY date DESC")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance ORDER BY id ASC")
    suspend fun getAllOnce(): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE studentId = :studentId AND date = :date LIMIT 1")
    suspend fun getByStudentAndDate(studentId: Long, date: String): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(attendance: AttendanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AttendanceEntity>)

    @Query("DELETE FROM attendance")
    suspend fun deleteAll()
}

@Dao
interface FeeDao {
    @Query("SELECT * FROM fee_payments ORDER BY paymentDate DESC, id DESC")
    fun observeAll(): Flow<List<FeePaymentEntity>>

    @Query("SELECT * FROM fee_payments ORDER BY id ASC")
    suspend fun getAllOnce(): List<FeePaymentEntity>

    @Query("SELECT * FROM fee_payments WHERE studentId = :studentId AND feeMonth = :month LIMIT 1")
    suspend fun getByStudentAndMonth(studentId: Long, month: String): FeePaymentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: FeePaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<FeePaymentEntity>)

    @Delete
    suspend fun delete(payment: FeePaymentEntity)

    @Query("DELETE FROM fee_payments")
    suspend fun deleteAll()
}

@Dao
interface ExamDao {
    @Query("SELECT * FROM exams ORDER BY examDate DESC, id DESC")
    fun observeAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exam_subjects ORDER BY id ASC")
    fun observeAllSubjects(): Flow<List<ExamSubjectEntity>>

    @Query("SELECT * FROM exam_marks ORDER BY id ASC")
    fun observeAllMarks(): Flow<List<ExamMarkEntity>>

    @Query("SELECT * FROM exam_remarks ORDER BY id ASC")
    fun observeAllRemarks(): Flow<List<ExamRemarkEntity>>

    @Query("SELECT * FROM exams ORDER BY id ASC")
    suspend fun getAllExamsOnce(): List<ExamEntity>

    @Query("SELECT * FROM exam_subjects ORDER BY id ASC")
    suspend fun getAllSubjectsOnce(): List<ExamSubjectEntity>

    @Query("SELECT * FROM exam_marks ORDER BY id ASC")
    suspend fun getAllMarksOnce(): List<ExamMarkEntity>

    @Query("SELECT * FROM exam_remarks ORDER BY id ASC")
    suspend fun getAllRemarksOnce(): List<ExamRemarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExams(exams: List<ExamEntity>)

    @Update
    suspend fun updateExam(exam: ExamEntity)

    @Delete
    suspend fun deleteExam(exam: ExamEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: ExamSubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<ExamSubjectEntity>)

    @Delete
    suspend fun deleteSubject(subject: ExamSubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMark(mark: ExamMarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarks(marks: List<ExamMarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRemark(remark: ExamRemarkEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRemarks(remarks: List<ExamRemarkEntity>)

    @Query("DELETE FROM exam_remarks")
    suspend fun deleteAllRemarks()

    @Query("DELETE FROM exam_marks")
    suspend fun deleteAllMarks()

    @Query("DELETE FROM exam_subjects")
    suspend fun deleteAllSubjects()

    @Query("DELETE FROM exams")
    suspend fun deleteAllExams()
}

@Dao
interface ClassSubjectDao {
    @Query("SELECT * FROM class_subject_templates ORDER BY className ASC, studyGroup ASC, subjectName ASC")
    fun observeAll(): Flow<List<ClassSubjectTemplateEntity>>

    @Query("SELECT * FROM class_subject_templates ORDER BY id ASC")
    suspend fun getAllOnce(): List<ClassSubjectTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ClassSubjectTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ClassSubjectTemplateEntity>)

    @Delete
    suspend fun delete(item: ClassSubjectTemplateEntity)

    @Query("DELETE FROM class_subject_templates")
    suspend fun deleteAll()
}

@Dao
interface StudyPlanDao {
    @Query("SELECT * FROM study_plans ORDER BY isCompleted ASC, deadline ASC, id DESC")
    fun observeAll(): Flow<List<StudyPlanEntity>>

    @Query("SELECT * FROM study_plans ORDER BY id ASC")
    suspend fun getAllOnce(): List<StudyPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(plan: StudyPlanEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(plans: List<StudyPlanEntity>)

    @Delete
    suspend fun delete(plan: StudyPlanEntity)

    @Query("DELETE FROM study_plans")
    suspend fun deleteAll()
}

@Dao
interface TimetableDao {
    @Query("SELECT * FROM timetable_entries ORDER BY startTime ASC")
    fun observeAll(): Flow<List<TimetableEntryEntity>>

    @Query("SELECT * FROM timetable_entries ORDER BY id ASC")
    suspend fun getAllOnce(): List<TimetableEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TimetableEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<TimetableEntryEntity>)

    @Delete
    suspend fun delete(entry: TimetableEntryEntity)

    @Query("DELETE FROM timetable_entries")
    suspend fun deleteAll()
}

@Dao
interface NoticeDao {
    @Query("SELECT * FROM notices ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<NoticeEntity>>

    @Query("SELECT * FROM notices ORDER BY id ASC")
    suspend fun getAllOnce(): List<NoticeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(notice: NoticeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notices: List<NoticeEntity>)

    @Delete
    suspend fun delete(notice: NoticeEntity)

    @Query("DELETE FROM notices")
    suspend fun deleteAll()
}

@Dao
interface UserDao {
    @Query("SELECT * FROM user_accounts ORDER BY id ASC")
    fun observeAll(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts ORDER BY id ASC")
    suspend fun getAllOnce(): List<UserAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<UserAccountEntity>)

    @Query("DELETE FROM user_accounts")
    suspend fun deleteAll()
}
