package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books ORDER BY addedDate DESC")
    fun getAllBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    suspend fun getBookById(id: Long): Book?

    @Query("SELECT * FROM books WHERE id = :id")
    fun getBookByIdFlow(id: Long): Flow<Book?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book): Long

    @Update
    suspend fun updateBook(book: Book)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteBookById(id: Long)

    // Chapters queries
    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY sequenceIndex ASC")
    fun getChaptersForBookFlow(bookId: Long): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY sequenceIndex ASC")
    suspend fun getChaptersForBook(bookId: Long): List<Chapter>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<Chapter>)

    // Highlights queries
    @Query("SELECT * FROM highlights WHERE bookId = :bookId")
    fun getHighlightsForBookFlow(bookId: Long): Flow<List<Highlight>>

    @Query("SELECT * FROM highlights WHERE bookId = :bookId AND chapterId = :chapterId")
    fun getHighlightsByChapterFlow(bookId: Long, chapterId: Long): Flow<List<Highlight>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: Highlight): Long

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlightById(id: Long)

    @Query("DELETE FROM highlights WHERE bookId = :bookId AND chapterId = :chapterId AND paragraphIndex = :paragraphIndex")
    suspend fun deleteHighlight(bookId: Long, chapterId: Long, paragraphIndex: Int)
}
