package com.aladhkar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aladhkar.core.PackageDescriptor
import com.aladhkar.core.TranslationCatalog
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun TranslationSettingsScreen(
    catalog: TranslationCatalog?, selected: String, t: (Label) -> String, languageName: (String) -> String,
    busy: Boolean, canDownload: Boolean, downloading: String?, progress: Int?, failedDownloads: Set<String>,
    onSelect: (String) -> Unit, onDownload: (PackageDescriptor) -> Unit, onCancel: () -> Unit, onDelete: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val installed = remember(catalog) { catalog?.installed?.packages.orEmpty().associateBy { it.language } }
    val available = remember(catalog) { catalog?.available?.packages.orEmpty().filterNot { it.language == "ar" } }
    var deleteLanguage by rememberSaveable { mutableStateOf<String?>(null) }
    val idle = !busy && downloading == null

    LazyColumn(
        modifier = Modifier.fillMaxSize().selectableGroup(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
    ) {
        item {
            TranslationRow(t(Label.NoTranslation), selected == "ar", idle, onSelect = { onSelect("ar") })
        }
        items(available, key = { it.language }) { pack ->
            val code = pack.language
            val localVersion = installed[code]?.contentVersion
            val isDownloading = code == downloading
            val failed = code in failedDownloads
            val hasUpdate = localVersion != null && pack.contentVersion > localVersion
            val canDelete = localVersion != null
            val subtitle = when {
                isDownloading -> progress?.let { "${t(Label.Downloading)} $it%" } ?: t(Label.Downloading)
                failed -> t(Label.DownloadFailed)
                hasUpdate -> t(Label.UpdateAvailable)
                canDelete -> t(Label.Downloaded)
                else -> null
            }
            TranslationRow(
                contentLanguageName(code, languageName), selected == code, idle && localVersion != null,
                subtitle, if (failed) colors.error else if (hasUpdate) colors.primary else colors.onSurfaceVariant,
                onSelect = { onSelect(code) },
            ) {
                if (isDownloading) {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        if (progress == null) CircularProgressIndicator(Modifier.size(36.dp), strokeWidth = 2.dp)
                        else CircularProgressIndicator({ progress / 100f }, Modifier.size(36.dp), strokeWidth = 2.dp)
                        IconButton(onClick = onCancel) { DesignIcon(Res.drawable.ic_x, t(Label.Cancel), Modifier.size(20.dp)) }
                    }
                } else {
                    if (canDownload && (localVersion == null || hasUpdate || failed)) {
                        IconButton(onClick = { onDownload(pack) }, enabled = idle) {
                            DesignIcon(Res.drawable.ic_download, t(if (hasUpdate) Label.Update else Label.Download))
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = { deleteLanguage = code }, enabled = idle) {
                            Icon(painterResource(Res.drawable.ic_delete), t(Label.Delete),
                                tint = if (idle) colors.error else colors.onSurface.copy(alpha = 0.38f))
                        }
                    }
                }
            }
        }
    }

    val pending = deleteLanguage
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { deleteLanguage = null },
            title = { Text(t(Label.DeleteTranslation)) },
            text = { Text(contentLanguageName(pending, languageName)) },
            confirmButton = {
                TextButton(onClick = {
                    deleteLanguage = null
                    onDelete(pending)
                }) { Text(t(Label.Delete), color = colors.error) }
            },
            dismissButton = { TextButton(onClick = { deleteLanguage = null }) { Text(t(Label.Cancel)) } },
        )
    }
}

@Composable
private fun TranslationRow(
    title: String, selected: Boolean, enabled: Boolean, subtitle: String? = null,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onSelect: () -> Unit, actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            RadioButton(selected, onClick = null, enabled = enabled)
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.primary else colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = subtitleColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}
