package com.reader.app.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.reader.app.engine.pagination.PaginationParams
import com.reader.app.engine.pagination.progressForOffset
import com.reader.app.engine.pagination.sliceParagraphs
import com.reader.app.ui.theme.ReaderColors
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Reader layout gaps, shared by the paginator params and the page renderer. */
private val HorizontalPadding = 20.dp
private val VerticalPadding = 12.dp
private val ParagraphSpacing = 16.dp

/**
 * Paged reading surface (PLAN §5 M2). The composable only *reports* its viewport
 * to the ViewModel and renders the pages the engine hands back — all measurement
 * lives in [com.reader.app.engine.pagination.StaticLayoutPaginator]. Pages come
 * from a `HorizontalPager`; tap zones give prev/next/toggle-chrome; swipe is free
 * from the pager.
 */
@Composable
fun PagedReader(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    colors: ReaderColors,
) {
    val density = LocalDensity.current
    var viewportPx by remember { mutableStateOf(IntSize.Zero) }
    var chromeVisible by remember { mutableStateOf(false) }

    // Rebuild params + re-paginate whenever the viewport or typography changes.
    LaunchedEffect(viewportPx, state.settings) {
        if (viewportPx.width <= 0 || viewportPx.height <= 0) return@LaunchedEffect
        val params = with(density) {
            PaginationParams(
                viewportWidthPx = viewportPx.width,
                viewportHeightPx = viewportPx.height,
                fontSizeSp = state.settings.fontSizeSp,
                lineHeightMultiplier = state.settings.lineHeightMultiplier,
                horizontalPaddingPx = HorizontalPadding.toPx().toInt(),
                verticalPaddingPx = VerticalPadding.toPx().toInt(),
                paragraphSpacingPx = ParagraphSpacing.toPx().toInt(),
                pixelsPerSp = 1.sp.toPx(),
            )
        }
        viewModel.onViewportChanged(params)
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .onSizeChanged { viewportPx = it },
    ) {
        val pages = state.pages
        if (pages.isEmpty() || state.paginating) {
            if (state.paginating || state.loading) {
                CircularProgressIndicator(
                    color = colors.onBackground,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        } else {
            val textStyle = TextStyle(
                color = colors.onBackground,
                fontSize = state.settings.fontSizeSp.sp,
                lineHeight = state.settings.lineHeightMultiplier.em,
            )
            val pagerState = rememberPagerState(
                initialPage = state.currentPageIndex.coerceIn(0, pages.lastIndex),
                pageCount = { pages.size },
            )
            val scope = rememberCoroutineScope()

            // Re-pagination changes currentPageIndex (offset preserved) — follow it.
            LaunchedEffect(state.currentPageIndex, pages) {
                val target = state.currentPageIndex.coerceIn(0, pages.lastIndex)
                if (pagerState.currentPage != target) pagerState.scrollToPage(target)
            }

            // Persist the settled page's top offset (skip the initial restore).
            LaunchedEffect(pagerState, pages) {
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { viewModel.onPageChanged(it) }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
                PageContent(
                    slices = sliceParagraphs(state.paragraphs, pages[index]),
                    textStyle = textStyle,
                )
            }

            // Transparent tap-zone overlay: left/right thirds turn pages, center
            // toggles chrome. Drags fall through to the pager for swipe turns.
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(pages.size) {
                        detectTapGestures { offset ->
                            val third = size.width / 3f
                            when {
                                offset.x < third ->
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            (pagerState.currentPage - 1).coerceAtLeast(0),
                                        )
                                    }
                                offset.x > third * 2 ->
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            (pagerState.currentPage + 1)
                                                .coerceAtMost(pages.lastIndex),
                                        )
                                    }
                                else -> chromeVisible = !chromeVisible
                            }
                        }
                    },
            )

            PagedChrome(
                visible = chromeVisible,
                title = state.title,
                pageNumber = pagerState.currentPage + 1,
                pageCount = pages.size,
                progress = progressForOffset(pages[pagerState.currentPage].startOffset, state.charCount),
                colors = colors,
                onBack = onBack,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun PageContent(
    slices: List<com.reader.app.engine.pagination.PageSlice>,
    textStyle: TextStyle,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = HorizontalPadding, vertical = VerticalPadding),
    ) {
        for (slice in slices) {
            // Leading gap before every paragraph except the chapter's first,
            // matching the gap the paginator folded into each paragraph's first line.
            val topPad = if (slice.startsParagraph && slice.startOffset > 0) ParagraphSpacing else 0.dp
            Text(
                text = slice.text,
                style = textStyle,
                modifier = Modifier.padding(top = topPad),
            )
        }
    }
}

@Composable
private fun PagedChrome(
    visible: Boolean,
    title: String,
    pageNumber: Int,
    pageCount: Int,
    progress: Float,
    colors: ReaderColors,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = visible, modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.onBackground,
                    )
                }
                Text(
                    text = title,
                    color = colors.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                )
                IconButton(onClick = onOpenSettings) {
                    Text("Aa", color = colors.onBackground)
                }
            }
        }
        AnimatedVisibility(visible = visible, modifier = Modifier.align(Alignment.BottomCenter)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("$pageNumber / $pageCount", color = colors.onBackground, fontSize = 12.sp)
                Text("${(progress * 100).toInt()}%", color = colors.onBackground, fontSize = 12.sp)
            }
        }
    }
}
