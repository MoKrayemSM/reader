package com.reader.app.engine.pagination

import com.reader.app.engine.model.Chapter

/**
 * Cuts a [Chapter] into [Page]s for a given viewport + typography. The one
 * Android dependency (StaticLayout measurement) lives behind this interface so
 * the offset↔page math stays pure and JVM-testable (PLAN §4 layering rule: no
 * measurement logic in composables, isolate the platform text stack).
 */
interface Paginator {
    fun paginate(chapter: Chapter, params: PaginationParams): List<Page>
}
