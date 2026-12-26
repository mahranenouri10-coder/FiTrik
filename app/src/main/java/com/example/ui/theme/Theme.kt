package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = AzurePrimary,
    onPrimary = Color.White,
    primaryContainer = AzureContainer,
    onPrimaryContainer = OnAzureContainer,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = OasisTertiary,
    onTertiary = Color.White,
    tertiaryContainer = OasisContainer,
    onTertiaryContainer = OnOasisContainer,
    background = JasmineBackground,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceTintSoft,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = SurfaceWhite,
    surfaceContainerLow = Color(0xFFF3F6F9),
    surfaceContainer = SurfaceTintSoft,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDCE5EC),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColors = darkColorScheme(
    primary = AzurePrimaryDark,
    onPrimary = OnAzureDark,
    primaryContainer = AzureContainerDark,
    onPrimaryContainer = AzureContainer,
    secondary = TerracottaDark,
    onSecondary = OnTerracottaDark,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = TerracottaContainer,
    tertiary = OasisDark,
    onTertiary = OnOasisDark,
    tertiaryContainer = OasisContainerDark,
    onTertiaryContainer = OasisContainer,
    background = NightBackground,
    onBackground = InkOnDark,
    surface = NightSurface,
    onSurface = InkOnDark,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = InkOnDarkMuted,
    surfaceContainerLowest = NightBackground,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceVariant,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B4359),
    outline = OutlineDark,
    outlineVariant = Color(0xFF243647),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

val FiTriqShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FiTriqTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = fiTriqTypography(isArabic = isArabic),
        shapes = FiTriqShapes,
        content = content
    )
}
