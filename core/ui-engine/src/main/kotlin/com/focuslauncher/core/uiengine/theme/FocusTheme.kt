package com.focuslauncher.core.uiengine.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.focuslauncher.core.domain.model.UiPresetId

data class FocusUiTokens(
    val activePreset: UiPresetId = UiPresetId.PIXEL_M3E,
    val animationsEnabled: Boolean = true,
    val showAppIcons: Boolean = true,
    val isPaperEInk: Boolean = false
)

val LocalFocusUiTokens = staticCompositionLocalOf { FocusUiTokens() }

// Pixel M3E fallback tonal palette (used when dynamic Monet is unavailable)
private val PixelLightColors = lightColorScheme(
    primary = Color(0xFF1A56DB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD8E2FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFF3E5F90),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE0E2EC),
    onSurfaceVariant = Color(0xFF44474E)
)

private val PixelDarkColors = darkColorScheme(
    primary = Color(0xFFADC6FF),
    onPrimary = Color(0xFF002E69),
    primaryContainer = Color(0xFF004494),
    onPrimaryContainer = Color(0xFFD8E2FF),
    secondary = Color(0xFFA7C8FF),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF44474E),
    onSurfaceVariant = Color(0xFFC4C6D0)
)

// Paper / Calm E-Ink palette: bone paper & ink monochrome with 1 restrained accent
private val PaperLightColors = lightColorScheme(
    primary = Color(0xFF1F2421),
    onPrimary = Color(0xFFF6F2E9),
    primaryContainer = Color(0xFFEAE4D7),
    onPrimaryContainer = Color(0xFF1F2421),
    secondary = Color(0xFF5D574C),
    background = Color(0xFFF6F2E9),
    onBackground = Color(0xFF1B1B18),
    surface = Color(0xFFF6F2E9),
    onSurface = Color(0xFF1B1B18),
    surfaceVariant = Color(0xFFE9E3D5),
    onSurfaceVariant = Color(0xFF4A463D)
)

private val PaperDarkColors = darkColorScheme(
    primary = Color(0xFFEFECE4),
    onPrimary = Color(0xFF0E0F0E),
    primaryContainer = Color(0xFF20221F),
    onPrimaryContainer = Color(0xFFEFECE4),
    secondary = Color(0xFFA5A196),
    background = Color(0xFF0D0E0D),
    onBackground = Color(0xFFEFECE4),
    surface = Color(0xFF121412),
    onSurface = Color(0xFFEFECE4),
    surfaceVariant = Color(0xFF1F221F),
    onSurfaceVariant = Color(0xFFB5B1A6)
)

private val PaperTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp
    )
)

private val PixelTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 48.sp,
        lineHeight = 52.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp
    )
)

@Composable
fun FocusLauncherTheme(
    presetId: UiPresetId,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isPaper = presetId == UiPresetId.PAPER_EINK
    val colorScheme = when {
        isPaper -> if (darkTheme) PaperDarkColors else PaperLightColors
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> if (darkTheme) PixelDarkColors else PixelLightColors
    }

    val tokens = FocusUiTokens(
        activePreset = presetId,
        animationsEnabled = !isPaper,
        showAppIcons = !isPaper,
        isPaperEInk = isPaper
    )

    CompositionLocalProvider(LocalFocusUiTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (isPaper) PaperTypography else PixelTypography,
            content = content
        )
    }
}
