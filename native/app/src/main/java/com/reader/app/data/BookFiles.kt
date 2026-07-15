package com.reader.app.data

import android.content.Context
import java.io.File

/**
 * Book content lives on disk under filesDir/books/{id}/, never in the DB (PLAN §4).
 * M1 stores a single content.txt per book; EPUB (M3) adds images alongside it.
 */
class BookFiles(context: Context) {
    private val root = File(context.filesDir, "books")

    private fun bookDir(id: String): File = File(root, id).apply { mkdirs() }

    fun contentFile(id: String): File = File(bookDir(id), "content.txt")

    fun readText(id: String): String = contentFile(id).readText()

    fun writeText(id: String, text: String) {
        contentFile(id).writeText(text)
    }

    fun exists(id: String): Boolean = contentFile(id).exists()
}
