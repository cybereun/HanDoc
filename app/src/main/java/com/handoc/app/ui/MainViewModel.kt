package com.handoc.app.ui

import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.handoc.app.BuildConfig
import com.handoc.app.data.AppUpdateChecker
import com.handoc.app.data.AppUpdateInfo
import com.handoc.app.data.DocumentRepository
import com.handoc.app.data.RecentDocumentEntity
import com.handoc.app.data.UserPreferences
import com.handoc.app.engine.RhwpAssetInterceptor
import com.handoc.app.model.DocumentFormat
import com.handoc.app.model.DocumentTemplate
import com.handoc.app.model.DraftInfo
import com.handoc.app.model.OpenedFileMeta
import com.handoc.app.model.PrintConfig
import com.handoc.app.model.RhwpDocState
import com.handoc.app.model.RhwpEditTarget
import com.handoc.app.model.TextAlignment
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

data class HanDocUiState(
    val isLoading: Boolean = false,
    val engineReady: Boolean = false,
    val openedFile: OpenedFileMeta? = null,
    val rhwpState: RhwpDocState = RhwpDocState(),
    val zoomPercent: Int = 100,
    val darkMode: Boolean = false,
    val invertPages: Boolean = false,
    val keepScreenOn: Boolean = true,
    val editMode: Boolean = false,
    val editTarget: RhwpEditTarget? = null,
    val quickCopyTarget: RhwpEditTarget? = null,
    val signatureTarget: RhwpEditTarget? = null,
    val pendingImageTarget: RhwpEditTarget? = null,
    val searchVisible: Boolean = false,
    val replaceMode: Boolean = false,
    val searchQuery: String = "",
    val replaceText: String = "",
    val searchHitCurrent: Int = 0,
    val searchHitTotal: Int = 0,
    val showPrintDialog: Boolean = false,
    val printConfig: PrintConfig = PrintConfig(),
    val showDocumentInfoDialog: Boolean = false,
    val showPasswordDialog: Boolean = false,
    val passwordErrorMessage: String? = null,
    val showPageJumpDialog: Boolean = false,
    val showEncryptSaveDialog: Boolean = false,
    val autoDraftInfo: DraftInfo? = null,
    val lastAutoSavedTime: Long = 0L,
    val availableUpdate: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateDownloadProgress: Int? = null,
    val showUpdateDialog: Boolean = false
)

sealed interface ViewerCommand {
    data class LoadDocument(val docUrl: String, val password: String = "", val isPdf: Boolean = false) : ViewerCommand
    data class SetZoom(val percent: Int) : ViewerCommand
    data object FitToScreen : ViewerCommand
    data class GoToPage(val pageIndex0Based: Int) : ViewerCommand
    data class SetDarkMode(val enabled: Boolean) : ViewerCommand
    data class SetInvertPages(val enabled: Boolean) : ViewerCommand
    data class SetEditMode(val enabled: Boolean) : ViewerCommand
    data object ClearEditHighlight : ViewerCommand
    data class ApplyEdit(val payloadJson: String) : ViewerCommand
    data class InsertParagraphBelow(val sectionIndex: Int, val paragraphIndex: Int) : ViewerCommand
    data class TableAction(val payloadJson: String) : ViewerCommand
    data class InsertImage(val payloadJson: String, val base64Data: String) : ViewerCommand
    data object Undo : ViewerCommand
    data object Redo : ViewerCommand
    data class Search(val query: String) : ViewerCommand
    data class StepSearch(val delta: Int) : ViewerCommand
    data class ReplaceAll(val query: String, val replacement: String) : ViewerCommand
    data class ExportDocument(val format: DocumentFormat, val requestId: Int, val password: String = "") : ViewerCommand
    data class ExportPlainText(val requestId: Int) : ViewerCommand
    data class ExportPagePng(val pageIndex0Based: Int, val requestId: Int) : ViewerCommand
    data object MarkSaved : ViewerCommand
    data class PreparePrint(val landscape: Boolean, val marginMm: Float) : ViewerCommand
}

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
    data class ShareFile(val uri: Uri, val mimeType: String, val title: String) : UiEvent
    data class ExecuteWebViewPrint(val jobName: String, val landscape: Boolean) : UiEvent
    data class RequestPickImageForInsert(val target: RhwpEditTarget) : UiEvent
    data class RequestSaveEncryptedUri(val format: DocumentFormat, val suggestedName: String) : UiEvent
    data class RequestSaveAsHwpx(val suggestedName: String) : UiEvent
    data class CopyTextToClipboard(val text: String) : UiEvent
    data class InstallApk(val apkUri: Uri) : UiEvent
    data class OpenExternalUrl(val url: String) : UiEvent
}

private sealed interface PendingExportAction {
    data class Overwrite(val uri: Uri, val format: DocumentFormat) : PendingExportAction
    data class SaveAs(val uri: Uri, val format: DocumentFormat, val password: String = "") : PendingExportAction
    data class ExportText(val uri: Uri) : PendingExportAction
    data class Share(val format: DocumentFormat) : PendingExportAction
    data object SharePagePng : PendingExportAction
    data object AutoSaveDraft : PendingExportAction
}

class MainViewModel(
    private val repository: DocumentRepository,
    private val preferences: UserPreferences,
    private val updateChecker: AppUpdateChecker
) : ViewModel() {

    val recentDocuments: StateFlow<List<RecentDocumentEntity>> = repository
        .observeRecentDocuments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow(
        HanDocUiState(
            zoomPercent = preferences.zoomPercent,
            darkMode = preferences.darkMode,
            invertPages = preferences.invertPages,
            keepScreenOn = preferences.keepScreenOn
        )
    )
    val uiState: StateFlow<HanDocUiState> = _uiState.asStateFlow()

    private val _commands = Channel<ViewerCommand>(Channel.BUFFERED)
    val commands: Flow<ViewerCommand> = _commands.receiveAsFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    private val exportReqSeq = AtomicInteger(1)
    private val pendingExports = mutableMapOf<Int, PendingExportAction>()
    private var pendingLoadAfterEngineReady: Triple<String, String, Boolean>? = null
    private var pendingEncryptPassword: String = ""
    private var pendingEncryptFormat: DocumentFormat = DocumentFormat.HWPX
    private var autoSaveJob: Job? = null
    private var lastAutoSavedModCount: Int = 0

    init {
        refreshAutoDraftInfo()
        if (BuildConfig.ENABLE_SELF_UPDATE) {
            checkForAppUpdate(manual = false)
        }
    }

    fun checkForAppUpdate(manual: Boolean) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (_uiState.value.isCheckingUpdate) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            val result = updateChecker.checkLatestRelease()
            _uiState.update { it.copy(isCheckingUpdate = false) }
            result.onSuccess { info ->
                if (info.isUpdateAvailable) {
                    val skipped = preferences.skippedUpdateVersion == info.latestVersion
                    if (manual || !skipped) {
                        _uiState.update {
                            it.copy(
                                availableUpdate = info,
                                showUpdateDialog = manual
                            )
                        }
                    }
                } else if (manual) {
                    _events.emit(UiEvent.ShowMessage("현재 최신 버전(v${BuildConfig.VERSION_NAME})을 사용 중입니다."))
                }
            }.onFailure { err ->
                if (manual) {
                    _events.emit(UiEvent.ShowMessage("업데이트 확인 실패: 네트워크 연결을 확인해 주세요."))
                }
            }
        }
    }

    fun openUpdateDialog() {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        if (_uiState.value.availableUpdate != null) {
            _uiState.update { it.copy(showUpdateDialog = true) }
        } else {
            checkForAppUpdate(manual = true)
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun skipAvailableUpdate() {
        val ver = _uiState.value.availableUpdate?.latestVersion ?: return
        preferences.skippedUpdateVersion = ver
        _uiState.update { it.copy(availableUpdate = null, showUpdateDialog = false) }
    }

    fun startUpdateDownload() {
        if (!BuildConfig.ENABLE_SELF_UPDATE) return
        val info = _uiState.value.availableUpdate ?: return
        val apkUrl = info.apkDownloadUrl
        if (apkUrl.isNullOrBlank()) {
            openUpdateWebsite(info.releasePageUrl)
            return
        }
        if (_uiState.value.updateDownloadProgress != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(updateDownloadProgress = 0) }
            val res = updateChecker.downloadApk(apkUrl, info.apkFileName) { pct ->
                _uiState.update { it.copy(updateDownloadProgress = pct) }
            }
            _uiState.update { it.copy(updateDownloadProgress = null) }
            res.onSuccess { apkUri ->
                _uiState.update { it.copy(showUpdateDialog = false) }
                _events.emit(UiEvent.InstallApk(apkUri))
            }.onFailure { err ->
                _events.emit(UiEvent.ShowMessage(err.message ?: "업데이트 다운로드에 실패했습니다."))
            }
        }
    }

    fun openUpdateWebsite(url: String = AppUpdateChecker.WEBSITE_URL) {
        _uiState.update { it.copy(showUpdateDialog = false) }
        viewModelScope.launch {
            _events.emit(UiEvent.OpenExternalUrl(url))
        }
    }

    fun refreshAutoDraftInfo() {
        viewModelScope.launch {
            val info = repository.loadAutoDraftInfo()
            _uiState.update { it.copy(autoDraftInfo = info) }
        }
    }

    fun recoverAutoDraft() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val meta = repository.openAutoDraftRaw()
                startLoadingMeta(meta, autoEnableEditMode = true)
                _events.emit(UiEvent.ShowMessage("임시 저장된 초안을 복구했습니다. 작업 후 저장해 주세요."))
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "초안을 복구할 수 없습니다."))
            }
        }
    }

    fun discardAutoDraft() {
        viewModelScope.launch {
            repository.clearAutoDraft()
            _uiState.update { it.copy(autoDraftInfo = null) }
        }
    }

    fun triggerQuickSave() {
        val file = _uiState.value.openedFile ?: return
        if (!file.sourceUriString.isNullOrBlank()) {
            overwriteOriginal()
        } else {
            triggerSaveAsHwpx()
        }
    }

    fun triggerSaveAsHwpx() {
        viewModelScope.launch {
            _events.emit(UiEvent.RequestSaveAsHwpx(suggestedSaveFileName(DocumentFormat.HWPX)))
        }
    }

    fun stepPage(delta: Int) {
        val st = _uiState.value.rhwpState
        if (st.pageCount <= 1) return
        val target = (st.currentPage + delta).coerceIn(1, st.pageCount)
        goToPage(target)
    }

    fun currentRawBytes(): ByteArray? = _uiState.value.openedFile?.rawBytes

    fun openUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showPasswordDialog = false, passwordErrorMessage = null) }
            try {
                val meta = repository.openRawFromUri(uri)
                startLoadingMeta(meta)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "문서를 열 수 없습니다."))
            }
        }
    }

    fun openSampleDocument() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, showPasswordDialog = false, passwordErrorMessage = null) }
            try {
                val meta = repository.openBuiltInSampleRaw()
                startLoadingMeta(meta)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "샘플 문서를 열 수 없습니다."))
            }
        }
    }

    fun createNewFromTemplate(template: DocumentTemplate) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val meta = repository.createNewFromTemplate(template)
                startLoadingMeta(meta, autoEnableEditMode = true)
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "새 문서를 만들 수 없습니다."))
            }
        }
    }

    private var enableEditAfterLoad = false

    private fun startLoadingMeta(meta: OpenedFileMeta, password: String = "", autoEnableEditMode: Boolean = false) {
        val docUrl = RhwpAssetInterceptor.documentUrl(meta.loadId)
        val wasReady = _uiState.value.engineReady
        enableEditAfterLoad = autoEnableEditMode
        _uiState.update {
            it.copy(
                isLoading = true,
                openedFile = meta,
                rhwpState = RhwpDocState(),
                editMode = false,
                editTarget = null,
                quickCopyTarget = null,
                signatureTarget = null,
                searchVisible = false,
                replaceMode = false,
                searchQuery = "",
                replaceText = "",
                searchHitCurrent = 0,
                searchHitTotal = 0,
                showPasswordDialog = false,
                passwordErrorMessage = null
            )
        }
        if (wasReady) {
            _commands.trySend(ViewerCommand.SetDarkMode(_uiState.value.darkMode))
            _commands.trySend(ViewerCommand.SetInvertPages(_uiState.value.invertPages))
            _commands.trySend(ViewerCommand.SetZoom(_uiState.value.zoomPercent))
            _commands.trySend(ViewerCommand.LoadDocument(docUrl, password, meta.isPdfSource))
        } else {
            pendingLoadAfterEngineReady = Triple(docUrl, password, meta.isPdfSource)
        }
    }

    fun onWebViewEngineReady() {
        _uiState.update { it.copy(engineReady = true) }
        _commands.trySend(ViewerCommand.SetDarkMode(_uiState.value.darkMode))
        _commands.trySend(ViewerCommand.SetInvertPages(_uiState.value.invertPages))
        _commands.trySend(ViewerCommand.SetZoom(_uiState.value.zoomPercent))
        val pending = pendingLoadAfterEngineReady
        pendingLoadAfterEngineReady = null
        if (pending != null) {
            _commands.trySend(ViewerCommand.LoadDocument(pending.first, pending.second, pending.third))
        } else {
            _uiState.value.openedFile?.let { file ->
                _commands.trySend(ViewerCommand.LoadDocument(RhwpAssetInterceptor.documentUrl(file.loadId), "", file.isPdfSource))
            }
        }
    }

    fun onDocumentLoaded() {
        val isPdf = _uiState.value.openedFile?.isPdfSource == true
        val autoEdit = enableEditAfterLoad
        enableEditAfterLoad = false
        _uiState.update {
            it.copy(
                isLoading = false,
                showPasswordDialog = false,
                passwordErrorMessage = null,
                editMode = autoEdit
            )
        }
        if (autoEdit) {
            _commands.trySend(ViewerCommand.SetEditMode(true))
        }
        if (isPdf) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("PDF를 편집 가능한 한글 문서로 변환했습니다! 편집·저장할 수 있습니다."))
            }
        }
    }

    fun onDocumentStateChanged(jsonStr: String) {
        runCatching {
            val obj = JSONObject(jsonStr)
            _uiState.update { state ->
                val curPage = state.rhwpState.currentPage.coerceIn(1, obj.optInt("pageCount", 1).coerceAtLeast(1))
                val modCount = obj.optInt("modifiedCount", 0)
                val nextState = RhwpDocState(
                    pageCount = obj.optInt("pageCount", 0),
                    currentPage = curPage,
                    sectionCount = obj.optInt("sectionCount", 1),
                    version = obj.optString("version", ""),
                    encrypted = obj.optBoolean("encrypted", false),
                    hwp3Variant = obj.optBoolean("hwp3Variant", false),
                    canUndo = obj.optBoolean("canUndo", false),
                    canRedo = obj.optBoolean("canRedo", false),
                    modifiedCount = modCount,
                    hasUnsavedChanges = obj.optBoolean("hasUnsavedChanges", false)
                )
                if (modCount > 0 && modCount != lastAutoSavedModCount) {
                    scheduleAutoSaveDraft(modCount)
                }
                state.copy(rhwpState = nextState)
            }
        }
    }

    private fun scheduleAutoSaveDraft(modCount: Int) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(2500)
            if (_uiState.value.openedFile != null && _uiState.value.rhwpState.modifiedCount == modCount && modCount > 0) {
                lastAutoSavedModCount = modCount
                val reqId = exportReqSeq.getAndIncrement()
                pendingExports[reqId] = PendingExportAction.AutoSaveDraft
                _commands.trySend(ViewerCommand.ExportDocument(DocumentFormat.HWPX, reqId))
            }
        }
    }

    fun onCurrentPageChanged(current1Based: Int, total: Int) {
        _uiState.update {
            it.copy(
                rhwpState = it.rhwpState.copy(
                    currentPage = current1Based.coerceAtLeast(1),
                    pageCount = if (total > 0) total else it.rhwpState.pageCount
                )
            )
        }
    }

    fun onPasswordRequired(reason: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                showPasswordDialog = true,
                passwordErrorMessage = if (it.showPasswordDialog) "암호가 올바르지 않습니다. 다시 입력해 주세요." else null
            )
        }
    }

    fun submitDocumentPassword(password: String) {
        val file = _uiState.value.openedFile ?: return
        _uiState.update { it.copy(isLoading = true, showPasswordDialog = false) }
        val docUrl = RhwpAssetInterceptor.documentUrl(file.loadId)
        _commands.trySend(ViewerCommand.LoadDocument(docUrl, password, file.isPdfSource))
    }

    fun dismissPasswordDialog() {
        _uiState.update { it.copy(showPasswordDialog = false) }
        closeDocument()
    }

    fun onLoadError(message: String) {
        _uiState.update { it.copy(isLoading = false) }
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage("문서 로드 오류: $message"))
        }
    }

    fun onRuntimeMessage(message: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(message))
        }
    }

    fun closeDocument() {
        autoSaveJob?.cancel()
        lastAutoSavedModCount = 0
        pendingLoadAfterEngineReady = null
        pendingExports.clear()
        viewModelScope.launch {
            repository.clearAutoDraft()
            _uiState.update { it.copy(autoDraftInfo = null, lastAutoSavedTime = 0L) }
        }
        _uiState.update {
            it.copy(
                openedFile = null,
                engineReady = false,
                isLoading = false,
                rhwpState = RhwpDocState(),
                editMode = false,
                editTarget = null,
                quickCopyTarget = null,
                signatureTarget = null,
                searchVisible = false,
                replaceMode = false,
                searchQuery = "",
                replaceText = "",
                searchHitCurrent = 0,
                searchHitTotal = 0,
                showPasswordDialog = false,
                showPageJumpDialog = false,
                showEncryptSaveDialog = false
            )
        }
    }

    fun toggleFavorite(entity: RecentDocumentEntity) {
        viewModelScope.launch { repository.toggleFavorite(entity) }
    }

    fun removeRecent(uriString: String) {
        viewModelScope.launch { repository.removeRecent(uriString) }
    }

    // ============ Reading UX: Zoom, Page Jump, Invert, Keep Screen On ============

    fun changeZoom(delta: Int) {
        val next = (_uiState.value.zoomPercent + delta).coerceIn(60, 260)
        preferences.zoomPercent = next
        _uiState.update { it.copy(zoomPercent = next) }
        _commands.trySend(ViewerCommand.SetZoom(next))
    }

    fun resetZoom() {
        preferences.zoomPercent = 100
        _uiState.update { it.copy(zoomPercent = 100) }
        _commands.trySend(ViewerCommand.FitToScreen)
    }

    fun onDoubleTapZoomToggle() {
        if (_uiState.value.zoomPercent > 110) {
            resetZoom()
        } else {
            preferences.zoomPercent = 165
            _uiState.update { it.copy(zoomPercent = 165) }
            _commands.trySend(ViewerCommand.SetZoom(165))
        }
    }

    fun openPageJumpDialog() {
        if (_uiState.value.rhwpState.pageCount > 1) {
            _uiState.update { it.copy(showPageJumpDialog = true) }
        }
    }

    fun dismissPageJumpDialog() {
        _uiState.update { it.copy(showPageJumpDialog = false) }
    }

    fun goToPage(page1Based: Int) {
        _uiState.update { it.copy(showPageJumpDialog = false) }
        _commands.trySend(ViewerCommand.GoToPage((page1Based - 1).coerceAtLeast(0)))
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.darkMode
        preferences.darkMode = next
        _uiState.update { it.copy(darkMode = next) }
        _commands.trySend(ViewerCommand.SetDarkMode(next))
    }

    fun toggleInvertPages() {
        val next = !_uiState.value.invertPages
        preferences.invertPages = next
        _uiState.update { it.copy(invertPages = next) }
        _commands.trySend(ViewerCommand.SetInvertPages(next))
    }

    fun toggleKeepScreenOn() {
        val next = !_uiState.value.keepScreenOn
        preferences.keepScreenOn = next
        _uiState.update { it.copy(keepScreenOn = next) }
    }

    // ============ Editing, Quick Copy, Tables, S-Pen Signature & Photos ============

    fun toggleEditMode() {
        val next = !_uiState.value.editMode
        _uiState.update { it.copy(editMode = next, editTarget = null, quickCopyTarget = null) }
        _commands.trySend(ViewerCommand.SetEditMode(next))
        if (next) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("편집 모드 켜짐 · 수정할 문장이나 표 칸을 터치하세요"))
            }
        }
    }

    private fun parseEditTarget(jsonStr: String): RhwpEditTarget? = runCatching {
        val obj = JSONObject(jsonStr)
        val align = when (obj.optString("alignment", "left").lowercase()) {
            "center" -> TextAlignment.CENTER
            "right" -> TextAlignment.RIGHT
            "justify", "distribute" -> TextAlignment.JUSTIFY
            else -> TextAlignment.LEFT
        }
        RhwpEditTarget(
            targetId = obj.optString("targetId"),
            isCell = obj.optBoolean("isCell", false),
            sectionIndex = obj.optInt("sectionIndex", 0),
            paragraphIndex = obj.optInt("paragraphIndex", 0),
            parentParaIndex = obj.optInt("parentParaIndex", -1),
            cellPathJson = obj.optString("cellPathJson", ""),
            cellRowIndex = obj.optInt("cellRowIndex", 0),
            cellColIndex = obj.optInt("cellColIndex", 0),
            locationLabel = obj.optString("locationLabel", "본문 문단"),
            text = obj.optString("text", ""),
            bold = obj.optBoolean("bold", false),
            italic = obj.optBoolean("italic", false),
            underline = obj.optBoolean("underline", false),
            strikethrough = obj.optBoolean("strikethrough", false),
            fontSizePt = obj.optDouble("fontSizePt", 10.5).toFloat(),
            textColorHex = obj.optString("textColorHex", "#000000"),
            alignment = align,
            lineSpacing = obj.optDouble("lineSpacing", 160.0),
            lineSpacingType = obj.optString("lineSpacingType", "Percent")
        )
    }.getOrNull()

    fun onEditTargetSelected(jsonStr: String) {
        parseEditTarget(jsonStr)?.let { target ->
            _uiState.update { it.copy(editTarget = target) }
        }
    }

    fun onQuickTextAction(jsonStr: String) {
        parseEditTarget(jsonStr)?.let { target ->
            _uiState.update { it.copy(quickCopyTarget = target) }
        }
    }

    fun dismissQuickCopyDialog() {
        _uiState.update { it.copy(quickCopyTarget = null) }
        _commands.trySend(ViewerCommand.ClearEditHighlight)
    }

    fun copyQuickTargetText(text: String) {
        _uiState.update { it.copy(quickCopyTarget = null) }
        _commands.trySend(ViewerCommand.ClearEditHighlight)
        viewModelScope.launch {
            _events.emit(UiEvent.CopyTextToClipboard(text))
            _events.emit(UiEvent.ShowMessage("텍스트를 클립보드에 복사했습니다."))
        }
    }

    fun editQuickTargetDirectly(target: RhwpEditTarget) {
        _uiState.update { it.copy(quickCopyTarget = null, editMode = true, editTarget = target) }
        _commands.trySend(ViewerCommand.SetEditMode(true))
    }

    fun dismissEditSheet() {
        _uiState.update { it.copy(editTarget = null) }
        _commands.trySend(ViewerCommand.ClearEditHighlight)
    }

    fun applyEdit(
        target: RhwpEditTarget,
        newText: String,
        bold: Boolean,
        italic: Boolean,
        underline: Boolean,
        strikethrough: Boolean,
        fontSizePt: Float,
        textColorHex: String,
        alignment: TextAlignment
    ) {
        val textChanged = newText != target.text
        val charChanged = bold != target.bold ||
            italic != target.italic ||
            underline != target.underline ||
            strikethrough != target.strikethrough ||
            kotlin.math.abs(fontSizePt - target.fontSizePt) >= 0.1f ||
            !textColorHex.equals(target.textColorHex, ignoreCase = true)

        val charPatch = JSONObject()
        if (charChanged) {
            // Always supply full fontSize + style fields so rHWP preserves fontSize cleanly
            charPatch.put("fontSize", (fontSizePt * 100f).toInt())
            charPatch.put("bold", bold)
            charPatch.put("italic", italic)
            charPatch.put("underline", underline)
            charPatch.put("strikethrough", strikethrough)
            charPatch.put("textColor", textColorHex)
        }

        val paraPatch = JSONObject()
        if (alignment != target.alignment) {
            paraPatch.put(
                "alignment",
                when (alignment) {
                    TextAlignment.LEFT -> "left"
                    TextAlignment.CENTER -> "center"
                    TextAlignment.RIGHT -> "right"
                    TextAlignment.JUSTIFY -> "justify"
                }
            )
            if (target.lineSpacing > 0.0) {
                paraPatch.put("lineSpacing", target.lineSpacing)
                paraPatch.put("lineSpacingType", target.lineSpacingType)
            }
        }

        _uiState.update { it.copy(editTarget = null) }
        if (!textChanged && charPatch.length() == 0 && paraPatch.length() == 0) {
            _commands.trySend(ViewerCommand.ClearEditHighlight)
            return
        }

        val payload = JSONObject().apply {
            put("isCell", target.isCell)
            put("sectionIndex", target.sectionIndex)
            put("paragraphIndex", target.paragraphIndex)
            put("parentParaIndex", target.parentParaIndex)
            put("cellPathJson", target.cellPathJson)
            put("newText", newText)
            put("textChanged", textChanged)
            put("charPatch", charPatch)
            put("paraPatch", paraPatch)
        }
        _commands.trySend(ViewerCommand.ApplyEdit(payload.toString()))
    }

    fun insertParagraphBelow(target: RhwpEditTarget) {
        _uiState.update { it.copy(editTarget = null) }
        _commands.trySend(ViewerCommand.InsertParagraphBelow(target.sectionIndex, target.paragraphIndex))
    }

    fun performTableAction(target: RhwpEditTarget, action: String) {
        _uiState.update { it.copy(editTarget = null) }
        val payload = JSONObject().apply {
            put("action", action)
            put("sectionIndex", target.sectionIndex)
            put("paragraphIndex", target.paragraphIndex)
            put("parentParaIndex", target.parentParaIndex)
            put("cellPathJson", target.cellPathJson)
            put("cellRowIndex", target.cellRowIndex)
            put("cellColIndex", target.cellColIndex)
            put("rows", 3)
            put("cols", 3)
        }
        _commands.trySend(ViewerCommand.TableAction(payload.toString()))
    }

    fun openSignaturePad(target: RhwpEditTarget) {
        _uiState.update { it.copy(editTarget = null, signatureTarget = target) }
    }

    fun dismissSignaturePad() {
        _uiState.update { it.copy(signatureTarget = null) }
        _commands.trySend(ViewerCommand.ClearEditHighlight)
    }

    fun insertSignaturePng(pngBytes: ByteArray, widthPx: Int, heightPx: Int) {
        val target = _uiState.value.signatureTarget ?: return
        _uiState.update { it.copy(signatureTarget = null) }
        val b64 = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
        val widthMm = if (target.isCell) 32.0 else 44.0
        val heightMm = widthMm * (heightPx.toDouble() / widthPx.coerceAtLeast(1))
        val payload = JSONObject().apply {
            put("isCell", target.isCell)
            put("sectionIndex", target.sectionIndex)
            put("paragraphIndex", target.paragraphIndex)
            put("parentParaIndex", target.parentParaIndex)
            put("cellPathJson", target.cellPathJson)
            put("widthMm", widthMm)
            put("heightMm", heightMm)
            put("naturalWidthPx", widthPx)
            put("naturalHeightPx", heightPx)
            put("extension", "png")
            put("description", "손글씨 서명")
        }
        _commands.trySend(ViewerCommand.InsertImage(payload.toString(), b64))
    }

    fun requestPickPhoto(target: RhwpEditTarget) {
        _uiState.update { it.copy(editTarget = null, pendingImageTarget = target) }
        viewModelScope.launch {
            _events.emit(UiEvent.RequestPickImageForInsert(target))
        }
    }

    fun onPhotoPickedForInsert(uri: Uri) {
        val target = _uiState.value.pendingImageTarget ?: return
        _uiState.update { it.copy(pendingImageTarget = null, isLoading = true) }
        viewModelScope.launch {
            try {
                val img = repository.readImageFromUri(uri)
                val maxWmm = if (target.isCell) 45.0 else 110.0
                val ratio = img.heightPx.toDouble() / img.widthPx.coerceAtLeast(1)
                val hMm = (maxWmm * ratio).coerceIn(15.0, 140.0)
                val payload = JSONObject().apply {
                    put("isCell", target.isCell)
                    put("sectionIndex", target.sectionIndex)
                    put("paragraphIndex", target.paragraphIndex)
                    put("parentParaIndex", target.parentParaIndex)
                    put("cellPathJson", target.cellPathJson)
                    put("widthMm", maxWmm)
                    put("heightMm", hMm)
                    put("naturalWidthPx", img.widthPx)
                    put("naturalHeightPx", img.heightPx)
                    put("extension", img.extension)
                    put("description", "삽입 사진")
                }
                _uiState.update { it.copy(isLoading = false) }
                _commands.trySend(ViewerCommand.InsertImage(payload.toString(), img.base64))
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "사진을 불러오지 못했습니다."))
            }
        }
    }

    fun undo() { _commands.trySend(ViewerCommand.Undo) }
    fun redo() { _commands.trySend(ViewerCommand.Redo) }

    // ============ Search & Replace ============

    fun openSearch(withReplace: Boolean = false) {
        _uiState.update { it.copy(searchVisible = true, replaceMode = withReplace) }
    }

    fun closeSearch() {
        _uiState.update {
            it.copy(
                searchVisible = false,
                replaceMode = false,
                searchQuery = "",
                replaceText = "",
                searchHitCurrent = 0,
                searchHitTotal = 0
            )
        }
        _commands.trySend(ViewerCommand.Search(""))
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        _commands.trySend(ViewerCommand.Search(query))
    }

    fun updateReplaceText(text: String) {
        _uiState.update { it.copy(replaceText = text) }
    }

    fun toggleReplaceMode() {
        _uiState.update { it.copy(replaceMode = !it.replaceMode) }
    }

    fun stepSearchHit(delta: Int) {
        _commands.trySend(ViewerCommand.StepSearch(delta))
    }

    fun onSearchUpdated(current: Int, total: Int) {
        _uiState.update { it.copy(searchHitCurrent = current, searchHitTotal = total) }
    }

    fun replaceAllMatches() {
        val query = _uiState.value.searchQuery
        val replacement = _uiState.value.replaceText
        if (query.isBlank()) return
        _commands.trySend(ViewerCommand.ReplaceAll(query, replacement))
    }

    // ============ Save / Encrypted Save / Share / Page PNG ============

    fun overwriteOriginal() {
        val file = _uiState.value.openedFile ?: return
        val uriStr = file.sourceUriString
        if (uriStr.isNullOrBlank()) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("새 문서이거나 변환된 파일입니다. '다른 이름으로 저장'을 사용해 주세요."))
            }
            return
        }
        val reqId = exportReqSeq.getAndIncrement()
        pendingExports[reqId] = PendingExportAction.Overwrite(Uri.parse(uriStr), file.format)
        _uiState.update { it.copy(isLoading = true) }
        _commands.trySend(ViewerCommand.ExportDocument(file.format, reqId))
    }

    fun saveAsToUri(targetUri: Uri, targetFormat: DocumentFormat, password: String = "") {
        val reqId = exportReqSeq.getAndIncrement()
        pendingExports[reqId] = PendingExportAction.SaveAs(targetUri, targetFormat, password)
        _uiState.update { it.copy(isLoading = true) }
        _commands.trySend(ViewerCommand.ExportDocument(targetFormat, reqId, password))
    }

    fun openEncryptSaveDialog() {
        _uiState.update { it.copy(showEncryptSaveDialog = true) }
    }

    fun dismissEncryptSaveDialog() {
        _uiState.update { it.copy(showEncryptSaveDialog = false) }
    }

    fun confirmEncryptSaveSettings(password: String, format: DocumentFormat) {
        pendingEncryptPassword = password
        pendingEncryptFormat = format
        _uiState.update { it.copy(showEncryptSaveDialog = false) }
        val base = (_uiState.value.openedFile?.title ?: "문서").substringBeforeLast('.')
        viewModelScope.launch {
            _events.emit(UiEvent.RequestSaveEncryptedUri(format, "${base}_암호설정.${format.extension}"))
        }
    }

    fun onEncryptedSaveUriSelected(uri: Uri) {
        val pwd = pendingEncryptPassword
        val fmt = pendingEncryptFormat
        pendingEncryptPassword = ""
        saveAsToUri(uri, fmt, pwd)
    }

    fun exportPlainText(targetUri: Uri) {
        val reqId = exportReqSeq.getAndIncrement()
        pendingExports[reqId] = PendingExportAction.ExportText(targetUri)
        _uiState.update { it.copy(isLoading = true) }
        _commands.trySend(ViewerCommand.ExportPlainText(reqId))
    }

    fun shareCurrentDocument() {
        val file = _uiState.value.openedFile ?: return
        val reqId = exportReqSeq.getAndIncrement()
        pendingExports[reqId] = PendingExportAction.Share(file.format)
        _uiState.update { it.copy(isLoading = true) }
        _commands.trySend(ViewerCommand.ExportDocument(file.format, reqId))
    }

    fun shareCurrentPageAsPng() {
        val page0 = (_uiState.value.rhwpState.currentPage - 1).coerceAtLeast(0)
        val reqId = exportReqSeq.getAndIncrement()
        pendingExports[reqId] = PendingExportAction.SharePagePng
        _uiState.update { it.copy(isLoading = true) }
        _commands.trySend(ViewerCommand.ExportPagePng(page0, reqId))
    }

    fun onExportReady(requestId: Int, formatStr: String, base64Data: String) {
        val action = pendingExports.remove(requestId) ?: return
        val file = _uiState.value.openedFile ?: return
        viewModelScope.launch {
            try {
                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                when (action) {
                    is PendingExportAction.Overwrite -> {
                        repository.writeExportedBytesToUri(
                            outputBytes = bytes,
                            targetUri = action.uri,
                            targetFormat = action.format,
                            backupSourceBytes = file.rawBytes,
                            backupTitle = file.title
                        )
                        repository.clearAutoDraft()
                        lastAutoSavedModCount = 0
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                autoDraftInfo = null,
                                openedFile = file.copy(rawBytes = bytes, fileSizeBytes = bytes.size.toLong())
                            )
                        }
                        _commands.trySend(ViewerCommand.MarkSaved)
                        _events.emit(UiEvent.ShowMessage("원본 파일에 저장되었습니다."))
                    }
                    is PendingExportAction.SaveAs -> {
                        val savedName = repository.writeExportedBytesToUri(
                            outputBytes = bytes,
                            targetUri = action.uri,
                            targetFormat = action.format
                        )
                        repository.clearAutoDraft()
                        lastAutoSavedModCount = 0
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                autoDraftInfo = null,
                                openedFile = file.copy(
                                    title = savedName,
                                    format = action.format,
                                    formatBadge = action.format.badge,
                                    sourceUriString = action.uri.toString(),
                                    rawBytes = bytes,
                                    fileSizeBytes = bytes.size.toLong(),
                                    isPdfSource = false
                                )
                            )
                        }
                        _commands.trySend(ViewerCommand.MarkSaved)
                        val msg = if (action.password.isNotEmpty()) "암호 설정 저장 완료: $savedName" else "저장 완료: $savedName"
                        _events.emit(UiEvent.ShowMessage(msg))
                    }
                    is PendingExportAction.AutoSaveDraft -> {
                        val draft = repository.saveAutoDraft(
                            title = file.title,
                            sourceUriString = file.sourceUriString,
                            format = file.format,
                            hwpxBytes = bytes
                        )
                        _uiState.update { it.copy(autoDraftInfo = draft, lastAutoSavedTime = draft.savedAt) }
                    }
                    is PendingExportAction.Share -> {
                        val (shareUri, mime) = repository.prepareShareFileFromBytes(bytes, file.title, action.format)
                        _uiState.update { it.copy(isLoading = false) }
                        _events.emit(UiEvent.ShareFile(shareUri, mime, file.title))
                    }
                    else -> _uiState.update { it.copy(isLoading = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "저장 중 오류가 발생했습니다."))
            }
        }
    }

    fun onPagePngReady(requestId: Int, pageNumber: Int, base64Png: String) {
        pendingExports.remove(requestId)
        val file = _uiState.value.openedFile ?: return
        viewModelScope.launch {
            try {
                val pngBytes = Base64.decode(base64Png, Base64.DEFAULT)
                val (shareUri, mime) = repository.prepareSharePngFromBytes(pngBytes, file.title, pageNumber)
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShareFile(shareUri, mime, "${file.title} (${pageNumber}쪽)"))
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "이미지 변환 실패"))
            }
        }
    }

    fun onTextExportReady(requestId: Int, plainText: String) {
        val action = pendingExports.remove(requestId) as? PendingExportAction.ExportText ?: return
        viewModelScope.launch {
            try {
                repository.writePlainTextToUri(plainText, action.uri)
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage("텍스트(.txt) 파일로 내보냈습니다."))
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(UiEvent.ShowMessage(e.message ?: "텍스트 저장 실패"))
            }
        }
    }

    fun onExportError(requestId: Int, errorMsg: String) {
        pendingExports.remove(requestId)
        _uiState.update { it.copy(isLoading = false) }
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage("내보내기 오류: $errorMsg"))
        }
    }

    // ============ Print / PDF ============

    fun openPrintDialog() { _uiState.update { it.copy(showPrintDialog = true) } }
    fun dismissPrintDialog() { _uiState.update { it.copy(showPrintDialog = false) } }
    fun updatePrintConfig(config: PrintConfig) { _uiState.update { it.copy(printConfig = config) } }

    fun confirmPrint() {
        val config = _uiState.value.printConfig
        _uiState.update { it.copy(showPrintDialog = false, isLoading = true) }
        val marginMm = config.marginMode.marginMm ?: -1f
        _commands.trySend(ViewerCommand.PreparePrint(config.landscape, marginMm))
    }

    fun onPrintReady() {
        val file = _uiState.value.openedFile ?: return
        val config = _uiState.value.printConfig
        _uiState.update { it.copy(isLoading = false) }
        val jobName = file.title.substringBeforeLast('.').ifBlank { "HanDoc_Document" }
        viewModelScope.launch {
            _events.emit(UiEvent.ExecuteWebViewPrint(jobName, config.landscape))
        }
    }

    fun setDocumentInfoVisible(visible: Boolean) {
        _uiState.update { it.copy(showDocumentInfoDialog = visible) }
    }

    fun suggestedSaveFileName(targetFormat: DocumentFormat): String {
        val title = _uiState.value.openedFile?.title ?: "문서"
        val base = title.substringBeforeLast('.')
        return "${base}_수정본.${targetFormat.extension}"
    }

    class Factory(
        private val repository: DocumentRepository,
        private val preferences: UserPreferences,
        private val updateChecker: AppUpdateChecker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository, preferences, updateChecker) as T
        }
    }
}
