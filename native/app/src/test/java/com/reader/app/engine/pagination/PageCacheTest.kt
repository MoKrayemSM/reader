package com.reader.app.engine.pagination

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageCacheTest {

    private fun pagination(bookId: String, key: String) =
        Pagination(bookId, key, listOf(Page(0, 0, 10)))

    @Test
    fun returnsStoredPaginationForMatchingKey() {
        val cache = PageCache()
        val p = pagination("b1", "k1")
        cache.put(p)
        assertEquals(p, cache.get("b1", "k1"))
    }

    @Test
    fun missesOnDifferentBookOrParams() {
        val cache = PageCache()
        cache.put(pagination("b1", "k1"))
        assertNull(cache.get("b1", "k2"))
        assertNull(cache.get("b2", "k1"))
    }

    @Test
    fun evictsLeastRecentlyUsedBeyondCapacity() {
        val cache = PageCache(maxEntries = 2)
        cache.put(pagination("b", "k1"))
        cache.put(pagination("b", "k2"))
        // Touch k1 so k2 becomes the eldest, then overflow.
        cache.get("b", "k1")
        cache.put(pagination("b", "k3"))
        assertNull(cache.get("b", "k2"))
        assertEquals("k1", cache.get("b", "k1")?.paramsKey)
        assertEquals("k3", cache.get("b", "k3")?.paramsKey)
    }

    @Test
    fun clearEmptiesTheCache() {
        val cache = PageCache()
        cache.put(pagination("b", "k1"))
        cache.clear()
        assertNull(cache.get("b", "k1"))
    }
}
