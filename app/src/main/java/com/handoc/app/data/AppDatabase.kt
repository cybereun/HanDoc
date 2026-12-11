package com.handoc.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Lightweight SQLite database for recent documents and favorites.
 */
class AppDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val daoInstance: RecentDocumentDao by lazy { SqliteRecentDocumentDao(this) }

    fun recentDocumentDao(): RecentDocumentDao = daoInstance

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_RECENT (
                uri_string TEXT PRIMARY KEY NOT NULL,
                display_name TEXT NOT NULL,
                format_badge TEXT NOT NULL,
                last_opened_at INTEGER NOT NULL,
                is_favorite INTEGER NOT NULL DEFAULT 0,
                file_size_bytes INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Initial version 1
    }

    companion object {
        private const val DB_NAME = "handoc.db"
        private const val DB_VERSION = 1
        internal const val TABLE_RECENT = "recent_documents"

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: AppDatabase(context).also { instance = it }
            }
        }
    }
}

private class SqliteRecentDocumentDao(
    private val dbHelper: AppDatabase
) : RecentDocumentDao {

    private val stateFlow = MutableStateFlow<List<RecentDocumentEntity>>(queryAllSync())

    override fun observeAll(): Flow<List<RecentDocumentEntity>> = stateFlow.asStateFlow()

    override suspend fun findByUri(uriString: String): RecentDocumentEntity? = withContext(Dispatchers.IO) {
        dbHelper.readableDatabase.query(
            AppDatabase.TABLE_RECENT,
            null,
            "uri_string = ?",
            arrayOf(uriString),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) readEntity(cursor) else null
        }
    }

    override suspend fun upsert(entity: RecentDocumentEntity) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("uri_string", entity.uriString)
            put("display_name", entity.displayName)
            put("format_badge", entity.formatBadge)
            put("last_opened_at", entity.lastOpenedAt)
            put("is_favorite", if (entity.isFavorite) 1 else 0)
            put("file_size_bytes", entity.fileSizeBytes)
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            AppDatabase.TABLE_RECENT,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        refresh()
    }

    override suspend fun setFavorite(uriString: String, favorite: Boolean) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("is_favorite", if (favorite) 1 else 0)
        }
        dbHelper.writableDatabase.update(
            AppDatabase.TABLE_RECENT,
            values,
            "uri_string = ?",
            arrayOf(uriString)
        )
        refresh()
    }

    override suspend fun deleteByUri(uriString: String) = withContext(Dispatchers.IO) {
        dbHelper.writableDatabase.delete(
            AppDatabase.TABLE_RECENT,
            "uri_string = ?",
            arrayOf(uriString)
        )
        refresh()
    }

    private fun refresh() {
        stateFlow.value = queryAllSync()
    }

    private fun queryAllSync(): List<RecentDocumentEntity> {
        val list = mutableListOf<RecentDocumentEntity>()
        runCatching {
            dbHelper.readableDatabase.query(
                AppDatabase.TABLE_RECENT,
                null,
                null,
                null,
                null,
                null,
                "is_favorite DESC, last_opened_at DESC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    list.add(readEntity(cursor))
                }
            }
        }
        return list
    }

    private fun readEntity(cursor: android.database.Cursor): RecentDocumentEntity {
        return RecentDocumentEntity(
            uriString = cursor.getString(cursor.getColumnIndexOrThrow("uri_string")),
            displayName = cursor.getString(cursor.getColumnIndexOrThrow("display_name")),
            formatBadge = cursor.getString(cursor.getColumnIndexOrThrow("format_badge")),
            lastOpenedAt = cursor.getLong(cursor.getColumnIndexOrThrow("last_opened_at")),
            isFavorite = cursor.getInt(cursor.getColumnIndexOrThrow("is_favorite")) == 1,
            fileSizeBytes = cursor.getLong(cursor.getColumnIndexOrThrow("file_size_bytes"))
        )
    }
}
