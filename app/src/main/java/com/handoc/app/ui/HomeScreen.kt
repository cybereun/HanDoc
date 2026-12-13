package com.handoc.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.handoc.app.BuildConfig
import com.handoc.app.R
import com.handoc.app.data.AppUpdateInfo
import com.handoc.app.data.RecentDocumentEntity
import com.handoc.app.model.DocumentTemplate
import com.handoc.app.model.DraftInfo
import com.handoc.app.ui.theme.BadgeHwpColor
import com.handoc.app.ui.theme.BadgeHwpxColor
import com.handoc.app.ui.theme.BrandBlue
import com.handoc.app.ui.theme.BrandSky
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HomeFilter(val label: String) {
    ALL("전체"),
    FAVORITES("즐겨찾기"),
    HWP("HWP"),
    HWPX("HWPX")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    recentDocuments: List<RecentDocumentEntity>,
    autoDraftInfo: DraftInfo?,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    updateDownloadProgress: Int?,
    showUpdateDialog: Boolean,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onCheckUpdateClick: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onStartUpdateDownload: () -> Unit,
    onOpenUpdateWebsite: (String) -> Unit,
    onSkipUpdate: () -> Unit,
    onPickFile: () -> Unit,
    onPickPdfConvert: () -> Unit,
    onCreateFromTemplate: (DocumentTemplate) -> Unit,
    onOpenSample: () -> Unit,
    onRecoverDraft: () -> Unit,
    onDiscardDraft: () -> Unit,
    onOpenRecent: (RecentDocumentEntity) -> Unit,
    onToggleFavorite: (RecentDocumentEntity) -> Unit,
    onRemoveRecent: (String) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(HomeFilter.ALL) }
    var filterQuery by remember { mutableStateOf("") }
    var showTemplateDialog by remember { mutableStateOf(false) }

    val filtered = remember(recentDocuments, selectedFilter, filterQuery) {
        recentDocuments.filter { item ->
            val matchFilter = when (selectedFilter) {
                HomeFilter.ALL -> true
                HomeFilter.FAVORITES -> item.isFavorite
                HomeFilter.HWP -> item.formatBadge.startsWith("HWP", ignoreCase = true) && !item.formatBadge.equals("HWPX", ignoreCase = true)
                HomeFilter.HWPX -> item.formatBadge.equals("HWPX", ignoreCase = true)
            }
            val matchQuery = filterQuery.isBlank() ||
                item.displayName.contains(filterQuery, ignoreCase = true)
            matchFilter && matchQuery
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(BrandBlue, BrandSky)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "HanDoc 아이콘",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "HanDoc",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "한글 문서 뷰어 · 편집 · 서명 · 출력",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (BuildConfig.ENABLE_SELF_UPDATE) {
                        IconButton(
                            onClick = onCheckUpdateClick,
                            enabled = !isCheckingUpdate
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "업데이트 확인",
                                tint = if (availableUpdate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(
                            imageVector = if (darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "다크 모드 전환"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // New App Update Banner (when a newer GitHub Release is available)
            if (BuildConfig.ENABLE_SELF_UPDATE && availableUpdate != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onCheckUpdateClick),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFDBEAFE))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = BrandBlue
                                )
                                Column {
                                    Text(
                                        text = "새 버전 업데이트 (v${availableUpdate.latestVersion})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F294D)
                                    )
                                    Text(
                                        text = "현재 v${availableUpdate.currentVersion} → 탭하여 바로 업데이트",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF1E3A8A)
                                    )
                                }
                            }
                            Button(
                                onClick = onCheckUpdateClick,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("업데이트", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // Auto-Save Draft Recovery Banner (if unexpected exit occurred mid-edit)
            if (autoDraftInfo != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "임시 저장된 초안이 있습니다",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                text = "${autoDraftInfo.title} · ${formatDate(autoDraftInfo.savedAt)} 자동 백업됨",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF78350F)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = onRecoverDraft) {
                                    Text("이어서 편집")
                                }
                                OutlinedButton(onClick = onDiscardDraft) {
                                    Text("삭제")
                                }
                            }
                        }
                    }
                }
            }

            // Primary Action Card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "한글 원본 그대로 열고, 수정·서명·출력하세요",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "HWP · HWPX · HWP3 · 암호 문서 열기는 물론, PDF를 편집 가능한 한글 문서로 변환할 수 있습니다.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        val actionButtonPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onPickFile,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(46.dp),
                                contentPadding = actionButtonPadding
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "파일 열기",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledTonalButton(
                                onClick = { showTemplateDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                contentPadding = actionButtonPadding
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "새 문서",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPickPdfConvert,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(46.dp),
                                contentPadding = actionButtonPadding
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "PDF→한글 변환",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenSample,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                contentPadding = actionButtonPadding
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "샘플 체험",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Offline privacy badge
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "100% 오프라인 기기 내 처리 · 외부 서버 전송 없음",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Recent Documents Header + Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "최근 문서 (${recentDocuments.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (recentDocuments.isNotEmpty()) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("파일 이름으로 검색...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    label = { Text(filter.label) }
                                )
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                modifier = Modifier.size(40.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = if (recentDocuments.isEmpty()) "아직 열어본 문서가 없습니다." else "조건에 맞는 문서가 없습니다.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (recentDocuments.isEmpty()) {
                                Text(
                                    text = "위의 [파일 열기], [새 문서], [PDF → 한글 변환]으로 시작해 보세요.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.uriString }) { doc ->
                    RecentDocumentCard(
                        entity = doc,
                        onClick = { onOpenRecent(doc) },
                        onToggleFavorite = { onToggleFavorite(doc) },
                        onRemove = { onRemoveRecent(doc.uriString) }
                    )
                }
            }

            item {
                Text(
                    text = "HanDoc v${BuildConfig.VERSION_NAME} · Developed by Lebi_Cybereun",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 20.dp)
                )
            }
        }
    }

    if (BuildConfig.ENABLE_SELF_UPDATE && showUpdateDialog && availableUpdate != null) {
        AppUpdateDialog(
            info = availableUpdate,
            downloadProgress = updateDownloadProgress,
            onDismiss = onDismissUpdateDialog,
            onDownloadInstall = onStartUpdateDownload,
            onOpenWebsite = { onOpenUpdateWebsite(availableUpdate.releasePageUrl) },
            onSkip = onSkipUpdate
        )
    }

    if (showTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showTemplateDialog = false },
            title = { Text("새 한글 문서 만들기", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DocumentTemplate.entries.forEach { tpl ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showTemplateDialog = false
                                    onCreateFromTemplate(tpl)
                                },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = tpl.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tpl.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplateDialog = false }) {
                    Text("닫기")
                }
            }
        )
    }
}

@Composable
private fun RecentDocumentCard(
    entity: RecentDocumentEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit
) {
    val badgeColor = if (entity.formatBadge.equals("HWPX", ignoreCase = true)) {
        BadgeHwpxColor
    } else {
        BadgeHwpColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(badgeColor)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entity.formatBadge,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${formatDate(entity.lastOpenedAt)} · ${formatSize(entity.fileSizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (entity.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = "즐겨찾기",
                    tint = if (entity.isFavorite) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "목록에서 제거",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.KOREA)
    return sdf.format(Date(timestamp))
}

private fun formatSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "${bytes} B"
        bytes < 1024 * 1024 -> "${"%.1f".format(bytes / 1024f)} KB"
        else -> "${"%.2f".format(bytes / (1024f * 1024f))} MB"
    }
}

@Composable
private fun AppUpdateDialog(
    info: AppUpdateInfo,
    downloadProgress: Int?,
    onDismiss: () -> Unit,
    onDownloadInstall: () -> Unit,
    onOpenWebsite: () -> Unit,
    onSkip: () -> Unit
) {
    val isDownloading = downloadProgress != null
    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = {
            Text(
                text = "새 버전 업데이트 (v${info.latestVersion})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = buildString {
                        append("현재 v${info.currentVersion} → 최신 v${info.latestVersion}")
                        if (info.apkSizeBytes > 0) {
                            append(" (${formatSize(info.apkSizeBytes)})")
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (info.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = info.releaseNotes.take(600),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                if (isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "새 APK 다운로드 중... ${downloadProgress}%",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        LinearProgressIndicator(
                            progress = { (downloadProgress ?: 0) / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDownloadInstall,
                enabled = !isDownloading
            ) {
                Text(if (isDownloading) "다운로드 중..." else "지금 업데이트")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = onOpenWebsite,
                    enabled = !isDownloading
                ) {
                    Text("웹사이트")
                }
                TextButton(
                    onClick = onSkip,
                    enabled = !isDownloading
                ) {
                    Text("나중에")
                }
            }
        }
    )
}
