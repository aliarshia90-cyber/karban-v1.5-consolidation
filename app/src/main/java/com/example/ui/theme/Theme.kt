package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppFontOption
import com.example.domain.model.AppVisualTheme
import com.example.domain.model.ThemeMode

@Immutable
data class KarbanThemeSpec(
    val visualTheme: AppVisualTheme,
    val isDark: Boolean,
    val cardRadius: Dp,
    val buttonRadius: Dp,
    val cardElevation: Dp,
    val cardBorderWidth: Dp,
    val sectionSpacing: Dp,
    val contentPadding: Dp,
    val usesPillNavigation: Boolean,
    val usesCompactDensity: Boolean
)

val LocalKarbanThemeSpec = staticCompositionLocalOf {
    KarbanThemeSpec(
        visualTheme = AppVisualTheme.MODERN_STUDIO,
        isDark = false,
        cardRadius = 20.dp,
        buttonRadius = 14.dp,
        cardElevation = 0.dp,
        cardBorderWidth = 1.dp,
        sectionSpacing = 14.dp,
        contentPadding = 16.dp,
        usesPillNavigation = true,
        usesCompactDensity = false
    )
}

@Composable
fun karbanCardBorder(): BorderStroke? {
    val spec = LocalKarbanThemeSpec.current
    return if (spec.cardBorderWidth > 0.dp) {
        BorderStroke(spec.cardBorderWidth, MaterialTheme.colorScheme.outlineVariant)
    } else null
}

@Composable
fun karbanCardElevation(): CardElevation {
    val spec = LocalKarbanThemeSpec.current
    return CardDefaults.cardElevation(defaultElevation = spec.cardElevation)
}

@Composable
fun karbanCardColors(containerColor: Color = MaterialTheme.colorScheme.surface): CardColors {
    return CardDefaults.cardColors(containerColor = containerColor)
}

// 1. Modern Studio (Default)
private val ModernStudioLight = lightColorScheme(
    primary = StudioIndigo600,
    onPrimary = Color.White,
    primaryContainer = StudioIndigo100,
    onPrimaryContainer = StudioInkPrimary,
    secondary = StudioTeal600,
    onSecondary = Color.White,
    secondaryContainer = StudioTeal100,
    onSecondaryContainer = Color(0xFF0F766E),
    tertiary = StudioIndigo500,
    onTertiary = Color.White,
    tertiaryContainer = StudioSurfaceAltLight,
    onTertiaryContainer = StudioInkPrimary,
    background = StudioCanvasLight,
    onBackground = StudioInkPrimary,
    surface = StudioSurfaceLight,
    onSurface = StudioInkPrimary,
    surfaceVariant = StudioSurfaceAltLight,
    onSurfaceVariant = StudioInkSecondary,
    outline = Color(0xFFCBD5E1),
    outlineVariant = StudioOutlineLight,
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val ModernStudioDark = darkColorScheme(
    primary = StudioIndigo400,
    onPrimary = Color(0xFF071529),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Turquoise400,
    onSecondary = Color(0xFF052925),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Turquoise100,
    tertiary = StudioIndigo400,
    onTertiary = Color(0xFF071529),
    tertiaryContainer = StudioSurfaceAltDark,
    onTertiaryContainer = Color(0xFFE2E8F0),
    background = StudioCanvasDark,
    onBackground = Color(0xFFF1F5F9),
    surface = StudioSurfaceDark,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = StudioSurfaceAltDark,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF3B4D6B),
    outlineVariant = StudioOutlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

// 2. Classic Navy (Preserved Karban classic palette)
private val KarbanLightColorScheme = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Navy100,
    onPrimaryContainer = Navy950,
    secondary = Turquoise600,
    onSecondary = Color.White,
    secondaryContainer = Turquoise100,
    onSecondaryContainer = Turquoise700,
    tertiary = Navy700,
    onTertiary = Color.White,
    tertiaryContainer = Navy50,
    onTertiaryContainer = Navy900,
    background = Color(0xFFF4F7FB),
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    outline = Slate300,
    outlineVariant = Slate200,
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val KarbanDarkColorScheme = darkColorScheme(
    primary = Turquoise400,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Navy100,
    secondary = Turquoise500,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Turquoise100,
    tertiary = Navy100,
    onTertiary = Navy950,
    background = Color(0xFF08121E),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF0F1E30),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF172A42),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

// 3. Warm Paper
private val WarmPaperLight = lightColorScheme(
    primary = PaperTerracotta,
    onPrimary = Color.White,
    primaryContainer = PaperTerracottaSoft,
    onPrimaryContainer = PaperInkPrimary,
    secondary = PaperSage,
    onSecondary = Color.White,
    secondaryContainer = PaperSageSoft,
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFF78350F),
    onTertiary = Color.White,
    tertiaryContainer = PaperSurfaceAltLight,
    onTertiaryContainer = PaperInkPrimary,
    background = PaperCanvasLight,
    onBackground = PaperInkPrimary,
    surface = PaperSurfaceLight,
    onSurface = PaperInkPrimary,
    surfaceVariant = PaperSurfaceAltLight,
    onSurfaceVariant = PaperInkSecondary,
    outline = Color(0xFFD6C7B2),
    outlineVariant = PaperOutlineLight,
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val WarmPaperDark = darkColorScheme(
    primary = PaperAmberLight,
    onPrimary = Color(0xFF281804),
    primaryContainer = Color(0xFF4A2E0B),
    onPrimaryContainer = PaperTerracottaSoft,
    secondary = PaperSageLight,
    onSecondary = Color(0xFF052E16),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = PaperSageSoft,
    tertiary = PaperAmberLight,
    onTertiary = Color(0xFF281804),
    tertiaryContainer = PaperSurfaceAltDark,
    onTertiaryContainer = Color(0xFFF5EFE6),
    background = PaperCanvasDark,
    onBackground = Color(0xFFF5EFE6),
    surface = PaperSurfaceDark,
    onSurface = Color(0xFFFAF5EE),
    surfaceVariant = PaperSurfaceAltDark,
    onSurfaceVariant = Color(0xFFD6CCBE),
    outline = Color(0xFF544839),
    outlineVariant = PaperOutlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

// 4. Compact Focus
private val CompactFocusLight = lightColorScheme(
    primary = FocusCyan600,
    onPrimary = Color.White,
    primaryContainer = FocusCyan100,
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = FocusEmerald600,
    onSecondary = Color.White,
    secondaryContainer = FocusEmerald100,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Slate700,
    onTertiary = Color.White,
    tertiaryContainer = FocusSurfaceAltLight,
    onTertiaryContainer = Slate900,
    background = FocusCanvasLight,
    onBackground = Slate900,
    surface = FocusSurfaceLight,
    onSurface = Slate900,
    surfaceVariant = FocusSurfaceAltLight,
    onSurfaceVariant = Slate700,
    outline = Color(0xFFB8C4D4),
    outlineVariant = FocusOutlineLight,
    error = StatusAbsence,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val CompactFocusDark = darkColorScheme(
    primary = FocusCyan400,
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = FocusCyan100,
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = FocusEmerald100,
    tertiary = Slate300,
    onTertiary = Slate900,
    tertiaryContainer = FocusSurfaceAltDark,
    onTertiaryContainer = Color(0xFFE2E8F0),
    background = FocusCanvasDark,
    onBackground = Color(0xFFE2E8F0),
    surface = FocusSurfaceDark,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = FocusSurfaceAltDark,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF3E4E6B),
    outlineVariant = FocusOutlineDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(durationMillis = 280)
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer")
    val background by animateColorAsState(target.background, spec, label = "background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "outlineVariant")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        outlineVariant = outlineVariant
    )
}

@Composable
fun KarbanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    visualTheme: AppVisualTheme = AppVisualTheme.MODERN_STUDIO,
    fontOption: AppFontOption = AppFontOption.IBM_PLEX,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val targetScheme = when (visualTheme) {
        AppVisualTheme.MODERN_STUDIO -> if (useDark) ModernStudioDark else ModernStudioLight
        AppVisualTheme.CLASSIC_NAVY -> if (useDark) KarbanDarkColorScheme else KarbanLightColorScheme
        AppVisualTheme.WARM_PAPER -> if (useDark) WarmPaperDark else WarmPaperLight
        AppVisualTheme.COMPACT_FOCUS -> if (useDark) CompactFocusDark else CompactFocusLight
    }
    val colorScheme = animatedColorScheme(targetScheme)

    val themeSpec = remember(visualTheme, useDark) {
        when (visualTheme) {
            AppVisualTheme.MODERN_STUDIO -> KarbanThemeSpec(
                visualTheme = visualTheme,
                isDark = useDark,
                cardRadius = 20.dp,
                buttonRadius = 14.dp,
                cardElevation = 0.dp,
                cardBorderWidth = 1.dp,
                sectionSpacing = 14.dp,
                contentPadding = 16.dp,
                usesPillNavigation = true,
                usesCompactDensity = false
            )
            AppVisualTheme.CLASSIC_NAVY -> KarbanThemeSpec(
                visualTheme = visualTheme,
                isDark = useDark,
                cardRadius = 22.dp,
                buttonRadius = 14.dp,
                cardElevation = 2.dp,
                cardBorderWidth = 0.dp,
                sectionSpacing = 16.dp,
                contentPadding = 16.dp,
                usesPillNavigation = false,
                usesCompactDensity = false
            )
            AppVisualTheme.WARM_PAPER -> KarbanThemeSpec(
                visualTheme = visualTheme,
                isDark = useDark,
                cardRadius = 12.dp,
                buttonRadius = 10.dp,
                cardElevation = 0.dp,
                cardBorderWidth = 1.2.dp,
                sectionSpacing = 14.dp,
                contentPadding = 16.dp,
                usesPillNavigation = false,
                usesCompactDensity = false
            )
            AppVisualTheme.COMPACT_FOCUS -> KarbanThemeSpec(
                visualTheme = visualTheme,
                isDark = useDark,
                cardRadius = 16.dp,
                buttonRadius = 24.dp,
                cardElevation = 1.dp,
                cardBorderWidth = 0.8.dp,
                sectionSpacing = 10.dp,
                contentPadding = 14.dp,
                usesPillNavigation = true,
                usesCompactDensity = true
            )
        }
    }

    val shapes = remember(themeSpec) {
        Shapes(
            extraSmall = RoundedCornerShape(8.dp),
            small = RoundedCornerShape(themeSpec.buttonRadius * 0.85f),
            medium = RoundedCornerShape(themeSpec.cardRadius * 0.85f),
            large = RoundedCornerShape(themeSpec.cardRadius),
            extraLarge = RoundedCornerShape(themeSpec.cardRadius + 6.dp)
        )
    }

    val typography = remember(fontOption) {
        buildKarbanTypography(fontOption.toFontFamily())
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalKarbanThemeSpec provides themeSpec
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
