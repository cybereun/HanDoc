package com.handoc.app.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.handoc.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkFileName: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String
) {
    val isUpdateAvailable: Boolean
        get() = AppUpdateChecker.compareVersions(latestVersion, currentVersion) > 0
}

/**
 * Checks GitHub Releases (`cybereun/HanDoc`) for newer versions and downloads the signed APK
 * directly to app cache for seamless in-place Android package updates.
 * Note: Document files are never sent over the network; only version metadata & APK updates use HTTP.
 */
class AppUpdateChecker(private val context: Context) {

    suspend fun checkLatestRelease(): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 6000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HanDoc-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("업데이트 서버 응답 오류 (HTTP $code)")
                }
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                parseReleaseJson(body, BuildConfig.VERSION_NAME)
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun downloadApk(
        downloadUrl: String,
        fileName: String,
        onProgress: (Int) -> Unit
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Remove older cached update APKs
            updatesDir.listFiles()?.forEach { it.delete() }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "HanDoc-update.apk" }
            val targetFile = File(updatesDir, safeName)

            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10000
                readTimeout = 20000
                setRequestProperty("User-Agent", "HanDoc-Android/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("APK 다운로드 실패 (HTTP ${conn.responseCode})")
                }
                val total = conn.contentLengthLong
                var downloaded = 0L
                var lastPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (total > 0) {
                                val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(100)
            } finally {
                conn.disconnect()
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
        }
    }

    companion object {
        const val LATEST_RELEASE_API = "https://api.github.com/repos/cybereun/HanDoc/releases/latest"
        const val WEBSITE_URL = "https://cybereun.github.io/HanDoc/"

        fun parseReleaseJson(jsonText: String, currentVersion: String): AppUpdateInfo {
            val root = JSONObject(jsonText)
            val tagName = root.optString("tag_name", "").trim()
            val latestClean = tagName.removePrefix("v").removePrefix("V")
            val releasePage = root.optString("html_url", WEBSITE_URL)
            val rawNotes = root.optString("body", "").trim()

            var apkUrl: String? = null
            var apkName = "HanDoc-$tagName-release.apk"
            var apkSize = 0L

            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                        apkName = name
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }

            return AppUpdateInfo(
                latestVersion = latestClean.ifBlank { currentVersion },
                currentVersion = currentVersion.removePrefix("v").removePrefix("V"),
                releaseNotes = rawNotes,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName,
                apkSizeBytes = apkSize,
                releasePageUrl = releasePage
            )
        }

        /**
         * Semver comparison: returns > 0 if [remote] is newer than [local].
         */
        fun compareVersions(remote: String, local: String): Int {
            val rParts = remote.removePrefix("v").removePrefix("V")
                .substringBefore('-')
                .split('.')
                .map { it.toIntOrNull() ?: 0 }
            val lParts = local.removePrefix("v").removePrefix("V")
                .substringBefore('-')
                .split('.')
                .map { it.toIntOrNull() ?: 0 }
            val maxLen = maxOf(rParts.size, lParts.size)
            for (i in 0 until maxLen) {
                val r = rParts.getOrElse(i) { 0 }
                val l = lParts.getOrElse(i) { 0 }
                if (r != l) return r.compareTo(l)
            }
            return 0
        }
    }
}
