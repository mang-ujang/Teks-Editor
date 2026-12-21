package com.example.ui.util

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChapterOutlineItem(
    val title: String,
    val level: Int, // 1 = H1/Bab, 2 = H2, 3 = H3
    val lineNumber: Int,
    val charOffset: Int
)

object DocumentExporter {

    private const val PAGE_WIDTH = 595 // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN_HORIZONTAL = 54f
    private const val MARGIN_TOP = 56f
    private const val MARGIN_BOTTOM = 58f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_HORIZONTAL * 2).toInt()

    fun parseChapterOutline(text: String): List<ChapterOutlineItem> {
        if (text.isBlank()) return emptyList()
        val items = mutableListOf<ChapterOutlineItem>()
        val lines = text.split('\n')
        var offset = 0
        val headingRegex = Regex("^(#{1,3})\\s+(.+)$")
        val chapterRegex = Regex("^(?i)(bab|bagian|chapter|prolog|epilog|pendahuluan|penutup)\\b.*$")

        lines.forEachIndexed { idx, rawLine ->
            val trimmed = rawLine.trim()
            val headingMatch = headingRegex.matchEntire(trimmed)
            when {
                headingMatch != null -> {
                    val level = headingMatch.groupValues[1].length.coerceIn(1, 3)
                    val title = headingMatch.groupValues[2].trim().trimEnd('#').trim()
                    if (title.isNotEmpty()) {
                        items.add(
                            ChapterOutlineItem(
                                title = title,
                                level = level,
                                lineNumber = idx + 1,
                                charOffset = offset
                            )
                        )
                    }
                }
                trimmed.length in 3..90 && chapterRegex.matches(trimmed) -> {
                    items.add(
                        ChapterOutlineItem(
                            title = trimmed,
                            level = 1,
                            lineNumber = idx + 1,
                            charOffset = offset
                        )
                    )
                }
            }
            offset += rawLine.length + 1
        }
        return items
    }

    fun buildSafeFileName(title: String, extension: String): String {
        val base = title.ifBlank { "Catatan" }
            .substringBeforeLast(".")
            .replace("[^a-zA-Z0-9 _-]".toRegex(), "")
            .trim()
            .replace("\\s+".toRegex(), "_")
            .ifBlank { "Catatan" }
        return "$base.$extension"
    }

    suspend fun exportToMarkdownUri(
        context: Context,
        uri: Uri,
        title: String,
        content: String,
        folder: String,
        tags: List<String>
    ): Boolean = withContext(Dispatchers.IO) {
        val outputStream = context.contentResolver.openOutputStream(uri) ?: return@withContext false
        val body = buildString {
            val trimmedContent = content.trimStart()
            val safeTitle = title.ifBlank { "Tanpa Judul" }
            if (!trimmedContent.startsWith("# ")) {
                append("# ").append(safeTitle).append("\n\n")
            }
            if (folder.isNotBlank() || tags.isNotEmpty()) {
                val metaParts = buildList {
                    if (folder.isNotBlank()) add("Folder: $folder")
                    if (tags.isNotEmpty()) add("Tag: ${tags.joinToString(", ") { "#$it" }}")
                }
                append("> ").append(metaParts.joinToString(" | ")).append("\n\n")
            }
            append(content)
            if (!content.endsWith("\n")) append("\n")
        }
        outputStream.use { os ->
            os.write(body.toByteArray(Charsets.UTF_8))
        }
        true
    }

    suspend fun exportToPdfUri(
        context: Context,
        uri: Uri,
        title: String,
        content: String,
        folder: String,
        tags: List<String>
    ): Boolean = withContext(Dispatchers.IO) {
        val outputStream = context.contentResolver.openOutputStream(uri) ?: return@withContext false

        val pdfDocument = PdfDocument()
        try {
            val serifNormal = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            val serifBold = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            val serifItalic = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            val sansNormal = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifBold
                textSize = 20f
                color = Color.rgb(20, 24, 33)
            }
            val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansNormal
                textSize = 9.5f
                color = Color.rgb(100, 116, 139)
            }
            val h1Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifBold
                textSize = 15.5f
                color = Color.rgb(20, 24, 33)
            }
            val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifBold
                textSize = 13.5f
                color = Color.rgb(30, 41, 59)
            }
            val h3Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifBold
                textSize = 12f
                color = Color.rgb(51, 65, 85)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifNormal
                textSize = 11.5f
                color = Color.rgb(30, 35, 45)
            }
            val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = serifItalic
                textSize = 11f
                color = Color.rgb(71, 85, 105)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansNormal
                textSize = 9f
                color = Color.rgb(148, 163, 184)
                textAlign = Paint.Align.CENTER
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }
            val quoteBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                strokeWidth = 2.5f
            }

            val maxY = PAGE_HEIGHT - MARGIN_BOTTOM
            var pageNumber = 1
            var currentPage = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            var canvas = currentPage.canvas
            var cursorY = MARGIN_TOP

            fun finishAndStartNextPage() {
                canvas.drawText(
                    "Halaman $pageNumber",
                    PAGE_WIDTH / 2f,
                    PAGE_HEIGHT - 28f,
                    footerPaint
                )
                pdfDocument.finishPage(currentPage)
                pageNumber++
                currentPage = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                )
                canvas = currentPage.canvas
                cursorY = MARGIN_TOP
            }

            fun drawWrappedText(
                text: String,
                paint: TextPaint,
                leftIndent: Float = 0f,
                lineSpacingMult: Float = 1.42f,
                spacingBefore: Float = 0f,
                spacingAfter: Float = 6f,
                drawQuoteBar: Boolean = false
            ) {
                val availableWidth = (CONTENT_WIDTH - leftIndent).toInt().coerceAtLeast(100)
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, paint, availableWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, lineSpacingMult)
                    .setIncludePad(false)
                    .build()

                val neededHeight = spacingBefore + layout.height + spacingAfter
                if (cursorY + neededHeight > maxY && cursorY > MARGIN_TOP + 10f) {
                    finishAndStartNextPage()
                } else {
                    cursorY += spacingBefore
                }

                if (drawQuoteBar) {
                    canvas.drawLine(
                        MARGIN_HORIZONTAL + 6f,
                        cursorY,
                        MARGIN_HORIZONTAL + 6f,
                        cursorY + layout.height,
                        quoteBarPaint
                    )
                }

                canvas.save()
                canvas.translate(MARGIN_HORIZONTAL + leftIndent, cursorY)
                layout.draw(canvas)
                canvas.restore()
                cursorY += layout.height + spacingAfter
            }

            // Document Header
            val safeTitle = title.ifBlank { "Tanpa Judul" }
            drawWrappedText(safeTitle, titlePaint, lineSpacingMult = 1.2f, spacingAfter = 6f)

            val dateStr = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
            val metaLine = buildList {
                if (folder.isNotBlank()) add("Folder: $folder")
                if (tags.isNotEmpty()) add(tags.joinToString(" ") { "#$it" })
                add(dateStr)
            }.joinToString("  •  ")
            drawWrappedText(metaLine, metaPaint, lineSpacingMult = 1.2f, spacingAfter = 10f)

            canvas.drawLine(
                MARGIN_HORIZONTAL,
                cursorY,
                PAGE_WIDTH - MARGIN_HORIZONTAL,
                cursorY,
                dividerPaint
            )
            cursorY += 16f

            // Body Lines
            val lines = content.split('\n')
            for (rawLine in lines) {
                val trimmed = rawLine.trim()
                when {
                    trimmed.isEmpty() -> {
                        cursorY += 8f
                        if (cursorY > maxY) finishAndStartNextPage()
                    }
                    trimmed == "---" || trimmed == "***" -> {
                        if (cursorY + 18f > maxY) finishAndStartNextPage()
                        cursorY += 8f
                        canvas.drawLine(
                            MARGIN_HORIZONTAL + 60f,
                            cursorY,
                            PAGE_WIDTH - MARGIN_HORIZONTAL - 60f,
                            cursorY,
                            dividerPaint
                        )
                        cursorY += 14f
                    }
                    trimmed.startsWith("### ") -> {
                        drawWrappedText(
                            cleanInlineMarkdown(trimmed.removePrefix("### ")),
                            h3Paint,
                            spacingBefore = 8f,
                            spacingAfter = 4f
                        )
                    }
                    trimmed.startsWith("## ") -> {
                        drawWrappedText(
                            cleanInlineMarkdown(trimmed.removePrefix("## ")),
                            h2Paint,
                            spacingBefore = 12f,
                            spacingAfter = 5f
                        )
                    }
                    trimmed.startsWith("# ") -> {
                        drawWrappedText(
                            cleanInlineMarkdown(trimmed.removePrefix("# ")),
                            h1Paint,
                            spacingBefore = 14f,
                            spacingAfter = 6f
                        )
                    }
                    trimmed.startsWith("> ") -> {
                        drawWrappedText(
                            cleanInlineMarkdown(trimmed.removePrefix("> ")),
                            quotePaint,
                            leftIndent = 18f,
                            spacingBefore = 4f,
                            spacingAfter = 6f,
                            drawQuoteBar = true
                        )
                    }
                    trimmed.startsWith("- [x] ", ignoreCase = true) -> {
                        drawWrappedText(
                            "☑  ${cleanInlineMarkdown(trimmed.substring(6))}",
                            bodyPaint,
                            leftIndent = 12f,
                            spacingAfter = 4f
                        )
                    }
                    trimmed.startsWith("- [ ] ") -> {
                        drawWrappedText(
                            "☐  ${cleanInlineMarkdown(trimmed.substring(6))}",
                            bodyPaint,
                            leftIndent = 12f,
                            spacingAfter = 4f
                        )
                    }
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                        drawWrappedText(
                            "•  ${cleanInlineMarkdown(trimmed.substring(2))}",
                            bodyPaint,
                            leftIndent = 12f,
                            spacingAfter = 4f
                        )
                    }
                    else -> {
                        drawWrappedText(
                            cleanInlineMarkdown(rawLine),
                            bodyPaint,
                            spacingAfter = 6f
                        )
                    }
                }
            }

            // Final footer
            canvas.drawText(
                "Halaman $pageNumber",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 28f,
                footerPaint
            )
            pdfDocument.finishPage(currentPage)

            outputStream.use { os ->
                pdfDocument.writeTo(os)
            }
            true
        } finally {
            pdfDocument.close()
        }
    }

    private fun cleanInlineMarkdown(text: String): String {
        return text
            .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")
            .replace(Regex("(?<!\\*)\\*(.+?)\\*(?!\\*)"), "$1")
            .replace(Regex("`([^`]+)`"), "$1")
    }
}
