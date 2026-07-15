package com.reader.app.data

import com.reader.app.data.db.BookDao
import com.reader.app.data.db.BookEntity
import com.reader.app.data.db.PositionDao
import com.reader.app.data.db.PositionEntity
import com.reader.app.model.Book
import com.reader.app.model.BookFormat
import com.reader.app.model.BookSource
import com.reader.app.model.ReadingPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Single access point for library data: Room rows + on-disk content. */
class BookRepository(
    private val bookDao: BookDao,
    private val positionDao: PositionDao,
    private val files: BookFiles,
) {
    val books: Flow<List<Book>> = bookDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun getBook(id: String): Book? = bookDao.findById(id)?.toDomain()

    /** Reads content off the main thread (file I/O). */
    suspend fun readContent(id: String): String = withContext(Dispatchers.IO) { files.readText(id) }

    suspend fun getPosition(bookId: String): ReadingPosition? = positionDao.find(bookId)?.toDomain()

    suspend fun savePosition(position: ReadingPosition) = positionDao.upsert(position.toEntity())
}

private fun BookEntity.toDomain() = Book(
    id = id,
    title = title,
    author = author,
    format = BookFormat.valueOf(format.uppercase()),
    source = BookSource.valueOf(source.uppercase()),
    wordCount = wordCount,
    createdAt = createdAt,
)

private fun PositionEntity.toDomain() =
    ReadingPosition(bookId, chapterIndex, charOffset, progress, updatedAt)

private fun ReadingPosition.toEntity() =
    PositionEntity(bookId, chapterIndex, charOffset, progress, updatedAt)
