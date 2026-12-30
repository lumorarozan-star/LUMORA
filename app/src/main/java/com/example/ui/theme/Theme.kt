package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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

private val LumoraLightColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFDCE4F2),
    onPrimaryContainer = DeepNavy,
    secondary = DeepBurnishedGold,
    onSecondary = PureWhite,
    secondaryContainer = GoldTintLight,
    onSecondaryContainer = Color(0xFF4A3608),
    tertiary = Color(0xFF1A5E47),
    onTertiary = PureWhite,
    tertiaryContainer = ReviewApprovedBgLight,
    onTertiaryContainer = ReviewApprovedFgLight,
    background = IvoryPaper,
    onBackground = InkCharcoal,
    surface = PureWhite,
    onSurface = InkCharcoal,
    surfaceVariant = SoftWarmGrey,
    onSurfaceVariant = MutedSlate,
    outline = SoftBorder,
    outlineVariant = Color(0xFFEAE6DC),
    error = ReviewRejectedFgLight,
    onError = PureWhite,
    errorContainer = ReviewRejectedBgLight,
    onErrorContainer = ReviewRejectedFgLight,
)

private val LumoraDarkColorScheme = darkColorScheme(
    primary = BrightGold,
    onPrimary = ObsidianBlack,
    primaryContainer = ElevatedNavy,
    onPrimaryContainer = SoftIceText,
    secondary = IlluminatedGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = GoldTintDark,
    onSecondaryContainer = BrightGold,
    tertiary = ReviewApprovedFgDark,
    onTertiary = Color(0xFF062519),
    tertiaryContainer = ReviewApprovedBgDark,
    onTertiaryContainer = ReviewApprovedFgDark,
    background = ObsidianBlack,
    onBackground = SoftIceText,
    surface = MidnightNavy,
    onSurface = SoftIceText,
    surfaceVariant = ElevatedNavy,
    onSurfaceVariant = MutedIceText,
    outline = NavyOutline,
    outlineVariant = Color(0xFF1A2B47),
    error = ReviewRejectedFgDark,
    onError = ObsidianBlack,
    errorContainer = ReviewRejectedBgDark,
    onErrorContainer = ReviewRejectedFgDark,
)

val LumoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Immutable
data class LumoraExtraColors(
    val isDark: Boolean,
    val goldAccent: Color,
    val goldSubtleBg: Color,
    val approvedBg: Color,
    val approvedFg: Color,
    val conditionalBg: Color,
    val conditionalFg: Color,
    val rejectedBg: Color,
    val rejectedFg: Color,
    val pendingBg: Color,
    val pendingFg: Color,
    val navySurface: Color,
    val cardElevated: Color,
)

val LocalLumoraColors = staticCompositionLocalOf {
    LumoraExtraColors(
        isDark = false,
        goldAccent = IlluminatedGold,
        goldSubtleBg = GoldTintLight,
        approvedBg = ReviewApprovedBgLight,
        approvedFg = ReviewApprovedFgLight,
        conditionalBg = ReviewConditionalBgLight,
        conditionalFg = ReviewConditionalFgLight,
        rejectedBg = ReviewRejectedBgLight,
        rejectedFg = ReviewRejectedFgLight,
        pendingBg = ReviewPendingBgLight,
        pendingFg = ReviewPendingFgLight,
        navySurface = DeepNavy,
        cardElevated = PureWhite,
    )
}

@Composable
fun LumoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LumoraDarkColorScheme else LumoraLightColorScheme
    val extras = if (darkTheme) {
        LumoraExtraColors(
            isDark = true,
            goldAccent = BrightGold,
            goldSubtleBg = GoldTintDark,
            approvedBg = ReviewApprovedBgDark,
            approvedFg = ReviewApprovedFgDark,
            conditionalBg = ReviewConditionalBgDark,
            conditionalFg = ReviewConditionalFgDark,
            rejectedBg = ReviewRejectedBgDark,
            rejectedFg = ReviewRejectedFgDark,
            pendingBg = ReviewPendingBgDark,
            pendingFg = ReviewPendingFgDark,
            navySurface = DeepNavy,
            cardElevated = ElevatedNavy,
        )
    } else {
        LumoraExtraColors(
            isDark = false,
            goldAccent = IlluminatedGold,
            goldSubtleBg = GoldTintLight,
            approvedBg = ReviewApprovedBgLight,
            approvedFg = ReviewApprovedFgLight,
            conditionalBg = ReviewConditionalBgLight,
            conditionalFg = ReviewConditionalFgLight,
            rejectedBg = ReviewRejectedBgLight,
            rejectedFg = ReviewRejectedFgLight,
            pendingBg = ReviewPendingBgLight,
            pendingFg = ReviewPendingFgLight,
            navySurface = DeepNavy,
            cardElevated = PureWhite,
        )
    }

    CompositionLocalProvider(LocalLumoraColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumoraTypography,
            shapes = LumoraShapes,
            content = content
        )
    }
}
