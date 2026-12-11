package com.handoc.app.data

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.handoc.app.engine.DocumentParseException
import com.handoc.app.engine.HwpxBlankCreator
import com.handoc.app.engine.HwpxTemplates
import com.handoc.app.model.DocumentFormat
import com.handoc.app.model.DocumentTemplate
import com.handoc.app.model.DraftInfo
import com.handoc.app.model.OpenedFileMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class LoadedImagePayload(
    val base64: String,
    val extension: String,
    val widthPx: Int,
    val heightPx: Int
)

class DocumentRepository(
    private val context: Context,
    private val recentDao: RecentDocumentDao
) {
    fun observeRecentDocuments(): Flow<List<RecentDocumentEntity>> = recentDao.observeAll()

    suspend fun toggleFavorite(entity: RecentDocumentEntity) {
        recentDao.setFavorite(entity.uriString, !entity.isFavorite)
    }

    suspend fun removeRecent(uriString: String) {
        recentDao.deleteByUri(uriString)
    }

    // ============ Auto-Save Draft Storage ============

    private fun draftFile(): File = File(File(context.filesDir, "drafts").apply { mkdirs() }, "autosave_draft.hwpx")
    private fun draftMetaFile(): File = File(File(context.filesDir, "drafts").apply { mkdirs() }, "autosave_meta.json")

    suspend fun saveAutoDraft(
        title: String,
        sourceUriString: String?,
        format: DocumentFormat,
        hwpxBytes: ByteArray
    ): DraftInfo = withContext(Dispatchers.IO) {
        val f = draftFile()
        f.writeBytes(hwpxBytes)
        val now = System.currentTimeMillis()
        val metaJson = JSONObject().apply {
            put("title", title)
            put("sourceUriString", sourceUriString ?: "")
            put("format", format.name)
            put("savedAt", now)
            put("fileSizeBytes", hwpxBytes.size.toLong())
        }
        draftMetaFile().writeText(metaJson.toString(), Charsets.UTF_8)
        DraftInfo(
            title = title,
            sourceUriString = sourceUriString,
            format = format,
            savedAt = now,
            fileSizeBytes = hwpxBytes.size.toLong()
        )
    }

    suspend fun loadAutoDraftInfo(): DraftInfo? = withContext(Dispatchers.IO) {
        val f = draftFile()
        val mf = draftMetaFile()
        if (!f.exists() || !mf.exists() || f.length() == 0L) return@withContext null
        runCatching {
            val obj = JSONObject(mf.readText(Charsets.UTF_8))
            DraftInfo(
                title = obj.optString("title", "임시저장문서.hwpx"),
                sourceUriString = obj.optString("sourceUriString", "").ifBlank { null },
                format = runCatching { DocumentFormat.valueOf(obj.optString("format", "HWPX")) }.getOrDefault(DocumentFormat.HWPX),
                savedAt = obj.optLong("savedAt", f.lastModified()),
                fileSizeBytes = f.length()
            )
        }.getOrNull()
    }

    suspend fun openAutoDraftRaw(): OpenedFileMeta = withContext(Dispatchers.IO) {
        val info = loadAutoDraftInfo()
            ?: throw DocumentParseException("복구할 임시 저장 초안이 없습니다.")
        val bytes = draftFile().readBytes()
        OpenedFileMeta(
            loadId = System.currentTimeMillis(),
            title = info.title,
            format = DocumentFormat.HWPX,
            formatBadge = "초안 복구",
            sourceUriString = info.sourceUriString,
            fileSizeBytes = bytes.size.toLong(),
            rawBytes = bytes,
            isPdfSource = false
        )
    }

    suspend fun clearAutoDraft() = withContext(Dispatchers.IO) {
        runCatching { draftFile().delete() }
        runCatching { draftMetaFile().delete() }
    }

    // ============ Document Loading ============

    suspend fun openRawFromUri(uri: Uri): OpenedFileMeta = withContext(Dispatchers.IO) {
        runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        val displayName = resolveDisplayName(uri)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw DocumentParseException("파일을 열 수 없습니다. 파일 접근 권한을 확인해 주세요.")
        if (bytes.isEmpty()) {
            throw DocumentParseException("비어 있는 파일입니다.")
        }

        val detected = detectFormatAndBadge(bytes, displayName)
        if (!detected.isPdf) {
            recordRecent(
                uriString = uri.toString(),
                displayName = displayName,
                formatBadge = detected.badge,
                fileSizeBytes = bytes.size.toLong()
            )
        }
        OpenedFileMeta(
            loadId = System.currentTimeMillis(),
            title = if (detected.isPdf) "${displayName.substringBeforeLast('.')}_변환.hwpx" else displayName,
            format = detected.format,
            formatBadge = detected.badge,
            sourceUriString = if (detected.isPdf) null else uri.toString(),
            fileSizeBytes = bytes.size.toLong(),
            rawBytes = bytes,
            isPdfSource = detected.isPdf
        )
    }

    suspend fun openBuiltInSampleRaw(): OpenedFileMeta = withContext(Dispatchers.IO) {
        val sampleDir = File(context.filesDir, "samples").apply { mkdirs() }
        val sampleFile = File(sampleDir, "HanDoc_샘플안내문.hwpx")
        if (!sampleFile.exists()) {
            sampleFile.writeBytes(HwpxBlankCreator.createSampleHwpxBytes())
        }
        val bytes = sampleFile.readBytes()
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            sampleFile
        )
        recordRecent(
            uriString = uri.toString(),
            displayName = sampleFile.name,
            formatBadge = "HWPX",
            fileSizeBytes = bytes.size.toLong()
        )
        OpenedFileMeta(
            loadId = System.currentTimeMillis(),
            title = sampleFile.name,
            format = DocumentFormat.HWPX,
            formatBadge = "HWPX",
            sourceUriString = uri.toString(),
            fileSizeBytes = bytes.size.toLong(),
            rawBytes = bytes
        )
    }

    suspend fun createNewFromTemplate(template: DocumentTemplate): OpenedFileMeta = withContext(Dispatchers.IO) {
        val bytes = HwpxTemplates.createTemplateBytes(template)
        OpenedFileMeta(
            loadId = System.currentTimeMillis(),
            title = template.defaultFileName,
            format = DocumentFormat.HWPX,
            formatBadge = "HWPX",
            sourceUriString = null,
            fileSizeBytes = bytes.size.toLong(),
            rawBytes = bytes
        )
    }

    suspend fun readImageFromUri(uri: Uri): LoadedImagePayload = withContext(Dispatchers.IO) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw DocumentParseException("이미지를 읽을 수 없습니다.")
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        val w = opts.outWidth.takeIf { it > 0 } ?: 600
        val h = opts.outHeight.takeIf { it > 0 } ?: 400
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
        val ext = when {
            mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "png"
        }
        LoadedImagePayload(
            base64 = Base64.encodeToString(bytes, Base64.NO_WRAP),
            extension = ext,
            widthPx = w,
            heightPx = h
        )
    }

    suspend fun writeExportedBytesToUri(
        outputBytes: ByteArray,
        targetUri: Uri,
        targetFormat: DocumentFormat,
        backupSourceBytes: ByteArray? = null,
        backupTitle: String? = null
    ): String = withContext(Dispatchers.IO) {
        if (backupSourceBytes != null && backupSourceBytes.isNotEmpty() && !backupTitle.isNullOrBlank()) {
            runCatching {
                val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
                val safeName = backupTitle.replace(Regex("[^a-zA-Z0-9가-힣._-]"), "_")
                File(backupDir, "${System.currentTimeMillis()}_$safeName").writeBytes(backupSourceBytes)
                backupDir.listFiles()
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(5)
                    ?.forEach { it.delete() }
            }
        }

        val outStream = context.contentResolver.openOutputStream(targetUri, "wt")
            ?: context.contentResolver.openOutputStream(targetUri)
            ?: throw DocumentParseException("선택한 위치에 저장할 권한이 없습니다. '다른 이름으로 저장'을 사용해 주세요.")

        outStream.use {
            it.write(outputBytes)
            it.flush()
        }

        val name = resolveDisplayName(targetUri)
        recordRecent(
            uriString = targetUri.toString(),
            displayName = name,
            formatBadge = targetFormat.badge,
            fileSizeBytes = outputBytes.size.toLong()
        )
        name
    }

    suspend fun writePlainTextToUri(text: String, targetUri: Uri) = withContext(Dispatchers.IO) {
        val outStream = context.contentResolver.openOutputStream(targetUri, "wt")
            ?: throw DocumentParseException("텍스트 파일을 저장할 수 없습니다.")
        outStream.use {
            it.write(text.toByteArray(Charsets.UTF_8))
            it.flush()
        }
    }

    suspend fun prepareShareFileFromBytes(
        bytes: ByteArray,
        title: String,
        targetFormat: DocumentFormat
    ): Pair<Uri, String> = withContext(Dispatchers.IO) {
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val baseName = title.substringBeforeLast('.').ifBlank { "HanDoc_문서" }
        val safeBase = baseName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val outFile = File(sharedDir, "$safeBase.${targetFormat.extension}")
        outFile.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        uri to targetFormat.mimeType
    }

    suspend fun prepareSharePngFromBytes(
        pngBytes: ByteArray,
        title: String,
        pageNumber: Int
    ): Pair<Uri, String> = withContext(Dispatchers.IO) {
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val baseName = title.substringBeforeLast('.').ifBlank { "HanDoc_문서" }
        val safeBase = baseName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val outFile = File(sharedDir, "${safeBase}_${pageNumber}쪽.png")
        outFile.writeBytes(pngBytes)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        uri to "image/png"
    }

    private data class DetectedFile(val format: DocumentFormat, val badge: String, val isPdf: Boolean = false)

    private fun detectFormatAndBadge(bytes: ByteArray, fileName: String): DetectedFile {
        if (bytes.size >= 5 &&
            bytes[0] == 0x25.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x44.toByte() &&
            bytes[3] == 0x46.toByte()
        ) {
            return DetectedFile(DocumentFormat.HWPX, "PDF→HWPX", isPdf = true)
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
        ) {
            return DetectedFile(DocumentFormat.HWPX, "HWPX")
        }
        if (bytes.size >= 4 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()
        ) {
            return DetectedFile(DocumentFormat.HWP, "HWP")
        }
        if (bytes.size >= 17) {
            val head = String(bytes.copyOfRange(0, 17), Charsets.US_ASCII)
            if (head.startsWith("HWP Document File")) {
                return DetectedFile(DocumentFormat.HWP, "HWP3")
            }
        }
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "hwpx" -> DetectedFile(DocumentFormat.HWPX, "HWPX")
            "hwp" -> DetectedFile(DocumentFormat.HWP, "HWP")
            "hml" -> DetectedFile(DocumentFormat.HWPX, "HML")
            "pdf" -> DetectedFile(DocumentFormat.HWPX, "PDF→HWPX", isPdf = true)
            else -> throw DocumentParseException("지원하지 않는 파일 형식입니다. (.hwp, .hwpx, .hml, .pdf 파일을 열어 주세요)")
        }
    }

    private suspend fun recordRecent(
        uriString: String,
        displayName: String,
        formatBadge: String,
        fileSizeBytes: Long
    ) {
        val existing = recentDao.findByUri(uriString)
        recentDao.upsert(
            RecentDocumentEntity(
                uriString = uriString,
                displayName = displayName,
                formatBadge = formatBadge,
                lastOpenedAt = System.currentTimeMillis(),
                isFavorite = existing?.isFavorite ?: false,
                fileSizeBytes = fileSizeBytes
            )
        )
    }

    fun resolveDisplayName(uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                val name = cursor.getString(idx)
                                if (!name.isNullOrBlank()) return name
                            }
                        }
                    }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: "문서.hwpx"
    }
}
