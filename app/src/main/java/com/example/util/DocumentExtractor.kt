package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

const val MAX_AI_DOC_BYTES = 18 * 1024 * 1024 // 18 MB safe limit under Gemini 20 MB inlineData cap
const val MAX_EXTRACTED_TEXT_CHARS = 60_000

val SUPPORTED_DOCUMENT_MIME_TYPES = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "text/plain",
    "text/csv"
)

data class LoadedDocument(
    val uriString: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val rawBytes: ByteArray?,
    val extractedText: String?
) {
    val isPdf: Boolean get() = mimeType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true)

    val shortTypeLabel: String
        get() = when {
            isPdf -> "PDF"
            fileName.endsWith(".docx", ignoreCase = true) || mimeType.contains("wordprocessingml") -> "DOCX"
            fileName.endsWith(".xlsx", ignoreCase = true) || mimeType.contains("spreadsheetml") -> "XLSX"
            fileName.endsWith(".pptx", ignoreCase = true) || mimeType.contains("presentationml") -> "PPTX"
            fileName.endsWith(".csv", ignoreCase = true) || mimeType == "text/csv" -> "CSV"
            else -> "TXT"
        }

    fun readableSize(): String {
        val kb = sizeBytes / 1024.0
        return if (kb >= 1024.0) String.format("%.1f MB", kb / 1024.0)
        else String.format("%.0f KB", kb.coerceAtLeast(1.0))
    }
}

object DocumentExtractor {

    fun loadFromUri(context: Context, uri: Uri): Result<LoadedDocument> = runCatching {
        val resolver = context.contentResolver
        var fileName = "document"
        var reportedSize = -1L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) fileName = cursor.getString(nameIdx).orEmpty().ifBlank { fileName }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
            }
        }

        if (reportedSize > MAX_AI_DOC_BYTES) {
            throw IllegalArgumentException("File exceeds the 18 MB limit for AI analysis.")
        }

        val mimeType = resolver.getType(uri)
            ?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: guessMimeType(fileName)

        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_AI_DOC_BYTES) {
                    throw IllegalArgumentException("File exceeds the 18 MB limit for AI analysis.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IllegalStateException("Could not open the selected file.")

        if (bytes.isEmpty()) {
            throw IllegalArgumentException("The selected file is empty.")
        }

        val lowerName = fileName.lowercase()
        when {
            mimeType == "application/pdf" || lowerName.endsWith(".pdf") -> {
                LoadedDocument(
                    uriString = uri.toString(),
                    fileName = fileName,
                    mimeType = "application/pdf",
                    sizeBytes = bytes.size.toLong(),
                    rawBytes = bytes,
                    extractedText = null
                )
            }
            lowerName.endsWith(".docx") || mimeType.contains("wordprocessingml") -> {
                val text = extractDocxText(bytes)
                require(text.isNotBlank()) { "No readable text found inside this Word (.docx) file." }
                LoadedDocument(uri.toString(), fileName, mimeType, bytes.size.toLong(), null, text.take(MAX_EXTRACTED_TEXT_CHARS))
            }
            lowerName.endsWith(".xlsx") || mimeType.contains("spreadsheetml") -> {
                val text = extractXlsxText(bytes)
                require(text.isNotBlank()) { "No readable cells found inside this Excel (.xlsx) file." }
                LoadedDocument(uri.toString(), fileName, mimeType, bytes.size.toLong(), null, text.take(MAX_EXTRACTED_TEXT_CHARS))
            }
            lowerName.endsWith(".pptx") || mimeType.contains("presentationml") -> {
                val text = extractPptxText(bytes)
                require(text.isNotBlank()) { "No readable slide text found inside this PowerPoint (.pptx) file." }
                LoadedDocument(uri.toString(), fileName, mimeType, bytes.size.toLong(), null, text.take(MAX_EXTRACTED_TEXT_CHARS))
            }
            mimeType.startsWith("text/") || lowerName.endsWith(".txt") || lowerName.endsWith(".csv") -> {
                val text = bytes.toString(Charsets.UTF_8).trim()
                require(text.isNotBlank()) { "The selected text file is empty." }
                LoadedDocument(uri.toString(), fileName, mimeType, bytes.size.toLong(), null, text.take(MAX_EXTRACTED_TEXT_CHARS))
            }
            else -> throw IllegalArgumentException("Unsupported format. Please select a PDF, DOCX, XLSX, PPTX, CSV, or TXT file.")
        }
    }

    internal fun guessMimeType(fileName: String): String = when {
        fileName.endsWith(".pdf", true) -> "application/pdf"
        fileName.endsWith(".docx", true) -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        fileName.endsWith(".xlsx", true) -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        fileName.endsWith(".pptx", true) -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        fileName.endsWith(".csv", true) -> "text/csv"
        else -> "text/plain"
    }

    internal fun extractDocxText(zipBytes: ByteArray): String {
        val sb = StringBuilder()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml" || entry.name.startsWith("word/header") || entry.name.startsWith("word/footer")) {
                    val xmlBytes = zis.readBytes()
                    appendXmlParagraphText(xmlBytes, textTag = "t", breakTags = setOf("p", "br", "tr"), out = sb)
                }
                entry = zis.nextEntry
            }
        }
        return sb.toString().replace(Regex("\n{3,}"), "\n\n").trim()
    }

    internal fun extractPptxText(zipBytes: ByteArray): String {
        val slides = sortedMapOf<Int, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val match = Regex("^ppt/slides/slide(\\d+)\\.xml$").matchEntire(entry.name)
                if (match != null) {
                    slides[match.groupValues[1].toInt()] = zis.readBytes()
                }
                entry = zis.nextEntry
            }
        }
        val sb = StringBuilder()
        slides.forEach { (slideNum, xmlBytes) ->
            val slideText = StringBuilder()
            appendXmlParagraphText(xmlBytes, textTag = "t", breakTags = setOf("p", "br"), out = slideText)
            val cleaned = slideText.toString().trim()
            if (cleaned.isNotBlank()) {
                sb.appendLine("[Slide $slideNum]")
                sb.appendLine(cleaned)
                sb.appendLine()
            }
        }
        return sb.toString().trim()
    }

    internal fun extractXlsxText(zipBytes: ByteArray): String {
        val sharedStrings = mutableListOf<String>()
        val sheets = sortedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                when {
                    entry.name == "xl/sharedStrings.xml" -> {
                        val xmlBytes = zis.readBytes()
                        sharedStrings.addAll(parseXlsxSharedStrings(xmlBytes))
                    }
                    entry.name.matches(Regex("^xl/worksheets/sheet\\d+\\.xml$")) -> {
                        sheets[entry.name] = zis.readBytes()
                    }
                }
                entry = zis.nextEntry
            }
        }
        val sb = StringBuilder()
        sheets.entries.forEachIndexed { idx, (_, xmlBytes) ->
            sb.appendLine("[Sheet ${idx + 1}]")
            appendXlsxSheetText(xmlBytes, sharedStrings, sb)
            sb.appendLine()
        }
        return sb.toString().trim()
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        }
        var current = StringBuilder()
        var inSi = false
        var inT = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> { inSi = true; current = StringBuilder() }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inT) current.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> { inSi = false; strings.add(current.toString()) }
                }
            }
            event = parser.next()
        }
        return strings
    }

    private fun appendXlsxSheetText(xmlBytes: ByteArray, sharedStrings: List<String>, out: StringBuilder) {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        }
        var inRow = false
        var inValue = false
        var cellType = ""
        var rowCells = mutableListOf<String>()
        var cellVal = StringBuilder()
        var rowsAdded = 0
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rowsAdded < 500 && out.length < MAX_EXTRACTED_TEXT_CHARS) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> { inRow = true; rowCells = mutableListOf() }
                    "c" -> { cellType = parser.getAttributeValue(null, "t").orEmpty(); cellVal = StringBuilder() }
                    "v", "t" -> if (inRow) inValue = true
                }
                XmlPullParser.TEXT -> if (inValue) cellVal.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v", "t" -> inValue = false
                    "c" -> if (inRow) {
                        val raw = cellVal.toString().trim()
                        val resolved = if (cellType == "s") {
                            raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) }.orEmpty()
                        } else raw
                        if (resolved.isNotBlank()) rowCells.add(resolved)
                    }
                    "row" -> {
                        if (rowCells.isNotEmpty()) {
                            out.appendLine(rowCells.joinToString(" | "))
                            rowsAdded++
                        }
                        inRow = false
                    }
                }
            }
            event = parser.next()
        }
    }

    private fun appendXmlParagraphText(
        xmlBytes: ByteArray,
        textTag: String,
        breakTags: Set<String>,
        out: StringBuilder
    ) {
        val parser = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        }
        var inText = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && out.length < MAX_EXTRACTED_TEXT_CHARS) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    textTag -> inText = true
                    "tab" -> out.append("  ")
                }
                XmlPullParser.TEXT -> if (inText) out.append(parser.text)
                XmlPullParser.END_TAG -> {
                    if (parser.name == textTag) inText = false
                    else if (parser.name in breakTags && out.isNotEmpty() && !out.endsWith("\n")) {
                        out.append('\n')
                    }
                }
            }
            event = parser.next()
        }
    }
}
