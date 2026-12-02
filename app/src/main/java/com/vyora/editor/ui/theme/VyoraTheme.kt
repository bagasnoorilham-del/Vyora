package com.vyora.editor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object VyoraColors {
    val Background = Color(0xFF111111)
    val Surface = Color(0xFF191919)
    val ElevatedSurface = Color(0xFF222222)
    val PrimaryText = Color(0xFFF4F4F4)
    val SecondaryText = Color(0xFF999999)
    val Accent = Color(0xFFA99ACB)
    val AccentMuted = Color(0x33A99ACB)
    val Divider = Color(0xFF303030)
    val Danger = Color(0xFFD47B7B)
    val Success = Color(0xFF84B89A)
}

private val VyoraDarkScheme = darkColorScheme(
    primary = VyoraColors.Accent,
    onPrimary = Color(0xFF111111),
    secondary = VyoraColors.Accent,
    onSecondary = Color(0xFF111111),
    background = VyoraColors.Background,
    onBackground = VyoraColors.PrimaryText,
    surface = VyoraColors.Surface,
    onSurface = VyoraColors.PrimaryText,
    surfaceVariant = VyoraColors.ElevatedSurface,
    onSurfaceVariant = VyoraColors.SecondaryText,
    outline = VyoraColors.Divider,
    error = VyoraColors.Danger
)

private val VyoraTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.3).sp,
        color = VyoraColors.PrimaryText
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = (-0.2).sp,
        color = VyoraColors.PrimaryText
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = VyoraColors.PrimaryText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = VyoraColors.PrimaryText
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = VyoraColors.SecondaryText
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.2.sp,
        color = VyoraColors.PrimaryText
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 0.4.sp,
        color = VyoraColors.SecondaryText
    )
)

@Composable
fun VyoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VyoraDarkScheme,
        typography = VyoraTypography,
        content = content
    )
}
