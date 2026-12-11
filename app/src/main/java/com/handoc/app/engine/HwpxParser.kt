package com.handoc.app.engine

import com.handoc.app.model.CharStyle
import com.handoc.app.model.DocBlock
import com.handoc.app.model.DocumentFormat
import com.handoc.app.model.DocumentSection
import com.handoc.app.model.EmbeddedMedia
import com.handoc.app.model.FontFamilyCategory
import com.handoc.app.model.ImageBlock
import com.handoc.app.model.PageSetup
import com.handoc.app.model.ParaStyle
import com.handoc.app.model.ParagraphBlock
import com.handoc.app.model.TableBlock
import com.handoc.app.model.TableCellModel
import com.handoc.app.model.TableRowModel
import com.handoc.app.model.TextAlignment
import com.handoc.app.model.TextRun
import com.handoc.app.model.UnifiedDocument
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * OWPML (.hwpx) parser using standard ZIP + DOM XML for maximum compatibility across
 * Hancom HWPX versions and Android ART without external XML parser conflicts.
 */
class HwpxParser {

    fun parse(
        bytes: ByteArray,
        title: String,
        sourceUriString: String? = null
    ): UnifiedDocument {
        val entries = readZipEntries(bytes)
        if (entries.isEmpty()) {
            throw DocumentParseException("올바른 HWPX(ZIP) 파일 형식이 아닙니다.")
        }

        // Detect encrypted HWPX (META-INF/manifest.xml with encryption-data)
        val manifestBytes = entries["META-INF/manifest.xml"]
        if (manifestBytes != null) {
            val manifestStr = manifestBytes.toString(Charsets.UTF_8)
            if (manifestStr.contains("encryption-data", ignoreCase = true)) {
                throw DocumentParseException("암호가 설정된 HWPX 문서는 아직 열 수 없습니다.")
            }
        }

        val warnings = mutableListOf<String>()

        // 1. Parse BinData media & content.hpf id mappings
        val mediaIdToPath = parseContentHpfMediaMap(entries["Contents/content.hpf"])
        val mediaMap = loadEmbeddedMedia(entries, mediaIdToPath)

        // 2. Parse header.xml styles
        val headerStyles = entries["Contents/header.xml"]?.let { parseHeaderXml(it) }
            ?: HeaderStyles()

        // 3. Find and sort Contents/section0.xml, section1.xml, ...
        val sectionKeys = entries.keys
            .filter { it.matches(Regex("^Contents/section\\d+\\.xml$", RegexOption.IGNORE_CASE)) }
            .sortedBy { key ->
                Regex("(\\d+)").find(key)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            }

        if (sectionKeys.isEmpty()) {
            throw DocumentParseException("HWPX 문서에서 본문 섹션(section*.xml)을 찾을 수 없습니다.")
        }

        val sections = sectionKeys.mapIndexed { secIdx, key ->
            val xmlBytes = entries[key]!!
            parseSectionXml(
                secIdx = secIdx,
                xmlBytes = xmlBytes,
                styles = headerStyles,
                mediaMap = mediaMap,
                warnings = warnings
            )
        }

        return UnifiedDocument(
            title = title,
            format = DocumentFormat.HWPX,
            sourceUriString = sourceUriString,
            readOnlyReason = null,
            warnings = warnings.distinct(),
            sections = sections,
            media = mediaMap,
            rawSourceBytes = bytes
        )
    }

    private fun readZipEntries(bytes: ByteArray): Map<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory) {
                    result[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
            }
        }
        return result
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            try {
                setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
            } catch (_: Exception) {
            }
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun parseContentHpfMediaMap(bytes: ByteArray?): Map<String, String> {
        if (bytes == null) return emptyMap()
        val map = mutableMapOf<String, String>()
        runCatching {
            val doc = parseXml(bytes)
            val items = doc.getElementsByTagName("*")
            for (i in 0 until items.length) {
                val el = items.item(i) as? Element ?: continue
                if (el.localName == "item") {
                    val id = el.getAttribute("id")
                    val href = el.getAttribute("href")
                    if (id.isNotBlank() && href.isNotBlank()) {
                        map[id] = href
                    }
                }
            }
        }
        return map
    }

    private fun loadEmbeddedMedia(
        entries: Map<String, ByteArray>,
        idToHref: Map<String, String>
    ): Map<String, EmbeddedMedia> {
        val result = LinkedHashMap<String, EmbeddedMedia>()

        // Register by content.hpf item id
        for ((id, href) in idToHref) {
            val normalized = href.removePrefix("/")
            val matchedBytes = entries[normalized]
                ?: entries["Contents/$normalized"]
                ?: entries.entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) }?.value
            if (matchedBytes != null) {
                result[id] = EmbeddedMedia(
                    id = id,
                    mimeType = guessImageMimeType(normalized),
                    bytes = matchedBytes
                )
            }
        }

        // Also register directly by BinData filename stem
        for ((path, data) in entries) {
            if (path.startsWith("BinData/", ignoreCase = true)) {
                val fileName = path.substringAfterLast('/')
                val stem = fileName.substringBeforeLast('.')
                val mime = guessImageMimeType(fileName)
                if (!result.containsKey(stem)) {
                    result[stem] = EmbeddedMedia(id = stem, mimeType = mime, bytes = data)
                }
                if (!result.containsKey(fileName)) {
                    result[fileName] = EmbeddedMedia(id = fileName, mimeType = mime, bytes = data)
                }
            }
        }
        return result
    }

    private data class BorderFillStyle(
        val backgroundColorHex: String? = null,
        val borderColorHex: String = "#64748B"
    )

    private data class HeaderStyles(
        val fontNames: Map<String, String> = emptyMap(),
        val charStyles: Map<String, CharStyle> = emptyMap(),
        val paraStyles: Map<String, ParaStyle> = emptyMap(),
        val borderFills: Map<String, BorderFillStyle> = emptyMap()
    )

    private fun parseHeaderXml(bytes: ByteArray): HeaderStyles {
        val fontNames = mutableMapOf<String, String>()
        val charStyles = mutableMapOf<String, CharStyle>()
        val paraStyles = mutableMapOf<String, ParaStyle>()
        val borderFills = mutableMapOf<String, BorderFillStyle>()

        runCatching {
            val doc = parseXml(bytes)
            val all = doc.getElementsByTagName("*")

            // 1) Fonts (Hangul group preferred)
            for (i in 0 until all.length) {
                val el = all.item(i) as? Element ?: continue
                if (el.localName == "fontface") {
                    val lang = el.getAttribute("lang")
                    if (lang.equals("HANGUL", ignoreCase = true) || fontNames.isEmpty()) {
                        el.childElements("font").forEach { fontEl ->
                            val id = fontEl.getAttribute("id")
                            val face = fontEl.getAttribute("face")
                            if (id.isNotBlank() && face.isNotBlank()) {
                                fontNames[id] = face
                            }
                        }
                    }
                }
            }

            // 2) BorderFills
            for (i in 0 until all.length) {
                val el = all.item(i) as? Element ?: continue
                if (el.localName == "borderFill") {
                    val id = el.getAttribute("id")
                    if (id.isBlank()) continue
                    var bgHex: String? = null
                    var borderHex = "#64748B"

                    el.findDescendant("winBrush")?.let { brush ->
                        val faceColor = brush.getAttribute("faceColor")
                        if (faceColor.isNotBlank() && !faceColor.equals("none", ignoreCase = true)) {
                            bgHex = normalizeHexColor(faceColor)
                        }
                    }
                    el.childElements("leftBorder").firstOrNull()?.let { b ->
                        val c = b.getAttribute("color")
                        if (c.isNotBlank() && !c.equals("none", ignoreCase = true)) {
                            borderHex = normalizeHexColor(c) ?: borderHex
                        }
                    }
                    borderFills[id] = BorderFillStyle(bgHex, borderHex)
                }
            }

            // 3) CharPr
            for (i in 0 until all.length) {
                val el = all.item(i) as? Element ?: continue
                if (el.localName == "charPr") {
                    val id = el.getAttribute("id")
                    if (id.isBlank()) continue
                    val heightVal = el.getAttribute("height").toFloatOrNull() ?: 1000f
                    val fontSizePt = (heightVal / 100f).coerceIn(6f, 96f)
                    val textColor = normalizeHexColor(el.getAttribute("textColor")) ?: "#111827"
                    val shadeColor = el.getAttribute("shadeColor")
                        .takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }
                        ?.let { normalizeHexColor(it) }

                    val bold = el.childElements("bold").isNotEmpty()
                    val italic = el.childElements("italic").isNotEmpty()
                    val underline = el.childElements("underline").firstOrNull()?.let { u ->
                        val type = u.getAttribute("type")
                        type.isNotBlank() && !type.equals("NONE", ignoreCase = true)
                    } ?: false
                    val strikeout = el.childElements("strikeout").firstOrNull()?.let { s ->
                        val shape = s.getAttribute("shape")
                        shape.isNotBlank() && !shape.equals("NONE", ignoreCase = true)
                    } ?: false

                    val fontRefId = el.childElements("fontRef").firstOrNull()?.getAttribute("hangul")
                    val fontName = fontRefId?.let { fontNames[it] }
                    val fontCat = classifyFontFamily(fontName)

                    charStyles[id] = CharStyle(
                        fontSizePt = fontSizePt,
                        bold = bold,
                        italic = italic,
                        underline = underline,
                        strikethrough = strikeout,
                        textColorHex = textColor,
                        backgroundColorHex = shadeColor,
                        fontFamily = fontCat,
                        fontName = fontName
                    )
                }
            }

            // 4) ParaPr
            for (i in 0 until all.length) {
                val el = all.item(i) as? Element ?: continue
                if (el.localName == "paraPr") {
                    val id = el.getAttribute("id")
                    if (id.isBlank()) continue
                    val alignEl = el.childElements("align").firstOrNull()
                    val alignment = when (alignEl?.getAttribute("horizontal")?.uppercase()) {
                        "CENTER" -> TextAlignment.CENTER
                        "RIGHT" -> TextAlignment.RIGHT
                        "JUSTIFY", "DISTRIBUTE", "DISTRIBUTE_SPACE" -> TextAlignment.JUSTIFY
                        else -> TextAlignment.LEFT
                    }

                    val lineSpacingEl = el.findDescendant("lineSpacing")
                    val lineSpacing = if (lineSpacingEl?.getAttribute("type").equals("PERCENT", ignoreCase = true)) {
                        lineSpacingEl?.getAttribute("value")?.toFloatOrNull()?.coerceIn(100f, 300f) ?: 160f
                    } else {
                        160f
                    }

                    val marginEl = el.findDescendant("margin")
                    val leftPt = hwpUnitToPt(marginEl?.childElements("left")?.firstOrNull()?.getAttribute("value")?.toFloatOrNull() ?: 0f)
                    val prevPt = hwpUnitToPt(marginEl?.childElements("prev")?.firstOrNull()?.getAttribute("value")?.toFloatOrNull() ?: 0f)
                    val nextPt = hwpUnitToPt(marginEl?.childElements("next")?.firstOrNull()?.getAttribute("value")?.toFloatOrNull() ?: 0f)
                    val indentPt = hwpUnitToPt(marginEl?.childElements("intent")?.firstOrNull()?.getAttribute("value")?.toFloatOrNull() ?: 0f)

                    paraStyles[id] = ParaStyle(
                        alignment = alignment,
                        lineSpacingPercent = lineSpacing,
                        marginTopPt = prevPt.coerceIn(0f, 48f),
                        marginBottomPt = nextPt.coerceIn(2f, 48f),
                        indentLeftPt = leftPt.coerceIn(0f, 120f),
                        firstLineIndentPt = indentPt.coerceIn(-40f, 80f)
                    )
                }
            }
        }

        return HeaderStyles(fontNames, charStyles, paraStyles, borderFills)
    }

    private fun parseSectionXml(
        secIdx: Int,
        xmlBytes: ByteArray,
        styles: HeaderStyles,
        mediaMap: Map<String, EmbeddedMedia>,
        warnings: MutableList<String>
    ): DocumentSection {
        val doc = parseXml(xmlBytes)
        val root = doc.documentElement
        var pageSetup = PageSetup()
        var headerText: String? = null
        var footerText: String? = null

        // Extract page setup from first secPr/pagePr
        root.findDescendant("pagePr")?.let { pagePr ->
            val widthMm = hwpUnitToMm(pagePr.getAttribute("width").toFloatOrNull() ?: 59528f)
            val heightMm = hwpUnitToMm(pagePr.getAttribute("height").toFloatOrNull() ?: 84188f)
            val landscape = pagePr.getAttribute("landscape").equals("WIDELY", ignoreCase = true)
            val marginEl = pagePr.childElements("margin").firstOrNull()
            pageSetup = PageSetup(
                widthMm = if (landscape) maxOf(widthMm, heightMm) else widthMm,
                heightMm = if (landscape) minOf(widthMm, heightMm) else heightMm,
                marginTopMm = hwpUnitToMm(marginEl?.getAttribute("top")?.toFloatOrNull() ?: 5668f).coerceIn(5f, 60f),
                marginBottomMm = hwpUnitToMm(marginEl?.getAttribute("bottom")?.toFloatOrNull() ?: 4252f).coerceIn(5f, 60f),
                marginLeftMm = hwpUnitToMm(marginEl?.getAttribute("left")?.toFloatOrNull() ?: 5668f).coerceIn(5f, 60f),
                marginRightMm = hwpUnitToMm(marginEl?.getAttribute("right")?.toFloatOrNull() ?: 5668f).coerceIn(5f, 60f),
                isLandscape = landscape
            )
        }

        // Extract header/footer text if present
        root.findDescendant("header")?.let { h ->
            val text = collectPlainText(h).trim()
            if (text.isNotBlank()) headerText = text
        }
        root.findDescendant("footer")?.let { f ->
            val text = collectPlainText(f).trim()
            if (text.isNotBlank()) footerText = text
        }

        val blocks = mutableListOf<DocBlock>()
        var paraCounter = 0
        var tableCounter = 0
        var imageCounter = 0

        root.childElements("p").forEach { pEl ->
            val pIdx = paraCounter++
            val paraStyle = styles.paraStyles[pEl.getAttribute("paraPrIDRef")] ?: ParaStyle()
            val runs = mutableListOf<TextRun>()

            pEl.childElements("run").forEach { runEl ->
                val charStyle = styles.charStyles[runEl.getAttribute("charPrIDRef")] ?: CharStyle()

                // Collect child nodes in order (text, tables, pictures, equations)
                val children = runEl.childNodes
                for (i in 0 until children.length) {
                    val child = children.item(i) as? Element ?: continue
                    when (child.localName) {
                        "t" -> {
                            val text = extractTElementText(child)
                            if (text.isNotEmpty()) {
                                runs.add(TextRun(text = text, style = charStyle))
                            }
                        }
                        "tbl" -> {
                            val tIdx = tableCounter++
                            val tableBlock = parseTableElement(
                                tblEl = child,
                                tableId = "sec$secIdx/tbl$tIdx",
                                styles = styles
                            )
                            blocks.add(tableBlock)
                        }
                        "pic" -> {
                            val imgEl = child.findDescendant("img")
                            val refId = imgEl?.getAttribute("binaryItemIDRef")
                            if (!refId.isNullOrBlank() && mediaMap.containsKey(refId)) {
                                val szEl = child.childElements("curSz").firstOrNull()
                                    ?: child.childElements("sz").firstOrNull()
                                val wMm = szEl?.getAttribute("width")?.toFloatOrNull()?.let { hwpUnitToMm(it) }
                                val hMm = szEl?.getAttribute("height")?.toFloatOrNull()?.let { hwpUnitToMm(it) }
                                blocks.add(
                                    ImageBlock(
                                        id = "sec$secIdx/img${imageCounter++}",
                                        mediaId = refId,
                                        widthMm = wMm?.takeIf { it > 1f },
                                        heightMm = hMm?.takeIf { it > 1f }
                                    )
                                )
                            }
                        }
                        "equation" -> {
                            val script = child.findDescendant("script")?.textContent?.trim()
                            if (!script.isNullOrBlank()) {
                                runs.add(TextRun(text = "[수식: $script]", style = charStyle.copy(italic = true)))
                                warnings.add("수식 개체는 텍스트 형태로 표시됩니다.")
                            }
                        }
                    }
                }
            }

            // Always include the paragraph (even empty spacing paragraphs) unless it was purely a table wrapper
            val hasNestedBlockOnly = runs.isEmpty() &&
                (pEl.findDescendant("tbl") != null || pEl.findDescendant("pic") != null)
            if (!hasNestedBlockOnly) {
                blocks.add(
                    ParagraphBlock(
                        id = "sec$secIdx/p$pIdx",
                        runs = if (runs.isEmpty()) listOf(TextRun("")) else runs,
                        style = paraStyle,
                        editable = true
                    )
                )
            }
        }

        return DocumentSection(
            index = secIdx,
            pageSetup = pageSetup,
            blocks = blocks,
            headerText = headerText,
            footerText = footerText
        )
    }

    private fun parseTableElement(
        tblEl: Element,
        tableId: String,
        styles: HeaderStyles
    ): TableBlock {
        val szEl = tblEl.childElements("sz").firstOrNull()
        val tableWidthMm = szEl?.getAttribute("width")?.toFloatOrNull()?.let { hwpUnitToMm(it) }

        val rows = mutableListOf<TableRowModel>()
        tblEl.childElements("tr").forEachIndexed { rIdx, trEl ->
            val cells = mutableListOf<TableCellModel>()
            trEl.childElements("tc").forEachIndexed { cIdx, tcEl ->
                val spanEl = tcEl.childElements("cellSpan").firstOrNull()
                val colSpan = spanEl?.getAttribute("colSpan")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val rowSpan = spanEl?.getAttribute("rowSpan")?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val cellSz = tcEl.childElements("cellSz").firstOrNull()
                val cellWidthMm = cellSz?.getAttribute("width")?.toFloatOrNull()?.let { hwpUnitToMm(it) }
                val bfStyle = styles.borderFills[tcEl.getAttribute("borderFillIDRef")]

                val cellId = "$tableId/r$rIdx/c$cIdx"
                val cellParagraphs = mutableListOf<ParagraphBlock>()
                val subList = tcEl.childElements("subList").firstOrNull()
                subList?.childElements("p")?.forEachIndexed { pIdx, pEl ->
                    val paraStyle = styles.paraStyles[pEl.getAttribute("paraPrIDRef")] ?: ParaStyle()
                    val runs = mutableListOf<TextRun>()
                    pEl.childElements("run").forEach { runEl ->
                        val charStyle = styles.charStyles[runEl.getAttribute("charPrIDRef")] ?: CharStyle()
                        runEl.childElements("t").forEach { tEl ->
                            val text = extractTElementText(tEl)
                            if (text.isNotEmpty()) {
                                runs.add(TextRun(text = text, style = charStyle))
                            }
                        }
                    }
                    cellParagraphs.add(
                        ParagraphBlock(
                            id = "$cellId/p$pIdx",
                            runs = if (runs.isEmpty()) listOf(TextRun("")) else runs,
                            style = paraStyle,
                            editable = true
                        )
                    )
                }

                if (cellParagraphs.isEmpty()) {
                    cellParagraphs.add(
                        ParagraphBlock(
                            id = "$cellId/p0",
                            runs = listOf(TextRun("")),
                            editable = true
                        )
                    )
                }

                cells.add(
                    TableCellModel(
                        id = cellId,
                        rowIndex = rIdx,
                        colIndex = cIdx,
                        colSpan = colSpan,
                        rowSpan = rowSpan,
                        widthMm = cellWidthMm,
                        backgroundColorHex = bfStyle?.backgroundColorHex,
                        borderColorHex = bfStyle?.borderColorHex ?: "#64748B",
                        paragraphs = cellParagraphs
                    )
                )
            }
            if (cells.isNotEmpty()) {
                rows.add(TableRowModel(cells))
            }
        }
        return TableBlock(id = tableId, rows = rows, widthMm = tableWidthMm)
    }

    private fun extractTElementText(tEl: Element): String {
        val sb = StringBuilder()
        val nodes = tEl.childNodes
        for (i in 0 until nodes.length) {
            val n = nodes.item(i)
            when (n.nodeType) {
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> sb.append(n.nodeValue.orEmpty())
                Node.ELEMENT_NODE -> {
                    val childEl = n as Element
                    when (childEl.localName) {
                        "tab" -> sb.append("    ")
                        "lineBreak" -> sb.append("\n")
                        "nbSpace", "fwSpace" -> sb.append(" ")
                        else -> sb.append(childEl.textContent.orEmpty())
                    }
                }
            }
        }
        return sb.toString()
    }

    private fun collectPlainText(el: Element): String {
        val sb = StringBuilder()
        val nodes = el.getElementsByTagName("*")
        for (i in 0 until nodes.length) {
            val child = nodes.item(i) as? Element ?: continue
            if (child.localName == "t") {
                val t = extractTElementText(child)
                if (t.isNotBlank()) {
                    if (sb.isNotEmpty()) sb.append(" ")
                    sb.append(t.trim())
                }
            }
        }
        return sb.toString()
    }

    companion object {
        // 1 HWPUNIT = 1/7200 inch = 25.4 / 7200 mm
        fun hwpUnitToMm(hwpUnit: Float): Float = hwpUnit * 25.4f / 7200f
        fun hwpUnitToPt(hwpUnit: Float): Float = hwpUnit / 100f

        fun normalizeHexColor(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim()
            if (trimmed.equals("none", ignoreCase = true)) return null
            return if (trimmed.startsWith("#")) {
                when (trimmed.length) {
                    7 -> trimmed
                    9 -> "#${trimmed.substring(3)}"
                    else -> null
                }
            } else if (trimmed.matches(Regex("^[0-9a-fA-F]{6}$"))) {
                "#$trimmed"
            } else {
                null
            }
        }

        fun classifyFontFamily(fontName: String?): FontFamilyCategory {
            if (fontName.isNullOrBlank()) return FontFamilyCategory.SANS
            val lower = fontName.lowercase()
            return when {
                lower.contains("바탕") || lower.contains("명조") || lower.contains("궁서") ||
                    lower.contains("batang") || lower.contains("serif") || lower.contains("myungjo") -> FontFamilyCategory.SERIF
                lower.contains("mono") || lower.contains("consola") || lower.contains("d2coding") ||
                    lower.contains("courier") -> FontFamilyCategory.MONOSPACE
                else -> FontFamilyCategory.SANS
            }
        }

        fun guessImageMimeType(path: String): String {
            return when (path.substringAfterLast('.', "").lowercase()) {
                "png" -> "image/png"
                "jpg", "jpeg" -> "image/jpeg"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                "bmp" -> "image/bmp"
                "svg" -> "image/svg+xml"
                else -> "image/png"
            }
        }
    }
}

internal fun Element.childElements(localName: String): List<Element> {
    val list = mutableListOf<Element>()
    val nodes = childNodes
    for (i in 0 until nodes.length) {
        val n = nodes.item(i)
        if (n is Element && n.localName == localName) {
            list.add(n)
        }
    }
    return list
}

internal fun Element.findDescendant(localName: String): Element? {
    val nodes = getElementsByTagName("*")
    for (i in 0 until nodes.length) {
        val n = nodes.item(i)
        if (n is Element && n.localName == localName) {
            return n
        }
    }
    return null
}

class DocumentParseException(message: String, cause: Throwable? = null) : Exception(message, cause)
