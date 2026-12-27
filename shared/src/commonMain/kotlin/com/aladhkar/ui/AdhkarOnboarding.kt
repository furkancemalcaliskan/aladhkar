package com.aladhkar.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aladhkar.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource

internal enum class SetupStep(val title: Label, val description: Label, val icon: DrawableResource) {
    Language(Label.AppLanguage, Label.SetupLanguage, Res.drawable.dr_icon_language),
    Theme(Label.Theme, Label.SetupTheme, Res.drawable.dr_icon_theme),
    Translation(Label.ChooseTranslation, Label.SetupTranslation, Res.drawable.ic_translations),
}

@Composable
internal fun AdhkarOnboarding(
    t: (Label) -> String,
    snackbar: SnackbarHostState,
    busy: Boolean,
    onComplete: () -> Unit,
    systemBack: @Composable (Boolean, () -> Unit) -> Unit,
    content: @Composable (SetupStep) -> Unit,
) {
    val pager = rememberPagerState { SetupStep.entries.size }
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val step = SetupStep.entries[page]
    val onBack: () -> Unit = {
        scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) }
    }
    systemBack(page > 0, onBack)
    val colors = MaterialTheme.colorScheme
    val pages: @Composable (Modifier) -> Unit = { modifier ->
        HorizontalPager(
            state = pager, modifier = modifier,
            userScrollEnabled = false, verticalAlignment = Alignment.Top,
        ) { index -> content(SetupStep.entries[index]) }
    }
    val header: @Composable (Boolean, Boolean) -> Unit = { wide, compact ->
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = CircleShape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                    Text(
                        "${page + 1} / ${SetupStep.entries.size}",
                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                TextButton(onClick = onComplete, enabled = !busy) { Text(t(Label.SetupSkip)) }
            }
            Spacer(Modifier.height(if (compact) 12.dp else 24.dp))
            SetupHero(step, t, wide, compact)
        }
    }
    val footer: @Composable (Modifier) -> Unit = { modifier ->
        SetupFooter(
            modifier, page, t, busy, onBack,
            onNext = {
                if (step == SetupStep.entries.last()) onComplete()
                else scope.launch {
                    pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(SetupStep.entries.lastIndex))
                }
            },
        )
    }
    Surface(Modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding(),
        ) {
            if (maxWidth > maxHeight && maxWidth >= 600.dp) {
                val compact = maxHeight < 450.dp
                Row(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.weight(0.38f).fillMaxHeight().background(colors.surfaceContainer)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                    ) {
                        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) { header(true, compact) }
                        footer(Modifier.fillMaxWidth())
                    }
                    Surface(
                        Modifier.weight(0.62f).fillMaxHeight().padding(16.dp),
                        shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow, shadowElevation = 2.dp,
                    ) { pages(Modifier.fillMaxSize()) }
                }
            } else {
                val compact = maxHeight < 700.dp
                val maxHeaderHeight = maxHeight * 0.45f
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.fillMaxWidth().background(colors.surfaceContainer)
                            .heightIn(max = maxHeaderHeight).verticalScroll(rememberScrollState())
                            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = if (compact) 20.dp else 28.dp),
                    ) { header(false, compact) }
                    pages(Modifier.weight(1f).fillMaxWidth())
                    Surface(color = colors.surfaceContainer, shadowElevation = 8.dp) {
                        footer(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp))
                    }
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp))
        }
    }
}

@Composable
private fun SetupHero(step: SetupStep, t: (Label) -> String, wide: Boolean, compact: Boolean) {
    val colors = MaterialTheme.colorScheme
    AnimatedContent(
        targetState = step,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
        label = "setupHero",
    ) { current ->
        val textAlign = if (wide) TextAlign.Start else TextAlign.Center
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(if (compact) 60.dp else 80.dp).clip(RoundedCornerShape(if (compact) 18.dp else 24.dp))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { DesignIcon(current.icon, modifier = Modifier.size(if (compact) 30.dp else 40.dp)) }
            Spacer(Modifier.height(if (compact) 12.dp else 20.dp))
            Text(
                t(current.title), style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, color = colors.onSurface, textAlign = textAlign,
            )
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                t(current.description), style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant, textAlign = textAlign,
            )
        }
    }
}

@Composable
private fun SetupFooter(
    modifier: Modifier, page: Int, t: (Label) -> String, busy: Boolean,
    onBack: () -> Unit, onNext: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        if (page > 0) {
            FilledTonalIconButton(onClick = onBack) { BackSetupIcon(t(Label.Back)) }
        } else {
            Spacer(Modifier.size(48.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(SetupStep.entries.size) { index ->
                val active = page == index
                val width by animateDpAsState(if (active) 24.dp else 6.dp, tween(220), label = "setupDot")
                Box(
                    Modifier.width(width).height(6.dp).clip(CircleShape)
                        .background(if (active) colors.primary else colors.outlineVariant),
                )
            }
        }
        Button(
            onClick = onNext, enabled = !busy || page != SetupStep.entries.lastIndex, shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        ) { Text(t(if (page == SetupStep.entries.lastIndex) Label.SetupStart else Label.SetupNext)) }
    }
}

@Composable
private fun BackSetupIcon(label: String) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    DesignIcon(if (rtl) Res.drawable.ic_chevron_right else Res.drawable.ic_chevron_left, label, Modifier.size(20.dp))
}
