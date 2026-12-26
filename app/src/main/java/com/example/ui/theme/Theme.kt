package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.IndicatorColorPreset

@Immutable
data class NetPulseColors(
    val indicator: Color,
    val indicatorSoft: Color,
    val uploadAccent: Color,
    val liveGreen: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LocalNetPulseColors = staticCompositionLocalOf {
    NetPulseColors(
        indicator = DownloadSignalDark,
        indicatorSoft = DownloadSignalDark.copy(alpha = 0.16f),
        uploadAccent = UploadSignalDark,
        liveGreen = LiveEmeraldDark,
        cardBorder = ObsidianOutline,
        isDark = true
    )
}

private val NetPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NetPulseTheme(
    darkTheme: Boolean = true,
    indicatorPreset: IndicatorColorPreset = IndicatorColorPreset.CYAN,
    content: @Composable () -> Unit
) {
    val indicatorColor = Color(
        if (darkTheme) indicatorPreset.darkHex else indicatorPreset.lightHex
    )

    val uploadAccent = if (indicatorPreset == IndicatorColorPreset.VIOLET) {
        if (darkTheme) Color(0xFF00E5FF) else Color(0xFF00838F)
    } else {
        if (darkTheme) UploadSignalDark else UploadSignalLight
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = indicatorColor,
            onPrimary = Color(0xFF06101B),
            primaryContainer = indicatorColor.copy(alpha = 0.18f),
            onPrimaryContainer = indicatorColor,
            secondary = uploadAccent,
            onSecondary = Color(0xFF0B0A16),
            secondaryContainer = uploadAccent.copy(alpha = 0.18f),
            onSecondaryContainer = uploadAccent,
            tertiary = LiveEmeraldDark,
            background = ObsidianBackground,
            onBackground = ObsidianTextPrimary,
            surface = ObsidianSurface,
            onSurface = ObsidianTextPrimary,
            surfaceVariant = ObsidianSurfaceHigh,
            onSurfaceVariant = ObsidianTextSecondary,
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutline.copy(alpha = 0.5f),
            error = DangerCoral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = indicatorColor,
            onPrimary = Color.White,
            primaryContainer = indicatorColor.copy(alpha = 0.12f),
            onPrimaryContainer = indicatorColor,
            secondary = uploadAccent,
            onSecondary = Color.White,
            secondaryContainer = uploadAccent.copy(alpha = 0.12f),
            onSecondaryContainer = uploadAccent,
            tertiary = LiveEmeraldLight,
            background = DaylightBackground,
            onBackground = DaylightTextPrimary,
            surface = DaylightSurface,
            onSurface = DaylightTextPrimary,
            surfaceVariant = DaylightSurfaceHigh,
            onSurfaceVariant = DaylightTextSecondary,
            outline = DaylightOutline,
            outlineVariant = DaylightOutline.copy(alpha = 0.6f),
            error = Color(0xFFC62828),
            onError = Color.White
        )
    }

    val customColors = NetPulseColors(
        indicator = indicatorColor,
        indicatorSoft = indicatorColor.copy(alpha = if (darkTheme) 0.16f else 0.11f),
        uploadAccent = uploadAccent,
        liveGreen = if (darkTheme) LiveEmeraldDark else LiveEmeraldLight,
        cardBorder = if (darkTheme) ObsidianOutline else DaylightOutline,
        isDark = darkTheme
    )

    CompositionLocalProvider(LocalNetPulseColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NetPulseTypography,
            shapes = NetPulseShapes,
            content = content
        )
    }
}
