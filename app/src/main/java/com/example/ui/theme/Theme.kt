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

@Immutable
data class LipiDeckColors(
    val deckBackground: Color,
    val keyFace: Color,
    val keyShadow: Color,
    val actionKeyFace: Color,
    val actionKeyShadow: Color,
    val keyText: Color,
    val keySecondaryText: Color,
    val banglaBadgeBg: Color,
    val banglaBadgeText: Color
)

private val LightDeckColors = LipiDeckColors(
    deckBackground = LightDeckBg,
    keyFace = LightKeyFace,
    keyShadow = LightKeyShadow,
    actionKeyFace = LightActionKeyFace,
    actionKeyShadow = LightActionKeyShadow,
    keyText = InkOnBg,
    keySecondaryText = InkMuted,
    banglaBadgeBg = TerracottaContainer,
    banglaBadgeText = TerracottaOnContainer
)

private val DarkDeckColors = LipiDeckColors(
    deckBackground = DarkDeckBg,
    keyFace = DarkKeyFace,
    keyShadow = DarkKeyShadow,
    actionKeyFace = DarkActionKeyFace,
    actionKeyShadow = DarkActionKeyShadow,
    keyText = OffWhiteOnBgDark,
    keySecondaryText = MutedOnDark,
    banglaBadgeBg = AmberContainerDark,
    banglaBadgeText = AmberOnContainerDark
)

val LocalLipiDeckColors = staticCompositionLocalOf { LightDeckColors }

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = TerracottaOnContainer,
    tertiary = SageTertiary,
    onTertiary = SageOnTertiary,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = SageOnContainer,
    background = AlabasterBg,
    onBackground = InkOnBg,
    surface = WarmSurface,
    onSurface = InkOnBg,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = HairlineOutline,
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight,
    onError = Color.White,
    onErrorContainer = Color(0xFF540D0D)
)

private val DarkColorScheme = darkColorScheme(
    primary = AquaPrimaryDark,
    onPrimary = AquaOnPrimaryDark,
    primaryContainer = AquaContainerDark,
    onPrimaryContainer = AquaOnContainerDark,
    secondary = AmberSecondaryDark,
    onSecondary = AmberOnSecondaryDark,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberOnContainerDark,
    tertiary = SageContainer,
    onTertiary = SageOnContainer,
    background = SlateBgDark,
    onBackground = OffWhiteOnBgDark,
    surface = SurfaceDark,
    onSurface = OffWhiteOnBgDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = MutedOnDark,
    outline = OutlineDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark,
    onError = Color(0xFF3E0B0B),
    onErrorContainer = Color(0xFFFCDAD8)
)

private val LipiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun LipiKeyboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val deckColors = if (darkTheme) DarkDeckColors else LightDeckColors

    CompositionLocalProvider(LocalLipiDeckColors provides deckColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LipiTypography,
            shapes = LipiShapes,
            content = content
        )
    }
}
