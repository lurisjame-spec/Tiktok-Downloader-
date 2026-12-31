package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.settings.AppThemeStyle
import com.example.data.settings.DefaultResolution
import com.example.data.settings.DownloadLocation
import com.example.data.settings.UserAppSettings
import com.example.ui.components.GlassActionChip
import com.example.ui.components.GlassBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.YodaTheme
import com.example.ui.theme.previewSwatchColors

@Composable
fun SettingsScreen(
  settings: UserAppSettings,
  totalSavedCount: Int,
  onSelectThemeStyle: (AppThemeStyle) -> Unit,
  onSelectDownloadLocation: (DownloadLocation) -> Unit,
  onSelectDefaultResolution: (DefaultResolution) -> Unit,
  onToggleWifiOnly: (Boolean) -> Unit,
  onToggleNotifications: (Boolean) -> Unit,
  onToggleAutoOptimize: (Boolean) -> Unit,
  onChangeManualConcurrency: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = YodaTheme.glass
  val scroll = rememberScrollState()

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier =
        Modifier.widthIn(max = 600.dp)
          .fillMaxWidth()
          .verticalScroll(scroll)
          .padding(horizontal = 18.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Settings",
        style = MaterialTheme.typography.displayLarge,
        color = tokens.textPrimary,
        fontWeight = FontWeight.Bold,
      )

      // 5 Selectable UI Themes Card
      GlassCard(elevated = true, cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Palette,
              contentDescription = null,
              tint = tokens.accentPrimary,
            )
            Column {
              Text(
                text = "App Theme",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Choose from 5 glass themes",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )
            }
          }

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AppThemeStyle.entries.forEach { style ->
              val selected = settings.themeStyle == style
              val swatches = previewSwatchColors(style)
              ThemeStyleOptionRow(
                style = style,
                swatches = swatches,
                selected = selected,
                onClick = { onSelectThemeStyle(style) },
              )
            }
          }
        }
      }

      // Network & Notifications Toggles
      GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "General",
            style = MaterialTheme.typography.titleMedium,
            color = tokens.accentPrimary,
          )

          SettingsToggleRow(
            icon = Icons.Rounded.Wifi,
            iconTint = tokens.accentPrimary,
            title = "Wi-Fi Only Downloads",
            subtitle = "Pause automatic downloads on mobile data",
            checked = settings.wifiOnly,
            onCheckedChange = onToggleWifiOnly,
            testTag = "setting_wifi_switch",
          )

          SettingsToggleRow(
            icon = Icons.Rounded.Notifications,
            iconTint = tokens.accentSecondary,
            title = "Download Notifications",
            subtitle = "Show background progress in status bar",
            checked = settings.notificationsEnabled,
            onCheckedChange = onToggleNotifications,
            testTag = "setting_notifications_switch",
          )
        }
      }

      // Download Location & Default Resolution
      GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Folder,
              contentDescription = null,
              tint = tokens.accentPrimary,
            )
            Column {
              Text(
                text = "Download Location",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
              )
              Text(
                text = settings.downloadLocation.folderSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DownloadLocation.entries.forEach { loc ->
              GlassActionChip(
                text = loc.label,
                selected = settings.downloadLocation == loc,
                accentColor = tokens.accentPrimary,
                onClick = { onSelectDownloadLocation(loc) },
                modifier = Modifier.weight(1f).testTag("setting_loc_${loc.name}"),
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.HighQuality,
              contentDescription = null,
              tint = tokens.accentSecondary,
            )
            Column {
              Text(
                text = "Default TikTok Quality",
                style = MaterialTheme.typography.titleMedium,
                color = tokens.textPrimary,
              )
              Text(
                text = settings.defaultResolution.label,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.textSecondary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DefaultResolution.entries.forEach { res ->
              GlassActionChip(
                text = res.shortTag,
                selected = settings.defaultResolution == res,
                accentColor = tokens.accentSecondary,
                onClick = { onSelectDefaultResolution(res) },
                modifier = Modifier.testTag("setting_res_${res.name}"),
              )
            }
          }
        }
      }

      // Speed & Parallel Engine
      GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SettingsToggleRow(
            icon = Icons.Rounded.Bolt,
            iconTint = tokens.accentPrimary,
            title = "Smart Speed Boost",
            subtitle = "Auto-tune multi-threaded parallel downloads",
            checked = settings.autoOptimizeNetwork,
            onCheckedChange = onToggleAutoOptimize,
            testTag = "setting_speed_switch",
          )

          Text(
            text = "Max Parallel Downloads: ${settings.manualConcurrency}",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textPrimary,
          )
          Slider(
            value = settings.manualConcurrency.toFloat(),
            onValueChange = { onChangeManualConcurrency(it.toInt()) },
            valueRange = 1f..6f,
            steps = 4,
            colors =
              SliderDefaults.colors(
                thumbColor = tokens.accentSecondary,
                activeTrackColor = tokens.accentPrimary,
                inactiveTrackColor = tokens.trackColor,
              ),
          )
        }
      }

      // App Version & About Section
      GlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_yodasave_cyberpunk_1798686272926),
              contentDescription = "YodaSave icon",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "YodaSave",
                style = MaterialTheme.typography.titleLarge,
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GlassBadge(text = "v${BuildConfig.VERSION_NAME}", accentColor = tokens.accentPrimary)
                GlassBadge(text = "TikTok Edition", accentColor = tokens.accentSecondary)
              }
            }
          }

          AboutRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
          AboutRow("Build", BuildConfig.BUILD_TIME)
          AboutRow("Commit", BuildConfig.GIT_SHA)
          AboutRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
          AboutRow("Saved Files", totalSavedCount.toString())
          AboutRow("Credits", "Developer by YoDa ( 603 ) · All rights reserved")
        }
      }

      Spacer(modifier = Modifier.height(92.dp))
    }
  }
}

@Composable
private fun ThemeStyleOptionRow(
  style: AppThemeStyle,
  swatches: List<Color>,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val tokens = YodaTheme.glass
  val shape = RoundedCornerShape(16.dp)
  val borderColor = if (selected) tokens.accentPrimary else tokens.borderSubtle

  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(
          if (selected) tokens.accentPrimary.copy(alpha = if (tokens.isDark) 0.20f else 0.14f)
          else tokens.glassBottom
        )
        .border(if (selected) 1.4.dp else 0.9.dp, borderColor, shape)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp)
        .testTag("setting_theme_${style.name}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.weight(1f),
    ) {
      // Tri-tone gradient preview pill
      Box(
        modifier =
          Modifier.size(width = 48.dp, height = 34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(swatches))
            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = style.label,
          style = MaterialTheme.typography.titleSmall,
          color = tokens.textPrimary,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = style.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = tokens.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    if (selected) {
      Box(
        modifier =
          Modifier.size(28.dp)
            .clip(CircleShape)
            .background(tokens.brandGradientBrush)
            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = "${style.label} selected",
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun SettingsToggleRow(
  icon: ImageVector,
  iconTint: Color,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val tokens = YodaTheme.glass
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(tokens.glassBottom)
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f).padding(end = 8.dp),
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
      Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = tokens.textPrimary)
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = tokens.accentPrimary,
        ),
    )
  }
}

@Composable
private fun AboutRow(label: String, value: String) {
  val tokens = YodaTheme.glass
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, style = MaterialTheme.typography.bodyMedium, color = tokens.textSecondary)
    Text(text = value, style = MaterialTheme.typography.labelMedium, color = tokens.textPrimary)
  }
}
