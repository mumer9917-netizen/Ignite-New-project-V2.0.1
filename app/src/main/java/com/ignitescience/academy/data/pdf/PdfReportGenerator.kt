package com.ignitescience.academy.data.pdf

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.ignitescience.academy.R
import com.ignitescience.academy.data.entity.AcademyProfileEntity
import com.ignitescience.academy.data.entity.AttendanceEntity
import com.ignitescience.academy.data.entity.AttendanceStatus
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.data.entity.ExamMarkEntity
import com.ignitescience.academy.data.entity.ExamSubjectEntity
import com.ignitescience.academy.data.entity.FeePaymentEntity
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.data.entity.TimetableEntryEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfReportGenerator(private val context: Context) {

    private val pageWidth = 595
    private val pageHeight = 842
    private val margin = 36f

    private fun reportsDir(): File = File(context.filesDir, "reports").apply { mkdirs() }

    private fun parseHexColor(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    private fun loadAcademyLogo(academy: AcademyProfileEntity): Bitmap? {
        val customPath = academy.logoPath
        if (!customPath.isNullOrBlank() && File(customPath).exists()) {
            runCatching { BitmapFactory.decodeFile(customPath) }.getOrNull()?.let { return it }
        }
        return runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.academy_logo) }.getOrNull()
    }

    private fun loadStudentPhoto(photoPath: String?): Bitmap? {
        if (photoPath.isNullOrBlank() || !File(photoPath).exists()) return null
        return runCatching { BitmapFactory.decodeFile(photoPath) }.getOrNull()
    }

    private fun drawBrandedHeader(
        canvas: Canvas,
        academy: AcademyProfileEntity,
        reportTitle: String,
        subtitle: String
    ): Float {
        val primary = parseHexColor(academy.primaryColorHex, Color.rgb(29, 78, 216))
        val headerPaint = Paint().apply { color = primary }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 102f, headerPaint)

        loadAcademyLogo(academy)?.let { bmp ->
            val dst = Rect(36, 18, 98, 80)
            canvas.drawBitmap(bmp, null, dst, null)
        }

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            textSize = 9.8f
            isAntiAlias = true
        }

        canvas.drawText(academy.name, 112f, 36f, titlePaint)
        canvas.drawText("${academy.address}  •  Ph: ${academy.contactNumber}  •  WA: ${academy.whatsappNumber}", 112f, 54f, subPaint)
        canvas.drawText("$reportTitle  |  $subtitle", 112f, 72f, subPaint)
        if (academy.pdfHeaderNote.isNotBlank()) {
            canvas.drawText(academy.pdfHeaderNote, 112f, 88f, subPaint)
        }

        val datePaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
            isAntiAlias = true
        }
        val generated = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("Generated: $generated", margin, 122f, datePaint)

        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(margin, 130f, pageWidth - margin, 130f, linePaint)
        return 148f
    }

    private fun drawFooter(canvas: Canvas, academy: AcademyProfileEntity, pageNumber: Int) {
        val paint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText("${academy.name} • ${academy.pdfHeaderNote.ifBlank { "Official Document" }}", margin, pageHeight - 24f, paint)
        canvas.drawText("Page $pageNumber", pageWidth - margin - 40f, pageHeight - 24f, paint)
    }

    private fun savePdf(document: PdfDocument, fileName: String): File {
        val file = File(reportsDir(), fileName)
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun generateFeeReceiptPdf(
        academy: AcademyProfileEntity,
        student: StudentEntity,
        payment: FeePaymentEntity
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas
        var y = drawBrandedHeader(canvas, academy, "Official Fee Receipt", "Receipt #${payment.receiptNumber}")
        val secondary = parseHexColor(academy.secondaryColorHex, Color.rgb(109, 40, 217))

        val labelPaint = Paint().apply { color = Color.rgb(71, 85, 105); textSize = 11f; isAntiAlias = true }
        val valuePaint = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val sectionPaint = Paint().apply { color = secondary; textSize = 13f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        canvas.drawText("Student & Receipt Details", margin, y, sectionPaint)
        y += 22f

        val classLabel = buildString {
            append(student.className)
            if (student.section.isNotBlank()) append(" (${student.section})")
            if (student.studyGroup.isNotBlank()) append(" • ${student.studyGroup}")
        }

        val rows = listOf(
            "Receipt Number" to payment.receiptNumber,
            "Payment Date" to payment.paymentDate,
            "Fee Month" to payment.feeMonth,
            "Student ID" to student.studentCode,
            "Student Name" to student.fullName,
            "Father Name" to student.fatherName,
            "Class & Roll No" to "$classLabel — Roll #${student.rollNumber}",
            "Total Monthly Fee" to "${academy.currency} ${"%.0f".format(payment.totalFee)}",
            "Amount Paid" to "${academy.currency} ${"%.0f".format(payment.amountPaid)}",
            "Remaining Balance" to "${academy.currency} ${"%.0f".format(payment.remainingBalance)}"
        )

        val borderPaint = Paint().apply { color = Color.rgb(226, 232, 240); style = Paint.Style.STROKE; strokeWidth = 1f }
        rows.forEach { (k, v) ->
            canvas.drawRect(margin, y - 14f, pageWidth - margin, y + 10f, borderPaint)
            canvas.drawText(k, margin + 10f, y, labelPaint)
            canvas.drawText(v, 240f, y, valuePaint)
            y += 24f
        }

        y += 28f
        canvas.drawText("Authorized Signature: ______________________", margin, y, labelPaint)
        drawFooter(canvas, academy, 1)
        doc.finishPage(page)
        return savePdf(doc, "receipt_${payment.receiptNumber}.pdf")
    }

    fun generateStudentListPdf(academy: AcademyProfileEntity, students: List<StudentEntity>): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, academy, "Student Directory", "Total: ${students.size}")
        val primary = parseHexColor(academy.primaryColorHex, Color.rgb(29, 78, 216))

        val headPaint = Paint().apply { color = primary; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val rowPaint = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 9.5f; isAntiAlias = true }

        fun drawHeaderRow(c: Canvas, yy: Float) {
            c.drawText("ID", margin, yy, headPaint)
            c.drawText("Name", 110f, yy, headPaint)
            c.drawText("Father", 230f, yy, headPaint)
            c.drawText("Class", 340f, yy, headPaint)
            c.drawText("Roll", 420f, yy, headPaint)
            c.drawText("Fee", 470f, yy, headPaint)
            c.drawText("Status", 525f, yy, headPaint)
        }

        drawHeaderRow(page.canvas, y)
        y += 18f

        students.forEach { s ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, academy, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, academy, "Student Directory", "Continued")
                drawHeaderRow(page.canvas, y)
                y += 18f
            }
            page.canvas.drawText(s.studentCode, margin, y, rowPaint)
            page.canvas.drawText(s.fullName.take(18), 110f, y, rowPaint)
            page.canvas.drawText(s.fatherName.take(16), 230f, y, rowPaint)
            page.canvas.drawText("${s.className}${if (s.section.isNotBlank()) " ${s.section}" else ""}".take(12), 340f, y, rowPaint)
            page.canvas.drawText(s.rollNumber, 420f, y, rowPaint)
            page.canvas.drawText("${s.monthlyFee.toInt()}", 470f, y, rowPaint)
            page.canvas.drawText(if (s.isActive) "Active" else "Inactive", 525f, y, rowPaint)
            y += 18f
        }

        drawFooter(page.canvas, academy, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "student_list_${System.currentTimeMillis()}.pdf")
    }

    fun generateStudentProfilePdf(
        academy: AcademyProfileEntity,
        student: StudentEntity,
        attendance: List<AttendanceEntity>,
        fees: List<FeePaymentEntity>,
        examSummaries: List<Triple<String, Double, Double>>,
        strengths: List<String> = emptyList(),
        weaknesses: List<String> = emptyList()
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas
        var y = drawBrandedHeader(c, academy, "Student Performance Report", "${student.fullName} (${student.studentCode})")

        val bold = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val text = Paint().apply { color = Color.rgb(51, 65, 85); textSize = 10f; isAntiAlias = true }

        loadStudentPhoto(student.photoPath)?.let { bmp ->
            val dst = Rect(pageWidth - 106, 142, pageWidth - 36, 212)
            c.drawBitmap(bmp, null, dst, null)
        }

        c.drawText("Personal & Academic Details", margin, y, bold); y += 18f
        c.drawText("Name: ${student.fullName}   |   Father: ${student.fatherName}", margin, y, text); y += 16f
        c.drawText("Class: ${student.className} ${student.section} (${student.studyGroup})   |   Roll: ${student.rollNumber}", margin, y, text); y += 16f
        c.drawText("Student Contact: ${student.contactNumber}   |   Parent: ${student.parentContactNumber}", margin, y, text); y += 16f
        c.drawText("Monthly Fee: ${academy.currency} ${student.monthlyFee.toInt()}   |   Admission: ${student.admissionDate}", margin, y, text); y += 26f

        val present = attendance.count { it.status == AttendanceStatus.PRESENT }
        val pct = if (attendance.isEmpty()) 0.0 else (present * 100.0 / attendance.size)
        c.drawText("Attendance Summary", margin, y, bold); y += 18f
        c.drawText("Total Marked: ${attendance.size}   |   Present: $present   |   Percentage: ${"%.1f".format(pct)}%", margin, y, text); y += 24f

        if (strengths.isNotEmpty() || weaknesses.isNotEmpty()) {
            c.drawText("Subject Strengths & Areas Needing Improvement", margin, y, bold); y += 16f
            c.drawText("Strengths (>=75%): ${if (strengths.isEmpty()) "None recorded yet" else strengths.joinToString(", ")}", margin, y, text); y += 15f
            c.drawText("Focus Areas (<50%): ${if (weaknesses.isEmpty()) "None identified" else weaknesses.joinToString(", ")}", margin, y, text); y += 24f
        }

        c.drawText("Recent Fee Payments (${fees.size})", margin, y, bold); y += 18f
        fees.take(5).forEach { f ->
            c.drawText("${f.feeMonth}  •  Paid: ${academy.currency} ${f.amountPaid.toInt()}  •  Bal: ${f.remainingBalance.toInt()}  •  #${f.receiptNumber}", margin, y, text)
            y += 15f
        }
        y += 14f

        c.drawText("Examination History (${examSummaries.size})", margin, y, bold); y += 18f
        examSummaries.take(8).forEach { (title, obt, tot) ->
            val p = if (tot > 0) (obt / tot) * 100.0 else 0.0
            val grade = gradeForPercentage(p, academy)
            c.drawText("$title: ${"%.1f".format(obt)} / ${tot.toInt()} (${"%.1f".format(p)}% • Grade $grade)", margin, y, text)
            y += 15f
        }

        drawFooter(c, academy, 1)
        doc.finishPage(page)
        return savePdf(doc, "performance_report_${student.studentCode}.pdf")
    }

    fun generateAttendanceReportPdf(
        academy: AcademyProfileEntity,
        date: String,
        rows: List<Pair<StudentEntity, AttendanceStatus?>>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, academy, "Attendance Report", "Date: $date")
        val primary = parseHexColor(academy.primaryColorHex, Color.rgb(29, 78, 216))
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 10f; isAntiAlias = true }
        val bold = Paint().apply { color = primary; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        val present = rows.count { it.second == AttendanceStatus.PRESENT }
        val absent = rows.count { it.second == AttendanceStatus.ABSENT }
        val leave = rows.count { it.second == AttendanceStatus.LEAVE }
        page.canvas.drawText("Summary — Present: $present   |   Absent: $absent   |   Leave: $leave", margin, y, bold)
        y += 22f

        rows.forEach { (student, status) ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, academy, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, academy, "Attendance Report", "Date: $date (Cont.)")
            }
            page.canvas.drawText("${student.rollNumber}  •  ${student.fullName} (${student.className})", margin, y, text)
            page.canvas.drawText(status?.name ?: "UNMARKED", 460f, y, bold)
            y += 17f
        }
        drawFooter(page.canvas, academy, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "attendance_$date.pdf")
    }

    fun generateFeeReportPdf(
        academy: AcademyProfileEntity,
        title: String,
        month: String,
        lines: List<String>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, academy, title, "Month: $month")
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 10f; isAntiAlias = true }
        lines.forEach { line ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, academy, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, academy, title, "Month: $month (Cont.)")
            }
            page.canvas.drawText(line, margin, y, text)
            y += 17f
        }
        drawFooter(page.canvas, academy, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "${title.lowercase().replace(" ", "_")}_$month.pdf")
    }

    fun generateExamResultPdf(
        academy: AcademyProfileEntity,
        exam: ExamEntity,
        subjects: List<ExamSubjectEntity>,
        studentRows: List<Triple<StudentEntity, Map<Long, Double>, Int>>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(
            page.canvas,
            academy,
            "Examination Summary",
            "${exam.title} (${exam.examType.displayName}) • ${exam.className}"
        )
        val primary = parseHexColor(academy.primaryColorHex, Color.rgb(29, 78, 216))
        val bold = Paint().apply { color = primary; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 9.5f; isAntiAlias = true }

        val maxTotal = subjects.sumOf { it.totalMarks }
        page.canvas.drawText("Pos   Student Name                 Obtained / Total      %      Grade   Status", margin, y, bold)
        y += 18f

        studentRows.forEach { (student, markMap, rank) ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, academy, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, academy, "Examination Summary", "${exam.title} (Cont.)")
                page.canvas.drawText("Pos   Student Name                 Obtained / Total      %      Grade   Status", margin, y, bold)
                y += 18f
            }
            val obt = subjects.sumOf { markMap[it.id] ?: 0.0 }
            val pct = if (maxTotal > 0) (obt / maxTotal) * 100.0 else 0.0
            val grade = gradeForPercentage(pct, academy)
            val status = if (pct >= academy.passingPercentage) "PASS" else "FAIL"
            page.canvas.drawText(
                "#$rank   ${student.fullName.take(22).padEnd(22)}   ${"%.1f".format(obt)} / ${maxTotal.toInt()}       ${"%.1f".format(pct)}%     $grade     $status",
                margin,
                y,
                text
            )
            y += 17f
        }

        drawFooter(page.canvas, academy, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "exam_${exam.id}_results.pdf")
    }

    fun generateIndividualResultCardPdf(
        academy: AcademyProfileEntity,
        exam: ExamEntity,
        student: StudentEntity,
        subjects: List<ExamSubjectEntity>,
        marks: List<ExamMarkEntity>,
        rank: Int,
        teacherRemarks: String = ""
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas
        var y = drawBrandedHeader(
            c,
            academy,
            "Official Student Result Card",
            "${exam.title} (${exam.examType.displayName}) • ${exam.examDate}"
        )

        val primary = parseHexColor(academy.primaryColorHex, Color.rgb(29, 78, 216))
        val secondary = parseHexColor(academy.secondaryColorHex, Color.rgb(109, 40, 217))
        val bold = Paint().apply { color = Color.rgb(15, 23, 42); textSize = 11f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val text = Paint().apply { color = Color.rgb(51, 65, 85); textSize = 10.5f; isAntiAlias = true }
        val headPaint = Paint().apply { color = Color.WHITE; textSize = 10f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        val borderPaint = Paint().apply { color = Color.rgb(203, 213, 225); style = Paint.Style.STROKE; strokeWidth = 1f }
        val headerFill = Paint().apply { color = primary }

        val photoBox = Rect(pageWidth - 108, 144, pageWidth - 36, 216)
        val studentPhoto = loadStudentPhoto(student.photoPath)
        if (studentPhoto != null) {
            c.drawBitmap(studentPhoto, null, photoBox, null)
            c.drawRect(photoBox, borderPaint)
        } else {
            c.drawRect(photoBox, borderPaint)
            val initials = student.fullName.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
            c.drawText(initials.ifBlank { "ST" }, photoBox.left + 24f, photoBox.top + 42f, bold)
        }

        c.drawText("Student Name: ${student.fullName}", margin, y, bold); y += 17f
        c.drawText("Father Name: ${student.fatherName}", margin, y, text); y += 17f
        val clsSec = buildString {
            append(student.className)
            if (student.section.isNotBlank()) append(" • Section ${student.section}")
            if (student.studyGroup.isNotBlank()) append(" (${student.studyGroup})")
        }
        c.drawText("Class & Section: $clsSec   |   Roll No: ${student.rollNumber}", margin, y, text); y += 17f
        c.drawText("Student ID: ${student.studentCode}   |   Exam Date: ${exam.examDate}", margin, y, text); y += 28f

        c.drawRect(margin, y - 16f, pageWidth - margin, y + 8f, headerFill)
        c.drawText("Subject", margin + 8f, y, headPaint)
        c.drawText("Total", 270f, y, headPaint)
        c.drawText("Obtained", 345f, y, headPaint)
        c.drawText("%", 435f, y, headPaint)
        c.drawText("Status", 495f, y, headPaint)
        y += 22f

        var totalMax = 0.0
        var totalObt = 0.0
        subjects.forEach { sub ->
            val obt = marks.firstOrNull { it.subjectId == sub.id }?.obtainedMarks ?: 0.0
            totalMax += sub.totalMarks
            totalObt += obt
            val subPct = if (sub.totalMarks > 0) (obt / sub.totalMarks) * 100.0 else 0.0
            val passedSub = subPct >= academy.passingPercentage

            c.drawRect(margin, y - 14f, pageWidth - margin, y + 8f, borderPaint)
            c.drawText(sub.subjectName.take(26), margin + 8f, y, text)
            c.drawText("${sub.totalMarks.toInt()}", 270f, y, text)
            c.drawText(if (obt % 1.0 == 0.0) "${obt.toInt()}" else "%.1f".format(obt), 345f, y, text)
            c.drawText("${"%.1f".format(subPct)}%", 435f, y, text)
            val stPaint = Paint(text).apply { color = if (passedSub) Color.rgb(22, 163, 74) else Color.rgb(220, 38, 38) }
            c.drawText(if (passedSub) "PASS" else "FAIL", 495f, y, stPaint)
            y += 22f
        }

        val pct = if (totalMax > 0) (totalObt / totalMax) * 100.0 else 0.0
        val grade = gradeForPercentage(pct, academy)
        val overallPass = pct >= academy.passingPercentage

        y += 12f
        val summaryBg = Paint().apply { color = Color.rgb(241, 245, 249) }
        c.drawRect(margin, y - 16f, pageWidth - margin, y + 36f, summaryBg)
        c.drawRect(margin, y - 16f, pageWidth - margin, y + 36f, borderPaint)

        val summaryPaint = Paint().apply { color = secondary; textSize = 11.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }
        c.drawText(
            "Grand Total: ${"%.1f".format(totalObt)} / ${totalMax.toInt()}    |    Percentage: ${"%.1f".format(pct)}%    |    Grade: $grade",
            margin + 10f,
            y,
            summaryPaint
        )
        c.drawText(
            "Class Position: #$rank    |    Overall Result: ${if (overallPass) "PASSED" else "NEEDS IMPROVEMENT (FAIL)"}",
            margin + 10f,
            y + 20f,
            bold
        )
        y += 58f

        c.drawText("Teacher Remarks:", margin, y, bold); y += 16f
        val remarksText = teacherRemarks.ifBlank {
            when {
                pct >= 85.0 -> "Outstanding academic performance. Keep up the dedication and excellence."
                pct >= 65.0 -> "Good progress. Consistent revision will help reach the top position."
                pct >= academy.passingPercentage -> "Satisfactory effort. Needs extra practice in weaker subjects."
                else -> "Requires focused attention, regular attendance, and remedial support."
            }
        }
        c.drawRect(margin, y - 14f, pageWidth - margin, y + 30f, borderPaint)
        c.drawText(remarksText.take(86), margin + 8f, y + 4f, text)
        y += 72f

        c.drawLine(margin, y, margin + 170f, y, borderPaint)
        c.drawText("Class Teacher Signature", margin + 12f, y + 14f, text)

        c.drawLine(pageWidth - margin - 170f, y, pageWidth - margin, y, borderPaint)
        c.drawText("Principal Signature", pageWidth - margin - 140f, y + 14f, text)

        drawFooter(c, academy, 1)
        doc.finishPage(page)
        return savePdf(doc, "result_card_${exam.id}_${student.studentCode}.pdf")
    }

    fun generateTimetablePdf(
        academy: AcademyProfileEntity,
        className: String,
        entries: List<TimetableEntryEntity>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, academy, "Weekly Class Timetable", "Class: $className")
        val primary = parseHexColor(academy.primaryColorHex, Color.rgb(29, 78, 216))
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 10f; isAntiAlias = true }
        val bold = Paint().apply { color = primary; textSize = 10.5f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); isAntiAlias = true }

        entries.groupBy { it.dayOfWeek }.forEach { (day, list) ->
            if (y > pageHeight - 70f) {
                drawFooter(page.canvas, academy, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, academy, "Weekly Class Timetable", "Class: $className (Cont.)")
            }
            page.canvas.drawText(day, margin, y, bold)
            y += 16f
            list.forEach { e ->
                if (y > pageHeight - 50f) {
                    drawFooter(page.canvas, academy, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    y = drawBrandedHeader(page.canvas, academy, "Weekly Class Timetable", "Class: $className (Cont.)")
                }
                page.canvas.drawText("${e.startTime} - ${e.endTime}   |   ${e.subjectName}   |   ${e.teacherName}", margin + 12f, y, text)
                y += 15f
            }
            y += 8f
        }

        drawFooter(page.canvas, academy, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "timetable_${className.replace(" ", "_")}.pdf")
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun sharePdfViaWhatsAppOrChooser(file: File, message: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        val whatsAppPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        val targetPkg = whatsAppPackages.firstOrNull { pkg ->
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.isSuccess
        }
        if (targetPkg != null) {
            baseIntent.setPackage(targetPkg)
            runCatching {
                context.startActivity(baseIntent)
                return
            }
        }
        baseIntent.setPackage(null)
        val chooser = Intent.createChooser(baseIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    companion object {
        fun gradeForPercentage(pct: Double, academy: AcademyProfileEntity? = null): String {
            val aPlus = academy?.gradeAPlusThreshold ?: 90.0
            val a = academy?.gradeAThreshold ?: 80.0
            val b = academy?.gradeBThreshold ?: 70.0
            val c = academy?.gradeCThreshold ?: 60.0
            val d = academy?.gradeDThreshold ?: 50.0
            return when {
                pct >= aPlus -> "A+"
                pct >= a -> "A"
                pct >= b -> "B"
                pct >= c -> "C"
                pct >= d -> "D"
                else -> "F"
            }
        }
    }
}
