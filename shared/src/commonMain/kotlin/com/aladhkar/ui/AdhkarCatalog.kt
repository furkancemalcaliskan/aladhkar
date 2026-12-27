package com.aladhkar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.aladhkar.core.*
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlinx.coroutines.launch

private val printedSectionNumber = Regex("""^\s*[0-9٠-٩۰-۹]+\s*[-–—.:：ـ]\s*""")

internal fun Section.displayTitle(): String =
    if (sourceNumber.isEmpty()) title else title.replaceFirst(printedSectionNumber, "").ifBlank { title }

private val titleWord = Regex("""\p{L}[\p{L}\p{M}'’]*""")

internal fun Section.localizedCatalogTitle(language: String): String {
    val heading = displayTitle().trimEnd().trimEnd(':', '：').trimEnd()
    val turkishCasing = language == "tr" || language == "az"
    return titleWord.replace(heading) { word ->
        val lowercase = if (turkishCasing) word.value.replace('I', 'ı').replace('İ', 'i').lowercase()
        else word.value.lowercase()
        lowercase.replaceFirstChar { if (turkishCasing && it == 'i') "İ" else it.titlecase() }
    }
}

private val homeTabs = listOf(Label.Introduction, Label.DailyAdhkar, Label.Topics, Label.Favorites)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DuaCatalog(
    selected: Bundle, catalog: DuaCatalogIndex, t: (Label) -> String, favoriteIds: List<String>,
    onFavoriteChange: (String, Boolean) -> Unit,
    openSection: (String) -> Unit, openArticle: (OpeningArticle) -> Unit, openSearch: () -> Unit, about: () -> Unit,
) {
    val localSections = remember(selected) { selected.sections.associateBy { it.id } }
    val daily = remember(catalog) { catalog.chapters.filter { it.category == DuaCategory.Daily } }
    val general = remember(catalog) {
        catalog.chapters.filter { it.category == DuaCategory.General }
    }
    val favoriteChapters = remember(catalog, favoriteIds) {
        favoriteIds.mapNotNull(catalog::chapter).filter { it.category == DuaCategory.General }
    }
    val favoriteRoutes = remember(favoriteChapters) { favoriteChapters.map { it.route }.toSet() }
    var pendingRemoval by rememberSaveable { mutableStateOf<String?>(null) }
    val tabs = rememberPagerState { homeTabs.size }
    val scope = rememberCoroutineScope()
    val offset = with(LocalDensity.current) { -77.dp.toPx() }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = rememberTopAppBarState(initialHeightOffsetLimit = offset), snapAnimationSpec = null,
    )
    val colors = MaterialTheme.colorScheme
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            val fraction = scroll.state.collapsedFraction
            Surface(color = colors.surfaceContainer, shadowElevation = 2.dp) {
                Column(Modifier.windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )) {
                    Column(
                        Modifier.fillMaxWidth().padding(
                            start = 24.dp, end = 24.dp, top = lerp(20.dp, 4.dp, fraction),
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            painterResource(Res.drawable.adhkar_calligraphy), contentDescription = null,
                            modifier = Modifier.size(lerp(92.dp, 38.dp, fraction)), tint = colors.primary,
                        )
                        Text(
                            t(Label.HomeSubtitle), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 420.dp).padding(top = lerp(10.dp, 4.dp, fraction)),
                        )
                        TextButton(onClick = about) {
                            DesignIcon(Res.drawable.dr_icon_info, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(t(Label.Source))
                        }
                    }
                    SecondaryTabRow(selectedTabIndex = tabs.currentPage, containerColor = colors.surfaceContainer) {
                        homeTabs.forEachIndexed { index, label ->
                            Tab(
                                selected = index == tabs.currentPage,
                                onClick = { scope.launch { tabs.animateScrollToPage(index) } },
                                modifier = Modifier.heightIn(min = 48.dp),
                                selectedContentColor = colors.primary, unselectedContentColor = colors.onSurfaceVariant,
                            ) {
                                Text(t(label), Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            SmallFloatingActionButton(
                onClick = openSearch, modifier = Modifier.size(48.dp),
                containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
            ) { DesignIcon(Res.drawable.dr_icon_search, t(Label.GlobalSearch)) }
        },
    ) { padding ->
        HorizontalPager(tabs, modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) { page ->
            val tab = homeTabs[page]
            if (tab == Label.Favorites && favoriteChapters.isEmpty()) {
                EmptyFavorites(t(Label.NoFavoriteChapters))
                return@HorizontalPager
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(288.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
            ) {
                when (tab) {
                    Label.Introduction -> item(span = { GridItemSpan(maxLineSpan) }) {
                        OpeningCards(t, openArticle)
                    }
                    Label.DailyAdhkar -> items(daily, key = { it.route }) { chapter ->
                        val artwork = if (chapter.period == DailyPeriod.Morning) Res.drawable.col_sun else Res.drawable.col_moon_star
                        ChapterCard(
                            arabic = chapter.arabicTitle,
                            title = chapter.localizedTitle(null, selected.language, t).takeUnless {
                                catalogSearchKey(it) == catalogSearchKey(chapter.arabicTitle)
                            },
                            number = chapter.number,
                            onClick = { openSection(chapter.route) },
                            artwork = artwork,
                            minHeight = 144.dp,
                            useTextColorForSalawat = true,
                        )
                    }
                    Label.Topics, Label.Favorites -> {
                        val chapters = if (tab == Label.Favorites) favoriteChapters else general
                        items(chapters, key = { it.route }) { chapter ->
                            val favorite = chapter.route in favoriteRoutes
                            ChapterCard(
                                arabic = chapter.arabicTitle,
                                title = chapter.localizedTitle(localSections[chapter.source.id], selected.language, t)
                                    .takeUnless { selected.language == "ar" },
                                number = chapter.number,
                                onClick = { openSection(chapter.route) },
                                titleLanguage = selected.language,
                                useTextColorForSalawat = true,
                                favorite = favorite,
                                favoriteActionLabel = t(if (favorite) Label.RemoveFromFavorites else Label.AddToFavorites),
                                onToggleFavorite = {
                                    if (tab == Label.Favorites) pendingRemoval = chapter.route
                                    else onFavoriteChange(chapter.route, !favorite)
                                },
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    val removal = pendingRemoval?.let(catalog::chapter)
    if (removal != null) {
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text(t(Label.RemoveFromFavorites)) },
            text = {
                ReadingText(
                    removal.localizedTitle(localSections[removal.source.id], selected.language, t),
                    language = selected.language,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoval = null
                        onFavoriteChange(removal.route, false)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text(t(Label.Remove)) }
            },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text(t(Label.Cancel)) } },
        )
    }
}

@Composable
private fun EmptyFavorites(message: String) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painterResource(Res.drawable.icon_star_outlined), contentDescription = null,
                modifier = Modifier.size(56.dp), tint = colors.onSurfaceVariant,
            )
            Text(message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun OpeningCards(t: (Label) -> String, openArticle: (OpeningArticle) -> Unit) {
    Layout(content = {
        for (article in OpeningArticle.entries) {
            val artwork = when (article) {
                OpeningArticle.Preface -> Res.drawable.ic_book_open_text
                OpeningArticle.DhikrMerit, OpeningArticle.DhikrFormsMerit -> Res.drawable.col_star
                OpeningArticle.Repentance -> Res.drawable.ic_repeat
                OpeningArticle.ProphetsTasbih -> Res.drawable.muhammad_pbuh
                OpeningArticle.GoodManners -> Res.drawable.col_heart
            }
            ChapterCard(
                arabic = "",
                title = t(article.title),
                number = "",
                onClick = { openArticle(article) },
                artwork = artwork,
                useTextColorForSalawat = true,
            )
        }
    }) { cards, constraints ->
        val width = constraints.maxWidth
        val gap = 12.dp.roundToPx()
        val cardWidth = (width - gap).coerceAtLeast(0) / 2
        val cardHeight = cards.maxOf { it.minIntrinsicHeight(cardWidth) }
        val cardConstraints = Constraints.fixed(cardWidth, cardHeight)
        val placeables = cards.map { it.measure(cardConstraints) }
        val rows = (placeables.size + 1) / 2

        layout(width, rows * cardHeight + (rows - 1) * gap) {
            placeables.forEachIndexed { index, card ->
                val x = if (index % 2 == 0) 0 else width - cardWidth
                val y = (index / 2) * (cardHeight + gap)
                card.placeRelative(x, y)
            }
        }
    }
}

@Composable
internal fun DuaSearch(
    selected: Bundle, catalog: DuaCatalogIndex, query: String, t: (Label) -> String, onQuery: (String) -> Unit,
    openSection: (String) -> Unit, openDua: (IndexedDua) -> Unit,
) {
    val search = remember(catalog, selected, t) { DuaIndexSearch(catalog, selected, t) }
    val matches = remember(search, query) { search.find(query) }
    val focus = remember { FocusRequester() }
    Column(Modifier.fillMaxSize().imePadding()) {
        SearchField(query, onQuery, t(Label.Search), t(Label.Clear), Modifier.padding(16.dp).focusRequester(focus))
        if (query.isBlank()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(t(Label.Search), style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        } else LazyVerticalGrid(
            columns = GridCells.Adaptive(288.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            if (matches.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { LibraryEmpty(t(Label.NoResults)) }
            }
            for (result in matches) {
                item(key = result.chapter.route, span = { GridItemSpan(maxLineSpan) }) {
                    ChapterCard(
                        arabic = result.chapter.arabicTitle,
                        title = result.title.takeUnless { selected.language == "ar" },
                        number = "",
                        onClick = { openSection(result.chapter.route) },
                        titleLanguage = selected.language,
                        reference = result.chapter.reference,
                    )
                }
                items(result.duas, key = { it.readingKey }) { dua ->
                    val caption = search.translation(dua)?.readingParagraphs()
                        ?.firstOrNull { it.role == "translation" }?.text?.take(130)
                    val arabic = dua.entry.readingParagraphs().firstOrNull()?.text.orEmpty().take(130)
                    ChapterCard(arabic, caption, "", { openDua(dua) }, titleLanguage = selected.language,
                        reference = dua.reference)
                }
            }
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Composable
internal fun ChapterCard(
    arabic: String,
    title: String?,
    number: String,
    onClick: () -> Unit,
    current: Boolean = false,
    artwork: DrawableResource? = null,
    titleLanguage: String = "",
    minHeight: Dp = 0.dp,
    useTextColorForSalawat: Boolean = false,
    reference: String? = null,
    favorite: Boolean = false,
    favoriteActionLabel: String? = null,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val hasLeadingContent = number.isNotBlank()
    val sideWidth = 36.dp
    val contentSize = if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier
    Card(
        modifier = Modifier.fillMaxWidth(), onClick = onClick, shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, if (current) colors.primary else colors.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            contentSize.fillMaxSize().padding(
                start = 8.dp, end = if (onToggleFavorite == null) 8.dp else 0.dp, top = 12.dp, bottom = 12.dp,
            ),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasLeadingContent) Box(Modifier.size(sideWidth), contentAlignment = Alignment.Center) {
                Icon(painterResource(Res.drawable.vector_bg2), null, Modifier.fillMaxSize(), tint = colors.primary)
                Text(number, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal, color = colors.onPrimary)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (artwork != null) {
                    Icon(
                        painter = painterResource(artwork),
                        contentDescription = null,
                        modifier = Modifier.padding(bottom = 4.dp).size(32.dp),
                        tint = colors.primary,
                    )
                }
                if (reference != null) DuaReferenceText(reference, MaterialTheme.typography.labelMedium.copy(color = colors.primary))
                val salawatColor = if (useTextColorForSalawat) LocalContentColor.current else null
                ChapterHeadingText(arabic, title, titleLanguage, salawatColor)
            }
            if (onToggleFavorite != null) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        painterResource(if (favorite) Res.drawable.icon_star_filled else Res.drawable.icon_star_outlined),
                        contentDescription = favoriteActionLabel,
                        tint = if (favorite) colors.primary else colors.onSurfaceVariant,
                    )
                }
            } else if (hasLeadingContent) {
                Spacer(Modifier.width(sideWidth))
            }
        }
    }
}

@Composable
internal fun ChapterHeadingText(arabic: String, title: String?, titleLanguage: String, salawatColor: Color?) {
    if (arabic.isNotBlank()) ReadingText(
        arabic, Modifier.fillMaxWidth(), language = "ar",
        style = MaterialTheme.typography.titleSmall.copy(fontSize = 20.sp, lineHeight = 29.sp),
        salawatColor = salawatColor,
    )
    if (title != null) ReadingText(
        title, Modifier.fillMaxWidth(), language = titleLanguage,
        style = MaterialTheme.typography.titleSmall.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold),
        salawatColor = salawatColor,
    )
}
