package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.v2ray.ang.R
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// My VPN: "آسمانی" (sky) light theme
private val LightColor = lightColorScheme(
    primary = Color(0xFF2F7DFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EEFF),
    onPrimaryContainer = Color(0xFF0B2A52),
    secondary = Color(0xFF00A8E8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3F1FF),
    onSecondaryContainer = Color(0xFF00344A),
    tertiary = Color(0xFF12A876),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC8F5E3),
    onTertiaryContainer = Color(0xFF00382A),
    error = Color(0xFFD32F4A),
    errorContainer = Color(0xFFFFDDE2),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF4A0010),
    background = Color.Transparent,
    onBackground = Color(0xFF142846),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF142846),
    surfaceVariant = Color(0xFFE3F1FC),
    onSurfaceVariant = Color(0xFF6E87A5),
    outline = Color(0xFF9DB4CF),
    outlineVariant = Color(0xFFD5E4F2),
    inverseSurface = Color(0xFF142846),
    inverseOnSurface = Color(0xFFEFF7FF),
    inversePrimary = Color(0xFF9CC3FF),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF2F7DFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FBFF),
    surfaceContainer = Color(0xFFF1F8FF),
    surfaceContainerHigh = Color(0xFFEAF4FE),
    surfaceContainerHighest = Color(0xFFE2EFFC),
)

// My VPN: "نئون" (neon) dark theme
private val DarkColor = darkColorScheme(
    primary = Color(0xFF00C8FF),
    onPrimary = Color(0xFF00202E),
    primaryContainer = Color(0xFF26265A),
    onPrimaryContainer = Color(0xFFD8F5FF),
    secondary = Color(0xFFAA3CFF),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF3A1D66),
    onSecondaryContainer = Color(0xFFF0DDFF),
    tertiary = Color(0xFF3DDC97),
    onTertiary = Color(0xFF003822),
    tertiaryContainer = Color(0xFF0E4A36),
    onTertiaryContainer = Color(0xFFB6F5D8),
    error = Color(0xFFFF6B81),
    errorContainer = Color(0xFF5C1426),
    onError = Color(0xFF4A0010),
    onErrorContainer = Color(0xFFFFD9DF),
    background = Color.Transparent,
    onBackground = Color(0xFFF0F0FF),
    surface = Color(0xFF1E1E46),
    onSurface = Color(0xFFF0F0FF),
    surfaceVariant = Color(0xFF2A2A5A),
    onSurfaceVariant = Color(0xFF9696C8),
    outline = Color(0xFF6A6AA0),
    outlineVariant = Color(0xFF34346A),
    inverseSurface = Color(0xFFF0F0FF),
    inverseOnSurface = Color(0xFF14143A),
    inversePrimary = Color(0xFF006A87),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF00C8FF),
    surfaceContainerLowest = Color(0xFF0E0E2E),
    surfaceContainerLow = Color(0xFF18183C),
    surfaceContainer = Color(0xFF1E1E46),
    surfaceContainerHigh = Color(0xFF25254F),
    surfaceContainerHighest = Color(0xFF2D2D5A),
)

/** My VPN design tokens (gradients, cards) not covered by the Material colour scheme. */
data class MyVpnPalette(
    val bg1: Color,
    val bg2: Color,
    val glow1: Color,
    val glow2: Color,
    val card: Color,
    val fg: Color,
    val sub: Color,
    val accent1: Color,
    val accent2: Color,
    val star: Color,
    val good: Color,
    val bad: Color,
    val warn: Color,
) {
    val accentBrush: Brush get() = Brush.linearGradient(listOf(accent1, accent2))
    val accentHorizontal: Brush get() = Brush.horizontalGradient(listOf(accent1, accent2))
}

val SkyPalette = MyVpnPalette(
    bg1 = Color(0xFFE8F6FF), bg2 = Color(0xFFF0FAFF),
    glow1 = Color(0x4600BEFF), glow2 = Color(0x3C3C6EFF),
    card = Color(0xFFFFFFFF), fg = Color(0xFF142846), sub = Color(0xFF6E87A5),
    accent1 = Color(0xFF00BEFF), accent2 = Color(0xFF3C6EFF), star = Color(0xFFFFB400),
    good = Color(0xFF12A876), bad = Color(0xFFE5484D), warn = Color(0xFFF5A524),
)

val NeonPalette = MyVpnPalette(
    bg1 = Color(0xFF0A0C28), bg2 = Color(0xFF160830),
    glow1 = Color(0x3300C8FF), glow2 = Color(0x40AA3CFF),
    card = Color(0xFF1E1E46), fg = Color(0xFFF0F0FF), sub = Color(0xFF9696C8),
    accent1 = Color(0xFF00C8FF), accent2 = Color(0xFFAA3CFF), star = Color(0xFFFFC83C),
    good = Color(0xFF3DDC97), bad = Color(0xFFFF5C7A), warn = Color(0xFFFFC83C),
)

val LocalMyVpnPalette = compositionLocalOf { NeonPalette }

/** Persian UI font (Vazirmatn) for every text style. */
val VazirFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

/** "MY VPN" wordmark font. */
val WordmarkFontFamily = FontFamily(Font(R.font.montserrat_extrabold, FontWeight.ExtraBold))

private fun Typography.withFont(ff: FontFamily): Typography = Typography(
    displayLarge = displayLarge.copy(fontFamily = ff),
    displayMedium = displayMedium.copy(fontFamily = ff),
    displaySmall = displaySmall.copy(fontFamily = ff),
    headlineLarge = headlineLarge.copy(fontFamily = ff),
    headlineMedium = headlineMedium.copy(fontFamily = ff),
    headlineSmall = headlineSmall.copy(fontFamily = ff),
    titleLarge = titleLarge.copy(fontFamily = ff),
    titleMedium = titleMedium.copy(fontFamily = ff),
    titleSmall = titleSmall.copy(fontFamily = ff),
    bodyLarge = bodyLarge.copy(fontFamily = ff),
    bodyMedium = bodyMedium.copy(fontFamily = ff),
    bodySmall = bodySmall.copy(fontFamily = ff),
    labelLarge = labelLarge.copy(fontFamily = ff),
    labelMedium = labelMedium.copy(fontFamily = ff),
    labelSmall = labelSmall.copy(fontFamily = ff),
)

private val MyVpnTypography = Typography().withFont(VazirFontFamily)

/** Full-screen gradient + soft glows behind every screen. */
@Composable
fun MyVpnBackground(modifier: Modifier = Modifier) {
    val p = LocalMyVpnPalette.current
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(p.bg1, p.bg2)))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.glow1, Color.Transparent), center = Offset(size.width * 0.1f, size.height * 0.05f), radius = size.width * 0.9f),
                    radius = size.width * 0.9f, center = Offset(size.width * 0.1f, size.height * 0.05f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(p.glow2, Color.Transparent), center = Offset(size.width * 0.95f, size.height * 0.8f), radius = size.width * 0.8f),
                    radius = size.width * 0.8f, center = Offset(size.width * 0.95f, size.height * 0.8f)
                )
            }
    )
}

// Semantic Colors
val colorPing = Color(0xFF12A876) // Green
val colorPingRed = Color(0xFFFF0099) // Pink Red
val colorConfigType = Color(0xFF2F9BFF) // Blue
val colorFabActive = Color(0xFF00BEFF) // Cyan
val colorFabInactiveLight = Color(0xFF9C9C9C) // Gray
val colorFabInactiveDark = Color(0xFF646464) // Dark Gray
val dividerColorLight = Color(0xFFE0E0E0) // Light Gray
val dividerColorDark = Color(0xFF424242) // Dark Gray

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    // My VPN 1.0.1: only two themes; dark "نئون" is "2", everything else is light "آسمانی" (default)
    return com.v2ray.ang.handler.MyVpn101.isDark(mode)
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    // My VPN: fixed palettes (dynamic wallpaper colours are not used)
    val colorScheme = if (darkTheme) DarkColor else LightColor
    val palette = if (darkTheme) NeonPalette else SkyPalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalMyVpnPalette provides palette,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MyVpnTypography,
            // My VPN 1.0.1 (#28): one corner radius family for dialogs, sheets, menus and fields
            shapes = androidx.compose.material3.Shapes(
                extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                small = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                MyVpnBackground()
                AppNotificationBridge()
                content()
            }
        }
    }
}
