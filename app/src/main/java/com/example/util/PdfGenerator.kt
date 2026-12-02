package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.firebase.AdmissionModel
import com.example.data.firebase.ExamResultModel
import com.example.data.firebase.FeeRecordModel
import com.example.data.firebase.InstituteProfileModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {

    private fun getPdfDir(context: Context): File {
        val dir = File(context.cacheDir, "pdfs")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    fun generateFeeReceiptPdf(
        context: Context,
        fee: FeeRecordModel,
        institute: InstituteProfileModel?
    ): Uri {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        drawHeader(
            canvas,
            institute?.instituteName ?: "Apex Smart Coaching Academy",
            institute?.address ?: "Kolkata, India",
            institute?.contactPhone ?: "+91 98300 45120",
            "OFFICIAL FEE RECEIPT"
        )

        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0B1F44")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F4F8FF")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }

        canvas.drawRoundRect(40f, 175f, 555f, 470f, 12f, 12f, boxPaint)
        canvas.drawRoundRect(40f, 175f, 555f, 470f, 12f, 12f, borderPaint)

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val paidDateText = if (fee.paidAtMillis > 0L) dateFormat.format(Date(fee.paidAtMillis)) else "Pending"

        val rows = listOf(
            "Receipt / Invoice No" to fee.receiptNumber,
            "Student Name" to fee.studentName,
            "Student ID" to fee.studentCode,
            "Batch" to fee.batchName,
            "Fee Description" to fee.title,
            "Amount Paid" to "INR ${fee.amount}",
            "Payment Status" to fee.status,
            "Payment Mode" to fee.paymentMethod,
            "Transaction Ref" to fee.transactionId.ifBlank { "N/A" },
            "Paid Date" to paidDateText
        )

        var y = 210f
        rows.forEach { (label, value) ->
            canvas.drawText(label, 60f, y, labelPaint)
            canvas.drawText(value, 250f, y, valuePaint)
            y += 26f
        }

        drawFooter(canvas, "Computer-generated fee receipt. Valid without physical signature.")
        pdf.finishPage(page)

        val file = File(getPdfDir(context), "FeeReceipt_${sanitizeFileName(fee.receiptNumber)}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun generateAdmissionReceiptPdf(
        context: Context,
        admission: AdmissionModel,
        institute: InstituteProfileModel?
    ): Uri {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        drawHeader(
            canvas,
            institute?.instituteName ?: "Apex Smart Coaching Academy",
            institute?.address ?: "Kolkata, India",
            institute?.contactPhone ?: "+91 98300 45120",
            "ADMISSION CONFIRMATION & RECEIPT"
        )

        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0B1F44")
            textSize = 14f
        }
        val boxPaint = Paint().apply {
            color = Color.parseColor("#F4F8FF")
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }

        canvas.drawRoundRect(40f, 175f, 555f, 470f, 12f, 12f, boxPaint)
        canvas.drawRoundRect(40f, 175f, 555f, 470f, 12f, 12f, borderPaint)

        val dateVal = admission.createdAt?.toDate() ?: Date()
        val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(dateVal)
        val rows = listOf(
            "Registration No" to admission.registrationNumber,
            "Admission Date" to dateStr,
            "Student Name" to admission.studentName,
            "Class / Grade" to admission.gradeClass,
            "Assigned Batch" to admission.batchName,
            "Student Phone" to admission.phone,
            "Parent / Guardian" to admission.parentName,
            "Parent Contact" to admission.parentPhone,
            "Admission Fee" to "INR ${admission.admissionFee} (${admission.paymentMode})",
            "Status" to admission.status
        )

        var y = 210f
        rows.forEach { (label, value) ->
            canvas.drawText(label, 60f, y, labelPaint)
            canvas.drawText(value, 240f, y, valuePaint)
            y += 26f
        }

        drawFooter(canvas, "Welcome to ${institute?.instituteName ?: "Smart Coaching"}! Keep your Registration No for future reference.")
        pdf.finishPage(page)

        val file = File(getPdfDir(context), "Admission_${sanitizeFileName(admission.registrationNumber)}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun generateMarksheetPdf(
        context: Context,
        result: ExamResultModel,
        rank: Int,
        institute: InstituteProfileModel?
    ): Uri {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        drawHeader(
            canvas,
            institute?.instituteName ?: "Apex Smart Coaching Academy",
            institute?.address ?: "Kolkata, India",
            institute?.contactPhone ?: "+91 98300 45120",
            "OFFICIAL EXAM MARKSHEET"
        )

        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0B1F44")
            textSize = 14f
        }

        canvas.drawText("Exam: ${result.examName}", 45f, 195f, labelPaint)
        canvas.drawText("Student: ${result.studentName} (${result.studentCode})", 45f, 220f, valuePaint)
        canvas.drawText("Batch: ${result.batchName}   |   Class Rank: #$rank", 45f, 244f, valuePaint)

        val tableHeaderPaint = Paint().apply {
            color = Color.parseColor("#0D47A1")
            style = Paint.Style.FILL
        }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawRect(45f, 270f, 550f, 302f, tableHeaderPaint)
        canvas.drawText("Subject", 60f, 291f, headerTextPaint)
        canvas.drawText("Obtained", 320f, 291f, headerTextPaint)
        canvas.drawText("Max Marks", 440f, 291f, headerTextPaint)

        val rowBorderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        var y = 328f
        val subjects = result.subjectScoresSpec.split("|").filter { it.isNotBlank() }
        subjects.forEach { entry ->
            val parts = entry.split(":")
            val subjectName = parts.getOrElse(0) { "Subject" }
            val scoreParts = parts.getOrElse(1) { "0/100" }.split("/")
            val obtained = scoreParts.getOrElse(0) { "0" }
            val max = scoreParts.getOrElse(1) { "100" }

            canvas.drawText(subjectName, 60f, y, valuePaint)
            canvas.drawText(obtained, 330f, y, valuePaint)
            canvas.drawText(max, 455f, y, valuePaint)
            canvas.drawLine(45f, y + 10f, 550f, y + 10f, rowBorderPaint)
            y += 32f
        }

        y += 20f
        val summaryBg = Paint().apply {
            color = Color.parseColor("#EAF2FF")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(45f, y, 550f, y + 86f, 10f, 10f, summaryBg)
        canvas.drawText("Total Marks: ${result.obtainedMarks} / ${result.totalMaxMarks}", 65f, y + 30f, labelPaint)
        canvas.drawText("Percentage: ${String.format(Locale.US, "%.1f", result.percentage)}%", 320f, y + 30f, labelPaint)
        canvas.drawText("Grade: ${result.grade}", 65f, y + 62f, labelPaint)
        canvas.drawText("Class Rank: #$rank", 320f, y + 62f, labelPaint)

        drawFooter(canvas, "Academic Controller Signature • Generated by Smart Coaching")
        pdf.finishPage(page)

        val file = File(getPdfDir(context), "Marksheet_${sanitizeFileName(result.studentCode)}_${sanitizeFileName(result.examId)}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun drawHeader(
        canvas: Canvas,
        instituteName: String,
        address: String,
        phone: String,
        docTitle: String
    ) {
        val headerBg = Paint().apply {
            color = Color.parseColor("#0D47A1")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 595f, 145f, headerBg)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#DBEAFE")
            textSize = 12f
        }
        val badgePaint = Paint().apply {
            color = Color.WHITE
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(instituteName, 40f, 50f, titlePaint)
        canvas.drawText("$address  |  $phone", 40f, 75f, subPaint)
        canvas.drawText(docTitle, 40f, 118f, badgePaint)
    }

    private fun drawFooter(canvas: Canvas, note: String) {
        val footerPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 11f
        }
        canvas.drawText(note, 45f, 790f, footerPaint)
    }

    fun openOrSharePdf(context: Context, uri: Uri, shareOnly: Boolean = false) {
        if (shareOnly) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share PDF"))
        } else {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val resolved = viewIntent.resolveActivity(context.packageManager)
            if (resolved != null) {
                context.startActivity(Intent.createChooser(viewIntent, "Open PDF"))
            } else {
                openOrSharePdf(context, uri, shareOnly = true)
            }
        }
    }
}
