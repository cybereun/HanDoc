package com.handoc.app.data

data class RecentDocumentEntity(
    val uriString: String,
    val displayName: String,
    val formatBadge: String,
    val lastOpenedAt: Long,
    val isFavorite: Boolean = false,
    val fileSizeBytes: Long = 0L
)
