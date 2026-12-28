package com.aladhkar.ui

import com.aladhkar.core.*

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.PathEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

internal sealed class AdhkarScreen(val depth: Int) {
    data object Loading : AdhkarScreen(0)
    data object Error : AdhkarScreen(0)
    data object Home : AdhkarScreen(0)
    data object Search : AdhkarScreen(1)
    data class Article(val article: OpeningArticle) : AdhkarScreen(1)
    data class Library(val collectionIndex: Int?, val expanded: Label?) :
        AdhkarScreen((if (expanded == null) 0 else 1) + (if (collectionIndex == null) 0 else 1))
    data class Reader(val id: String, val entryId: String?) : AdhkarScreen(3)
    data class Settings(val page: SettingsPage?, val fromReader: Boolean) :
        AdhkarScreen(when {
            fromReader && page != null -> 5
            fromReader -> 4
            page != null -> 1
            else -> 0
        })
}

private val screenEasing = PathEasing(
    Path().apply {
        cubicTo(0.05f, 0f, 0.133333f, 0.06f, 0.166666f, 0.4f)
        cubicTo(0.208333f, 0.82f, 0.25f, 1f, 1f, 1f)
    },
)

@Composable
internal fun ScreenTransitions(
    screen: AdhkarScreen,
    chapterOrder: (String) -> Int,
    content: @Composable (AdhkarScreen) -> Unit,
) {
    val distance = with(LocalDensity.current) { 96.dp.roundToPx() }
    val offset = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -distance else distance
    val slide = remember { tween<IntOffset>(450, easing = screenEasing) }
    val enter = remember(offset) {
        slideInHorizontally(slide) { offset } + fadeIn(tween(83, delayMillis = 50, easing = LinearEasing))
    }
    val exit = remember(offset) { slideOutHorizontally(slide) { -offset } }
    val popEnter = remember(offset) { slideInHorizontally(slide) { -offset } }
    val popExit = remember(offset) {
        slideOutHorizontally(slide) { offset } + fadeOut(tween(83, delayMillis = 35, easing = LinearEasing))
    }

    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize().clipToBounds().background(MaterialTheme.colorScheme.background),
        transitionSpec = {
            val from = initialState
            val to = targetState
            val skip = (from.depth == 0 && to.depth == 0) ||
                from == AdhkarScreen.Loading || from == AdhkarScreen.Error ||
                to == AdhkarScreen.Loading || to == AdhkarScreen.Error
            val back = if (from is AdhkarScreen.Reader && to is AdhkarScreen.Reader) {
                chapterOrder(to.id) < chapterOrder(from.id)
            } else to.depth < from.depth
            val transition = when {
                skip -> EnterTransition.None togetherWith ExitTransition.None
                back -> popEnter togetherWith popExit
                else -> enter togetherWith exit
            }
            transition.using(null).apply {
                targetContentZIndex = to.depth.toFloat() +
                    if (to is AdhkarScreen.Reader) chapterOrder(to.id) / 1000f else 0f
            }
        },
        label = "Screen navigation",
    ) { content(it) }
}
