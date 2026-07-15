package com.reader.app.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reader.app.data.BookRepository
import com.reader.app.data.SettingsStore
import com.reader.app.engine.TextParser
import com.reader.app.engine.model.Chapter
import com.reader.app.engine.model.Paragraph
import com.reader.app.engine.paragraphIndexForOffset
import com.reader.app.engine.pagination.Page
import com.reader.app.engine.pagination.PageCache
import com.reader.app.engine.pagination.Pagination
import com.reader.app.engine.pagination.PaginationParams
import com.reader.app.engine.pagination.Paginator
import com.reader.app.engine.pagination.StaticLayoutPaginator
import com.reader.app.engine.pagination.pageIndexForOffset
import com.reader.app.engine.pagination.progressForOffset
import com.reader.app.model.ReaderSettings
import com.reader.app.model.ReaderThemeOption
import com.reader.app.model.ReadingMode
import com.reader.app.model.ReadingPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ReaderUiState(
    val loading: Boolean = true,
    val title: String = "",
    val paragraphs: List<Paragraph> = emptyList(),
    val charCount: Int = 0,
    /** Paragraph index to restore to once scroll content is laid out. */
    val initialParagraphIndex: Int = 0,
    val settings: ReaderSettings = ReaderSettings(),
    val progress: Float = 0f,
    // Paged mode
    val pages: List<Page> = emptyList(),
    /** Page to show for the current reading offset; drives the pager. */
    val currentPageIndex: Int = 0,
    /** True while a (re-)pagination is running for the latest params. */
    val paginating: Boolean = false,
)

/**
 * Reader state holder for both reading modes (PLAN §4). Content is addressed by
 * character offset in a single chapter; the current offset is the source of
 * truth that survives re-pagination and mode switches. Scroll mode restores by
 * paragraph index; paged mode restores by [Page] index — both derived from the
 * same saved [ReadingPosition.charOffset], never a page number.
 */
class ReaderViewModel(
    private val bookId: String,
    private val repository: BookRepository,
    private val settingsStore: SettingsStore,
    private val paginator: Paginator = StaticLayoutPaginator(),
    private val pageCache: PageCache = PageCache(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    private var chapter: Chapter? = null

    /** The reading offset that must be preserved across re-pagination / modes. */
    private var currentCharOffset: Int = 0

    /** Params of the last completed pagination, to skip redundant work. */
    private var lastParamsKey: String? = null

    init {
        viewModelScope.launch {
            val book = repository.getBook(bookId)
            val parsed = TextParser.parse(repository.readContent(bookId))
            val paragraphs = parsed.blocks.filterIsInstance<Paragraph>()
            val saved = repository.getPosition(bookId)
            currentCharOffset = saved?.charOffset ?: 0
            chapter = parsed
            val initialIndex = paragraphIndexForOffset(paragraphs, currentCharOffset)
            _uiState.update {
                it.copy(
                    loading = false,
                    title = book?.title.orEmpty(),
                    paragraphs = paragraphs,
                    charCount = parsed.charCount,
                    initialParagraphIndex = initialIndex,
                    progress = saved?.progress ?: progressForOffset(currentCharOffset, parsed.charCount),
                )
            }
        }
        viewModelScope.launch {
            settingsStore.settings.collect { s -> _uiState.update { it.copy(settings = s) } }
        }
    }

    // ---- Paged mode -------------------------------------------------------

    /**
     * (Re-)paginate for the reported viewport + typography. Called by the paged
     * composable whenever its size or the settings change; the [params] key folds
     * both in. Cache hits are cheap; on a miss the StaticLayout measure runs off
     * the main thread. Position is preserved by mapping [currentCharOffset] onto
     * the fresh pages (PLAN §4: re-paginate on change, restore by offset).
     */
    fun onViewportChanged(params: PaginationParams) {
        if (!params.isMeasurable) return
        val key = params.key()
        if (key == lastParamsKey && _uiState.value.pages.isNotEmpty()) return
        val chapter = this.chapter ?: return

        _uiState.update { it.copy(paginating = true) }
        viewModelScope.launch {
            val pages = withContext(Dispatchers.Default) {
                pageCache.get(bookId, key)?.pages ?: run {
                    val computed = paginator.paginate(chapter, params)
                    pageCache.put(Pagination(bookId, key, computed))
                    computed
                }
            }
            lastParamsKey = key
            val pageIndex = pageIndexForOffset(pages, currentCharOffset)
            _uiState.update {
                it.copy(
                    pages = pages,
                    currentPageIndex = pageIndex,
                    paginating = false,
                    progress = progressForOffset(currentCharOffset, it.charCount),
                )
            }
        }
    }

    /** Persist the top offset of the settled page as the reading position. */
    fun onPageChanged(index: Int) {
        val pages = _uiState.value.pages
        if (pages.isEmpty()) return
        val safe = index.coerceIn(0, pages.lastIndex)
        currentCharOffset = pages[safe].startOffset
        persistPosition(currentCharOffset)
    }

    // ---- Scroll mode ------------------------------------------------------

    /** Persist the reading position when the first visible paragraph changes. */
    fun onFirstVisibleParagraphChanged(index: Int) {
        val paragraphs = _uiState.value.paragraphs
        if (paragraphs.isEmpty()) return
        val safe = index.coerceIn(0, paragraphs.lastIndex)
        currentCharOffset = paragraphs[safe].startOffset
        persistPosition(currentCharOffset)
    }

    // ---- Shared -----------------------------------------------------------

    private fun persistPosition(offset: Int) {
        val charCount = _uiState.value.charCount
        val progress = progressForOffset(offset, charCount)
        _uiState.update { it.copy(progress = progress) }
        viewModelScope.launch {
            repository.savePosition(
                ReadingPosition(
                    bookId = bookId,
                    chapterIndex = 0,
                    charOffset = offset,
                    progress = progress,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun increaseFontSize() = adjustFont(+ReaderSettings.FONT_STEP_SP)
    fun decreaseFontSize() = adjustFont(-ReaderSettings.FONT_STEP_SP)

    private fun adjustFont(deltaSp: Int) {
        val next = _uiState.value.settings.fontSizeSp + deltaSp
        viewModelScope.launch { settingsStore.setFontSize(next) }
    }

    fun setTheme(theme: ReaderThemeOption) {
        viewModelScope.launch { settingsStore.setTheme(theme) }
    }

    fun setReadingMode(mode: ReadingMode) {
        viewModelScope.launch { settingsStore.setReadingMode(mode) }
    }
}
