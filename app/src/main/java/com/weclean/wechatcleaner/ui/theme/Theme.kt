package com.weclean.wechatcleaner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Brand = Color(0xFF0B8A63)
val BrandDark = Color(0xFF076B4D)
val BrandDeep = Color(0xFF0A6F52)
val BrandBright = Color(0xFF13A274)
val BrandSoft = Color(0xFFE4F3EC)
val AccentGold = Color(0xFFFFD27A)

val Bg = Color(0xFFF4F6F2)
val CardWhite = Color(0xFFFFFFFF)
val Ink = Color(0xFF14251E)
val InkSoft = Color(0xFF62726B)
val InkFaint = Color(0xFF95A19B)
val Line = Color(0xFFE3EAE3)

val Danger = Color(0xFFD9534F)
val DangerSoft = Color(0xFFFDECEA)
val Warning = Color(0xFFB26A12)
val WarningSoft = Color(0xFFFFF3DF)
val BlueTint = Color(0xFF3B7FC4)
val BlueSoft = Color(0xFFE7F1FB)
val SelectedRow = Color(0xFFFFF6F3)
val StarGold = Color(0xFFF0A020)

private val WeCleanColorScheme = lightColorScheme(
    primary = Brand,
    onPrimary = Color.White,
    primaryContainer = BrandSoft,
    onPrimaryContainer = BrandDark,
    secondary = Warning,
    onSecondary = Color.White,
    secondaryContainer = WarningSoft,
    onSecondaryContainer = Warning,
    background = Bg,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Bg,
    onSurfaceVariant = InkSoft,
    outline = Line,
    outlineVariant = Line,
    error = Danger,
    onError = Color.White,
    errorContainer = DangerSoft,
    onErrorContainer = Danger
)

private val WeCleanTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun WeCleanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WeCleanColorScheme,
        typography = WeCleanTypography,
        content = content
    )
}
