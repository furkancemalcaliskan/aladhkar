package com.aladhkar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aladhkar.core.*
import com.aladhkar.resources.*
import kotlin.math.roundToInt

internal enum class SettingsPage(val title: Label) {
    AppLanguage(Label.AppLanguage), Themes(Label.Theme), TextSizes(Label.TextSizes), Content(Label.ChooseTranslation), About(Label.About);
}

private data class AppLanguage(val code: String, val label: Label, val native: String? = null)

private val appLanguages = listOf(
    AppLanguage("", Label.SystemDefault),
    AppLanguage("en", Label.EnglishLanguage, "English"),
    AppLanguage("ar", Label.ArabicLanguage, "العربية"),
    AppLanguage("tr", Label.TurkishLanguage, "Türkçe"),
    AppLanguage("bn", Label.BengaliLanguage, "বাংলা"),
    AppLanguage("fr", Label.FrenchLanguage, "Français"),
    AppLanguage("ur", Label.UrduLanguage, "اردو"),
)

internal fun contentLanguageName(code: String, languageName: (String) -> String) =
    appLanguages.firstOrNull { it.code == code }?.native ?: languageName(code)

@Composable
internal fun SettingsScreen(
    page: SettingsPage?, settings: UserSettings, t: (Label) -> String,
    canonical: Bundle, selected: Bundle, supportsDynamicColor: Boolean, languageName: (String) -> String,
    save: (UserSettings) -> Unit, open: (SettingsPage) -> Unit, onNote: (Footnote) -> Unit,
) {
    if (page == SettingsPage.AppLanguage) {
        AppLanguageSettings(settings.language, t) { save(settings.copy(language = it)) }
        return
    }

    var themeModeOpen by rememberSaveable { mutableStateOf(false) }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = appIsDark(settings, systemDark)
    val colors = MaterialTheme.colorScheme
    val readerColors = readerPalette(settings.readerTheme).colors ?: colors

    key(page) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (page == SettingsPage.Themes) 10.dp else 8.dp),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 16.dp, bottom = if (page == null) 150.dp else 24.dp),
        ) {
            when (page) {
                null -> {
                    item { CategoryLabel(t(Label.AppSettings)) }
                    item {
                        val selectedLanguage = appLanguages.firstOrNull { it.code == settings.language }
                        SettingsRow(t(Label.AppLanguage), selectedLanguage?.native ?: t(Label.SystemDefault), Res.drawable.dr_icon_language) {
                            open(SettingsPage.AppLanguage)
                        }
                    }
                    item {
                        SettingsRow(t(Label.Theme), t(themeModeLabels[appThemeMode(settings)]), Res.drawable.dr_icon_theme) {
                            open(SettingsPage.Themes)
                        }
                    }
                    item { CategoryLabel(t(Label.ReaderSettings)) }
                    item {
                        val sizeSummary = "${t(Label.Arabic)} ${settings.arabicSize * 5}% · " +
                            "${t(Label.Translation)} ${(settings.translationSize * 100.0 / 16).roundToInt()}%"
                        SettingsRow(t(Label.TextSizes), sizeSummary, Res.drawable.icon_font_size) { open(SettingsPage.TextSizes) }
                    }
                    item {
                        val translation = if (settings.contentLanguage == "ar") t(Label.NoTranslation)
                        else contentLanguageName(settings.contentLanguage, languageName)
                        SettingsRow(t(Label.Translation), translation, Res.drawable.ic_translations) { open(SettingsPage.Content) }
                    }
                    item { CategoryLabel("Al-Adhkar") }
                    item { SettingsRow(t(Label.About), icon = Res.drawable.dr_icon_info) { open(SettingsPage.About) } }
                }
                SettingsPage.Themes -> {
                    item { SettingsRow(t(Label.ThemeMode), t(themeModeLabels[appThemeMode(settings)])) { themeModeOpen = true } }
                    if (supportsDynamicColor) item {
                        DynamicColorRow(t(Label.DynamicColor), t(Label.DynamicColorDescription), settings.dynamicColor) {
                            save(settings.copy(dynamicColor = it))
                        }
                    }
                    if (!supportsDynamicColor || !settings.dynamicColor) {
                        item { CategoryLabel(t(Label.ThemeColors)) }
                        item {
                            val accent = appAccent(settings)
                            LazyRow(
                                state = rememberLazyListState(accent), modifier = Modifier.selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(appColorLabels.size) { index ->
                                    ThemePaletteCard(t(appColorLabels[index]), appPalette(index, dark), index == accent) {
                                        save(settings.copy(appAccent = index))
                                    }
                                }
                            }
                        }
                    }
                    item { CategoryLabel(t(Label.ReaderTheme)) }
                    item {
                        val current = readerPalette(settings.readerTheme)
                        LazyRow(
                            state = rememberLazyListState(readerPalettes.indexOf(current)), modifier = Modifier.selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(readerPalettes, key = { it.id }) { palette ->
                                ThemePaletteCard(t(palette.label), palette.colors ?: colors, palette == current) {
                                    save(settings.copy(readerTheme = palette.preferenceId()))
                                }
                            }
                        }
                    }
                    item {
                        SettingsReadingPreview(canonical, selected, settings, readerColors, t, onNote)
                    }
                }
                SettingsPage.TextSizes -> {
                    item {
                        TextSizeOption(t(Label.Arabic), settings.arabicSize, 20, 10..40) { save(settings.copy(arabicSize = it)) }
                        SettingsReadingPreview(canonical, selected, settings, readerColors, t, onNote, showTranslation = false)
                    }
                    item {
                        TextSizeOption(t(Label.Translation), settings.translationSize, 16, 8..32) { save(settings.copy(translationSize = it)) }
                        SettingsReadingPreview(canonical, selected, settings, readerColors, t, onNote, showArabic = false)
                    }
                }
                SettingsPage.AppLanguage, SettingsPage.Content, SettingsPage.About -> Unit
            }
        }
    }
    if (themeModeOpen) {
        ThemeModeSheet(settings, t, { themeModeOpen = false }) {
            save(settings.copy(appTheme = it, appAccent = appAccent(settings)))
        }
    }
}

@Composable
internal fun AppLanguageSettings(selected: String, t: (Label) -> String, select: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().imePadding()) {
        SearchField(query, { query = it }, t(Label.LanguageSearch), t(Label.Clear),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        val filter = query.trim()
        val languages = appLanguages.filter {
            t(it.label).contains(filter, ignoreCase = true) ||
                it.native.orEmpty().contains(filter, ignoreCase = true) || it.code.contains(filter, ignoreCase = true)
        }
        LazyColumn(
            modifier = Modifier.weight(1f).selectableGroup(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(languages, key = { it.code }) { language ->
                val active = language.code == selected
                val title = t(language.label)
                val color = if (active) colors.primary else colors.onSurface
                Row(
                    Modifier.fillMaxWidth().selectable(active, role = Role.RadioButton) { select(language.code) }
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        active, onClick = null, modifier = Modifier.size(20.dp),
                        colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.onSurfaceVariant.copy(alpha = 0.4f)),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.labelLarge, color = color)
                        language.native?.takeUnless { it == title }?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = color.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicColorRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsOptionText(title, subtitle, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, modifier = Modifier.padding(start = 16.dp).height(24.dp))
    }
}

@Composable
private fun SettingsReadingPreview(
    canonical: Bundle, selected: Bundle, settings: UserSettings, colors: ColorScheme,
    t: (Label) -> String, onNote: (Footnote) -> Unit, showArabic: Boolean = true, showTranslation: Boolean = true,
) {
    val translatedEntry = remember(selected) {
        selected.entries.firstOrNull { entry -> entry.paragraphs.any { it.role == "translation" } }
    }
    val original = remember(canonical, translatedEntry) {
        (canonical.entries.firstOrNull { it.id == translatedEntry?.id } ?: canonical.entries.firstOrNull())
            ?.paragraphs?.firstOrNull()
    }
    val translation = translatedEntry?.paragraphs?.firstOrNull { it.role == "translation" }
    val originalNotes = remember(canonical) { canonical.footnotes.associateBy { it.id } }
    val translatedNotes = remember(selected) { selected.footnotes.associateBy { it.id } }
    MaterialTheme(colorScheme = colors) {
        Surface(color = colors.background, contentColor = colors.onBackground, shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showArabic && original != null) ParagraphText(original, settings, originalNotes, onNote, "ar")
                if (showTranslation) {
                    if (translation != null) ParagraphText(translation, settings, translatedNotes, onNote, selected.language)
                    else Text(t(Label.SelectTranslation), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun TextSizeOption(title: String, value: Int, baseline: Int, range: IntRange, save: (Int) -> Unit) {
    val shownValue = value.coerceIn(range)
    CategoryLabel(title)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Slider(shownValue.toFloat(), { save(it.roundToInt()) }, modifier = Modifier.weight(1f),
            valueRange = range.first.toFloat()..range.last.toFloat(), steps = range.last - range.first - 1)
        Text("${(value * 100.0 / baseline).roundToInt()}%", style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 10.dp))
    }
}
