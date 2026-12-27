package com.aladhkar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun DesignIcon(
    icon: DrawableResource, label: String? = null, modifier: Modifier = Modifier,
) = Icon(painterResource(icon), label, modifier)

@Composable
internal fun BackIcon(label: String, onClick: () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    IconButton(onClick = onClick) {
        DesignIcon(Res.drawable.dr_icon_arrow_left, label, Modifier.rotate(if (rtl) 180f else 0f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppBar(
    title: String, back: (() -> Unit)?, backLabel: String, readingTitle: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    TopAppBar(
        title = {
            if (readingTitle) ReadingText(title, Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            else Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        modifier = Modifier.shadow(4.dp),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = colors.surfaceContainer, scrolledContainerColor = colors.surfaceContainer,
        ),
        navigationIcon = { if (back != null) BackIcon(backLabel, back) },
        actions = actions,
    )
}

@Composable
internal fun MainBottomBar(selected: Int, t: (Label) -> String, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val icons = listOf(Res.drawable.ic_book_open_text, Res.drawable.ic_library, Res.drawable.dr_icon_settings)
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainer)
            .windowInsetsPadding(NavigationBarDefaults.windowInsets).height(70.dp).selectableGroup(),
    ) {
        listOf(Label.DuaTab, Label.Library, Label.Settings).forEachIndexed { index, label ->
            val tint = if (index == selected) colors.primary else colors.onSurface.copy(alpha = 0.75f)
            Column(
                Modifier.weight(1f).fillMaxHeight().selectable(index == selected, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(painterResource(icons[index]), null, Modifier.size(24.dp), tint)
                Text(t(label), style = MaterialTheme.typography.labelSmall, color = tint,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun SearchField(
    query: String, onQuery: (String) -> Unit, placeholder: String, clearLabel: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = query, onValueChange = onQuery, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        singleLine = true, interactionSource = interaction, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .border(1.dp, if (focused) colors.primary else colors.outlineVariant, shape)
                    .background(if (focused) colors.background else colors.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(painterResource(Res.drawable.dr_icon_search), null, Modifier.size(20.dp),
                    tint = colors.onSurface.copy(alpha = 0.5f))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    input()
                }
                if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }, modifier = Modifier.size(24.dp)) {
                    DesignIcon(Res.drawable.ic_x, clearLabel, Modifier.size(20.dp))
                }
            }
        },
    )
}

@Composable
internal fun CategoryLabel(title: String) {
    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 10.dp))
}

private val settingsCardTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle(
        LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both, LineHeightStyle.Mode.Tight,
    ),
)

@Composable
internal fun SettingsRow(
    title: String, subtitle: String? = null, icon: DrawableResource? = null,
    enabled: Boolean = true, readingLanguage: String? = null, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Surface(
        modifier = Modifier.fillMaxWidth(), color = colors.surface, shape = shape,
        shadowElevation = 2.dp, onClick = onClick, enabled = enabled,
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (icon != null) DesignIcon(icon, modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f)) {
                if (readingLanguage != null) {
                    ReadingText(title, Modifier.fillMaxWidth(), language = readingLanguage, style = MaterialTheme.typography.titleSmall)
                } else Text(title, style = MaterialTheme.typography.titleSmall.merge(settingsCardTextStyle))
                if (subtitle != null) Text(
                    subtitle, modifier = Modifier.padding(top = 3.dp),
                    style = MaterialTheme.typography.labelMedium.merge(settingsCardTextStyle), fontWeight = FontWeight.Normal,
                    color = colors.onSurface.copy(alpha = 0.75f),
                )
            }
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            DesignIcon(Res.drawable.dr_icon_chevron_right,
                modifier = Modifier.padding(start = 15.dp).rotate(if (rtl) 180f else 0f))
        }
    }
}

@Composable
internal fun ThemePaletteCard(title: String, colors: ColorScheme, selected: Boolean, onSelect: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Box(
        Modifier.width(132.dp).height(100.dp).clip(shape)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .border(2.dp, colors.primary.copy(alpha = if (selected) 1f else 0.2f), shape)
            .background(if (selected) colors.primary.copy(alpha = 0.2f).compositeOver(colors.surface) else colors.surface)
            .padding(15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, color = if (selected) colors.onSurface else colors.primary,
            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
    }
}
