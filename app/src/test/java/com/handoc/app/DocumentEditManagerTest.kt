package com.handoc.app

import com.handoc.app.engine.DocumentEditManager
import com.handoc.app.engine.HwpxBlankCreator
import com.handoc.app.engine.HwpxParser
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentEditManagerTest {

    private val parser = HwpxParser()

    @Test
    fun undoRedoAndReplaceAllWorkCorrectly() {
        val doc = parser.parse(HwpxBlankCreator.createSampleHwpxBytes(), "sample.hwpx")
        val manager = DocumentEditManager(doc)

        assertFalse(manager.canUndo)
        assertFalse(manager.canRedo)

        val result = manager.replaceAll("HanDoc", "한독뷰어")
        assertTrue(result.replacedCount >= 2)
        assertTrue(manager.canUndo)
        assertTrue(manager.currentDocument.extractPlainText().contains("한독뷰어"))
        assertFalse(manager.currentDocument.extractPlainText().contains("HanDoc"))

        assertTrue(manager.undo())
        assertFalse(manager.canUndo)
        assertTrue(manager.canRedo)
        assertTrue(manager.currentDocument.extractPlainText().contains("HanDoc"))

        assertTrue(manager.redo())
        assertTrue(manager.currentDocument.extractPlainText().contains("한독뷰어"))
    }
}
