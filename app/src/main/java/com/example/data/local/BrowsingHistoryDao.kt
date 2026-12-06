package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BrowsingHistoryDao {
  @Query("SELECT * FROM browsing_history ORDER BY visitedAt DESC LIMIT :limit")
  fun observeRecent(limit: Int = 60): Flow<List<BrowsingHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: BrowsingHistoryEntity)

  @Query("DELETE FROM browsing_history WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM browsing_history")
  suspend fun clearAll()
}
