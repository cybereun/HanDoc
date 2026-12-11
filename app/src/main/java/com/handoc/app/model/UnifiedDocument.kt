package com.handoc.app.model

enum class DocumentFormat(val extension: String, val mimeType: String, val badge: String) {
    HWP("hwp", "application/x-hwp", "HWP"),
    HWPX("hwpx", "application/vnd.hancom.hwpx", "HWPX")
}

enum class TextAlignment(val cssValue: String, val label: String) {
    LEFT("left", "왼쪽"),
    CENTER("center", "가운데"),
    RIGHT("right", "오른쪽"),
    JUSTIFY("justify", "양쪽")
}

enum class FontFamilyCategory(val cssStack: String) {
    SANS("'Noto Sans KR', 'Apple SD Gothic Neo', 'Malgun Gothic', sans-serif"),
    SERIF("'Noto Serif KR', 'Batang', Georgia, serif"),
    MONOSPACE("'D2Coding', 'Consolas', monospace")
}

data class PageSetup(
    val widthMm: Float = 210f,
    val heightMm: Float = 297f,
    val marginTopMm: Float = 20f,
    val marginBottomMm: Float = 15f,
    val marginLeftMm: Float = 20f,
    val marginRightMm: Float = 20f,
    val isLandscape: Boolean = false
)

data class CharStyle(
    val fontSizePt: Float = 10.5f,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val textColorHex: String = "#111827",
    val backgroundColorHex: String? = null,
    val fontFamily: FontFamilyCategory = FontFamilyCategory.SANS,
    val fontName: String? = null
)

data class ParaStyle(
    val alignment: TextAlignment = TextAlignment.LEFT,
    val lineSpacingPercent: Float = 160f,
    val marginTopPt: Float = 0f,
    val marginBottomPt: Float = 4f,
    val indentLeftPt: Float = 0f,
    val firstLineIndentPt: Float = 0f
)

data class TextRun(
    val text: String,
    val style: CharStyle = CharStyle()
)

sealed interface DocBlock {
    val id: String
}

data class ParagraphBlock(
    override val id: String,
    val runs: List<TextRun>,
    val style: ParaStyle = ParaStyle(),
    val editable: Boolean = true,
    val hasProtectedControls: Boolean = false,
    val isModified: Boolean = false
) : DocBlock {
    val plainText: String
        get() = runs.joinToString(separator = "") { it.text }

    val primaryCharStyle: CharStyle
        get() = runs.firstOrNull { it.text.isNotBlank() }?.style
            ?: runs.firstOrNull()?.style
            ?: CharStyle()
}

data class TableCellModel(
    val id: String,
    val rowIndex: Int,
    val colIndex: Int,
    val colSpan: Int = 1,
    val rowSpan: Int = 1,
    val widthMm: Float? = null,
    val backgroundColorHex: String? = null,
    val borderColorHex: String = "#64748B",
    val paragraphs: List<ParagraphBlock>
)

data class TableRowModel(
    val cells: List<TableCellModel>
)

data class TableBlock(
    override val id: String,
    val rows: List<TableRowModel>,
    val widthMm: Float? = null
) : DocBlock

data class ImageBlock(
    override val id: String,
    val mediaId: String,
    val widthMm: Float? = null,
    val heightMm: Float? = null,
    val altText: String = "문서 이미지"
) : DocBlock

data class EmbeddedMedia(
    val id: String,
    val mimeType: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EmbeddedMedia) return false
        return id == other.id && mimeType == other.mimeType && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

data class DocumentSection(
    val index: Int,
    val pageSetup: PageSetup = PageSetup(),
    val blocks: List<DocBlock> = emptyList(),
    val headerText: String? = null,
    val footerText: String? = null
)

data class CharStylePatch(
    val bold: Boolean? = null,
    val fontSizePt: Float? = null,
    val textColorHex: String? = null
)

data class ParagraphPatch(
    val blockId: String,
    val newText: String,
    val charStylePatch: CharStylePatch? = null,
    val alignmentOverride: TextAlignment? = null
)

data class UnifiedDocument(
    val title: String,
    val format: DocumentFormat,
    val sourceUriString: String? = null,
    val readOnlyReason: String? = null,
    val warnings: List<String> = emptyList(),
    val sections: List<DocumentSection> = emptyList(),
    val media: Map<String, EmbeddedMedia> = emptyMap(),
    val rawSourceBytes: ByteArray = ByteArray(0)
) {
    val isEditable: Boolean
        get() = readOnlyReason == null

    fun findParagraph(blockId: String): ParagraphBlock? {
        for (section in sections) {
            for (block in section.blocks) {
                when (block) {
                    is ParagraphBlock -> if (block.id == blockId) return block
                    is TableBlock -> {
                        for (row in block.rows) {
                            for (cell in row.cells) {
                                cell.paragraphs.firstOrNull { it.id == blockId }?.let { return it }
                            }
                        }
                    }
                    is ImageBlock -> Unit
                }
            }
        }
        return null
    }

    fun extractPlainText(): String {
        val sb = StringBuilder()
        sections.forEach { section ->
            section.blocks.forEach { block ->
                when (block) {
                    is ParagraphBlock -> sb.appendLine(block.plainText)
                    is TableBlock -> {
                        block.rows.forEach { row ->
                            val line = row.cells.joinToString("\t") { cell ->
                                cell.paragraphs.joinToString(" ") { it.plainText }
                            }
                            sb.appendLine(line)
                        }
                    }
                    is ImageBlock -> sb.appendLine("[이미지: ${block.altText}]")
                }
            }
        }
        return sb.toString().trimEnd()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UnifiedDocument) return false
        return title == other.title &&
            format == other.format &&
            sourceUriString == other.sourceUriString &&
            readOnlyReason == other.readOnlyReason &&
            warnings == other.warnings &&
            sections == other.sections &&
            media == other.media &&
            rawSourceBytes.contentEquals(other.rawSourceBytes)
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + format.hashCode()
        result = 31 * result + (sourceUriString?.hashCode() ?: 0)
        result = 31 * result + (readOnlyReason?.hashCode() ?: 0)
        result = 31 * result + warnings.hashCode()
        result = 31 * result + sections.hashCode()
        result = 31 * result + media.hashCode()
        result = 31 * result + rawSourceBytes.contentHashCode()
        return result
    }
}

enum class ViewMode(val label: String) {
    MOBILE_REFLOW("모바일 맞춤"),
    A4_PAGE("원본 용지")
}

data class PrintConfig(
    val landscape: Boolean = false,
    val marginMode: PrintMarginMode = PrintMarginMode.ORIGINAL,
    val showPageNumbers: Boolean = true
)

enum class PrintMarginMode(val label: String, val marginMm: Float?) {
    ORIGINAL("원본 여백", null),
    NARROW("좁게 (10mm)", 10f),
    NORMAL("표준 (20mm)", 20f)
}
