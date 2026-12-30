package com.windows11.app.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class Win11Colors(
    val isDark: Boolean,
    val accent: Color,
    val accentLight: Color,
    val accentText: Color,
    val taskbarBg: Color,
    val taskbarBorder: Color,
    val flyoutBg: Color,
    val flyoutCardBg: Color,
    val flyoutBorder: Color,
    val windowBg: Color,
    val windowTitleBarActive: Color,
    val windowTitleBarInactive: Color,
    val windowSidebarBg: Color,
    val windowBorderActive: Color,
    val windowBorderInactive: Color,
    val surfaceHover: Color,
    val surfacePressed: Color,
    val surfaceCard: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val divider: Color,
    val closeHoverBg: Color,
    val inputBg: Color,
    val searchBarBg: Color,
    val toggleOffTrack: Color
)

enum class Win11AccentPreset(val label: String, val darkAccent: Color, val lightAccent: Color) {
    WindowsBlue("Windows Blue", Color(0xFF60CDFF), Color(0xFF0067C0)),
    Cobalt("Cobalt", Color(0xFF4CC2FF), Color(0xFF0078D4)),
    IrisPurple("Iris Purple", Color(0xFFC29BFF), Color(0xFF744DA9)),
    Emerald("Emerald", Color(0xFF6CCB5F), Color(0xFF0F7B0F)),
    Rose("Rose", Color(0xFFFF8A9B), Color(0xFFC42B1C)),
    Amber("Amber Gold", Color(0xFFFCE100), Color(0xFF9D5D00)),
    Teal("Fluent Teal", Color(0xFF5CE1E6), Color(0xFF008575))
}

fun buildWin11Colors(
    darkTheme: Boolean,
    accentPreset: Win11AccentPreset,
    transparencyEnabled: Boolean
): Win11Colors {
    val taskbarAlpha = if (transparencyEnabled) 0.84f else 0.98f
    val flyoutAlpha = if (transparencyEnabled) 0.91f else 0.99f
    val micaAlpha = if (transparencyEnabled) 0.96f else 1.0f

    return if (darkTheme) {
        Win11Colors(
            isDark = true,
            accent = accentPreset.darkAccent,
            accentLight = accentPreset.darkAccent.copy(alpha = 0.22f),
            accentText = Color(0xFF001E30),
            taskbarBg = Color(0xFF1C1F26).copy(alpha = taskbarAlpha),
            taskbarBorder = Color(0x26FFFFFF),
            flyoutBg = Color(0xFF20222A).copy(alpha = flyoutAlpha),
            flyoutCardBg = Color(0xFF2B2E38).copy(alpha = 0.86f),
            flyoutBorder = Color(0x24FFFFFF),
            windowBg = Color(0xFF1E1F24).copy(alpha = micaAlpha),
            windowTitleBarActive = Color(0xFF202228),
            windowTitleBarInactive = Color(0xFF1A1B20),
            windowSidebarBg = Color(0xFF24262E),
            windowBorderActive = Color(0x3DFFFFFF),
            windowBorderInactive = Color(0x1CFFFFFF),
            surfaceHover = Color(0x18FFFFFF),
            surfacePressed = Color(0x26FFFFFF),
            surfaceCard = Color(0xFF2A2C34),
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFFB4BAC6),
            textDisabled = Color(0xFF707684),
            divider = Color(0x1EFFFFFF),
            closeHoverBg = Color(0xFFC42B1C),
            inputBg = Color(0xFF17181D),
            searchBarBg = Color(0xFF191B22),
            toggleOffTrack = Color(0xFF5A5E6A)
        )
    } else {
        Win11Colors(
            isDark = false,
            accent = accentPreset.lightAccent,
            accentLight = accentPreset.lightAccent.copy(alpha = 0.14f),
            accentText = Color.White,
            taskbarBg = Color(0xFFEDF3FA).copy(alpha = taskbarAlpha),
            taskbarBorder = Color(0x20000000),
            flyoutBg = Color(0xFFF3F6FB).copy(alpha = flyoutAlpha),
            flyoutCardBg = Color(0xFFFFFFFF).copy(alpha = 0.86f),
            flyoutBorder = Color(0x1F000000),
            windowBg = Color(0xFFF9FAFC).copy(alpha = micaAlpha),
            windowTitleBarActive = Color(0xFFF1F4F9),
            windowTitleBarInactive = Color(0xFFE9ECF2),
            windowSidebarBg = Color(0xFFEFF3F8),
            windowBorderActive = Color(0x2E000000),
            windowBorderInactive = Color(0x18000000),
            surfaceHover = Color(0x0E000000),
            surfacePressed = Color(0x1A000000),
            surfaceCard = Color(0xFFFFFFFF),
            textPrimary = Color(0xFF181A1F),
            textSecondary = Color(0xFF575E6B),
            textDisabled = Color(0xFF98A0AE),
            divider = Color(0x18000000),
            closeHoverBg = Color(0xFFC42B1C),
            inputBg = Color(0xFFFFFFFF),
            searchBarBg = Color(0xFFFFFFFF),
            toggleOffTrack = Color(0xFF8A92A0)
        )
    }
}

val LocalWin11Colors = staticCompositionLocalOf {
    buildWin11Colors(darkTheme = true, accentPreset = Win11AccentPreset.WindowsBlue, transparencyEnabled = true)
}

private val Win11Typography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 56.sp, letterSpacing = (-1.0).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 10.sp)
)

@Composable
fun Windows11Theme(
    darkTheme: Boolean,
    accentPreset: Win11AccentPreset,
    transparencyEnabled: Boolean,
    content: @Composable () -> Unit
) {
    val winColors = buildWin11Colors(darkTheme, accentPreset, transparencyEnabled)
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = winColors.accent,
            onPrimary = winColors.accentText,
            background = winColors.windowBg,
            surface = winColors.surfaceCard,
            onBackground = winColors.textPrimary,
            onSurface = winColors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = winColors.accent,
            onPrimary = winColors.accentText,
            background = winColors.windowBg,
            surface = winColors.surfaceCard,
            onBackground = winColors.textPrimary,
            onSurface = winColors.textPrimary
        )
    }

    CompositionLocalProvider(LocalWin11Colors provides winColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = Win11Typography,
            content = content
        )
    }
}
