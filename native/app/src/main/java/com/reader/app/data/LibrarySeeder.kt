package com.reader.app.data

import android.content.Context
import com.reader.app.data.db.BookDao
import com.reader.app.data.db.BookEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * On first launch, copy the bundled starter books from assets/books/ to disk and
 * insert their rows. The texts were fetched by scripts/fetch-starter-books.sh —
 * we never generate literary text in-app (PLAN §7.1). Idempotent: no-ops once the
 * library has any books.
 */
class LibrarySeeder(
    private val context: Context,
    private val bookDao: BookDao,
    private val files: BookFiles,
) {
    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (bookDao.count() > 0) return@withContext
        val assets = context.assets
        val manifest = assets.open("books/books.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(manifest)
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val slug = o.getString("slug")
            val text = assets.open("books/$slug.txt").bufferedReader().use { it.readText() }
            files.writeText(slug, text)
            bookDao.upsert(
                BookEntity(
                    id = slug,
                    title = o.getString("title"),
                    author = o.getString("author"),
                    format = "text",
                    source = "bundled",
                    wordCount = o.getInt("wordCount"),
                    // Preserve manifest order under `ORDER BY created_at DESC`.
                    createdAt = now - i,
                ),
            )
        }
    }
}
