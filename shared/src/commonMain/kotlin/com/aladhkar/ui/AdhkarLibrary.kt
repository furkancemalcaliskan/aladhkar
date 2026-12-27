package com.aladhkar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aladhkar.core.Bundle
import com.aladhkar.core.EntryCollection
import com.aladhkar.core.UserSettings
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

@Composable
internal fun LibraryScreen(
    settings: UserSettings,
    collection: EntryCollection?,
    expanded: Label?,
    catalog: DuaCatalogIndex,
    selected: Bundle,
    t: (Label) -> String,
    formatDate: (Long) -> String,
    open: (String) -> Unit,
    openBookmark: (String) -> Unit,
    selectedBookmarks: List<String>,
    selectBookmark: (String) -> Unit,
    removeHistory: (String) -> Unit,
    openCollection: (Int) -> Unit,
    expand: (Label) -> Unit,
    create: () -> Unit,
    removeEntry: (String) -> Unit,
) {
    val search = remember(catalog, selected, t) { DuaIndexSearch(catalog, selected, t) }
    val history = remember(catalog, settings.history) { settings.history.mapNotNull(catalog::savedDua) }
    val bookmarks = remember(catalog, settings.bookmarks) { settings.bookmarks.mapNotNull(catalog::savedDua) }
    when {
        collection != null -> CollectionContents(collection, catalog, search, formatDate, t, open, removeEntry)
        expanded == Label.Collections -> AllCollections(settings.collections, formatDate, t, create, openCollection)
        expanded == Label.History -> AllSavedDuas(
            history, t(Label.NoReadingHistory), search, emptyMap(), open,
            remove = removeHistory, removeLabel = t(Label.Remove),
        )
        expanded == Label.Bookmarks -> AllSavedDuas(
            bookmarks, t(Label.NoBookmarks), search, settings.bookmarkNotes, openBookmark,
            selectedKeys = selectedBookmarks, select = selectBookmark,
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 32.dp, bottom = 192.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            item {
                LibrarySection(Res.drawable.ic_history, t(Label.ContinueReading), history.isNotEmpty(),
                    t(Label.ViewAll), { expand(Label.History) }) {
                    if (history.isEmpty()) LibraryEmpty(t(Label.NoReadingHistory), Modifier.padding(horizontal = 16.dp))
                    else LibraryPreviewList(history) { dua ->
                        val current = dua.readingKey == history.first().readingKey
                        LibraryPreviewRow(Res.drawable.ic_book_open, dua.reference, search.title(dua),
                            active = current, referenceFirst = true, onOpen = { open(dua.readingKey) })
                    }
                }
            }
            item {
                LibrarySection(Res.drawable.ic_bookmark, t(Label.Bookmarks), bookmarks.isNotEmpty(),
                    t(Label.ViewAll), { expand(Label.Bookmarks) }) {
                    if (bookmarks.isEmpty()) LibraryEmpty(t(Label.NoBookmarks), Modifier.padding(horizontal = 16.dp))
                    else LibraryPreviewList(bookmarks) { dua ->
                        LibraryPreviewRow(Res.drawable.ic_bookmark, search.title(dua), dua.reference,
                            note = settings.bookmarkNotes[dua.readingKey], onOpen = { openBookmark(dua.readingKey) })
                    }
                }
            }
            item {
                LibrarySection(Res.drawable.ic_library, t(Label.MyCollections), settings.collections.isNotEmpty(),
                    t(Label.ViewAll), { expand(Label.Collections) }) {
                    if (settings.collections.isEmpty()) {
                        LibraryEmpty(t(Label.NoCollections), Modifier.padding(horizontal = 16.dp)) {
                            CollectionCreateButton(t(Label.NewCollection), onClick = create)
                        }
                    } else {
                        LibraryPreviewList(settings.collections.withIndex().toList()) { (index, item) ->
                            CollectionPreviewRow(item, t) { openCollection(index) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibrarySection(
    icon: DrawableResource,
    title: String,
    hasItems: Boolean,
    viewAll: String,
    expand: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(icon), null, Modifier.size(24.dp), tint = colorScheme.primary)
            Text(title, Modifier.weight(1f), style = typography.titleSmall)
            if (hasItems) OutlinedButton(
                onClick = expand, shape = shapes.small,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colorScheme.onSurface),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(viewAll, style = typography.labelMedium)
                LibraryChevron(size = 16.dp)
            }
        }
        content()
    }
}

@Composable
private fun <T> LibraryPreviewList(items: List<T>, content: @Composable (T) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        if (maxWidth + 32.dp >= 600.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { item -> LibraryPreviewSurface(Modifier.weight(1f)) { content(item) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            val preview = items.take(3)
            LibraryPreviewSurface(Modifier.fillMaxWidth()) {
                Column {
                    preview.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.3f))
                        content(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryPreviewSurface(modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.clip(shapes.medium).border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.3f), shapes.medium),
        color = colorScheme.surfaceContainer.copy(alpha = 0.5f), content = content,
    )
}

@Composable
private fun LibraryPreviewRow(
    icon: DrawableResource, title: String, subtitle: String, active: Boolean = false,
    referenceFirst: Boolean = false, note: String? = null, onOpen: () -> Unit,
) {
    Surface(color = if (active) colorScheme.surfaceContainer else Color.Transparent,
        tonalElevation = if (active) 2.dp else 0.dp) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (active) 14.dp else 16.dp)) {
                Surface(Modifier.size(42.dp), shape = shapes.medium,
                    color = if (active) colorScheme.primaryContainer else colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(icon), null,
                            Modifier.size(if (active) 20.dp else 18.dp),
                            tint = if (active) colorScheme.onPrimaryContainer else if (referenceFirst) colorScheme.primary else colorScheme.onSurface)
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    val titleStyle = typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    if (referenceFirst) DuaReferenceText(title, titleStyle)
                    else Text(title, style = titleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val subtitleStyle = typography.bodyMedium.copy(
                        color = if (referenceFirst) colorScheme.onSurface.copy(alpha = 0.75f) else colorScheme.onSurfaceVariant,
                    )
                    if (referenceFirst) Text(subtitle, style = subtitleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    else DuaReferenceText(subtitle, subtitleStyle)
                }
                if (!active) LibraryChevron()
            }
            if (!note.isNullOrBlank()) LibraryNote(note, Modifier.padding(start = 58.dp, top = 8.dp), compact = true)
        }
    }
}

@Composable
private fun LibraryNote(note: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    Text(
        text = buildAnnotatedString { appendInlineContent("note", " "); append(" "); append(note) },
        inlineContent = mapOf("note" to InlineTextContent(Placeholder(16.sp, 16.sp, PlaceholderVerticalAlign.Center)) {
            DesignIcon(Res.drawable.pencil_line, null, Modifier.size(16.dp))
        }),
        modifier = modifier, style = typography.bodyMedium, fontStyle = FontStyle.Italic,
        maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun LibraryEmpty(message: String, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), shapes.medium).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, style = typography.bodyMedium, color = colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

@Composable
internal fun CollectionCreateButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(onClick, modifier, shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
        DesignIcon(Res.drawable.ic_add, null, Modifier.size(16.dp))
        Spacer(Modifier.size(6.dp))
        Text(text, style = typography.labelMedium)
    }
}

@Composable
private fun CollectionPreviewRow(item: EntryCollection, t: (Label) -> String, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = open).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        CollectionBadge(item)
        Column(Modifier.weight(1f)) { CollectionCardText(item, t) }
        LibraryChevron()
    }
}

@Composable
private fun CollectionCardText(item: EntryCollection, t: (Label) -> String) {
    Text(item.name, style = typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Text(t(Label.DuaCount).replace("%d", item.entries.size.toString()), style = typography.bodyMedium,
        color = colorScheme.onSurfaceVariant)
}

@Composable
private fun AllCollections(
    items: List<EntryCollection>, formatDate: (Long) -> String, t: (Label) -> String,
    create: () -> Unit, open: (Int) -> Unit,
) {
    if (items.isEmpty()) {
        LibraryEmpty(t(Label.NoCollections), Modifier.padding(16.dp)) {
            CollectionCreateButton(t(Label.NewCollection), onClick = create)
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize().imePadding()) {
        SearchField(query, { query = it }, t(Label.GlobalSearch), t(Label.Clear),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        val visible = items.withIndex().filter { it.value.name.contains(query.trim(), ignoreCase = true) }
        if (visible.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Text(t(Label.NoResults), Modifier.padding(32.dp), color = colorScheme.onSurfaceVariant)
            }
        } else {
            BoxWithConstraints(Modifier.weight(1f)) {
                val columns = when { maxWidth >= 840.dp -> 3; maxWidth >= 600.dp -> 2; else -> 1 }
                LazyVerticalGrid(GridCells.Fixed(columns),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visible, key = { it.index }) { (index, item) ->
                        Surface(onClick = { open(index) }, shape = shapes.medium, color = colorScheme.surfaceContainerLow) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                CollectionBadge(item, size = 64.dp)
                                Column(Modifier.weight(1f)) {
                                    CollectionCardText(item, t)
                                    if (item.updatedAt > 0) Text(formatDate(item.updatedAt), Modifier.padding(top = 12.dp),
                                        style = typography.bodySmall, color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        fontStyle = FontStyle.Italic)
                                }
                            }
                        }
                    }
                }
            }
        }
        CollectionCreateButton(t(Label.NewCollection), Modifier.fillMaxWidth().padding(24.dp), create)
    }
}

@Composable
private fun AllSavedDuas(
    items: List<IndexedDua>, empty: String, search: DuaIndexSearch, remarks: Map<String, String>, open: (String) -> Unit,
    selectedKeys: List<String> = emptyList(), select: ((String) -> Unit)? = null,
    remove: ((String) -> Unit)? = null, removeLabel: String = "",
) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(empty) }
        return
    }
    LazyVerticalGrid(GridCells.Adaptive(300.dp), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(items, key = { it.readingKey }) { dua ->
            val key = dua.readingKey
            if (remove != null) {
                SwipeHistoryCard(removeLabel, { remove(key) }) { SavedDuaCard(dua, search, null, open = { open(key) }) }
            } else {
                SavedDuaCard(dua, search, remarks[key], open = { open(key) },
                    selected = key in selectedKeys, longPress = select?.let { onSelect -> { onSelect(key) } },
                )
            }
        }
    }
}

private enum class HistorySwipe { Closed, Open }

@Composable
private fun SwipeHistoryCard(removeLabel: String, remove: () -> Unit, content: @Composable () -> Unit) {
    val swipe = remember { AnchoredDraggableState(initialValue = HistorySwipe.Closed) }
    val actionWidth = 72.dp
    val offset = with(LocalDensity.current) { -actionWidth.toPx() }
    LaunchedEffect(offset) {
        swipe.updateAnchors(DraggableAnchors {
            HistorySwipe.Closed at 0f
            HistorySwipe.Open at offset
        })
    }
    Box(Modifier.fillMaxWidth().clip(shapes.medium)) {
        Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.width(actionWidth).fillMaxHeight().background(colorScheme.error)
                .clickable(onClickLabel = removeLabel, onClick = remove), contentAlignment = Alignment.Center) {
                Icon(painterResource(Res.drawable.ic_delete), removeLabel, Modifier.size(20.dp), tint = colorScheme.onError)
            }
        }
        Box(Modifier.fillMaxWidth()
            .offset { IntOffset(if (swipe.offset.isNaN()) 0 else swipe.offset.roundToInt(), 0) }
            .anchoredDraggable(swipe, Orientation.Horizontal)) { content() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionAppBar(
    item: EntryCollection, t: (Label) -> String, back: () -> Unit, edit: () -> Unit, delete: () -> Unit,
) {
    val background = collectionBackground(item.color)
    val content = if (background.luminance() < 0.5f) Color.White else Color.Black
    CompositionLocalProvider(LocalContentColor provides content) {
        TopAppBar(
            title = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = background, titleContentColor = content,
                navigationIconContentColor = content, actionIconContentColor = content),
            navigationIcon = { BackIcon(t(Label.Back), back) },
            actions = {
                IconButton(onClick = delete) {
                    Icon(painterResource(Res.drawable.ic_delete), t(Label.Delete),
                        tint = colorScheme.error)
                }
                IconButton(onClick = edit) { DesignIcon(Res.drawable.pencil_line, t(Label.Edit)) }
            },
        )
    }
}

@Composable
private fun CollectionContents(
    item: EntryCollection, catalog: DuaCatalogIndex, search: DuaIndexSearch, formatDate: (Long) -> String,
    t: (Label) -> String, open: (String) -> Unit, remove: (String) -> Unit,
) {
    val background = collectionBackground(item.color)
    val content = if (background.luminance() < 0.5f) Color.White else Color.Black
    val items = remember(item.entries, catalog) { item.entries.mapNotNull(catalog::savedDua) }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(if (items.isEmpty()) 0.2f else 0.4f)
            .background(Brush.verticalGradient(listOf(background, background, colorScheme.background))))
        if (items.isEmpty()) {
            Card(Modifier.fillMaxWidth().padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    DesignIcon(Res.drawable.ic_library, null, Modifier.size(24.dp))
                    Text(t(Label.NoCollectionItems), textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 128.dp)) {
                if (item.description.isNotBlank() || item.updatedAt > 0) item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (item.description.isNotBlank()) Text(item.description, color = content)
                        if (item.updatedAt > 0) Text(formatDate(item.updatedAt), color = content.copy(alpha = 0.8f),
                            style = typography.labelMedium, fontStyle = FontStyle.Italic)
                    }
                }
                items(items, key = { it.readingKey }) { dua ->
                    SavedDuaCard(dua, search, remark = null, open = { open(dua.readingKey) }) {
                        var menu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { menu = true }, modifier = Modifier.size(32.dp)) {
                                DesignIcon(Res.drawable.ic_ellipsis_vertical, t(Label.Options))
                            }
                            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(t(Label.RemoveFromCollection)) },
                                    leadingIcon = { DesignIcon(Res.drawable.ic_delete) },
                                    onClick = { menu = false; remove(dua.readingKey) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedDuaCard(
    dua: IndexedDua, search: DuaIndexSearch, remark: String?, open: () -> Unit,
    selected: Boolean = false, longPress: (() -> Unit)? = null, action: (@Composable () -> Unit)? = null,
) {
    val translation = search.translation(dua)?.readingParagraphs()?.firstOrNull { it.role == "translation" }?.text
    val excerpt = translation ?: dua.entry.readingParagraphs().firstOrNull()
        ?.arabicDisplayBlocks(showsTranslation = false)?.firstOrNull()?.text
    Card(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = open, onLongClick = longPress),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceContainerLow, contentColor = colorScheme.onSurface),
        border = if (selected) androidx.compose.foundation.BorderStroke(1.dp, colorScheme.primary)
        else CardDefaults.outlinedCardBorder(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = shapes.small, color = colorScheme.surfaceContainerHighest) {
                    Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        DuaReferenceText(dua.reference, typography.labelLarge)
                    }
                }
                Spacer(Modifier.weight(1f))
                if (selected) Icon(painterResource(Res.drawable.check), null, tint = colorScheme.primary)
                action?.invoke()
            }
            if (!excerpt.isNullOrBlank()) ReadingText(excerpt, style = typography.bodyMedium, maxLines = 4,
                overflow = TextOverflow.Ellipsis)
        }
        if (!remark.isNullOrBlank()) {
            HorizontalDivider()
            LibraryNote(remark, Modifier.padding(16.dp))
        }
    }
}

@Composable
private fun LibraryChevron(size: Dp = 18.dp) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Icon(painterResource(Res.drawable.ic_chevron_right), null,
        Modifier.size(size).rotate(if (rtl) 180f else 0f), tint = colorScheme.onSurfaceVariant.copy(alpha = 0.65f))
}
