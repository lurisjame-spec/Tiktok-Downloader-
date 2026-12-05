package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_history")
data class DownloadRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val videoId: String,
  val sourceUrl: String,
  val title: String,
  val authorName: String,
  val authorHandle: String,
  val coverUrl: String?,
  val format: String,
  val isWatermarkFree: Boolean,
  val fileSizeBytes: Long,
  val durationSeconds: Int,
  val mediaUri: String,
  val fileName: String,
  val createdAt: Long = System.currentTimeMillis(),
)
