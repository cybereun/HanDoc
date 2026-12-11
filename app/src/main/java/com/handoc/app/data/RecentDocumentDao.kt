package com.handoc.app.data

import kotlinx.coroutines.flow.Flow

interface RecentDocumentDao {
    fun observeAll(): Flow<List<RecentDocumentEntity>>
    suspend fun findByUri(uriString: String): RecentDocumentEntity?
    suspend fun upsert(entity: RecentDocumentEntity)
    suspend fun setFavorite(uriString: String, favorite: Boolean)
    suspend fun deleteByUri(uriString: String)
}
