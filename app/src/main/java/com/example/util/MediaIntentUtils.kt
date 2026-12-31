package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

fun openInSystemPlayer(context: Context, mediaUriString: String, onError: (String) -> Unit) {
  try {
    val uri = Uri.parse(mediaUriString)
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: "video/*"
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser = Intent.createChooser(intent, "Open media with").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  } catch (_: Throwable) {
    onError("No external app found. Use the built-in player instead.")
  }
}

fun shareMediaUri(
  context: Context,
  mediaUriString: String,
  mimeType: String,
  onError: (String) -> Unit,
) {
  try {
    val uri = Uri.parse(mediaUriString)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser = Intent.createChooser(intent, "Share media").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  } catch (_: Throwable) {
    onError("Unable to open share sheet.")
  }
}
