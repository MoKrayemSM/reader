package com.reader.app.engine.pagination

/**
 * Bounded in-memory page cache keyed by `book + params.key()` (PLAN §4: cache
 * per book, settings-hash, viewport). Re-pagination on a settings or viewport
 * change checks here first; a miss only costs a re-measure, never a lost place,
 * since position is preserved by offset. Access-ordered LRU, capped to a handful
 * of (settings, viewport) combinations to bound memory.
 */
class PageCache(private val maxEntries: Int = DEFAULT_MAX_ENTRIES) {

    private val entries =
        object : LinkedHashMap<String, Pagination>(16, 0.75f, /* accessOrder = */ true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, Pagination>,
            ): Boolean = size > maxEntries
        }

    @Synchronized
    fun get(bookId: String, paramsKey: String): Pagination? =
        entries[cacheKey(bookId, paramsKey)]

    @Synchronized
    fun put(pagination: Pagination) {
        entries[cacheKey(pagination.bookId, pagination.paramsKey)] = pagination
    }

    @Synchronized
    fun clear() = entries.clear()

    private fun cacheKey(bookId: String, paramsKey: String) = "$bookId#$paramsKey"

    companion object {
        const val DEFAULT_MAX_ENTRIES = 8
    }
}
