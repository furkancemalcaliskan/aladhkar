package com.aladhkar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aladhkar.core.EntryCollection
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.painterResource

private val colorChoices = listOf(null, "#000000", "#2D2F3A", "#2F3B3B", "#003F2F", "#3B1C32",
    "#3D1E6D", "#0f4d8f", "#7a422c", "#5e2e5e", "#75692e", "#6e2b2b")

private val collectionIcons = mapOf(
    null to Res.drawable.col_folder_open,
    "reading" to Res.drawable.col_book_open,
    "growth" to Res.drawable.col_sprout,
    "day" to Res.drawable.col_sun,
    "devotion" to Res.drawable.col_heart,
    "saved" to Res.drawable.col_bookmark,
    "reflection" to Res.drawable.col_brain,
    "night" to Res.drawable.col_moon_star,
    "protection" to Res.drawable.col_shield_check,
    "favorite" to Res.drawable.col_star,
    "learning" to Res.drawable.col_graduation,
    "recitation" to Res.drawable.col_mic_vocal,
)

private fun collectionIcon(key: String?) = collectionIcons[key] ?: collectionIcons.getValue(null)

internal fun collectionBackground(hex: String?): Color {
    val rgb = hex?.removePrefix("#")?.takeIf { it.length == 6 }?.toIntOrNull(16)
    return rgb?.let { Color(0xff000000.toInt() or it) } ?: Color(80, 84, 71)
}

@Composable
internal fun CollectionBadge(item: EntryCollection, size: Dp = 42.dp) {
    Surface(Modifier.size(size), shape = shapes.medium, color = collectionBackground(item.color)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(collectionIcon(item.icon)), null, Modifier.size(size / 2), tint = Color.White)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionEditorSheet(
    item: EntryCollection?, namesInUse: List<String>, t: (Label) -> String,
    dismiss: () -> Unit, save: (EntryCollection) -> Unit,
) {
    var name by rememberSaveable(item?.name) { mutableStateOf(item?.name.orEmpty()) }
    var description by rememberSaveable(item?.name) { mutableStateOf(item?.description.orEmpty()) }
    var color by rememberSaveable(item?.name) { mutableStateOf(item?.color) }
    var icon by rememberSaveable(item?.name) { mutableStateOf(item?.icon) }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(true),
        containerColor = colorScheme.surface) {
        Text(t(if (item == null) Label.NewCollection else Label.EditCollection),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = typography.titleMedium)
        Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(t(Label.CollectionName)) })
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), minLines = 5, maxLines = 5,
                label = { Text(t(Label.Description)) })
            StylePicker(t(Label.SelectColor), colorChoices, color, { color = it }) { choice, active ->
                if (choice == null) DesignIcon(Res.drawable.circle_minus, t(Label.DefaultStyle))
                else Box(Modifier.fillMaxSize().background(collectionBackground(choice)), contentAlignment = Alignment.Center) {
                    if (active) Icon(painterResource(Res.drawable.check), null, tint = Color.White)
                }
            }
            StylePicker(t(Label.SelectIcon), collectionIcons.keys.toList(), icon, { icon = it }) { choice, _ ->
                DesignIcon(collectionIcon(choice), choice ?: t(Label.DefaultStyle), Modifier.size(22.dp))
            }
        }
        SheetActions(t(Label.Cancel), t(if (item == null) Label.Create else Label.Save), dismiss,
            enabled = name.isNotBlank() && namesInUse.none { it.equals(name.trim(), ignoreCase = true) }) {
            save((item ?: EntryCollection(name)).copy(name = name.trim(), description = description.trim(), color = color, icon = icon))
        }
    }
}

@Composable
private fun StylePicker(
    title: String, choices: List<String?>, selected: String?, select: (String?) -> Unit,
    content: @Composable (String?, Boolean) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = typography.titleMedium, color = colorScheme.primary)
        choices.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { choice ->
                    val active = choice == selected
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).padding(4.dp)
                            .border(1.dp, if (active) colorScheme.primary else Color.Transparent, shapes.medium)
                            .clip(shapes.medium).selectable(active, role = Role.RadioButton) { select(choice) },
                        contentAlignment = Alignment.Center,
                    ) { content(choice, active) }
                }
                repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddToCollectionSheet(
    key: String, collections: List<EntryCollection>, t: (Label) -> String,
    dismiss: () -> Unit, create: () -> Unit, save: (Set<Int>) -> Unit,
) {
    var query by rememberSaveable(key) { mutableStateOf("") }
    var draft by rememberSaveable(key) { mutableStateOf<IntArray?>(null) }
    val initial = collections.indices.filter { key in collections[it].entries }.toSet()
    val selected = draft?.toSet() ?: initial
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(true),
        containerColor = colorScheme.surface, dragHandle = null) {
        Text(t(Label.AddToCollection), Modifier.align(Alignment.CenterHorizontally).padding(16.dp), style = typography.titleMedium)
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t(Label.SelectCollections), Modifier.padding(vertical = 8.dp), color = colorScheme.primary,
                style = typography.titleSmall)
            if (collections.isEmpty()) {
                LibraryEmpty(t(Label.NoCollections)) { CollectionCreateButton(t(Label.NewCollection), onClick = create) }
            } else {
                SearchField(query, { query = it }, t(Label.GlobalSearch), t(Label.Clear))
                val matching = collections.withIndex().filter { it.value.name.contains(query.trim(), ignoreCase = true) }
                if (matching.isEmpty()) Text(t(Label.NoResults), Modifier.align(Alignment.CenterHorizontally).padding(16.dp))
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(matching, key = { it.index }) { (index, item) ->
                        val checked = index in selected
                        Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) {
                            draft = (if (checked) selected - index else selected + index).toIntArray()
                        }.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked, onCheckedChange = null)
                            CollectionBadge(item, size = 40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(t(Label.DuaCount).replace("%d", item.entries.size.toString()),
                                    style = typography.bodySmall, color = colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        SheetActions(t(Label.Cancel), t(if (initial.isNotEmpty() && selected.isEmpty()) Label.Remove else Label.Save),
            dismiss, enabled = selected != initial) { save(selected) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookmarkSheet(
    dua: IndexedDua, chapter: String, savedNote: String, startEditing: Boolean, fromLibrary: Boolean,
    t: (Label) -> String, dismiss: () -> Unit, saveNote: (String) -> Unit, remove: () -> Unit, open: () -> Unit,
) {
    var editing by rememberSaveable(dua.readingKey, startEditing) { mutableStateOf(startEditing) }
    var note by rememberSaveable(dua.readingKey) { mutableStateOf(savedNote) }
    ModalBottomSheet(onDismissRequest = {
        if (editing) saveNote(note.trim())
        dismiss()
    }, sheetState = rememberModalBottomSheetState(true), containerColor = colorScheme.surface, dragHandle = null) {
        Column(Modifier.fillMaxHeight(0.9f).fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(t(Label.Bookmarks), Modifier.weight(1f), style = typography.titleMedium)
                if (editing) Button(onClick = { saveNote(note.trim()); editing = false }) { Text(t(Label.Done)) }
                else {
                    OutlinedButton(onClick = { note = savedNote; editing = true }) {
                        DesignIcon(Res.drawable.pencil_line, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t(Label.Edit))
                    }
                    FilledTonalIconButton(onClick = remove, colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colorScheme.error, contentColor = colorScheme.onError,
                    )) { DesignIcon(Res.drawable.ic_delete, t(Label.RemoveBookmark)) }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(Modifier.fillMaxWidth(), shape = shapes.large) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DuaReferenceText(dua.reference, typography.titleMedium)
                        Text(chapter)
                    }
                }
                Text(t(Label.BookmarkNote), style = typography.labelMedium, color = colorScheme.primary)
                if (editing) OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), minLines = 4,
                    placeholder = { Text(t(Label.NoteHint)) })
                else Text(savedNote.ifBlank { t(Label.NoBookmarkNote) }, style = typography.bodyMedium)
            }
            if (fromLibrary && !editing) Button(onClick = open, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(t(Label.OpenInReader))
            }
        }
    }
}

@Composable
private fun SheetActions(cancel: String, confirm: String, dismiss: () -> Unit, enabled: Boolean, submit: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(colorScheme.surfaceContainer).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalButton(onClick = dismiss, modifier = Modifier.weight(1f)) { Text(cancel) }
        Button(onClick = submit, modifier = Modifier.weight(1f), enabled = enabled) { Text(confirm) }
    }
}
