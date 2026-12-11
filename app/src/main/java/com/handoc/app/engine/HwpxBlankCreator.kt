package com.handoc.app.engine

import com.handoc.app.model.ParagraphBlock
import com.handoc.app.model.TableBlock
import com.handoc.app.model.TextAlignment
import com.handoc.app.model.UnifiedDocument
import java.io.ByteArrayOutputStream

/**
 * Generates clean, standards-compliant OWPML (.hwpx) files from scratch.
 * Used for:
 *  1) Exporting/converting an HWP document safely into HWPX format.
 *  2) Providing a rich Korean sample .hwpx document for immediate onboarding & testing.
 */
object HwpxBlankCreator {

    fun createSampleHwpxBytes(): ByteArray {
        val headerXml = buildDefaultHeaderXml()
        val sectionXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph"
        xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section"
        xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core">
  <hp:p id="1" paraPrIDRef="1" styleIDRef="0">
    <hp:run charPrIDRef="1">
      <hp:secPr textDirection="HORIZONTAL" spaceColumns="1134" tabStop="8000">
        <hp:pagePr landscape="NARROWLY" width="59528" height="84188" gutterType="LEFT_ONLY">
          <hp:margin header="4252" footer="4252" gutter="0" left="5668" right="5668" top="5668" bottom="4252"/>
        </hp:pagePr>
      </hp:secPr>
      <hp:t>HanDoc 모바일 한글 문서 샘플 안내문</hp:t>
    </hp:run>
  </hp:p>
  <hp:p id="2" paraPrIDRef="2" styleIDRef="0">
    <hp:run charPrIDRef="0">
      <hp:t>작성일: 2026년 12월 11일 | 담당자: 홍길동</hp:t>
    </hp:run>
  </hp:p>
  <hp:p id="3" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0">
      <hp:t>안녕하세요! HanDoc은 스마트폰에서 HWP 및 HWPX 문서를 외부 서버 전송 없이 100% 오프라인으로 안전하게 열고 읽을 수 있는 안드로이드 전용 문서 앱입니다.</hp:t>
    </hp:run>
  </hp:p>
  <hp:p id="4" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="2">
      <hp:t>상단의 [편집] 버튼을 누른 뒤 아무 문장이나 아래 표의 칸을 터치해 글자를 직접 수정해 보세요!</hp:t>
    </hp:run>
  </hp:p>
  <hp:p id="5" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0">
      <hp:tbl id="100" zOrder="0" numberingType="TABLE" textWrap="TOP_AND_BOTTOM" textFlow="BOTH_SIDES" lock="0" dropcapstyle="None" pageBreak="CELL" repeatHeader="1" rowCnt="4" colCnt="3" cellSpacing="0" borderFillIDRef="1" noAdjust="0">
        <hp:sz width="48000" widthRelTo="ABSOLUTE" height="12000" heightRelTo="ABSOLUTE" protect="0"/>
        <hp:pos treatAsChar="1" affectLSpacing="0" flowWithText="1" allowOverlap="0" holdAnchorAndSO="0" vertRelTo="PARA" horzRelTo="COLUMN" vertAlign="TOP" horzAlign="LEFT" vertOffset="0" horzOffset="0"/>
        <hp:outMargin left="140" right="140" top="140" bottom="140"/>
        <hp:inMargin left="510" right="510" top="141" bottom="141"/>
        <hp:tr>
          <hp:tc borderFillIDRef="2">
            <hp:cellAddr colAddr="0" rowAddr="0"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="12000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="1"><hp:run charPrIDRef="2"><hp:t>항목</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="2">
            <hp:cellAddr colAddr="1" rowAddr="0"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="18000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="1"><hp:run charPrIDRef="2"><hp:t>지원 기능</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="2">
            <hp:cellAddr colAddr="2" rowAddr="0"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="18000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="1"><hp:run charPrIDRef="2"><hp:t>비고</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
        </hp:tr>
        <hp:tr>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="0" rowAddr="1"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="12000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="1"><hp:run charPrIDRef="0"><hp:t>열기 / 읽기</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="1" rowAddr="1"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="18000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="0"><hp:run charPrIDRef="0"><hp:t>HWP 5.0 및 HWPX 문서</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="2" rowAddr="1"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="18000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="0"><hp:run charPrIDRef="0"><hp:t>원본 조판 / 화면 맞춤</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
        </hp:tr>
        <hp:tr>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="0" rowAddr="2"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="12000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="1"><hp:run charPrIDRef="0"><hp:t>간편 수정</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="1" rowAddr="2"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="18000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="0"><hp:run charPrIDRef="0"><hp:t>문단·표 셀 수정 및 찾기/바꾸기</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="2" rowAddr="2"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="18000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="0"><hp:run charPrIDRef="0"><hp:t>서식 · S펜 서명 · 사진 삽입</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
        </hp:tr>
        <hp:tr>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="0" rowAddr="3"/>
            <hp:cellSpan colSpan="1" rowSpan="1"/>
            <hp:cellSz width="12000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="1"><hp:run charPrIDRef="0"><hp:t>저장 / 출력</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
          <hp:tc borderFillIDRef="1">
            <hp:cellAddr colAddr="1" rowAddr="3"/>
            <hp:cellSpan colSpan="2" rowSpan="1"/>
            <hp:cellSz width="36000" height="3000"/>
            <hp:cellMargin left="510" right="510" top="141" bottom="141"/>
            <hp:subList><hp:p paraPrIDRef="0"><hp:run charPrIDRef="0"><hp:t>암호 저장, PNG 공유, 무선 프린터 출력 및 A4 PDF 변환</hp:t></hp:run></hp:p></hp:subList>
          </hp:tc>
        </hp:tr>
      </hp:tbl>
    </hp:run>
  </hp:p>
  <hp:p id="6" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0">
      <hp:t>팁: 우측 상단 인쇄 아이콘을 누르면 연결된 무선 프린터로 바로 출력하거나 A4 PDF로 저장할 수 있습니다.</hp:t>
    </hp:run>
  </hp:p>
</hs:sec>
""".trimIndent()

        return buildHwpxZipBytes(headerXml, listOf(sectionXml))
    }

    fun exportUnifiedDocumentToHwpxBytes(doc: UnifiedDocument): ByteArray {
        val headerXml = buildDefaultHeaderXml()
        val sectionsXml = doc.sections.map { section ->
            val sb = StringBuilder()
            sb.appendLine("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            sb.appendLine(
                """<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph" xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section" xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core">"""
            )
            val widthHu = (section.pageSetup.widthMm * 7200f / 25.4f).toInt()
            val heightHu = (section.pageSetup.heightMm * 7200f / 25.4f).toInt()
            val landscapeAttr = if (section.pageSetup.isLandscape) "WIDELY" else "NARROWLY"
            var secPrWritten = false
            var pSeq = 1

            for (block in section.blocks) {
                when (block) {
                    is ParagraphBlock -> {
                        val paraPrId = when (block.style.alignment) {
                            TextAlignment.CENTER -> "1"
                            TextAlignment.RIGHT -> "2"
                            else -> "0"
                        }
                        val charPrId = when {
                            block.primaryCharStyle.fontSizePt >= 15f -> "1"
                            block.primaryCharStyle.bold -> "2"
                            else -> "0"
                        }
                        sb.append("""  <hp:p id="${pSeq++}" paraPrIDRef="$paraPrId" styleIDRef="0">""")
                        sb.append("""<hp:run charPrIDRef="$charPrId">""")
                        if (!secPrWritten) {
                            secPrWritten = true
                            sb.append(
                                """<hp:secPr textDirection="HORIZONTAL" spaceColumns="1134" tabStop="8000"><hp:pagePr landscape="$landscapeAttr" width="$widthHu" height="$heightHu" gutterType="LEFT_ONLY"><hp:margin header="4252" footer="4252" gutter="0" left="5668" right="5668" top="5668" bottom="4252"/></hp:pagePr></hp:secPr>"""
                            )
                        }
                        sb.append("""<hp:t>${escapeXml(block.plainText)}</hp:t>""")
                        sb.appendLine("""</hp:run></hp:p>""")
                    }
                    is TableBlock -> {
                        val rowCnt = block.rows.size
                        val colCnt = block.rows.maxOfOrNull { r -> r.cells.sumOf { it.colSpan } } ?: 1
                        sb.append("""  <hp:p id="${pSeq++}" paraPrIDRef="0" styleIDRef="0"><hp:run charPrIDRef="0">""")
                        sb.append("""<hp:tbl id="${pSeq + 100}" rowCnt="$rowCnt" colCnt="$colCnt" cellSpacing="0" borderFillIDRef="1">""")
                        sb.append("""<hp:sz width="48000" height="${rowCnt * 3000}"/>""")
                        for (row in block.rows) {
                            sb.append("<hp:tr>")
                            for (cell in row.cells) {
                                val cellW = (48000 / colCnt.coerceAtLeast(1)) * cell.colSpan
                                sb.append("""<hp:tc borderFillIDRef="1"><hp:cellSpan colSpan="${cell.colSpan}" rowSpan="${cell.rowSpan}"/><hp:cellSz width="$cellW" height="3000"/><hp:subList>""")
                                for (cp in cell.paragraphs) {
                                    val cParaPr = when (cp.style.alignment) {
                                        TextAlignment.CENTER -> "1"
                                        TextAlignment.RIGHT -> "2"
                                        else -> "0"
                                    }
                                    val cCharPr = if (cp.primaryCharStyle.bold) "2" else "0"
                                    sb.append("""<hp:p paraPrIDRef="$cParaPr"><hp:run charPrIDRef="$cCharPr"><hp:t>${escapeXml(cp.plainText)}</hp:t></hp:run></hp:p>""")
                                }
                                sb.append("</hp:subList></hp:tc>")
                            }
                            sb.append("</hp:tr>")
                        }
                        sb.appendLine("</hp:tbl></hp:run></hp:p>")
                    }
                    else -> Unit
                }
            }
            sb.appendLine("</hs:sec>")
            sb.toString()
        }.ifEmpty {
            listOf(
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph" xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section">
  <hp:p id="1" paraPrIDRef="0"><hp:run charPrIDRef="0"><hp:t></hp:t></hp:run></hp:p>
</hs:sec>"""
            )
        }

        return buildHwpxZipBytes(headerXml, sectionsXml)
    }

    private fun buildDefaultHeaderXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hh:head xmlns:hh="http://www.hancom.co.kr/hwpml/2011/head" xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core" version="1.4" secCnt="1">
  <hh:mappingTable>
    <hh:fontfaces itemCnt="1">
      <hh:fontface lang="HANGUL" fontCnt="1">
        <hh:font id="0" face="함초롬돋움" type="TTF"/>
      </hh:fontface>
    </hh:fontfaces>
    <hh:borderFills itemCnt="2">
      <hh:borderFill id="1">
        <hh:leftBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hh:rightBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hh:topBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hh:bottomBorder type="SOLID" width="0.12 mm" color="#64748B"/>
      </hh:borderFill>
      <hh:borderFill id="2">
        <hh:leftBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hh:rightBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hh:topBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hh:bottomBorder type="SOLID" width="0.12 mm" color="#64748B"/>
        <hc:fillBrush><hc:winBrush faceColor="#EFF6FF" hatchColor="#000000" alpha="0"/></hc:fillBrush>
      </hh:borderFill>
    </hh:borderFills>
    <hh:charProperties itemCnt="3">
      <hh:charPr id="0" height="1100" textColor="#111827" shadeColor="none">
        <hh:fontRef hangul="0"/>
      </hh:charPr>
      <hh:charPr id="1" height="1700" textColor="#1E3A8A" shadeColor="none">
        <hh:fontRef hangul="0"/>
        <hh:bold/>
      </hh:charPr>
      <hh:charPr id="2" height="1100" textColor="#1E4E8C" shadeColor="none">
        <hh:fontRef hangul="0"/>
        <hh:bold/>
      </hh:charPr>
    </hh:charProperties>
    <hh:paraProperties itemCnt="3">
      <hh:paraPr id="0">
        <hh:align horizontal="LEFT" vertical="BASELINE"/>
        <hh:heading type="NONE" idRef="0" level="0"/>
        <hh:margin><hc:left value="0"/><hc:right value="0"/><hc:prev value="0"/><hc:next value="400"/><hc:intent value="0"/></hh:margin>
        <hh:lineSpacing type="PERCENT" value="160"/>
      </hh:paraPr>
      <hh:paraPr id="1">
        <hh:align horizontal="CENTER" vertical="BASELINE"/>
        <hh:heading type="NONE" idRef="0" level="0"/>
        <hh:margin><hc:left value="0"/><hc:right value="0"/><hc:prev value="200"/><hc:next value="600"/><hc:intent value="0"/></hh:margin>
        <hh:lineSpacing type="PERCENT" value="160"/>
      </hh:paraPr>
      <hh:paraPr id="2">
        <hh:align horizontal="RIGHT" vertical="BASELINE"/>
        <hh:heading type="NONE" idRef="0" level="0"/>
        <hh:margin><hc:left value="0"/><hc:right value="0"/><hc:prev value="0"/><hc:next value="400"/><hc:intent value="0"/></hh:margin>
        <hh:lineSpacing type="PERCENT" value="150"/>
      </hh:paraPr>
    </hh:paraProperties>
  </hh:mappingTable>
</hh:head>
""".trimIndent()

    private fun buildHwpxZipBytes(headerXml: String, sectionsXml: List<String>): ByteArray {
        val entries = LinkedHashMap<String, ByteArray>()
        entries["mimetype"] = "application/hwp+zip".toByteArray(Charsets.US_ASCII)
        entries["version.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><hv:HCFVersion xmlns:hv="http://www.hancom.co.kr/hwpml/2011/version" tagetApplication="WORDPROCESSOR" major="5" minor="1" micro="0" buildNumber="0" os="10" xmlVersion="1.4" application="HanDoc" appVersion="1.0.0"/>""".toByteArray(Charsets.UTF_8)
        entries["META-INF/container.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><ocf:container xmlns:ocf="urn:oasis:names:tc:opendocument:xmlns:container"><ocf:rootfiles><ocf:rootfile full-path="Contents/content.hpf" media-type="application/hwpml-package+xml"/></ocf:rootfiles></ocf:container>""".toByteArray(Charsets.UTF_8)

        val sectionManifestItems = sectionsXml.indices.joinToString("\n") { idx ->
            """    <opf:item id="section$idx" href="Contents/section$idx.xml" media-type="application/xml"/>"""
        }
        val sectionSpineItems = sectionsXml.indices.joinToString("\n") { idx ->
            """    <opf:itemref idref="section$idx" linear="yes"/>"""
        }
        entries["Contents/content.hpf"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<opf:package xmlns:opf="http://www.idpf.org/2007/opf/">
  <opf:manifest>
    <opf:item id="header" href="Contents/header.xml" media-type="application/xml"/>
$sectionManifestItems
  </opf:manifest>
  <opf:spine>
    <opf:itemref idref="header" linear="yes"/>
$sectionSpineItems
  </opf:spine>
</opf:package>""".toByteArray(Charsets.UTF_8)

        entries["Contents/header.xml"] = headerXml.toByteArray(Charsets.UTF_8)
        sectionsXml.forEachIndexed { idx, xml ->
            entries["Contents/section$idx.xml"] = xml.toByteArray(Charsets.UTF_8)
        }

        val baos = ByteArrayOutputStream()
        HwpxRoundTripWriter.writeZipPreservingMimetype(entries, baos)
        return baos.toByteArray()
    }

    private fun escapeXml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
