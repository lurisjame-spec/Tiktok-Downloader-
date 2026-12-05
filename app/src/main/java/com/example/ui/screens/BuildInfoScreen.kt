package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BuildInfoScreen(
  totalSavedCount: Int,
  modifier: Modifier = Modifier,
) {
  val scroll = rememberScrollState()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 580.dp)
          .fillMaxWidth()
          .verticalScroll(scroll)
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "About",
        style = MaterialTheme.typography.displayLarge,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )

      GlassCard(elevated = true, cornerRadius = 28.dp) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_yodasave_foreground_1796450972331),
            contentDescription = "YodaSave app icon",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)),
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "YodaSave",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            GlassBadge(text = "v${BuildConfig.VERSION_NAME}", accentColor = PrismCyan)
          }
        }
      }

      GlassCard(cornerRadius = 26.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          MetadataRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
          MetadataRow("Build", BuildConfig.BUILD_TIME)
          MetadataRow("Commit", BuildConfig.GIT_SHA)
          MetadataRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
          MetadataRow("Saved Items", totalSavedCount.toString())
          MetadataRow("Video Folder", "Movies/YodaSave")
          MetadataRow("Audio Folder", "Music/YodaSave")
        }
      }

      Spacer(modifier = Modifier.height(84.dp))
    }
  }
}

@Composable
private fun MetadataRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Text(text = value, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
  }
}
