package com.example

import com.example.util.DocumentExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DocumentExtractorTest {

    private fun buildZip(entries: Map<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun extractDocxText_readsParagraphs() {
        val zip = buildZip(
            mapOf(
                "word/document.xml" to """
                    <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                      <w:body>
                        <w:p><w:r><w:t>Partner License Agreement</w:t></w:r></w:p>
                        <w:p><w:r><w:t>NIF: 5412345678</w:t></w:r></w:p>
                      </w:body>
                    </w:document>
                """.trimIndent()
            )
        )
        val text = DocumentExtractor.extractDocxText(zip)
        assertTrue(text.contains("Partner License Agreement"))
        assertTrue(text.contains("NIF: 5412345678"))
    }

    @Test
    fun extractXlsxText_resolvesSharedStringsAndNumbers() {
        val zip = buildZip(
            mapOf(
                "xl/sharedStrings.xml" to """
                    <sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <si><t>Dish</t></si>
                      <si><t>Moamba de Galinha</t></si>
                    </sst>
                """.trimIndent(),
                "xl/worksheets/sheet1.xml" to """
                    <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
                      <sheetData>
                        <row r="1"><c r="A1" t="s"><v>0</v></c><c r="B1" t="s"><v>1</v></c><c r="C1"><v>6500</v></c></row>
                      </sheetData>
                    </worksheet>
                """.trimIndent()
            )
        )
        val text = DocumentExtractor.extractXlsxText(zip)
        assertTrue(text.contains("Moamba de Galinha"))
        assertTrue(text.contains("6500"))
    }

    @Test
    fun extractPptxText_ordersSlidesSequentially() {
        val zip = buildZip(
            mapOf(
                "ppt/slides/slide2.xml" to """
                    <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                      <p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Revenue Outlook</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld>
                    </p:sld>
                """.trimIndent(),
                "ppt/slides/slide1.xml" to """
                    <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                      <p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Menu Launch Deck</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld>
                    </p:sld>
                """.trimIndent()
            )
        )
        val text = DocumentExtractor.extractPptxText(zip)
        assertTrue(text.indexOf("Slide 1") < text.indexOf("Slide 2"))
        assertTrue(text.contains("Menu Launch Deck"))
        assertTrue(text.contains("Revenue Outlook"))
    }

    @Test
    fun guessMimeType_mapsOfficeAndPdfExtensions() {
        assertEquals("application/pdf", DocumentExtractor.guessMimeType("contract.PDF"))
        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            DocumentExtractor.guessMimeType("menu.docx")
        )
        assertEquals(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            DocumentExtractor.guessMimeType("prices.xlsx")
        )
        assertEquals(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            DocumentExtractor.guessMimeType("deck.pptx")
        )
    }
}
