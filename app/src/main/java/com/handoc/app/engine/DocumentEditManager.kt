package com.handoc.app.engine

import com.handoc.app.model.CharStyle
import com.handoc.app.model.CharStylePatch
import com.handoc.app.model.ParagraphBlock
import com.handoc.app.model.ParagraphPatch
import com.handoc.app.model.TableBlock
import com.handoc.app.model.TextAlignment
import com.handoc.app.model.TextRun
import com.handoc.app.model.UnifiedDocument

data class EditSnapshot(
    val document: UnifiedDocument,
    val patches: Map<String, ParagraphPatch>
)

data class ReplaceResult(
    val replacedCount: Int,
    val affectedParagraphs: Int
)

/**
 * Manages Option-A document editing:
 * - Paragraph & table cell text editing
 * - Basic formatting overrides (bold, fontSizePt, textColorHex, alignment)
 * - Document-wide Find & Replace
 * - Multi-step Undo / Redo history stack
 */
class DocumentEditManager(initialDocument: UnifiedDocument) {

    private val undoStack = ArrayDeque<EditSnapshot>()
    private val redoStack = ArrayDeque<EditSnapshot>()

    var currentDocument: UnifiedDocument = initialDocument
        private set

    private val _patches = LinkedHashMap<String, ParagraphPatch>()
    val patches: Map<String, ParagraphPatch>
        get() = _patches.toMap()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val hasUnsavedChanges: Boolean get() = _patches.isNotEmpty()

    fun editParagraph(
        blockId: String,
        newText: String,
        charStylePatch: CharStylePatch? = null,
        alignmentOverride: TextAlignment? = null
    ): Boolean {
        val existing = currentDocument.findParagraph(blockId) ?: return false
        if (!existing.editable) return false

        val styleChanged = charStylePatch != null && (
            (charStylePatch.bold != null && charStylePatch.bold != existing.primaryCharStyle.bold) ||
                (charStylePatch.fontSizePt != null && charStylePatch.fontSizePt != existing.primaryCharStyle.fontSizePt) ||
                (charStylePatch.textColorHex != null && !charStylePatch.textColorHex.equals(existing.primaryCharStyle.textColorHex, ignoreCase = true))
            )
        val alignChanged = alignmentOverride != null && alignmentOverride != existing.style.alignment
        val textChanged = newText != existing.plainText

        if (!textChanged && !styleChanged && !alignChanged) return false

        pushUndoSnapshot()
        redoStack.clear()

        val mergedPatch = mergePatch(_patches[blockId], blockId, newText, charStylePatch, alignmentOverride)
        _patches[blockId] = mergedPatch
        currentDocument = applySinglePatchToIr(currentDocument, mergedPatch)
        return true
    }

    fun replaceAll(
        findQuery: String,
        replacement: String,
        ignoreCase: Boolean = true
    ): ReplaceResult {
        if (findQuery.isEmpty()) return ReplaceResult(0, 0)
        val regex = Regex(
            Regex.escape(findQuery),
            if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
        )

        val pendingUpdates = mutableListOf<Pair<String, String>>()
        var totalHits = 0

        for (section in currentDocument.sections) {
            for (block in section.blocks) {
                when (block) {
                    is ParagraphBlock -> {
                        if (block.editable) {
                            val count = regex.findAll(block.plainText).count()
                            if (count > 0) {
                                totalHits += count
                                pendingUpdates.add(block.id to regex.replace(block.plainText, Regex.escapeReplacement(replacement)))
                            }
                        }
                    }
                    is TableBlock -> {
                        for (row in block.rows) {
                            for (cell in row.cells) {
                                for (cp in cell.paragraphs) {
                                    if (cp.editable) {
                                        val count = regex.findAll(cp.plainText).count()
                                        if (count > 0) {
                                            totalHits += count
                                            pendingUpdates.add(cp.id to regex.replace(cp.plainText, Regex.escapeReplacement(replacement)))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
            }
        }

        if (pendingUpdates.isEmpty()) return ReplaceResult(0, 0)

        pushUndoSnapshot()
        redoStack.clear()

        var updatedDoc = currentDocument
        for ((id, newText) in pendingUpdates) {
            val prev = _patches[id]
            val patch = ParagraphPatch(
                blockId = id,
                newText = newText,
                charStylePatch = prev?.charStylePatch,
                alignmentOverride = prev?.alignmentOverride
            )
            _patches[id] = patch
            updatedDoc = applySinglePatchToIr(updatedDoc, patch)
        }
        currentDocument = updatedDoc
        return ReplaceResult(replacedCount = totalHits, affectedParagraphs = pendingUpdates.size)
    }

    fun undo(): Boolean {
        val prev = undoStack.removeLastOrNull() ?: return false
        redoStack.addLast(EditSnapshot(currentDocument, _patches.toMap()))
        currentDocument = prev.document
        _patches.clear()
        _patches.putAll(prev.patches)
        return true
    }

    fun redo(): Boolean {
        val next = redoStack.removeLastOrNull() ?: return false
        undoStack.addLast(EditSnapshot(currentDocument, _patches.toMap()))
        currentDocument = next.document
        _patches.clear()
        _patches.putAll(next.patches)
        return true
    }

    fun markSaved(newRawBytes: ByteArray? = null, newUri: String? = null, newTitle: String? = null) {
        val cleanedSections = currentDocument.sections.map { sec ->
            sec.copy(
                blocks = sec.blocks.map { block ->
                    when (block) {
                        is ParagraphBlock -> block.copy(isModified = false)
                        is TableBlock -> block.copy(
                            rows = block.rows.map { row ->
                                row.copy(
                                    cells = row.cells.map { cell ->
                                        cell.copy(paragraphs = cell.paragraphs.map { it.copy(isModified = false) })
                                    }
                                )
                            }
                        )
                        else -> block
                    }
                }
            )
        }
        currentDocument = currentDocument.copy(
            title = newTitle ?: currentDocument.title,
            sourceUriString = newUri ?: currentDocument.sourceUriString,
            sections = cleanedSections,
            rawSourceBytes = newRawBytes ?: currentDocument.rawSourceBytes
        )
        _patches.clear()
        undoStack.clear()
        redoStack.clear()
    }

    private fun pushUndoSnapshot() {
        if (undoStack.size >= MAX_UNDO_DEPTH) {
            undoStack.removeFirst()
        }
        undoStack.addLast(EditSnapshot(currentDocument, _patches.toMap()))
    }

    private fun mergePatch(
        previous: ParagraphPatch?,
        blockId: String,
        newText: String,
        charStylePatch: CharStylePatch?,
        alignmentOverride: TextAlignment?
    ): ParagraphPatch {
        val mergedChar = if (previous?.charStylePatch == null && charStylePatch == null) {
            null
        } else {
            CharStylePatch(
                bold = charStylePatch?.bold ?: previous?.charStylePatch?.bold,
                fontSizePt = charStylePatch?.fontSizePt ?: previous?.charStylePatch?.fontSizePt,
                textColorHex = charStylePatch?.textColorHex ?: previous?.charStylePatch?.textColorHex
            )
        }
        return ParagraphPatch(
            blockId = blockId,
            newText = newText,
            charStylePatch = mergedChar,
            alignmentOverride = alignmentOverride ?: previous?.alignmentOverride
        )
    }

    private fun applySinglePatchToIr(doc: UnifiedDocument, patch: ParagraphPatch): UnifiedDocument {
        fun updatePara(p: ParagraphBlock): ParagraphBlock {
            if (p.id != patch.blockId) return p
            val baseStyle: CharStyle = p.primaryCharStyle
            val updatedCharStyle = baseStyle.copy(
                bold = patch.charStylePatch?.bold ?: baseStyle.bold,
                fontSizePt = patch.charStylePatch?.fontSizePt ?: baseStyle.fontSizePt,
                textColorHex = patch.charStylePatch?.textColorHex ?: baseStyle.textColorHex
            )
            val updatedParaStyle = p.style.copy(
                alignment = patch.alignmentOverride ?: p.style.alignment
            )
            return p.copy(
                runs = listOf(TextRun(text = patch.newText, style = updatedCharStyle)),
                style = updatedParaStyle,
                isModified = true
            )
        }

        val updatedSections = doc.sections.map { sec ->
            sec.copy(
                blocks = sec.blocks.map { block ->
                    when (block) {
                        is ParagraphBlock -> updatePara(block)
                        is TableBlock -> block.copy(
                            rows = block.rows.map { row ->
                                row.copy(
                                    cells = row.cells.map { cell ->
                                        cell.copy(paragraphs = cell.paragraphs.map(::updatePara))
                                    }
                                )
                            }
                        )
                        else -> block
                    }
                }
            )
        }
        return doc.copy(sections = updatedSections)
    }

    companion object {
        private const val MAX_UNDO_DEPTH = 50
    }
}
