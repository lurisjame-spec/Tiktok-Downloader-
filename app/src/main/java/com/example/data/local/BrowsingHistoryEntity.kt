package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "browsing_history",
  indices = [Index(value = ["url"], unique = true), Index(value = ["visitedAt"])],
)
data class BrowsingHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val url: String,
  val title: String,
  val domain: String,
  val visitedAt: Long = System.currentTimeMillis(),
)
