package com.ignitescience.academy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

val BrandBlue = Color(0xFF1D4ED8)
val BrandBlueLight = Color(0xFF3B82F6)
val BrandPurple = Color(0xFF6D28D9)
val BrandPurpleLight = Color(0xFF8B5CF6)
val EmeraldSuccess = Color(0xFF16A34A)
val AmberWarning = Color(0xFFD97706)
val CrimsonDanger = Color(0xFFDC2626)

fun parseComposeColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hex.trim())) }.getOrDefault(fallback)
}

private val AcademyTypography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun IgniteAcademyTheme(
    darkTheme: Boolean,
    isUrdu: Boolean,
    primaryColorHex: String = "#1D4ED8",
    secondaryColorHex: String = "#6D28D9",
    content: @Composable () -> Unit
) {
    val primary = parseComposeColor(primaryColorHex, BrandBlue)
    val secondary = parseComposeColor(secondaryColorHex, BrandPurple)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary.copy(alpha = 0.85f),
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.25f),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = secondary.copy(alpha = 0.85f),
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.25f),
            onSecondaryContainer = Color(0xFFEDE9FE),
            background = Color(0xFF0B1120),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF111827),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF1E293B),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF334155),
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = secondary.copy(alpha = 0.14f),
            onSecondaryContainer = secondary,
            background = Color(0xFFF8FAFC),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            error = CrimsonDanger,
            onError = Color.White
        )
    }

    val direction = if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = if (isUrdu) UrduStrings else EnglishStrings

    CompositionLocalProvider(
        LocalLayoutDirection provides direction,
        LocalStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AcademyTypography,
            content = content
        )
    }
}
