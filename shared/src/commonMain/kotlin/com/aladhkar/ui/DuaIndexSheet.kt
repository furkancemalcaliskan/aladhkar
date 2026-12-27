package com.aladhkar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aladhkar.core.Bundle
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.painterResource

private enum class DuaIndexTab(val title: Label) {
    Category(Label.NavigatorCategory),
    Chapter(Label.Chapter),
    Number(Label.NavigatorNumber),
}

@Composable
internal fun DuaReferenceText(reference: String, style: TextStyle = LocalTextStyle.current) {
    Text(reference, style = style.copy(textDirection = TextDirection.Ltr))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DuaIndexSheet(
    catalog: DuaCatalogIndex,
    active: IndexedDuaChapter,
    activeDua: IndexedDua,
    selected: Bundle,
    t: (Label) -> String,
    onDismiss: () -> Unit,
    onDua: (IndexedDua) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(DuaIndexTab.Chapter) }
    var chapterRoute by rememberSaveable(active.route) { mutableStateOf(active.route) }
    var categoryQuery by rememberSaveable { mutableStateOf("") }
    var chapterQuery by rememberSaveable { mutableStateOf("") }
    val focusedChapter = catalog.chapter(chapterRoute) ?: active
    val search = remember(catalog, selected, t) { DuaIndexSearch(catalog, selected, t) }
    val chapterMatches = remember(search, chapterQuery) { search.find(chapterQuery) }
    val chapters = remember(catalog, focusedChapter.category, chapterQuery, chapterMatches) {
        if (chapterQuery.isBlank()) {
            catalog.chapters.filter { it.category == focusedChapter.category }
        } else {
            chapterMatches.map { it.chapter }
        }
    }
    val displayedChapter = if (tab == DuaIndexTab.Chapter && chapterQuery.isNotBlank()) {
        focusedChapter.takeIf { it in chapters } ?: chapters.firstOrNull()
    } else {
        focusedChapter
    }
    val matchingDuas = chapterMatches.firstOrNull { it.chapter == displayedChapter }?.duas.orEmpty()
    val displayedDuas = if (tab == DuaIndexTab.Chapter && matchingDuas.isNotEmpty()) {
        matchingDuas
    } else {
        displayedChapter?.duas.orEmpty()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        scrimColor = colorScheme.scrim.copy(alpha = 0.5f),
        containerColor = colorScheme.background,
        contentColor = colorScheme.onSurface,
        dragHandle = null,
        sheetGesturesEnabled = false,
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom) },
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.9f)) {
            SecondaryScrollableTabRow(
                selectedTabIndex = tab.ordinal,
                containerColor = colorScheme.surface,
                contentColor = colorScheme.primary,
                edgePadding = 0.dp,
            ) {
                DuaIndexTab.entries.forEach { option ->
                    Tab(
                        selected = tab == option,
                        onClick = { tab = option },
                        text = { Text(t(option.title), style = typography.labelLarge) },
                    )
                }
            }

            if (tab == DuaIndexTab.Number) {
                DuaNumberGrid(focusedChapter.duas, activeDua, t, onDua, compact = false)
            } else {
                Row {
                    key(tab) {
                        val isCategory = tab == DuaIndexTab.Category
                        val query = if (isCategory) categoryQuery else chapterQuery
                        val categories = DuaCategory.entries.filter { category ->
                            catalog.chapters.any { it.category == category } &&
                                (category.number.toString() == query.trim() ||
                                    catalogSearchKey(t(category.title)).contains(catalogSearchKey(query.trim())) ||
                                    catalogSearchKey(category.title.ar).contains(catalogSearchKey(query.trim())))
                        }
                        val selectedIndex = if (isCategory) {
                            categories.indexOf(focusedChapter.category)
                        } else {
                            chapters.indexOf(displayedChapter)
                        }.coerceAtLeast(0)
                        val state = rememberLazyGridState(selectedIndex, -100)
                        LaunchedEffect(query, selectedIndex) {
                            val destination = if (query.isBlank()) selectedIndex else 0
                            if (state.layoutInfo.visibleItemsInfo.none { it.index == destination }) {
                                state.scrollToItem(destination, -100)
                            } else if (query.isNotBlank()) {
                                state.scrollToItem(0)
                            }
                        }
                        Column(Modifier.weight(1f)) {
                            NavigatorFilter(
                                query = query,
                                onQuery = { if (isCategory) categoryQuery = it else chapterQuery = it },
                                hint = t(if (isCategory) Label.SearchCategories else Label.Search),
                                clear = t(Label.Clear),
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                            )
                            BoxWithConstraints(
                                Modifier.navigatorFadingEdge(
                                    { state.canScrollBackward }, { state.canScrollForward },
                                ),
                            ) {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(if (maxWidth < 800.dp) 1 else 2),
                                    modifier = Modifier.fillMaxWidth(),
                                    state = state,
                                    contentPadding = PaddingValues(
                                        start = 16.dp, end = 16.dp, top = 16.dp, bottom = 64.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isCategory) {
                                        items(categories, key = { it.number }) { category ->
                                            NavigatorCard(
                                                number = category.number.toString(),
                                                title = t(category.title),
                                                arabicTitle = category.title.ar,
                                                selected = category == focusedChapter.category,
                                            ) {
                                                if (category != focusedChapter.category) {
                                                    chapterRoute = (active.takeIf { it.category == category }
                                                        ?: catalog.chapters.first { it.category == category }).route
                                                }
                                                chapterQuery = ""
                                                tab = DuaIndexTab.Chapter
                                            }
                                        }
                                    } else {
                                        items(chapters, key = { it.route }) { chapter ->
                                            NavigatorCard(
                                                number = chapter.number,
                                                title = search.title(chapter),
                                                subtitle = chapter.reference,
                                                arabicTitle = chapter.arabicTitle,
                                                selected = chapter == displayedChapter,
                                                onClick = { chapterRoute = chapter.route },
                                            )
                                        }
                                    }
                                    if (if (isCategory) categories.isEmpty() else chapters.isEmpty()) {
                                        item { Text(t(Label.NoResults), Modifier.padding(8.dp)) }
                                    }
                                }
                            }
                        }
                    }

                    if (displayedChapter != null) {
                        key(displayedChapter.route) {
                            DuaNumberGrid(displayedDuas, activeDua, t, onDua, compact = true)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavigatorCard(
    number: String,
    title: String,
    arabicTitle: String,
    selected: Boolean,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, if (selected) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(36.dp).background(colorScheme.background.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(number, style = typography.labelMedium, fontWeight = FontWeight.Normal)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = colorScheme.onSurface.copy(alpha = 0.7f),
                    )
                }
            }
            if (arabicTitle.isNotBlank() && arabicTitle != title) {
                Text(
                    arabicTitle,
                    modifier = Modifier.widthIn(max = 72.dp),
                    style = typography.titleSmall.copy(
                        fontFamily = LocalArabicFont.current,
                        fontSize = 18.sp,
                        lineHeight = 26.sp,
                        textDirection = TextDirection.Rtl,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DuaNumberGrid(
    duas: List<IndexedDua>,
    active: IndexedDua,
    t: (Label) -> String,
    onDua: (IndexedDua) -> Unit,
    compact: Boolean,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(duas, query) {
        val digits = query.trim().map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
        duas.filter { it.number.toString().contains(digits) }
    }
    val activeIndex = filtered.indexOfFirst { it.readingKey == active.readingKey }
    val state = rememberLazyGridState(activeIndex.coerceAtLeast(0), -100)
    LaunchedEffect(filtered, activeIndex, query) {
        if (query.isNotBlank()) state.scrollToItem(0)
        else if (activeIndex >= 0 && state.layoutInfo.visibleItemsInfo.none { it.index == activeIndex }) {
            state.scrollToItem(activeIndex, -100)
        }
    }
    val sidePadding = if (compact) 8.dp else 16.dp
    Column(if (compact) Modifier.width(100.dp) else Modifier.fillMaxWidth()) {
        NavigatorFilter(
            query = query,
            onQuery = { query = it },
            hint = t(if (compact) Label.GlobalSearch else Label.SearchDuaNumber),
            clear = t(Label.Clear),
            modifier = Modifier.padding(start = sidePadding, end = sidePadding, top = 16.dp, bottom = 8.dp),
            numeric = true,
            showIcon = !compact,
        )
        LazyVerticalGrid(
            columns = if (compact) GridCells.Fixed(1) else GridCells.Adaptive(88.dp),
            modifier = Modifier.fillMaxWidth().navigatorFadingEdge(
                { state.canScrollBackward }, { state.canScrollForward },
            ),
            state = state,
            contentPadding = PaddingValues(start = sidePadding, end = sidePadding, top = 8.dp, bottom = 64.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.readingKey }) { dua ->
                Card(
                    onClick = { onDua(dua) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    border = if (dua.readingKey == active.readingKey) BorderStroke(1.dp, colorScheme.primary) else null,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Text(
                        t(Label.DuaOrdinal).replace("%d", dua.number.toString()),
                        modifier = Modifier.padding(10.dp),
                        style = typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }
            if (!compact && filtered.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(t(Label.NoResults), Modifier.padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun NavigatorFilter(
    query: String,
    onQuery: (String) -> Unit,
    hint: String,
    clear: String,
    modifier: Modifier,
    numeric: Boolean = false,
    showIcon: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    val fieldStyle = typography.bodyMedium.copy(lineHeight = 20.sp)
    BasicTextField(
        value = query,
        onValueChange = onQuery,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        singleLine = true,
        interactionSource = interaction,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
            imeAction = ImeAction.Search,
        ),
        textStyle = fieldStyle.copy(color = colorScheme.onSurface),
        cursorBrush = SolidColor(colorScheme.primary),
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .border(1.dp, if (focused) colorScheme.primary else colorScheme.outlineVariant, shape)
                    .background(if (focused) colorScheme.background else colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showIcon) {
                    Icon(
                        painterResource(Res.drawable.dr_icon_search),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = colorScheme.onSurface.copy(alpha = 0.5f),
                    )
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            hint,
                            style = fieldStyle.copy(color = colorScheme.onSurfaceVariant),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    input()
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQuery("") }, modifier = Modifier.size(20.dp)) {
                        Icon(painterResource(Res.drawable.ic_x), clear, tint = colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
    )
}

private fun Modifier.navigatorFadingEdge(
    canScrollBackward: () -> Boolean,
    canScrollForward: () -> Boolean,
): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    val edge = minOf(24.dp.toPx(), size.height / 2f)
    if (edge <= 0f) return@drawWithContent

    if (canScrollBackward()) {
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = edge),
            size = Size(size.width, edge),
            blendMode = BlendMode.DstIn,
        )
    }
    if (canScrollForward()) {
        val top = size.height - edge
        drawRect(
            Brush.verticalGradient(listOf(Color.Black, Color.Transparent), startY = top, endY = size.height),
            topLeft = Offset(0f, top),
            size = Size(size.width, edge),
            blendMode = BlendMode.DstIn,
        )
    }
}
