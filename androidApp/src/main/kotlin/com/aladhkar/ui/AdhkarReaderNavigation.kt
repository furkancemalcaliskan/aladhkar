package com.aladhkar.ui

import com.aladhkar.core.*

import com.aladhkar.android.R

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource

@Composable
internal fun ReaderBottomNavigation(
    previousLabel: String,
    nextLabel: String,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    topLabel: String,
    onTop: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Surface(shadowElevation = 12.dp) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider(color = colors.outline.copy(alpha = 0.2f))
            BottomAppBar(
                containerColor = colors.surfaceContainer,
                tonalElevation = 0.dp,
                contentPadding = PaddingValues(0.dp),
            ) {
                DuaNavigationStep(previousLabel, isPrevious = true, previousEnabled, onPrevious)
                if (onTop != null) {
                    Card(
                        onClick = onTop, modifier = Modifier.size(50.dp), shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = colors.background, contentColor = colors.onBackground),
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            DesignIcon(R.drawable.ic_arrow_top, topLabel, Modifier.size(18.dp))
                        }
                    }
                }
                DuaNavigationStep(nextLabel, isPrevious = false, nextEnabled, onNext)
            }
        }
    }
}

@Composable
private fun RowScope.DuaNavigationStep(label: String, isPrevious: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.weight(1f).padding(horizontal = 10.dp).height(50.dp).alpha(if (enabled) 1f else 0.5f),
        colors = CardDefaults.cardColors(containerColor = colors.background, contentColor = colors.onBackground),
        shape = MaterialTheme.shapes.small,
        enabled = enabled,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isPrevious) ReaderNavigationArrow(isPrevious = true)
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            if (!isPrevious) ReaderNavigationArrow(isPrevious = false)
        }
    }
}

@Composable
private fun ReaderNavigationArrow(isPrevious: Boolean) {
    Icon(
        painter = painterResource(if (isPrevious) R.drawable.ic_arrow_left else R.drawable.ic_arrow_right),
        contentDescription = null,
        modifier = Modifier.size(14.dp),
        tint = MaterialTheme.colorScheme.onSurface,
    )
}
