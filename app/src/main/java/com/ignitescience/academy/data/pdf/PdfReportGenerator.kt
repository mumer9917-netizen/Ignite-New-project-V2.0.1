package com.ignitescience.academy.data.pdf

import android.content.Context
import android.content.Intent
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
import com.ignitescience.academy.data.entity.AttendanceEntity
import com.ignitescience.academy.data.entity.AttendanceStatus
import com.ignitescience.academy.data.entity.ExamEntity
import com.ignitescience.academy.data.entity.ExamMarkEntity
import com.ignitescience.academy.data.entity.ExamSubjectEntity
import com.ignitescience.academy.data.entity.FeePaymentEntity
import com.ignitescience.academy.data.entity.StudentEntity
import com.ignitescience.academy.data.entity.TimetableEntryEntity
import com.ignitescience.academy.data.prefs.AcademySettings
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

    private fun loadLogoBitmap(): Bitmap? =
        runCatching { BitmapFactory.decodeResource(context.resources, R.drawable.academy_logo) }.getOrNull()

    private fun drawBrandedHeader(
        canvas: Canvas,
        settings: AcademySettings,
        reportTitle: String,
        subtitle: String
    ): Float {
        val headerPaint = Paint().apply { color = Color.rgb(29, 78, 216) }
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerPaint)

        loadLogoBitmap()?.let { bmp ->
            val dst = Rect(36, 16, 98, 78)
            canvas.drawBitmap(bmp, null, dst, null)
        }

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = Color.rgb(219, 234, 254)
            textSize = 10f
            isAntiAlias = true
        }

        canvas.drawText(settings.academyName, 112f, 38f, titlePaint)
        canvas.drawText("${settings.academyAddress}  •  ${settings.academyContact}", 112f, 56f, subPaint)
        canvas.drawText("Report: $reportTitle  |  $subtitle", 112f, 74f, subPaint)

        val datePaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
            isAntiAlias = true
        }
        val generated = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("Generated: $generated", margin, 118f, datePaint)

        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        canvas.drawLine(margin, 126f, pageWidth - margin, 126f, linePaint)
        return 146f
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int) {
        val paint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText("Ignite Science Academy • Official Document", margin, pageHeight - 24f, paint)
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
        settings: AcademySettings,
        student: StudentEntity,
        payment: FeePaymentEntity
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val canvas = page.canvas
        var y = drawBrandedHeader(canvas, settings, "Official Fee Receipt", "Receipt #${payment.receiptNumber}")

        val labelPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 11f
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(109, 40, 217)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText("Student & Receipt Details", margin, y, sectionPaint)
        y += 22f

        val rows = listOf(
            "Receipt Number" to payment.receiptNumber,
            "Payment Date" to payment.paymentDate,
            "Fee Month" to payment.feeMonth,
            "Student ID" to student.studentCode,
            "Student Name" to student.fullName,
            "Father Name" to student.fatherName,
            "Class & Roll No" to "${student.className} — Roll #${student.rollNumber}",
            "Total Monthly Fee" to "${settings.currency} ${"%.0f".format(payment.totalFee)}",
            "Amount Paid" to "${settings.currency} ${"%.0f".format(payment.amountPaid)}",
            "Remaining Balance" to "${settings.currency} ${"%.0f".format(payment.remainingBalance)}"
        )

        val borderPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        rows.forEach { (k, v) ->
            canvas.drawRect(margin, y - 14f, pageWidth - margin, y + 10f, borderPaint)
            canvas.drawText(k, margin + 10f, y, labelPaint)
            canvas.drawText(v, 240f, y, valuePaint)
            y += 24f
        }

        y += 24f
        canvas.drawText("Authorized Signature: ______________________", margin, y, labelPaint)
        drawFooter(canvas, 1)
        doc.finishPage(page)
        return savePdf(doc, "receipt_${payment.receiptNumber}.pdf")
    }

    fun generateStudentListPdf(settings: AcademySettings, students: List<StudentEntity>): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, settings, "Student Directory", "Total: ${students.size}")

        val headPaint = Paint().apply {
            color = Color.rgb(29, 78, 216)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
            isAntiAlias = true
        }

        fun drawHeaderRow(c: Canvas, yy: Float) {
            c.drawText("ID", margin, yy, headPaint)
            c.drawText("Name", 110f, yy, headPaint)
            c.drawText("Father", 230f, yy, headPaint)
            c.drawText("Class", 345f, yy, headPaint)
            c.drawText("Roll", 415f, yy, headPaint)
            c.drawText("Fee", 470f, yy, headPaint)
            c.drawText("Status", 525f, yy, headPaint)
        }

        drawHeaderRow(page.canvas, y)
        y += 18f

        students.forEach { s ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, settings, "Student Directory", "Continued")
                drawHeaderRow(page.canvas, y)
                y += 18f
            }
            page.canvas.drawText(s.studentCode, margin, y, rowPaint)
            page.canvas.drawText(s.fullName.take(18), 110f, y, rowPaint)
            page.canvas.drawText(s.fatherName.take(17), 230f, y, rowPaint)
            page.canvas.drawText(s.className.take(10), 345f, y, rowPaint)
            page.canvas.drawText(s.rollNumber, 415f, y, rowPaint)
            page.canvas.drawText("${s.monthlyFee.toInt()}", 470f, y, rowPaint)
            page.canvas.drawText(if (s.isActive) "Active" else "Inactive", 525f, y, rowPaint)
            y += 18f
        }

        drawFooter(page.canvas, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "student_list_${System.currentTimeMillis()}.pdf")
    }

    fun generateStudentProfilePdf(
        settings: AcademySettings,
        student: StudentEntity,
        attendance: List<AttendanceEntity>,
        fees: List<FeePaymentEntity>,
        examSummaries: List<Triple<String, Double, Double>>
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas
        var y = drawBrandedHeader(c, settings, "Student Profile", "${student.fullName} (${student.studentCode})")

        val bold = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val text = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10f
            isAntiAlias = true
        }

        c.drawText("Personal & Admission Details", margin, y, bold); y += 18f
        c.drawText("Name: ${student.fullName}   |   Father: ${student.fatherName}", margin, y, text); y += 16f
        c.drawText("Class: ${student.className}   |   Roll: ${student.rollNumber}   |   Admission: ${student.admissionDate}", margin, y, text); y += 16f
        c.drawText("Student Contact: ${student.contactNumber}   |   Parent: ${student.parentContactNumber}", margin, y, text); y += 16f
        c.drawText("Monthly Fee: ${settings.currency} ${student.monthlyFee.toInt()}   |   Address: ${student.address}", margin, y, text); y += 26f

        val present = attendance.count { it.status == AttendanceStatus.PRESENT }
        val pct = if (attendance.isEmpty()) 0.0 else (present * 100.0 / attendance.size)
        c.drawText("Attendance Summary", margin, y, bold); y += 18f
        c.drawText("Total Marked: ${attendance.size}   |   Present: $present   |   Percentage: ${"%.1f".format(pct)}%", margin, y, text); y += 26f

        c.drawText("Recent Fee Payments (${fees.size})", margin, y, bold); y += 18f
        fees.take(6).forEach { f ->
            c.drawText("${f.feeMonth}  •  Paid: ${settings.currency} ${f.amountPaid.toInt()}  •  Bal: ${f.remainingBalance.toInt()}  •  #${f.receiptNumber}", margin, y, text)
            y += 15f
        }
        y += 14f

        c.drawText("Examination History (${examSummaries.size})", margin, y, bold); y += 18f
        examSummaries.take(6).forEach { (title, obt, tot) ->
            val p = if (tot > 0) (obt / tot) * 100.0 else 0.0
            c.drawText("$title: ${obt.toInt()} / ${tot.toInt()} (${"%.1f".format(p)}%)", margin, y, text)
            y += 15f
        }

        drawFooter(c, 1)
        doc.finishPage(page)
        return savePdf(doc, "profile_${student.studentCode}.pdf")
    }

    fun generateAttendanceReportPdf(
        settings: AcademySettings,
        date: String,
        rows: List<Pair<StudentEntity, AttendanceStatus?>>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, settings, "Attendance Report", "Date: $date")
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 10f; isAntiAlias = true }
        val bold = Paint().apply {
            color = Color.rgb(29, 78, 216)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val present = rows.count { it.second == AttendanceStatus.PRESENT }
        val absent = rows.count { it.second == AttendanceStatus.ABSENT }
        val leave = rows.count { it.second == AttendanceStatus.LEAVE }
        page.canvas.drawText("Summary — Present: $present   |   Absent: $absent   |   Leave: $leave", margin, y, bold)
        y += 22f

        rows.forEach { (student, status) ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, settings, "Attendance Report", "Date: $date (Cont.)")
            }
            page.canvas.drawText("${student.rollNumber}  •  ${student.fullName} (${student.className})", margin, y, text)
            page.canvas.drawText(status?.name ?: "UNMARKED", 460f, y, bold)
            y += 17f
        }
        drawFooter(page.canvas, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "attendance_$date.pdf")
    }

    fun generateFeeReportPdf(
        settings: AcademySettings,
        title: String,
        month: String,
        lines: List<String>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, settings, title, "Month: $month")
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 10f; isAntiAlias = true }
        lines.forEach { line ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, settings, title, "Month: $month (Cont.)")
            }
            page.canvas.drawText(line, margin, y, text)
            y += 17f
        }
        drawFooter(page.canvas, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "${title.lowercase().replace(" ", "_")}_$month.pdf")
    }

    fun generateExamResultPdf(
        settings: AcademySettings,
        exam: ExamEntity,
        subjects: List<ExamSubjectEntity>,
        studentRows: List<Triple<StudentEntity, Map<Long, Double>, Int>>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, settings, "Examination Report", "${exam.title} (${exam.className})")
        val bold = Paint().apply {
            color = Color.rgb(29, 78, 216)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 9.5f; isAntiAlias = true }

        val maxTotal = subjects.sumOf { it.totalMarks }
        page.canvas.drawText("Pos   Student Name                 Obtained / Total      %      Grade", margin, y, bold)
        y += 18f

        studentRows.forEach { (student, markMap, rank) ->
            if (y > pageHeight - 50f) {
                drawFooter(page.canvas, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, settings, "Examination Report", "${exam.title} (Cont.)")
                page.canvas.drawText("Pos   Student Name                 Obtained / Total      %      Grade", margin, y, bold)
                y += 18f
            }
            val obt = subjects.sumOf { markMap[it.id] ?: 0.0 }
            val pct = if (maxTotal > 0) (obt / maxTotal) * 100.0 else 0.0
            val grade = gradeForPercentage(pct)
            page.canvas.drawText("#$rank   ${student.fullName.take(24).padEnd(24)}   ${obt.toInt()} / ${maxTotal.toInt()}       ${"%.1f".format(pct)}%     $grade", margin, y, text)
            y += 17f
        }

        drawFooter(page.canvas, pageNum)
        doc.finishPage(page)
        return savePdf(doc, "exam_${exam.id}_results.pdf")
    }

    fun generateIndividualResultCardPdf(
        settings: AcademySettings,
        exam: ExamEntity,
        student: StudentEntity,
        subjects: List<ExamSubjectEntity>,
        marks: List<ExamMarkEntity>,
        rank: Int
    ): File {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create())
        val c = page.canvas
        var y = drawBrandedHeader(c, settings, "Student Result Card", "${exam.title} • ${student.fullName}")
        val bold = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val text = Paint().apply { color = Color.rgb(51, 65, 85); textSize = 10.5f; isAntiAlias = true }

        c.drawText("Student: ${student.fullName} (Roll #${student.rollNumber})  |  Class: ${student.className}", margin, y, bold)
        y += 18f
        c.drawText("Father Name: ${student.fatherName}  |  Class Position: #$rank", margin, y, text)
        y += 26f

        var totalMax = 0.0
        var totalObt = 0.0
        c.drawText("Subject", margin, y, bold)
        c.drawText("Total Marks", 280f, y, bold)
        c.drawText("Obtained", 420f, y, bold)
        y += 18f

        subjects.forEach { sub ->
            val obt = marks.firstOrNull { it.subjectId == sub.id }?.obtainedMarks ?: 0.0
            totalMax += sub.totalMarks
            totalObt += obt
            c.drawText(sub.subjectName, margin, y, text)
            c.drawText("${sub.totalMarks.toInt()}", 280f, y, text)
            c.drawText("$obt", 420f, y, text)
            y += 18f
        }

        val pct = if (totalMax > 0) (totalObt / totalMax) * 100.0 else 0.0
        y += 14f
        c.drawText("Grand Total: $totalObt / ${totalMax.toInt()}   |   Percentage: ${"%.1f".format(pct)}%   |   Grade: ${gradeForPercentage(pct)}", margin, y, bold)

        drawFooter(c, 1)
        doc.finishPage(page)
        return savePdf(doc, "result_card_${exam.id}_${student.studentCode}.pdf")
    }

    fun generateTimetablePdf(
        settings: AcademySettings,
        className: String,
        entries: List<TimetableEntryEntity>
    ): File {
        val doc = PdfDocument()
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var y = drawBrandedHeader(page.canvas, settings, "Weekly Class Timetable", "Class: $className")
        val text = Paint().apply { color = Color.rgb(30, 41, 59); textSize = 10f; isAntiAlias = true }
        val bold = Paint().apply {
            color = Color.rgb(29, 78, 216)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        entries.groupBy { it.dayOfWeek }.forEach { (day, list) ->
            if (y > pageHeight - 70f) {
                drawFooter(page.canvas, pageNum)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                y = drawBrandedHeader(page.canvas, settings, "Weekly Class Timetable", "Class: $className (Cont.)")
            }
            page.canvas.drawText(day, margin, y, bold)
            y += 16f
            list.forEach { e ->
                if (y > pageHeight - 50f) {
                    drawFooter(page.canvas, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    y = drawBrandedHeader(page.canvas, settings, "Weekly Class Timetable", "Class: $className (Cont.)")
                }
                page.canvas.drawText("${e.startTime} - ${e.endTime}   |   ${e.subjectName}   |   ${e.teacherName}", margin + 12f, y, text)
                y += 15f
            }
            y += 8f
        }

        drawFooter(page.canvas, pageNum)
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

    companion object {
        fun gradeForPercentage(pct: Double): String = when {
            pct >= 90.0 -> "A+"
            pct >= 80.0 -> "A"
            pct >= 70.0 -> "B"
            pct >= 60.0 -> "C"
            pct >= 50.0 -> "D"
            else -> "F"
        }
    }
}
