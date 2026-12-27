package com.aladhkar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aladhkar.core.*
import com.aladhkar.resources.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderScreen(
    section: Section, chapter: IndexedDuaChapter, catalog: DuaCatalogIndex, target: String?,
    selected: Bundle, settings: UserSettings, counts: Map<String, Int>,
    t: (Label) -> String, onBack: () -> Unit, onTranslation: () -> Unit, onSettings: () -> Unit,
    onLayout: () -> Unit, onChapter: (String) -> Unit, onDua: (IndexedDua) -> Unit, onPosition: (String) -> Unit,
    onNote: (Footnote) -> Unit, onReference: (SourceReference) -> Unit,
    onBookmark: (String) -> Unit, onCollection: (String) -> Unit, onCount: (String, Int) -> Unit,
) {
    val dailyPeriod = chapter.period
    val entries = chapter.duas
    if (entries.isEmpty()) return
    val sectionTitle = if (dailyPeriod == null && selected.language == "ar") {
        chapter.arabicTitle
    } else {
        chapter.localizedTitle(section, selected.language, t)
    }
    val translatedHeading = sectionTitle.takeIf {
        selected.language.substringBefore('-') != "ar" &&
            (dailyPeriod != null || selected.sections.any { it.id == chapter.source.id && it.title.isNotBlank() }) &&
            catalogSearchKey(it) != catalogSearchKey(chapter.arabicTitle)
    }
    val appColors = MaterialTheme.colorScheme
    val palette = readerPalette(settings.readerTheme)
    val readerColors = palette.colors ?: appColors
    val localEntries = remember(selected, dailyPeriod) {
        (dailyPeriod?.let(selected::dailyEntries) ?: selected.entries).associateBy { it.id }
    }
    val localNotes = remember(selected) { selected.footnotes.associateBy { it.id } }
    val initial = remember(entries, target) { entries.indexOfFirst { it.entry.id == target }.coerceAtLeast(0) }
    var index by rememberSaveable(section.id) { mutableIntStateOf(initial) }
    var openIndex by rememberSaveable(section.id) { mutableStateOf(false) }
    var pendingCountReset by remember(chapter.route) { mutableStateOf<Pair<String, Int>?>(null) }
    val requestCountReset: (String, Int) -> Unit = { key, amount -> pendingCountReset = key to amount }
    val reportPosition by rememberUpdatedState(onPosition)
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    val navigableSections = remember(catalog, chapter.category) {
        catalog.chapters.filter { it.category == chapter.category }
    }
    val sectionIndex = navigableSections.indexOf(chapter)
    val previousSection = navigableSections.getOrNull(sectionIndex - 1)
    val nextSection = navigableSections.getOrNull(sectionIndex + 1)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val backIcon = if (rtl) Res.drawable.ic_chevron_right else Res.drawable.ic_chevron_left
    val list = rememberLazyListState(index)
    val pager = rememberPagerState(initialPage = index) { entries.size }
    val visibleIndex = if (settings.readerHorizontal) pager.currentPage else index

    LaunchedEffect(settings.readerHorizontal, list, pager, entries) {
        if (settings.readerHorizontal) {
            pager.scrollToPage(index)
            snapshotFlow { pager.settledPage }.collect { at ->
                index = at
                entries.getOrNull(at)?.let { reportPosition(it.entry.id) }
            }
        } else {
            list.scrollToItem(index)
            snapshotFlow { list.firstVisibleItemIndex }.collect { at ->
                index = at.coerceIn(entries.indices)
                entries.getOrNull(index)?.let { reportPosition(it.entry.id) }
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            Column(Modifier.shadow(4.dp).background(appColors.surfaceContainer)) {
                CenterAlignedTopAppBar(
                    title = {
                        val titleStyle = MaterialTheme.typography.titleLarge
                        ReadingText(
                            selected.readerBookTitle(),
                            language = selected.language,
                            style = if (selected.language.substringBefore('-') == "ar") {
                                titleStyle.copy(fontSize = 24.sp, lineHeight = 33.sp)
                            } else titleStyle,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) { DesignIcon(backIcon, t(Label.Back)) }
                            IconButton(onClick = onTranslation) { DesignIcon(Res.drawable.ic_translations, t(Label.ContentLanguage)) }
                        }
                    },
                    actions = {
                        IconButton(onClick = onLayout) {
                            DesignIcon(if (settings.readerHorizontal) Res.drawable.ic_carousel_vertical else Res.drawable.ic_carousel_horizontal,
                                t(if (settings.readerHorizontal) Label.Vertical else Label.Horizontal))
                        }
                        IconButton(onClick = onSettings) { DesignIcon(Res.drawable.ic_settings, t(Label.Settings)) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = appColors.surfaceContainer, scrolledContainerColor = appColors.surfaceContainer),
                    scrollBehavior = scroll,
                )
                HorizontalDivider(color = appColors.outlineVariant.copy(alpha = 0.5f))
                Row(Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable { openIndex = true }
                    .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReadingText(
                        sectionTitle, Modifier.weight(1f), language = if (dailyPeriod == null) selected.language else "",
                        style = MaterialTheme.typography.labelMedium.copy(color = appColors.onSurfaceVariant),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    DuaReferenceText(entries.getOrNull(visibleIndex)?.reference.orEmpty(), MaterialTheme.typography.labelMedium)
                    DesignIcon(Res.drawable.ic_chevron_down, t(Label.Chapters), Modifier.size(16.dp))
                }
            }
        },
        bottomBar = {
            Column {
                val horizontal = settings.readerHorizontal
                if (horizontal) {
                    entries.getOrNull(visibleIndex)?.let { dua ->
                        MaterialTheme(colorScheme = readerColors) {
                            key(dua.readingKey) {
                                DuaRepetitionControls(dua, counts, t, onCount, requestCountReset, docked = true)
                            }
                        }
                    }
                }
                val previousDua = horizontal && visibleIndex > 0
                val nextDua = horizontal && visibleIndex < entries.lastIndex
                ReaderBottomNavigation(
                    previousLabel = t(if (previousDua || (horizontal && previousSection == null)) Label.PreviousDua else Label.PreviousSection),
                    nextLabel = t(if (nextDua || (horizontal && nextSection == null)) Label.NextDua else Label.NextSection),
                    previousEnabled = previousDua || previousSection != null,
                    nextEnabled = nextDua || nextSection != null,
                    onPrevious = {
                        if (previousDua) scope.launch { pager.animateScrollToPage(visibleIndex - 1) }
                        else previousSection?.let { onChapter(it.route) }
                    },
                    onNext = {
                        if (nextDua) scope.launch { pager.animateScrollToPage(visibleIndex + 1) }
                        else nextSection?.let { onChapter(it.route) }
                    },
                    topLabel = t(Label.Top),
                    onTop = if (horizontal) null else {
                        {
                            scope.launch {
                                list.animateScrollToItem(0)
                                scroll.state.heightOffset = 0f
                                scroll.state.contentOffset = 0f
                            }
                        }
                    },
                )
            }
        },
    ) { padding ->
        MaterialTheme(colorScheme = readerColors) {
            Surface(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), color = readerColors.background,
                contentColor = readerColors.onBackground) {
                val item: @Composable (IndexedDua) -> Unit = { dua ->
                    if (dua.number == 1) {
                        Column(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                ChapterHeadingText(
                                    chapter.arabicTitle, translatedHeading, selected.language, LocalContentColor.current,
                                )
                            }
                            section.introduction.forEach { paragraph ->
                                ParagraphText(paragraph, settings, localNotes, onNote, selected.language)
                            }
                        }
                    }
                    val original = dua.entry
                    val translation = localEntries[original.id]?.takeUnless { selected.language == "ar" }
                    val shared = translation?.sharedTranslationEntryId?.let(localEntries::get)
                    ReaderItem(
                        dua, translation, shared,
                        localNotes, selected.language, settings, t, onNote, onReference,
                        appColors, onBookmark, onCollection, counts, onCount, requestCountReset,
                        eveningTranslationMissing = dailyPeriod == DailyPeriod.Evening && selected.language != "ar" &&
                            translation?.paragraphs?.none { it.role == "translation" } != false,
                    )
                }
                if (settings.readerHorizontal) {
                    HorizontalPager(pager, key = { entries[it].readingKey }, modifier = Modifier.fillMaxSize()) { page ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            item(entries[page])
                        }
                    }
                } else {
                    LazyColumn(state = list) {
                        items(entries, key = { it.readingKey }) { row ->
                            item(row)
                            if (row.number < entries.size) {
                                HorizontalDivider(color = readerColors.outline.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
    pendingCountReset?.let { (key, amount) ->
        AlertDialog(
            onDismissRequest = { pendingCountReset = null },
            title = { Text(t(Label.ConfirmCounterReset)) },
            text = { Text(t(Label.CurrentRepetitionCount).replace("%d", amount.toString())) },
            confirmButton = {
                TextButton(onClick = {
                    pendingCountReset = null
                    onCount(key, 0)
                }) { Text(t(Label.Reset)) }
            },
            dismissButton = { TextButton(onClick = { pendingCountReset = null }) { Text(t(Label.Cancel)) } },
        )
    }
    if (openIndex) {
        DuaIndexSheet(catalog, chapter, entries.getOrElse(visibleIndex) { entries.first() }, selected, t,
            onDismiss = { openIndex = false }) { dua ->
            openIndex = false
            if (dua.route != chapter.route) {
                onDua(dua)
            } else {
                scope.launch {
                    val destination = dua.number - 1
                    if (settings.readerHorizontal) pager.scrollToPage(destination) else list.scrollToItem(destination)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderItem(
    dua: IndexedDua, translation: Supplication?, shared: Supplication?,
    localNotes: Map<String, Footnote>, contentLanguage: String,
    settings: UserSettings, t: (Label) -> String, onNote: (Footnote) -> Unit, onReference: (SourceReference) -> Unit,
    appColors: ColorScheme, onBookmark: (String) -> Unit,
    onCollection: (String) -> Unit, counts: Map<String, Int>,
    onCount: (String, Int) -> Unit, onResetRequest: (String, Int) -> Unit, eveningTranslationMissing: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    val original = dua.entry
    var menu by remember { mutableStateOf(false) }
    var references by remember { mutableStateOf(false) }
    val translated = remember(translation, shared) {
        (translation?.readingParagraphs().orEmpty() + shared?.readingParagraphs().orEmpty())
            .filter { it.role != "original" }
    }
    val showsTranslation = translated.any {
        it.role == "translation" && it.text.isNotBlank()
    }
    val originalText = remember(original, showsTranslation) {
        original.readingParagraphs().flatMap { it.arabicDisplayBlocks(showsTranslation) }
    }
    val translatedReferences = translation?.references.orEmpty() + shared?.references.orEmpty()
    val refs = original.references + translatedReferences
    fun openInlineNote(note: Footnote, sourceReferences: List<SourceReference>) {
        val reference = sourceReferences.filter { it.noteId == note.id }.verifiedQuranReferences().singleOrNull()
        if (reference == null) onNote(note) else onReference(reference)
    }
    val bookmarked = dua.readingKey in settings.bookmarks

    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box {
                ReaderAction(Res.drawable.ic_ellipsis_vertical, t(Label.Options)) { menu = true }
                MaterialTheme(colorScheme = appColors) {
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(t(Label.Copy)) },
                            leadingIcon = { DesignIcon(Res.drawable.icon_copy) },
                            onClick = {
                                menu = false
                                val body = (original.readingParagraphs() + translated).joinToString("\n\n") { it.text }
                                clipboard.setText(AnnotatedString(dua.reference + "\n\n" + body))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(t(if (bookmarked) Label.ViewBookmark else Label.Bookmark)) },
                            leadingIcon = { DesignIcon(if (bookmarked) Res.drawable.ic_bookmark_check else Res.drawable.ic_bookmark) },
                            onClick = { menu = false; onBookmark(dua.readingKey) },
                        )
                        DropdownMenuItem(text = { Text(t(Label.Collections)) },
                            leadingIcon = { DesignIcon(Res.drawable.ic_library) },
                            onClick = { menu = false; onCollection(dua.readingKey) })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Surface(onClick = { references = true }, shape = MaterialTheme.shapes.small, color = colors.surfaceContainer) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    DuaReferenceText(dua.reference, MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                    DesignIcon(Res.drawable.ic_chevron_down, t(Label.Notes), Modifier.size(14.dp))
                }
            }
        }

        SelectionContainer {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                originalText.forEach { paragraph ->
                    ParagraphText(
                        paragraph, settings, emptyMap(), onNote, "ar",
                        collapseLong = !settings.readerHorizontal,
                        expandLabel = t(Label.Expand),
                        collapseLabel = t(Label.Collapse),
                    )
                }
                translated.forEach { paragraph ->
                    ParagraphText(
                        paragraph, settings, localNotes, { openInlineNote(it, translatedReferences) }, contentLanguage,
                        collapseLong = !settings.readerHorizontal,
                        expandLabel = t(Label.Expand),
                        collapseLabel = t(Label.Collapse),
                    )
                }
                if (eveningTranslationMissing) Text(t(Label.EveningTranslationUnavailable), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (!settings.readerHorizontal) DuaRepetitionControls(dua, counts, t, onCount, onResetRequest)
    }
    if (references) MaterialTheme(colorScheme = appColors) {
        val noteList = translated.flatMap { paragraph ->
            paragraph.noteMarkers.mapNotNull { localNotes[it.noteId] }
        }.distinct()
        ModalBottomSheet(onDismissRequest = { references = false }, containerColor = appColors.background) {
            CategoryLabel("${t(Label.Notes)} · ${dua.reference}")
            LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(noteList) { note ->
                    SettingsRow(note.text, readingLanguage = contentLanguage) { references = false; onNote(note) }
                }
                val links = refs.verifiedQuranReferences()
                items(links) { ref ->
                    SettingsRow("${t(Label.Quran)} · ${ref.quranLocation()}") {
                        references = false
                        onReference(ref)
                    }
                }
                if (noteList.isEmpty() && links.isEmpty()) item { Text(t(Label.Empty), Modifier.padding(12.dp)) }
            }
        }
    }
}

@Composable
private fun ReaderAction(icon: org.jetbrains.compose.resources.DrawableResource, label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = onClick, modifier = Modifier.size(32.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = colors.surfaceContainer,
            contentColor = colors.onSurface,
        )) { DesignIcon(icon, label, Modifier.size(20.dp)) }
}

private val arabicScript = Regex(
    "[\u0600-\u06FF\u0750-\u077F\u0870-\u08FF\uFB50-\uFDFF\uFE70-\uFEFC]+",
)
private val otherArabicScriptLanguages = setOf("fa", "ur", "ps", "sd", "ug", "ckb", "ks", "bal", "pa-arab")

private data class ReadingScript(val arabic: Boolean, val inlineArabic: List<IntRange> = emptyList())

private fun readingScript(text: String, language: String, original: Boolean = false): ReadingScript {
    if (original) return ReadingScript(arabic = true)
    // Keep the translation font for languages that also use the Arabic script.
    if (language in otherArabicScriptLanguages || language.substringBefore('-') in otherArabicScriptLanguages) {
        return ReadingScript(arabic = false)
    }
    val ranges = arabicScript.findAll(text)
        .filter { it.value.any(Char::isLetter) }
        .map { it.range }
        .toList()
    val onlyArabic = ranges.isNotEmpty() && arabicScript.replace(text, "").none(Char::isLetter)
    return ReadingScript(onlyArabic, if (onlyArabic) emptyList() else ranges)
}

@Composable
private fun TextStyle.forReading(script: ReadingScript, rtl: Boolean): TextStyle = when {
    script.arabic -> copy(
        color = MaterialTheme.colorScheme.primary,
        fontFamily = LocalArabicFont.current,
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
        letterSpacing = 0.sp,
    )
    else -> copy(
        textAlign = if (script.inlineArabic.isNotEmpty()) TextAlign.Center else textAlign,
        textDirection = if (rtl) TextDirection.Rtl else textDirection,
    )
}

private fun readingText(
    text: String,
    script: ReadingScript,
    arabicStyle: SpanStyle,
    noteStyle: SpanStyle,
    markers: List<NoteMarker> = emptyList(),
    salawatColor: Color? = null,
): AnnotatedString = buildAnnotatedString {
    append(text)
    for (range in script.inlineArabic) addStyle(arabicStyle, range.first, range.last + 1)
    if (salawatColor != null) {
        val salawatStyle = SpanStyle(color = salawatColor)
        text.forEachIndexed { index, char ->
            if (char == 'ﷺ') addStyle(salawatStyle, index, index + 1)
        }
    }
    var previousEnd = 0
    for (marker in markers.sortedBy { it.startUtf16 }) {
        val start = marker.startUtf16
        val end = marker.endUtf16
        if (start < previousEnd || end <= start || end > text.length) continue
        addStyle(noteStyle, start, end)
        addStringAnnotation("note", marker.noteId, start, end)
        previousEnd = end
    }
}

@Composable
internal fun ReadingText(
    text: String,
    modifier: Modifier = Modifier,
    language: String = "",
    style: TextStyle = LocalTextStyle.current,
    rtl: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    salawatColor: Color? = null,
) {
    val script = remember(text, language) { readingScript(text, language) }
    val font = LocalArabicFont.current
    val accent = MaterialTheme.colorScheme.primary
    val styled = remember(text, script, font, accent, salawatColor) {
        readingText(
            text, script, SpanStyle(color = accent, fontFamily = font, letterSpacing = 0.sp), SpanStyle(),
            salawatColor = salawatColor,
        )
    }
    Text(styled, modifier, style = style.forReading(script, rtl), maxLines = maxLines, overflow = overflow)
}

@Composable
internal fun ParagraphText(
    paragraph: Paragraph, settings: UserSettings, notes: Map<String, Footnote>, onNote: (Footnote) -> Unit,
    language: String = "", collapseLong: Boolean = false, expandLabel: String? = null, collapseLabel: String? = null,
) {
    val script = remember(paragraph, language) { readingScript(paragraph.text, language, paragraph.role == "original") }
    val size = if (script.arabic) settings.arabicSize else settings.translationSize
    val style = MaterialTheme.typography.bodyLarge.copy(
        color = MaterialTheme.colorScheme.onBackground, fontSize = size.sp,
        lineHeight = (size * when { script.arabic -> 1.8; language == "ur" -> 2.5; else -> 1.5 }).sp,
        fontFamily = when (language) {
            "ur" -> LocalUrduFont.current
            "bn" -> LocalBengaliFont.current
            else -> LocalTranslationFont.current
        },
        textDirection = TextDirection.Content,
        lineHeightStyle = if (script.arabic) LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both,
            LineHeightStyle.Mode.Tight) else null,
    ).forReading(script, paragraph.direction == "rtl")
    val font = LocalArabicFont.current
    val accent = MaterialTheme.colorScheme.primary
    val annotated = remember(paragraph, script, font, accent) {
        readingText(
            paragraph.text, script, SpanStyle(color = accent, fontFamily = font, letterSpacing = 0.sp),
            SpanStyle(color = accent, fontWeight = FontWeight.Bold),
            paragraph.noteMarkers,
        )
    }
    var expanded by rememberSaveable(paragraph.sourceAnchor, paragraph.text) { mutableStateOf(false) }
    var overflow by remember(paragraph.text, style) { mutableStateOf(false) }
    val maxLines = if (collapseLong && !expanded) 15 else Int.MAX_VALUE
    val onLayout: (TextLayoutResult) -> Unit = { layout ->
        if (collapseLong && !expanded) overflow = layout.hasVisualOverflow
    }
    Column(Modifier.fillMaxWidth()) {
        if (paragraph.noteMarkers.isEmpty()) {
            Text(annotated, modifier = Modifier.fillMaxWidth(), style = style,
                maxLines = maxLines, overflow = TextOverflow.Ellipsis, onTextLayout = onLayout)
        } else {
            @Suppress("DEPRECATION")
            ClickableText(annotated, modifier = Modifier.fillMaxWidth(), style = style,
                maxLines = maxLines, overflow = TextOverflow.Ellipsis, onTextLayout = onLayout) { offset ->
                annotated.getStringAnnotations("note", offset, offset).firstOrNull()?.let { notes[it.item]?.let(onNote) }
            }
        }
        if (collapseLong && (overflow || expanded)) {
            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                DesignIcon(Res.drawable.ic_chevron_down, if (expanded) collapseLabel else expandLabel,
                    Modifier.rotate(if (expanded) 180f else 0f))
            }
        }
    }
}

private val printedNumber = Regex("""^\s*([0-9٠-٩۰-۹]+)\s*(?:[-–—.:：ـ]\s*|(?=["“«]))(?:\([0-9٠-٩۰-۹]+(?:/[0-9٠-٩۰-۹]+)?\)\s*)?""")

internal fun Supplication.readingParagraphs(): List<Paragraph> {
    val index = paragraphs.indexOfFirst { paragraph ->
        val match = printedNumber.find(paragraph.text) ?: return@indexOfFirst false
        match.groupValues[1].map { it.digitToInt() }.joinToString("") == sourceNumber
    }
    if (index < 0) return paragraphs
    val paragraph = paragraphs[index]
    val offset = printedNumber.find(paragraph.text)?.value?.length ?: return paragraphs
    if (offset == paragraph.text.length || paragraph.noteMarkers.any { it.startUtf16 < offset }) return paragraphs
    val trimmed = paragraph.copy(
        text = paragraph.text.substring(offset),
        noteMarkers = paragraph.noteMarkers.map { it.copy(startUtf16 = it.startUtf16 - offset, endUtf16 = it.endUtf16 - offset) },
    )
    return paragraphs.toMutableList().apply { this[index] = trimmed }
}
