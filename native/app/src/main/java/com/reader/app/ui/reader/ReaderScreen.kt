package com.reader.app.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reader.app.model.ReadingMode
import com.reader.app.ui.theme.readerColors
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow

/**
 * Reader entry point: picks the layout for the active [ReadingMode] and owns the
 * shared settings sheet (PLAN §5 M2 adds paged mode alongside the M1 scroll
 * reader). Both modes read/write the same offset-addressed position.
 */
@Composable
fun ReaderScreen(
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    val colors = readerColors(state.settings.theme)

    when (state.settings.readingMode) {
        ReadingMode.PAGED -> PagedReader(
            state = state,
            viewModel = viewModel,
            onBack = onBack,
            onOpenSettings = { showSettings = true },
            colors = colors,
        )
        ReadingMode.SCROLL -> ScrollReader(
            state = state,
            viewModel = viewModel,
            onBack = onBack,
            onOpenSettings = { showSettings = true },
        )
    }

    if (showSettings) {
        ReaderSettingsSheet(
            settings = state.settings,
            onIncreaseFont = viewModel::increaseFontSize,
            onDecreaseFont = viewModel::decreaseFontSize,
            onSelectTheme = viewModel::setTheme,
            onSelectReadingMode = viewModel::setReadingMode,
            onDismiss = { showSettings = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, kotlinx.coroutines.FlowPreview::class)
@Composable
private fun ScrollReader(
    state: ReaderUiState,
    viewModel: ReaderViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val listState = rememberLazyListState()
    var restored by remember { mutableStateOf(false) }
    val colors = readerColors(state.settings.theme)

    // Restore the saved reading position once content is loaded.
    LaunchedEffect(state.loading) {
        if (!state.loading && !restored) {
            if (state.initialParagraphIndex > 0) {
                listState.scrollToItem(state.initialParagraphIndex)
            }
            restored = true
        }
    }

    // After restoring, persist position whenever the first visible paragraph changes.
    LaunchedEffect(restored) {
        if (!restored) return@LaunchedEffect
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .drop(1) // ignore the index we just restored to
            .debounce(300)
            .collect { viewModel.onFirstVisibleParagraphChanged(it) }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(state.title, color = colors.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onBackground,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        // Plain glyph avoids pulling in material-icons-extended.
                        Text("Aa", color = colors.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onBackground,
                ),
            )
        },
        bottomBar = {
            ReaderProgressBar(progress = state.progress, colors.onBackground, colors.background)
        },
    ) { innerPadding ->
        if (state.loading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.onBackground)
            }
        } else {
            val textStyle = TextStyle(
                color = colors.onBackground,
                fontSize = state.settings.fontSizeSp.sp,
                lineHeight = state.settings.lineHeightMultiplier.em,
            )
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            ) {
                itemsIndexed(state.paragraphs, key = { _, p -> p.startOffset }) { _, paragraph ->
                    Text(
                        text = paragraph.text,
                        style = textStyle,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderProgressBar(progress: Float, onBackground: Color, background: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.weight(1f),
            color = onBackground,
            trackColor = onBackground.copy(alpha = 0.2f),
        )
        Text(
            text = "${(progress * 100).toInt()}%",
            color = onBackground,
            fontSize = 12.sp,
        )
    }
}
