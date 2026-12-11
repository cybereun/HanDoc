package com.handoc.app

import com.handoc.app.engine.DocumentEditManager
import com.handoc.app.engine.HwpxBlankCreator
import com.handoc.app.engine.HwpxParser
import com.handoc.app.engine.HwpxRoundTripWriter
import com.handoc.app.model.CharStylePatch
import com.handoc.app.model.DocumentFormat
import com.handoc.app.model.ParagraphBlock
import com.handoc.app.model.TableBlock
import com.handoc.app.model.TextAlignment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

class HwpxRoundTripTest {

    private val parser = HwpxParser()
    private val writer = HwpxRoundTripWriter()

    @Test
    fun sampleHwpx_parsesEditsAndRoundTripsLosslessly() {
        val originalBytes = HwpxBlankCreator.createSampleHwpxBytes()
        val parsed = parser.parse(originalBytes, "sample.hwpx")

        assertEquals(DocumentFormat.HWPX, parsed.format)
        assertEquals(1, parsed.sections.size)

        val blocks = parsed.sections.first().blocks
        val tables = blocks.filterIsInstance<TableBlock>()
        assertEquals(1, tables.size)
        assertEquals(4, tables.first().rows.size)
        assertEquals(2, tables.first().rows[3].cells[1].colSpan)

        val editManager = DocumentEditManager(parsed)
        assertTrue(
            editManager.editParagraph(
                blockId = "sec0/p1",
                newText = "작성일: 2026년 12월 25일 | 담당자: 김철수",
                charStylePatch = CharStylePatch(bold = true, fontSizePt = 13f, textColorHex = "#DC2626"),
                alignmentOverride = TextAlignment.CENTER
            )
        )
        assertTrue(
            editManager.editParagraph(
                blockId = "sec0/tbl0/r1/c1/p0",
                newText = "HWP 5.0 및 HWPX 완전 지원 (수정됨)"
            )
        )

        val out = ByteArrayOutputStream()
        writer.writePatched(originalBytes, editManager.patches, out)
        val savedBytes = out.toByteArray()
        assertTrue(savedBytes.isNotEmpty())

        ZipInputStream(ByteArrayInputStream(savedBytes)).use { zis ->
            val firstEntry = zis.nextEntry
            assertNotNull(firstEntry)
            assertEquals("mimetype", firstEntry!!.name)
            assertEquals(ZipEntry.STORED, firstEntry.method)
        }

        val reparsed = parser.parse(savedBytes, "sample_edited.hwpx")
        val p1 = reparsed.findParagraph("sec0/p1")
        assertNotNull(p1)
        assertEquals("작성일: 2026년 12월 25일 | 담당자: 김철수", p1!!.plainText)
        assertTrue(p1.primaryCharStyle.bold)
        assertEquals(13f, p1.primaryCharStyle.fontSizePt, 0.1f)
        assertEquals("#DC2626", p1.primaryCharStyle.textColorHex.uppercase())
        assertEquals(TextAlignment.CENTER, p1.style.alignment)

        val cellP = reparsed.findParagraph("sec0/tbl0/r1/c1/p0")
        assertNotNull(cellP)
        assertEquals("HWP 5.0 및 HWPX 완전 지원 (수정됨)", cellP!!.plainText)

        val reparsedTable = reparsed.sections.first().blocks.filterIsInstance<TableBlock>().first()
        assertEquals(2, reparsedTable.rows[3].cells[1].colSpan)
        val p0 = reparsed.sections.first().blocks.filterIsInstance<ParagraphBlock>().first()
        assertTrue(p0.plainText.contains("HanDoc"))
    }
}
