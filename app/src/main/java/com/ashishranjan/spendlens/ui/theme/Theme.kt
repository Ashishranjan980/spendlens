package com.ashishranjan.spendlens.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ashishranjan.spendlens.model.CategoryCatalog
import com.ashishranjan.spendlens.model.Cats
import com.ashishranjan.spendlens.model.Movement

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E4D3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2EFE0),
    onPrimaryContainer = Color(0xFF062E1F),
    secondary = Color(0xFF9A5B12),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE7C2),
    onSecondaryContainer = Color(0xFF3B2200),
    tertiary = Color(0xFFB04B22),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBCB),
    onTertiaryContainer = Color(0xFF3B0F00),
    background = Color(0xFFFBF7F0),
    onBackground = Color(0xFF1D1B17),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1D1B17),
    surfaceVariant = Color(0xFFEFE8DC),
    onSurfaceVariant = Color(0xFF655F55),
    outline = Color(0xFFCFC6B8),
    outlineVariant = Color(0xFFE6DED1),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    surfaceTint = Color(0xFF0E4D3A),
    surfaceBright = Color(0xFFFFFDF9),
    surfaceDim = Color(0xFFE5DED3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFBF5),
    surfaceContainer = Color(0xFFF8F2E9),
    surfaceContainerHigh = Color(0xFFF2ECE3),
    surfaceContainerHighest = Color(0xFFECE6DC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FD9B4),
    onPrimary = Color(0xFF043322),
    primaryContainer = Color(0xFF0D4634),
    onPrimaryContainer = Color(0xFFBDF0D6),
    secondary = Color(0xFFF2C37C),
    onSecondary = Color(0xFF452B00),
    secondaryContainer = Color(0xFF5E3D09),
    onSecondaryContainer = Color(0xFFFFDFB0),
    tertiary = Color(0xFFFFB59A),
    onTertiary = Color(0xFF5A1C00),
    tertiaryContainer = Color(0xFF7E3413),
    onTertiaryContainer = Color(0xFFFFDBCF),
    background = Color(0xFF121510),
    onBackground = Color(0xFFE8E4DB),
    surface = Color(0xFF1A1E19),
    onSurface = Color(0xFFE8E4DB),
    surfaceVariant = Color(0xFF2B2F2A),
    onSurfaceVariant = Color(0xFFB8B2A6),
    outline = Color(0xFF8A8579),
    outlineVariant = Color(0xFF3B4038),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    surfaceTint = Color(0xFF8FD9B4),
    surfaceBright = Color(0xFF353A34),
    surfaceDim = Color(0xFF121510),
    surfaceContainerLowest = Color(0xFF0D100C),
    surfaceContainerLow = Color(0xFF171B16),
    surfaceContainer = Color(0xFF1D211C),
    surfaceContainerHigh = Color(0xFF262B25),
    surfaceContainerHighest = Color(0xFF30352F),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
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
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SpendLensTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

// ---------------------------------------------------------------- category colours

data class CategoryStyle(val emoji: String, val bg: Color, val fg: Color)

private val categoryColors: Map<String, Pair<Color, Color>> = mapOf(
    Cats.RENT to (Color(0xFFEADFFF) to Color(0xFF5B32B8)),
    Cats.FOOD to (Color(0xFFFFE2C6) to Color(0xFFB45309)),
    Cats.GROCERIES to (Color(0xFFD6F2DE) to Color(0xFF126B3F)),
    Cats.TRANSPORT to (Color(0xFFD7E8FF) to Color(0xFF1D57A0)),
    Cats.BILLS to (Color(0xFFFFF0B8) to Color(0xFF7A5A00)),
    Cats.SHOPPING to (Color(0xFFFFD8E3) to Color(0xFFA82C58)),
    Cats.ENTERTAINMENT to (Color(0xFFE2D9FF) to Color(0xFF5532B8)),
    Cats.HEALTH to (Color(0xFFD2EFF2) to Color(0xFF0E6B73)),
    Cats.PERSONAL_CARE to (Color(0xFFFBDDF0) to Color(0xFF9A3273)),
    Cats.HOUSEHOLD to (Color(0xFFE4E8D2) to Color(0xFF53621F)),
    Cats.TRAVEL to (Color(0xFFD2ECF9) to Color(0xFF17658F)),
    Cats.EDUCATION to (Color(0xFFECE3CE) to Color(0xFF715B1A)),
    Cats.INSURANCE to (Color(0xFFDBE6EB) to Color(0xFF365E73)),
    Cats.FAMILY to (Color(0xFFFFE1CF) to Color(0xFFAA4A16)),
    Cats.FEES to (Color(0xFFECE6DF) to Color(0xFF65513F)),
    Cats.OTHER to (Color(0xFFE9E7E2) to Color(0xFF59554E)),
    Cats.SETUP to (Color(0xFFE7DED2) to Color(0xFF66553F)),
    Cats.TRANSFER to (Color(0xFFE4E9F2) to Color(0xFF40587A)),
    Cats.INVESTMENT to (Color(0xFFD9F1E4) to Color(0xFF186246)),
    Cats.INCOME to (Color(0xFFD9F2D0) to Color(0xFF2A6A22)),
    Cats.REFUND to (Color(0xFFE2F0EA) to Color(0xFF206A58)),
)

fun categoryStyle(movement: Movement, category: String): CategoryStyle {
    val emoji = CategoryCatalog.emoji(movement, category)
    val colors = categoryColors[category]
        ?: when (movement) {
            Movement.TRANSFER -> categoryColors[Cats.TRANSFER]!!
            Movement.INVESTMENT -> categoryColors[Cats.INVESTMENT]!!
            Movement.INCOME -> categoryColors[Cats.INCOME]!!
            Movement.REFUND -> categoryColors[Cats.REFUND]!!
            Movement.ONE_TIME -> categoryColors[Cats.SETUP]!!
            Movement.EXPENSE -> categoryColors[Cats.OTHER]!!
        }
    return CategoryStyle(emoji, colors.first, colors.second)
}

/** Semantic colours that aren't part of the Material scheme. */
object ExtraColors {
    val CreditGreen = Color(0xFF1C7C52)
    val CreditGreenDark = Color(0xFF86D9AE)
    val WarningAmber = Color(0xFFB26A00)
    val WarningAmberDark = Color(0xFFF3BE72)
    val HeroStart = Color(0xFF0B3B2C)
    val HeroMid = Color(0xFF155C46)
    val HeroEnd = Color(0xFF1E7659)
    val HeroText = Color(0xFFFFFBF4)
    val HeroMuted = Color(0xFFC9E3D6)
    val HeroAmber = Color(0xFFF7BA58)
    val HeroCoral = Color(0xFFFFB39F)
    val HeroMint = Color(0xFF9FE8C5)
}

@Composable
fun creditColor(): Color = if (isSystemInDarkTheme()) ExtraColors.CreditGreenDark else ExtraColors.CreditGreen

@Composable
fun warningColor(): Color = if (isSystemInDarkTheme()) ExtraColors.WarningAmberDark else ExtraColors.WarningAmber
