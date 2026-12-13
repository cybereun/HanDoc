package com.handoc.app

import com.handoc.app.data.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateCheckerTest {

    @Test
    fun compareVersionsHandlesSemverCorrectly() {
        assertTrue(AppUpdateChecker.compareVersions("2.1.0", "2.0.0") > 0)
        assertTrue(AppUpdateChecker.compareVersions("v2.10.0", "2.2.0") > 0)
        assertTrue(AppUpdateChecker.compareVersions("3.0.0", "2.9.9") > 0)
        assertEquals(0, AppUpdateChecker.compareVersions("v2.1.0", "2.1.0"))
        assertTrue(AppUpdateChecker.compareVersions("2.0.0", "2.1.0") < 0)
    }

    @Test
    fun parseReleaseJsonExtractsApkAssetAndUpdateFlag() {
        val sampleJson = """
            {
              "tag_name": "v2.2.0",
              "html_url": "https://github.com/cybereun/HanDoc/releases/tag/v2.2.0",
              "body": "버그 수정 및 성능 개선",
              "assets": [
                {
                  "name": "HanDoc-v2.2.0-release.apk",
                  "size": 14200000,
                  "browser_download_url": "https://github.com/cybereun/HanDoc/releases/download/v2.2.0/HanDoc-v2.2.0-release.apk"
                }
              ]
            }
        """.trimIndent()

        val newer = AppUpdateChecker.parseReleaseJson(sampleJson, "2.1.0")
        assertTrue(newer.isUpdateAvailable)
        assertEquals("2.2.0", newer.latestVersion)
        assertEquals("HanDoc-v2.2.0-release.apk", newer.apkFileName)
        assertEquals(14200000L, newer.apkSizeBytes)
        assertTrue(newer.apkDownloadUrl!!.endsWith(".apk"))

        val same = AppUpdateChecker.parseReleaseJson(sampleJson, "2.2.0")
        assertFalse(same.isUpdateAvailable)
    }
}
