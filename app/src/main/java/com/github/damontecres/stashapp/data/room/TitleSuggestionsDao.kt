package com.github.damontecres.stashapp.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Retrieve and store [TitleSuggestion]s
 */
@Dao
interface TitleSuggestionsDao {
    @Query("SELECT COUNT(*) FROM title_suggestions WHERE serverUrl = :serverUrl AND readAt IS NULL")
    fun observeUnreadCount(serverUrl: String): Flow<Int>

    @Query("SELECT * FROM title_suggestions WHERE serverUrl = :serverUrl ORDER BY createdAt DESC")
    fun observeAll(serverUrl: String): Flow<List<TitleSuggestion>>

    @Query("SELECT * FROM title_suggestions WHERE serverUrl = :serverUrl ORDER BY createdAt DESC")
    fun getAll(serverUrl: String): List<TitleSuggestion>

    @Query("SELECT * FROM title_suggestions WHERE serverUrl = :serverUrl AND id = :id")
    fun get(
        serverUrl: String,
        id: String,
    ): TitleSuggestion?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(item: TitleSuggestion)

    @Query("UPDATE title_suggestions SET readAt = :readAt WHERE serverUrl = :serverUrl AND id = :id")
    fun markRead(
        serverUrl: String,
        id: String,
        readAt: Long = System.currentTimeMillis(),
    )

    @Query("UPDATE title_suggestions SET readAt = :readAt WHERE serverUrl = :serverUrl AND readAt IS NULL")
    fun markAllRead(
        serverUrl: String,
        readAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM title_suggestions WHERE serverUrl = :serverUrl AND id = :id")
    fun delete(
        serverUrl: String,
        id: String,
    )

    @Query("DELETE FROM title_suggestions")
    fun deleteAll()
}
