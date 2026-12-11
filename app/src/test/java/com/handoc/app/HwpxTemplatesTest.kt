package com.handoc.app

import com.handoc.app.engine.HwpxParser
import com.handoc.app.engine.HwpxTemplates
import com.handoc.app.model.DocumentFormat
import com.handoc.app.model.DocumentTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HwpxTemplatesTest {

    private val parser = HwpxParser()

    @Test
    fun allTemplatesGenerateValidHwpxDocuments() {
        for (template in DocumentTemplate.entries) {
            val bytes = HwpxTemplates.createTemplateBytes(template)
            assertTrue("Template ${template.name} should not be empty", bytes.isNotEmpty())
            val parsed = parser.parse(bytes, template.defaultFileName)
            assertEquals(DocumentFormat.HWPX, parsed.format)
            assertTrue("Template ${template.name} should have sections", parsed.sections.isNotEmpty())
        }
    }
}
