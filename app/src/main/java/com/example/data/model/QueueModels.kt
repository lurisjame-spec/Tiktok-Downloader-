package com.example.data.model

enum class QueueTaskStatus(val label: String, val isTerminal: Boolean) {
  QUEUED("Queued", false),
  RESOLVING("Resolving", false),
  DOWNLOADING("Downloading", false),
  SAVING("Saving", false),
  PAUSED("Paused", false),
  COMPLETED("Completed", true),
  FAILED("Failed", true),
  CANCELLED("Cancelled", true),
}

enum class QueueFilter(val label: String) {
  ALL("All"),
  ACTIVE("Active"),
  PAUSED("Paused"),
  COMPLETED("Done"),
  FAILED("Failed"),
}

data class BulkImportReport(
  val totalScanned: Int,
  val validFound: Int,
  val addedCount: Int,
  val duplicateSkipped: Int,
  val invalidSkipped: Int,
)

data class QueueMetrics(
  val totalCount: Int = 0,
  val queuedCount: Int = 0,
  val activeCount: Int = 0,
  val pausedCount: Int = 0,
  val completedCount: Int = 0,
  val failedCount: Int = 0,
  val combinedSpeedBytesPerSec: Long = 0L,
  val overallProgress: Float = 0f,
  val isRunning: Boolean = false,
) {
  val remainingCount: Int
    get() = queuedCount + activeCount + pausedCount
}
