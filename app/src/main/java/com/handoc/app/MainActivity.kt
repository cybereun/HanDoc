package com.handoc.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.Settings
import android.view.KeyEvent
import android.view.WindowManager
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoc.app.model.DocumentFormat
import com.handoc.app.ui.HomeScreen
import com.handoc.app.ui.MainViewModel
import com.handoc.app.ui.UiEvent
import com.handoc.app.ui.ViewerScreen
import com.handoc.app.ui.theme.HanDocTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as HanDocApplication
        MainViewModel.Factory(app.repository, app.preferences, app.updateChecker)
    }

    private var activeViewerWebView: WebView? = null
    private var pendingInstallApkUri: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val recentDocs by viewModel.recentDocuments.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            var pendingSaveFormat by remember { mutableStateOf(DocumentFormat.HWPX) }

            // Keep screen on while reading if enabled
            DisposableEffect(uiState.openedFile != null, uiState.keepScreenOn) {
                if (uiState.openedFile != null && uiState.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val openDocumentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) viewModel.openUri(uri)
            }

            val saveDocumentLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("*/*")
            ) { uri: Uri? ->
                if (uri != null) viewModel.saveAsToUri(uri, pendingSaveFormat)
            }

            val saveEncryptedLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("*/*")
            ) { uri: Uri? ->
                if (uri != null) viewModel.onEncryptedSaveUriSelected(uri)
            }

            val exportTextLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("text/plain")
            ) { uri: Uri? ->
                if (uri != null) viewModel.exportPlainText(uri)
            }

            val pickPhotoLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri: Uri? ->
                if (uri != null) viewModel.onPhotoPickedForInsert(uri)
            }

            val unknownSourcesLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                val apkUri = pendingInstallApkUri
                if (apkUri != null && (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || packageManager.canRequestPackageInstalls())) {
                    pendingInstallApkUri = null
                    launchApkInstaller(apkUri)
                }
            }

            LaunchedEffect(Unit) {
                viewModel.events.collectLatest { event ->
                    when (event) {
                        is UiEvent.ShowMessage -> {
                            snackbarHostState.showSnackbar(event.message)
                        }
                        is UiEvent.CopyTextToClipboard -> {
                            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("HanDoc", event.text))
                        }
                        is UiEvent.RequestPickImageForInsert -> {
                            pickPhotoLauncher.launch("image/*")
                        }
                        is UiEvent.RequestSaveEncryptedUri -> {
                            saveEncryptedLauncher.launch(event.suggestedName)
                        }
                        is UiEvent.RequestSaveAsHwpx -> {
                            pendingSaveFormat = DocumentFormat.HWPX
                            saveDocumentLauncher.launch(event.suggestedName)
                        }
                        is UiEvent.InstallApk -> {
                            if (!BuildConfig.ENABLE_SELF_UPDATE) return@collectLatest
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
                                pendingInstallApkUri = event.apkUri
                                snackbarHostState.showSnackbar("업데이트 설치를 위해 '이 출처 허용'을 켜 주세요.")
                                val permIntent = Intent(
                                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:$packageName")
                                )
                                unknownSourcesLauncher.launch(permIntent)
                            } else {
                                launchApkInstaller(event.apkUri)
                            }
                        }
                        is UiEvent.OpenExternalUrl -> {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.url)))
                        }
                        is UiEvent.ShareFile -> {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = event.mimeType
                                putExtra(Intent.EXTRA_STREAM, event.uri)
                                putExtra(Intent.EXTRA_SUBJECT, event.title)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(shareIntent, "공유하기"))
                        }
                        is UiEvent.ExecuteWebViewPrint -> {
                            val wv = activeViewerWebView
                            val printManager = getSystemService(Context.PRINT_SERVICE) as? PrintManager
                            if (wv != null && printManager != null) {
                                val adapter = wv.createPrintDocumentAdapter(event.jobName)
                                val mediaSize = if (event.landscape) {
                                    PrintAttributes.MediaSize.ISO_A4.asLandscape()
                                } else {
                                    PrintAttributes.MediaSize.ISO_A4.asPortrait()
                                }
                                val attrs = PrintAttributes.Builder()
                                    .setMediaSize(mediaSize)
                                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                    .build()
                                printManager.print(event.jobName, adapter, attrs)
                            } else {
                                snackbarHostState.showSnackbar("인쇄 화면을 열 수 없습니다.")
                            }
                        }
                    }
                }
            }

            HanDocTheme(darkTheme = uiState.darkMode) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { outerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = outerPadding.calculateBottomPadding())
                    ) {
                        if (uiState.openedFile == null) {
                            HomeScreen(
                                recentDocuments = recentDocs,
                                autoDraftInfo = uiState.autoDraftInfo,
                                availableUpdate = uiState.availableUpdate,
                                isCheckingUpdate = uiState.isCheckingUpdate,
                                updateDownloadProgress = uiState.updateDownloadProgress,
                                showUpdateDialog = uiState.showUpdateDialog,
                                darkMode = uiState.darkMode,
                                onToggleDarkMode = viewModel::toggleDarkMode,
                                onCheckUpdateClick = viewModel::openUpdateDialog,
                                onDismissUpdateDialog = viewModel::dismissUpdateDialog,
                                onStartUpdateDownload = viewModel::startUpdateDownload,
                                onOpenUpdateWebsite = viewModel::openUpdateWebsite,
                                onSkipUpdate = viewModel::skipAvailableUpdate,
                                onPickFile = { openDocumentLauncher.launch(arrayOf("*/*")) },
                                onPickPdfConvert = { openDocumentLauncher.launch(arrayOf("application/pdf")) },
                                onCreateFromTemplate = viewModel::createNewFromTemplate,
                                onOpenSample = viewModel::openSampleDocument,
                                onRecoverDraft = viewModel::recoverAutoDraft,
                                onDiscardDraft = viewModel::discardAutoDraft,
                                onOpenRecent = { entity ->
                                    viewModel.openUri(Uri.parse(entity.uriString))
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRemoveRecent = viewModel::removeRecent
                            )
                        } else {
                            ViewerScreen(
                                uiState = uiState,
                                commands = viewModel.commands,
                                currentRawBytesProvider = viewModel::currentRawBytes,
                                onRegisterWebView = { activeViewerWebView = it },
                                onEngineReady = viewModel::onWebViewEngineReady,
                                onDocumentLoaded = viewModel::onDocumentLoaded,
                                onDocumentStateChanged = viewModel::onDocumentStateChanged,
                                onCurrentPageChanged = viewModel::onCurrentPageChanged,
                                onEditTargetSelected = viewModel::onEditTargetSelected,
                                onQuickTextAction = viewModel::onQuickTextAction,
                                onDoubleTapZoomToggle = viewModel::onDoubleTapZoomToggle,
                                onSearchUpdated = viewModel::onSearchUpdated,
                                onExportReady = viewModel::onExportReady,
                                onPagePngReady = viewModel::onPagePngReady,
                                onTextExportReady = viewModel::onTextExportReady,
                                onExportError = viewModel::onExportError,
                                onPrintReady = viewModel::onPrintReady,
                                onPasswordRequired = viewModel::onPasswordRequired,
                                onSubmitPassword = viewModel::submitDocumentPassword,
                                onDismissPassword = viewModel::dismissPasswordDialog,
                                onLoadError = viewModel::onLoadError,
                                onRuntimeMessage = viewModel::onRuntimeMessage,
                                onBack = viewModel::closeDocument,
                                onToggleEditMode = viewModel::toggleEditMode,
                                onChangeZoom = viewModel::changeZoom,
                                onResetZoom = viewModel::resetZoom,
                                onOpenPageJump = viewModel::openPageJumpDialog,
                                onDismissPageJump = viewModel::dismissPageJumpDialog,
                                onGoToPage = viewModel::goToPage,
                                onToggleDarkMode = viewModel::toggleDarkMode,
                                onToggleInvertPages = viewModel::toggleInvertPages,
                                onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
                                onDismissEditSheet = viewModel::dismissEditSheet,
                                onApplyEdit = viewModel::applyEdit,
                                onInsertParagraphBelow = viewModel::insertParagraphBelow,
                                onTableAction = viewModel::performTableAction,
                                onOpenSignature = viewModel::openSignaturePad,
                                onDismissSignature = viewModel::dismissSignaturePad,
                                onConfirmSignaturePng = viewModel::insertSignaturePng,
                                onPickPhoto = viewModel::requestPickPhoto,
                                onDismissQuickCopy = viewModel::dismissQuickCopyDialog,
                                onCopyQuickText = viewModel::copyQuickTargetText,
                                onEditQuickTarget = viewModel::editQuickTargetDirectly,
                                onUndo = viewModel::undo,
                                onRedo = viewModel::redo,
                                onOpenSearch = viewModel::openSearch,
                                onCloseSearch = viewModel::closeSearch,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onReplaceTextChange = viewModel::updateReplaceText,
                                onToggleReplaceMode = viewModel::toggleReplaceMode,
                                onStepSearchHit = viewModel::stepSearchHit,
                                onReplaceAll = viewModel::replaceAllMatches,
                                onOverwriteSave = viewModel::overwriteOriginal,
                                onSaveAsHwpx = {
                                    pendingSaveFormat = DocumentFormat.HWPX
                                    saveDocumentLauncher.launch(viewModel.suggestedSaveFileName(DocumentFormat.HWPX))
                                },
                                onSaveAsHwp = {
                                    pendingSaveFormat = DocumentFormat.HWP
                                    saveDocumentLauncher.launch(viewModel.suggestedSaveFileName(DocumentFormat.HWP))
                                },
                                onOpenEncryptSave = viewModel::openEncryptSaveDialog,
                                onDismissEncryptSave = viewModel::dismissEncryptSaveDialog,
                                onConfirmEncryptSave = viewModel::confirmEncryptSaveSettings,
                                onExportTxt = {
                                    val base = uiState.openedFile?.title?.substringBeforeLast('.') ?: "문서"
                                    exportTextLauncher.launch("$base.txt")
                                },
                                onShare = viewModel::shareCurrentDocument,
                                onSharePagePng = viewModel::shareCurrentPageAsPng,
                                onOpenPrint = viewModel::openPrintDialog,
                                onDismissPrint = viewModel::dismissPrintDialog,
                                onUpdatePrintConfig = viewModel::updatePrintConfig,
                                onConfirmPrint = viewModel::confirmPrint,
                                onSetInfoVisible = viewModel::setDocumentInfoVisible
                            )
                        }
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && viewModel.uiState.value.openedFile != null) {
            // Samsung DeX & Hardware Keyboard Shortcuts
            if (event.isCtrlPressed) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_S -> {
                        if (event.isShiftPressed) viewModel.triggerSaveAsHwpx() else viewModel.triggerQuickSave()
                        return true
                    }
                    KeyEvent.KEYCODE_F -> { viewModel.openSearch(false); return true }
                    KeyEvent.KEYCODE_H -> { viewModel.openSearch(true); return true }
                    KeyEvent.KEYCODE_Z -> {
                        if (event.isShiftPressed) viewModel.redo() else viewModel.undo()
                        return true
                    }
                    KeyEvent.KEYCODE_Y -> { viewModel.redo(); return true }
                    KeyEvent.KEYCODE_P -> { viewModel.openPrintDialog(); return true }
                    KeyEvent.KEYCODE_E -> { viewModel.toggleEditMode(); return true }
                    KeyEvent.KEYCODE_0 -> { viewModel.resetZoom(); return true }
                    KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_PLUS -> { viewModel.changeZoom(20); return true }
                    KeyEvent.KEYCODE_MINUS -> { viewModel.changeZoom(-20); return true }
                }
            } else if (!viewModel.uiState.value.editMode) {
                when (event.keyCode) {
                    KeyEvent.KEYCODE_PAGE_DOWN -> { viewModel.stepPage(1); return true }
                    KeyEvent.KEYCODE_PAGE_UP -> { viewModel.stepPage(-1); return true }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun launchApkInstaller(apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data
            if (uri != null) {
                viewModel.openUri(uri)
            }
        }
    }
}
