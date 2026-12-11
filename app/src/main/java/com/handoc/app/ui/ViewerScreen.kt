package com.handoc.app.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.VerticalDivider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.handoc.app.engine.RhwpAssetInterceptor
import com.handoc.app.model.DocumentFormat
import com.handoc.app.model.OpenedFileMeta
import com.handoc.app.model.PrintConfig
import com.handoc.app.model.RhwpDocState
import com.handoc.app.model.RhwpEditTarget
import com.handoc.app.model.TextAlignment
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import kotlin.math.roundToInt

class RhwpJsBridge(
    private val onEngineReadyCb: () -> Unit,
    private val onDocumentLoadedCb: () -> Unit,
    private val onDocumentStateChangedCb: (String) -> Unit,
    private val onCurrentPageChangedCb: (Int, Int) -> Unit,
    private val onEditTargetSelectedCb: (String) -> Unit,
    private val onQuickTextActionCb: (String) -> Unit,
    private val onDoubleTapZoomToggleCb: () -> Unit,
    private val onSearchUpdatedCb: (Int, Int) -> Unit,
    private val onExportReadyCb: (Int, String, String) -> Unit,
    private val onPagePngReadyCb: (Int, Int, String) -> Unit,
    private val onTextExportReadyCb: (Int, String) -> Unit,
    private val onExportErrorCb: (Int, String) -> Unit,
    private val onPrintReadyCb: () -> Unit,
    private val onPasswordRequiredCb: (String) -> Unit,
    private val onLoadErrorCb: (String) -> Unit,
    private val onRuntimeMessageCb: (String) -> Unit
) {
    @JavascriptInterface fun onEngineReady() = onEngineReadyCb()
    @JavascriptInterface fun onDocumentLoaded(infoJson: String) = onDocumentLoadedCb()
    @JavascriptInterface fun onDocumentStateChanged(stateJson: String) = onDocumentStateChangedCb(stateJson)
    @JavascriptInterface fun onCurrentPageChanged(cur: Int, total: Int) = onCurrentPageChangedCb(cur, total)
    @JavascriptInterface fun onEditTargetSelected(targetJson: String) = onEditTargetSelectedCb(targetJson)
    @JavascriptInterface fun onQuickTextAction(targetJson: String) = onQuickTextActionCb(targetJson)
    @JavascriptInterface fun onDoubleTapZoomToggle() = onDoubleTapZoomToggleCb()
    @JavascriptInterface fun onSearchUpdated(current: Int, total: Int) = onSearchUpdatedCb(current, total)
    @JavascriptInterface fun onExportReady(reqId: Int, format: String, b64: String) = onExportReadyCb(reqId, format, b64)
    @JavascriptInterface fun onPagePngReady(reqId: Int, pageNum: Int, b64: String) = onPagePngReadyCb(reqId, pageNum, b64)
    @JavascriptInterface fun onTextExportReady(reqId: Int, text: String) = onTextExportReadyCb(reqId, text)
    @JavascriptInterface fun onExportError(reqId: Int, err: String) = onExportErrorCb(reqId, err)
    @JavascriptInterface fun onPrintReady() = onPrintReadyCb()
    @JavascriptInterface fun onPasswordRequired(msg: String) = onPasswordRequiredCb(msg)
    @JavascriptInterface fun onLoadError(msg: String) = onLoadErrorCb(msg)
    @JavascriptInterface fun onRuntimeMessage(msg: String) = onRuntimeMessageCb(msg)
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ViewerScreen(
    uiState: HanDocUiState,
    commands: Flow<ViewerCommand>,
    currentRawBytesProvider: () -> ByteArray?,
    onRegisterWebView: (WebView?) -> Unit,
    onEngineReady: () -> Unit,
    onDocumentLoaded: () -> Unit,
    onDocumentStateChanged: (String) -> Unit,
    onCurrentPageChanged: (Int, Int) -> Unit,
    onEditTargetSelected: (String) -> Unit,
    onQuickTextAction: (String) -> Unit,
    onDoubleTapZoomToggle: () -> Unit,
    onSearchUpdated: (Int, Int) -> Unit,
    onExportReady: (Int, String, String) -> Unit,
    onPagePngReady: (Int, Int, String) -> Unit,
    onTextExportReady: (Int, String) -> Unit,
    onExportError: (Int, String) -> Unit,
    onPrintReady: () -> Unit,
    onPasswordRequired: (String) -> Unit,
    onSubmitPassword: (String) -> Unit,
    onDismissPassword: () -> Unit,
    onLoadError: (String) -> Unit,
    onRuntimeMessage: (String) -> Unit,
    onBack: () -> Unit,
    onToggleEditMode: () -> Unit,
    onChangeZoom: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onOpenPageJump: () -> Unit,
    onDismissPageJump: () -> Unit,
    onGoToPage: (Int) -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleInvertPages: () -> Unit,
    onToggleKeepScreenOn: () -> Unit,
    onDismissEditSheet: () -> Unit,
    onApplyEdit: (RhwpEditTarget, String, Boolean, Boolean, Boolean, Boolean, Float, String, TextAlignment) -> Unit,
    onInsertParagraphBelow: (RhwpEditTarget) -> Unit,
    onTableAction: (RhwpEditTarget, String) -> Unit,
    onOpenSignature: (RhwpEditTarget) -> Unit,
    onDismissSignature: () -> Unit,
    onConfirmSignaturePng: (ByteArray, Int, Int) -> Unit,
    onPickPhoto: (RhwpEditTarget) -> Unit,
    onDismissQuickCopy: () -> Unit,
    onCopyQuickText: (String) -> Unit,
    onEditQuickTarget: (RhwpEditTarget) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenSearch: (Boolean) -> Unit,
    onCloseSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onReplaceTextChange: (String) -> Unit,
    onToggleReplaceMode: () -> Unit,
    onStepSearchHit: (Int) -> Unit,
    onReplaceAll: () -> Unit,
    onOverwriteSave: () -> Unit,
    onSaveAsHwpx: () -> Unit,
    onSaveAsHwp: () -> Unit,
    onOpenEncryptSave: () -> Unit,
    onDismissEncryptSave: () -> Unit,
    onConfirmEncryptSave: (String, DocumentFormat) -> Unit,
    onExportTxt: () -> Unit,
    onShare: () -> Unit,
    onSharePagePng: () -> Unit,
    onOpenPrint: () -> Unit,
    onDismissPrint: () -> Unit,
    onUpdatePrintConfig: (PrintConfig) -> Unit,
    onConfirmPrint: () -> Unit,
    onSetInfoVisible: (Boolean) -> Unit
) {
    val file = uiState.openedFile ?: return
    val context = LocalContext.current
    val assetInterceptor = remember(context) {
        RhwpAssetInterceptor(context, currentRawBytesProvider)
    }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSaveMenu by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val handleBackAttempt = {
        if (uiState.rhwpState.hasUnsavedChanges) {
            showUnsavedDialog = true
        } else {
            onRegisterWebView(null)
            onBack()
        }
    }

    BackHandler(onBack = handleBackAttempt)

    // Dispatch ViewModel commands into the live rHWP WebView
    LaunchedEffect(commands, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        commands.collect { cmd ->
            val density = wv.resources.displayMetrics.density.coerceAtLeast(1f)
            val cssWidth = (wv.width / density).toInt().coerceAtLeast(320)
            val js = when (cmd) {
                is ViewerCommand.LoadDocument ->
                    "window.handocLoadDocument && window.handocLoadDocument(${JSONObject.quote(cmd.docUrl)}, ${JSONObject.quote(cmd.password)}, ${cmd.isPdf});"
                is ViewerCommand.SetZoom ->
                    "window.handocSetZoom && window.handocSetZoom(${cmd.percent}, $cssWidth);"
                is ViewerCommand.FitToScreen -> {
                    wv.evaluateJavascript("window.handocFitToScreen && window.handocFitToScreen($cssWidth);") {
                        wv.postDelayed({
                            runCatching { wv.zoomBy(0.05f) }
                            wv.scrollTo(0, wv.scrollY)
                        }, 60)
                    }
                    null
                }
                is ViewerCommand.GoToPage ->
                    "window.handocGoToPage && window.handocGoToPage(${cmd.pageIndex0Based});"
                is ViewerCommand.SetDarkMode ->
                    "window.handocSetDarkMode && window.handocSetDarkMode(${cmd.enabled});"
                is ViewerCommand.SetInvertPages ->
                    "window.handocSetInvertPages && window.handocSetInvertPages(${cmd.enabled});"
                is ViewerCommand.SetEditMode ->
                    "window.handocSetEditMode && window.handocSetEditMode(${cmd.enabled});"
                is ViewerCommand.ClearEditHighlight ->
                    "window.handocClearEditHighlight && window.handocClearEditHighlight();"
                is ViewerCommand.ApplyEdit ->
                    "window.handocApplyEdit && window.handocApplyEdit(${JSONObject.quote(cmd.payloadJson)});"
                is ViewerCommand.InsertParagraphBelow ->
                    "window.handocInsertParagraphBelow && window.handocInsertParagraphBelow(${cmd.sectionIndex}, ${cmd.paragraphIndex});"
                is ViewerCommand.TableAction ->
                    "window.handocTableAction && window.handocTableAction(${JSONObject.quote(cmd.payloadJson)});"
                is ViewerCommand.InsertImage ->
                    "window.handocInsertImage && window.handocInsertImage(${JSONObject.quote(cmd.payloadJson)}, ${JSONObject.quote(cmd.base64Data)});"
                is ViewerCommand.Undo ->
                    "window.handocUndo && window.handocUndo();"
                is ViewerCommand.Redo ->
                    "window.handocRedo && window.handocRedo();"
                is ViewerCommand.Search ->
                    "window.handocSearch && window.handocSearch(${JSONObject.quote(cmd.query)});"
                is ViewerCommand.StepSearch ->
                    "window.handocStepSearch && window.handocStepSearch(${cmd.delta});"
                is ViewerCommand.ReplaceAll ->
                    "window.handocReplaceAll && window.handocReplaceAll(${JSONObject.quote(cmd.query)}, ${JSONObject.quote(cmd.replacement)});"
                is ViewerCommand.ExportDocument ->
                    "window.handocExportDocument && window.handocExportDocument(${JSONObject.quote(cmd.format.badge)}, ${cmd.requestId}, ${JSONObject.quote(cmd.password)});"
                is ViewerCommand.ExportPlainText ->
                    "window.handocExportPlainText && window.handocExportPlainText(${cmd.requestId});"
                is ViewerCommand.ExportPagePng ->
                    "window.handocExportPagePng && window.handocExportPagePng(${cmd.pageIndex0Based}, ${cmd.requestId});"
                is ViewerCommand.MarkSaved ->
                    "window.handocMarkSaved && window.handocMarkSaved();"
                is ViewerCommand.PreparePrint ->
                    "window.handocPreparePrint && window.handocPreparePrint(${cmd.landscape}, ${cmd.marginMm});"
            }
            if (js != null) {
                wv.evaluateJavascript(js, null)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = handleBackAttempt) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (uiState.rhwpState.hasUnsavedChanges) "* ${file.title}" else file.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(file.formatBadge)
                                if (uiState.rhwpState.pageCount > 0) {
                                    append(" · ${uiState.rhwpState.currentPage}/${uiState.rhwpState.pageCount}쪽")
                                }
                                if (uiState.editMode) append(" · 편집 모드")
                                if (uiState.rhwpState.modifiedCount > 0) {
                                    append(" · ${uiState.rhwpState.modifiedCount}회 수정")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.editMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleEditMode) {
                        Icon(
                            imageVector = if (uiState.editMode) Icons.Default.Check else Icons.Default.Edit,
                            contentDescription = if (uiState.editMode) "편집 완료" else "간편 편집",
                            tint = if (uiState.editMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = onOpenPrint) {
                        Icon(Icons.Default.Print, contentDescription = "인쇄 및 PDF")
                    }
                    Box {
                        IconButton(onClick = { showSaveMenu = true }) {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = "저장",
                                tint = if (uiState.rhwpState.hasUnsavedChanges) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = showSaveMenu,
                            onDismissRequest = { showSaveMenu = false }
                        ) {
                            if (file.sourceUriString != null) {
                                DropdownMenuItem(
                                    text = { Text("원본에 덮어쓰기 (${file.format.badge})") },
                                    onClick = { showSaveMenu = false; onOverwriteSave() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("다른 이름으로 저장 (.hwpx)") },
                                onClick = { showSaveMenu = false; onSaveAsHwpx() }
                            )
                            DropdownMenuItem(
                                text = { Text("다른 이름으로 저장 (.hwp)") },
                                onClick = { showSaveMenu = false; onSaveAsHwp() }
                            )
                            DropdownMenuItem(
                                text = { Text("암호 걸어 저장 (보안)") },
                                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                onClick = { showSaveMenu = false; onOpenEncryptSave() }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("현재 쪽 이미지(PNG) 공유") },
                                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null) },
                                onClick = { showSaveMenu = false; onSharePagePng() }
                            )
                            DropdownMenuItem(
                                text = { Text("텍스트 파일(.txt) 내보내기") },
                                onClick = { showSaveMenu = false; onExportTxt() }
                            )
                            DropdownMenuItem(
                                text = { Text("문서 파일 공유 (카톡·이메일)") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = { showSaveMenu = false; onShare() }
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "더보기")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("본문 검색") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                onClick = { showOverflowMenu = false; onOpenSearch(false) }
                            )
                            DropdownMenuItem(
                                text = { Text("찾기 및 바꾸기") },
                                leadingIcon = { Icon(Icons.Default.FindReplace, contentDescription = null) },
                                onClick = { showOverflowMenu = false; onOpenSearch(true) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(if (uiState.invertPages) "용지 야간 반전 끄기" else "용지 야간 반전 (눈 보호)") },
                                leadingIcon = { Icon(Icons.Default.Contrast, contentDescription = null) },
                                onClick = { showOverflowMenu = false; onToggleInvertPages() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (uiState.darkMode) "밝은 테마" else "어두운 테마") },
                                leadingIcon = {
                                    Icon(if (uiState.darkMode) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = null)
                                },
                                onClick = { showOverflowMenu = false; onToggleDarkMode() }
                            )
                            DropdownMenuItem(
                                text = { Text(if (uiState.keepScreenOn) "읽기 중 화면 유지: 켜짐" else "읽기 중 화면 유지: 꺼짐") },
                                leadingIcon = { Icon(Icons.Default.ScreenLockPortrait, contentDescription = null) },
                                onClick = { showOverflowMenu = false; onToggleKeepScreenOn() }
                            )
                            DropdownMenuItem(
                                text = { Text("문서 정보") },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                onClick = { showOverflowMenu = false; onSetInfoVisible(true) }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Utility strip
            Surface(
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeZoom(-20) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Remove, contentDescription = "축소", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "${uiState.zoomPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(onClick = { onChangeZoom(20) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "확대", modifier = Modifier.size(16.dp))
                        }
                    }

                    AssistChip(
                        onClick = onResetZoom,
                        label = { Text("화면 맞춤", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = { Icon(Icons.Default.FitScreen, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )

                    AssistChip(
                        onClick = { onOpenSearch(uiState.editMode) },
                        label = { Text(if (uiState.editMode) "찾기/바꾸기" else "검색", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(
                                if (uiState.editMode) Icons.Default.FindReplace else Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    if (uiState.editMode || uiState.rhwpState.canUndo || uiState.rhwpState.canRedo) {
                        IconButton(
                            onClick = onUndo,
                            enabled = uiState.rhwpState.canUndo,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "실행 취소", modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = uiState.rhwpState.canRedo,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "다시 실행", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Search & Replace bar
            AnimatedVisibility(visible = uiState.searchVisible) {
                Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = { Text("찾을 단어 입력...") },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotBlank()) {
                                        Text(
                                            text = "${uiState.searchHitCurrent}/${uiState.searchHitTotal}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            IconButton(onClick = { onStepSearchHit(-1) }) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "이전")
                            }
                            IconButton(onClick = { onStepSearchHit(1) }) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "다음")
                            }
                            IconButton(onClick = onToggleReplaceMode) {
                                Icon(
                                    Icons.Default.FindReplace,
                                    contentDescription = "바꾸기 펼치기",
                                    tint = if (uiState.replaceMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onCloseSearch) {
                                Icon(Icons.Default.Close, contentDescription = "검색 닫기")
                            }
                        }
                        if (uiState.replaceMode) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = uiState.replaceText,
                                    onValueChange = onReplaceTextChange,
                                    placeholder = { Text("바꿀 단어 입력...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                Button(
                                    onClick = onReplaceAll,
                                    enabled = uiState.searchQuery.isNotBlank()
                                ) {
                                    Text("모두 바꾸기")
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.editMode) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "편집 모드 · 문장이나 표 칸을 터치해 글자·서식·표 편집 및 S펜 서명/사진을 삽입하세요.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            // Document Viewport (+ Left Page & DeX Sidebar on Tablet / Samsung DeX >= 720dp)
            val isWideScreen = LocalConfiguration.current.screenWidthDp >= 720
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (isWideScreen) {
                    Surface(
                        tonalElevation = 2.dp,
                        modifier = Modifier
                            .width(210.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "쪽 탐색 (${uiState.rhwpState.currentPage}/${uiState.rhwpState.pageCount.coerceAtLeast(1)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val pages = (1..uiState.rhwpState.pageCount.coerceAtLeast(1)).toList()
                                items(pages) { pageNum ->
                                    val selected = pageNum == uiState.rhwpState.currentPage
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onGoToPage(pageNum) },
                                        label = { Text("${pageNum}쪽", modifier = Modifier.fillMaxWidth()) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            HorizontalDivider()
                            Text(
                                text = "DeX 키보드 단축키",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Ctrl+S 저장 · Ctrl+F 검색\nCtrl+Z 취소 · Ctrl+P 인쇄\nCtrl+E 편집 · Ctrl+0 맞춤",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    VerticalDivider()
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.domStorageEnabled = false
                            settings.allowFileAccess = false

                            webViewClient = object : WebViewClient() {
                                override fun shouldInterceptRequest(
                                    view: WebView?,
                                    request: WebResourceRequest
                                ): WebResourceResponse? {
                                    return assetInterceptor.shouldInterceptRequest(request.url)
                                }
                            }

                            addJavascriptInterface(
                                RhwpJsBridge(
                                    onEngineReadyCb = { post { onEngineReady() } },
                                    onDocumentLoadedCb = { post { onDocumentLoaded() } },
                                    onDocumentStateChangedCb = { s -> post { onDocumentStateChanged(s) } },
                                    onCurrentPageChangedCb = { c, t -> post { onCurrentPageChanged(c, t) } },
                                    onEditTargetSelectedCb = { t -> post { onEditTargetSelected(t) } },
                                    onQuickTextActionCb = { t -> post { onQuickTextAction(t) } },
                                    onDoubleTapZoomToggleCb = { post { onDoubleTapZoomToggle() } },
                                    onSearchUpdatedCb = { c, t -> post { onSearchUpdated(c, t) } },
                                    onExportReadyCb = { id, fmt, b64 -> post { onExportReady(id, fmt, b64) } },
                                    onPagePngReadyCb = { id, p, b64 -> post { onPagePngReady(id, p, b64) } },
                                    onTextExportReadyCb = { id, txt -> post { onTextExportReady(id, txt) } },
                                    onExportErrorCb = { id, err -> post { onExportError(id, err) } },
                                    onPrintReadyCb = { post { onPrintReady() } },
                                    onPasswordRequiredCb = { m -> post { onPasswordRequired(m) } },
                                    onLoadErrorCb = { m -> post { onLoadError(m) } },
                                    onRuntimeMessageCb = { m -> post { onRuntimeMessage(m) } }
                                ),
                                "HanDocBridge"
                            )

                            addOnLayoutChangeListener { v, left, _, right, _, oldLeft, _, oldRight, _ ->
                                val newW = right - left
                                val oldW = oldRight - oldLeft
                                if (newW > 0 && newW != oldW) {
                                    val d = v.resources.displayMetrics.density.coerceAtLeast(1f)
                                    val cw = (newW / d).toInt().coerceAtLeast(320)
                                    evaluateJavascript("window.handocSetZoom && window.handocSetZoom(${uiState.zoomPercent}, $cw);", null)
                                }
                            }

                            loadUrl(RhwpAssetInterceptor.VIEWER_URL)
                            webViewRef = this
                            onRegisterWebView(this)
                        }
                    },
                    update = { wv ->
                        webViewRef = wv
                        onRegisterWebView(wv)
                    }
                )

                // Floating Page Navigation Pill (shown on compact phone screens when multi-page)
                if (!isWideScreen && uiState.rhwpState.pageCount > 1) {
                    Surface(
                        onClick = onOpenPageJump,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.88f),
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = "${uiState.rhwpState.currentPage} / ${uiState.rhwpState.pageCount}쪽 · 이동",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            }
        }
    }

    // Paragraph / Table Cell Edit Bottom Sheet
    uiState.editTarget?.let { target ->
        EditParagraphBottomSheet(
            target = target,
            onDismiss = onDismissEditSheet,
            onApply = onApplyEdit,
            onInsertParagraphBelow = onInsertParagraphBelow,
            onTableAction = onTableAction,
            onOpenSignature = onOpenSignature,
            onPickPhoto = onPickPhoto
        )
    }

    // S-Pen / Finger Signature Pad Dialog
    if (uiState.signatureTarget != null) {
        SignaturePadDialog(
            onDismiss = onDismissSignature,
            onConfirmPng = onConfirmSignaturePng
        )
    }

    // Long-press Quick Copy / Edit Dialog
    uiState.quickCopyTarget?.let { qt ->
        AlertDialog(
            onDismissRequest = onDismissQuickCopy,
            title = { Text("텍스트 복사 · 빠른 편집", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(qt.locationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectionContainer {
                            Text(
                                text = qt.text,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onCopyQuickText(qt.text) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("복사")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { onEditQuickTarget(qt) }) { Text("바로 수정") }
                    TextButton(onClick = onDismissQuickCopy) { Text("닫기") }
                }
            }
        )
    }

    // Page Jump Dialog
    if (uiState.showPageJumpDialog && uiState.rhwpState.pageCount > 1) {
        PageJumpDialog(
            currentPage = uiState.rhwpState.currentPage,
            totalPages = uiState.rhwpState.pageCount,
            onDismiss = onDismissPageJump,
            onJump = onGoToPage
        )
    }

    // Encrypt Save Dialog
    if (uiState.showEncryptSaveDialog) {
        EncryptSaveDialog(
            onDismiss = onDismissEncryptSave,
            onConfirm = onConfirmEncryptSave
        )
    }

    // Print Options Dialog
    if (uiState.showPrintDialog) {
        PrintOptionsDialog(
            config = uiState.printConfig,
            onConfigChange = onUpdatePrintConfig,
            onDismiss = onDismissPrint,
            onConfirmPrint = onConfirmPrint
        )
    }

    // Password Dialog for encrypted files
    if (uiState.showPasswordDialog) {
        PasswordPromptDialog(
            errorMessage = uiState.passwordErrorMessage,
            onDismiss = onDismissPassword,
            onConfirm = onSubmitPassword
        )
    }

    // Document Info Dialog
    if (uiState.showDocumentInfoDialog) {
        DocumentInfoDialog(
            file = file,
            rhwpState = uiState.rhwpState,
            onDismiss = { onSetInfoVisible(false) }
        )
    }

    // Unsaved changes confirmation
    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("저장하지 않은 변경 사항") },
            text = { Text("${uiState.rhwpState.modifiedCount}회의 수정 내용이 아직 저장되지 않았습니다. 저장하지 않고 나가시겠습니까?") },
            confirmButton = {
                Button(onClick = { showUnsavedDialog = false; onSaveAsHwpx() }) { Text("다른 이름으로 저장") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showUnsavedDialog = false }) { Text("계속 편집") }
                    TextButton(
                        onClick = {
                            showUnsavedDialog = false
                            onRegisterWebView(null)
                            onBack()
                        }
                    ) { Text("나가기", color = MaterialTheme.colorScheme.error) }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageJumpDialog(
    currentPage: Int,
    totalPages: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit
) {
    var sliderValue by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("페이지 빠른 이동", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${sliderValue.roundToInt()}쪽 / 총 ${totalPages}쪽",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 1f..totalPages.toFloat(),
                    steps = (totalPages - 2).coerceAtLeast(0)
                )
                if (totalPages <= 24) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        for (p in 1..totalPages) {
                            FilterChip(
                                selected = p == sliderValue.roundToInt(),
                                onClick = { onJump(p) },
                                label = { Text("${p}쪽") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onJump(sliderValue.roundToInt()) }) {
                Text("이동")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun EncryptSaveDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, DocumentFormat) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var pwdConfirm by remember { mutableStateOf("") }
    var format by remember { mutableStateOf(DocumentFormat.HWPX) }
    val mismatch = pwdConfirm.isNotEmpty() && pwd != pwdConfirm

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("암호 걸어 저장 (보안)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "열기 암호를 설정해 문서를 안전하게 저장합니다.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = format == DocumentFormat.HWPX,
                        onClick = { format = DocumentFormat.HWPX },
                        label = { Text("HWPX (추천)") }
                    )
                    FilterChip(
                        selected = format == DocumentFormat.HWP,
                        onClick = { format = DocumentFormat.HWP },
                        label = { Text("HWP 5.0") }
                    )
                }
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text("암호 입력 (4자 이상 권장)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pwdConfirm,
                    onValueChange = { pwdConfirm = it },
                    label = { Text("암호 다시 입력") },
                    visualTransformation = PasswordVisualTransformation(),
                    isError = mismatch,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mismatch) {
                    Text("암호가 일치하지 않습니다.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = pwd.isNotEmpty() && pwd == pwdConfirm,
                onClick = { onConfirm(pwd, format) }
            ) {
                Text("저장 위치 선택")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun PasswordPromptDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("암호 입력", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("암호가 설정된 문서입니다. 열기 암호를 입력해 주세요.")
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text("문서 암호") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(pwd) }, enabled = pwd.isNotEmpty()) { Text("열기") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun DocumentInfoDialog(
    file: OpenedFileMeta,
    rhwpState: RhwpDocState,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("문서 정보", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("파일명: ${file.title}")
                Text("문서 형식: ${file.formatBadge}")
                if (rhwpState.version.isNotBlank()) Text("파일 버전: ${rhwpState.version}")
                Text("전체 쪽수: ${rhwpState.pageCount}쪽")
                Text("구역(섹션) 수: ${rhwpState.sectionCount}")
                Text("파일 크기: ${"%.1f".format(file.fileSizeBytes / 1024f)} KB")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "엔진: rHWP Core 0.9.2 (Rust + WASM) + Pretendard/나눔명조 내장",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("확인") }
        }
    )
}
