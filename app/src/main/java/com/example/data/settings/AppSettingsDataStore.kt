package com.example.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.appSettingsDataStore by preferencesDataStore(name = "yodasave_preferences")

enum class AppThemeStyle(
  val label: String,
  val subtitle: String,
  val isDark: Boolean,
) {
  CYBERPUNK_NEON("Cyberpunk Neon", "Cyan & magenta glow", true),
  AERO_SAPPHIRE("Aero Sapphire", "Midnight blue glass", true),
  EMERALD_MATRIX("Emerald Matrix", "Jade & mint crystal", true),
  SUNSET_AMBER("Sunset Amber", "Solar orange & gold", true),
  ARCTIC_FROST("Arctic Frost", "Crisp sky light", false),
  CUSTOM("Custom Color", "Full color studio", true),
}

data class CustomThemePalette(
  val primaryArgb: Int = 0xFF00E5FF.toInt(),
  val secondaryArgb: Int = 0xFFFF2E93.toInt(),
  val backgroundArgb: Int = 0xFF0D0F24.toInt(),
  val isDark: Boolean = true,
)

enum class DownloadLocation(val label: String, val folderSummary: String) {
  MOVIES_MUSIC("Gallery", "Movies · Pictures · Music"),
  DOWNLOADS("Downloads", "Downloads/YodaSave"),
}

enum class DefaultResolution(val label: String, val shortTag: String) {
  BEST("4K Auto Best", "4K Auto"),
  UHD_4K("4K Ultra HD", "4K"),
  QHD_2K("2K Quad HD", "2K"),
  FHD_1080P("1080p Full HD", "1080p"),
  HD_720P("720p HD", "720p"),
  SD_480P("480p SD", "480p"),
  SD_360P("360p Saver", "360p"),
}

data class UserAppSettings(
  val themeStyle: AppThemeStyle = AppThemeStyle.CYBERPUNK_NEON,
  val isDarkTheme: Boolean = true,
  val customPalette: CustomThemePalette = CustomThemePalette(),
  val enhanced4kAutoMode: Boolean = true,
  val downloadLocation: DownloadLocation = DownloadLocation.MOVIES_MUSIC,
  val defaultResolution: DefaultResolution = DefaultResolution.BEST,
  val wifiOnly: Boolean = false,
  val notificationsEnabled: Boolean = true,
  val autoOptimizeNetwork: Boolean = true,
  val manualConcurrency: Int = 3,
  val speedBoostThreads: Int = 4,
  val autoRetryFailed: Boolean = true,
)

class AppSettingsRepository(context: Context) {
  private val dataStore = context.applicationContext.appSettingsDataStore

  companion object {
    private val KEY_THEME_STYLE = stringPreferencesKey("app_theme_style")
    private val KEY_DARK_THEME = booleanPreferencesKey("is_dark_theme")
    private val KEY_CUSTOM_PRIMARY = intPreferencesKey("custom_theme_primary_argb")
    private val KEY_CUSTOM_SECONDARY = intPreferencesKey("custom_theme_secondary_argb")
    private val KEY_CUSTOM_BG = intPreferencesKey("custom_theme_bg_argb")
    private val KEY_CUSTOM_IS_DARK = booleanPreferencesKey("custom_theme_is_dark")
    private val KEY_ENHANCED_4K_AUTO = booleanPreferencesKey("enhanced_4k_auto_mode")
    private val KEY_DOWNLOAD_LOCATION = stringPreferencesKey("download_location")
    private val KEY_DEFAULT_RESOLUTION = stringPreferencesKey("default_resolution")
    private val KEY_WIFI_ONLY = booleanPreferencesKey("wifi_only")
    private val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
    private val KEY_AUTO_OPTIMIZE = booleanPreferencesKey("auto_optimize_network")
    private val KEY_MANUAL_CONCURRENCY = intPreferencesKey("manual_concurrency")
    private val KEY_SPEED_THREADS = intPreferencesKey("speed_boost_threads")
    private val KEY_AUTO_RETRY = booleanPreferencesKey("auto_retry_failed")
  }

  val settings: Flow<UserAppSettings> =
    dataStore.data
      .catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
      }
      .map { prefs ->
        val locName = prefs[KEY_DOWNLOAD_LOCATION] ?: DownloadLocation.MOVIES_MUSIC.name
        val resName = prefs[KEY_DEFAULT_RESOLUTION] ?: DefaultResolution.BEST.name
        val savedThemeName = prefs[KEY_THEME_STYLE]
        val legacyDark = prefs[KEY_DARK_THEME]
        val resolvedTheme =
          AppThemeStyle.entries.firstOrNull { it.name == savedThemeName }
            ?: when (legacyDark) {
              false -> AppThemeStyle.ARCTIC_FROST
              true -> AppThemeStyle.CYBERPUNK_NEON
              null -> AppThemeStyle.CYBERPUNK_NEON
            }
        val customPalette =
          CustomThemePalette(
            primaryArgb = prefs[KEY_CUSTOM_PRIMARY] ?: 0xFF00E5FF.toInt(),
            secondaryArgb = prefs[KEY_CUSTOM_SECONDARY] ?: 0xFFFF2E93.toInt(),
            backgroundArgb = prefs[KEY_CUSTOM_BG] ?: 0xFF0D0F24.toInt(),
            isDark = prefs[KEY_CUSTOM_IS_DARK] ?: true,
          )
        val effectiveDark =
          if (resolvedTheme == AppThemeStyle.CUSTOM) customPalette.isDark else resolvedTheme.isDark
        UserAppSettings(
          themeStyle = resolvedTheme,
          isDarkTheme = effectiveDark,
          customPalette = customPalette,
          enhanced4kAutoMode = prefs[KEY_ENHANCED_4K_AUTO] ?: true,
          downloadLocation =
            DownloadLocation.entries.firstOrNull { it.name == locName }
              ?: DownloadLocation.MOVIES_MUSIC,
          defaultResolution =
            DefaultResolution.entries.firstOrNull { it.name == resName } ?: DefaultResolution.BEST,
          wifiOnly = prefs[KEY_WIFI_ONLY] ?: false,
          notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: true,
          autoOptimizeNetwork = prefs[KEY_AUTO_OPTIMIZE] ?: true,
          manualConcurrency = (prefs[KEY_MANUAL_CONCURRENCY] ?: 3).coerceIn(1, 6),
          speedBoostThreads = (prefs[KEY_SPEED_THREADS] ?: 4).coerceIn(1, 4),
          autoRetryFailed = prefs[KEY_AUTO_RETRY] ?: true,
        )
      }

  suspend fun setThemeStyle(style: AppThemeStyle) {
    dataStore.edit {
      it[KEY_THEME_STYLE] = style.name
      if (style != AppThemeStyle.CUSTOM) {
        it[KEY_DARK_THEME] = style.isDark
      }
    }
  }

  suspend fun setCustomThemePalette(palette: CustomThemePalette) {
    dataStore.edit {
      it[KEY_THEME_STYLE] = AppThemeStyle.CUSTOM.name
      it[KEY_CUSTOM_PRIMARY] = palette.primaryArgb
      it[KEY_CUSTOM_SECONDARY] = palette.secondaryArgb
      it[KEY_CUSTOM_BG] = palette.backgroundArgb
      it[KEY_CUSTOM_IS_DARK] = palette.isDark
      it[KEY_DARK_THEME] = palette.isDark
    }
  }

  suspend fun setEnhanced4kAutoMode(enabled: Boolean) {
    dataStore.edit { it[KEY_ENHANCED_4K_AUTO] = enabled }
  }

  suspend fun setDarkTheme(isDark: Boolean) {
    setThemeStyle(if (isDark) AppThemeStyle.CYBERPUNK_NEON else AppThemeStyle.ARCTIC_FROST)
  }

  suspend fun setDownloadLocation(location: DownloadLocation) {
    dataStore.edit { it[KEY_DOWNLOAD_LOCATION] = location.name }
  }

  suspend fun setDefaultResolution(resolution: DefaultResolution) {
    dataStore.edit { it[KEY_DEFAULT_RESOLUTION] = resolution.name }
  }

  suspend fun setWifiOnly(enabled: Boolean) {
    dataStore.edit { it[KEY_WIFI_ONLY] = enabled }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    dataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
  }

  suspend fun setAutoOptimizeNetwork(enabled: Boolean) {
    dataStore.edit { it[KEY_AUTO_OPTIMIZE] = enabled }
  }

  suspend fun setManualConcurrency(limit: Int) {
    dataStore.edit {
      it[KEY_AUTO_OPTIMIZE] = false
      it[KEY_MANUAL_CONCURRENCY] = limit.coerceIn(1, 6)
    }
  }

  suspend fun setSpeedBoostThreads(threads: Int) {
    dataStore.edit {
      it[KEY_AUTO_OPTIMIZE] = false
      it[KEY_SPEED_THREADS] = threads.coerceIn(1, 4)
    }
  }

  suspend fun setAutoRetryFailed(enabled: Boolean) {
    dataStore.edit { it[KEY_AUTO_RETRY] = enabled }
  }
}
