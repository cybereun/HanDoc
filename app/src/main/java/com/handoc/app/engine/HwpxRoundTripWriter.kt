package com.handoc.app.engine

import com.handoc.app.model.CharStylePatch
import com.handoc.app.model.ParagraphPatch
import com.handoc.app.model.TextAlignment
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

/**
 * Lossless HWPX round-trip writer.
 * Preserves every original ZIP entry (styles, images, tables, metadata) byte-for-byte,
 * modifying only targeted paragraph/table-cell <hp:t> text and appending cloned charPr/paraPr
 * definitions in Contents/header.xml when basic formatting overrides are applied.
 */
class HwpxRoundTripWriter {

    fun writePatched(
        originalHwpxBytes: ByteArray,
        patches: Map<String, ParagraphPatch>,
        outputStream: OutputStream
    ) {
        if (patches.isEmpty()) {
            outputStream.write(originalHwpxBytes)
            outputStream.flush()
            return
        }

        val entries = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(originalHwpxBytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
            }
        }

        val needsHeaderPatch = patches.values.any {
            it.charStylePatch != null || it.alignmentOverride != null
        }

        val headerDoc = if (needsHeaderPatch && entries.containsKey("Contents/header.xml")) {
            parseXml(entries["Contents/header.xml"]!!)
        } else {
            null
        }

        val sectionKeys = entries.keys
            .filter { it.matches(Regex("^Contents/section\\d+\\.xml$", RegexOption.IGNORE_CASE)) }
            .sortedBy { Regex("(\\d+)").find(it)?.groupValues?.get(1)?.toIntOrNull() ?: 0 }

        sectionKeys.forEachIndexed { secIdx, sectionKey ->
            val secPrefix = "sec$secIdx/"
            val secPatches = patches.filterKeys { it.startsWith(secPrefix) }
            if (secPatches.isNotEmpty()) {
                val secDoc = parseXml(entries[sectionKey]!!)
                applyPatchesToSection(
                    secIdx = secIdx,
                    secDoc = secDoc,
                    headerDoc = headerDoc,
                    patches = secPatches
                )
                entries[sectionKey] = serializeXml(secDoc)
            }
        }

        if (headerDoc != null) {
            entries["Contents/header.xml"] = serializeXml(headerDoc)
        }

        writeZipPreservingMimetype(entries, outputStream)
    }

    private fun applyPatchesToSection(
        secIdx: Int,
        secDoc: Document,
        headerDoc: Document?,
        patches: Map<String, ParagraphPatch>
    ) {
        val root = secDoc.documentElement
        var paraCounter = 0
        var tableCounter = 0

        root.childElements("p").forEach { pEl ->
            val pIdx = paraCounter++
            val pId = "sec$secIdx/p$pIdx"
            patches[pId]?.let { patch ->
                applyPatchToParagraphElement(secDoc, pEl, patch, headerDoc)
            }

            // Check nested tables in exact same order as HwpxParser
            pEl.childElements("run").forEach { runEl ->
                val children = runEl.childNodes
                for (i in 0 until children.length) {
                    val child = children.item(i) as? Element ?: continue
                    if (child.localName == "tbl") {
                        val tIdx = tableCounter++
                        val tableId = "sec$secIdx/tbl$tIdx"
                        applyPatchesToTable(secDoc, child, tableId, headerDoc, patches)
                    }
                }
            }
        }
    }

    private fun applyPatchesToTable(
        secDoc: Document,
        tblEl: Element,
        tableId: String,
        headerDoc: Document?,
        patches: Map<String, ParagraphPatch>
    ) {
        if (patches.keys.none { it.startsWith("$tableId/") }) return

        tblEl.childElements("tr").forEachIndexed { rIdx, trEl ->
            trEl.childElements("tc").forEachIndexed { cIdx, tcEl ->
                val cellId = "$tableId/r$rIdx/c$cIdx"
                val subList = tcEl.childElements("subList").firstOrNull() ?: return@forEachIndexed
                subList.childElements("p").forEachIndexed { pIdx, pEl ->
                    val pId = "$cellId/p$pIdx"
                    patches[pId]?.let { patch ->
                        applyPatchToParagraphElement(secDoc, pEl, patch, headerDoc)
                    }
                }
            }
        }
    }

    private fun applyPatchToParagraphElement(
        secDoc: Document,
        pEl: Element,
        patch: ParagraphPatch,
        headerDoc: Document?
    ) {
        // 1. Optional paragraph alignment override via cloned paraPr
        if (patch.alignmentOverride != null && headerDoc != null) {
            val origParaPrId = pEl.getAttribute("paraPrIDRef").ifBlank { "0" }
            val newParaPrId = cloneOrCreateParaPr(headerDoc, origParaPrId, patch.alignmentOverride)
            if (newParaPrId != null) {
                pEl.setAttribute("paraPrIDRef", newParaPrId)
            }
        }

        // 2. Locate runs that hold text (avoid touching runs that only hold tbl/pic/secPr)
        val runs = pEl.childElements("run")
        val textRuns = runs.filter { run ->
            run.childElements("t").isNotEmpty() ||
                (run.childElements("tbl").isEmpty() && run.childElements("pic").isEmpty() && run.childElements("secPr").isEmpty())
        }

        val targetRun: Element = if (textRuns.isNotEmpty()) {
            textRuns.first()
        } else {
            val ns = pEl.namespaceURI
            val prefix = pEl.prefix?.let { "$it:" } ?: ""
            val createdRun = if (ns != null) secDoc.createElementNS(ns, "${prefix}run") else secDoc.createElement("run")
            createdRun.setAttribute("charPrIDRef", "0")
            pEl.appendChild(createdRun)
            createdRun
        }

        // 3. Optional character style override via cloned charPr
        if (patch.charStylePatch != null && headerDoc != null) {
            val origCharPrId = targetRun.getAttribute("charPrIDRef").ifBlank { "0" }
            val newCharPrId = cloneOrCreateCharPr(headerDoc, origCharPrId, patch.charStylePatch)
            if (newCharPrId != null) {
                targetRun.setAttribute("charPrIDRef", newCharPrId)
            }
        }

        // 4. Replace text in first text run, clear extra text-only runs
        setRunText(secDoc, targetRun, patch.newText)
        for (extraIdx in 1 until textRuns.size) {
            val extraRun = textRuns[extraIdx]
            extraRun.childElements("t").forEach { extraRun.removeChild(it) }
            if (extraRun.childNodes.length == 0) {
                pEl.removeChild(extraRun)
            }
        }

        // 5. Remove stale linesegarray so Hancom re-lays out the edited paragraph cleanly
        pEl.childElements("linesegarray").forEach { pEl.removeChild(it) }
    }

    private fun setRunText(doc: Document, runEl: Element, newText: String) {
        val existingTs = runEl.childElements("t")
        val firstT = if (existingTs.isNotEmpty()) {
            for (i in 1 until existingTs.size) {
                runEl.removeChild(existingTs[i])
            }
            existingTs.first()
        } else {
            val ns = runEl.namespaceURI
            val prefix = runEl.prefix?.let { "$it:" } ?: ""
            val created = if (ns != null) doc.createElementNS(ns, "${prefix}t") else doc.createElement("t")
            runEl.appendChild(created)
            created
        }

        while (firstT.firstChild != null) {
            firstT.removeChild(firstT.firstChild)
        }
        firstT.appendChild(doc.createTextNode(newText))
    }

    private fun cloneOrCreateCharPr(
        headerDoc: Document,
        origId: String,
        patch: CharStylePatch
    ): String? {
        val charProps = headerDoc.documentElement.findDescendant("charProperties") ?: return null
        val existing = charProps.childElements("charPr")
        val source = existing.firstOrNull { it.getAttribute("id") == origId }
            ?: existing.firstOrNull()
            ?: return null

        val maxId = existing.mapNotNull { it.getAttribute("id").toIntOrNull() }.maxOrNull() ?: 0
        val newId = (maxId + 1).toString()

        val cloned = source.cloneNode(true) as Element
        cloned.setAttribute("id", newId)

        patch.fontSizePt?.let { pt ->
            cloned.setAttribute("height", (pt * 100).toInt().toString())
        }
        patch.textColorHex?.let { hex ->
            cloned.setAttribute("textColor", hex)
        }
        patch.bold?.let { shouldBold ->
            val existingBold = cloned.childElements("bold")
            if (shouldBold && existingBold.isEmpty()) {
                val ns = cloned.namespaceURI
                val prefix = cloned.prefix?.let { "$it:" } ?: ""
                val boldEl = if (ns != null) headerDoc.createElementNS(ns, "${prefix}bold") else headerDoc.createElement("bold")
                cloned.appendChild(boldEl)
            } else if (!shouldBold) {
                existingBold.forEach { cloned.removeChild(it) }
            }
        }

        charProps.appendChild(cloned)
        charProps.setAttribute("itemCnt", (existing.size + 1).toString())
        return newId
    }

    private fun cloneOrCreateParaPr(
        headerDoc: Document,
        origId: String,
        alignment: TextAlignment
    ): String? {
        val paraProps = headerDoc.documentElement.findDescendant("paraProperties") ?: return null
        val existing = paraProps.childElements("paraPr")
        val source = existing.firstOrNull { it.getAttribute("id") == origId }
            ?: existing.firstOrNull()
            ?: return null

        val maxId = existing.mapNotNull { it.getAttribute("id").toIntOrNull() }.maxOrNull() ?: 0
        val newId = (maxId + 1).toString()

        val cloned = source.cloneNode(true) as Element
        cloned.setAttribute("id", newId)

        val hAlignValue = when (alignment) {
            TextAlignment.LEFT -> "LEFT"
            TextAlignment.CENTER -> "CENTER"
            TextAlignment.RIGHT -> "RIGHT"
            TextAlignment.JUSTIFY -> "JUSTIFY"
        }

        val alignEl = cloned.childElements("align").firstOrNull()
        if (alignEl != null) {
            alignEl.setAttribute("horizontal", hAlignValue)
        } else {
            val ns = cloned.namespaceURI
            val prefix = cloned.prefix?.let { "$it:" } ?: ""
            val created = if (ns != null) headerDoc.createElementNS(ns, "${prefix}align") else headerDoc.createElement("align")
            created.setAttribute("horizontal", hAlignValue)
            created.setAttribute("vertical", "BASELINE")
            cloned.insertBefore(created, cloned.firstChild)
        }

        paraProps.appendChild(cloned)
        paraProps.setAttribute("itemCnt", (existing.size + 1).toString())
        return newId
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun serializeXml(doc: Document): ByteArray {
        val baos = ByteArrayOutputStream()
        val transformer = TransformerFactory.newInstance().newTransformer().apply {
            setOutputProperty(OutputKeys.ENCODING, "UTF-8")
            setOutputProperty(OutputKeys.METHOD, "xml")
            setOutputProperty(OutputKeys.STANDALONE, "yes")
        }
        transformer.transform(DOMSource(doc), StreamResult(baos))
        return baos.toByteArray()
    }

    companion object {
        /**
         * OWPML specification requires `mimetype` as the very first entry stored UNCOMPRESSED.
         */
        fun writeZipPreservingMimetype(
            entries: Map<String, ByteArray>,
            outputStream: OutputStream
        ) {
            ZipOutputStream(outputStream).use { zos ->
                entries["mimetype"]?.let { mimeBytes ->
                    val crc = CRC32().apply { update(mimeBytes) }
                    val mimeEntry = ZipEntry("mimetype").apply {
                        method = ZipEntry.STORED
                        size = mimeBytes.size.toLong()
                        compressedSize = mimeBytes.size.toLong()
                        this.crc = crc.value
                    }
                    zos.putNextEntry(mimeEntry)
                    zos.write(mimeBytes)
                    zos.closeEntry()
                }

                for ((name, data) in entries) {
                    if (name == "mimetype") continue
                    val entry = ZipEntry(name)
                    zos.putNextEntry(entry)
                    zos.write(data)
                    zos.closeEntry()
                }
                zos.finish()
            }
        }
    }
}
