package com.aladhkar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aladhkar.core.UserSettings
import com.aladhkar.resources.Res
import com.aladhkar.resources.ic_theme
import org.jetbrains.compose.resources.DrawableResource

@Composable
internal fun ThemeModeSheet(settings: UserSettings, t: (Label) -> String, dismiss: () -> Unit, onSelect: (Int) -> Unit) {
    val choices = listOf(
        Triple(0, Label.SystemDefault, Label.ThemeSystemDescription),
        Triple(2, Label.Dark, Label.ThemeDarkDescription),
        Triple(1, Label.Light, null),
    )
    SettingsOptionSheet(t(Label.Theme), Res.drawable.ic_theme, dismiss) {
        Column(Modifier.padding(12.dp).selectableGroup()) {
            for ((mode, label, subtitle) in choices) {
                SettingsRadioRow(t(label), subtitle?.let(t), appThemeMode(settings) == mode) {
                    onSelect(mode)
                    dismiss()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsOptionSheet(
    title: String, icon: DrawableResource, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface, contentColor = colors.onSurface,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                DesignIcon(icon)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun SettingsRadioRow(title: String, subtitle: String?, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingsOptionText(title, subtitle, Modifier.weight(1f))
        RadioButton(selected, onClick = null, modifier = Modifier.padding(start = 16.dp).size(24.dp))
    }
}

@Composable
internal fun SettingsOptionText(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (subtitle != null) {
            Text(subtitle, Modifier.padding(top = 3.dp), style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal, color = LocalContentColor.current.copy(alpha = 0.75f))
        }
    }
}
