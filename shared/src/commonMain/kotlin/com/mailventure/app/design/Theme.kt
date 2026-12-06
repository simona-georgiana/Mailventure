package com.mailventure.app.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The Mailventure palette: parchment, ink, terracotta, sea green and gold.
 * Warm and editorial rather than a generic dashboard.
 */
object MvColors {
    val Parchment = Color(0xFFF5EBD8)
    val ParchmentDeep = Color(0xFFEDE0C7)
    val Paper = Color(0xFFFBF6EA)
    val PaperDeep = Color(0xFFF1E5CE)
    val Ink = Color(0xFF22303C)
    val InkSoft = Color(0xFF5A6672)
    val Terracotta = Color(0xFFB4552D)
    val TerracottaDark = Color(0xFF8C3F20)
    val Gold = Color(0xFFC9A227)
    val Sea = Color(0xFF2C5559)
    val SeaDeep = Color(0xFF1E3E42)
    val SeaLight = Color(0xFF7FA6A3)
    val Sage = Color(0xFF6E7F5C)
    val Sand = Color(0xFFE2CFAC)
    val SandDeep = Color(0xFFC9B48C)
    val Postmark = Color(0xFFA23B2A)
    val Cream = Color(0xFFFFFBF2)
    val PrimaryContainer = Color(0xFFF2D8C8)
    val Land = Color(0xFFE7D7B8)
    val LandLine = Color(0xFFB9A47E)

    /**
     * Muted parchment tints used to separate neighbouring countries. They are
     * deliberately close to the atlas palette but far enough apart to read as
     * different places once borders are drawn over them.
     */
    val AtlasLands = listOf(
        Color(0xFFEBDCBE),
        Color(0xFFE0CDA4),
        Color(0xFFE6D7B3),
        Color(0xFFD7C49C),
        Color(0xFFE9DCC3),
    )
    val AtlasBorder = Color(0xFF7A6B54)
    val AtlasCoast = Color(0xFF4C4032)
}

private val MvLightColors = lightColorScheme(
    primary = MvColors.Terracotta,
    onPrimary = MvColors.Cream,
    primaryContainer = Color(0xFFF2D8C8),
    onPrimaryContainer = MvColors.TerracottaDark,
    secondary = MvColors.Sea,
    onSecondary = MvColors.Cream,
    secondaryContainer = Color(0xFFD6E3DF),
    onSecondaryContainer = MvColors.SeaDeep,
    tertiary = MvColors.Gold,
    onTertiary = MvColors.Ink,
    background = MvColors.Parchment,
    onBackground = MvColors.Ink,
    surface = MvColors.Paper,
    onSurface = MvColors.Ink,
    surfaceVariant = MvColors.PaperDeep,
    onSurfaceVariant = MvColors.InkSoft,
    outline = MvColors.SandDeep,
    outlineVariant = MvColors.Sand,
    error = MvColors.Postmark,
    onError = MvColors.Cream,
)

private val MvTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.6).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.3.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp,
    ),
)

private val MvShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MailventureTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MvLightColors,
        typography = MvTypography,
        shapes = MvShapes,
        content = content,
    )
}
