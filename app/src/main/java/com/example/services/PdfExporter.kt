package com.example.services

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - 2 * MARGIN).toInt()

    fun exportResearchToPdf(
        context: Context,
        reportTitle: String,
        reportContent: String,
        sources: List<String>
    ): File? {
        val document = PdfDocument()
        try {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }

            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var currentPage = document.startPage(pageInfo)
            var canvas = currentPage.canvas
            var currentY = MARGIN

            fun ensureSpace(requiredHeight: Float) {
                if (currentY + requiredHeight > PAGE_HEIGHT - MARGIN) {
                    document.finishPage(currentPage)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    currentPage = document.startPage(pageInfo)
                    canvas = currentPage.canvas
                    currentY = MARGIN
                }
            }

            fun drawMultilineBlock(text: String, paint: TextPaint, paragraphSpacing: Float = 8f) {
                val paragraphs = text.split("\n")
                for (paragraph in paragraphs) {
                    if (paragraph.isBlank()) {
                        currentY += paragraphSpacing
                        continue
                    }
                    val layout = StaticLayout.Builder
                        .obtain(paragraph, 0, paragraph.length, paint, CONTENT_WIDTH)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(2f, 1.15f)
                        .setIncludePad(false)
                        .build()

                    for (lineIdx in 0 until layout.lineCount) {
                        val lineTop = layout.getLineTop(lineIdx).toFloat()
                        val lineBottom = layout.getLineBottom(lineIdx).toFloat()
                        val lineHeight = lineBottom - lineTop
                        ensureSpace(lineHeight)

                        val lineStart = layout.getLineStart(lineIdx)
                        val lineEnd = layout.getLineEnd(lineIdx)
                        val lineText = paragraph.substring(lineStart, lineEnd).trimEnd('\r', '\n')

                        val baseline = currentY - paint.fontMetrics.top
                        canvas.drawText(lineText, MARGIN, baseline, paint)
                        currentY += lineHeight
                    }
                    currentY += paragraphSpacing
                }
            }

            // 1. Draw Report Title
            drawMultilineBlock(reportTitle.ifBlank { "Research Report" }, titlePaint, paragraphSpacing = 14f)

            // Divider line
            ensureSpace(12f)
            val linePaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }
            canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, linePaint)
            currentY += 14f

            // 2. Draw Report Content
            drawMultilineBlock(reportContent, bodyPaint, paragraphSpacing = 10f)

            // 3. Draw Sources if available
            if (sources.isNotEmpty()) {
                currentY += 8f
                drawMultilineBlock("Sources / সূত্রসমূহ:", sectionPaint, paragraphSpacing = 8f)
                sources.forEachIndexed { index, source ->
                    drawMultilineBlock("${index + 1}. $source", bodyPaint, paragraphSpacing = 6f)
                }
            }

            document.finishPage(currentPage)

            val outputDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: File(context.filesDir, "Documents")
            if (!outputDir.exists()) {
                outputDir.mkdirs()
            }

            val sanitizedTitle = reportTitle
                .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
                .trim('_')
                .take(36)
                .ifBlank { "research_report" }

            val fileName = "${sanitizedTitle}_${System.currentTimeMillis()}.pdf"
            val outputFile = File(outputDir, fileName)

            FileOutputStream(outputFile).use { fos ->
                document.writeTo(fos)
            }
            return outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        } finally {
            document.close()
        }
    }
}
