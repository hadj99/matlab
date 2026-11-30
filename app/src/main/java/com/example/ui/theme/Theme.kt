package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val BaseAmoledColorScheme = darkColorScheme(
    primary = CombatCrimson,
    onPrimary = Color.White,
    primaryContainer = CombatCrimsonContainer,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = StrikingCyan,
    onSecondary = Color(0xFF001F29),
    secondaryContainer = StrikingCyanContainer,
    onSecondaryContainer = Color(0xFFC8ECFF),
    tertiary = TacticalAmber,
    onTertiary = Color(0xFF261900),
    tertiaryContainer = TacticalAmberContainer,
    onTertiaryContainer = Color(0xFFFFE08D),
    background = AmoledBlack,
    onBackground = HighContrastText,
    surface = AmoledSurface,
    onSurface = HighContrastText,
    surfaceVariant = AmoledSurfaceContainer,
    onSurfaceVariant = MutedText,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledSurfaceLow,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceHigh,
    surfaceContainerHighest = Color(0xFF252A34),
    outline = AmoledOutline,
    outlineVariant = Color(0xFF1F242D),
    error = CombatCrimson,
    onError = Color.White
)

private val MatLabShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * Material You (Material 3) theme pinned to a true AMOLED black canvas (#000000 / #0A0A0A)
 * so Android 12+ devices get dynamic Material You accents while preserving OLED battery life.
 */
@Composable
fun MatLabTheme(
    useDynamicMaterialYou: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (useDynamicMaterialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamic = dynamicDarkColorScheme(context)
        BaseAmoledColorScheme.copy(
            primary = dynamic.primary,
            onPrimary = dynamic.onPrimary,
            primaryContainer = dynamic.primaryContainer,
            onPrimaryContainer = dynamic.onPrimaryContainer,
            secondary = dynamic.secondary,
            onSecondary = dynamic.onSecondary,
            secondaryContainer = dynamic.secondaryContainer,
            onSecondaryContainer = dynamic.onSecondaryContainer,
            tertiary = dynamic.tertiary,
            onTertiary = dynamic.onTertiary,
            tertiaryContainer = dynamic.tertiaryContainer,
            onTertiaryContainer = dynamic.onTertiaryContainer
        )
    } else {
        BaseAmoledColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MatLabTypography,
        shapes = MatLabShapes,
        content = content
    )
}
