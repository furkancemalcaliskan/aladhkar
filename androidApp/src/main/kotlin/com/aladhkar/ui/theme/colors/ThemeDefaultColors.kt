package com.aladhkar.ui.theme.colors

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val brandGold = Color(0xFFE7AC64)
private val brandBrown = Color(0xFF221300)

class ThemeDefaultColors : BaseColors() {
    override fun lightColors(): ColorScheme = lightColorScheme(
        primary = Color(0xFF874D1C),
        onPrimary = Color.White,
        primaryContainer = brandGold,
        onPrimaryContainer = brandBrown,
        inversePrimary = brandGold,
        secondary = Color(0xFF74563F),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF4DDC5),
        onSecondaryContainer = Color(0xFF382515),
        tertiary = Color(0xFF65582F),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF0E3BB),
        onTertiaryContainer = Color(0xFF2E260C),
        background = Color(0xFFFAF2E8),
        onBackground = Color(0xFF302116),
        surface = Color(0xFFFFF8F0),
        onSurface = Color(0xFF302116),
        surfaceVariant = Color(0xFFF0DFCE),
        onSurfaceVariant = Color(0xFF624B38),
        surfaceDim = Color(0xFFEAD7C3),
        surfaceBright = Color(0xFFFFF8F0),
        surfaceContainerLowest = Color(0xFFFFFCF7),
        surfaceContainerLow = Color(0xFFFFF6EA),
        surfaceContainer = Color(0xFFF4E6D7),
        surfaceContainerHigh = Color(0xFFF0DFCE),
        surfaceContainerHighest = Color(0xFFECD9C5),
        surfaceTint = Color(0xFF874D1C),
        inverseSurface = Color(0xFF423125),
        inverseOnSurface = Color(0xFFFFEDE0),
        outline = Color(0xFF886C55),
        outlineVariant = Color(0xFFD7C0AA),
    )

    override fun darkColors(): ColorScheme = darkColorScheme(
        primary = brandGold,
        onPrimary = brandBrown,
        primaryContainer = Color(0xFF653D1A),
        onPrimaryContainer = Color(0xFFFFDDB7),
        inversePrimary = Color(0xFF874D1C),
        secondary = Color(0xFFDDC0A5),
        onSecondary = Color(0xFF402B1B),
        secondaryContainer = Color(0xFF513C2E),
        onSecondaryContainer = Color(0xFFF5DDC8),
        tertiary = Color(0xFFD6C48E),
        onTertiary = Color(0xFF383015),
        tertiaryContainer = Color(0xFF504525),
        onTertiaryContainer = Color(0xFFF1E1A9),
        background = Color(0xFF22170F),
        onBackground = Color(0xFFF2E4D7),
        surface = Color(0xFF291D14),
        onSurface = Color(0xFFF2E4D7),
        surfaceVariant = Color(0xFF473427),
        onSurfaceVariant = Color(0xFFD8C1AE),
        surfaceDim = Color(0xFF22170F),
        surfaceBright = Color(0xFF4D3A2C),
        surfaceContainerLowest = Color(0xFF1E140D),
        surfaceContainerLow = Color(0xFF2B1F16),
        surfaceContainer = Color(0xFF35271C),
        surfaceContainerHigh = Color(0xFF3E2F23),
        surfaceContainerHighest = Color(0xFF49382B),
        surfaceTint = brandGold,
        inverseSurface = Color(0xFFF2E4D7),
        inverseOnSurface = Color(0xFF3B2B1F),
        outline = Color(0xFFA68972),
        outlineVariant = Color(0xFF5E4838),
    )
}

internal class ThemeClassicGreenColors : BaseColors() {
    private val greenPalette = ThemeGreenColors()
    private val lightAccent = Color(0xFF223862)
    private val darkAccent = Color(0xFFADC6FF)

    override fun lightColors(): ColorScheme = greenPalette.lightColors().copy(
        primary = lightAccent,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD9E3FA),
        onPrimaryContainer = Color(0xFF112445),
        inversePrimary = darkAccent,
        surfaceTint = lightAccent,
    )

    override fun darkColors(): ColorScheme = greenPalette.darkColors().copy(
        primary = darkAccent,
        onPrimary = Color(0xFF132C55),
        primaryContainer = Color(0xFF334C77),
        onPrimaryContainer = Color(0xFFD9E3FA),
        inversePrimary = lightAccent,
        surfaceTint = darkAccent,
    )
}
