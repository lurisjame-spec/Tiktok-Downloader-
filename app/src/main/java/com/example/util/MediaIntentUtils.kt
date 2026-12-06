package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri

fun openInSystemPlayer(context: Context, mediaUriString: String, onError: (String) -> Unit) {
  try {
    val uri = Uri.parse(mediaUriString)
    val intent =
      Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, context.contentResolver.getType(uri) ?: "video/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, "Open media with"))
  } catch (_: Exception) {
    onError("Saved in YodaSave folder.")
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
    context.startActivity(Intent.createChooser(intent, "Share media"))
  } catch (_: Exception) {
    onError("Unable to open share sheet.")
  }
}
