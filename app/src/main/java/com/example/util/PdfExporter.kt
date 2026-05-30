package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

object PdfExporter {
    
    /**
     * Generates a beautifully formatted PDF containing the discussion summary 
     * and shares it or opens it immediately.
     */
    fun exportToPdf(context: Context, projectTitle: String, summaryText: String) {
        val pdfDocument = PdfDocument()
        
        // A4 Page Size: 595 x 842 points
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas
        
        val paint = Paint()
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        
        // Background color (Elegant Off-White)
        canvas.drawColor(Color.parseColor("#F9FAFB"))
        
        // Top Premium Decorative Bar (Deep Green UI Theme Accent)
        paint.color = Color.parseColor("#064E3B") // Dark Slate Green
        canvas.drawRect(0f, 0f, 595f, 60f, paint)
        
        // Header Text
        textPaint.apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("ملخص حوار الذكاء الاصطناعي", 565f, 38f, textPaint)
        
        // Date / Watermark
        val sdf = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        val dateString = sdf.format(Date())
        textPaint.apply {
            textSize = 9f
            color = Color.parseColor("#D1FAE5")
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        canvas.drawText(dateString, 120f, 35f, textPaint)
        
        // Draw Project Title Box on Page 1
        paint.color = Color.parseColor("#E0F2FE") // Soft Blue Background for title
        canvas.drawRoundRect(30f, 80f, 565f, 130f, 10f, 10f, paint)
        
        textPaint.apply {
            color = Color.parseColor("#0369A1") // Slate Blue text
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("الـفـكـرة المطروحة والـمـنـاقـشـة :", 545f, 100f, textPaint)
        
        textPaint.apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        
        // Handle long title truncations
        val titleText = if (projectTitle.length > 55) projectTitle.take(52) + "..." else projectTitle
        canvas.drawText(titleText, 545f, 118f, textPaint)
        
        // Render content of summary line by line with auto wrapping and pagination
        var yAxis = 165f
        val margin = 30f
        val contentWidth = 535f // 595 - 2*30
        
        val contentLines = summaryText.split("\n")
        
        textPaint.textAlign = Paint.Align.RIGHT // Right aligned because of Arabic language
        
        for (rawLine in contentLines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                yAxis += 12f
                continue
            }
            
            // Re-allocate pages if content overflows the bottom bound area of page
            if (yAxis > 800f) {
                pdfDocument.finishPage(page)
                // Start a brand new page
                val newPageInfo = PdfDocument.PageInfo.Builder(595, 842, pdfDocument.pages.size + 1).create()
                page = pdfDocument.startPage(newPageInfo)
                canvas = page.canvas
                canvas.drawColor(Color.parseColor("#F9FAFB")) // background
                
                // Light secondary page header
                paint.color = Color.parseColor("#F3F4F6")
                canvas.drawRect(0f, 0f, 595f, 35f, paint)
                
                textPaint.apply {
                    color = Color.parseColor("#4B5563")
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    textAlign = Paint.Align.LEFT
                }
                canvas.drawText("مواصلة التقرير الفني - صفحة ${pdfDocument.pages.size}", 30f, 22f, textPaint)
                
                textPaint.textAlign = Paint.Align.RIGHT
                yAxis = 60f
            }
            
            // Format styling based on Markdown markers (Header levels like '#', '*', '-', etc.)
            var isHeader = false
            if (line.startsWith("#")) {
                isHeader = true
                val cleanHeader = line.replace("#", "").trim()
                paint.color = Color.parseColor("#ECFDF5") // Emerald tint highlight bar
                canvas.drawRoundRect(30f, yAxis - 18f, 565f, yAxis + 6f, 5f, 5f, paint)
                
                textPaint.apply {
                    color = Color.parseColor("#065F46") // Bold Emerald Green
                    textSize = 14f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                
                canvas.drawText(cleanHeader, 555f, yAxis, textPaint)
                yAxis += 30f
            } else {
                // Regular Text line
                textPaint.apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                
                val cleanLine = line.replace("*", "").replace("-", "•").trim()
                
                // Wrap long lines
                val wrappedSublines = wrapArabicText(cleanLine, 65)
                for (subline in wrappedSublines) {
                    canvas.drawText(subline, 555f, yAxis, textPaint)
                    yAxis += 20f
                    if (yAxis > 800f) {
                        break // triggers next page on loop sequence
                    }
                }
            }
        }
        
        pdfDocument.finishPage(page)
        
        // Save the PDF file to internal storage cache to share cleanly
        val fileName = "AI_Roundtable_${System.currentTimeMillis()}.pdf"
        val pdfFile = File(context.cacheDir, fileName)
        
        try {
            FileOutputStream(pdfFile).use { output ->
                pdfDocument.writeTo(output)
            }
            Toast.makeText(context, "تم تصدير ملف PDF بنجاح!", Toast.LENGTH_SHORT).show()
            openPdfFile(context, pdfFile)
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(context, "فشل حفظ الملف: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            pdfDocument.close()
        }
    }
    
    /**
     * Splits a string into multiple sublines of a maximum length to avoid canvas clipping.
     */
    private fun wrapArabicText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()
        
        for (word in words) {
            if (currentLine.length + word.length + 1 > maxChars) {
                lines.add(currentLine.toString())
                currentLine = StringBuilder(word)
            } else {
                if (currentLine.isNotEmpty()) currentLine.append(" ")
                currentLine.append(word)
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines
    }
    
    /**
     * Triggers ACTION_VIEW system intent with a content URI using FileProvider 
     * to open the generated PDF in any external PDF viewer installed on the streaming emulator/device.
     */
    private fun openPdfFile(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        try {
            val contentUri: Uri = FileProvider.getUriForFile(context, authority, file)
            
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/pdf")
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            val chooser = Intent.createChooser(intent, "افتح تقرير الذكاء الاصطناعي")
            chooser.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
            // Sharing alternative
            sharePdfFile(context, file)
        }
    }

    private fun sharePdfFile(context: Context, file: File) {
        val authority = "${context.packageName}.fileprovider"
        try {
            val contentUri: Uri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val chooser = Intent.createChooser(intent, "مشاركة تقرير الذكاء")
            chooser.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر فتح المستند تلقائياً، يمكنك إيجاد الملفات التصديرية.", Toast.LENGTH_LONG).show()
        }
    }
}
