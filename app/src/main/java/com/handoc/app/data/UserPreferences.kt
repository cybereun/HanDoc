package com.handoc.app.data

import android.content.Context
import com.handoc.app.model.ViewMode

class UserPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("handoc_prefs", Context.MODE_PRIVATE)

    var viewMode: ViewMode
        get() = runCatching {
            ViewMode.valueOf(prefs.getString(KEY_VIEW_MODE, ViewMode.MOBILE_REFLOW.name)!!)
        }.getOrDefault(ViewMode.MOBILE_REFLOW)
        set(value) {
            prefs.edit().putString(KEY_VIEW_MODE, value.name).apply()
        }

    var zoomPercent: Int
        get() = prefs.getInt(KEY_ZOOM, 100).coerceIn(60, 260)
        set(value) {
            prefs.edit().putInt(KEY_ZOOM, value.coerceIn(60, 260)).apply()
        }

    var darkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()
        }

    var invertPages: Boolean
        get() = prefs.getBoolean(KEY_INVERT_PAGES, false)
        set(value) {
            prefs.edit().putBoolean(KEY_INVERT_PAGES, value).apply()
        }

    var keepScreenOn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        set(value) {
            prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, value).apply()
        }

    var skippedUpdateVersion: String
        get() = prefs.getString(KEY_SKIPPED_UPDATE, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_SKIPPED_UPDATE, value).apply()
        }

    companion object {
        private const val KEY_VIEW_MODE = "view_mode"
        private const val KEY_ZOOM = "zoom_percent"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_INVERT_PAGES = "invert_pages"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_SKIPPED_UPDATE = "skipped_update_version"
    }
}
