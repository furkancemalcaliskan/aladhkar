package com.aladhkar.ui

import com.aladhkar.core.*

import com.aladhkar.android.R

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp

@Composable
internal fun DuaRepetitionControls(
    dua: IndexedDua, counts: Map<String, Int>, t: (Label) -> String, onCount: (String, Int) -> Unit,
    onResetRequest: (String, Int) -> Unit, docked: Boolean = false,
) {
    val steps = dua.entry.readerRepetitions()
    if (steps.isEmpty()) return

    val buttons: @Composable () -> Unit = {
        steps.forEachIndexed { index, step ->
            val countKey = if (steps.size == 1) dua.readingKey else "${dua.readingKey}/repeat-${index + 1}"
            RepetitionButton(
                countKey, step, t, docked,
                currentCount = { counts[countKey] ?: 0 },
                onCount = { onCount(countKey, it) },
                onReset = { onResetRequest(countKey, it) },
            )
        }
    }
    if (docked) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Box(
                Modifier.fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    buttons()
                }
            }
        }
    } else {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            buttons()
        }
    }
}

@Composable
private fun RepetitionButton(
    countKey: String, step: DuaRepetition, t: (Label) -> String, docked: Boolean,
    currentCount: () -> Int, onCount: (Int) -> Unit, onReset: (Int) -> Unit,
) {
    var target by rememberSaveable(countKey) { mutableStateOf(step.target) }
    val limit = target ?: Int.MAX_VALUE
    val count = currentCount()
    val amount = count.coerceIn(0, limit)
    val haptics = LocalHapticFeedback.current
    fun changeCount(delta: Int) {
        val current = currentCount().coerceIn(0, limit)
        val next = (current.toLong() + delta).coerceIn(0L, limit.toLong()).toInt()
        if (current != next) {
            onCount(next)
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }
    }
    val heading = t(step.label)
    val display = target?.let { "$amount / $it" } ?: amount.toString()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (docked) 0.dp else 4.dp),
    ) {
        if (step.label != Label.Repeat) Text(heading, style = MaterialTheme.typography.labelLarge)
        if (step.alternateTarget != null && step.target != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(step.target, step.alternateTarget).forEach { option ->
                    FilterChip(selected = target == option, onClick = { target = option }, label = {
                        Text(t(Label.RepetitionTarget).replace("%d", option.toString()))
                    })
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { changeCount(-1) }, enabled = amount > 0) {
                DesignIcon(R.drawable.circle_minus, t(Label.DecreaseRepetitions), Modifier.size(16.dp))
            }
            FilledTonalButton(
                onClick = { changeCount(1) },
                enabled = amount < limit,
                modifier = Modifier.widthIn(min = if (docked) 112.dp else 168.dp)
                    .heightIn(min = if (docked) 48.dp else 64.dp)
                    .semantics {
                        contentDescription = heading
                        stateDescription = display
                    },
                contentPadding = if (docked) PaddingValues(horizontal = 12.dp)
                    else PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            ) {
                DesignIcon(R.drawable.ic_repeat, null, Modifier.size(if (docked) 18.dp else 22.dp))
                Spacer(Modifier.width(if (docked) 8.dp else 12.dp))
                DuaReferenceText(
                    display,
                    if (docked) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                )
            }
            IconButton(onClick = { onReset(amount) }, enabled = count > 0) {
                DesignIcon(R.drawable.ic_reset, t(Label.Reset), Modifier.size(16.dp))
            }
        }
    }
}
