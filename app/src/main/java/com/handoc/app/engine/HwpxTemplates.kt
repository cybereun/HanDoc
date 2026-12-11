package com.handoc.app.engine

import com.handoc.app.model.DocumentTemplate
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates clean, standards-compliant Korean .hwpx template documents with complete
 * header style definitions so rHWP editing, table actions, encryption, and export work cleanly.
 */
object HwpxTemplates {

    fun createTemplateBytes(template: DocumentTemplate): ByteArray {
        val today = SimpleDateFormat("yyyy년 M월 d일", Locale.KOREA).format(Date())
        val sectionXml = when (template) {
            DocumentTemplate.BLANK -> blankSectionXml()
            DocumentTemplate.MEETING -> meetingSectionXml(today)
            DocumentTemplate.REPORT -> reportSectionXml(today)
            DocumentTemplate.MEMO -> memoSectionXml(today)
        }
        return packageHwpx(buildHeaderXml(), sectionXml)
    }

    private fun blankSectionXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph" xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section" xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core">
  <hp:p id="1" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0">
      ${defaultSecPr()}
      <hp:t>새 한글 문서입니다. 편집 버튼을 눌러 내용을 입력해 보세요.</hp:t>
    </hp:run>
  </hp:p>
  <hp:p id="2" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t> </hp:t></hp:run>
  </hp:p>
</hs:sec>""".trimIndent()

    private fun memoSectionXml(today: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph" xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section" xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core">
  <hp:p id="1" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="1">${defaultSecPr()}<hp:t>메모 제목을 입력하세요</hp:t></hp:run>
  </hp:p>
  <hp:p id="2" paraPrIDRef="2" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>작성일: $today</hp:t></hp:run>
  </hp:p>
  <hp:p id="3" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>1. 핵심 내용을 여기에 적어 주세요.</hp:t></hp:run>
  </hp:p>
  <hp:p id="4" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>2. 필요한 경우 표나 서명을 추가할 수 있습니다.</hp:t></hp:run>
  </hp:p>
</hs:sec>""".trimIndent()

    private fun meetingSectionXml(today: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph" xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section" xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core">
  <hp:p id="1" paraPrIDRef="1" styleIDRef="0">
    <hp:run charPrIDRef="1">${defaultSecPr()}<hp:t>회 의 록</hp:t></hp:run>
  </hp:p>
  <hp:p id="2" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0">
      <hp:tbl id="101" zOrder="0" numberingType="TABLE" textWrap="TOP_AND_BOTTOM" textFlow="BOTH_SIDES" lock="0" dropcapstyle="None" pageBreak="CELL" repeatHeader="1" rowCnt="3" colCnt="4" cellSpacing="0" borderFillIDRef="1" noAdjust="0">
        <hp:sz width="48000" widthRelTo="ABSOLUTE" height="9000" heightRelTo="ABSOLUTE" protect="0"/>
        <hp:pos treatAsChar="1" affectLSpacing="0" flowWithText="1" allowOverlap="0" holdAnchorAndSO="0" vertRelTo="PARA" horzRelTo="COLUMN" vertAlign="TOP" horzAlign="LEFT" vertOffset="0" horzOffset="0"/>
        <hp:outMargin left="140" right="140" top="140" bottom="140"/>
        <hp:inMargin left="510" right="510" top="141" bottom="141"/>
        <hp:tr>
          ${cell(0, 0, 9000, "2", "1", "2", "일 시")}
          ${cell(1, 0, 15000, "1", "0", "0", "$today 14:00")}
          ${cell(2, 0, 9000, "2", "1", "2", "장 소")}
          ${cell(3, 0, 15000, "1", "0", "0", "회의실")}
        </hp:tr>
        <hp:tr>
          ${cell(0, 1, 9000, "2", "1", "2", "참석자")}
          ${cell(1, 1, 39000, "1", "0", "0", "홍길동, 김철수, 이영희", colSpan = 3)}
        </hp:tr>
        <hp:tr>
          ${cell(0, 2, 9000, "2", "1", "2", "안 건")}
          ${cell(1, 2, 39000, "1", "0", "0", "주요 추진 일정 및 업무 분장 협의", colSpan = 3)}
        </hp:tr>
      </hp:tbl>
    </hp:run>
  </hp:p>
  <hp:p id="3" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="2"><hp:t>1. 주요 논의 내용</hp:t></hp:run>
  </hp:p>
  <hp:p id="4" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>- 논의 사항을 터치하여 입력해 주세요.</hp:t></hp:run>
  </hp:p>
  <hp:p id="5" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="2"><hp:t>2. 결정 사항 및 향후 일정</hp:t></hp:run>
  </hp:p>
  <hp:p id="6" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>- 담당자 및 기한을 입력해 주세요.</hp:t></hp:run>
  </hp:p>
</hs:sec>""".trimIndent()

    private fun reportSectionXml(today: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<hs:sec xmlns:hp="http://www.hancom.co.kr/hwpml/2011/paragraph" xmlns:hs="http://www.hancom.co.kr/hwpml/2011/section" xmlns:hc="http://www.hancom.co.kr/hwpml/2011/core">
  <hp:p id="1" paraPrIDRef="1" styleIDRef="0">
    <hp:run charPrIDRef="1">${defaultSecPr()}<hp:t>업 무 보 고 서</hp:t></hp:run>
  </hp:p>
  <hp:p id="2" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0">
      <hp:tbl id="102" zOrder="0" numberingType="TABLE" textWrap="TOP_AND_BOTTOM" textFlow="BOTH_SIDES" lock="0" dropcapstyle="None" pageBreak="CELL" repeatHeader="1" rowCnt="2" colCnt="4" cellSpacing="0" borderFillIDRef="1" noAdjust="0">
        <hp:sz width="48000" widthRelTo="ABSOLUTE" height="6000" heightRelTo="ABSOLUTE" protect="0"/>
        <hp:pos treatAsChar="1" affectLSpacing="0" flowWithText="1" allowOverlap="0" holdAnchorAndSO="0" vertRelTo="PARA" horzRelTo="COLUMN" vertAlign="TOP" horzAlign="LEFT" vertOffset="0" horzOffset="0"/>
        <hp:outMargin left="140" right="140" top="140" bottom="140"/>
        <hp:inMargin left="510" right="510" top="141" bottom="141"/>
        <hp:tr>
          ${cell(0, 0, 9000, "2", "1", "2", "작성일")}
          ${cell(1, 0, 15000, "1", "0", "0", today)}
          ${cell(2, 0, 9000, "2", "1", "2", "작성자")}
          ${cell(3, 0, 15000, "1", "0", "0", "홍길동")}
        </hp:tr>
        <hp:tr>
          ${cell(0, 1, 9000, "2", "1", "2", "제 목")}
          ${cell(1, 1, 39000, "1", "0", "0", "주간 업무 추진 현황 보고", colSpan = 3)}
        </hp:tr>
      </hp:tbl>
    </hp:run>
  </hp:p>
  <hp:p id="3" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="2"><hp:t>1. 추진 개요</hp:t></hp:run>
  </hp:p>
  <hp:p id="4" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>보고 목적과 핵심 배경을 간략히 작성합니다.</hp:t></hp:run>
  </hp:p>
  <hp:p id="5" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="2"><hp:t>2. 주요 실적 및 진행 현황</hp:t></hp:run>
  </hp:p>
  <hp:p id="6" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>- 완료 업무 및 진행 중인 항목을 입력하세요.</hp:t></hp:run>
  </hp:p>
  <hp:p id="7" paraPrIDRef="0" styleIDRef="0">
    <hp:run charPrIDRef="2"><hp:t>3. 확인 / 서명</hp:t></hp:run>
  </hp:p>
  <hp:p id="8" paraPrIDRef="2" styleIDRef="0">
    <hp:run charPrIDRef="0"><hp:t>작성자 확인: (터치하여 S펜/손글씨 서명 삽입)</hp:t></hp:run>
  </hp:p>
</hs:sec>""".trimIndent()

    private fun cell(
        colAddr: Int,
        rowAddr: Int,
        width: Int,
        borderFillId: String,
        paraPrId: String,
        charPrId: String,
        text: String,
        colSpan: Int = 1
    ): String = """<hp:tc borderFillIDRef="$borderFillId"><hp:cellAddr colAddr="$colAddr" rowAddr="$rowAddr"/><hp:cellSpan colSpan="$colSpan" rowSpan="1"/><hp:cellSz width="$width" height="3000"/><hp:cellMargin left="510" right="510" top="141" bottom="141"/><hp:subList><hp:p paraPrIDRef="$paraPrId"><hp:run charPrIDRef="$charPrId"><hp:t>$text</hp:t></hp:run></hp:p></hp:subList></hp:tc>"""

    private fun defaultSecPr(): String =
        """<hp:secPr textDirection="HORIZONTAL" spaceColumns="1134" tabStop="8000"><hp:pagePr landscape="NARROWLY" width="59528" height="84188" gutterType="LEFT_ONLY"><hp:margin header="4252" footer="4252" gutter="0" left="5668" right="5668" top="5668" bottom="4252"/></hp:pagePr></hp:secPr>"""

    private fun buildHeaderXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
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
      <hh:charPr id="0" height="1100" textColor="#111827" shadeColor="none"><hh:fontRef hangul="0"/></hh:charPr>
      <hh:charPr id="1" height="1800" textColor="#1E3A8A" shadeColor="none"><hh:fontRef hangul="0"/><hh:bold/></hh:charPr>
      <hh:charPr id="2" height="1150" textColor="#1E4E8C" shadeColor="none"><hh:fontRef hangul="0"/><hh:bold/></hh:charPr>
    </hh:charProperties>
    <hh:paraProperties itemCnt="3">
      <hh:paraPr id="0">
        <hh:align horizontal="LEFT" vertical="BASELINE"/>
        <hh:heading type="NONE" idRef="0" level="0"/>
        <hh:margin><hc:left value="0"/><hc:right value="0"/><hc:prev value="100"/><hc:next value="400"/><hc:intent value="0"/></hh:margin>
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
        <hh:margin><hc:left value="0"/><hc:right value="0"/><hc:prev value="100"/><hc:next value="400"/><hc:intent value="0"/></hh:margin>
        <hh:lineSpacing type="PERCENT" value="150"/>
      </hh:paraPr>
    </hh:paraProperties>
  </hh:mappingTable>
</hh:head>""".trimIndent()

    private fun packageHwpx(headerXml: String, sectionXml: String): ByteArray {
        val entries = LinkedHashMap<String, ByteArray>()
        entries["mimetype"] = "application/hwp+zip".toByteArray(Charsets.US_ASCII)
        entries["version.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><hv:HCFVersion xmlns:hv="http://www.hancom.co.kr/hwpml/2011/version" tagetApplication="WORDPROCESSOR" major="5" minor="1" micro="0" buildNumber="0" os="10" xmlVersion="1.4" application="HanDoc" appVersion="1.4.0"/>""".toByteArray(Charsets.UTF_8)
        entries["META-INF/container.xml"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><ocf:container xmlns:ocf="urn:oasis:names:tc:opendocument:xmlns:container"><ocf:rootfiles><ocf:rootfile full-path="Contents/content.hpf" media-type="application/hwpml-package+xml"/></ocf:rootfiles></ocf:container>""".toByteArray(Charsets.UTF_8)
        entries["Contents/content.hpf"] = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><opf:package xmlns:opf="http://www.idpf.org/2007/opf/"><opf:manifest><opf:item id="header" href="Contents/header.xml" media-type="application/xml"/><opf:item id="section0" href="Contents/section0.xml" media-type="application/xml"/></opf:manifest><opf:spine><opf:itemref idref="header" linear="yes"/><opf:itemref idref="section0" linear="yes"/></opf:spine></opf:package>""".toByteArray(Charsets.UTF_8)
        entries["Contents/header.xml"] = headerXml.toByteArray(Charsets.UTF_8)
        entries["Contents/section0.xml"] = sectionXml.toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        HwpxRoundTripWriter.writeZipPreservingMimetype(entries, baos)
        return baos.toByteArray()
    }
}
