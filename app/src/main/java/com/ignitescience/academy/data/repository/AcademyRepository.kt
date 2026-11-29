package com.ignitescience.academy.data.repository

import com.ignitescience.academy.data.curriculum.PunjabCurriculum
import com.ignitescience.academy.data.db.AcademyDatabase
import com.ignitescience.academy.data.entity.AcademyProfileEntity
import com.ignitescience.academy.data.entity.AttendanceEntity
import com.ignitescience.academy.data.entity.AttendanceStatus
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

class AcademyRepository(private val db: AcademyDatabase) {
    val academyProfiles: Flow<List<AcademyProfileEntity>> = db.academyProfileDao().observeAll()
    val students: Flow<List<StudentEntity>> = db.studentDao().observeAll()
    val attendance: Flow<List<AttendanceEntity>> = db.attendanceDao().observeAll()
    val fees: Flow<List<FeePaymentEntity>> = db.feeDao().observeAll()
    val exams: Flow<List<ExamEntity>> = db.examDao().observeAllExams()
    val examSubjects: Flow<List<ExamSubjectEntity>> = db.examDao().observeAllSubjects()
    val examMarks: Flow<List<ExamMarkEntity>> = db.examDao().observeAllMarks()
    val examRemarks: Flow<List<ExamRemarkEntity>> = db.examDao().observeAllRemarks()
    val classSubjects: Flow<List<ClassSubjectTemplateEntity>> = db.classSubjectDao().observeAll()
    val studyPlans: Flow<List<StudyPlanEntity>> = db.studyPlanDao().observeAll()
    val timetable: Flow<List<TimetableEntryEntity>> = db.timetableDao().observeAll()
    val notices: Flow<List<NoticeEntity>> = db.noticeDao().observeAll()
    val users: Flow<List<UserAccountEntity>> = db.userDao().observeAll()

    suspend fun ensureDefaultAcademyAndCurriculum(): Long {
        var profiles = db.academyProfileDao().getAllOnce()
        if (profiles.isEmpty()) {
            val defaultId = db.academyProfileDao().upsert(AcademyProfileEntity(id = 1L))
            profiles = db.academyProfileDao().getAllOnce()
            if (profiles.isEmpty()) return defaultId
        }
        val firstAcademyId = profiles.first().id
        val existingTemplates = db.classSubjectDao().getAllOnce()
        if (existingTemplates.isEmpty()) {
            db.classSubjectDao().insertAll(PunjabCurriculum.buildAllPunjabTemplates(firstAcademyId))
        }
        return firstAcademyId
    }

    suspend fun saveAcademyProfile(profile: AcademyProfileEntity): Long {
        val savedId = db.academyProfileDao().upsert(profile)
        val effectiveId = if (profile.id == 0L) savedId else profile.id
        val hasTemplates = db.classSubjectDao().getAllOnce().any { it.academyId == effectiveId }
        if (!hasTemplates) {
            db.classSubjectDao().insertAll(PunjabCurriculum.buildAllPunjabTemplates(effectiveId))
        }
        return effectiveId
    }

    suspend fun deleteAcademyProfile(profile: AcademyProfileEntity): Result<Unit> = runCatching {
        val all = db.academyProfileDao().getAllOnce()
        require(all.size > 1) { "At least one academy profile must remain active." }
        db.academyProfileDao().delete(profile)
    }

    suspend fun saveStudent(student: StudentEntity): Result<Long> = runCatching {
        val dup = db.studentDao().countDuplicateRoll(
            student.academyId,
            student.className,
            student.rollNumber,
            student.id
        )
        require(dup == 0) { "Roll number ${student.rollNumber} already exists in ${student.className}." }
        if (student.id == 0L) {
            db.studentDao().insert(student)
        } else {
            db.studentDao().update(student)
            student.id
        }
    }

    suspend fun deleteStudent(student: StudentEntity) = db.studentDao().delete(student)

    suspend fun markAttendance(studentId: Long, date: String, status: AttendanceStatus, remarks: String = "") {
        val existing = db.attendanceDao().getByStudentAndDate(studentId, date)
        val entity = existing?.copy(status = status, remarks = remarks)
            ?: AttendanceEntity(studentId = studentId, date = date, status = status, remarks = remarks)
        db.attendanceDao().upsert(entity)
    }

    suspend fun recordFeePayment(
        studentId: Long,
        feeMonth: String,
        totalFee: Double,
        additionalPayment: Double,
        paymentDate: String,
        notes: String
    ): FeePaymentEntity {
        val existing = db.feeDao().getByStudentAndMonth(studentId, feeMonth)
        val cumulativePaid = ((existing?.amountPaid ?: 0.0) + additionalPayment).coerceAtMost(totalFee)
        val remaining = (totalFee - cumulativePaid).coerceAtLeast(0.0)
        val receipt = existing?.receiptNumber ?: "ISA-${feeMonth.replace("-", "")}-${(1000..9999).random()}"
        val entry = FeePaymentEntity(
            id = existing?.id ?: 0L,
            studentId = studentId,
            feeMonth = feeMonth,
            totalFee = totalFee,
            amountPaid = cumulativePaid,
            remainingBalance = remaining,
            paymentDate = paymentDate,
            receiptNumber = receipt,
            notes = notes
        )
        val savedId = db.feeDao().upsert(entry)
        return entry.copy(id = savedId)
    }

    suspend fun deleteFeePayment(payment: FeePaymentEntity) = db.feeDao().delete(payment)

    suspend fun saveExamWithSubjects(
        exam: ExamEntity,
        subjects: List<Pair<String, Double>>
    ): Long {
        val examId = db.examDao().insertExam(exam)
        subjects.forEach { (name, maxMarks) ->
            if (name.isNotBlank() && maxMarks > 0) {
                db.examDao().insertSubject(
                    ExamSubjectEntity(examId = examId, subjectName = name.trim(), totalMarks = maxMarks)
                )
            }
        }
        return examId
    }

    suspend fun addExamSubject(examId: Long, subjectName: String, totalMarks: Double) {
        db.examDao().insertSubject(
            ExamSubjectEntity(examId = examId, subjectName = subjectName.trim(), totalMarks = totalMarks)
        )
    }

    suspend fun deleteExam(exam: ExamEntity) = db.examDao().deleteExam(exam)

    suspend fun saveMark(examId: Long, subjectId: Long, studentId: Long, obtainedMarks: Double) {
        db.examDao().upsertMark(
            ExamMarkEntity(
                examId = examId,
                subjectId = subjectId,
                studentId = studentId,
                obtainedMarks = obtainedMarks
            )
        )
    }

    suspend fun saveExamRemark(examId: Long, studentId: Long, remarks: String) {
        db.examDao().upsertRemark(
            ExamRemarkEntity(examId = examId, studentId = studentId, remarks = remarks.trim())
        )
    }

    suspend fun saveClassSubject(template: ClassSubjectTemplateEntity): Long =
        db.classSubjectDao().upsert(template)

    suspend fun deleteClassSubject(template: ClassSubjectTemplateEntity) =
        db.classSubjectDao().delete(template)

    suspend fun resetPunjabTemplatesForClass(academyId: Long, className: String, studyGroup: String) {
        val seeds = PunjabCurriculum.defaultSubjectsFor(className, studyGroup)
        val items = seeds.map {
            ClassSubjectTemplateEntity(
                academyId = academyId,
                className = className,
                studyGroup = studyGroup,
                subjectName = it.subjectName,
                maxMarks = it.maxMarks,
                isCompulsory = it.isCompulsory
            )
        }
        db.classSubjectDao().insertAll(items)
    }

    suspend fun saveStudyPlan(plan: StudyPlanEntity): Long =
        db.studyPlanDao().upsert(plan)

    suspend fun deleteStudyPlan(plan: StudyPlanEntity) =
        db.studyPlanDao().delete(plan)

    suspend fun saveTimetableEntry(entry: TimetableEntryEntity) = db.timetableDao().upsert(entry)
    suspend fun deleteTimetableEntry(entry: TimetableEntryEntity) = db.timetableDao().delete(entry)

    suspend fun saveNotice(notice: NoticeEntity) = db.noticeDao().upsert(notice)
    suspend fun deleteNotice(notice: NoticeEntity) = db.noticeDao().delete(notice)

    suspend fun ensureUserAccount(user: UserAccountEntity) = db.userDao().upsert(user)
}
