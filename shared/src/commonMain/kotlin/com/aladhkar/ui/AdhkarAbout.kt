package com.aladhkar.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.aladhkar.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private const val repositoryUrl = "https://github.com/furkancemalcaliskan/aladhkar"
private const val privacyUrl = "$repositoryUrl/blob/main/PRIVACY.md"

@Composable
internal fun AboutScreen(version: String, t: (Label) -> String, copied: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val links = LocalUriHandler.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AboutRow(t(Label.AppVersion), Res.drawable.aladhkar_version_icon, Res.drawable.icon_copy,
            subtitle = version, artwork = true) {
            clipboard.setText(AnnotatedString(version))
            copied()
        }
        AboutRow(t(Label.SourceCode), Res.drawable.ic_github_2, Res.drawable.dr_icon_chevron_right) {
            links.openUri(repositoryUrl)
        }
        AboutRow(t(Label.PrivacyPolicy), Res.drawable.ic_lock_keyhole_closed, Res.drawable.dr_icon_chevron_right) {
            links.openUri(privacyUrl)
        }
    }
}

@Composable
private fun AboutRow(
    title: String, icon: DrawableResource, trailing: DrawableResource, subtitle: String? = null,
    artwork: Boolean = false, open: () -> Unit,
) {
    Surface(onClick = open, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(painterResource(icon), null, Modifier.size(24.dp),
                tint = if (artwork) Color.Unspecified else MaterialTheme.colorScheme.onSurface)
            SettingsOptionText(title, subtitle, Modifier.weight(1f))
            DesignIcon(trailing, null, Modifier.size(24.dp))
        }
    }
}
