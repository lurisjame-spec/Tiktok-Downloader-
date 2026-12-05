package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.DownloadFormat
import com.example.data.model.QueueTaskStatus

@Entity(
  tableName = "download_queue",
  indices = [
    Index(value = ["canonicalKey"], unique = true),
    Index(value = ["status"]),
    Index(value = ["createdAt"]),
  ],
)
data class DownloadTaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val canonicalKey: String,
  val sourceUrl: String,
  val title: String = "Pending TikTok Link",
  val authorHandle: String = "",
  val coverUrl: String? = null,
  val format: String = DownloadFormat.MP4_HD.name,
  val preferWatermarkFree: Boolean = true,
  val status: String = QueueTaskStatus.QUEUED.name,
  val downloadedBytes: Long = 0L,
  val totalBytes: Long = 0L,
  val speedBytesPerSec: Long = 0L,
  val progress: Float = 0f,
  val threadsUsed: Int = 1,
  val retryCount: Int = 0,
  val maxRetries: Int = 3,
  val errorMessage: String? = null,
  val mediaUri: String? = null,
  val fileName: String? = null,
  val tempFilePath: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  val statusEnum: QueueTaskStatus
    get() = QueueTaskStatus.entries.firstOrNull { it.name == status } ?: QueueTaskStatus.QUEUED

  val formatEnum: DownloadFormat
    get() = DownloadFormat.entries.firstOrNull { it.name == format } ?: DownloadFormat.MP4_HD
}
