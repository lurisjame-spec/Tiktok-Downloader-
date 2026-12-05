package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadTaskDao {
  @Query("SELECT * FROM download_queue ORDER BY createdAt ASC, id ASC")
  fun observeAll(): Flow<List<DownloadTaskEntity>>

  @Query("SELECT canonicalKey FROM download_queue")
  suspend fun getAllCanonicalKeys(): List<String>

  @Query("SELECT * FROM download_queue WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): DownloadTaskEntity?

  @Query(
    """
    SELECT * FROM download_queue
    WHERE status = 'QUEUED'
    ORDER BY createdAt ASC, id ASC
    LIMIT :limit
    """
  )
  suspend fun getNextQueuedBatch(limit: Int): List<DownloadTaskEntity>

  @Query(
    """
    SELECT * FROM download_queue
    WHERE status IN ('RESOLVING', 'DOWNLOADING', 'SAVING')
    """
  )
  suspend fun getInFlightTasks(): List<DownloadTaskEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnore(tasks: List<DownloadTaskEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertIgnoreSingle(task: DownloadTaskEntity): Long

  @Query(
    """
    UPDATE download_queue
    SET status = :status,
        updatedAt = :updatedAt,
        errorMessage = :errorMessage
    WHERE id = :id
    """
  )
  suspend fun updateStatus(
    id: Long,
    status: String,
    errorMessage: String? = null,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    """
    UPDATE download_queue
    SET title = :title,
        authorHandle = :authorHandle,
        coverUrl = :coverUrl,
        totalBytes = :totalBytes,
        updatedAt = :updatedAt
    WHERE id = :id
    """
  )
  suspend fun updateResolvedMetadata(
    id: Long,
    title: String,
    authorHandle: String,
    coverUrl: String?,
    totalBytes: Long,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    """
    UPDATE download_queue
    SET status = :status,
        downloadedBytes = :downloadedBytes,
        totalBytes = :totalBytes,
        speedBytesPerSec = :speedBytesPerSec,
        progress = :progress,
        threadsUsed = :threadsUsed,
        tempFilePath = :tempFilePath,
        updatedAt = :updatedAt
    WHERE id = :id
    """
  )
  suspend fun updateProgress(
    id: Long,
    status: String,
    downloadedBytes: Long,
    totalBytes: Long,
    speedBytesPerSec: Long,
    progress: Float,
    threadsUsed: Int,
    tempFilePath: String?,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    """
    UPDATE download_queue
    SET status = 'COMPLETED',
        progress = 1.0,
        speedBytesPerSec = 0,
        downloadedBytes = :fileSizeBytes,
        totalBytes = :fileSizeBytes,
        mediaUri = :mediaUri,
        fileName = :fileName,
        tempFilePath = NULL,
        errorMessage = NULL,
        updatedAt = :updatedAt
    WHERE id = :id
    """
  )
  suspend fun markCompleted(
    id: Long,
    mediaUri: String,
    fileName: String,
    fileSizeBytes: Long,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    """
    UPDATE download_queue
    SET status = :status,
        retryCount = :retryCount,
        speedBytesPerSec = 0,
        errorMessage = :errorMessage,
        updatedAt = :updatedAt
    WHERE id = :id
    """
  )
  suspend fun markRetryOrFailed(
    id: Long,
    status: String,
    retryCount: Int,
    errorMessage: String?,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    """
    UPDATE download_queue
    SET status = 'PAUSED',
        speedBytesPerSec = 0,
        updatedAt = :updatedAt
    WHERE status IN ('QUEUED', 'RESOLVING', 'DOWNLOADING', 'SAVING')
    """
  )
  suspend fun pauseAllActiveAndQueued(updatedAt: Long = System.currentTimeMillis())

  @Query(
    """
    UPDATE download_queue
    SET status = 'QUEUED',
        errorMessage = NULL,
        updatedAt = :updatedAt
    WHERE status = 'PAUSED'
    """
  )
  suspend fun resumeAllPaused(updatedAt: Long = System.currentTimeMillis())

  @Query(
    """
    UPDATE download_queue
    SET status = 'QUEUED',
        retryCount = 0,
        errorMessage = NULL,
        updatedAt = :updatedAt
    WHERE status = 'FAILED'
    """
  )
  suspend fun retryAllFailed(updatedAt: Long = System.currentTimeMillis())

  @Query(
    """
    UPDATE download_queue
    SET status = 'QUEUED',
        speedBytesPerSec = 0,
        updatedAt = :updatedAt
    WHERE status IN ('RESOLVING', 'DOWNLOADING', 'SAVING')
    """
  )
  suspend fun requeueInterruptedTasks(updatedAt: Long = System.currentTimeMillis())

  @Query("DELETE FROM download_queue WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM download_queue WHERE status IN ('COMPLETED', 'CANCELLED')")
  suspend fun clearFinished()

  @Query("DELETE FROM download_queue")
  suspend fun clearAll()
}
