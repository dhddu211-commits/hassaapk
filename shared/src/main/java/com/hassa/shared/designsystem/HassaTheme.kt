package com.hassa.shared.designsystem

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hassa.shared.R
import com.hassa.shared.core.AppLanguage
import com.hassa.shared.core.ThemeModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hassaPrefsDataStore by preferencesDataStore(name = "hassa_ui_preferences")

class ThemePreferencesRepository(private val context: Context) {
  private val themeKey = stringPreferencesKey("theme_mode")
  private val langKey = stringPreferencesKey("app_language")

  val themeModeFlow: Flow<ThemeModePreference> = context.hassaPrefsDataStore.data.map { prefs ->
    val raw = prefs[themeKey]
    ThemeModePreference.entries.firstOrNull { it.name == raw } ?: ThemeModePreference.SYSTEM
  }

  val languageFlow: Flow<AppLanguage> = context.hassaPrefsDataStore.data.map { prefs ->
    AppLanguage.fromCode(prefs[langKey])
  }

  suspend fun setThemeMode(mode: ThemeModePreference) {
    context.hassaPrefsDataStore.edit { it[themeKey] = mode.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.hassaPrefsDataStore.edit { it[langKey] = language.code }
  }
}

object HassaPalette {
  val PrimaryYellow = Color(0xFFFFD400)
  val PrimaryYellowDark = Color(0xFFE0B800)
  val SecondaryTurquoise = Color(0xFF20C9B7)
  val SecondaryTurquoiseAccessible = Color(0xFF007A6E) // >= 4.5:1 on white/light
  val Navy = Color(0xFF101B36)
  val NavySurface = Color(0xFF1C2742)
  val NavyElevated = Color(0xFF243252)
  val White = Color(0xFFFFFFFF)
  val LightBackground = Color(0xFFF5F6F8)
  val LightSurfaceVariant = Color(0xFFE9EDF2)
  val DarkBackground = Color(0xFF171B24)
  val DarkSurface = Color(0xFF1E2430)
  val DarkSurfaceVariant = Color(0xFF283040)

  val TextPrimaryLight = Color(0xFF101B36)
  val TextSecondaryLight = Color(0xFF4A5568)
  val TextPrimaryDark = Color(0xFFF5F6F8)
  val TextSecondaryDark = Color(0xFFB4BED1)

  val OutlineLight = Color(0xFFD0D7E2)
  val OutlineDark = Color(0xFF364156)
  val DisabledLight = Color(0xFF9AA5B4)
  val DisabledDark = Color(0xFF636E82)

  val SuccessLight = Color(0xFF0E7C47)
  val SuccessDark = Color(0xFF34D399)
  val ErrorLight = Color(0xFFC62828)
  val ErrorDark = Color(0xFFF87171)
  val WarningLight = Color(0xFFB45309)
  val WarningDark = Color(0xFFFBBF24)
  val InfoLight = Color(0xFF1565C0)
  val InfoDark = Color(0xFF60A5FA)
}

@Immutable
data class HassaSemanticColors(
  val primary: Color,
  val onPrimary: Color,
  val secondary: Color,
  val secondaryTextAccessible: Color,
  val accent: Color,
  val background: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val outline: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val disabled: Color,
  val success: Color,
  val error: Color,
  val warning: Color,
  val info: Color,
  val navyBanner: Color,
)

private val LightSemanticColors = HassaSemanticColors(
  primary = HassaPalette.PrimaryYellow,
  onPrimary = HassaPalette.Navy,
  secondary = HassaPalette.SecondaryTurquoise,
  secondaryTextAccessible = HassaPalette.SecondaryTurquoiseAccessible,
  accent = HassaPalette.Navy,
  background = HassaPalette.LightBackground,
  surface = HassaPalette.White,
  surfaceVariant = HassaPalette.LightSurfaceVariant,
  outline = HassaPalette.OutlineLight,
  textPrimary = HassaPalette.TextPrimaryLight,
  textSecondary = HassaPalette.TextSecondaryLight,
  disabled = HassaPalette.DisabledLight,
  success = HassaPalette.SuccessLight,
  error = HassaPalette.ErrorLight,
  warning = HassaPalette.WarningLight,
  info = HassaPalette.InfoLight,
  navyBanner = HassaPalette.Navy,
)

private val DarkSemanticColors = HassaSemanticColors(
  primary = HassaPalette.PrimaryYellow,
  onPrimary = HassaPalette.Navy,
  secondary = HassaPalette.SecondaryTurquoise,
  secondaryTextAccessible = HassaPalette.SecondaryTurquoise,
  accent = HassaPalette.SecondaryTurquoise,
  background = HassaPalette.DarkBackground,
  surface = HassaPalette.DarkSurface,
  surfaceVariant = HassaPalette.DarkSurfaceVariant,
  outline = HassaPalette.OutlineDark,
  textPrimary = HassaPalette.TextPrimaryDark,
  textSecondary = HassaPalette.TextSecondaryDark,
  disabled = HassaPalette.DisabledDark,
  success = HassaPalette.SuccessDark,
  error = HassaPalette.ErrorDark,
  warning = HassaPalette.WarningDark,
  info = HassaPalette.InfoDark,
  navyBanner = HassaPalette.NavySurface,
)

val LocalHassaColors = staticCompositionLocalOf { LightSemanticColors }

object HassaSpacing {
  val xs: Dp = 4.dp
  val sm: Dp = 8.dp
  val md: Dp = 12.dp
  val lg: Dp = 16.dp
  val xl: Dp = 24.dp
  val xxl: Dp = 32.dp
  val xxxl: Dp = 40.dp
  val huge: Dp = 48.dp
  val giant: Dp = 64.dp
}

val HassaShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

val IbmPlexArabicFamily = FontFamily(
  Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
  Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
  Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
  Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold),
)

val PlusJakartaDisplayFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val HassaTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 42.sp,
  ),
  headlineLarge = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 36.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 22.sp,
    lineHeight = 30.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 26.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 17.sp,
    lineHeight = 24.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 15.sp,
    lineHeight = 22.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 21.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 18.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = IbmPlexArabicFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 16.sp,
  ),
)

@Composable
fun HassaTheme(
  themeMode: ThemeModePreference = ThemeModePreference.SYSTEM,
  language: AppLanguage = AppLanguage.ARABIC,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val isDark = when (themeMode) {
    ThemeModePreference.SYSTEM -> systemDark
    ThemeModePreference.DARK -> true
    ThemeModePreference.LIGHT -> false
  }

  val targetSemantic = if (isDark) DarkSemanticColors else LightSemanticColors
  val bgAnim = animateColorAsState(targetSemantic.background, tween(250), label = "bg")
  val surfAnim = animateColorAsState(targetSemantic.surface, tween(250), label = "surface")
  val semantic = targetSemantic.copy(background = bgAnim.value, surface = surfAnim.value)

  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = HassaPalette.PrimaryYellow,
      onPrimary = HassaPalette.Navy,
      primaryContainer = HassaPalette.NavyElevated,
      onPrimaryContainer = HassaPalette.PrimaryYellow,
      secondary = HassaPalette.SecondaryTurquoise,
      onSecondary = HassaPalette.Navy,
      secondaryContainer = HassaPalette.DarkSurfaceVariant,
      onSecondaryContainer = HassaPalette.SecondaryTurquoise,
      background = semantic.background,
      onBackground = HassaPalette.TextPrimaryDark,
      surface = semantic.surface,
      onSurface = HassaPalette.TextPrimaryDark,
      surfaceVariant = HassaPalette.DarkSurfaceVariant,
      onSurfaceVariant = HassaPalette.TextSecondaryDark,
      outline = HassaPalette.OutlineDark,
      error = HassaPalette.ErrorDark,
      onError = HassaPalette.Navy,
    )
  } else {
    lightColorScheme(
      primary = HassaPalette.PrimaryYellow,
      onPrimary = HassaPalette.Navy,
      primaryContainer = HassaPalette.Navy,
      onPrimaryContainer = HassaPalette.PrimaryYellow,
      secondary = HassaPalette.SecondaryTurquoiseAccessible,
      onSecondary = HassaPalette.White,
      secondaryContainer = Color(0xFFD7F5F1),
      onSecondaryContainer = HassaPalette.Navy,
      background = semantic.background,
      onBackground = HassaPalette.TextPrimaryLight,
      surface = semantic.surface,
      onSurface = HassaPalette.TextPrimaryLight,
      surfaceVariant = HassaPalette.LightSurfaceVariant,
      onSurfaceVariant = HassaPalette.TextSecondaryLight,
      outline = HassaPalette.OutlineLight,
      error = HassaPalette.ErrorLight,
      onError = HassaPalette.White,
    )
  }

  val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(
    LocalHassaColors provides semantic,
    LocalLayoutDirection provides layoutDirection,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = HassaTypography,
      shapes = HassaShapes,
      content = content,
    )
  }
}
