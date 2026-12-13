package com.handoc.app

import android.app.Application
import com.handoc.app.data.AppDatabase
import com.handoc.app.data.AppUpdateChecker
import com.handoc.app.data.DocumentRepository
import com.handoc.app.data.UserPreferences

class HanDocApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferences: UserPreferences by lazy { UserPreferences(this) }
    val updateChecker: AppUpdateChecker by lazy { AppUpdateChecker(this) }
    val repository: DocumentRepository by lazy {
        DocumentRepository(
            context = this,
            recentDao = database.recentDocumentDao()
        )
    }
}
