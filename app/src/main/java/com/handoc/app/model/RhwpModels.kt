package com.handoc.app.model

data class OpenedFileMeta(
    val loadId: Long,
    val title: String,
    val format: DocumentFormat,
    val formatBadge: String,
    val sourceUriString: String?,
    val fileSizeBytes: Long,
    val rawBytes: ByteArray,
    val isPdfSource: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is OpenedFileMeta) return false
        return loadId == other.loadId &&
            title == other.title &&
            format == other.format &&
            formatBadge == other.formatBadge &&
            sourceUriString == other.sourceUriString &&
            fileSizeBytes == other.fileSizeBytes &&
            isPdfSource == other.isPdfSource &&
            rawBytes.contentEquals(other.rawBytes)
    }

    override fun hashCode(): Int {
        var result = loadId.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + format.hashCode()
        result = 31 * result + formatBadge.hashCode()
        result = 31 * result + (sourceUriString?.hashCode() ?: 0)
        result = 31 * result + fileSizeBytes.hashCode()
        result = 31 * result + isPdfSource.hashCode()
        result = 31 * result + rawBytes.contentHashCode()
        return result
    }
}

data class RhwpDocState(
    val pageCount: Int = 0,
    val currentPage: Int = 1,
    val sectionCount: Int = 1,
    val version: String = "",
    val encrypted: Boolean = false,
    val hwp3Variant: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val modifiedCount: Int = 0,
    val hasUnsavedChanges: Boolean = false
)

data class RhwpEditTarget(
    val targetId: String,
    val isCell: Boolean,
    val sectionIndex: Int,
    val paragraphIndex: Int,
    val parentParaIndex: Int,
    val cellPathJson: String,
    val cellRowIndex: Int = 0,
    val cellColIndex: Int = 0,
    val locationLabel: String,
    val text: String,
    val bold: Boolean,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontSizePt: Float,
    val textColorHex: String,
    val alignment: TextAlignment,
    val lineSpacing: Double = 160.0,
    val lineSpacingType: String = "Percent"
)

enum class DocumentTemplate(val label: String, val subtitle: String, val defaultFileName: String) {
    BLANK("빈 한글 문서", "깨끗한 A4 용지에서 바로 시작", "새문서.hwpx"),
    MEETING("회의록 양식", "일시·장소·참석자 표 + 안건/결정사항", "회의록.hwpx"),
    REPORT("업무 보고서", "작성정보 표 + 개요·주요내용·계획", "업무보고서.hwpx"),
    MEMO("간단 메모", "제목과 날짜가 잡힌 빠른 메모장", "메모.hwpx")
}

data class DraftInfo(
    val title: String,
    val sourceUriString: String?,
    val format: DocumentFormat,
    val savedAt: Long,
    val fileSizeBytes: Long
)
