package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismViolet
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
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
        Modifier.widthIn(max = 620.dp)
          .fillMaxWidth()
          .verticalScroll(scroll)
          .padding(horizontal = 18.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Build & Architecture",
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
      )

      // Developer & App Identity Glass Card
      GlassCard(elevated = true) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_yodasave_foreground_1796450972331),
            contentDescription = "YodaSave app emblem",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, PrismCyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "YodaSave",
              style = MaterialTheme.typography.titleLarge,
              color = TextPrimary,
            )
            Text(
              text = "Developer: ${BuildConfig.DEVELOPER_TAG}",
              style = MaterialTheme.typography.titleMedium,
              color = PrismCyan,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              GlassBadge(text = "v${BuildConfig.VERSION_NAME}", accentColor = PrismCyan)
              GlassBadge(text = "Educational Only", accentColor = PrismCoral)
            }
          }
        }
      }

      // Build & Version Information
      GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionHeader(icon = Icons.Rounded.SystemUpdate, title = "Release & Build Metadata")
          MetadataRow("Version Name", BuildConfig.VERSION_NAME)
          MetadataRow("Version Code", BuildConfig.VERSION_CODE.toString())
          MetadataRow("Build Timestamp", BuildConfig.BUILD_TIME)
          MetadataRow("Git Commit", BuildConfig.GIT_SHA)
          MetadataRow("Package ID", BuildConfig.APPLICATION_ID)
          MetadataRow("Device OS", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
          MetadataRow("Saved Media Count", totalSavedCount.toString())
        }
      }

      // GitHub Actions CI/CD Info
      GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionHeader(icon = Icons.Rounded.Code, title = "Automated GitHub APK Releases")
          Text(
            text =
              "Configured via .github/workflows/android-release.yml to compile debug & release APKs automatically on every tag push (v*.*.*), attach downloadable build artifacts, and publish versioned GitHub Releases.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
      }

      // Minimal Permissions & Educational Notice
      GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SectionHeader(icon = Icons.Rounded.Security, title = "Privacy & Minimal Permissions")
          Text(
            text =
              "No account or login required. Uses Android 10+ MediaStore Scoped Storage to save MP4 videos to Movies/YodaSave and MP3 audio to Music/YodaSave with zero broad storage permissions.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassBadge(text = "INTERNET", accentColor = SuccessEmerald)
            GlassBadge(text = "ACCESS_NETWORK_STATE", accentColor = PrismViolet)
          }
        }
      }

      GlassCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          SectionHeader(icon = Icons.Rounded.Info, title = "Educational Disclaimer")
          Text(
            text =
              "Developed by 603 (Yoda) strictly for educational purposes. Watermark-free and HD downloads are provided only where technically and legally permitted. Respect creator copyrights.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = PrismCyan,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(8.dp))
    Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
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
    Text(
      text = value,
      style = MaterialTheme.typography.labelMedium,
      color = TextPrimary,
    )
  }
}
