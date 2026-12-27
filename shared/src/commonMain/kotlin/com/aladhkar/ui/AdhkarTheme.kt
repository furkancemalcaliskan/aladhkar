package com.aladhkar.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aladhkar.core.UserSettings
import com.aladhkar.resources.*
import com.aladhkar.ui.theme.colors.*
import org.jetbrains.compose.resources.Font

@Composable
internal expect fun platformDynamicColors(dark: Boolean): ColorScheme?

internal val LocalArabicFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
internal val LocalTranslationFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
internal val LocalUrduFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }
internal val LocalBengaliFont = staticCompositionLocalOf<FontFamily> { FontFamily.Serif }

@Composable
internal fun AdhkarTheme(scheme: ColorScheme, language: String, content: @Composable () -> Unit) {
    val appFont = FontFamily(
        Font(Res.font.google_sans_regular, FontWeight.Normal),
        Font(Res.font.google_sans_medium, FontWeight.Medium),
        Font(Res.font.google_sans_bold, FontWeight.Bold),
    )
    val arabic = FontFamily(
        Font(Res.font.kfgqpc_uthman_taha_naskh, FontWeight.Normal),
        Font(Res.font.kfgqpc_uthman_taha_naskh_bold, FontWeight.Bold),
    )
    val translation = FontFamily(
        Font(Res.font.lora_regular, FontWeight.Normal),
        Font(Res.font.lora_italic, FontWeight.Normal, FontStyle.Italic),
        Font(Res.font.lora_bold, FontWeight.Bold),
        Font(Res.font.lora_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )
    val bengali = FontFamily(
        Font(Res.font.noto_serif_bengali_regular),
        Font(Res.font.noto_serif_bengali_bold, FontWeight.Bold),
    )
    val uiFont = when (language) {
        "bn" -> bengali
        "ur" -> FontFamily.Default
        else -> appFont
    }
    CompositionLocalProvider(
        LocalArabicFont provides arabic,
        LocalTranslationFont provides translation,
        LocalUrduFont provides FontFamily(Font(Res.font.noto_nastaliq_urdu_regular)),
        LocalBengaliFont provides bengali,
    ) {
        MaterialTheme(colorScheme = scheme, typography = appTypography(uiFont), content = content)
    }
}

private val appColors = listOf(
    ThemeDefaultColors(), ThemeGreenColors(), ThemeRedColors(), ThemePurpleColors(),
    ThemeVioletColors(), ThemeYellowColors(), ThemeMonoColors(), ThemeClassicGreenColors(),
)
internal val appColorLabels = listOf(
    Label.FollowApp, Label.Emerald, Label.Red, Label.Purple, Label.Violet, Label.Yellow, Label.Mono, Label.Green,
)
internal val themeModeLabels = listOf(Label.SystemDefault, Label.Light, Label.Dark)
internal val readerPalettes = ReaderPalette.entries

internal fun appAccent(settings: UserSettings) =
    settings.appAccent.takeIf { it in appColors.indices } ?: if (settings.appTheme == 3) 1 else 0

internal fun appThemeMode(settings: UserSettings) = settings.appTheme.coerceIn(0, 3).let { if (it == 3) 1 else it }

internal fun appIsDark(settings: UserSettings, systemDark: Boolean) =
    appThemeMode(settings) == 2 || (appThemeMode(settings) == 0 && systemDark)

internal fun appPalette(accent: Int, dark: Boolean): ColorScheme {
    val colors = appColors.getOrElse(accent) { appColors.first() }
    return if (dark) colors.darkColors() else colors.lightColors()
}

internal fun readerPalette(id: Int): ReaderPalette = when (id) {
    1 -> ReaderPalette.PureLight
    2 -> ReaderPalette.Dark
    3 -> ReaderPalette.Sepia
    else -> readerPalettes.getOrElse(id - 4) { ReaderPalette.AppDefault }
}

internal fun ReaderPalette.preferenceId(): Int = when (this) {
    ReaderPalette.AppDefault -> 0
    ReaderPalette.PureLight -> 1
    ReaderPalette.Dark -> 2
    ReaderPalette.Sepia -> 3
    else -> ordinal + 4
}

private fun appTypography(appFontFamily: FontFamily): Typography {
    val defaults = Typography()

    return Typography(
        headlineLarge = defaults.headlineLarge.copy(fontFamily = appFontFamily),
        headlineMedium = defaults.headlineMedium.copy(fontFamily = appFontFamily),
        headlineSmall = defaults.headlineSmall.copy(fontFamily = appFontFamily),
        bodyLarge = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.sp
        ),
        titleSmall = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        labelLarge = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp
        ),
        labelSmall = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp
        ),
        displayLarge = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            letterSpacing = 0.sp
        ),
        displayMedium = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            letterSpacing = 0.sp
        ),
        displaySmall = TextStyle(
            fontFamily = appFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = 0.sp
        ),
    )
}


internal enum class ReaderPalette(
    val id: String,
    val label: Label,
    val colors: ColorScheme? = null,
) {
    AppDefault("default", Label.FollowApp),
    SoftLight(
        "softLight", Label.SoftLight,
        readerColors(0xFFF0F0F0, 0xFF3B3B3B, 0xFF7F3449, 0xFF2B725C),
    ),
    PureLight(
        "pureLight", Label.PureLight,
        readerColors(0xFFFFFFFF, 0xFF282828, 0xFF843652, 0xFF19584B),
    ),
    Sepia(
        "sepia", Label.Sepia,
        readerColors(0xFFFEF5E4, 0xFF19120A, 0xFF96483E, 0xFF164F3D),
    ),
    SageGreen(
        "sageGreen", Label.SageGreen,
        readerColors(0xFFDDE8D5, 0xFF29352B, 0xFF873C3E, 0xFF275B4B),
    ),
    Dark(
        "dark", Label.Dark,
        readerColors(0xFF161C23, 0xFFC1C8CF, 0xFFA792A5, 0xFFB69675),
    ),
    Galaxy(
        "galaxy", Label.Galaxy,
        readerColors(0xFF242636, 0xFFEDEFFB, 0xFFC77FA9, 0xFFA190D1),
    ),
    Sunset(
        "sunset", Label.Sunset,
        readerColors(0xFF11141C, 0xFFBBBEC0, 0xFFCB808B, 0xFFD7A088),
    ),
    AmberNight(
        "amberNight", Label.AmberNight,
        readerColors(0xFF242935, 0xFFC7CCCD, 0xFFE1B793, 0xFFD39390),
    ),
    ReverseSepia(
        "reverseSepia", Label.ReverseSepia,
        readerColors(0xFF261D16, 0xFFEBDDCA, 0xFFC98E63, 0xFFB85C4B),
    ),
    AmoledBlack(
        "amoledBlack", Label.AmoledBlack,
        readerColors(0xFF000000, 0xFFC9C5BB, 0xFFD99AA1, 0xFFA5C6AC),
    ),
    ;

    companion object {
        fun fromId(id: String): ReaderPalette = entries.firstOrNull { it.id == id } ?: AppDefault
    }
}

private fun readerColors(backgroundArgb: Long, textArgb: Long, primaryArgb: Long, secondaryArgb: Long): ColorScheme {
    val background = Color(backgroundArgb)
    val text = Color(textArgb)
    val primary = Color(primaryArgb)
    val secondary = Color(secondaryArgb)
    val isDark = background.luminance() < 0.179f
    val base = if (isDark) darkColorScheme() else lightColorScheme()

    return base.copy(
        primary = primary,
        onPrimary = contrastingText(primary),
        primaryContainer = lerp(background, primary, 0.16f),
        onPrimaryContainer = text,
        inversePrimary = background,
        secondary = secondary,
        onSecondary = contrastingText(secondary),
        secondaryContainer = lerp(background, secondary, 0.16f),
        onSecondaryContainer = text,
        tertiary = secondary,
        onTertiary = contrastingText(secondary),
        tertiaryContainer = lerp(background, secondary, 0.16f),
        onTertiaryContainer = text,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = lerp(background, text, 0.10f),
        onSurfaceVariant = text,
        surfaceTint = primary,
        inverseSurface = text,
        inverseOnSurface = background,
        outline = lerp(background, text, 0.55f),
        outlineVariant = lerp(background, text, 0.22f),
        surfaceDim = lerp(background, Color.Black, 0.08f),
        surfaceBright = lerp(background, Color.White, 0.05f),
        surfaceContainerLowest = background,
        surfaceContainerLow = lerp(background, text, 0.04f),
        surfaceContainer = lerp(background, text, 0.07f),
        surfaceContainerHigh = lerp(background, text, 0.10f),
        surfaceContainerHighest = lerp(background, text, 0.13f),
    )
}

private fun contrastingText(color: Color): Color =
    if (color.luminance() < 0.179f) Color.White else Color.Black
